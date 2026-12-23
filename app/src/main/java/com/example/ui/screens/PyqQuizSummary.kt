package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.TranslationEntry
import com.example.data.PyqQuestion
import com.example.ui.components.GsPaperChip
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.AntiqueGoldSoft
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.ErrorCrimsonBg
import com.example.ui.theme.InkNavy
import com.example.ui.theme.InkNavyDeep
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SuccessGreenBg
import java.util.Locale

data class QuizScoreSummary(
    val total: Int,
    val correct: Int,
    val wrong: Int,
    val skipped: Int,
    val accuracyPercent: Int,
    val netMarks: Double,
    val maxMarks: Double,
    val negativeMarking: Boolean,
    val elapsedSeconds: Int,
    val isNewBest: Boolean,
    val bestStreak: Int,
    val subjectStats: List<SubjectBreakdown>
)

data class SubjectBreakdown(
    val subject: String,
    val correct: Int,
    val total: Int
)

fun formatQuizDuration(seconds: Int): String {
    val safe = seconds.coerceAtLeast(0)
    val mins = safe / 60
    val secs = safe % 60
    return String.format(Locale.US, "%02d:%02d", mins, secs)
}

fun formatMarks(marks: Double): String {
    val rounded = if (kotlin.math.abs(marks) < 0.005) 0.0 else marks
    val sign = if (rounded > 0) "+" else ""
    return String.format(Locale.US, "%s%.2f", sign, rounded)
}

@Composable
fun QuizSummaryContent(
    summary: QuizScoreSummary,
    onReviewMistakes: () -> Unit,
    onReviewAll: () -> Unit,
    onRetryQuiz: () -> Unit,
    onNewQuiz: () -> Unit,
    modifier: Modifier = Modifier
) {
    var startAnim by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { startAnim = true }
    val sweepFraction by animateFloatAsState(
        targetValue = if (startAnim) summary.accuracyPercent / 100f else 0f,
        animationSpec = tween(durationMillis = 850, easing = FastOutSlowInEasing),
        label = "quiz_score_ring"
    )

    val ringColor = when {
        summary.accuracyPercent >= 75 -> SuccessGreen
        summary.accuracyPercent >= 50 -> AntiqueGold
        else -> ErrorCrimson
    }
    val gradeTitle = when {
        summary.accuracyPercent >= 80 -> "Exam Ready!"
        summary.accuracyPercent >= 60 -> "Strong Attempt"
        summary.accuracyPercent >= 40 -> "Solid Progress"
        else -> "Keep Revising"
    }
    val mistakesCount = summary.wrong + summary.skipped

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Hero Score Card with Canvas radial ring
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = InkNavy,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("quiz_summary_card")
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (summary.isNewBest) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = AntiqueGold
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.EmojiEvents,
                                contentDescription = null,
                                tint = InkNavyDeep,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "NEW PERSONAL BEST",
                                style = MaterialTheme.typography.labelSmall,
                                color = InkNavyDeep,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Text(
                    text = gradeTitle,
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White
                )

                // Animated radial ring
                Box(
                    modifier = Modifier.size(144.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val trackColor = Color.White.copy(alpha = 0.16f)
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val strokeWidth = 13.dp.toPx()
                        val inset = strokeWidth / 2f
                        val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                        val topLeft = Offset(inset, inset)
                        drawArc(
                            color = trackColor,
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                        )
                        drawArc(
                            color = ringColor,
                            startAngle = -90f,
                            sweepAngle = 360f * sweepFraction,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${summary.accuracyPercent}%",
                            style = MaterialTheme.typography.headlineLarge,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${summary.correct} / ${summary.total} Correct",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.8f)
                        )
                    }
                }

                // Summary mini-stats
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SummaryMiniTile(
                        label = if (summary.negativeMarking) "UPSC Marks" else "Raw Score",
                        value = if (summary.negativeMarking) {
                            "${formatMarks(summary.netMarks)}/${summary.maxMarks.toInt()}"
                        } else {
                            "${summary.correct}/${summary.total}"
                        },
                        accent = AntiqueGoldSoft,
                        modifier = Modifier.weight(1f)
                    )
                    SummaryMiniTile(
                        label = "Time Taken",
                        value = formatQuizDuration(summary.elapsedSeconds),
                        accent = Color.White,
                        modifier = Modifier.weight(1f)
                    )
                    SummaryMiniTile(
                        label = "Best Streak",
                        value = "${summary.bestStreak}",
                        accent = Color(0xFF9EE4C0),
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    VerdictCountPill("Correct", summary.correct, SuccessGreenBg, SuccessGreen)
                    VerdictCountPill("Wrong", summary.wrong, ErrorCrimsonBg, ErrorCrimson)
                    VerdictCountPill("Skipped", summary.skipped, Color.White.copy(alpha = 0.14f), Color.White)
                }
            }
        }

        // Subject breakdown
        if (summary.subjectStats.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Subject-wise Accuracy",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    summary.subjectStats.forEach { stat ->
                        val fraction = if (stat.total > 0) stat.correct.toFloat() / stat.total else 0f
                        val barColor = when {
                            fraction >= 0.75f -> SuccessGreen
                            fraction >= 0.45f -> AntiqueGold
                            else -> ErrorCrimson
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = stat.subject,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "${stat.correct}/${stat.total} (${(fraction * 100).toInt()}%)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = barColor
                                )
                            }
                            LinearProgressIndicator(
                                progress = { fraction },
                                color = barColor,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(4.dp))
                            )
                        }
                    }
                }
            }
        }

        // Actions
        if (mistakesCount > 0) {
            Button(
                onClick = onReviewMistakes,
                colors = ButtonDefaults.buttonColors(containerColor = InkNavy, contentColor = Color.White),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .testTag("quiz_review_mistakes_button")
            ) {
                Text("Review Mistakes & Skipped ($mistakesCount)")
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onReviewAll,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("quiz_review_all_button")
            ) {
                Text("Review All")
            }
            OutlinedButton(
                onClick = onRetryQuiz,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("quiz_retry_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text("Retry")
            }
        }

        Button(
            onClick = onNewQuiz,
            colors = ButtonDefaults.buttonColors(
                containerColor = AntiqueGoldSoft,
                contentColor = InkNavyDeep
            ),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("quiz_new_button")
        ) {
            Text("Start New Quiz", fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun SummaryMiniTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color.White.copy(alpha = 0.09f),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = accent,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.72f),
                maxLines = 1
            )
        }
    }
}

@Composable
private fun VerdictCountPill(
    label: String,
    count: Int,
    bg: Color,
    fg: Color
) {
    Surface(shape = RoundedCornerShape(50), color = bg) {
        Text(
            text = "$label: $count",
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
        )
    }
}

@Composable
fun QuizReviewContent(
    title: String,
    questions: List<PyqQuestion>,
    answers: Map<String, Int>,
    selectedLanguage: String,
    translations: Map<String, TranslationEntry>,
    onTranslateQuestion: (PyqQuestion) -> Unit,
    onAskMentorWhy: (PyqQuestion) -> Unit,
    onBackToSummary: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBackToSummary)

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(top = 12.dp, bottom = 28.dp, start = 16.dp, end = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = onBackToSummary,
                        modifier = Modifier.testTag("quiz_review_back")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to summary"
                        )
                    }
                    Column {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.headlineSmall
                        )
                        Text(
                            text = "${questions.size} questions with official explanations",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            itemsIndexed(questions, key = { _, q -> q.id }) { idx, q ->
                val picked = answers[q.id]
                val translation = translations[q.id]
                var showTranslation by remember(q.id, translation?.text) {
                    mutableStateOf(!translation?.text.isNullOrBlank())
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(shape = CircleShape, color = InkNavy) {
                                Text(
                                    text = "${idx + 1}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                            GsPaperChip("UPSC ${q.year}")
                            GsPaperChip(q.subject)
                            Spacer(Modifier.weight(1f))
                            val (badgeLabel, badgeBg, badgeFg) = when {
                                picked == null -> Triple("Skipped", MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant)
                                picked == q.correctIndex -> Triple("Correct", SuccessGreenBg, SuccessGreen)
                                else -> Triple("Wrong", ErrorCrimsonBg, ErrorCrimson)
                            }
                            Surface(shape = RoundedCornerShape(6.dp), color = badgeBg) {
                                Text(
                                    text = badgeLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = badgeFg,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }

                        Text(
                            text = q.prompt,
                            style = MaterialTheme.typography.titleMedium
                        )

                        q.options.forEachIndexed { optIdx, text ->
                            val isCorrect = optIdx == q.correctIndex
                            val isPicked = optIdx == picked
                            if (isCorrect || isPicked) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (isCorrect) SuccessGreenBg else ErrorCrimsonBg,
                                    border = BorderStroke(1.dp, if (isCorrect) SuccessGreen else ErrorCrimson),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (isCorrect) Icons.Filled.CheckCircle else Icons.Filled.Cancel,
                                            contentDescription = if (isCorrect) "Correct option" else "Your wrong choice",
                                            tint = if (isCorrect) SuccessGreen else ErrorCrimson,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = "${('A' + optIdx)}. $text",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (isCorrect) SuccessGreen else ErrorCrimson,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = AntiqueGoldSoft.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Lightbulb,
                                        contentDescription = null,
                                        tint = InkNavy,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = "Concept Note",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = InkNavyDeep
                                    )
                                }
                                Text(
                                    text = q.explanation,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkNavy
                                )
                                Text(
                                    text = "Exam Tip: ${q.examTip}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = InkNavyDeep,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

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
                                        onTranslateQuestion(q)
                                        showTranslation = true
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Filled.Translate, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Translate", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = { onAskMentorWhy(q) },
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
        }
    }
}
