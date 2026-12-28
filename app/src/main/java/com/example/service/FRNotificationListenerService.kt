package com.example.service

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import com.example.data.local.CapturePrefsStore
import com.example.data.local.QueuedChatCapture
import com.example.data.model.SUPPORTED_MESSAGING_APPS
import java.util.UUID

/**
 * Listens for incoming notifications from user-enabled messaging apps (WhatsApp, WhatsApp Business,
 * Telegram, Gmail, Slack, Instagram, LinkedIn, Upwork, Fiverr) and queues them locally for AI scan.
 */
class FRNotificationListenerService : NotificationListenerService() {

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        sbn ?: return
        val pkg = sbn.packageName ?: return
        if (pkg == packageName) return

        val enabledPackages = CapturePrefsStore.getEnabledPackages(applicationContext)
        if (!enabledPackages.contains(pkg)) return

        val notification = sbn.notification ?: return
        // Ignore ongoing summary notifications (e.g. "3 new messages from 2 chats")
        if ((notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0) return

        val extras = notification.extras ?: return
        val sender = extras.getCharSequence(Notification.EXTRA_CONVERSATION_TITLE)?.toString()
            ?.takeIf { it.isNotBlank() }
            ?: extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()
            ?: return

        val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()
        val normalText = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()
        val message = (bigText?.takeIf { it.isNotBlank() } ?: normalText)?.trim() ?: return

        if (message.isBlank() || message.equals("Checking for new messages", ignoreCase = true)) {
            return
        }

        val appDisplayName = SUPPORTED_MESSAGING_APPS
            .firstOrNull { it.packageName == pkg }
            ?.displayName ?: pkg.substringAfterLast('.').replaceFirstChar { it.uppercase() }

        val capture = QueuedChatCapture(
            localId = UUID.randomUUID().toString(),
            senderName = sender.take(100),
            packageName = pkg,
            appDisplayName = appDisplayName,
            messageText = message.take(3500),
            capturedAtMillis = sbn.postTime.takeIf { it > 0L } ?: System.currentTimeMillis()
        )

        CapturePrefsStore.enqueueCapture(applicationContext, capture)
        Log.d("FRChatListener", "Captured notification from $appDisplayName ($sender)")

        // Trigger lightweight nudge if message matches urgent freelance keywords
        val lower = message.lowercase()
        val isUrgentKeyword = URGENT_KEYWORDS.any { it in lower }
        if (isUrgentKeyword) {
            NotificationHelper.showNotification(
                context = applicationContext,
                title = "Urgent $appDisplayName chat: $sender",
                body = "Detected client action keyword. Tap to scan with AI & set reminder.",
                channelId = NotificationHelper.CHANNEL_CHAT_CAPTURE,
                notificationId = (capture.senderName.hashCode() and 0x7FFF) + 4000
            )
        }
    }

    companion object {
        private val URGENT_KEYWORDS = listOf(
            "quote", "quotation", "price", "budget", "invoice", "payment", "paid",
            "deadline", "urgent", "meeting", "call", "tomorrow", "asap", "proposal",
            "send", "deliver", "revision", "contract", "rate", "cost"
        )
    }
}
