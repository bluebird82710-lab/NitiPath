package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.TranslationEntry
import com.example.data.NewsArticle
import com.example.data.NewsSource
import com.example.data.SAMPLE_SPONSORED_ADS
import com.example.ui.components.AdPlacementCard
import com.example.ui.components.GsPaperChip
import com.example.ui.components.LanguageSelectorBar
import com.example.ui.components.SourceBadge
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.AntiqueGoldSoft
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.InkNavy
import com.example.ui.theme.InkNavyDeep
import com.example.ui.theme.PibEmerald

private val NEWS_FILTERS = listOf("All", "PIB", "The Hindu", "Indian Express", "GS I", "GS II", "GS III", "Prelims")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewsScreen(
    articles: List<NewsArticle>,
    isNewsLive: Boolean,
    isNewsLoading: Boolean,
    selectedLanguage: String,
    translations: Map<String, TranslationEntry>,
    examBriefs: Map<String, TranslationEntry>,
    bookmarkedIds: Set<String>,
    selectedArticle: NewsArticle?,
    onSelectArticle: (NewsArticle?) -> Unit,
    onSelectLanguage: (String) -> Unit,
    onRefresh: () -> Unit,
    onTranslateArticle: (NewsArticle) -> Unit,
    onGenerateBrief: (NewsArticle) -> Unit,
    onToggleBookmark: (NewsArticle, Boolean) -> Unit
) {
    var activeFilter by remember { mutableStateOf("All") }

    val filtered = remember(articles, activeFilter) {
        when (activeFilter) {
            "All" -> articles
            "PIB" -> articles.filter { it.source == NewsSource.PIB }
            "The Hindu" -> articles.filter { it.source == NewsSource.THE_HINDU }
            "Indian Express" -> articles.filter { it.source == NewsSource.INDIAN_EXPRESS }
            else -> articles.filter { it.gsPaper.equals(activeFilter, ignoreCase = true) }
        }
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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Current Affairs",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = if (isNewsLive) {
                                "Live RSS connected · PIB, The Hindu & Indian Express"
                            } else {
                                "Curated high-yield briefs · Tap refresh for live RSS"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isNewsLive) PibEmerald else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onRefresh,
                        enabled = !isNewsLoading,
                        modifier = Modifier.testTag("news_refresh_button")
                    ) {
                        if (isNewsLoading) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = "Refresh current affairs",
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }

            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(NEWS_FILTERS) { chip ->
                        FilterChip(
                            selected = activeFilter == chip,
                            onClick = { activeFilter = chip },
                            label = { Text(chip) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("news_filter_${chip.lowercase().replace(" ", "_")}")
                        )
                    }
                }
            }

            item {
                LanguageSelectorBar(
                    selectedLanguage = selectedLanguage,
                    onSelectLanguage = onSelectLanguage
                )
            }

            itemsIndexed(filtered, key = { _, a -> a.id }) { idx, article ->
                val isSaved = bookmarkedIds.contains(article.id)
                val tr = translations[article.id]
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clickable { onSelectArticle(article) }
                        .testTag("news_card_${article.id}")
                ) {
                    Column(
                        modifier = Modifier.padding(15.dp),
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
                                if (article.important) {
                                    Icon(
                                        imageVector = Icons.Filled.Star,
                                        contentDescription = "High-yield topic",
                                        tint = AntiqueGold,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            IconButton(onClick = { onToggleBookmark(article, isSaved) }) {
                                Icon(
                                    imageVector = if (isSaved) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                                    contentDescription = if (isSaved) "Remove bookmark" else "Save article",
                                    tint = if (isSaved) AntiqueGold else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        Text(
                            text = article.title,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = article.summary,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${article.category} · ${article.publishedLabel}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = if (!tr?.text.isNullOrBlank()) "Translated (${tr!!.language})" else "Tap to translate & brief",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                if ((idx + 1) % 4 == 0) {
                    Spacer(Modifier.height(12.dp))
                    AdPlacementCard(
                        ad = SAMPLE_SPONSORED_ADS[(idx / 4) % SAMPLE_SPONSORED_ADS.size],
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            }
        }
    }

    if (selectedArticle != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { onSelectArticle(null) },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.background
        ) {
            ArticleDetailSheetContent(
                article = selectedArticle,
                selectedLanguage = selectedLanguage,
                translation = translations[selectedArticle.id],
                examBrief = examBriefs[selectedArticle.id],
                isSaved = bookmarkedIds.contains(selectedArticle.id),
                onTranslate = { onTranslateArticle(selectedArticle) },
                onGenerateBrief = { onGenerateBrief(selectedArticle) },
                onToggleBookmark = { onToggleBookmark(selectedArticle, bookmarkedIds.contains(selectedArticle.id)) }
            )
        }
    }
}

@Composable
private fun ArticleDetailSheetContent(
    article: NewsArticle,
    selectedLanguage: String,
    translation: TranslationEntry?,
    examBrief: TranslationEntry?,
    isSaved: Boolean,
    onTranslate: () -> Unit,
    onGenerateBrief: () -> Unit,
    onToggleBookmark: () -> Unit
) {
    val context = LocalContext.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SourceBadge(article.source)
                GsPaperChip(article.gsPaper)
            }
            IconButton(onClick = onToggleBookmark) {
                Icon(
                    imageVector = if (isSaved) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                    contentDescription = if (isSaved) "Remove bookmark" else "Save article",
                    tint = if (isSaved) AntiqueGold else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Text(
            text = article.title,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = "${article.category} · ${article.publishedLabel}",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = article.summary,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onBackground
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = onTranslate,
                colors = ButtonDefaults.buttonColors(containerColor = InkNavy),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("sheet_translate_article_button")
            ) {
                Icon(Icons.Filled.Translate, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Translate ($selectedLanguage)", maxLines = 1)
            }
            OutlinedButton(
                onClick = onGenerateBrief,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("sheet_exam_brief_button")
            ) {
                Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("AI Exam Brief", maxLines = 1)
            }
        }

        AnimatedVisibility(visible = translation != null) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.secondaryContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    when {
                        translation?.isLoading == true -> {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                Text("Translating article into ${translation.language}...")
                            }
                        }
                        translation?.error != null -> {
                            Text(
                                text = "Translation error: ${translation.error}",
                                color = ErrorCrimson,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        !translation?.text.isNullOrBlank() -> {
                            Text(
                                text = "${translation!!.language} Translation",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = translation.text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }
            }
        }

        AnimatedVisibility(visible = examBrief != null) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = AntiqueGoldSoft.copy(alpha = 0.65f),
                border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    when {
                        examBrief?.isLoading == true -> {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                Text("Preparing UPSC Prelims & Mains brief...", color = InkNavyDeep)
                            }
                        }
                        examBrief?.error != null -> {
                            Text(
                                text = "Brief error: ${examBrief.error}",
                                color = ErrorCrimson,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        !examBrief?.text.isNullOrBlank() -> {
                            Text(
                                text = "UPSC Exam Brief (${examBrief!!.language})",
                                style = MaterialTheme.typography.labelLarge,
                                color = InkNavyDeep,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = examBrief.text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = InkNavy
                            )
                        }
                    }
                }
            }
        }

        OutlinedButton(
            onClick = {
                try {
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(article.articleUrl))
                    context.startActivity(intent)
                } catch (_: Exception) {
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
        ) {
            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Open Original on ${article.source.displayName}")
        }
    }
}
