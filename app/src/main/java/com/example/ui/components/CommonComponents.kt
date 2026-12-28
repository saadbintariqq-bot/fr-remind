package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AttachMoney
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.PriorityLevel
import com.example.data.model.ReminderCategory
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.PureBlack
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.SignalAmberDim
import com.example.ui.theme.SignalCoral
import com.example.ui.theme.SignalCoralDim
import com.example.ui.theme.SignalCyan
import com.example.ui.theme.SignalCyanDim
import com.example.ui.theme.SignalEmerald
import com.example.ui.theme.SignalEmeraldDim
import com.example.ui.theme.SignalViolet
import com.example.ui.theme.SignalVioletDim
import com.example.ui.theme.WhatsAppGreen
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun BrandMarkHeader(
    title: String,
    subtitle: String,
    trailing: @Composable (() -> Unit)? = null
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(PureBlack)
                .border(1.dp, ObsidianBorder, RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.fr_icon_foreground),
                contentDescription = stringResource(id = R.string.cd_brand_logo),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (trailing != null) {
            trailing()
        }
    }
}

fun priorityColor(priority: PriorityLevel): Color = when (priority) {
    PriorityLevel.HIGH -> SignalCoral
    PriorityLevel.MEDIUM -> SignalAmber
    PriorityLevel.LOW -> SignalEmerald
}

fun priorityContainerColor(priority: PriorityLevel): Color = when (priority) {
    PriorityLevel.HIGH -> SignalCoralDim
    PriorityLevel.MEDIUM -> SignalAmberDim
    PriorityLevel.LOW -> SignalEmeraldDim
}

fun categoryColor(category: ReminderCategory): Color = when (category) {
    ReminderCategory.PAYMENT -> SignalEmerald
    ReminderCategory.QUOTATION -> SignalAmber
    ReminderCategory.MEETING -> SignalCyan
    ReminderCategory.DEADLINE -> SignalViolet
    ReminderCategory.FOLLOW_UP -> SignalCoral
}

fun categoryBg(category: ReminderCategory): Color = when (category) {
    ReminderCategory.PAYMENT -> SignalEmeraldDim
    ReminderCategory.QUOTATION -> SignalAmberDim
    ReminderCategory.MEETING -> SignalCyanDim
    ReminderCategory.DEADLINE -> SignalVioletDim
    ReminderCategory.FOLLOW_UP -> SignalCoralDim
}

fun categoryIcon(category: ReminderCategory): ImageVector = when (category) {
    ReminderCategory.PAYMENT -> Icons.Rounded.AttachMoney
    ReminderCategory.QUOTATION -> Icons.Rounded.Description
    ReminderCategory.MEETING -> Icons.Rounded.CalendarMonth
    ReminderCategory.DEADLINE -> Icons.Rounded.Event
    ReminderCategory.FOLLOW_UP -> Icons.Rounded.Replay
}

@Composable
fun PriorityBadge(priority: PriorityLevel) {
    val fg = priorityColor(priority)
    val bg = priorityContainerColor(priority)
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = bg,
        border = androidx.compose.foundation.BorderStroke(1.dp, fg.copy(alpha = 0.35f))
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(fg)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = priority.name,
                style = MaterialTheme.typography.labelSmall,
                color = fg
            )
        }
    }
}

@Composable
fun CategoryBadge(category: ReminderCategory) {
    val fg = categoryColor(category)
    val bg = categoryBg(category)
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = bg
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            Icon(
                imageVector = categoryIcon(category),
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(12.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = category.label.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = fg
            )
        }
    }
}

@Composable
fun SourceAppPill(appName: String) {
    val tint = if (appName.contains("WhatsApp", ignoreCase = true)) {
        WhatsAppGreen
    } else if (appName.contains("Gmail", ignoreCase = true)) {
        SignalCoral
    } else if (appName.contains("Slack", ignoreCase = true) || appName.contains("LinkedIn", ignoreCase = true)) {
        SignalCyan
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        shape = RoundedCornerShape(8.dp),
        color = ObsidianSurfaceElevated,
        border = androidx.compose.foundation.BorderStroke(1.dp, ObsidianBorder)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.ChatBubble,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(11.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = appName,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun PotentialScoreRing(
    score: Int,
    size: Dp = 54.dp,
    strokeWidth: Dp = 5.dp
) {
    val clamped = score.coerceIn(0, 100)
    val ringColor = when {
        clamped >= 78 -> SignalEmerald
        clamped >= 50 -> SignalAmber
        else -> SignalCoral
    }
    Box(
        modifier = Modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = Stroke(width = strokeWidth.toPx(), cap = StrokeCap.Round)
            drawArc(
                color = ObsidianBorder,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                style = stroke
            )
            drawArc(
                color = ringColor,
                startAngle = -90f,
                sweepAngle = 360f * (clamped / 100f),
                useCenter = false,
                style = stroke
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "$clamped",
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = ringColor
            )
        }
    }
}

@Composable
fun EmptyStateCard(
    icon: ImageVector = Icons.Rounded.NotificationsActive,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, ObsidianBorder)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(ObsidianSurfaceElevated)
                    .border(1.dp, ObsidianBorder, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(24.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

fun formatRelativeDue(dueAtMillis: Long): String {
    if (dueAtMillis <= 0L) return "No due time"
    val diffMs = dueAtMillis - System.currentTimeMillis()
    val absMin = kotlin.math.abs(diffMs) / 60_000L
    return when {
        diffMs < -60_000L && absMin < 60L -> "${absMin}m overdue"
        diffMs < -3_600_000L && absMin < 1440L -> "${absMin / 60L}h overdue"
        diffMs < -86_400_000L -> "Overdue • ${SimpleDateFormat("MMM d", Locale.getDefault()).format(Date(dueAtMillis))}"
        diffMs in 0L..3_599_999L -> "In ${kotlin.math.max(1L, absMin)}m"
        diffMs in 3_600_000L..86_399_999L -> "In ${absMin / 60L}h"
        else -> SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()).format(Date(dueAtMillis))
    }
}

fun formatClockTime(millis: Long): String {
    if (millis <= 0L) return ""
    return SimpleDateFormat("h:mm a • MMM d", Locale.getDefault()).format(Date(millis))
}

fun openWhatsAppWithMessage(context: Context, phone: String, message: String) {
    val cleanPhone = phone.replace(Regex("[^0-9]"), "")
    val encoded = URLEncoder.encode(message, "UTF-8")
    val url = if (cleanPhone.length >= 7) {
        "https://api.whatsapp.com/send?phone=$cleanPhone&text=$encoded"
    } else {
        "https://api.whatsapp.com/send?text=$encoded"
    }
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(intent) }
}

fun copyToClipboard(context: Context, label: String, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    clipboard?.setPrimaryClip(ClipData.newPlainText(label, text))
}
