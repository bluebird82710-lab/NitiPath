package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.TranslationEntry
import com.example.data.PyqBank
import com.example.data.PyqQuestion
import com.example.data.SAMPLE_SPONSORED_ADS
import com.example.ui.components.AdPlacementCard
import com.example.ui.components.GsPaperChip
import com.example.ui.components.LanguageSelectorBar
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.AntiqueGoldSoft
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.ErrorCrimsonBg
import com.example.ui.theme.InkNavy
import com.example.ui.theme.InkNavyDeep
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SuccessGreenBg

@Composable
fun PyqScreen(
    dailyQuestions: List<PyqQuestion>,
    selectedAnswers: Map<String, Int>,
    selectedLanguage: String,
    translations: Map<String, TranslationEntry>,
    bookmarkedIds: Set<String>,
    bestScorePercent: Int = 0,
    quizzesCompleted: Int = 0,
    onSelectLanguage: (String) -> Unit,
    onAnswerQuestion: (PyqQuestion, Int) -> Unit,
    onTranslateQuestion: (PyqQuestion) -> Unit,
    onToggleBookmark: (PyqQuestion, Boolean) -> Unit,
    onAskMentorWhy: (PyqQuestion) -> Unit,
    onQuizCompleted: (QuizScoreSummary) -> Unit = {}
) {
    var modeIndex by remember { mutableIntStateOf(0) } // 0 = Quiz Mode, 1 = Daily Drill, 2 = 25-Year Bank
    var selectedSubject by remember { mutableStateOf("All") }
    var selectedYearRange by remember { mutableStateOf("All (2001–2025)") }

    val activeQuestions = remember(modeIndex, selectedSubject, selectedYearRange, dailyQuestions) {
        if (modeIndex == 1) dailyQuestions
        else PyqBank.filter(selectedSubject, selectedYearRange)
    }

    val dailySolved = dailyQuestions.count { selectedAnswers.containsKey(it.id) }
    val dailyCorrect = dailyQuestions.count { selectedAnswers[it.id] == it.correctIndex }

    val headerBlock: @Composable () -> Unit = {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "25-Year Prelims PYQs",
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "Interactive quiz mode, daily drill & authentic archive (2001–2025).",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 3),
                    onClick = { modeIndex = 0 },
                    selected = modeIndex == 0,
                    modifier = Modifier.testTag("pyq_mode_quiz")
                ) {
                    Text("Quiz", maxLines = 1)
                }
                SegmentedButton(
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 3),
                    onClick = { modeIndex = 1 },
                    selected = modeIndex == 1,
                    modifier = Modifier.testTag("pyq_mode_daily")
                ) {
                    Text("Daily (${dailyQuestions.size})", maxLines = 1)
                }
                SegmentedButton(
                    shape = SegmentedButtonDefaults.itemShape(index = 2, count = 3),
                    onClick = { modeIndex = 2 },
                    selected = modeIndex == 2,
                    modifier = Modifier.testTag("pyq_mode_archive")
                ) {
                    Text("Bank (${PyqBank.allQuestions.size})", maxLines = 1)
                }
            }
        }
    }

    if (modeIndex == 0) {
        PyqQuizMode(
            dailyQuestions = dailyQuestions,
            bestScorePercent = bestScorePercent,
            quizzesCompleted = quizzesCompleted,
            selectedLanguage = selectedLanguage,
            translations = translations,
            bookmarkedIds = bookmarkedIds,
            onSelectLanguage = onSelectLanguage,
            onAnswerQuestion = onAnswerQuestion,
            onTranslateQuestion = onTranslateQuestion,
            onToggleBookmark = onToggleBookmark,
            onAskMentorWhy = onAskMentorWhy,
            onQuizCompleted = onQuizCompleted,
            headerContent = headerBlock
        )
        return
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(top = 12.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    headerBlock()

                    if (modeIndex == 1) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.padding(horizontal = 16.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Today's Progress: $dailySolved / ${dailyQuestions.size}",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = "$dailyCorrect correct",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = SuccessGreen
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { dailySolved.toFloat() / dailyQuestions.size.coerceAtLeast(1) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(4.dp)),
                                    color = AntiqueGold,
                                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            if (modeIndex == 2) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(PyqBank.yearRanges) { range ->
                                FilterChip(
                                    selected = selectedYearRange == range,
                                    onClick = { selectedYearRange = range },
                                    label = { Text(range) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                            }
                        }
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(PyqBank.subjects) { subject ->
                                FilterChip(
                                    selected = selectedSubject == subject,
                                    onClick = { selectedSubject = subject },
                                    label = { Text(subject) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                    ),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                            }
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

            if (activeQuestions.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "No PYQs match this filter",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "Try choosing 'All' for subject or a wider year range.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                itemsIndexed(activeQuestions, key = { _, q -> q.id }) { idx, question ->
                    PyqQuestionCard(
                        index = idx + 1,
                        question = question,
                        chosenOption = selectedAnswers[question.id],
                        selectedLanguage = selectedLanguage,
                        translation = translations[question.id],
                        isBookmarked = bookmarkedIds.contains(question.id),
                        onChooseOption = { opt -> onAnswerQuestion(question, opt) },
                        onTranslate = { onTranslateQuestion(question) },
                        onToggleBookmark = { onToggleBookmark(question, bookmarkedIds.contains(question.id)) },
                        onAskMentor = { onAskMentorWhy(question) },
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    if (idx == 2) {
                        Spacer(Modifier.height(14.dp))
                        AdPlacementCard(
                            ad = SAMPLE_SPONSORED_ADS[1],
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PyqQuestionCard(
    index: Int,
    question: PyqQuestion,
    chosenOption: Int?,
    selectedLanguage: String,
    translation: TranslationEntry?,
    isBookmarked: Boolean,
    onChooseOption: (Int) -> Unit,
    onTranslate: () -> Unit,
    onToggleBookmark: () -> Unit,
    onAskMentor: () -> Unit,
    modifier: Modifier = Modifier
) {
    val answered = chosenOption != null
    var showTranslation by remember(question.id, translation?.text) {
        mutableStateOf(!translation?.text.isNullOrBlank())
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header badges + bookmark
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(shape = CircleShape, color = InkNavy) {
                        Text(
                            text = "$index",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    GsPaperChip("UPSC ${question.year}")
                    GsPaperChip(question.subject)
                }
                IconButton(
                    onClick = onToggleBookmark,
                    modifier = Modifier.testTag("bookmark_pyq_${question.id}")
                ) {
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

            // Options
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                question.options.forEachIndexed { optIdx, text ->
                    val isSelected = chosenOption == optIdx
                    val isCorrect = optIdx == question.correctIndex
                    val bgColor = when {
                        answered && isCorrect -> SuccessGreenBg
                        answered && isSelected && !isCorrect -> ErrorCrimsonBg
                        else -> MaterialTheme.colorScheme.background
                    }
                    val borderColor = when {
                        answered && isCorrect -> SuccessGreen
                        answered && isSelected && !isCorrect -> ErrorCrimson
                        else -> MaterialTheme.colorScheme.outline
                    }
                    val textColor = when {
                        answered && isCorrect -> SuccessGreen
                        answered && isSelected && !isCorrect -> ErrorCrimson
                        else -> MaterialTheme.colorScheme.onSurface
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = bgColor,
                        border = BorderStroke(if (answered && (isCorrect || isSelected)) 1.5.dp else 1.dp, borderColor),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clickable { onChooseOption(optIdx) }
                            .testTag("pyq_${question.id}_opt_$optIdx")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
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
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = "Correct option",
                                    tint = SuccessGreen,
                                    modifier = Modifier.size(18.dp)
                                )
                            } else if (answered && isSelected) {
                                Icon(
                                    imageVector = Icons.Filled.Cancel,
                                    contentDescription = "Incorrect option",
                                    tint = ErrorCrimson,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Explanation once answered
            AnimatedVisibility(visible = answered) {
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
                            Icon(
                                imageVector = Icons.Filled.Lightbulb,
                                contentDescription = null,
                                tint = InkNavy,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Answer: ${('A' + question.correctIndex)} · Official Concept Note",
                                style = MaterialTheme.typography.labelLarge,
                                color = InkNavyDeep
                            )
                        }
                        Text(
                            text = question.explanation,
                            style = MaterialTheme.typography.bodySmall,
                            color = InkNavy
                        )
                        Text(
                            text = "Exam Tip: ${question.examTip}",
                            style = MaterialTheme.typography.labelSmall,
                            color = InkNavyDeep,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            // Translated text block
            AnimatedVisibility(visible = translation != null && (translation.isLoading || translation.error != null || showTranslation)) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        when {
                            translation?.isLoading == true -> {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                    Text(
                                        text = "Translating into ${translation.language}...",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                            translation?.error != null -> {
                                Text(
                                    text = "Translation error: ${translation.error}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ErrorCrimson
                                )
                            }
                            !translation?.text.isNullOrBlank() -> {
                                Text(
                                    text = "${translation!!.language} Translation",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = translation.text,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                    }
                }
            }

            // Action Buttons (Translate + Ask Mentor)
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
                        .testTag("translate_pyq_${question.id}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Translate,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (showTranslation && !translation?.text.isNullOrBlank() && translation?.language == selectedLanguage) {
                            "Hide $selectedLanguage"
                        } else {
                            "Translate ($selectedLanguage)"
                        },
                        maxLines = 1
                    )
                }
                OutlinedButton(
                    onClick = onAskMentor,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("mentor_pyq_${question.id}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("Ask Why")
                }
            }
        }
    }
}
