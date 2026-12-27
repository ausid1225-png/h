package com.example.ui.overlays

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.InstalledApp
import com.example.data.model.RecentAppEntry
import com.example.data.prefs.LauncherSettings
import com.example.ui.components.SquircleAppIcon
import com.example.ui.components.glassSurface
import com.example.ui.theme.LocalOsGlassColors
import com.example.ui.theme.TitaniumBlue
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun AppSwitcherOverlay(
    recentApps: List<RecentAppEntry>,
    installedApps: List<InstalledApp>,
    hasUsageAccess: Boolean,
    settings: LauncherSettings,
    onDismiss: () -> Unit,
    onLaunchApp: (String) -> Unit,
    onRemoveRecent: (String) -> Unit,
    onOpenUsageAccess: () -> Unit,
) {
    val glass = LocalOsGlassColors.current
    val appByPkg = remember(installedApps) { installedApps.associateBy { it.packageName } }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(glass.scrim.copy(alpha = 0.82f))
            .clickable(onClick = onDismiss),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(vertical = 14.dp)
                .clickable(enabled = false) {},
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.app_switcher),
                    color = Color.White,
                    style = MaterialTheme.typography.headlineMedium,
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.done), tint = Color.White)
                }
            }

            if (recentApps.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(Icons.Rounded.Apps, contentDescription = null, tint = Color.White.copy(alpha = 0.7f), modifier = Modifier.size(52.dp))
                    Text(stringResource(R.string.switcher_empty_title), color = Color.White, style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = stringResource(R.string.switcher_empty_body),
                        color = Color.White.copy(alpha = 0.75f),
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                    )
                    if (!hasUsageAccess) {
                        Button(onClick = onOpenUsageAccess) {
                            Text(stringResource(R.string.switcher_usage_btn))
                        }
                    }
                }
            } else {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 28.dp),
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    items(recentApps, key = { it.packageName }) { entry ->
                        val app = appByPkg[entry.packageName]
                        var offsetY by remember { mutableFloatStateOf(0f) }

                        Column(
                            modifier = Modifier
                                .width(236.dp)
                                .offset { IntOffset(0, offsetY.roundToInt()) }
                                .pointerInput(entry.packageName) {
                                    detectVerticalDragGestures(
                                        onDragEnd = {
                                            if (offsetY < -140f) {
                                                onRemoveRecent(entry.packageName)
                                            }
                                            offsetY = 0f
                                        },
                                        onVerticalDrag = { _, delta ->
                                            if (offsetY + delta <= 20f) offsetY += delta
                                        },
                                    )
                                },
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(bottom = 10.dp),
                            ) {
                                if (app != null) {
                                    SquircleAppIcon(
                                        app = app,
                                        styleMode = settings.iconStyleMode,
                                        tintColor = Color(settings.iconTintColorArgb),
                                        cornerFraction = settings.iconCornerFraction,
                                        size = 32.dp,
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = entry.label,
                                        color = Color.White,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(entry.lastUsedMillis)),
                                        color = Color.White.copy(alpha = 0.65f),
                                        style = MaterialTheme.typography.labelSmall,
                                    )
                                }
                                IconButton(onClick = { onRemoveRecent(entry.packageName) }) {
                                    Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.delete), tint = Color.White.copy(alpha = 0.7f), modifier = Modifier.size(18.dp))
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(380.dp)
                                    .glassSurface(shape = RoundedCornerShape(30.dp), strong = true)
                                    .clickable { onLaunchApp(entry.packageName) },
                                contentAlignment = Alignment.Center,
                            ) {
                                if (app != null) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                        SquircleAppIcon(
                                            app = app,
                                            styleMode = settings.iconStyleMode,
                                            tintColor = Color(settings.iconTintColorArgb),
                                            cornerFraction = settings.iconCornerFraction,
                                            size = 86.dp,
                                        )
                                        Text(
                                            text = stringResource(R.string.open),
                                            color = TitaniumBlue,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Honest EMUI note
            Text(
                text = stringResource(R.string.switcher_emui_note),
                color = Color.White.copy(alpha = 0.72f),
                style = MaterialTheme.typography.labelSmall,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
            )
        }
    }
}
