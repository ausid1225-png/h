package com.example.ui.components

import android.app.ActivityManager
import android.os.Environment
import android.os.StatFs
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Storage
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.BatteryTelemetry
import com.example.data.model.BuiltInWidgetKind
import com.example.ui.theme.AuroraCyan
import com.example.ui.theme.LocalOsGlassColors
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.SignalGreen
import com.example.ui.theme.SignalRed
import com.example.ui.theme.TitaniumBlue
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun BuiltInWidgetCard(
    kind: BuiltInWidgetKind,
    battery: BatteryTelemetry,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(26.dp)
    Box(
        modifier = modifier
            .glassSurface(shape = shape, fillAlpha = if (LocalOsGlassColors.current.isDark) 0.52f else 0.78f)
            .clickable(onClick = onClick)
            .padding(16.dp),
    ) {
        when (kind) {
            BuiltInWidgetKind.CLOCK_DATE -> ClockDateWidgetContent()
            BuiltInWidgetKind.BATTERY_RINGS -> BatteryRingsWidgetContent(battery)
            BuiltInWidgetKind.CALENDAR_STRIP -> CalendarStripWidgetContent()
            BuiltInWidgetKind.DEVICE_STATUS -> DeviceStatusWidgetContent()
        }
    }
}

@Composable
private fun ClockDateWidgetContent() {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = System.currentTimeMillis()
            delay(15_000L)
        }
    }
    val date = remember(now) { Date(now) }
    val timeStr = remember(now) { SimpleDateFormat("HH:mm", Locale.getDefault()).format(date) }
    val dayName = remember(now) { SimpleDateFormat("EEEE", Locale.getDefault()).format(date).uppercase(Locale.getDefault()) }
    val dateStr = remember(now) { SimpleDateFormat("d MMM", Locale.getDefault()).format(date) }
    val glass = LocalOsGlassColors.current

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = dayName,
                color = SignalRed,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp,
            )
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(TitaniumBlue),
            )
        }
        Column {
            Text(
                text = timeStr,
                color = glass.textOnGlass,
                fontSize = 36.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-1.2).sp,
                maxLines = 1,
            )
            Text(
                text = dateStr,
                color = glass.mutedOnGlass,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Composable
private fun BatteryRingsWidgetContent(battery: BatteryTelemetry) {
    val glass = LocalOsGlassColors.current
    val ringColor = when {
        battery.isCharging -> SignalGreen
        battery.percent <= 20 -> SignalRed
        battery.percent <= 40 -> SignalAmber
        else -> SignalGreen
    }
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.cc_battery),
                color = glass.mutedOnGlass,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Icon(
                imageVector = if (battery.isCharging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryStd,
                contentDescription = stringResource(R.string.cc_battery),
                tint = ringColor,
                modifier = Modifier.size(18.dp),
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(modifier = Modifier.size(58.dp), contentAlignment = Alignment.Center) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val stroke = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round)
                    drawArc(
                        color = ringColor.copy(alpha = 0.2f),
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = stroke,
                    )
                    drawArc(
                        color = ringColor,
                        startAngle = -90f,
                        sweepAngle = (battery.percent / 100f) * 360f,
                        useCenter = false,
                        style = stroke,
                    )
                }
                Text(
                    text = "${battery.percent}%",
                    color = glass.textOnGlass,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
            Column {
                Text(
                    text = if (battery.isCharging) stringResource(R.string.cc_charging) else stringResource(R.string.cc_discharging),
                    color = glass.textOnGlass,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                )
                Text(
                    text = "${String.format(Locale.getDefault(), "%.1f", battery.temperatureCelsius)}°C",
                    color = glass.mutedOnGlass,
                    style = MaterialTheme.typography.labelSmall,
                )
            }
        }
    }
}

@Composable
private fun CalendarStripWidgetContent() {
    val glass = LocalOsGlassColors.current
    val cal = remember { Calendar.getInstance() }
    val todayDay = cal.get(Calendar.DAY_OF_MONTH)
    val monthTitle = remember { SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(cal.time) }
    val days = remember {
        val base = Calendar.getInstance()
        base.add(Calendar.DAY_OF_MONTH, -2)
        (0..4).map {
            val d = base.get(Calendar.DAY_OF_MONTH)
            val w = SimpleDateFormat("EE", Locale.getDefault()).format(base.time).take(2).uppercase(Locale.getDefault())
            base.add(Calendar.DAY_OF_MONTH, 1)
            Triple(w, d, d == todayDay)
        }
    }

    Row(
        modifier = Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.width(108.dp)) {
            Text(
                text = monthTitle,
                color = glass.textOnGlass,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
            Text(
                text = stringResource(R.string.widget_calendar_title),
                color = glass.mutedOnGlass,
                style = MaterialTheme.typography.labelSmall,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            days.forEach { (wd, day, isToday) ->
                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (isToday) TitaniumBlue else Color.Transparent)
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = wd,
                        color = if (isToday) Color.White else glass.mutedOnGlass,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                    )
                    Text(
                        text = day.toString(),
                        color = if (isToday) Color.White else glass.textOnGlass,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@Composable
private fun DeviceStatusWidgetContent() {
    val context = LocalContext.current
    val glass = LocalOsGlassColors.current
    val stats = remember {
        val statFs = runCatching { StatFs(Environment.getDataDirectory().path) }.getOrNull()
        val totalGb = statFs?.let { it.totalBytes / (1024f * 1024f * 1024f) } ?: 256f
        val availGb = statFs?.let { it.availableBytes / (1024f * 1024f * 1024f) } ?: 128f
        val usedStorage = (totalGb - availGb).coerceAtLeast(0f)

        val am = context.getSystemService(ActivityManager::class.java)
        val mem = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(mem)
        val totalRam = (mem.totalMem / (1024f * 1024f * 1024f)).coerceAtLeast(1f)
        val usedRam = ((mem.totalMem - mem.availMem) / (1024f * 1024f * 1024f)).coerceAtLeast(0f)
        listOf(usedStorage, totalGb, usedRam, totalRam)
    }
    val storageFrac = (stats[0] / stats[1].coerceAtLeast(1f)).coerceIn(0f, 1f)
    val ramFrac = (stats[2] / stats[3].coerceAtLeast(1f)).coerceIn(0f, 1f)

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = stringResource(R.string.widget_device_title),
            color = glass.textOnGlass,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            MetricBarColumn(
                icon = Icons.Rounded.Storage,
                label = stringResource(R.string.widget_storage),
                valueText = "${stats[0].toInt()} / ${stats[1].toInt()} GB",
                progress = storageFrac,
                color = TitaniumBlue,
                modifier = Modifier.weight(1f),
            )
            MetricBarColumn(
                icon = Icons.Rounded.Memory,
                label = stringResource(R.string.widget_memory),
                valueText = "${String.format(Locale.getDefault(), "%.1f", stats[2])} / ${stats[3].toInt()} GB",
                progress = ramFrac,
                color = AuroraCyan,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun MetricBarColumn(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    valueText: String,
    progress: Float,
    color: Color,
    modifier: Modifier = Modifier,
) {
    val glass = LocalOsGlassColors.current
    Column(modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Icon(icon, contentDescription = label, tint = color, modifier = Modifier.size(14.dp))
            Text(label, color = glass.mutedOnGlass, style = MaterialTheme.typography.labelSmall)
        }
        Spacer(Modifier.height(4.dp))
        Text(valueText, color = glass.textOnGlass, style = MaterialTheme.typography.labelLarge, maxLines = 1)
        Spacer(Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(color.copy(alpha = 0.2f)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(progress)
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(color),
            )
        }
    }
}
