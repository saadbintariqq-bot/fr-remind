package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PeopleOutline
import androidx.compose.material.icons.rounded.PriorityHigh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.Lead
import com.example.data.model.LeadStage
import com.example.data.model.PriorityLevel
import com.example.data.model.UiState
import com.example.ui.components.BrandMarkHeader
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.PotentialScoreRing
import com.example.ui.components.PriorityBadge
import com.example.ui.components.SourceAppPill
import com.example.ui.components.copyToClipboard
import com.example.ui.components.formatClockTime
import com.example.ui.components.openWhatsAppWithMessage
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.PureBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.SignalCoral
import com.example.ui.theme.SignalEmerald
import com.example.ui.theme.WhatsAppGreen

@Composable
fun LeadsScreen(
    leadsState: UiState<List<Lead>>,
    onAddLeadClick: () -> Unit,
    onUpdateLeadStage: (Lead, LeadStage, PriorityLevel) -> Unit,
    onDeleteLead: (Lead) -> Unit,
    onNotifyMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var selectedFilter by remember { mutableStateOf("All") }
    val filters = listOf("All", "High Priority", "Hot", "Quoted", "Payment Due", "Active")

    val allLeads = (leadsState as? UiState.Success)?.data.orEmpty()
    val filtered = remember(allLeads, selectedFilter) {
        when (selectedFilter) {
            "High Priority" -> allLeads.filter { it.priorityEnum == PriorityLevel.HIGH }
            "Hot" -> allLeads.filter { it.stageEnum == LeadStage.HOT || it.scoreInt >= 80 }
            "Quoted" -> allLeads.filter { it.stageEnum == LeadStage.QUOTED }
            "Payment Due" -> allLeads.filter { it.stageEnum == LeadStage.PAYMENT_DUE }
            "Active" -> allLeads.filter { it.stageEnum == LeadStage.ACTIVE }
            else -> allLeads
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 104.dp)
    ) {
        item {
            BrandMarkHeader(
                title = "Leads & Clients",
                subtitle = "AI-scored follow-up pipeline",
                trailing = {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = PureWhite,
                        modifier = Modifier
                            .clickable(onClick = onAddLeadClick)
                            .testTag("leads_add_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "Add lead",
                                tint = PureBlack,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Lead",
                                style = MaterialTheme.typography.labelLarge,
                                color = PureBlack
                            )
                        }
                    }
                }
            )
        }

        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(bottom = 12.dp)
            ) {
                items(filters) { f ->
                    val selected = selectedFilter == f
                    FilterChip(
                        selected = selected,
                        onClick = { selectedFilter = f },
                        label = { Text(f, style = MaterialTheme.typography.labelMedium) },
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
        }

        when (leadsState) {
            is UiState.Loading -> {
                item {
                    Box(modifier = Modifier.fillMaxWidth().padding(40.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = PureWhite, strokeWidth = 2.dp)
                    }
                }
            }
            is UiState.Error -> {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.PeopleOutline,
                        title = "Could not load leads",
                        subtitle = leadsState.message,
                        modifier = Modifier.padding(horizontal = 20.dp).fillMaxWidth()
                    )
                }
            }
            is UiState.Success -> {
                if (filtered.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Rounded.PeopleOutline,
                            title = "No leads in this view",
                            subtitle = "Scan a WhatsApp conversation in Scanner to automatically score potential leads, or add one manually.",
                            modifier = Modifier.padding(horizontal = 20.dp).fillMaxWidth()
                        )
                    }
                } else {
                    items(filtered, key = { it.id }) { lead ->
                        LeadCard(
                            lead = lead,
                            onWhatsAppReply = {
                                val msg = lead.suggestedReply.ifBlank {
                                    "Hi ${lead.name}, following up on our discussion regarding your project!"
                                }
                                openWhatsAppWithMessage(context, lead.phone, msg)
                            },
                            onCopyReply = {
                                val msg = lead.suggestedReply.ifBlank {
                                    "Hi ${lead.name}, just checking in on our next steps!"
                                }
                                copyToClipboard(context, "FR Remind Reply", msg)
                                onNotifyMessage("Follow-up reply copied!")
                            },
                            onPromoteHigh = {
                                onUpdateLeadStage(lead, lead.stageEnum, PriorityLevel.HIGH)
                            },
                            onStageChange = { stage ->
                                onUpdateLeadStage(lead, stage, lead.priorityEnum)
                            },
                            onDelete = { onDeleteLead(lead) },
                            modifier = Modifier
                                .padding(horizontal = 20.dp, vertical = 6.dp)
                                .fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LeadCard(
    lead: Lead,
    onWhatsAppReply: () -> Unit,
    onCopyReply: () -> Unit,
    onPromoteHigh: () -> Unit,
    onStageChange: (LeadStage) -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    var expandedStages by remember { mutableStateOf(false) }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = ObsidianSurface,
        border = BorderStroke(
            width = 1.dp,
            color = if (lead.priorityEnum == PriorityLevel.HIGH) SignalCoral.copy(alpha = 0.45f) else ObsidianBorder
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                PotentialScoreRing(score = lead.scoreInt, size = 56.dp, strokeWidth = 5.dp)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = lead.name,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PriorityBadge(priority = lead.priorityEnum)
                        SourceAppPill(appName = lead.sourceApp)
                    }
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = stringResource(id = R.string.cd_delete_item),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            if (lead.projectSummary.isNotBlank()) {
                Text(
                    text = lead.projectSummary,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (lead.pendingAction.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = SignalAmber.copy(alpha = 0.12f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Next: ${lead.pendingAction}",
                        style = MaterialTheme.typography.labelLarge,
                        color = SignalAmber,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            if (lead.suggestedReply.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = ObsidianSurfaceElevated,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = "AI Suggested Reply",
                            style = MaterialTheme.typography.labelSmall,
                            color = SignalEmerald
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = lead.suggestedReply,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = ObsidianSurfaceElevated,
                    border = BorderStroke(1.dp, ObsidianBorder),
                    modifier = Modifier.clickable { expandedStages = !expandedStages }
                ) {
                    Text(
                        text = "Stage: ${lead.stageEnum.label} ▾",
                        style = MaterialTheme.typography.labelMedium,
                        color = PureWhite,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                    )
                }

                if (lead.dealValueLabel.isNotBlank()) {
                    Text(
                        text = lead.dealValueLabel,
                        style = MaterialTheme.typography.titleMedium,
                        color = SignalEmerald
                    )
                } else if (lead.nextFollowUpMillis > 0L) {
                    Text(
                        text = formatClockTime(lead.nextFollowUpMillis),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (expandedStages) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    LeadStage.entries.forEach { st ->
                        FilterChip(
                            selected = lead.stageEnum == st,
                            onClick = {
                                onStageChange(st)
                                expandedStages = false
                            },
                            label = { Text(st.label, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = PureWhite,
                                selectedLabelColor = PureBlack,
                                containerColor = ObsidianSurfaceElevated,
                                labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Button(
                    onClick = onWhatsAppReply,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = WhatsAppGreen,
                        contentColor = PureBlack
                    ),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = stringResource(id = R.string.cd_open_whatsapp),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("WhatsApp", style = MaterialTheme.typography.labelLarge)
                }

                OutlinedButton(
                    onClick = onCopyReply,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, ObsidianBorder),
                    modifier = Modifier.height(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = stringResource(id = R.string.cd_copy_reply),
                        tint = PureWhite,
                        modifier = Modifier.size(16.dp)
                    )
                }

                if (lead.priorityEnum != PriorityLevel.HIGH) {
                    OutlinedButton(
                        onClick = onPromoteHigh,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, SignalCoral.copy(alpha = 0.5f)),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PriorityHigh,
                            contentDescription = "Mark high priority",
                            tint = SignalCoral,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}
