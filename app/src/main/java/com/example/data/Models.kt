package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

// ---------- Firestore Models (1:1 parity with firestore.rules) ----------

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val preferredLanguage: String = "Hindi",
    val targetExamYear: Long = 2027L,
    val streakDays: Long = 0L,
    val totalAnswered: Long = 0L,
    val totalCorrect: Long = 0L,
    val lastPracticeDate: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class QuestionAttempt(
    @DocumentId val id: String = "",
    val userId: String = "",
    val questionId: String = "",
    val year: Long = 2024L,
    val subject: String = "",
    val selectedOption: Long = 0L,
    val correctOption: Long = 0L,
    val correct: Boolean = false,
    val practiceDate: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SavedBookmark(
    @DocumentId val id: String = "",
    val userId: String = "",
    val itemType: String = "ARTICLE",
    val title: String = "",
    val summary: String = "",
    val source: String = "",
    val gsPaper: String = "",
    val articleUrl: String = "",
    val translatedText: String = "",
    val translatedLang: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

// ---------- Domain Models ----------

data class PyqQuestion(
    val id: String,
    val year: Int,
    val subject: String,
    val difficulty: String,
    val prompt: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String,
    val examTip: String
)

enum class NewsSource(val displayName: String, val shortTag: String) {
    PIB("PIB", "PIB"),
    THE_HINDU("The Hindu", "TH"),
    INDIAN_EXPRESS("Indian Express", "IE")
}

data class NewsArticle(
    val id: String,
    val source: NewsSource,
    val title: String,
    val summary: String,
    val publishedLabel: String,
    val gsPaper: String,
    val category: String,
    val articleUrl: String,
    val important: Boolean = true,
    val liveFeed: Boolean = false
)

data class SupportedLanguage(
    val name: String,
    val nativeName: String
)

val SUPPORTED_LANGUAGES = listOf(
    SupportedLanguage("Hindi", "हिन्दी"),
    SupportedLanguage("Tamil", "தமிழ்"),
    SupportedLanguage("Telugu", "తెలుగు"),
    SupportedLanguage("Marathi", "मराठी"),
    SupportedLanguage("Bengali", "বাংলা"),
    SupportedLanguage("Gujarati", "ગુજરાતી"),
    SupportedLanguage("Kannada", "ಕನ್ನಡ"),
    SupportedLanguage("Malayalam", "മലയാളം"),
    SupportedLanguage("Punjabi", "ਪੰਜਾਬੀ"),
    SupportedLanguage("Odia", "ଓଡ଼ିଆ"),
    SupportedLanguage("English", "English")
)

data class ChatMessage(
    val id: String,
    val fromUser: Boolean,
    val text: String,
    val translatedText: String? = null,
    val translatedLang: String? = null,
    val isStreaming: Boolean = false
)

sealed interface UiState<out T> {
    data object Idle : UiState<Nothing>
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class SponsoredAdItem(
    val id: String,
    val headline: String,
    val body: String,
    val ctaLabel: String,
    val advertiser: String,
    val tag: String
)

val SAMPLE_SPONSORED_ADS = listOf(
    SponsoredAdItem(
        id = "ad_test_series",
        headline = "All-India Prelims Mock Test Series 2027",
        body = "Full-length GS & CSAT simulations with detailed AIR analytics and bilingual explanations.",
        ctaLabel = "Explore Plans",
        advertiser = "CivicEdge Academy",
        tag = "Sponsored"
    ),
    SponsoredAdItem(
        id = "ad_notes_pack",
        headline = "Handwritten GS I–IV Revision Compendium",
        body = "Updated with Budget highlights, Economic Survey tables, and Supreme Court landmark verdicts.",
        ctaLabel = "Preview Sample",
        advertiser = "Sovereign Press",
        tag = "Sponsored"
    ),
    SponsoredAdItem(
        id = "ad_mentor_cohort",
        headline = "Daily Mains Answer Writing Mentorship",
        body = "Submit 2 answers every morning and receive evaluated feedback within 24 hours.",
        ctaLabel = "Learn More",
        advertiser = "BureauPrep Mentors",
        tag = "Sponsored"
    )
)
