package com.myandroid.app.launcher.controlcenter

import android.content.Intent
import android.provider.Settings
import android.text.format.DateUtils
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.myandroid.app.R
import com.myandroid.app.engine.theme.IconShape
import com.myandroid.app.launcher.LauncherApp
import com.myandroid.app.launcher.notifications.AppNotification
import com.myandroid.app.launcher.notifications.NotificationHub
import com.myandroid.app.launcher.ui.AppIcon
import com.myandroid.app.ui.components.springClick

/**
 * Mitteilungen im Control Center: dunkle Karten mit App-Symbol, Titel und Text.
 * Antippen öffnet, ✕ entfernt (auch aus Samsungs Liste).
 */
@Composable
fun NotificationList(
    notifications: List<AppNotification>,
    appFor: (String) -> LauncherApp?,
    iconShape: IconShape,
    onOpened: () -> Unit,
) {
    val context = LocalContext.current
    Column(Modifier.animateContentSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.notifications_title),
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
                modifier = Modifier.weight(1f),
            )
            if (notifications.isNotEmpty()) {
                Text(
                    stringResource(R.string.notifications_clear),
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White.copy(alpha = 0.7f),
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable { NotificationHub.dismissAll() }
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
        }

        if (!NotificationHub.hasAccess(context)) {
            Card(onClick = {
                runCatching {
                    context.startActivity(
                        Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                    )
                }
                onOpened()
            }) {
                Icon(Icons.Rounded.Notifications, contentDescription = null, tint = Color.White)
                Spacer(Modifier.width(12.dp))
                Text(stringResource(R.string.notifications_allow), color = Color.White)
            }
            return@Column
        }

        if (notifications.isEmpty()) {
            Text(
                stringResource(R.string.notifications_empty),
                color = Color.White.copy(alpha = 0.5f),
                style = MaterialTheme.typography.bodyMedium,
            )
        }

        notifications.take(10).forEach { item ->
            Card(onClick = {
                NotificationHub.open(item)
                onOpened()
            }) {
                val app = appFor(item.packageName)
                if (app != null) {
                    AppIcon(app = app, size = 38.dp, shape = iconShape)
                } else {
                    Icon(Icons.Rounded.Notifications, contentDescription = null, tint = Color.White, modifier = Modifier.size(38.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            item.title.ifBlank { app?.label.orEmpty() },
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        Text(
                            "  " + DateUtils.getRelativeTimeSpanString(item.postTime, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS),
                            color = Color.White.copy(alpha = 0.45f),
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                        )
                    }
                    Text(
                        item.text,
                        color = Color.White.copy(alpha = 0.75f),
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Icon(
                    Icons.Rounded.Close,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.6f),
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable { NotificationHub.dismiss(item.key) }
                        .padding(6.dp)
                        .size(18.dp),
                )
            }
        }
    }
}

@Composable
private fun Card(onClick: () -> Unit, content: @Composable () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(Color(0xFF2C2C2E).copy(alpha = 0.94f))
            .springClick(0.97f, onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) { content() }
}

/** Kleiner roter Punkt (für Symbole mit neuen Mitteilungen) – siehe AppIcon. */
@Composable
fun BadgeDot(modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(10.dp)
            .clip(CircleShape)
            .background(Color(0xFFFF3B30)),
    )
}
