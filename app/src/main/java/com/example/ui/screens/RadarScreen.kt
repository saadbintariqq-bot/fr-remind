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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.Lead
import com.example.data.model.PriorityLevel
import com.example.data.model.Reminder
import com.example.data.model.ReminderCategory
import com.example.data.model.ReminderStatus
import com.example.data.model.UiState
import com.example.ui.components.BrandMarkHeader
import com.example.ui.components.CategoryBadge
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.PotentialScoreRing
import com.example.ui.components.PriorityBadge
import com.example.ui.components.SourceAppPill
import com.example.ui.components.formatRelativeDue
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.PureBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.SignalCoral
import com.example.ui.theme.SignalCyan
import com.example.ui.theme.SignalEmerald
import com.example.ui.theme.SignalViolet

@Composable
fun RadarScreen(
    remindersState: UiState<List<Reminder>>,
    leadsState: UiState<List<Lead>>,
    unreadChatsCount: Int,
    onOpenScanner: () -> Unit,
    onOpenLeads: () -> Unit,
    onAddReminderClick: () -> Unit,
    onToggleDone: (Reminder) -> Unit,
    onDeleteReminder: (Reminder) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedFilter by remember { mutableStateOf("Pending") }
    val filters = listOf("Pending", "Quotation", "Payment", "Meeting", "Deadline", "Done")

    val allReminders = (remindersState as? UiState.Success)?.data.orEmpty()
    val allLeads = (leadsState as? UiState.Success)?.data.orEmpty()

    val pendingCount = allReminders.count { it.statusEnum != ReminderStatus.DONE }
    val pendingQuotes = allReminders.count { it.statusEnum != ReminderStatus.DONE && it.categoryEnum == ReminderCategory.QUOTATION }
    val pendingPayments = allReminders.count { it.statusEnum != ReminderStatus.DONE && it.categoryEnum == ReminderCategory.PAYMENT }
    val hotLeads = allLeads.filter { it.priorityEnum == PriorityLevel.HIGH || it.scoreInt >= 75 }

    val filteredReminders = remember(allReminders, selectedFilter) {
        when (selectedFilter) {
            "Pending" -> allReminders.filter { it.statusEnum != ReminderStatus.DONE }
            "Done" -> allReminders.filter { it.statusEnum == ReminderStatus.DONE }
            "Quotation" -> allReminders.filter { it.categoryEnum == ReminderCategory.QUOTATION && it.statusEnum != ReminderStatus.DONE }
            "Payment" -> allReminders.filter { it.categoryEnum == ReminderCategory.PAYMENT && it.statusEnum != ReminderStatus.DONE }
            "Meeting" -> allReminders.filter { it.categoryEnum == ReminderCategory.MEETING && it.statusEnum != ReminderStatus.DONE }
            "Deadline" -> allReminders.filter { it.categoryEnum == ReminderCategory.DEADLINE && it.statusEnum != ReminderStatus.DONE }
            else -> allReminders
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 104.dp)
    ) {
        item {
            BrandMarkHeader(
                title = "FR Remind",
                subtitle = "by esouqcreatives.io",
                trailing = {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = PureWhite,
                        modifier = Modifier
                            .clickable(onClick = onAddReminderClick)
                            .testTag("header_add_reminder_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = stringResource(id = R.string.cd_add_reminder),
                                tint = PureBlack,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "New",
                                style = MaterialTheme.typography.labelLarge,
                                color = PureBlack
                            )
                        }
                    }
                }
            )
        }

        // KPI Bento Grid
        item {
            Column(
                modifier = Modifier.padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    MetricTile(
                        label = "DUE ALERTS",
                        value = "$pendingCount",
                        accent = SignalCoral,
                        modifier = Modifier.weight(1f)
                    )
                    MetricTile(
                        label = "HOT LEADS",
                        value = "${hotLeads.size}",
                        accent = SignalEmerald,
                        modifier = Modifier.weight(1f).clickable(onClick = onOpenLeads)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    MetricTile(
                        label = "QUOTES PENDING",
                        value = "$pendingQuotes",
                        accent = SignalAmber,
                        modifier = Modifier.weight(1f)
                    )
                    MetricTile(
                        label = "PAYMENTS DUE",
                        value = "$pendingPayments",
                        accent = SignalCyan,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // AI Chat Scan Hero CTA
        item {
            Spacer(modifier = Modifier.height(16.dp))
            Surface(
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.dp, ObsidianBorder),
                modifier = Modifier
                    .padding(horizontal = 20.dp)
                    .fillMaxWidth()
                    .clickable(onClick = onOpenScanner)
                    .testTag("radar_scan_chat_cta")
            ) {
                Box(
                    modifier = Modifier
                        .background(
                            Brush.linearGradient(
                                colors = listOf(Color(0xFF1A1F2E), Color(0xFF14181F), Color(0xFF10241E))
                            )
                        )
                        .padding(18.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(SignalEmerald.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = stringResource(id = R.string.cd_scan_chat),
                                tint = SignalEmerald,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (unreadChatsCount > 0) {
                                    "$unreadChatsCount New Client Chats Ready"
                                } else {
                                    "Scan WhatsApp & App Chats"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                color = PureWhite
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "AI finds pending quotations, meetings, deadlines & unpaid invoices.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // High-Priority Lead Spotlight Strip
        if (hotLeads.isNotEmpty()) {
            item {
                Spacer(modifier = Modifier.height(20.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "High-Priority Leads",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "View All",
                        style = MaterialTheme.typography.labelLarge,
                        color = SignalEmerald,
                        modifier = Modifier
                            .clickable(onClick = onOpenLeads)
                            .padding(vertical = 8.dp, horizontal = 4.dp)
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(hotLeads.take(5), key = { it.id }) { lead ->
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = ObsidianSurface,
                            border = BorderStroke(1.dp, ObsidianBorder),
                            modifier = Modifier
                                .width(228.dp)
                                .clickable(onClick = onOpenLeads)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(14.dp)
                            ) {
                                PotentialScoreRing(score = lead.scoreInt, size = 48.dp, strokeWidth = 4.5.dp)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = lead.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = lead.pendingAction.ifBlank { lead.stageEnum.label },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SignalAmber,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = lead.sourceApp,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Reminders section header + chips
        item {
            Spacer(modifier = Modifier.height(22.dp))
            Text(
                text = "Reminders & Deadlines",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(horizontal = 20.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filters) { filter ->
                    val selected = selectedFilter == filter
                    FilterChip(
                        selected = selected,
                        onClick = { selectedFilter = filter },
                        label = {
                            Text(
                                text = filter,
                                style = MaterialTheme.typography.labelMedium
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = PureWhite,
                            selectedLabelColor = PureBlack,
                            containerColor = ObsidianSurface,
                            labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = ObsidianBorder,
                            selectedBorderColor = PureWhite
                        )
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
        }

        when (remindersState) {
            is UiState.Loading -> {
                item {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(40.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = PureWhite, strokeWidth = 2.dp)
                    }
                }
            }
            is UiState.Error -> {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.NotificationsActive,
                        title = "Unable to sync reminders",
                        subtitle = remindersState.message,
                        modifier = Modifier.padding(horizontal = 20.dp).fillMaxWidth()
                    )
                }
            }
            is UiState.Success -> {
                if (filteredReminders.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Rounded.NotificationsActive,
                            title = if (selectedFilter == "Done") "No completed items yet" else "All clear for now!",
                            subtitle = "Scan a WhatsApp chat with AI or tap 'New' to schedule client quotes, meetings, deadlines, or payments.",
                            modifier = Modifier.padding(horizontal = 20.dp).fillMaxWidth()
                        )
                    }
                } else {
                    items(filteredReminders, key = { it.id }) { reminder ->
                        AnimatedVisibility(visible = true) {
                            ReminderCard(
                                reminder = reminder,
                                onToggleDone = { onToggleDone(reminder) },
                                onDelete = { onDeleteReminder(reminder) },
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
}

@Composable
private fun MetricTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = ObsidianSurface,
        border = BorderStroke(1.dp, ObsidianBorder)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(accent)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = value,
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.displayMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
        }
    }
}

@Composable
private fun ReminderCard(
    reminder: Reminder,
    onToggleDone: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDone = reminder.statusEnum == ReminderStatus.DONE
    val isOverdue = !isDone && reminder.dueAtMillis > 0L && reminder.dueAtMillis < System.currentTimeMillis()
    val accentBorder = if (isOverdue) SignalCoral.copy(alpha = 0.55f) else ObsidianBorder

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = if (isDone) ObsidianSurface.copy(alpha = 0.6f) else ObsidianSurface,
        border = BorderStroke(1.dp, accentBorder)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp),
            verticalAlignment = Alignment.Top
        ) {
            IconButton(
                onClick = onToggleDone,
                modifier = Modifier.testTag("reminder_done_${reminder.id}")
            ) {
                Icon(
                    imageVector = if (isDone) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                    contentDescription = stringResource(id = R.string.cd_mark_done),
                    tint = if (isDone) SignalEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(24.dp)
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(top = 8.dp, end = 4.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CategoryBadge(category = reminder.categoryEnum)
                    PriorityBadge(priority = reminder.priorityEnum)
                }

                Text(
                    text = reminder.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (isDone) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onBackground,
                    textDecoration = if (isDone) TextDecoration.LineThrough else TextDecoration.None
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = reminder.clientName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    SourceAppPill(appName = reminder.sourceApp)
                }

                if (reminder.notes.isNotBlank()) {
                    Text(
                        text = reminder.notes,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = formatRelativeDue(reminder.dueAtMillis),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isOverdue) SignalCoral else SignalViolet
                    )
                    if (reminder.amountLabel.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = ObsidianSurfaceElevated
                        ) {
                            Text(
                                text = reminder.amountLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = SignalEmerald,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }

            IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag("reminder_delete_${reminder.id}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = stringResource(id = R.string.cd_delete_item),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
