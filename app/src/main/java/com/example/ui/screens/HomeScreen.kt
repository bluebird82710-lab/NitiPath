package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.NewsArticle
import com.example.data.PyqQuestion
import com.example.data.SAMPLE_SPONSORED_ADS
import com.example.data.UserProfile
import com.example.ui.components.AdPlacementCard
import com.example.ui.components.GsPaperChip
import com.example.ui.components.LanguageSelectorBar
import com.example.ui.components.SourceBadge
import com.example.ui.components.StatTile
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.AntiqueGoldSoft
import com.example.ui.theme.InkNavy
import com.example.ui.theme.InkNavyDeep
import com.example.ui.theme.PibEmerald
import com.example.ui.theme.SuccessGreen

@Composable
fun HomeScreen(
    profile: UserProfile?,
    selectedLanguage: String,
    dailyQuestion: PyqQuestion,
    dailyAnsweredCount: Int,
    articles: List<NewsArticle>,
    isNewsLive: Boolean,
    isNewsLoading: Boolean,
    bookmarkedIds: Set<String>,
    onSelectLanguage: (String) -> Unit,
    onStartDailyDrill: () -> Unit,
    onOpenNewsTab: () -> Unit,
    onOpenArticle: (NewsArticle) -> Unit,
    onToggleBookmarkArticle: (NewsArticle, Boolean) -> Unit,
    onOpenMentorTab: () -> Unit,
    onRefreshNews: () -> Unit
) {
    val streak = (profile?.streakDays ?: 0L).toInt()
    val answered = (profile?.totalAnswered ?: 0L).toInt()
    val correct = (profile?.totalCorrect ?: 0L).toInt()
    val accuracy = if (answered > 0) ((correct * 100) / answered) else 0
    val targetYear = (profile?.targetExamYear ?: 2027L).toInt()
    val firstName = profile?.displayName?.substringBefore(" ")?.ifBlank { "Aspirant" } ?: "Aspirant"

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Editorial Hero Banner
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .height(216.dp)
                        .clip(RoundedCornerShape(22.dp))
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_hero_briefing),
                        contentDescription = "New Delhi Lutyens sunrise briefing banner",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        InkNavyDeep.copy(alpha = 0.94f),
                                        InkNavyDeep.copy(alpha = 0.72f),
                                        InkNavyDeep.copy(alpha = 0.18f)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = AntiqueGold
                            ) {
                                Text(
                                    text = "CSE $targetYear",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = InkNavyDeep,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            if (streak > 0) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = Color.White.copy(alpha = 0.16f)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.LocalFireDepartment,
                                            contentDescription = null,
                                            tint = AntiqueGoldSoft,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = "$streak day streak",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White
                                        )
                                    }
                                }
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Namaste, $firstName",
                                style = MaterialTheme.typography.headlineLarge,
                                color = Color(0xFFFDFBF6)
                            )
                            Text(
                                text = "Today's 5-PYQ drill (2001–2025) & curated briefs are ready.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFE9DFCE),
                                maxLines = 2
                            )
                            Spacer(Modifier.height(4.dp))
                            Button(
                                onClick = onStartDailyDrill,
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = AntiqueGold,
                                    contentColor = InkNavyDeep
                                ),
                                modifier = Modifier.testTag("start_daily_drill_button")
                            ) {
                                Text(
                                    text = if (dailyAnsweredCount >= 5) "Review Daily Drill" else "Start Daily Drill ($dailyAnsweredCount/5)",
                                    style = MaterialTheme.typography.labelLarge
                                )
                                Spacer(Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Stats Row
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatTile(
                        value = "$streak",
                        label = "Day Streak",
                        accent = AntiqueGold,
                        modifier = Modifier.weight(1f)
                    )
                    StatTile(
                        value = "$answered",
                        label = "PYQs Solved",
                        accent = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    StatTile(
                        value = "$accuracy%",
                        label = "Accuracy",
                        accent = SuccessGreen,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Quick Translation Language Strip
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Translate,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Preferred Translation Language",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    LanguageSelectorBar(
                        selectedLanguage = selectedLanguage,
                        onSelectLanguage = onSelectLanguage
                    )
                }
            }

            // Featured Daily PYQ Teaser
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clickable { onStartDailyDrill() }
                        .testTag("featured_pyq_card")
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                GsPaperChip("PYQ ${dailyQuestion.year}")
                                GsPaperChip(dailyQuestion.subject)
                            }
                            Text(
                                text = "DAILY QUESTION",
                                style = MaterialTheme.typography.labelSmall,
                                color = AntiqueGold,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = dailyQuestion.prompt,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 4,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Tap to answer & translate",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            // Ask Mentor Quick Card
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = InkNavy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clickable { onOpenMentorTab() }
                        .testTag("ask_mentor_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .background(AntiqueGold.copy(alpha = 0.22f), RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = AntiqueGoldSoft,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Ask NitiPath Mentor",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White
                            )
                            Text(
                                text = "Get Prelims MCQs, Mains outlines, and instant explanations in $selectedLanguage.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFD5DCE8)
                            )
                        }
                    }
                }
            }

            // Current Affairs Section Header
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "Important Current Affairs",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = if (isNewsLive) "Live feeds · PIB · The Hindu · Indian Express" else "Curated briefs · PIB · The Hindu · Indian Express",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isNewsLive) PibEmerald else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onRefreshNews,
                            enabled = !isNewsLoading,
                            modifier = Modifier.testTag("home_refresh_news_button")
                        ) {
                            if (isNewsLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.Refresh,
                                    contentDescription = "Refresh news",
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        TextButton(onClick = onOpenNewsTab) {
                            Text("All")
                        }
                    }
                }
            }

            // Top 4 Important Articles
            val topArticles = articles.take(4)
            items(topArticles, key = { it.id }) { article ->
                val isSaved = bookmarkedIds.contains(article.id)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clickable { onOpenArticle(article) }
                        .testTag("home_article_${article.id}")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SourceBadge(article.source)
                                GsPaperChip(article.gsPaper)
                            }
                            IconButton(
                                onClick = { onToggleBookmarkArticle(article, isSaved) }
                            ) {
                                Icon(
                                    imageVector = if (isSaved) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                                    contentDescription = if (isSaved) "Remove bookmark" else "Bookmark article",
                                    tint = if (isSaved) AntiqueGold else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Text(
                            text = article.title,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = article.summary,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Editorial Sponsored Ad Placement
            item {
                AdPlacementCard(
                    ad = SAMPLE_SPONSORED_ADS.first(),
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        }
    }
}
