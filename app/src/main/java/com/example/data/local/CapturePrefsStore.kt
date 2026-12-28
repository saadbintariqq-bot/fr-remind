package com.example.data.local

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class QueuedChatCapture(
    val localId: String,
    val senderName: String,
    val packageName: String,
    val appDisplayName: String,
    val messageText: String,
    val capturedAtMillis: Long
)

/**
 * Lightweight SharedPreferences bridge shared between FRNotificationListenerService
 * (which runs in the background without an Activity) and the signed-in Firestore repository.
 */
object CapturePrefsStore {
    private const val PREFS_NAME = "fr_remind_capture_bridge"
    private const val KEY_ENABLED_PACKAGES = "enabled_packages"
    private const val KEY_QUEUED_CAPTURES = "queued_captures"
    private const val MAX_QUEUE_SIZE = 40

    private val DEFAULT_PACKAGES = setOf("com.whatsapp", "com.whatsapp.w4b")

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getEnabledPackages(context: Context): Set<String> {
        return prefs(context).getStringSet(KEY_ENABLED_PACKAGES, DEFAULT_PACKAGES) ?: DEFAULT_PACKAGES
    }

    fun setEnabledPackages(context: Context, packages: Set<String>) {
        prefs(context).edit().putStringSet(KEY_ENABLED_PACKAGES, packages).apply()
    }

    @Synchronized
    fun enqueueCapture(context: Context, capture: QueuedChatCapture) {
        val current = getQueuedCaptures(context).toMutableList()
        // Deduplicate identical message from same sender within 30 seconds
        val isDuplicate = current.any {
            it.senderName.equals(capture.senderName, ignoreCase = true) &&
                it.messageText == capture.messageText &&
                kotlin.math.abs(it.capturedAtMillis - capture.capturedAtMillis) < 30_000L
        }
        if (isDuplicate) return

        current.add(0, capture)
        val trimmed = current.take(MAX_QUEUE_SIZE)
        val jsonArray = JSONArray()
        trimmed.forEach { item ->
            jsonArray.put(
                JSONObject().apply {
                    put("localId", item.localId)
                    put("senderName", item.senderName)
                    put("packageName", item.packageName)
                    put("appDisplayName", item.appDisplayName)
                    put("messageText", item.messageText)
                    put("capturedAtMillis", item.capturedAtMillis)
                }
            )
        }
        prefs(context).edit().putString(KEY_QUEUED_CAPTURES, jsonArray.toString()).apply()
    }

    @Synchronized
    fun getQueuedCaptures(context: Context): List<QueuedChatCapture> {
        val raw = prefs(context).getString(KEY_QUEUED_CAPTURES, null) ?: return emptyList()
        return try {
            val array = JSONArray(raw)
            (0 until array.length()).mapNotNull { idx ->
                val obj = array.optJSONObject(idx) ?: return@mapNotNull null
                QueuedChatCapture(
                    localId = obj.optString("localId"),
                    senderName = obj.optString("senderName"),
                    packageName = obj.optString("packageName"),
                    appDisplayName = obj.optString("appDisplayName"),
                    messageText = obj.optString("messageText"),
                    capturedAtMillis = obj.optLong("capturedAtMillis")
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    @Synchronized
    fun clearQueuedCaptures(context: Context) {
        prefs(context).edit().remove(KEY_QUEUED_CAPTURES).apply()
    }
}
