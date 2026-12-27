package com.example.ui.settings

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.prefs.DockStyle
import com.example.data.prefs.IconStyleMode
import com.example.data.prefs.MotionMode
import com.example.data.prefs.ThemeMode
import com.example.data.prefs.WallpaperPreset
import com.example.system.SystemAccessHelper
import com.example.ui.LauncherUiState
import com.example.ui.components.wallpaperPreviewRes
import com.example.ui.theme.AccentSwatches
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.SignalGreen
import com.example.ui.theme.SignalRed
import com.example.ui.theme.TitaniumBlue

@Composable
fun SettingsDashboard(
    state: LauncherUiState,
    onDismiss: () -> Unit,
    onSelectWallpaper: (WallpaperPreset, Uri?) -> Unit,
    onSelectIconStyle: (IconStyleMode) -> Unit,
    onSelectIconTint: (Long) -> Unit,
    onIconScaleChange: (Float) -> Unit,
    onCornerChange: (Float) -> Unit,
    onShowLabelsChange: (Boolean) -> Unit,
    onGridColsChange: (Int) -> Unit,
    onSelectDockStyle: (DockStyle) -> Unit,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onSelectMotionMode: (MotionMode) -> Unit,
    onHideSensitiveChange: (Boolean) -> Unit,
    onRequestDefaultHome: () -> Unit,
    onRestoreDefaults: () -> Unit,
) {
    val context = LocalContext.current
    val settings = state.settings
    var showResetDialog by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            onSelectWallpaper(WallpaperPreset.CUSTOM_PHOTO, uri)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.settings_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_settings_button"),
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.done))
                }
            }

            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                // Wallpaper Section
                item {
                    SectionCard(title = stringResource(R.string.sec_appearance)) {
                        Text(
                            text = stringResource(R.string.set_wallpaper),
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.padding(bottom = 8.dp),
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(WallpaperPreset.entries.filter { it != WallpaperPreset.CUSTOM_PHOTO }) { preset ->
                                val selected = settings.wallpaperPreset == preset
                                val resId = wallpaperPreviewRes(preset)
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.clickable { onSelectWallpaper(preset, null) },
                                ) {
                                    AsyncImage(
                                        model = resId,
                                        contentDescription = preset.label,
                                        error = painterResource(resId),
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(width = 74.dp, height = 112.dp)
                                            .clip(RoundedCornerShape(16.dp))
                                            .border(
                                                width = if (selected) 3.dp else 1.dp,
                                                color = if (selected) TitaniumBlue else MaterialTheme.colorScheme.outline,
                                                shape = RoundedCornerShape(16.dp),
                                            ),
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = preset.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) TitaniumBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            item {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.clickable {
                                        photoPicker.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                        )
                                    },
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(width = 74.dp, height = 112.dp)
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(MaterialTheme.colorScheme.surfaceVariant)
                                            .border(
                                                width = if (settings.wallpaperPreset == WallpaperPreset.CUSTOM_PHOTO) 3.dp else 1.dp,
                                                color = if (settings.wallpaperPreset == WallpaperPreset.CUSTOM_PHOTO) TitaniumBlue else MaterialTheme.colorScheme.outline,
                                                shape = RoundedCornerShape(16.dp),
                                            ),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, tint = TitaniumBlue)
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = stringResource(R.string.set_custom_photo),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }

                // Icon System Section
                item {
                    SectionCard(title = stringResource(R.string.sec_icons)) {
                        Text(stringResource(R.string.set_icon_style), style = MaterialTheme.typography.titleSmall)
                        Spacer(Modifier.height(8.dp))
                        SegmentedRow(
                            options = listOf(
                                IconStyleMode.STANDARD to stringResource(R.string.style_standard),
                                IconStyleMode.DARK to stringResource(R.string.style_dark),
                                IconStyleMode.TINTED to stringResource(R.string.style_tinted),
                            ),
                            selected = settings.iconStyleMode,
                            onSelect = onSelectIconStyle,
                        )
                        if (settings.iconStyleMode == IconStyleMode.TINTED) {
                            Spacer(Modifier.height(12.dp))
                            Text(stringResource(R.string.set_tint_color), style = MaterialTheme.typography.titleSmall)
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                AccentSwatches.forEach { color ->
                                    val argb = android.graphics.Color.argb(
                                        (color.alpha * 255).toInt(),
                                        (color.red * 255).toInt(),
                                        (color.green * 255).toInt(),
                                        (color.blue * 255).toInt(),
                                    ).toLong() and 0xFFFFFFFFL
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(color)
                                            .border(
                                                width = if (settings.iconTintColorArgb == argb) 3.dp else 1.dp,
                                                color = if (settings.iconTintColorArgb == argb) MaterialTheme.colorScheme.onSurface else Color.Gray.copy(alpha = 0.4f),
                                                shape = CircleShape,
                                            )
                                            .clickable { onSelectIconTint(argb) },
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(14.dp))
                        LabeledSlider(
                            title = "${stringResource(R.string.set_icon_size)} (${(settings.iconScale * 100).toInt()}%)",
                            value = settings.iconScale,
                            range = 0.82f..1.16f,
                            onValueChange = onIconScaleChange,
                        )
                        LabeledSlider(
                            title = stringResource(R.string.set_corner_radius),
                            value = settings.iconCornerFraction,
                            range = 0.16f..0.36f,
                            onValueChange = onCornerChange,
                        )
                        ToggleSettingRow(
                            title = stringResource(R.string.set_show_labels),
                            checked = settings.showAppLabels,
                            onCheckedChange = onShowLabelsChange,
                        )
                    }
                }

                // Layout & Dock Section
                item {
                    SectionCard(title = stringResource(R.string.sec_layout)) {
                        Text(stringResource(R.string.set_grid_cols), style = MaterialTheme.typography.titleSmall)
                        Spacer(Modifier.height(8.dp))
                        SegmentedRow(
                            options = listOf(4 to "4 Columns", 5 to "5 Columns"),
                            selected = settings.gridColumns,
                            onSelect = onGridColsChange,
                        )
                        Spacer(Modifier.height(14.dp))
                        Text(stringResource(R.string.set_dock_style), style = MaterialTheme.typography.titleSmall)
                        Spacer(Modifier.height(8.dp))
                        SegmentedRow(
                            options = listOf(
                                DockStyle.GLASS to stringResource(R.string.dock_glass),
                                DockStyle.CAPSULE to stringResource(R.string.dock_capsule),
                                DockStyle.MINIMAL to stringResource(R.string.dock_minimal),
                            ),
                            selected = settings.dockStyle,
                            onSelect = onSelectDockStyle,
                        )
                    }
                }

                // Theme & Motion Section
                item {
                    SectionCard(title = stringResource(R.string.sec_motion)) {
                        Text(stringResource(R.string.set_theme_mode), style = MaterialTheme.typography.titleSmall)
                        Spacer(Modifier.height(8.dp))
                        SegmentedRow(
                            options = listOf(
                                ThemeMode.SYSTEM to stringResource(R.string.theme_system),
                                ThemeMode.LIGHT to stringResource(R.string.theme_light),
                                ThemeMode.DARK to stringResource(R.string.theme_dark),
                            ),
                            selected = settings.themeMode,
                            onSelect = onSelectThemeMode,
                        )
                        Spacer(Modifier.height(14.dp))
                        Text(stringResource(R.string.set_motion_mode), style = MaterialTheme.typography.titleSmall)
                        Spacer(Modifier.height(8.dp))
                        SegmentedRow(
                            options = listOf(
                                MotionMode.FLUID to stringResource(R.string.motion_fluid),
                                MotionMode.SNAPPY to stringResource(R.string.motion_snappy),
                                MotionMode.REDUCED to stringResource(R.string.motion_reduced),
                            ),
                            selected = settings.motionMode,
                            onSelect = onSelectMotionMode,
                        )
                    }
                }

                // Privacy & Notifications
                item {
                    SectionCard(title = stringResource(R.string.sec_privacy)) {
                        ToggleSettingRow(
                            title = stringResource(R.string.notif_hide_sensitive),
                            checked = settings.hideSensitiveNotifications,
                            onCheckedChange = onHideSensitiveChange,
                        )
                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            Icon(Icons.Rounded.Security, contentDescription = null, tint = SignalGreen, modifier = Modifier.size(20.dp))
                            Text(
                                text = stringResource(R.string.privacy_statement),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                // Permissions Manager
                item {
                    SectionCard(title = stringResource(R.string.sec_permissions)) {
                        PermissionRow(
                            title = stringResource(R.string.perm_default_home),
                            desc = stringResource(R.string.perm_default_home_desc),
                            granted = state.permissions.isDefaultHome,
                            onClick = onRequestDefaultHome,
                        )
                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                        PermissionRow(
                            title = stringResource(R.string.perm_notification),
                            desc = stringResource(R.string.perm_notification_desc),
                            granted = state.permissions.hasNotificationAccess,
                            onClick = { SystemAccessHelper.openNotificationAccessSettings(context) },
                        )
                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                        PermissionRow(
                            title = stringResource(R.string.perm_write_settings),
                            desc = stringResource(R.string.perm_write_settings_desc),
                            granted = state.permissions.canWriteSettings,
                            onClick = { SystemAccessHelper.openWriteSettings(context) },
                        )
                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                        PermissionRow(
                            title = stringResource(R.string.perm_usage_stats),
                            desc = stringResource(R.string.perm_usage_stats_desc),
                            granted = state.permissions.hasUsageAccess,
                            onClick = { SystemAccessHelper.openUsageAccessSettings(context) },
                        )
                    }
                }

                // Huawei EMUI 16 Guide
                item {
                    SectionCard(title = stringResource(R.string.sec_huawei)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.Smartphone, contentDescription = null, tint = TitaniumBlue)
                            Text(
                                text = stringResource(R.string.huawei_intro),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(stringResource(R.string.huawei_step_home), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(6.dp))
                        Text(stringResource(R.string.huawei_step_battery), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(6.dp))
                        Text(stringResource(R.string.huawei_step_notif), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(6.dp))
                        Text(stringResource(R.string.huawei_step_limits), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(
                                onClick = { SystemAccessHelper.openAppSettings(context) },
                                modifier = Modifier.weight(1f),
                            ) {
                                Text(stringResource(R.string.huawei_open_app_settings), maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = { SystemAccessHelper.openBatterySettings(context) },
                                modifier = Modifier.weight(1f),
                            ) {
                                Text(stringResource(R.string.huawei_open_battery), maxLines = 1)
                            }
                        }
                    }
                }

                // Device Diagnostics & Reset
                item {
                    SectionCard(title = stringResource(R.string.sec_about)) {
                        state.diagnostics?.let { d ->
                            DiagnosticRow(stringResource(R.string.diag_device), "${d.manufacturer} ${d.model}")
                            DiagnosticRow(stringResource(R.string.diag_android), "Android ${d.androidVersion} (API ${d.sdkInt}) • ${d.emuiVersion}")
                            DiagnosticRow(stringResource(R.string.diag_gms), stringResource(R.string.diag_gms_none))
                            DiagnosticRow(stringResource(R.string.diag_refresh), "${d.refreshRateHz} Hz")
                            DiagnosticRow(stringResource(R.string.diag_installed_apps), d.installedAppCount.toString())
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = stringResource(R.string.app_version_label),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(14.dp))
                        Button(
                            onClick = { showResetDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = SignalRed),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(Icons.Rounded.RestartAlt, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.reset_defaults))
                        }
                    }
                }

                item { Spacer(Modifier.height(20.dp)) }
            }
        }
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text(stringResource(R.string.reset_dialog_title)) },
            text = { Text(stringResource(R.string.reset_dialog_body)) },
            confirmButton = {
                Button(
                    onClick = {
                        showResetDialog = false
                        onRestoreDefaults()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SignalRed),
                ) {
                    Text(stringResource(R.string.confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }
}

@Composable
private fun SectionCard(
    title: String,
    content: @Composable () -> Unit,
) {
    Column {
        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(start = 6.dp, bottom = 6.dp),
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(MaterialTheme.colorScheme.surface)
                .border(0.8.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(22.dp))
                .padding(16.dp),
        ) {
            content()
        }
    }
}

@Composable
private fun <T> SegmentedRow(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        options.forEach { (value, label) ->
            val isSelected = value == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (isSelected) MaterialTheme.colorScheme.surface else Color.Transparent)
                    .clickable { onSelect(value) },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    color = if (isSelected) TitaniumBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun LabeledSlider(
    title: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
) {
    Column(modifier = Modifier.padding(vertical = 4.dp)) {
        Text(title, style = MaterialTheme.typography.titleSmall)
        Slider(value = value, onValueChange = onValueChange, valueRange = range)
    }
}

@Composable
private fun ToggleSettingRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun PermissionRow(
    title: String,
    desc: String,
    granted: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            imageVector = if (granted) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
            contentDescription = null,
            tint = if (granted) SignalGreen else SignalAmber,
            modifier = Modifier.size(22.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(desc, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                text = if (granted) stringResource(R.string.granted) else stringResource(R.string.not_granted),
                style = MaterialTheme.typography.labelSmall,
                color = if (granted) SignalGreen else SignalAmber,
                fontWeight = FontWeight.Bold,
            )
        }
        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun DiagnosticRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
    }
}
