package com.example.data

import android.content.Context
import android.util.Log
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

private fun isoDateString(daysOffset: Int = 0): String {
    val cal = Calendar.getInstance()
    if (daysOffset != 0) cal.add(Calendar.DAY_OF_YEAR, daysOffset)
    return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
}

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write"),
}

fun handleFirestoreError(exception: Throwable, operationType: OperationType, path: String?): String {
    val causes = generateSequence(exception) { it.cause }
    val rootError = causes.firstOrNull { it is FirebaseFirestoreException }
        ?: causes.firstOrNull { it !is CancellationException }
        ?: exception

    val currentUser = FirebaseAuth.getInstance().currentUser
    val providerInfoList = currentUser?.providerData?.map { provider ->
        JSONObject().apply {
            put("providerId", provider.providerId)
            put("email", provider.email)
        }
    } ?: emptyList()

    val authInfoJson = JSONObject().apply {
        put("userId", currentUser?.uid)
        put("email", currentUser?.email)
        put("emailVerified", currentUser?.isEmailVerified)
        put("tenantId", currentUser?.tenantId)
        put("providerInfo", JSONArray(providerInfoList))
    }

    val errorInfoJson = JSONObject().apply {
        put("error", rootError.message ?: rootError.toString())
        put("operationType", operationType.value)
        put("path", path)
        put("authInfo", authInfoJson)
    }

    val jsonString = errorInfoJson.toString()
    Log.e("FirestoreError", "Firestore Error: $jsonString")
    return jsonString
}

class FirestoreRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google before saving progress.")
    }

    private fun safeDocId(raw: String): String {
        val cleaned = raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120)
        return cleaned.ifBlank { "item_${System.currentTimeMillis()}" }
    }

    fun observeProfile(expectedUid: String): Flow<UserProfile?> = flow {
        require(expectedUid.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$expectedUid"
        emitAll(
            db.collection("users").document(expectedUid)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val toLog = fsError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == expectedUid) {
                        handleFirestoreError(toLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeAttempts(expectedUid: String): Flow<List<QuestionAttempt>> = flow {
        require(expectedUid.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$expectedUid/attempts"
        emitAll(
            db.collection("users").document(expectedUid).collection("attempts")
                .snapshots()
                .map { snap ->
                    snap.toObjects(QuestionAttempt::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val toLog = fsError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == expectedUid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeBookmarks(expectedUid: String): Flow<List<SavedBookmark>> = flow {
        require(expectedUid.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$expectedUid/bookmarks"
        emitAll(
            db.collection("users").document(expectedUid).collection("bookmarks")
                .snapshots()
                .map { snap ->
                    snap.toObjects(SavedBookmark::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val toLog = fsError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == expectedUid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureUserProfile(): Result<Unit> {
        var docPath = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            val user = auth.currentUser
            docPath = "users/$uid"
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val safeName = (user?.displayName?.takeIf { it.isNotBlank() } ?: "UPSC Aspirant").take(100)
                val safeEmail = (user?.email?.takeIf { it.isNotBlank() } ?: "verified@google.com").take(200)
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "email" to safeEmail,
                    "preferredLanguage" to "Hindi",
                    "targetExamYear" to 2027,
                    "streakDays" to 0,
                    "totalAnswered" to 0,
                    "totalCorrect" to 0,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updatePreferences(preferredLanguage: String, targetExamYear: Int): Result<Unit> {
        var docPath = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            docPath = "users/$uid"
            val clampedYear = targetExamYear.coerceIn(2025, 2035)
            val safeLang = preferredLanguage.trim().take(40).ifBlank { "Hindi" }
            db.collection("users").document(uid).update(
                mapOf(
                    "preferredLanguage" to safeLang,
                    "targetExamYear" to clampedYear,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun recordAttempt(
        question: PyqQuestion,
        selectedOption: Int,
        currentProfile: UserProfile?
    ): Result<Unit> {
        var docPath = "users/unauthenticated/attempts"
        return try {
            val uid = requireUserId()
            val today = isoDateString(0)
            val attemptId = safeDocId(question.id)
            val attemptRef = db.collection("users").document(uid).collection("attempts").document(attemptId)
            docPath = attemptRef.path

            val isCorrect = selectedOption == question.correctIndex
            val existing = attemptRef.get().await()
            if (!existing.exists()) {
                val attemptPayload = mapOf(
                    "userId" to uid,
                    "questionId" to question.id.take(64),
                    "year" to question.year.coerceIn(2001, 2025),
                    "subject" to question.subject.take(40),
                    "selectedOption" to selectedOption.coerceIn(0, 3),
                    "correctOption" to question.correctIndex.coerceIn(0, 3),
                    "correct" to isCorrect,
                    "practiceDate" to today,
                    "createdAt" to FieldValue.serverTimestamp()
                )
                attemptRef.set(attemptPayload).await()

                val profileRef = db.collection("users").document(uid)
                val prevAnswered = (currentProfile?.totalAnswered ?: 0L).toInt().coerceAtLeast(0)
                val prevCorrect = (currentProfile?.totalCorrect ?: 0L).toInt().coerceAtLeast(0)
                val prevStreak = (currentProfile?.streakDays ?: 0L).toInt().coerceAtLeast(0)
                val prevDate = currentProfile?.lastPracticeDate.orEmpty()

                val newStreak = when {
                    prevDate == today -> prevStreak.coerceAtLeast(1)
                    prevDate == isoDateString(-1) -> prevStreak + 1
                    else -> 1
                }
                val newAnswered = prevAnswered + 1
                val newCorrect = (prevCorrect + if (isCorrect) 1 else 0).coerceAtMost(newAnswered)

                profileRef.update(
                    mapOf(
                        "totalAnswered" to newAnswered,
                        "totalCorrect" to newCorrect,
                        "streakDays" to newStreak,
                        "lastPracticeDate" to today,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                attemptRef.update(
                    mapOf(
                        "selectedOption" to selectedOption.coerceIn(0, 3),
                        "correct" to isCorrect,
                        "practiceDate" to today
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveBookmark(
        bookmarkIdRaw: String,
        itemType: String,
        title: String,
        summary: String,
        source: String,
        gsPaper: String,
        articleUrl: String? = null,
        translatedText: String? = null,
        translatedLang: String? = null
    ): Result<Unit> {
        var docPath = "users/unauthenticated/bookmarks"
        return try {
            val uid = requireUserId()
            val bookmarkId = safeDocId(bookmarkIdRaw)
            val docRef = db.collection("users").document(uid).collection("bookmarks").document(bookmarkId)
            docPath = docRef.path
            val safeType = if (itemType == "QUESTION") "QUESTION" else "ARTICLE"
            val existing = docRef.get().await()

            if (!existing.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "itemType" to safeType,
                    "title" to title.trim().take(300).ifBlank { "Saved Note" },
                    "summary" to summary.trim().take(2000),
                    "source" to source.trim().take(80).ifBlank { "NitiPath" },
                    "gsPaper" to gsPaper.trim().take(40).ifBlank { "GS" },
                    "articleUrl" to articleUrl?.trim()?.take(600)?.takeIf { it.isNotBlank() },
                    "translatedText" to translatedText?.trim()?.take(5000)?.takeIf { it.isNotBlank() },
                    "translatedLang" to translatedLang?.trim()?.take(40)?.takeIf { it.isNotBlank() },
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(payload).await()
            } else {
                val updates = mapOf(
                    "title" to title.trim().take(300).ifBlank { "Saved Note" },
                    "summary" to summary.trim().take(2000),
                    "source" to source.trim().take(80).ifBlank { "NitiPath" },
                    "gsPaper" to gsPaper.trim().take(40).ifBlank { "GS" },
                    "articleUrl" to articleUrl?.trim()?.take(600)?.takeIf { it.isNotBlank() },
                    "translatedText" to translatedText?.trim()?.take(5000)?.takeIf { it.isNotBlank() },
                    "translatedLang" to translatedLang?.trim()?.take(40)?.takeIf { it.isNotBlank() },
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun removeBookmark(bookmarkIdRaw: String): Result<Unit> {
        var docPath = "users/unauthenticated/bookmarks"
        return try {
            val uid = requireUserId()
            val bookmarkId = safeDocId(bookmarkIdRaw)
            val docRef = db.collection("users").document(uid).collection("bookmarks").document(bookmarkId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}
