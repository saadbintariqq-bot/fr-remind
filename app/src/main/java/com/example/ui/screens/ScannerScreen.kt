package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.MarkChatRead
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AiScanState
import com.example.data.model.CapturedChat
import com.example.data.model.ChatAnalysisResult
import com.example.data.model.UiState
import com.example.ui.components.BrandMarkHeader
import com.example.ui.components.CategoryBadge
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.PotentialScoreRing
import com.example.ui.components.PriorityBadge
import com.example.ui.components.SourceAppPill
import com.example.ui.components.copyToClipboard
import com.example.ui.components.formatClockTime
import com.example.ui.components.obsidianChipColors
import com.example.ui.components.obsidianTextFieldColors
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.PureBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.SignalCoral
import com.example.ui.theme.SignalEmerald

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ScannerScreen(
    capturedChatsState: UiState<List<CapturedChat>>,
    aiScanState: AiScanState,
    sharedChatDraft: String?,
    onClearSharedDraft: () -> Unit,
    onAnalyzeChat: (sender: String, sourceApp: String, text: String, sourceChatId: String?) -> Unit,
    onSaveAnalysis: (ChatAnalysisResult, String?) -> Unit,
    onResetScan: () -> Unit,
    onSyncCaptures: () -> Unit,
    onDeleteChat: (CapturedChat) -> Unit,
    onNotifyMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var senderHint by remember { mutableStateOf("") }
    var sourceApp by remember { mutableStateOf("WhatsApp") }
    var chatInput by remember { mutableStateOf("") }

    LaunchedEffect(sharedChatDraft) {
        if (!sharedChatDraft.isNullOrBlank()) {
            chatInput = sharedChatDraft
            onClearSharedDraft()
        }
    }

    val apps = listOf("WhatsApp", "WhatsApp Business", "Telegram", "Gmail", "Slack", "Instagram", "Upwork")
    val samplePrompts = listOf(
        "Quote (Roman Urdu)" to "Salam bhai, mujhy ecommerce website aur logo chahie. Budget PKR 120,000 hai. Kal 4 baje call kr lein? Quotation aaj bhej dein please.",
        "Payment Due" to "Hey! Thanks for delivering the brand kit. Just waiting on your final invoice details so I can release the remaining $650 by tomorrow."
    )

    val capturedList = (capturedChatsState as? UiState.Success)?.data.orEmpty()

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 104.dp)
    ) {
        item {
            BrandMarkHeader(
                title = "AI Chat Scanner",
                subtitle = "Reads quotes, meetings, deadlines & payments",
                trailing = {
                    IconButton(onClick = onSyncCaptures) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Sync captured notifications",
                            tint = PureWhite
                        )
                    }
                }
            )
        }

        // Input Card
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = ObsidianSurface,
                border = BorderStroke(1.dp, ObsidianBorder),
                modifier = Modifier
                    .padding(horizontal = 20.dp)
                    .fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Paste or share a WhatsApp chat",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "Tip: You can also tap Share in WhatsApp → FR Remind, or enable Notification Access in Connect.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    OutlinedTextField(
                        value = senderHint,
                        onValueChange = { senderHint = it },
                        label = { Text("Client Name (optional)") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = obsidianTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        apps.forEach { app ->
                            FilterChip(
                                selected = sourceApp == app,
                                onClick = { sourceApp = app },
                                label = { Text(app, style = MaterialTheme.typography.labelSmall) },
                                colors = obsidianChipColors()
                            )
                        }
                    }

                    OutlinedTextField(
                        value = chatInput,
                        onValueChange = { chatInput = it },
                        label = { Text("Client message or chat transcript") },
                        placeholder = { Text("e.g. Please send quotation today, meeting tomorrow at 3 PM, remaining $400 due Friday...") },
                        minLines = 3,
                        maxLines = 7,
                        shape = RoundedCornerShape(14.dp),
                        colors = obsidianTextFieldColors(),
                        modifier = Modifier.fillMaxWidth().testTag("scanner_chat_input")
                    )

                    // Clearly labeled sample message chips for quick testing
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        samplePrompts.forEach { (label, sample) ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = ObsidianSurfaceElevated,
                                border = BorderStroke(1.dp, ObsidianBorder),
                                modifier = Modifier
                                    .clickable {
                                        senderHint = if (label.contains("Quote")) "Bilal Traders" else "Sarah Designs"
                                        sourceApp = "WhatsApp"
                                        chatInput = sample
                                    }
                            ) {
                                Text(
                                    text = "Try: $label",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SignalAmber,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }

                    Button(
                        onClick = { onAnalyzeChat(senderHint, sourceApp, chatInput, null) },
                        enabled = chatInput.isNotBlank() && aiScanState !is AiScanState.Analyzing,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = SignalEmerald, contentColor = PureBlack),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("analyze_chat_button")
                    ) {
                        if (aiScanState is AiScanState.Analyzing) {
                            CircularProgressIndicator(color = PureBlack, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Analyzing Chat...", style = MaterialTheme.typography.labelLarge)
                        } else {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Analyze with AI", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }

        // AI Analysis Result Area
        item {
            Spacer(modifier = Modifier.height(16.dp))
            when (aiScanState) {
                is AiScanState.Error -> {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        border = BorderStroke(1.dp, SignalCoral.copy(alpha = 0.5f)),
                        modifier = Modifier.padding(horizontal = 20.dp).fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Analysis Error", style = MaterialTheme.typography.titleSmall, color = SignalCoral)
                            Text(aiScanState.message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onErrorContainer)
                            OutlinedButton(onClick = onResetScan, border = BorderStroke(1.dp, SignalCoral)) {
                                Text("Dismiss", color = SignalCoral)
                            }
                        }
                    }
                }
                is AiScanState.ResultReady -> {
                    AiResultCard(
                        result = aiScanState.result,
                        onSaveAll = { onSaveAnalysis(aiScanState.result, aiScanState.sourceChatId) },
                        onCopyReply = {
                            copyToClipboard(context, "Suggested Reply", aiScanState.result.suggestedReply)
                            onNotifyMessage("Suggested reply copied!")
                        },
                        onDismiss = onResetScan,
                        modifier = Modifier.padding(horizontal = 20.dp).fillMaxWidth()
                    )
                }
                else -> Unit
            }
        }

        // Captured Notification Feed from FRNotificationListenerService
        item {
            Spacer(modifier = Modifier.height(22.dp))
            Text(
                text = "Captured App Messages (${capturedList.size})",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(horizontal = 20.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
        }

        when (capturedChatsState) {
            is UiState.Loading -> {
                item {
                    Box(modifier = Modifier.fillMaxWidth().padding(28.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = PureWhite, strokeWidth = 2.dp)
                    }
                }
            }
            is UiState.Error -> {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.MarkChatRead,
                        title = "Could not load captured messages",
                        subtitle = capturedChatsState.message,
                        modifier = Modifier.padding(horizontal = 20.dp).fillMaxWidth()
                    )
                }
            }
            is UiState.Success -> {
                if (capturedList.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Rounded.MarkChatRead,
                            title = "No captured notifications yet",
                            subtitle = "Enable Notification Access in the Connect tab to automatically capture incoming WhatsApp, Telegram, Gmail, and Slack messages.",
                            modifier = Modifier.padding(horizontal = 20.dp).fillMaxWidth()
                        )
                    }
                } else {
                    items(capturedList, key = { it.id }) { chat ->
                        CapturedChatCard(
                            chat = chat,
                            onScan = {
                                onAnalyzeChat(chat.senderName, chat.sourceApp, chat.messageText, chat.id)
                            },
                            onDelete = { onDeleteChat(chat) },
                            modifier = Modifier
                                .padding(horizontal = 20.dp, vertical = 5.dp)
                                .fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AiResultCard(
    result: ChatAnalysisResult,
    onSaveAll: () -> Unit,
    onCopyReply: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = ObsidianSurface,
        border = BorderStroke(1.5.dp, SignalEmerald.copy(alpha = 0.6f))
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                PotentialScoreRing(score = result.potentialScore, size = 60.dp, strokeWidth = 5.5.dp)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(result.clientName, style = MaterialTheme.typography.titleLarge)
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        PriorityBadge(result.priority)
                        SourceAppPill(result.sourceApp)
                    }
                }
                if (result.dealValueLabel.isNotBlank()) {
                    Text(result.dealValueLabel, style = MaterialTheme.typography.titleMedium, color = SignalEmerald)
                }
            }

            if (result.projectSummary.isNotBlank()) {
                Text(result.projectSummary, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = SignalAmber.copy(alpha = 0.14f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Action Needed: ${result.pendingActionSummary}",
                    style = MaterialTheme.typography.labelLarge,
                    color = SignalAmber,
                    modifier = Modifier.padding(12.dp)
                )
            }

            if (result.detectedReminders.isNotEmpty()) {
                Text("Detected Reminders (${result.detectedReminders.size})", style = MaterialTheme.typography.titleSmall)
                result.detectedReminders.forEach { item ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ObsidianSurfaceElevated,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                CategoryBadge(item.category)
                                PriorityBadge(item.priority)
                                Text(
                                    text = "in ${item.dueInHours}h",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(item.title, style = MaterialTheme.typography.titleSmall)
                            if (item.reason.isNotBlank()) {
                                Text(item.reason, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }

            if (result.suggestedReply.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ObsidianSurfaceElevated,
                    border = BorderStroke(1.dp, ObsidianBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Suggested Reply", style = MaterialTheme.typography.labelSmall, color = SignalEmerald)
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(result.suggestedReply, style = MaterialTheme.typography.bodySmall)
                        }
                        IconButton(onClick = onCopyReply) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = stringResource(R.string.cd_copy_reply), tint = PureWhite)
                        }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = onSaveAll,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PureWhite, contentColor = PureBlack),
                    modifier = Modifier.weight(1f).height(50.dp).testTag("save_ai_analysis_button")
                ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Save & Schedule Alerts", style = MaterialTheme.typography.labelLarge)
                }
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, ObsidianBorder),
                    modifier = Modifier.height(50.dp)
                ) {
                    Text("Clear", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun CapturedChatCard(
    chat: CapturedChat,
    onScan: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = ObsidianSurface,
        border = BorderStroke(1.dp, ObsidianBorder)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = chat.senderName,
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                SourceAppPill(chat.sourceApp)
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = stringResource(R.string.cd_delete_item),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Text(
                text = chat.messageText,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = formatClockTime(chat.capturedAtMillis),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (chat.analyzed) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(SignalEmerald.copy(alpha = 0.14f))
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text("Analyzed • ${chat.aiScore}", style = MaterialTheme.typography.labelSmall, color = SignalEmerald)
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = PureWhite,
                        modifier = Modifier.clickable(onClick = onScan)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = PureBlack, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("Scan AI", style = MaterialTheme.typography.labelMedium, color = PureBlack)
                        }
                    }
                }
            }
        }
    }
}
