package com.example

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AiRepository
import com.example.data.ChatMessage
import com.example.data.FirestoreRepository
import com.example.data.NewsArticle
import com.example.data.NewsRepository
import com.example.data.PyqBank
import com.example.data.PyqQuestion
import com.example.data.QuestionAttempt
import com.example.data.SavedBookmark
import com.example.data.UiState
import com.example.data.UserProfile
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.UUID

data class TranslationEntry(
    val language: String,
    val text: String,
    val isLoading: Boolean = false,
    val error: String? = null
)

class MainViewModel(
    private val uid: String,
    private val firestoreRepository: FirestoreRepository,
    private val newsRepository: NewsRepository = NewsRepository(),
    private val aiRepository: AiRepository = AiRepository()
) : ViewModel() {

    val profileState: StateFlow<UiState<UserProfile?>> =
        firestoreRepository.observeProfile(uid)
            .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                emit(UiState.Error((fsError ?: error).message ?: "Failed to load profile"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val attemptsState: StateFlow<UiState<List<QuestionAttempt>>> =
        firestoreRepository.observeAttempts(uid)
            .map<List<QuestionAttempt>, UiState<List<QuestionAttempt>>> { UiState.Success(it) }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                emit(UiState.Error((fsError ?: error).message ?: "Failed to load attempts"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val bookmarksState: StateFlow<UiState<List<SavedBookmark>>> =
        firestoreRepository.observeBookmarks(uid)
            .map<List<SavedBookmark>, UiState<List<SavedBookmark>>> { UiState.Success(it) }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                emit(UiState.Error((fsError ?: error).message ?: "Failed to load bookmarks"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    // Current Affairs feed
    private val _newsArticles = MutableStateFlow<List<NewsArticle>>(NewsRepository.curatedImportantArticles)
    val newsArticles: StateFlow<List<NewsArticle>> = _newsArticles.asStateFlow()

    private val _isNewsLive = MutableStateFlow(false)
    val isNewsLive: StateFlow<Boolean> = _isNewsLive.asStateFlow()

    private val _isNewsLoading = MutableStateFlow(false)
    val isNewsLoading: StateFlow<Boolean> = _isNewsLoading.asStateFlow()

    // Language preference (mirrors profile when loaded)
    private val _selectedLanguage = MutableStateFlow("Hindi")
    val selectedLanguage: StateFlow<String> = _selectedLanguage.asStateFlow()

    // Translation cache keyed by article or question ID
    private val _translations = MutableStateFlow<Map<String, TranslationEntry>>(emptyMap())
    val translations: StateFlow<Map<String, TranslationEntry>> = _translations.asStateFlow()

    // AI Exam briefs keyed by article ID
    private val _examBriefs = MutableStateFlow<Map<String, TranslationEntry>>(emptyMap())
    val examBriefs: StateFlow<Map<String, TranslationEntry>> = _examBriefs.asStateFlow()

    // Daily PYQ selection (seeded by day of year so every day rotates fresh questions across 25 years)
    private val daySeed: Int = Calendar.getInstance().let {
        it.get(Calendar.DAY_OF_YEAR) + it.get(Calendar.YEAR) * 366
    }
    val dailyDrillQuestions: List<PyqQuestion> = PyqBank.getDailyDrill(daySeed, count = 5)

    // Session answers keyed by questionId for immediate snappy feedback
    private val _sessionSelections = MutableStateFlow<Map<String, Int>>(emptyMap())
    val sessionSelections: StateFlow<Map<String, Int>> = _sessionSelections.asStateFlow()

    // Toast / snackbar status message
    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    // Mentor Chat
    private val _chatMessages = MutableStateFlow(
        listOf(
            ChatMessage(
                id = "welcome_01",
                fromUser = false,
                text = "Welcome to NitiPath Mentor! Ask any UPSC Prelims or Mains doubt, request a custom practice MCQ, or explore today's PIB, The Hindu, and Indian Express topics."
            )
        )
    )
    val chatMessages: StateFlow<List<ChatMessage>> = _chatMessages.asStateFlow()

    private val _isMentorBusy = MutableStateFlow(false)
    val isMentorBusy: StateFlow<Boolean> = _isMentorBusy.asStateFlow()

    // Pending prompt injected from another tab (e.g. "Ask Mentor Why")
    private val _pendingMentorTabTrigger = MutableStateFlow(0)
    val pendingMentorTabTrigger: StateFlow<Int> = _pendingMentorTabTrigger.asStateFlow()

    init {
        viewModelScope.launch {
            firestoreRepository.ensureUserProfile()
        }
        viewModelScope.launch {
            profileState.collect { state ->
                if (state is UiState.Success && state.data != null) {
                    val lang = state.data.preferredLanguage
                    if (lang.isNotBlank()) _selectedLanguage.value = lang
                }
            }
        }
        refreshNews()
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun refreshNews() {
        if (_isNewsLoading.value) return
        viewModelScope.launch {
            _isNewsLoading.value = true
            val (articles, live) = newsRepository.fetchCurrentAffairs()
            _newsArticles.value = articles
            _isNewsLive.value = live
            _isNewsLoading.value = false
        }
    }

    fun setLanguage(language: String, targetYear: Int? = null) {
        _selectedLanguage.value = language
        val currentYear = targetYear
            ?: ((profileState.value as? UiState.Success)?.data?.targetExamYear?.toInt() ?: 2027)
        viewModelScope.launch {
            val res = firestoreRepository.updatePreferences(language, currentYear)
            if (res.isSuccess) {
                _statusMessage.value = "Translation language set to $language"
            } else {
                _statusMessage.value = "Saved locally; sync failed: ${res.exceptionOrNull()?.localizedMessage ?: "Retry"}"
            }
        }
    }

    fun setTargetYear(year: Int) {
        viewModelScope.launch {
            val res = firestoreRepository.updatePreferences(_selectedLanguage.value, year)
            if (res.isSuccess) {
                _statusMessage.value = "Target exam year updated to $year"
            } else {
                _statusMessage.value = "Couldn't update year: ${res.exceptionOrNull()?.localizedMessage ?: "Retry"}"
            }
        }
    }

    fun answerQuestion(question: PyqQuestion, selectedOption: Int) {
        _sessionSelections.update { it + (question.id to selectedOption) }
        val profile = (profileState.value as? UiState.Success)?.data
        viewModelScope.launch {
            val result = firestoreRepository.recordAttempt(question, selectedOption, profile)
            if (result.isFailure) {
                _statusMessage.value = "Answer checked, cloud sync pending: ${result.exceptionOrNull()?.localizedMessage ?: ""}"
            }
        }
    }

    fun translateQuestion(question: PyqQuestion) {
        val targetLang = _selectedLanguage.value
        val key = question.id
        if (targetLang.equals("English", ignoreCase = true)) {
            _statusMessage.value = "Already in English. Choose another language to translate."
            return
        }
        val existing = _translations.value[key]
        if (existing?.isLoading == true) return

        val textToTranslate = buildString {
            appendLine("Q (${question.year}): ${question.prompt}")
            question.options.forEachIndexed { idx, opt ->
                appendLine("${('A' + idx)}. $opt")
            }
            appendLine()
            append("Explanation: ${question.explanation}")
        }
        viewModelScope.launch {
            _translations.update { it + (key to TranslationEntry(targetLang, "", isLoading = true)) }
            val result = aiRepository.translateText(textToTranslate, targetLang)
            result.onSuccess { translated ->
                _translations.update { it + (key to TranslationEntry(targetLang, translated, isLoading = false)) }
            }.onFailure { err ->
                val msg = err.localizedMessage ?: "Translation unavailable."
                _translations.update { it + (key to TranslationEntry(targetLang, "", isLoading = false, error = msg)) }
            }
        }
    }

    fun translateArticle(article: NewsArticle) {
        val targetLang = _selectedLanguage.value
        val key = article.id
        if (targetLang.equals("English", ignoreCase = true)) {
            _statusMessage.value = "Already in English. Pick Hindi or another regional language."
            return
        }
        if (_translations.value[key]?.isLoading == true) return

        val sourceText = "${article.title}\n\n${article.summary}"
        viewModelScope.launch {
            _translations.update { it + (key to TranslationEntry(targetLang, "", isLoading = true)) }
            val result = aiRepository.translateText(sourceText, targetLang)
            result.onSuccess { translated ->
                _translations.update { it + (key to TranslationEntry(targetLang, translated, isLoading = false)) }
            }.onFailure { err ->
                val msg = err.localizedMessage ?: "Translation failed."
                _translations.update { it + (key to TranslationEntry(targetLang, "", isLoading = false, error = msg)) }
            }
        }
    }

    fun generateArticleBrief(article: NewsArticle) {
        val targetLang = _selectedLanguage.value
        val key = article.id
        if (_examBriefs.value[key]?.isLoading == true) return
        viewModelScope.launch {
            _examBriefs.update { it + (key to TranslationEntry(targetLang, "", isLoading = true)) }
            val result = aiRepository.generateExamBrief(article, targetLang)
            result.onSuccess { brief ->
                _examBriefs.update { it + (key to TranslationEntry(targetLang, brief, isLoading = false)) }
            }.onFailure { err ->
                val msg = err.localizedMessage ?: "Could not generate brief."
                _examBriefs.update { it + (key to TranslationEntry(targetLang, "", isLoading = false, error = msg)) }
            }
        }
    }

    fun toggleArticleBookmark(article: NewsArticle, currentlySaved: Boolean) {
        viewModelScope.launch {
            if (currentlySaved) {
                val res = firestoreRepository.removeBookmark(article.id)
                _statusMessage.value = if (res.isSuccess) "Removed from Saved" else "Couldn't remove bookmark"
            } else {
                val translation = _translations.value[article.id]
                val res = firestoreRepository.saveBookmark(
                    bookmarkIdRaw = article.id,
                    itemType = "ARTICLE",
                    title = article.title,
                    summary = article.summary,
                    source = article.source.displayName,
                    gsPaper = article.gsPaper,
                    articleUrl = article.articleUrl,
                    translatedText = translation?.text?.takeIf { it.isNotBlank() },
                    translatedLang = translation?.language?.takeIf { !translation.text.isBlank() }
                )
                _statusMessage.value = if (res.isSuccess) "Saved to cloud revision notes" else "Save failed: ${res.exceptionOrNull()?.localizedMessage ?: ""}"
            }
        }
    }

    fun toggleQuestionBookmark(question: PyqQuestion, currentlySaved: Boolean) {
        viewModelScope.launch {
            if (currentlySaved) {
                val res = firestoreRepository.removeBookmark(question.id)
                _statusMessage.value = if (res.isSuccess) "Removed from Saved" else "Couldn't remove bookmark"
            } else {
                val translation = _translations.value[question.id]
                val summary = "Answer: ${('A' + question.correctIndex)}. ${question.options[question.correctIndex]}\n\n${question.explanation}"
                val res = firestoreRepository.saveBookmark(
                    bookmarkIdRaw = question.id,
                    itemType = "QUESTION",
                    title = question.prompt,
                    summary = summary,
                    source = "UPSC ${question.year}",
                    gsPaper = question.subject,
                    translatedText = translation?.text?.takeIf { it.isNotBlank() },
                    translatedLang = translation?.language?.takeIf { !translation.text.isBlank() }
                )
                _statusMessage.value = if (res.isSuccess) "PYQ bookmarked for revision" else "Save failed: ${res.exceptionOrNull()?.localizedMessage ?: ""}"
            }
        }
    }

    fun removeBookmarkById(bookmarkId: String) {
        viewModelScope.launch {
            val res = firestoreRepository.removeBookmark(bookmarkId)
            _statusMessage.value = if (res.isSuccess) "Deleted note" else "Delete failed"
        }
    }

    fun askMentor(questionText: String, switchToTab: Boolean = false) {
        val trimmed = questionText.trim()
        if (trimmed.isBlank() || _isMentorBusy.value) return
        if (switchToTab) _pendingMentorTabTrigger.update { it + 1 }

        val userMsgId = "u_${UUID.randomUUID().toString().take(8)}"
        val aiMsgId = "a_${UUID.randomUUID().toString().take(8)}"
        _chatMessages.update {
            it + ChatMessage(userMsgId, fromUser = true, text = trimmed) +
                ChatMessage(aiMsgId, fromUser = false, text = "", isStreaming = true)
        }
        _isMentorBusy.value = true

        val lang = _selectedLanguage.value
        viewModelScope.launch {
            try {
                aiRepository.streamMentorAnswer(trimmed, lang).collect { partial ->
                    _chatMessages.update { list ->
                        list.map { msg ->
                            if (msg.id == aiMsgId) msg.copy(text = partial, isStreaming = true) else msg
                        }
                    }
                }
                _chatMessages.update { list ->
                    list.map { msg ->
                        if (msg.id == aiMsgId) msg.copy(isStreaming = false) else msg
                    }
                }
            } catch (e: TimeoutCancellationException) {
                _chatMessages.update { list ->
                    list.map { msg ->
                        if (msg.id == aiMsgId) {
                            msg.copy(text = "Response timed out. Please try again.", isStreaming = false)
                        } else msg
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _chatMessages.update { list ->
                    list.map { msg ->
                        if (msg.id == aiMsgId) {
                            msg.copy(
                                text = "Could not reach NitiPath Mentor: ${e.localizedMessage ?: "Please check connection."}",
                                isStreaming = false
                            )
                        } else msg
                    }
                }
            } finally {
                _isMentorBusy.value = false
            }
        }
    }

    fun translateChatMessage(messageId: String) {
        val targetLang = _selectedLanguage.value
        if (targetLang.equals("English", ignoreCase = true)) {
            _statusMessage.value = "Select Hindi or another regional language first."
            return
        }
        val target = _chatMessages.value.firstOrNull { it.id == messageId } ?: return
        if (target.text.isBlank() || target.isStreaming) return
        viewModelScope.launch {
            val res = aiRepository.translateText(target.text, targetLang)
            res.onSuccess { translated ->
                _chatMessages.update { list ->
                    list.map { msg ->
                        if (msg.id == messageId) {
                            msg.copy(translatedText = translated, translatedLang = targetLang)
                        } else msg
                    }
                }
            }.onFailure { err ->
                _statusMessage.value = "Translation failed: ${err.localizedMessage ?: "Try again"}"
            }
        }
    }
}
