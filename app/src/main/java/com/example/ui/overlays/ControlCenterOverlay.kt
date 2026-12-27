package com.example.ui.overlays

import android.view.KeyEvent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AirplanemodeActive
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BrightnessHigh
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CellTower
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.ScreenLockRotation
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ControlCenterState
import com.example.ui.components.glassSurface
import com.example.ui.theme.LocalOsGlassColors
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.SignalGreen
import com.example.ui.theme.TitaniumBlue
import java.util.Locale

@Composable
fun ControlCenterOverlay(
    state: ControlCenterState,
    onDismiss: () -> Unit,
    onOpenWifi: () -> Unit,
    onOpenBluetooth: () -> Unit,
    onOpenAirplane: () -> Unit,
    onOpenCellular: () -> Unit,
    onToggleFlashlight: () -> Unit,
    onToggleRotationLock: () -> Unit,
    onBrightnessChange: (Float) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onMediaKey: (Int) -> Unit,
    onOpenDnd: () -> Unit,
    onOpenCamera: () -> Unit,
    onOpenCalculator: () -> Unit,
    onOpenSystemSettings: () -> Unit,
    onOpenLauncherSettings: () -> Unit,
    onRequestWriteSettings: () -> Unit,
) {
    val glass = LocalOsGlassColors.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(glass.scrim.copy(alpha = if (glass.isDark) 0.78f else 0.62f))
            .pointerInput(Unit) {
                var dragSum = 0f
                detectVerticalDragGestures(
                    onDragStart = { dragSum = 0f },
                    onVerticalDrag = { _, delta -> dragSum += delta },
                    onDragEnd = { if (dragSum < -100f) onDismiss() },
                )
            }
            .clickable(onClick = onDismiss),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp)
                .clickable(enabled = false) {},
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Grab handle & Header
            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .width(42.dp)
                    .height(5.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color.White.copy(alpha = 0.5f)),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.control_center),
                    color = Color.White,
                    style = MaterialTheme.typography.headlineMedium,
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_control_center_button"),
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.done), tint = Color.White)
                }
            }

            // Top Row: Connectivity 2x2 Tile + Media Control Tile
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Connectivity 2x2
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .height(166.dp)
                        .glassSurface(shape = RoundedCornerShape(28.dp), strong = true)
                        .padding(14.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                    ) {
                        RoundToggle(
                            icon = Icons.Rounded.AirplanemodeActive,
                            label = stringResource(R.string.cc_airplane),
                            active = state.airplaneModeOn,
                            activeColor = SignalAmber,
                            onClick = onOpenAirplane,
                        )
                        RoundToggle(
                            icon = Icons.Rounded.CellTower,
                            label = stringResource(R.string.cc_cellular),
                            active = state.cellularConnected,
                            activeColor = SignalGreen,
                            onClick = onOpenCellular,
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                    ) {
                        RoundToggle(
                            icon = Icons.Rounded.Wifi,
                            label = stringResource(R.string.cc_wifi),
                            active = state.wifiEnabled,
                            activeColor = TitaniumBlue,
                            onClick = onOpenWifi,
                        )
                        RoundToggle(
                            icon = Icons.Rounded.Bluetooth,
                            label = stringResource(R.string.cc_bluetooth),
                            active = state.bluetoothEnabled,
                            activeColor = TitaniumBlue,
                            onClick = onOpenBluetooth,
                        )
                    }
                }

                // Media Tile
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .height(166.dp)
                        .glassSurface(shape = RoundedCornerShape(28.dp), strong = true)
                        .padding(14.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = Color(0xFFFF5A5F), modifier = Modifier.size(18.dp))
                        Text(
                            text = if (state.isMediaPlaying) stringResource(R.string.cc_on) else "Audio",
                            color = glass.mutedOnGlass,
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                    Text(
                        text = state.mediaTitle ?: stringResource(R.string.cc_media_idle),
                        color = glass.textOnGlass,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(onClick = { onMediaKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS) }) {
                            Icon(Icons.Rounded.FastRewind, contentDescription = stringResource(R.string.cc_media_prev), tint = glass.textOnGlass)
                        }
                        IconButton(onClick = { onMediaKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE) }) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = stringResource(R.string.cc_media_play), tint = glass.textOnGlass, modifier = Modifier.size(30.dp))
                        }
                        IconButton(onClick = { onMediaKey(KeyEvent.KEYCODE_MEDIA_NEXT) }) {
                            Icon(Icons.Rounded.FastForward, contentDescription = stringResource(R.string.cc_media_next), tint = glass.textOnGlass)
                        }
                    }
                }
            }

            // Brightness & Volume Sliders
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .glassSurface(shape = RoundedCornerShape(26.dp), strong = true)
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                ControlSliderRow(
                    icon = Icons.Rounded.BrightnessHigh,
                    label = stringResource(R.string.cc_brightness),
                    value = state.brightness,
                    onValueChange = onBrightnessChange,
                    accentColor = SignalAmber,
                )
                ControlSliderRow(
                    icon = Icons.Rounded.VolumeUp,
                    label = stringResource(R.string.cc_volume),
                    value = state.volume,
                    onValueChange = onVolumeChange,
                    accentColor = TitaniumBlue,
                )
            }

            // Quick Utility Toggles
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                WideToggleTile(
                    icon = Icons.Rounded.FlashlightOn,
                    title = stringResource(R.string.cc_flashlight),
                    subtitle = when {
                        !state.torchAvailable -> "N/A"
                        state.torchEnabled -> stringResource(R.string.cc_on)
                        else -> stringResource(R.string.cc_off)
                    },
                    active = state.torchEnabled,
                    activeColor = Color(0xFFFFD166),
                    onClick = onToggleFlashlight,
                    modifier = Modifier.weight(1f),
                    testTag = "cc_flashlight_toggle",
                )
                WideToggleTile(
                    icon = Icons.Rounded.ScreenLockRotation,
                    title = stringResource(R.string.cc_rotation_lock),
                    subtitle = if (state.rotationLocked) stringResource(R.string.cc_on) else stringResource(R.string.cc_off),
                    active = state.rotationLocked,
                    activeColor = Color(0xFFFF5A5F),
                    onClick = onToggleRotationLock,
                    modifier = Modifier.weight(1f),
                    testTag = "cc_rotation_toggle",
                )
            }

            // Battery Info Card
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .glassSurface(shape = RoundedCornerShape(24.dp), strong = true)
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(
                        imageVector = if (state.battery.isCharging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryStd,
                        contentDescription = stringResource(R.string.cc_battery),
                        tint = if (state.battery.percent <= 20) Color(0xFFFF453A) else SignalGreen,
                        modifier = Modifier.size(30.dp),
                    )
                    Column {
                        Text(
                            text = "${stringResource(R.string.cc_battery)} • ${state.battery.percent}%",
                            color = glass.textOnGlass,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "${if (state.battery.isCharging) stringResource(R.string.cc_charging) else stringResource(R.string.cc_discharging)} • ${String.format(Locale.getDefault(), "%.1f", state.battery.temperatureCelsius)}°C • ${state.battery.healthLabel}",
                            color = glass.mutedOnGlass,
                            style = MaterialTheme.typography.labelSmall,
                        )
                    }
                }
            }

            // Bottom Shortcut Row (DND, Camera, Calculator, OS 18 Settings, System Settings)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                ShortcutTile(Icons.Rounded.DoNotDisturbOn, stringResource(R.string.cc_dnd), onOpenDnd, Modifier.weight(1f))
                ShortcutTile(Icons.Rounded.CameraAlt, stringResource(R.string.cc_camera), onOpenCamera, Modifier.weight(1f))
                ShortcutTile(Icons.Rounded.Calculate, stringResource(R.string.cc_calculator), onOpenCalculator, Modifier.weight(1f))
                ShortcutTile(Icons.Rounded.Tune, stringResource(R.string.cc_launcher_settings), onOpenLauncherSettings, Modifier.weight(1f))
                ShortcutTile(Icons.Rounded.Settings, stringResource(R.string.cc_system_settings), onOpenSystemSettings, Modifier.weight(1f))
            }

            // Honest Android/EMUI permission hints
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .glassSurface(shape = RoundedCornerShape(18.dp), fillAlpha = 0.35f)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = stringResource(R.string.cc_panel_hint),
                    color = Color.White.copy(alpha = 0.85f),
                    style = MaterialTheme.typography.labelSmall,
                )
                if (!state.canWriteSettings) {
                    Text(
                        text = stringResource(R.string.cc_write_settings_hint),
                        color = TitaniumBlue,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clickable(onClick = onRequestWriteSettings)
                            .padding(vertical = 4.dp),
                    )
                }
                if (!state.torchAvailable) {
                    Text(
                        text = stringResource(R.string.cc_torch_unavailable),
                        color = SignalAmber,
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
            }
        }
    }
}

@Composable
private fun RoundToggle(
    icon: ImageVector,
    label: String,
    active: Boolean,
    activeColor: Color,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(56.dp)
            .clip(CircleShape)
            .background(if (active) activeColor else Color.White.copy(alpha = 0.16f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = Color.White,
            modifier = Modifier.size(26.dp),
        )
    }
}

@Composable
private fun ControlSliderRow(
    icon: ImageVector,
    label: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    accentColor: Color,
) {
    val glass = LocalOsGlassColors.current
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(icon, contentDescription = label, tint = accentColor, modifier = Modifier.size(18.dp))
                Text(label, color = glass.textOnGlass, style = MaterialTheme.typography.labelLarge)
            }
            Text("${(value * 100).toInt()}%", color = glass.mutedOnGlass, style = MaterialTheme.typography.labelMedium)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            colors = SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = accentColor,
                inactiveTrackColor = glass.border,
            ),
        )
    }
}

@Composable
private fun WideToggleTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    active: Boolean,
    activeColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String,
) {
    val glass = LocalOsGlassColors.current
    Row(
        modifier = modifier
            .height(74.dp)
            .glassSurface(
                shape = RoundedCornerShape(24.dp),
                fillAlpha = if (active) 0.92f else null,
                strong = true,
            )
            .then(if (active) Modifier.background(activeColor.copy(alpha = 0.25f)) else Modifier)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(if (active) activeColor else Color.White.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = if (active) Color(0xFF101622) else glass.textOnGlass,
                modifier = Modifier.size(22.dp),
            )
        }
        Column {
            Text(title, color = glass.textOnGlass, style = MaterialTheme.typography.titleSmall, maxLines = 1)
            Text(subtitle, color = glass.mutedOnGlass, style = MaterialTheme.typography.labelSmall, maxLines = 1)
        }
    }
}

@Composable
private fun ShortcutTile(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val glass = LocalOsGlassColors.current
    Box(
        modifier = modifier
            .height(58.dp)
            .glassSurface(shape = RoundedCornerShape(20.dp), strong = true)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = label, tint = glass.textOnGlass, modifier = Modifier.size(24.dp))
    }
}
