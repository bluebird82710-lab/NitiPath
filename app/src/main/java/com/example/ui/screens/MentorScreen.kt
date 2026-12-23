package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.ChatMessage
import com.example.ui.components.LanguageSelectorBar
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.AntiqueGoldSoft
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.ErrorCrimsonBg
import com.example.ui.theme.InkNavy
import com.example.ui.theme.InkNavyDeep
import java.util.Locale

private val STARTER_PROMPTS = listOf(
    "Quiz me on Constitutional Amendments",
    "Explain Article 200 & Governor's assent",
    "Mains GS-III: Green Hydrogen Mission",
    "Compare Repo Rate vs SDF simply",
    "Key Harappan sites table for Prelims"
)

@Composable
fun MentorScreen(
    messages: List<ChatMessage>,
    isBusy: Boolean,
    selectedLanguage: String,
    aiRemainingSeconds: Int,
    isAiLocked: Boolean,
    adUnlockStatus: String?,
    onSelectLanguage: (String) -> Unit,
    onSendQuestion: (String) -> Unit,
    onTranslateMessage: (String) -> Unit,
    onWatchAdToUnlock: () -> Unit,
    onFallbackUnlock: () -> Unit,
    onOpenNetworkSettings: () -> Unit = {}
) {
    var input by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    val mins = (aiRemainingSeconds.coerceAtLeast(0)) / 60
    val secs = (aiRemainingSeconds.coerceAtLeast(0)) % 60
    val timerLabel = String.format(Locale.US, "%02d:%02d", mins, secs)
    val timerUrgent = isAiLocked || aiRemainingSeconds <= 60

    LaunchedEffect(messages.size, messages.lastOrNull()?.text?.length) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .imePadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp, bottom = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .background(InkNavy, RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = AntiqueGoldSoft,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Ask NitiPath Mentor",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Responses in $selectedLanguage · UPSC Prelims & Mains",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (timerUrgent) ErrorCrimsonBg else AntiqueGoldSoft,
                        border = BorderStroke(
                            1.dp,
                            if (timerUrgent) ErrorCrimson.copy(alpha = 0.4f) else AntiqueGold.copy(alpha = 0.5f)
                        ),
                        modifier = Modifier.testTag("ai_timer_badge")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Timer,
                                contentDescription = "Free AI time remaining",
                                tint = if (timerUrgent) ErrorCrimson else InkNavy,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = if (isAiLocked) "00:00" else timerLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (timerUrgent) ErrorCrimson else InkNavyDeep
                            )
                        }
                    }
                }

                LanguageSelectorBar(
                    selectedLanguage = selectedLanguage,
                    onSelectLanguage = onSelectLanguage
                )
            }

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (messages.size <= 1) {
                    item {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(bottom = 8.dp)
                        ) {
                            items(STARTER_PROMPTS) { prompt ->
                                SuggestionChip(
                                    onClick = { if (!isAiLocked) onSendQuestion(prompt) else onWatchAdToUnlock() },
                                    label = { Text(prompt, style = MaterialTheme.typography.labelMedium) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                            }
                        }
                    }
                }

                items(messages, key = { it.id }) { msg ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (msg.fromUser) Arrangement.End else Arrangement.Start
                    ) {
                        Surface(
                            shape = RoundedCornerShape(
                                topStart = 16.dp,
                                topEnd = 16.dp,
                                bottomStart = if (msg.fromUser) 16.dp else 4.dp,
                                bottomEnd = if (msg.fromUser) 4.dp else 16.dp
                            ),
                            color = if (msg.fromUser) InkNavy else MaterialTheme.colorScheme.surface,
                            border = if (msg.fromUser) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.widthIn(max = 310.dp)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                if (msg.text.isBlank() && msg.isStreaming) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            strokeWidth = 2.dp
                                        )
                                        Text(
                                            text = "Thinking...",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                } else {
                                    Text(
                                        text = msg.text,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (msg.fromUser) Color.White else MaterialTheme.colorScheme.onSurface
                                    )
                                }

                                if (!msg.translatedText.isNullOrBlank()) {
                                    Spacer(Modifier.height(8.dp))
                                    HorizontalDivider()
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = "${msg.translatedLang ?: "Translated"}:",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = msg.translatedText,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }

                                if (!msg.fromUser && !msg.isStreaming && msg.text.isNotBlank()) {
                                    TextButton(
                                        onClick = { onTranslateMessage(msg.id) },
                                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Translate,
                                            contentDescription = null,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text("Translate ($selectedLanguage)", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 10-minute AI limit ad gate
            if (isAiLocked) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = AntiqueGoldSoft,
                    border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .testTag("ai_limit_ad_card")
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Timer,
                                contentDescription = null,
                                tint = InkNavyDeep,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "10-minute AI session complete",
                                style = MaterialTheme.typography.titleMedium,
                                color = InkNavyDeep
                            )
                        }
                        Text(
                            text = "Watch 1 quick ad to unlock another 10 minutes of NitiPath Mentor and AI translation.",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkNavy
                        )
                        if (!adUnlockStatus.isNullOrBlank()) {
                            Text(
                                text = adUnlockStatus,
                                style = MaterialTheme.typography.labelSmall,
                                color = ErrorCrimson
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Button(
                                onClick = onWatchAdToUnlock,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = InkNavy,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("watch_ad_unlock_ai_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.PlayCircle,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("Watch 1 Ad · +10 Min")
                            }
                            if (!adUnlockStatus.isNullOrBlank()) {
                                TextButton(
                                    onClick = {
                                        onOpenNetworkSettings()
                                        onFallbackUnlock()
                                    },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("open_network_settings_button")
                                ) {
                                    Text("DNS Settings")
                                }
                            }
                        }
                    }
                }
            }

            // Input bar
            Surface(
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = input,
                        onValueChange = { input = it },
                        enabled = !isAiLocked,
                        placeholder = {
                            Text(
                                if (isAiLocked) "Watch 1 ad above to unlock 10 more minutes..."
                                else "Ask any UPSC topic, MCQ, or editorial doubt..."
                            )
                        },
                        singleLine = false,
                        maxLines = 3,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("mentor_input_field")
                    )
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (input.isNotBlank() && !isBusy && !isAiLocked) InkNavy else MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        IconButton(
                            onClick = {
                                val text = input.trim()
                                if (text.isNotBlank() && !isAiLocked) {
                                    onSendQuestion(text)
                                    input = ""
                                }
                            },
                            enabled = input.isNotBlank() && !isBusy && !isAiLocked,
                            modifier = Modifier.testTag("mentor_send_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = "Send question",
                                tint = if (input.isNotBlank() && !isBusy && !isAiLocked) Color.White else InkNavyDeep.copy(alpha = 0.4f),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
