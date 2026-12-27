package com.example.ui.home

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AppCategory
import com.example.data.model.CuratedIconKey
import com.example.data.model.CustomIconConfig
import com.example.data.model.InstalledApp
import com.example.data.prefs.LauncherSettings
import com.example.ui.components.SquircleAppIcon
import com.example.ui.components.glassSurface
import com.example.ui.theme.LocalOsGlassColors

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppLibraryPage(
    apps: List<InstalledApp>,
    customIcons: Map<String, CustomIconConfig>,
    settings: LauncherSettings,
    notificationCounts: Map<String, Int>,
    onLaunchApp: (InstalledApp) -> Unit,
    onAddToHome: (InstalledApp) -> Unit,
    onAppInfo: (String) -> Unit,
    onUninstall: (String) -> Unit,
) {
    val glass = LocalOsGlassColors.current
    var query by remember { mutableStateOf("") }
    var expandedCategory by remember { mutableStateOf<AppCategory?>(null) }

    val filteredApps = remember(apps, query, customIcons) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) apps
        else apps.filter { app ->
            val label = (customIcons[app.packageName]?.customLabel ?: app.label).lowercase()
            label.contains(q) || app.packageName.lowercase().contains(q)
        }
    }

    val grouped = remember(apps) {
        apps.groupBy { it.category }.toSortedMap(compareBy { it.ordinal })
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
    ) {
        Spacer(Modifier.height(6.dp))
        // Search Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .glassSurface(shape = RoundedCornerShape(18.dp), fillAlpha = if (glass.isDark) 0.56f else 0.80f)
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Rounded.Search, contentDescription = null, tint = glass.mutedOnGlass, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(10.dp))
            Box(modifier = Modifier.weight(1f)) {
                if (query.isEmpty()) {
                    Text(
                        text = stringResource(R.string.app_library_title),
                        color = glass.mutedOnGlass,
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = glass.textOnGlass),
                    cursorBrush = SolidColor(glass.textOnGlass),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (query.isNotEmpty()) {
                IconButton(onClick = { query = "" }) {
                    Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.cancel), tint = glass.mutedOnGlass)
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        if (query.isNotBlank() || expandedCategory != null) {
            val shown = if (expandedCategory != null && query.isBlank()) {
                grouped[expandedCategory].orEmpty()
            } else {
                filteredApps
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = expandedCategory?.let { categoryLabel(it) } ?: stringResource(R.string.all_apps_az),
                    color = glass.textOnGlass,
                    style = MaterialTheme.typography.titleMedium,
                )
                if (expandedCategory != null) {
                    Text(
                        text = stringResource(R.string.done),
                        color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier
                            .clickable { expandedCategory = null }
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }
            if (shown.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(stringResource(R.string.app_library_empty), color = glass.mutedOnGlass)
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 24.dp),
                ) {
                    items(shown, key = { it.packageName }) { app ->
                        var menuOpen by remember { mutableStateOf(false) }
                        val custom = customIcons[app.packageName]
                        Box {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .glassSurface(shape = RoundedCornerShape(18.dp), fillAlpha = if (glass.isDark) 0.42f else 0.72f)
                                    .combinedClickable(
                                        onClick = { onLaunchApp(app) },
                                        onLongClick = { menuOpen = true },
                                    )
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
                                    badgeCount = notificationCounts[app.packageName] ?: 0,
                                )
                                Spacer(Modifier.width(12.dp))
                                Text(
                                    text = custom?.customLabel ?: app.label,
                                    color = glass.textOnGlass,
                                    style = MaterialTheme.typography.titleSmall,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                IconButton(onClick = { onAddToHome(app) }) {
                                    Icon(
                                        Icons.Rounded.Add,
                                        contentDescription = stringResource(R.string.action_add_dock),
                                        tint = glass.mutedOnGlass,
                                    )
                                }
                            }
                            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.open)) },
                                    onClick = { menuOpen = false; onLaunchApp(app) },
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.action_app_info)) },
                                    onClick = { menuOpen = false; onAppInfo(app.packageName) },
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.action_uninstall)) },
                                    onClick = { menuOpen = false; onUninstall(app.packageName) },
                                )
                            }
                        }
                    }
                }
            }
        } else {
            // Smart 2x2 Category Cluster Grid
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 24.dp),
            ) {
                items(grouped.entries.toList(), key = { it.key.name }) { (cat, catApps) ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(166.dp)
                                .glassSurface(shape = RoundedCornerShape(28.dp), fillAlpha = if (glass.isDark) 0.50f else 0.74f)
                                .clickable { expandedCategory = cat }
                                .padding(14.dp),
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                for (r in 0..1) {
                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        for (c in 0..1) {
                                            val idx = r * 2 + c
                                            val app = catApps.getOrNull(idx)
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .fillMaxSize(),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                if (app != null) {
                                                    val custom = customIcons[app.packageName]
                                                    SquircleAppIcon(
                                                        app = app,
                                                        overrideKey = custom?.iconKey ?: CuratedIconKey.AUTO,
                                                        styleMode = settings.iconStyleMode,
                                                        tintColor = Color(settings.iconTintColorArgb),
                                                        cornerFraction = settings.iconCornerFraction,
                                                        size = 54.dp,
                                                        modifier = Modifier.clickable { onLaunchApp(app) },
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "${categoryLabel(cat)} (${catApps.size})",
                            color = glass.textOnGlass,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun categoryLabel(category: AppCategory): String = when (category) {
    AppCategory.COMMUNICATION -> stringResource(R.string.cat_communication)
    AppCategory.MEDIA -> stringResource(R.string.cat_media)
    AppCategory.PRODUCTIVITY -> stringResource(R.string.cat_productivity)
    AppCategory.GAMES -> stringResource(R.string.cat_games)
    AppCategory.UTILITIES -> stringResource(R.string.cat_utilities)
    AppCategory.SYSTEM -> stringResource(R.string.cat_system)
}
