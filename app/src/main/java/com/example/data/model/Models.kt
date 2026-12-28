package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class PriorityLevel {
    HIGH, MEDIUM, LOW;

    companion object {
        fun fromRaw(raw: String?): PriorityLevel =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: MEDIUM
    }
}

enum class ReminderCategory(val label: String) {
    QUOTATION("Quotation"),
    MEETING("Meeting"),
    DEADLINE("Deadline"),
    PAYMENT("Payment"),
    FOLLOW_UP("Follow-Up");

    companion object {
        fun fromRaw(raw: String?): ReminderCategory =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: FOLLOW_UP
    }
}

enum class ReminderStatus {
    PENDING, DONE, OVERDUE;

    companion object {
        fun fromRaw(raw: String?): ReminderStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: PENDING
    }
}

enum class LeadStage(val label: String) {
    NEW("New"),
    HOT("Hot Lead"),
    QUOTED("Quoted"),
    ACTIVE("Active"),
    PAYMENT_DUE("Payment Due"),
    WON("Won"),
    COLD("Cold");

    companion object {
        fun fromRaw(raw: String?): LeadStage =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: NEW
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val defaultCurrency: String = "USD",
    val dailyDigestHour: Long = 9L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Reminder(
    @DocumentId val id: String = "",
    val userId: String = "",
    val clientName: String = "",
    val title: String = "",
    val notes: String = "",
    val category: String = ReminderCategory.FOLLOW_UP.name,
    val priority: String = PriorityLevel.MEDIUM.name,
    val status: String = ReminderStatus.PENDING.name,
    val sourceApp: String = "WhatsApp",
    val dueAtMillis: Long = 0L,
    val amountLabel: String = "",
    val leadId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val categoryEnum: ReminderCategory get() = ReminderCategory.fromRaw(category)
    val priorityEnum: PriorityLevel get() = PriorityLevel.fromRaw(priority)
    val statusEnum: ReminderStatus get() = ReminderStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class Lead(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val phone: String = "",
    val sourceApp: String = "WhatsApp",
    val projectSummary: String = "",
    val priority: String = PriorityLevel.MEDIUM.name,
    val potentialScore: Long = 50L,
    val stage: String = LeadStage.NEW.name,
    val pendingAction: String = "",
    val suggestedReply: String = "",
    val lastMessageSnippet: String = "",
    val dealValueLabel: String = "",
    val nextFollowUpMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val priorityEnum: PriorityLevel get() = PriorityLevel.fromRaw(priority)
    val stageEnum: LeadStage get() = LeadStage.fromRaw(stage)
    val scoreInt: Int get() = potentialScore.toInt().coerceIn(0, 100)
}

@Keep
@IgnoreExtraProperties
data class CapturedChat(
    @DocumentId val id: String = "",
    val userId: String = "",
    val senderName: String = "",
    val sourceApp: String = "WhatsApp",
    val messageText: String = "",
    val capturedAtMillis: Long = 0L,
    val analyzed: Boolean = false,
    val aiSummary: String = "",
    val aiScore: Long = 0L,
    val aiPriority: String = PriorityLevel.MEDIUM.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val aiPriorityEnum: PriorityLevel get() = PriorityLevel.fromRaw(aiPriority)
}

@Keep
@IgnoreExtraProperties
data class ConnectedApp(
    @DocumentId val id: String = "",
    val userId: String = "",
    val packageName: String = "",
    val displayName: String = "",
    val enabled: Boolean = false,
    val category: String = "Messaging",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class SupportedAppSpec(
    val packageName: String,
    val displayName: String,
    val category: String,
    val defaultEnabled: Boolean
)

val SUPPORTED_MESSAGING_APPS = listOf(
    SupportedAppSpec("com.whatsapp", "WhatsApp", "Messaging", true),
    SupportedAppSpec("com.whatsapp.w4b", "WhatsApp Business", "Messaging", true),
    SupportedAppSpec("org.telegram.messenger", "Telegram", "Messaging", false),
    SupportedAppSpec("com.google.android.gm", "Gmail", "Email", false),
    SupportedAppSpec("com.Slack", "Slack", "Work", false),
    SupportedAppSpec("com.instagram.android", "Instagram", "Social", false),
    SupportedAppSpec("com.linkedin.android", "LinkedIn", "Professional", false),
    SupportedAppSpec("com.upwork.android.apps.main", "Upwork", "Freelance", false),
    SupportedAppSpec("com.fiverr.fiverr", "Fiverr", "Freelance", false)
)

data class ChatAnalysisResult(
    val clientName: String,
    val sourceApp: String,
    val projectSummary: String,
    val potentialScore: Int,
    val priority: PriorityLevel,
    val stage: LeadStage,
    val dealValueLabel: String,
    val pendingActionSummary: String,
    val suggestedReply: String,
    val detectedReminders: List<DetectedReminderItem>
)

data class DetectedReminderItem(
    val title: String,
    val category: ReminderCategory,
    val priority: PriorityLevel,
    val dueInHours: Int,
    val amountLabel: String,
    val reason: String
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

sealed interface AiScanState {
    data object Idle : AiScanState
    data object Analyzing : AiScanState
    data class ResultReady(val result: ChatAnalysisResult, val sourceChatId: String?) : AiScanState
    data class Error(val message: String) : AiScanState
}
