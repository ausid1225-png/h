package com.example.ui.home

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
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
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.BuiltInWidgetKind
import com.example.ui.components.glassSurface
import com.example.ui.theme.LocalOsGlassColors
import com.example.ui.theme.TitaniumBlue

@Composable
fun WidgetPickerOverlay(
    onDismiss: () -> Unit,
    onSelectBuiltIn: (BuiltInWidgetKind) -> Unit,
    onSelectAndroidWidget: (AppWidgetProviderInfo) -> Unit,
) {
    val context = LocalContext.current
    val glass = LocalOsGlassColors.current
    val pm = context.packageManager

    val systemWidgets = remember {
        runCatching {
            AppWidgetManager.getInstance(context).installedProviders
                .sortedBy { runCatching { it.loadLabel(pm) }.getOrDefault("") }
                .take(40)
        }.getOrDefault(emptyList())
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(glass.scrim)
            .clickable(onClick = onDismiss),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 64.dp)
                .glassSurface(shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp), strong = true)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .clickable(enabled = false) {},
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.widgets_title),
                    color = glass.textOnGlass,
                    style = MaterialTheme.typography.headlineMedium,
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.done), tint = glass.textOnGlass)
                }
            }

            LazyColumn(
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                item {
                    Text(
                        text = stringResource(R.string.widgets_builtin),
                        color = glass.mutedOnGlass,
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(vertical = 4.dp),
                    )
                }
                item {
                    BuiltInWidgetPickerRow(
                        icon = Icons.Rounded.Schedule,
                        title = stringResource(R.string.widget_clock_title),
                        sizeText = "2 × 2",
                        onClick = { onSelectBuiltIn(BuiltInWidgetKind.CLOCK_DATE) },
                    )
                }
                item {
                    BuiltInWidgetPickerRow(
                        icon = Icons.Rounded.BatteryChargingFull,
                        title = stringResource(R.string.widget_battery_title),
                        sizeText = "2 × 2",
                        onClick = { onSelectBuiltIn(BuiltInWidgetKind.BATTERY_RINGS) },
                    )
                }
                item {
                    BuiltInWidgetPickerRow(
                        icon = Icons.Rounded.CalendarMonth,
                        title = stringResource(R.string.widget_calendar_title),
                        sizeText = "4 × 1",
                        onClick = { onSelectBuiltIn(BuiltInWidgetKind.CALENDAR_STRIP) },
                    )
                }
                item {
                    BuiltInWidgetPickerRow(
                        icon = Icons.Rounded.Memory,
                        title = stringResource(R.string.widget_device_title),
                        sizeText = "4 × 2",
                        onClick = { onSelectBuiltIn(BuiltInWidgetKind.DEVICE_STATUS) },
                    )
                }

                item {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = stringResource(R.string.widgets_system),
                        color = glass.mutedOnGlass,
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(vertical = 4.dp),
                    )
                }

                if (systemWidgets.isEmpty()) {
                    item {
                        Text(
                            text = stringResource(R.string.widget_no_system),
                            color = glass.mutedOnGlass,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                } else {
                    items(systemWidgets, key = { it.provider.flattenToString() }) { info ->
                        val label = remember(info) {
                            runCatching { info.loadLabel(pm) }.getOrDefault(info.provider.shortClassName)
                        }
                        val appLabel = remember(info) {
                            runCatching {
                                val ai = pm.getApplicationInfo(info.provider.packageName, 0)
                                pm.getApplicationLabel(ai).toString()
                            }.getOrDefault(info.provider.packageName)
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .glassSurface(shape = RoundedCornerShape(18.dp), fillAlpha = if (glass.isDark) 0.45f else 0.72f)
                                .clickable { onSelectAndroidWidget(info) }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Rounded.Widgets, contentDescription = null, tint = TitaniumBlue, modifier = Modifier.size(24.dp))
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(label, color = glass.textOnGlass, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                Text(appLabel, color = glass.mutedOnGlass, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BuiltInWidgetPickerRow(
    icon: ImageVector,
    title: String,
    sizeText: String,
    onClick: () -> Unit,
) {
    val glass = LocalOsGlassColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .glassSurface(shape = RoundedCornerShape(20.dp), fillAlpha = if (glass.isDark) 0.56f else 0.80f)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = TitaniumBlue, modifier = Modifier.size(26.dp))
        Spacer(Modifier.width(14.dp))
        Text(
            text = title,
            color = glass.textOnGlass,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f),
        )
        Text(sizeText, color = glass.mutedOnGlass, style = MaterialTheme.typography.labelMedium)
    }
}
