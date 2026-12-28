package com.example.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class ReminderNotificationReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val title = intent.getStringExtra(NotificationHelper.EXTRA_TITLE) ?: "FR Remind Alert"
        val body = intent.getStringExtra(NotificationHelper.EXTRA_BODY) ?: "You have a scheduled client follow-up."
        val channel = intent.getStringExtra(NotificationHelper.EXTRA_CHANNEL) ?: NotificationHelper.CHANNEL_REMINDERS
        val notifId = intent.getIntExtra(
            NotificationHelper.EXTRA_NOTIF_ID,
            (System.currentTimeMillis() and 0xFFFF).toInt()
        )
        NotificationHelper.showNotification(context, title, body, channel, notifId)
    }
}

class BootCompletedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            NotificationHelper.ensureChannels(context)
        }
    }
}
