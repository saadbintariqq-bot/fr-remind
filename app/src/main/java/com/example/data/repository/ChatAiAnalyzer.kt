package com.example.data.repository

import android.util.Log
import com.example.data.model.ChatAnalysisResult
import com.example.data.model.DetectedReminderItem
import com.example.data.model.LeadStage
import com.example.data.model.PriorityLevel
import com.example.data.model.ReminderCategory
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "ChatAiAnalyzer"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

class ChatAiAnalyzer {

    private val reminderItemSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Short actionable reminder title (max 80 chars)"),
            "category" to Schema.enumeration(
                values = listOf("QUOTATION", "MEETING", "DEADLINE", "PAYMENT", "FOLLOW_UP"),
                description = "Reminder category"
            ),
            "priority" to Schema.enumeration(
                values = listOf("HIGH", "MEDIUM", "LOW"),
                description = "Urgency level"
            ),
            "dueInHours" to Schema.integer(description = "Recommended hours from now to trigger alert (1 to 168)"),
            "amountLabel" to Schema.string(description = "Price/invoice amount if mentioned, else empty string"),
            "reason" to Schema.string(description = "Short explanation extracted from chat")
        )
    )

    private val analysisSchema = Schema.obj(
        properties = mapOf(
            "clientName" to Schema.string(description = "Detected client or lead name"),
            "projectSummary" to Schema.string(description = "1-2 sentence summary of what the client wants or discussed"),
            "potentialScore" to Schema.integer(description = "Lead conversion potential score from 0 to 100"),
            "priority" to Schema.enumeration(
                values = listOf("HIGH", "MEDIUM", "LOW"),
                description = "Overall lead priority"
            ),
            "stage" to Schema.enumeration(
                values = listOf("NEW", "HOT", "QUOTED", "ACTIVE", "PAYMENT_DUE", "WON", "COLD"),
                description = "Recommended lead pipeline stage"
            ),
            "dealValueLabel" to Schema.string(description = "Estimated or mentioned deal value e.g. $1,200 or PKR 85,000, else empty string"),
            "pendingActionSummary" to Schema.string(description = "Crisp headline of what freelancer forgot or must do next"),
            "suggestedReply" to Schema.string(description = "Ready-to-send polite WhatsApp reply matching the client language tone (English/Roman Urdu)"),
            "detectedReminders" to Schema.array(
                items = reminderItemSchema,
                description = "1 to 4 actionable reminders detected (quotations, meetings, deadlines, payments, follow-ups)"
            )
        )
    )

    private val systemPrompt = content {
        text(
            """
            You are an elite executive assistant for a busy freelancer using FR Remind.
            Analyze client messages from WhatsApp, WhatsApp Business, Telegram, Gmail, Slack, Instagram, LinkedIn, Upwork, or Fiverr.
            Messages may be in English, Urdu, or Roman Urdu (like "quotation bhej do", "payment kab milay gi", "kal meeting hai").
            Always:
            1. Detect pending quotations NOT yet sent.
            2. Detect meetings/calls that need scheduling or attendance.
            3. Detect project deadlines and urgent deliverables.
            4. Detect pending or overdue payments/invoices to collect.
            5. Score lead potential from 0-100 accurately: high budget, clear scope, urgency, or asking for quote = 75-98 (HIGH).
            6. Draft a short, warm, ready-to-send reply message matching the client's tone.
            7. Output 1 to 4 crisp reminders with realistic dueInHours (e.g., urgent quote=2h, meeting=6h, payment=4h, follow-up=24h).
            """.trimIndent()
        )
    }

    private fun buildConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = analysisSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildConfig(ThinkingLevel.LOW),
            systemInstruction = systemPrompt
        )
    }

    private val fallbackModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildConfig(ThinkingLevel.MINIMAL),
            systemInstruction = systemPrompt
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(block: suspend (GenerativeModel) -> T): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; falling back to gemini-3.5-flash-lite", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    suspend fun analyzeChat(
        senderHint: String,
        sourceApp: String,
        chatText: String
    ): ChatAnalysisResult {
        val prompt = """
            App Source: $sourceApp
            Sender Hint: ${senderHint.ifBlank { "Unknown (infer from transcript)" }}
            
            Chat Message / Transcript:
            $chatText
        """.trimIndent()

        val jsonText = runWithFallback { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }

        if (jsonText.isBlank()) {
            throw IllegalStateException("AI returned an empty analysis response.")
        }

        val json = JSONObject(jsonText)
        val remindersArray = json.optJSONArray("detectedReminders")
        val detected = buildList {
            if (remindersArray != null) {
                for (i in 0 until remindersArray.length()) {
                    val obj = remindersArray.optJSONObject(i) ?: continue
                    add(
                        DetectedReminderItem(
                            title = obj.optString("title", "Follow up with client"),
                            category = ReminderCategory.fromRaw(obj.optString("category")),
                            priority = PriorityLevel.fromRaw(obj.optString("priority")),
                            dueInHours = obj.optInt("dueInHours", 4).coerceIn(1, 168),
                            amountLabel = obj.optString("amountLabel", ""),
                            reason = obj.optString("reason", "")
                        )
                    )
                }
            }
        }

        return ChatAnalysisResult(
            clientName = json.optString("clientName", senderHint.ifBlank { "Client" }),
            sourceApp = sourceApp.ifBlank { "WhatsApp" },
            projectSummary = json.optString("projectSummary", ""),
            potentialScore = json.optInt("potentialScore", 50).coerceIn(0, 100),
            priority = PriorityLevel.fromRaw(json.optString("priority")),
            stage = LeadStage.fromRaw(json.optString("stage")),
            dealValueLabel = json.optString("dealValueLabel", ""),
            pendingActionSummary = json.optString("pendingActionSummary", "Follow up required"),
            suggestedReply = json.optString("suggestedReply", ""),
            detectedReminders = detected
        )
    }
}
