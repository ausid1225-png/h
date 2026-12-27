package com.example.ui.overlays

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.WbCloudy
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.BatteryTelemetry
import com.example.data.prefs.LauncherSettings
import com.example.ui.components.WallpaperBackground
import com.example.ui.components.glassSurface
import com.example.ui.theme.AccentSwatches
import com.example.ui.theme.SignalGreen
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun LockScreenCompanion(
    settings: LauncherSettings,
    battery: BatteryTelemetry,
    torchEnabled: Boolean,
    nextAlarmMillis: Long?,
    onDismiss: () -> Unit,
    onToggleFlashlight: () -> Unit,
    onOpenCamera: () -> Unit,
    onChangeClockColor: (Long) -> Unit,
) {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = System.currentTimeMillis()
            delay(10_000L)
        }
    }
    val dateObj = remember(now) { Date(now) }
    val timeText = remember(now) { SimpleDateFormat("HH:mm", Locale.getDefault()).format(dateObj) }
    val dateText = remember(now) { SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).format(dateObj) }
    val alarmText = remember(nextAlarmMillis) {
        nextAlarmMillis?.let { SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(it)) }
    }
    val clockColor = Color(settings.lockClockColorArgb)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                var dragSum = 0f
                detectVerticalDragGestures(
                    onDragStart = { dragSum = 0f },
                    onVerticalDrag = { _, delta -> dragSum += delta },
                    onDragEnd = { if (dragSum < -110f) onDismiss() },
                )
            },
    ) {
        WallpaperBackground(
            preset = settings.wallpaperPreset,
            customWallpaperUri = settings.customWallpaperUri,
            dimAlpha = 0.22f,
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 24.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Top editorial Date & Clock block
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(top = 24.dp),
            ) {
                Text(
                    text = dateText,
                    color = Color.White.copy(alpha = 0.92f),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Medium,
                )
                Text(
                    text = timeText,
                    color = clockColor,
                    fontSize = 86.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-3.5).sp,
                )

                Spacer(Modifier.height(10.dp))

                // Real inline Lock Widgets (Battery + Alarm + honest Weather note)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = Modifier
                            .glassSurface(shape = RoundedCornerShape(16.dp), fillAlpha = 0.40f)
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = if (battery.isCharging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryStd,
                            contentDescription = stringResource(R.string.cc_battery),
                            tint = SignalGreen,
                            modifier = Modifier.size(16.dp),
                        )
                        Text("${battery.percent}%", color = Color.White, style = MaterialTheme.typography.labelMedium)
                    }

                    Row(
                        modifier = Modifier
                            .glassSurface(shape = RoundedCornerShape(16.dp), fillAlpha = 0.40f)
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(Icons.Rounded.Alarm, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Text(
                            text = alarmText ?: stringResource(R.string.lock_no_alarm),
                            color = Color.White,
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))

                // Honest weather status chip
                Row(
                    modifier = Modifier
                        .glassSurface(shape = RoundedCornerShape(14.dp), fillAlpha = 0.30f)
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(Icons.Rounded.WbCloudy, contentDescription = null, tint = Color.White.copy(alpha = 0.8f), modifier = Modifier.size(14.dp))
                    Text(
                        text = stringResource(R.string.lock_weather_unavailable),
                        color = Color.White.copy(alpha = 0.82f),
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                    )
                }

                Spacer(Modifier.height(14.dp))

                // Customizable Clock Color Swatches
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AccentSwatches.forEach { swatch ->
                        val swatchLong = (android.graphics.Color.argb(
                            (swatch.alpha * 255).toInt(),
                            (swatch.red * 255).toInt(),
                            (swatch.green * 255).toInt(),
                            (swatch.blue * 255).toInt(),
                        )).toLong() and 0xFFFFFFFFL
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(swatch)
                                .clickable { onChangeClockColor(swatchLong) },
                        )
                    }
                }
            }

            // Middle honest disclosure card
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .glassSurface(shape = RoundedCornerShape(20.dp), fillAlpha = 0.44f)
                    .padding(14.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(Icons.Rounded.Info, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                Column {
                    Text(
                        text = stringResource(R.string.lock_disclosure_title),
                        color = Color.White,
                        style = MaterialTheme.typography.labelLarge,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.lock_disclosure_body),
                        color = Color.White.copy(alpha = 0.86f),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }

            // Bottom quick action buttons + swipe up unlock bar
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(if (torchEnabled) Color.White else Color.Black.copy(alpha = 0.45f))
                            .clickable(onClick = onToggleFlashlight),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FlashlightOn,
                            contentDescription = stringResource(R.string.cc_flashlight),
                            tint = if (torchEnabled) Color.Black else Color.White,
                            modifier = Modifier.size(26.dp),
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.45f))
                            .clickable(onClick = onOpenCamera),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CameraAlt,
                            contentDescription = stringResource(R.string.cc_camera),
                            tint = Color.White,
                            modifier = Modifier.size(26.dp),
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .clickable(onClick = onDismiss)
                        .padding(vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = null, tint = Color.White)
                    Text(
                        text = stringResource(R.string.lock_swipe_unlock),
                        color = Color.White.copy(alpha = 0.88f),
                        style = MaterialTheme.typography.labelMedium,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(6.dp))
                    Box(
                        modifier = Modifier
                            .width(124.dp)
                            .height(5.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(Color.White.copy(alpha = 0.78f)),
                    )
                }
            }
        }
    }
}
