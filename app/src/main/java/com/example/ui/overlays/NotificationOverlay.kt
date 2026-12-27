package com.example.ui.overlays

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.InstalledApp
import com.example.data.model.NotificationGroup
import com.example.ui.components.RealDrawableIcon
import com.example.ui.components.glassSurface
import com.example.ui.theme.LocalOsGlassColors
import com.example.ui.theme.SignalGreen
import com.example.ui.theme.TitaniumBlue
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun NotificationOverlay(
    groups: List<NotificationGroup>,
    hasAccess: Boolean,
    hideSensitive: Boolean,
    installedApps: List<InstalledApp>,
    onDismissOverlay: () -> Unit,
    onGrantAccess: () -> Unit,
    onToggleHideSensitive: (Boolean) -> Unit,
    onOpenNotification: (String) -> Unit,
    onDismissNotification: (String) -> Unit,
    onClearAll: () -> Unit,
) {
    val glass = LocalOsGlassColors.current
    val appByPkg = installedApps.associateBy { it.packageName }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(glass.scrim.copy(alpha = if (glass.isDark) 0.80f else 0.65f))
            .clickable(onClick = onDismissOverlay),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 18.dp, vertical = 10.dp)
                .clickable(enabled = false) {},
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.notifications),
                    color = Color.White,
                    style = MaterialTheme.typography.headlineMedium,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { onToggleHideSensitive(!hideSensitive) }) {
                        Icon(
                            imageVector = if (hideSensitive) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                            contentDescription = stringResource(R.string.notif_hide_sensitive),
                            tint = Color.White,
                        )
                    }
                    if (groups.isNotEmpty() && hasAccess) {
                        TextButton(onClick = onClearAll) {
                            Text(stringResource(R.string.notif_clear_all), color = TitaniumBlue)
                        }
                    }
                    IconButton(onClick = onDismissOverlay) {
                        Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.done), tint = Color.White)
                    }
                }
            }

            // Local-only privacy badge
            Row(
                modifier = Modifier
                    .glassSurface(shape = RoundedCornerShape(14.dp), fillAlpha = 0.42f)
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(Icons.Rounded.Shield, contentDescription = null, tint = SignalGreen, modifier = Modifier.size(14.dp))
                Text(
                    text = stringResource(R.string.notif_local_badge),
                    color = Color.White.copy(alpha = 0.9f),
                    style = MaterialTheme.typography.labelSmall,
                )
            }

            Spacer(Modifier.height(14.dp))

            if (!hasAccess) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .glassSurface(shape = RoundedCornerShape(28.dp), strong = true)
                        .padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = TitaniumBlue, modifier = Modifier.size(44.dp))
                    Text(
                        text = stringResource(R.string.notif_permission_title),
                        color = glass.textOnGlass,
                        style = MaterialTheme.typography.titleLarge,
                    )
                    Text(
                        text = stringResource(R.string.notif_permission_body),
                        color = glass.mutedOnGlass,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Button(onClick = onGrantAccess) {
                        Text(stringResource(R.string.notif_grant_btn))
                    }
                }
            } else if (groups.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.NotificationsNone, contentDescription = null, tint = Color.White.copy(alpha = 0.7f), modifier = Modifier.size(48.dp))
                        Text(stringResource(R.string.notif_empty_title), color = Color.White, style = MaterialTheme.typography.titleLarge)
                        Text(stringResource(R.string.notif_empty_body), color = Color.White.copy(alpha = 0.7f), style = MaterialTheme.typography.bodyMedium)
                    }
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    items(groups, key = { it.packageName }) { group ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .glassSurface(shape = RoundedCornerShape(24.dp), strong = true)
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Box(modifier = Modifier.size(24.dp)) {
                                        RealDrawableIcon(
                                            drawable = appByPkg[group.packageName]?.icon,
                                            contentDescription = group.appName,
                                        )
                                    }
                                    Text(
                                        text = "${group.appName} (${group.notifications.size})",
                                        color = glass.textOnGlass,
                                        style = MaterialTheme.typography.labelLarge,
                                    )
                                }
                                Text(
                                    text = formatTime(group.latestTimeMillis),
                                    color = glass.mutedOnGlass,
                                    style = MaterialTheme.typography.labelSmall,
                                )
                            }

                            group.notifications.forEach { card ->
                                val redact = hideSensitive && (card.isSensitive || card.text.isNotBlank())
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .glassSurface(shape = RoundedCornerShape(16.dp), fillAlpha = if (glass.isDark) 0.40f else 0.70f)
                                        .clickable { onOpenNotification(card.key) }
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = card.title,
                                            color = glass.textOnGlass,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        if (card.text.isNotBlank()) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            ) {
                                                if (redact) {
                                                    Icon(Icons.Rounded.Lock, contentDescription = null, tint = glass.mutedOnGlass, modifier = Modifier.size(12.dp))
                                                }
                                                Text(
                                                    text = if (redact) stringResource(R.string.notif_hidden_content) else card.text,
                                                    color = glass.mutedOnGlass,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                        }
                                    }
                                    if (!card.isOngoing) {
                                        IconButton(onClick = { onDismissNotification(card.key) }) {
                                            Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.delete), tint = glass.mutedOnGlass, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatTime(millis: Long): String {
    if (millis <= 0L) return ""
    return SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(millis))
}
