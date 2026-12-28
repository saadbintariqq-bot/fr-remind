package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.LeadStage
import com.example.data.model.PriorityLevel
import com.example.data.model.ReminderCategory
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.PureBlack
import com.example.ui.theme.PureWhite

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddReminderSheet(
    onDismiss: () -> Unit,
    onSave: (
        clientName: String,
        title: String,
        notes: String,
        category: ReminderCategory,
        priority: PriorityLevel,
        sourceApp: String,
        dueAtMillis: Long,
        amountLabel: String
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var clientName by remember { mutableStateOf("") }
    var title by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var sourceApp by remember { mutableStateOf("WhatsApp") }
    var category by remember { mutableStateOf(ReminderCategory.QUOTATION) }
    var priority by remember { mutableStateOf(PriorityLevel.HIGH) }
    var selectedHours by remember { mutableIntStateOf(2) }

    val timeOptions = listOf(
        1 to "1h",
        3 to "3h",
        6 to "6h",
        24 to "Tomorrow",
        48 to "2 Days",
        168 to "Next Week"
    )
    val sources = listOf("WhatsApp", "Gmail", "Slack", "Instagram", "Upwork", "Manual")

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ObsidianSurface,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "New Client Reminder",
                style = MaterialTheme.typography.headlineMedium
            )

            OutlinedTextField(
                value = clientName,
                onValueChange = { clientName = it },
                label = { Text("Client / Lead Name") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = obsidianTextFieldColors(),
                modifier = Modifier.fillMaxWidth().testTag("reminder_client_input")
            )

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("What do you need to do?") },
                placeholder = { Text("e.g. Send logo quotation, collect 50% payment") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = obsidianTextFieldColors(),
                modifier = Modifier.fillMaxWidth().testTag("reminder_title_input")
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it },
                    label = { Text("Amount (optional)") },
                    placeholder = { Text("$850") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = obsidianTextFieldColors(),
                    modifier = Modifier.weight(1f)
                )
            }

            Text("Category", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                ReminderCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = { category = cat },
                        label = { Text(cat.label, style = MaterialTheme.typography.labelSmall) },
                        colors = obsidianChipColors()
                    )
                }
            }

            Text("Priority", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PriorityLevel.entries.forEach { p ->
                    FilterChip(
                        selected = priority == p,
                        onClick = { priority = p },
                        label = { Text(p.name, style = MaterialTheme.typography.labelSmall) },
                        colors = obsidianChipColors()
                    )
                }
            }

            Text("Notify me in", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                timeOptions.forEach { (hrs, lbl) ->
                    FilterChip(
                        selected = selectedHours == hrs,
                        onClick = { selectedHours = hrs },
                        label = { Text(lbl, style = MaterialTheme.typography.labelSmall) },
                        colors = obsidianChipColors()
                    )
                }
            }

            Text("Source App", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                sources.forEach { src ->
                    FilterChip(
                        selected = sourceApp == src,
                        onClick = { sourceApp = src },
                        label = { Text(src, style = MaterialTheme.typography.labelSmall) },
                        colors = obsidianChipColors()
                    )
                }
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Notes (optional)") },
                maxLines = 3,
                shape = RoundedCornerShape(14.dp),
                colors = obsidianTextFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(6.dp))
            Button(
                onClick = {
                    val due = System.currentTimeMillis() + selectedHours * 3_600_000L
                    onSave(clientName.trim(), title.trim(), notes.trim(), category, priority, sourceApp, due, amount.trim())
                },
                enabled = clientName.isNotBlank() && title.isNotBlank(),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PureWhite, contentColor = PureBlack),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_reminder_button")
            ) {
                Text("Save Reminder & Schedule Alert", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddLeadSheet(
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        phone: String,
        sourceApp: String,
        projectSummary: String,
        priority: PriorityLevel,
        score: Int,
        stage: LeadStage,
        pendingAction: String,
        dealValue: String
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var summary by remember { mutableStateOf("") }
    var pendingAction by remember { mutableStateOf("") }
    var dealValue by remember { mutableStateOf("") }
    var sourceApp by remember { mutableStateOf("WhatsApp") }
    var priority by remember { mutableStateOf(PriorityLevel.HIGH) }
    var stage by remember { mutableStateOf(LeadStage.HOT) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ObsidianSurface,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Add Client / Lead", style = MaterialTheme.typography.headlineMedium)

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Client or Company Name") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = obsidianTextFieldColors(),
                modifier = Modifier.fillMaxWidth().testTag("lead_name_input")
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("WhatsApp #") },
                    placeholder = { Text("+92300...") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = obsidianTextFieldColors(),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = dealValue,
                    onValueChange = { dealValue = it },
                    label = { Text("Est. Value") },
                    placeholder = { Text("$1,200") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = obsidianTextFieldColors(),
                    modifier = Modifier.weight(1f)
                )
            }

            OutlinedTextField(
                value = summary,
                onValueChange = { summary = it },
                label = { Text("Project Scope") },
                maxLines = 2,
                shape = RoundedCornerShape(14.dp),
                colors = obsidianTextFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = pendingAction,
                onValueChange = { pendingAction = it },
                label = { Text("Next Action / Follow-Up") },
                placeholder = { Text("Send quotation today") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = obsidianTextFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )

            Text("Priority", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PriorityLevel.entries.forEach { p ->
                    FilterChip(
                        selected = priority == p,
                        onClick = { priority = p },
                        label = { Text(p.name, style = MaterialTheme.typography.labelSmall) },
                        colors = obsidianChipColors()
                    )
                }
            }

            Text("Stage", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf(LeadStage.NEW, LeadStage.HOT, LeadStage.QUOTED, LeadStage.ACTIVE, LeadStage.PAYMENT_DUE).forEach { st ->
                    FilterChip(
                        selected = stage == st,
                        onClick = { stage = st },
                        label = { Text(st.label, style = MaterialTheme.typography.labelSmall) },
                        colors = obsidianChipColors()
                    )
                }
            }

            Text("Channel", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf("WhatsApp", "Instagram", "LinkedIn", "Gmail", "Upwork", "Fiverr").forEach { src ->
                    FilterChip(
                        selected = sourceApp == src,
                        onClick = { sourceApp = src },
                        label = { Text(src, style = MaterialTheme.typography.labelSmall) },
                        colors = obsidianChipColors()
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Button(
                onClick = {
                    val baseScore = when (priority) {
                        PriorityLevel.HIGH -> 88
                        PriorityLevel.MEDIUM -> 65
                        PriorityLevel.LOW -> 40
                    }
                    onSave(
                        name.trim(),
                        phone.trim(),
                        sourceApp,
                        summary.trim(),
                        priority,
                        baseScore,
                        stage,
                        pendingAction.trim(),
                        dealValue.trim()
                    )
                },
                enabled = name.isNotBlank(),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PureWhite, contentColor = PureBlack),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_lead_button")
            ) {
                Text("Add to Lead Pipeline", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
fun obsidianTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = PureWhite,
    unfocusedBorderColor = ObsidianBorder,
    focusedContainerColor = ObsidianSurfaceElevated,
    unfocusedContainerColor = ObsidianSurfaceElevated,
    focusedLabelColor = PureWhite,
    unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
    cursorColor = PureWhite
)

@Composable
fun obsidianChipColors() = FilterChipDefaults.filterChipColors(
    selectedContainerColor = PureWhite,
    selectedLabelColor = PureBlack,
    containerColor = ObsidianSurfaceElevated,
    labelColor = MaterialTheme.colorScheme.onSurfaceVariant
)
