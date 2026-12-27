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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ActiveOverlay
import com.example.data.model.CuratedIconKey
import com.example.data.model.CustomIconConfig
import com.example.data.model.FolderData
import com.example.data.model.InstalledApp
import com.example.data.prefs.LauncherSettings
import com.example.ui.components.SquircleAppIcon
import com.example.ui.components.glassSurface
import com.example.ui.theme.LocalOsGlassColors
import com.example.ui.theme.TitaniumBlue

@Composable
fun SpotlightSearchOverlay(
    apps: List<InstalledApp>,
    folders: Map<String, FolderData>,
    customIcons: Map<String, CustomIconConfig>,
    settings: LauncherSettings,
    onDismiss: () -> Unit,
    onLaunchApp: (InstalledApp) -> Unit,
    onOpenFolder: (String) -> Unit,
    onOpenOverlay: (ActiveOverlay) -> Unit,
) {
    val glass = LocalOsGlassColors.current
    var query by remember { mutableStateOf("") }

    val matchingApps = remember(apps, query, customIcons) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) apps.take(12)
        else apps.filter { app ->
            val label = (customIcons[app.packageName]?.customLabel ?: app.label).lowercase()
            label.contains(q) || app.packageName.lowercase().contains(q)
        }
    }

    val matchingFolders = remember(folders, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) emptyList()
        else folders.values.filter { it.name.lowercase().contains(q) }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(glass.scrim.copy(alpha = 0.80f))
            .clickable(onClick = onDismiss),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 18.dp, vertical = 14.dp)
                .clickable(enabled = false) {},
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .glassSurface(shape = RoundedCornerShape(22.dp), strong = true)
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.Search, contentDescription = null, tint = TitaniumBlue, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(10.dp))
                Box(modifier = Modifier.weight(1f)) {
                    if (query.isEmpty()) {
                        Text(stringResource(R.string.search_placeholder), color = glass.mutedOnGlass, style = MaterialTheme.typography.bodyLarge)
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(color = glass.textOnGlass),
                        cursorBrush = SolidColor(TitaniumBlue),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.cancel), tint = glass.mutedOnGlass)
                }
            }

            Spacer(Modifier.height(14.dp))

            // Quick Actions Row
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    QuickActionPill(Icons.Rounded.Tune, stringResource(R.string.control_center)) {
                        onOpenOverlay(ActiveOverlay.CONTROL_CENTER)
                    }
                }
                item {
                    QuickActionPill(Icons.Rounded.Notifications, stringResource(R.string.notifications)) {
                        onOpenOverlay(ActiveOverlay.NOTIFICATIONS)
                    }
                }
                item {
                    QuickActionPill(Icons.Rounded.Lock, stringResource(R.string.lock_screen_companion)) {
                        onOpenOverlay(ActiveOverlay.LOCK_COMPANION)
                    }
                }
                item {
                    QuickActionPill(Icons.Rounded.Settings, stringResource(R.string.settings_title)) {
                        onOpenOverlay(ActiveOverlay.SETTINGS)
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 24.dp),
                modifier = Modifier.weight(1f),
            ) {
                if (matchingFolders.isNotEmpty()) {
                    items(matchingFolders, key = { it.id }) { folder ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .glassSurface(shape = RoundedCornerShape(18.dp), strong = true)
                                .clickable {
                                    onDismiss()
                                    onOpenFolder(folder.id)
                                }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Rounded.Folder, contentDescription = null, tint = TitaniumBlue, modifier = Modifier.size(28.dp))
                            Spacer(Modifier.width(12.dp))
                            Text(folder.name, color = glass.textOnGlass, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                items(matchingApps, key = { it.packageName }) { app ->
                    val custom = customIcons[app.packageName]
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .glassSurface(shape = RoundedCornerShape(18.dp), fillAlpha = if (glass.isDark) 0.56f else 0.80f)
                            .clickable { onLaunchApp(app) }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SquircleAppIcon(
                            app = app,
                            overrideKey = custom?.iconKey ?: CuratedIconKey.AUTO,
                            styleMode = settings.iconStyleMode,
                            tintColor = Color(settings.iconTintColorArgb),
                            cornerFraction = settings.iconCornerFraction,
                            size = 44.dp,
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = custom?.customLabel ?: app.label,
                            color = glass.textOnGlass,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                if (matchingApps.isEmpty() && matchingFolders.isEmpty()) {
                    item {
                        Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                            Text(stringResource(R.string.app_library_empty), color = Color.White.copy(alpha = 0.7f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickActionPill(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    val glass = LocalOsGlassColors.current
    Row(
        modifier = Modifier
            .glassSurface(shape = RoundedCornerShape(18.dp), strong = true)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(icon, contentDescription = null, tint = TitaniumBlue, modifier = Modifier.size(16.dp))
        Text(label, color = glass.textOnGlass, style = MaterialTheme.typography.labelMedium, maxLines = 1)
    }
}
