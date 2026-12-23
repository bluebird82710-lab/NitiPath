package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.TranslationEntry
import com.example.data.PyqBank
import com.example.data.PyqQuestion
import com.example.ui.components.GsPaperChip
import com.example.ui.components.LanguageSelectorBar
import com.example.ui.components.StatTile
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.AntiqueGoldSoft
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.ErrorCrimsonBg
import com.example.ui.theme.InkNavy
import com.example.ui.theme.InkNavyDeep
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SuccessGreenBg
import kotlinx.coroutines.delay

private sealed interface QuizPhase {
    data object Setup : QuizPhase
    data object Active : QuizPhase
    data object Summary : QuizPhase
    data class Review(val mistakesOnly: Boolean) : QuizPhase
}

private val QUIZ_COUNTS = listOf(5, 10, 15, 0) // 0 = All matched

@Composable
fun PyqQuizMode(
    dailyQuestions: List<PyqQuestion>,
    bestScorePercent: Int,
    quizzesCompleted: Int,
    selectedLanguage: String,
    translations: Map<String, TranslationEntry>,
    bookmarkedIds: Set<String>,
    onSelectLanguage: (String) -> Unit,
    onAnswerQuestion: (PyqQuestion, Int) -> Unit,
    onTranslateQuestion: (PyqQuestion) -> Unit,
    onToggleBookmark: (PyqQuestion, Boolean) -> Unit,
    onAskMentorWhy: (PyqQuestion) -> Unit,
    onQuizCompleted: (QuizScoreSummary) -> Unit,
    headerContent: @Composable () -> Unit
) {
    var phase by remember { mutableStateOf<QuizPhase>(QuizPhase.Setup) }
    var selectedSubject by remember { mutableStateOf("All") }
    var selectedYearRange by remember { mutableStateOf("All (2001–2025)") }
    var selectedCount by remember { mutableIntStateOf(5) }
    var negativeMarking by remember { mutableStateOf(true) }
    var shuffleQuestions by remember { mutableStateOf(true) }

    var quizQuestions by remember { mutableStateOf<List<PyqQuestion>>(emptyList()) }
    var currentIndex by remember { mutableIntStateOf(0) }
    val quizAnswers = remember { mutableStateMapOf<String, Int>() }
    var elapsedSeconds by remember { mutableIntStateOf(0) }
    var currentStreak by remember { mutableIntStateOf(0) }
    var bestStreak by remember { mutableIntStateOf(0) }
    var lastSummary by remember { mutableStateOf<QuizScoreSummary?>(null) }
    var showExitConfirm by remember { mutableStateOf(false) }

    val matchedPool = remember(selectedSubject, selectedYearRange) {
        PyqBank.filter(selectedSubject, selectedYearRange)
    }

    // Active quiz elapsed timer
    LaunchedEffect(phase) {
        if (phase is QuizPhase.Active) {
            while (true) {
                delay(1000L)
                elapsedSeconds += 1
            }
        }
    }

    fun startQuiz(pool: List<PyqQuestion>, shuffle: Boolean) {
        if (pool.isEmpty()) return
        val prepared = if (shuffle) pool.shuffled() else pool
        quizQuestions = prepared
        currentIndex = 0
        quizAnswers.clear()
        elapsedSeconds = 0
        currentStreak = 0
        bestStreak = 0
        lastSummary = null
        phase = QuizPhase.Active
    }

    fun computeAndFinishQuiz() {
        val total = quizQuestions.size.coerceAtLeast(1)
        val correct = quizQuestions.count { quizAnswers[it.id] == it.correctIndex }
        val wrong = quizQuestions.count { q ->
            val a = quizAnswers[q.id]
            a != null && a != q.correctIndex
        }
        val skipped = quizQuestions.count { !quizAnswers.containsKey(it.id) }
        val accuracy = ((correct * 100f) / total).toInt()
        val netMarks = if (negativeMarking) (correct * 2.0) - (wrong * (2.0 / 3.0)) else correct.toDouble()
        val maxMarks = if (negativeMarking) total * 2.0 else total.toDouble()
        val isNewBest = accuracy > bestScorePercent && correct > 0
        val breakdown = quizQuestions
            .groupBy { it.subject }
            .entries
            .map { (subj, list) ->
                SubjectBreakdown(
                    subject = subj,
                    correct = list.count { quizAnswers[it.id] == it.correctIndex },
                    total = list.size
                )
            }
            .sortedBy { it.subject }

        val summary = QuizScoreSummary(
            total = quizQuestions.size,
            correct = correct,
            wrong = wrong,
            skipped = skipped,
            accuracyPercent = accuracy,
            netMarks = netMarks,
            maxMarks = maxMarks,
            negativeMarking = negativeMarking,
            elapsedSeconds = elapsedSeconds,
            isNewBest = isNewBest,
            bestStreak = bestStreak,
            subjectStats = breakdown
        )
        lastSummary = summary
        phase = QuizPhase.Summary
        onQuizCompleted(summary)
    }

    when (val currentPhase = phase) {
        QuizPhase.Setup -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 720.dp),
                    contentPadding = PaddingValues(top = 12.dp, bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item { headerContent() }
                    item {
                        QuizSetupContent(
                            dailyCount = dailyQuestions.size,
                            matchedCount = matchedPool.size,
                            selectedSubject = selectedSubject,
                            selectedYearRange = selectedYearRange,
                            selectedCount = selectedCount,
                            negativeMarking = negativeMarking,
                            shuffleQuestions = shuffleQuestions,
                            bestScorePercent = bestScorePercent,
                            quizzesCompleted = quizzesCompleted,
                            onSelectSubject = { selectedSubject = it },
                            onSelectYearRange = { selectedYearRange = it },
                            onSelectCount = { selectedCount = it },
                            onToggleNegativeMarking = { negativeMarking = it },
                            onToggleShuffle = { shuffleQuestions = it },
                            onStartDailyQuickQuiz = { startQuiz(dailyQuestions, shuffle = false) },
                            onStartCustomQuiz = {
                                val target = if (selectedCount <= 0) matchedPool.size
                                else selectedCount.coerceAtMost(matchedPool.size)
                                val base = if (shuffleQuestions) matchedPool.shuffled() else matchedPool
                                startQuiz(base.take(target), shuffle = false)
                            }
                        )
                    }
                }
            }
        }

        QuizPhase.Active -> {
            val question = quizQuestions.getOrNull(currentIndex)
            if (question != null) {
                BackHandler {
                    if (quizAnswers.isNotEmpty()) showExitConfirm = true else phase = QuizPhase.Setup
                }
                QuizActiveContent(
                    questions = quizQuestions,
                    currentIndex = currentIndex,
                    question = question,
                    answers = quizAnswers,
                    elapsedSeconds = elapsedSeconds,
                    negativeMarking = negativeMarking,
                    currentStreak = currentStreak,
                    selectedLanguage = selectedLanguage,
                    translation = translations[question.id],
                    isBookmarked = bookmarkedIds.contains(question.id),
                    onExitClick = {
                        if (quizAnswers.isNotEmpty()) showExitConfirm = true else phase = QuizPhase.Setup
                    },
                    onSelectLanguage = onSelectLanguage,
                    onJumpTo = { idx -> currentIndex = idx },
                    onPickOption = { optIdx ->
                        if (!quizAnswers.containsKey(question.id)) {
                            quizAnswers[question.id] = optIdx
                            if (optIdx == question.correctIndex) {
                                currentStreak += 1
                                if (currentStreak > bestStreak) bestStreak = currentStreak
                            } else {
                                currentStreak = 0
                            }
                            onAnswerQuestion(question, optIdx)
                        }
                    },
                    onTranslate = { onTranslateQuestion(question) },
                    onToggleBookmark = { onToggleBookmark(question, bookmarkedIds.contains(question.id)) },
                    onAskMentor = { onAskMentorWhy(question) },
                    onPrev = { if (currentIndex > 0) currentIndex -= 1 },
                    onNextOrFinish = {
                        if (currentIndex < quizQuestions.lastIndex) {
                            currentIndex += 1
                        } else {
                            computeAndFinishQuiz()
                        }
                    },
                    onFinishEarly = { computeAndFinishQuiz() }
                )
            }
        }

        QuizPhase.Summary -> {
            val summary = lastSummary
            if (summary != null) {
                BackHandler { phase = QuizPhase.Setup }
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 720.dp),
                        contentPadding = PaddingValues(top = 12.dp, bottom = 28.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        item { headerContent() }
                        item {
                            QuizSummaryContent(
                                summary = summary,
                                onReviewMistakes = { phase = QuizPhase.Review(mistakesOnly = true) },
                                onReviewAll = { phase = QuizPhase.Review(mistakesOnly = false) },
                                onRetryQuiz = { startQuiz(quizQuestions, shuffle = false) },
                                onNewQuiz = { phase = QuizPhase.Setup }
                            )
                        }
                    }
                }
            }
        }

        is QuizPhase.Review -> {
            val itemsToReview = remember(currentPhase.mistakesOnly, quizQuestions, quizAnswers.size) {
                if (currentPhase.mistakesOnly) {
                    quizQuestions.filter { quizAnswers[it.id] != it.correctIndex }
                } else {
                    quizQuestions
                }
            }
            QuizReviewContent(
                title = if (currentPhase.mistakesOnly) "Mistakes & Skipped" else "Complete Answer Key",
                questions = itemsToReview,
                answers = quizAnswers,
                selectedLanguage = selectedLanguage,
                translations = translations,
                onTranslateQuestion = onTranslateQuestion,
                onAskMentorWhy = onAskMentorWhy,
                onBackToSummary = { phase = QuizPhase.Summary }
            )
        }
    }

    if (showExitConfirm) {
        AlertDialog(
            onDismissRequest = { showExitConfirm = false },
            title = { Text("End quiz now?") },
            text = {
                Text("You've answered ${quizAnswers.size} of ${quizQuestions.size} questions. You can view your score summary now or exit to setup.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showExitConfirm = false
                        computeAndFinishQuiz()
                    },
                    modifier = Modifier.testTag("quiz_exit_finish_now")
                ) {
                    Text("View Score")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showExitConfirm = false
                        phase = QuizPhase.Setup
                    }
                ) {
                    Text("Discard")
                }
            }
        )
    }
}

@Composable
private fun QuizSetupContent(
    dailyCount: Int,
    matchedCount: Int,
    selectedSubject: String,
    selectedYearRange: String,
    selectedCount: Int,
    negativeMarking: Boolean,
    shuffleQuestions: Boolean,
    bestScorePercent: Int,
    quizzesCompleted: Int,
    onSelectSubject: (String) -> Unit,
    onSelectYearRange: (String) -> Unit,
    onSelectCount: (Int) -> Unit,
    onToggleNegativeMarking: (Boolean) -> Unit,
    onToggleShuffle: (Boolean) -> Unit,
    onStartDailyQuickQuiz: () -> Unit,
    onStartCustomQuiz: () -> Unit
) {
    val effectiveCount = if (selectedCount <= 0) matchedCount else selectedCount.coerceAtMost(matchedCount)

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Stats Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            StatTile(
                value = "$bestScorePercent%",
                label = "Best Score",
                accent = if (bestScorePercent >= 60) SuccessGreen else AntiqueGold,
                modifier = Modifier.weight(1f)
            )
            StatTile(
                value = "$quizzesCompleted",
                label = "Quizzes Done",
                accent = InkNavy,
                modifier = Modifier.weight(1f)
            )
            StatTile(
                value = "${PyqBank.allQuestions.size}",
                label = "PYQ Archive",
                accent = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f)
            )
        }

        // Quick-start Daily Quiz Hero Card
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = InkNavy,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(shape = RoundedCornerShape(8.dp), color = AntiqueGold) {
                        Icon(
                            imageVector = Icons.Filled.Quiz,
                            contentDescription = null,
                            tint = InkNavyDeep,
                            modifier = Modifier
                                .padding(6.dp)
                                .size(18.dp)
                        )
                    }
                    Text(
                        text = "Today's Quick Quiz",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )
                }
                Text(
                    text = "Attempt $dailyCount curated Prelims PYQs with instant answer checking, live score tracking, and UPSC concept notes.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.8f)
                )
                Button(
                    onClick = onStartDailyQuickQuiz,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AntiqueGold,
                        contentColor = InkNavyDeep
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("start_daily_quiz_button")
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Start $dailyCount-Question Quiz", fontWeight = FontWeight.Bold)
                }
            }
        }

        // Custom Quiz Builder Card
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            Column(
                modifier = Modifier.padding(vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                    Text(
                        text = "Custom PYQ Quiz",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "Pick your year era, subject, and marking rules.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Year Range
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(PyqBank.yearRanges) { range ->
                        FilterChip(
                            selected = selectedYearRange == range,
                            onClick = { onSelectYearRange(range) },
                            label = { Text(range) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }

                // Subject
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(PyqBank.subjects) { subject ->
                        FilterChip(
                            selected = selectedSubject == subject,
                            onClick = { onSelectSubject(subject) },
                            label = { Text(subject) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }

                // Question count
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QUIZ_COUNTS.forEach { count ->
                        val label = if (count == 0) "All ($matchedCount)" else "$count Qs"
                        FilterChip(
                            selected = selectedCount == count,
                            onClick = { onSelectCount(count) },
                            label = { Text(label, maxLines = 1) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }

                // Toggles
                Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("UPSC Marking (+2 / -0.66)", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            Text("Include 1/3rd negative marking", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = negativeMarking,
                            onCheckedChange = onToggleNegativeMarking,
                            colors = SwitchDefaults.colors(checkedTrackColor = InkNavy),
                            modifier = Modifier.testTag("toggle_negative_marking")
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Shuffle Questions", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            Text("Randomize order every attempt", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = shuffleQuestions,
                            onCheckedChange = onToggleShuffle,
                            colors = SwitchDefaults.colors(checkedTrackColor = InkNavy),
                            modifier = Modifier.testTag("toggle_shuffle_quiz")
                        )
                    }
                }

                Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                    Button(
                        onClick = onStartCustomQuiz,
                        enabled = matchedCount > 0,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = InkNavy,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .testTag("start_custom_quiz_button")
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (matchedCount == 0) "No Questions Match Filter" else "Start Custom Quiz ($effectiveCount Qs)",
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuizActiveContent(
    questions: List<PyqQuestion>,
    currentIndex: Int,
    question: PyqQuestion,
    answers: Map<String, Int>,
    elapsedSeconds: Int,
    negativeMarking: Boolean,
    currentStreak: Int,
    selectedLanguage: String,
    translation: TranslationEntry?,
    isBookmarked: Boolean,
    onExitClick: () -> Unit,
    onSelectLanguage: (String) -> Unit,
    onJumpTo: (Int) -> Unit,
    onPickOption: (Int) -> Unit,
    onTranslate: () -> Unit,
    onToggleBookmark: () -> Unit,
    onAskMentor: () -> Unit,
    onPrev: () -> Unit,
    onNextOrFinish: () -> Unit,
    onFinishEarly: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val chosenOption = answers[question.id]
    val answered = chosenOption != null
    val correctCount = questions.count { answers[it.id] == it.correctIndex }
    val wrongCount = questions.count { q -> val a = answers[q.id]; a != null && a != q.correctIndex }
    val liveMarks = if (negativeMarking) (correctCount * 2.0) - (wrongCount * (2.0 / 3.0)) else correctCount.toDouble()
    val answeredCount = answers.size
    var showTranslation by remember(question.id, translation?.text) {
        mutableStateOf(!translation?.text.isNullOrBlank())
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(top = 8.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top HUD bar
            item {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = onExitClick,
                                modifier = Modifier.testTag("quiz_close_button")
                            ) {
                                Icon(Icons.Filled.Close, contentDescription = "Exit quiz")
                            }
                            Text(
                                text = "Q ${currentIndex + 1} / ${questions.size}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Elapsed timer
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Timer,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = formatQuizDuration(elapsedSeconds),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            // Live score pill
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = AntiqueGoldSoft,
                                modifier = Modifier.testTag("quiz_live_score")
                            ) {
                                Text(
                                    text = if (negativeMarking) "${formatMarks(liveMarks)} pts" else "$correctCount/$answeredCount",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = InkNavyDeep,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }

                    LinearProgressIndicator(
                        progress = { answeredCount.toFloat() / questions.size.coerceAtLeast(1) },
                        color = AntiqueGold,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(4.dp))
                    )

                    if (currentStreak >= 2) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.LocalFireDepartment,
                                contentDescription = null,
                                tint = AntiqueGold,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "$currentStreak in a row!",
                                style = MaterialTheme.typography.labelSmall,
                                color = AntiqueGold,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Question Navigator Pills
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    itemsIndexed(questions, key = { _, q -> "pill_${q.id}" }) { idx, q ->
                        val ans = answers[q.id]
                        val isCurrent = idx == currentIndex
                        val pillBg = when {
                            ans == q.correctIndex -> SuccessGreen
                            ans != null -> ErrorCrimson
                            isCurrent -> InkNavy
                            else -> MaterialTheme.colorScheme.surface
                        }
                        val pillFg = if (ans != null || isCurrent) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                        val border = if (isCurrent) BorderStroke(2.dp, AntiqueGold) else BorderStroke(1.dp, MaterialTheme.colorScheme.outline)

                        Surface(
                            shape = CircleShape,
                            color = pillBg,
                            border = border,
                            modifier = Modifier
                                .size(48.dp)
                                .clickable { onJumpTo(idx) }
                                .testTag("quiz_pill_$idx")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "${idx + 1}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = pillFg,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            // Active Question Card
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .testTag("quiz_active_card")
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                GsPaperChip("UPSC ${question.year}")
                                GsPaperChip(question.subject)
                                GsPaperChip(question.difficulty)
                            }
                            IconButton(onClick = onToggleBookmark) {
                                Icon(
                                    imageVector = if (isBookmarked) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                                    contentDescription = if (isBookmarked) "Remove bookmark" else "Save PYQ",
                                    tint = if (isBookmarked) AntiqueGold else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        Text(
                            text = question.prompt,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                            question.options.forEachIndexed { optIdx, text ->
                                val isSelected = chosenOption == optIdx
                                val isCorrect = optIdx == question.correctIndex
                                val targetBg = when {
                                    answered && isCorrect -> SuccessGreenBg
                                    answered && isSelected && !isCorrect -> ErrorCrimsonBg
                                    else -> MaterialTheme.colorScheme.background
                                }
                                val targetBorder = when {
                                    answered && isCorrect -> SuccessGreen
                                    answered && isSelected && !isCorrect -> ErrorCrimson
                                    else -> MaterialTheme.colorScheme.outline
                                }
                                val bgColor by animateColorAsState(
                                    targetValue = targetBg,
                                    animationSpec = spring(),
                                    label = "opt_bg"
                                )
                                val borderColor by animateColorAsState(
                                    targetValue = targetBorder,
                                    animationSpec = spring(),
                                    label = "opt_border"
                                )
                                val textColor = when {
                                    answered && isCorrect -> SuccessGreen
                                    answered && isSelected && !isCorrect -> ErrorCrimson
                                    else -> MaterialTheme.colorScheme.onSurface
                                }

                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = bgColor,
                                    border = BorderStroke(
                                        width = if (answered && (isCorrect || isSelected)) 1.5.dp else 1.dp,
                                        color = borderColor
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 52.dp)
                                        .clickable(enabled = !answered) {
                                            haptic.performHapticFeedback(
                                                if (optIdx == question.correctIndex) HapticFeedbackType.TextHandleMove
                                                else HapticFeedbackType.LongPress
                                            )
                                            onPickOption(optIdx)
                                        }
                                        .testTag("quiz_opt_$optIdx")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (answered && (isCorrect || isSelected)) borderColor
                                                    else MaterialTheme.colorScheme.surfaceVariant
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "${('A' + optIdx)}",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (answered && (isCorrect || isSelected)) Color.White
                                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        Text(
                                            text = text,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = textColor,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (answered && isCorrect) {
                                            Icon(
                                                Icons.Filled.CheckCircle,
                                                contentDescription = "Correct option",
                                                tint = SuccessGreen,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        } else if (answered && isSelected) {
                                            Icon(
                                                Icons.Filled.Cancel,
                                                contentDescription = "Incorrect option",
                                                tint = ErrorCrimson,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Instant answer verdict & explanation
                        AnimatedVisibility(visible = answered) {
                            val isRight = chosenOption == question.correctIndex
                            val verdictBg = if (isRight) SuccessGreenBg else ErrorCrimsonBg
                            val verdictFg = if (isRight) SuccessGreen else ErrorCrimson
                            val verdictText = when {
                                isRight && negativeMarking -> "Correct! +2.00 marks"
                                isRight -> "Correct Answer!"
                                negativeMarking -> "Incorrect · -0.66 marks (Answer: ${('A' + question.correctIndex)})"
                                else -> "Not quite — Correct answer is ${('A' + question.correctIndex)}"
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = verdictBg,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("quiz_verdict_banner")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (isRight) Icons.Filled.CheckCircle else Icons.Filled.Cancel,
                                            contentDescription = null,
                                            tint = verdictFg,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = verdictText,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = verdictFg,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }

                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = AntiqueGoldSoft.copy(alpha = 0.55f),
                                    border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.4f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(Icons.Filled.Lightbulb, contentDescription = null, tint = InkNavy, modifier = Modifier.size(16.dp))
                                            Text("Official Concept Note", style = MaterialTheme.typography.labelLarge, color = InkNavyDeep)
                                        }
                                        Text(question.explanation, style = MaterialTheme.typography.bodySmall, color = InkNavy)
                                        Text("Exam Tip: ${question.examTip}", style = MaterialTheme.typography.labelSmall, color = InkNavyDeep, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }

                        // Translation block
                        AnimatedVisibility(visible = translation != null && (translation.isLoading || translation.error != null || showTranslation)) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    when {
                                        translation?.isLoading == true -> Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                            Text("Translating into ${translation.language}...", style = MaterialTheme.typography.bodySmall)
                                        }
                                        translation?.error != null -> Text(
                                            text = "Translation error: ${translation.error}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = ErrorCrimson
                                        )
                                        !translation?.text.isNullOrBlank() -> Text(
                                            text = translation!!.text,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    if (!translation?.text.isNullOrBlank() && translation?.language == selectedLanguage) {
                                        showTranslation = !showTranslation
                                    } else {
                                        onTranslate()
                                        showTranslation = true
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Filled.Translate, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Translate ($selectedLanguage)", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = onAskMentor,
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Ask Why")
                            }
                        }
                    }
                }
            }

            // Navigation Controls
            item {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onPrev,
                            enabled = currentIndex > 0,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 50.dp)
                                .testTag("quiz_prev_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Previous")
                        }
                        val isLast = currentIndex == questions.lastIndex
                        Button(
                            onClick = onNextOrFinish,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isLast) AntiqueGold else InkNavy,
                                contentColor = if (isLast) InkNavyDeep else Color.White
                            ),
                            modifier = Modifier
                                .weight(1.3f)
                                .heightIn(min = 50.dp)
                                .testTag("quiz_next_button")
                        ) {
                            Text(
                                text = when {
                                    isLast -> "Finish Quiz"
                                    answered -> "Next Question"
                                    else -> "Skip"
                                },
                                fontWeight = FontWeight.Bold
                            )
                            if (!isLast) {
                                Spacer(Modifier.width(6.dp))
                                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                        }
                    }

                    if (answeredCount == questions.size && currentIndex != questions.lastIndex) {
                        Button(
                            onClick = onFinishEarly,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AntiqueGold,
                                contentColor = InkNavyDeep
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("quiz_submit_all_button")
                        ) {
                            Text("All Answered — View Score Summary", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            item {
                LanguageSelectorBar(
                    selectedLanguage = selectedLanguage,
                    onSelectLanguage = onSelectLanguage
                )
            }
        }
    }
}
