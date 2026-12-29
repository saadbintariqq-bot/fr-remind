package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Work
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import com.example.core.shareInstalledApk
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.data.model.ConnectedApp
import com.example.data.model.UiState
import com.example.service.NotificationHelper
import com.example.ui.components.BrandMarkHeader
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.PureBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.SignalCoral
import com.example.ui.theme.SignalCyan
import com.example.ui.theme.SignalEmerald
import com.example.ui.theme.WhatsAppGreen

@Composable
fun ConnectScreen(
    userEmail: String,
    userName: String,
    connectedAppsState: UiState<List<ConnectedApp>>,
    onToggleApp: (ConnectedApp, Boolean, List<ConnectedApp>) -> Unit,
    onSignOut: () -> Unit,
    onNotifyMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    var sharingApk by remember { mutableStateOf(false) }

    var listenerEnabled by remember { mutableStateOf(NotificationHelper.isNotificationListenerEnabled(context)) }
    var notifPermissionGranted by remember { mutableStateOf(NotificationHelper.hasNotificationPermission(context)) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                listenerEnabled = NotificationHelper.isNotificationListenerEnabled(context)
                notifPermissionGranted = NotificationHelper.hasNotificationPermission(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        notifPermissionGranted = granted
        onNotifyMessage(
            if (granted) "Notification alerts enabled!"
            else "Notification permission denied. Enable it in Android Settings."
        )
    }

    val apps = (connectedAppsState as? UiState.Success)?.data.orEmpty()

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 104.dp)
    ) {
        item {
            BrandMarkHeader(
                title = "Connect Apps",
                subtitle = "WhatsApp, email & freelance channels"
            )
        }

        // System Permissions Cards
        item {
            Column(
                modifier = Modifier.padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Notification Listener Access (reads WhatsApp/app notifications)
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = ObsidianSurface,
                    border = BorderStroke(
                        1.dp,
                        if (listenerEnabled) SignalEmerald.copy(alpha = 0.55f) else SignalAmber.copy(alpha = 0.55f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(if (listenerEnabled) SignalEmerald.copy(alpha = 0.16f) else SignalAmber.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (listenerEnabled) Icons.Rounded.CheckCircle else Icons.Rounded.Security,
                                    contentDescription = null,
                                    tint = if (listenerEnabled) SignalEmerald else SignalAmber,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (listenerEnabled) "Chat Reader Active" else "Enable WhatsApp Chat Reader",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = if (listenerEnabled) {
                                        "Capturing incoming notifications from enabled apps."
                                    } else {
                                        "Grant Android Notification Access so FR Remind reads client messages as they arrive."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Button(
                            onClick = { NotificationHelper.openNotificationListenerSettings(context) },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (listenerEnabled) ObsidianSurfaceElevated else PureWhite,
                                contentColor = if (listenerEnabled) PureWhite else PureBlack
                            ),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("notification_access_button")
                        ) {
                            Text(
                                text = if (listenerEnabled) "Manage Notification Access" else "Grant Notification Access",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }

                // Runtime POST_NOTIFICATIONS Card
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = ObsidianSurface,
                    border = BorderStroke(1.dp, ObsidianBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (notifPermissionGranted) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsOff,
                                contentDescription = null,
                                tint = if (notifPermissionGranted) SignalEmerald else SignalCoral,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Reminder Push Alerts", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = if (notifPermissionGranted) "Ready to notify deadlines & payments" else "Tap to allow deadline alerts",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            if (!notifPermissionGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                Button(
                                    onClick = {
                                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = PureWhite, contentColor = PureBlack),
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) {
                                    Text("Allow Alerts", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                            OutlinedButton(
                                onClick = {
                                    if (!notifPermissionGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        NotificationHelper.showNotification(
                                            context = context,
                                            title = "FR Remind Alert Active",
                                            body = "You'll be notified on time for client quotations, meetings, deadlines & payments.",
                                            channelId = NotificationHelper.CHANNEL_URGENT
                                        )
                                        onNotifyMessage("Test notification sent!")
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, ObsidianBorder),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("send_test_alert_button")
                            ) {
                                Text("Send Test Alert", color = PureWhite, style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }
        }

        // Connected Apps List
        item {
            Spacer(modifier = Modifier.height(22.dp))
            Text(
                text = "Monitored Apps",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(horizontal = 20.dp)
            )
            Text(
                text = "Choose which client apps FR Remind should listen to for follow-ups.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
        }

        when (connectedAppsState) {
            is UiState.Loading -> {
                item {
                    Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = PureWhite, strokeWidth = 2.dp)
                    }
                }
            }
            is UiState.Error -> {
                item {
                    Text(
                        text = connectedAppsState.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = SignalCoral,
                        modifier = Modifier.padding(horizontal = 20.dp)
                    )
                }
            }
            is UiState.Success -> {
                items(apps, key = { it.packageName }) { app ->
                    ConnectedAppRow(
                        app = app,
                        onToggle = { enabled -> onToggleApp(app, enabled, apps) },
                        modifier = Modifier
                            .padding(horizontal = 20.dp, vertical = 5.dp)
                            .fillMaxWidth()
                    )
                }
            }
        }

        // Share installed APK directly to WhatsApp / Android Share Sheet
        item {
            Spacer(modifier = Modifier.height(20.dp))
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = ObsidianSurface,
                border = BorderStroke(1.dp, SignalEmerald.copy(alpha = 0.4f)),
                modifier = Modifier
                    .padding(horizontal = 20.dp)
                    .fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Share App APK on WhatsApp", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "Sends this installed FR-Remind.apk directly through Android Share Sheet so friends or your other phone can install it.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = {
                            if (!sharingApk) {
                                sharingApk = true
                                scope.launch {
                                    shareInstalledApk(context).onFailure {
                                        onNotifyMessage("Could not share APK: ${it.localizedMessage}")
                                    }
                                    sharingApk = false
                                }
                            }
                        },
                        enabled = !sharingApk,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = WhatsAppGreen,
                            contentColor = PureBlack
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("share_apk_button")
                    ) {
                        if (sharingApk) {
                            CircularProgressIndicator(
                                color = PureBlack,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Share,
                                contentDescription = "Share FR Remind APK",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Share FR-Remind.apk", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }

        // Account & Sign Out
        item {
            Spacer(modifier = Modifier.height(16.dp))
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = ObsidianSurface,
                border = BorderStroke(1.dp, ObsidianBorder),
                modifier = Modifier
                    .padding(horizontal = 20.dp)
                    .fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(16.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(userName.ifBlank { "Freelancer" }, style = MaterialTheme.typography.titleMedium)
                        Text(
                            userEmail.ifBlank { "Google Account" },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedButton(
                        onClick = onSignOut,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, SignalCoral.copy(alpha = 0.5f)),
                        modifier = Modifier.height(48.dp).testTag("sign_out_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Logout,
                            contentDescription = stringResource(id = R.string.cd_sign_out),
                            tint = SignalCoral,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Sign Out", color = SignalCoral, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
private fun ConnectedAppRow(
    app: ConnectedApp,
    onToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val icon = when (app.category) {
        "Email" -> Icons.Rounded.Email
        "Freelance", "Work", "Professional" -> Icons.Rounded.Work
        else -> Icons.Rounded.ChatBubble
    }
    val tint: Color = when {
        app.displayName.contains("WhatsApp", ignoreCase = true) -> WhatsAppGreen
        app.displayName.contains("Gmail", ignoreCase = true) -> SignalCoral
        app.displayName.contains("Slack", ignoreCase = true) || app.displayName.contains("LinkedIn", ignoreCase = true) -> SignalCyan
        app.displayName.contains("Upwork", ignoreCase = true) || app.displayName.contains("Fiverr", ignoreCase = true) -> SignalEmerald
        else -> PureWhite
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = ObsidianSurface,
        border = BorderStroke(1.dp, if (app.enabled) tint.copy(alpha = 0.4f) else ObsidianBorder)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(tint.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(app.displayName, style = MaterialTheme.typography.titleSmall)
                Text(
                    text = app.category,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = app.enabled,
                onCheckedChange = onToggle,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = PureBlack,
                    checkedTrackColor = SignalEmerald,
                    uncheckedThumbColor = PureWhite,
                    uncheckedTrackColor = ObsidianSurfaceElevated
                ),
                modifier = Modifier.testTag("toggle_app_${app.packageName}")
            )
        }
    }
}
