package com.example.ui.home

import android.appwidget.AppWidgetHost
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.ActiveOverlay
import com.example.data.model.CuratedIconKey
import com.example.data.model.FolderData
import com.example.data.model.HomeGridItem
import com.example.data.model.HomeSlotType
import com.example.data.model.InstalledApp
import com.example.data.prefs.DockStyle
import com.example.data.prefs.LauncherSettings
import com.example.data.prefs.MotionMode
import com.example.ui.LauncherUiState
import com.example.ui.components.AndroidWidgetHostCard
import com.example.ui.components.BuiltInWidgetCard
import com.example.ui.components.SquircleAppIcon
import com.example.ui.components.glassSurface
import com.example.ui.theme.LocalOsGlassColors
import com.example.ui.theme.SignalRed
import com.example.ui.theme.TitaniumBlue
import kotlin.math.roundToInt

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    state: LauncherUiState,
    appWidgetHost: AppWidgetHost?,
    onSetPage: (Int) -> Unit,
    onLaunchApp: (String, String?) -> Unit,
    onOpenFolder: (String) -> Unit,
    onLongPressSlot: (HomeGridItem) -> Unit,
    onRemoveSlot: (String) -> Unit,
    onToggleEditMode: (Boolean) -> Unit,
    onOpenOverlay: (ActiveOverlay) -> Unit,
    onRequestDefaultHome: () -> Unit,
    onDismissDefaultHomeBanner: () -> Unit,
    onAddAppToHome: (InstalledApp) -> Unit,
    onAppInfo: (String) -> Unit,
    onUninstallApp: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val settings = state.settings
    val glass = LocalOsGlassColors.current
    val haptics = LocalHapticFeedback.current
    val pageCount = state.totalHomePages + 1 // +1 for App Library final page
    val pagerState = rememberPagerState(
        initialPage = state.currentPage.coerceIn(0, pageCount - 1),
        pageCount = { pageCount },
    )
    val appByPkg = remember(state.installedApps) { state.installedApps.associateBy { it.packageName } }
    val notificationCounts = remember(state.notificationGroups) {
        state.notificationGroups.associate { it.packageName to it.notifications.size }
    }

    LaunchedEffect(pagerState.currentPage) {
        if (pagerState.currentPage < state.totalHomePages) {
            onSetPage(pagerState.currentPage)
        }
    }

    val isOnAppLibrary = pagerState.currentPage == state.totalHomePages
    val totalNotificationCount = state.notificationGroups.sumOf { it.notifications.size }

    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(state.activeOverlay, state.isEditMode) {
                var totalDrag = 0f
                var startX = 0f
                var widthPx = 1f
                detectVerticalDragGestures(
                    onDragStart = { offset ->
                        totalDrag = 0f
                        startX = offset.x
                        widthPx = size.width.toFloat().coerceAtLeast(1f)
                    },
                    onVerticalDrag = { _, dragAmount ->
                        totalDrag += dragAmount
                    },
                    onDragEnd = {
                        if (totalDrag > 95f && state.activeOverlay == ActiveOverlay.NONE && !state.isEditMode) {
                            val ratio = startX / widthPx
                            when {
                                ratio < 0.33f -> onOpenOverlay(ActiveOverlay.NOTIFICATIONS)
                                ratio > 0.67f -> onOpenOverlay(ActiveOverlay.CONTROL_CENTER)
                                else -> onOpenOverlay(ActiveOverlay.SEARCH)
                            }
                        } else if (totalDrag < -95f && state.activeOverlay == ActiveOverlay.NONE && !state.isEditMode) {
                            onOpenOverlay(ActiveOverlay.APP_SWITCHER)
                        }
                    },
                )
            },
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars),
        ) {
            // Subtle Top Bar (always accessible even when EMUI intercepts system edge swipes)
            HomeTopBar(
                isEditMode = state.isEditMode,
                notificationCount = totalNotificationCount,
                onOpenNotifications = { onOpenOverlay(ActiveOverlay.NOTIFICATIONS) },
                onOpenControlCenter = { onOpenOverlay(ActiveOverlay.CONTROL_CENTER) },
                onOpenLockCompanion = { onOpenOverlay(ActiveOverlay.LOCK_COMPANION) },
                onOpenAppSwitcher = { onOpenOverlay(ActiveOverlay.APP_SWITCHER) },
                onOpenSettings = { onOpenOverlay(ActiveOverlay.SETTINGS) },
                onAddWidget = { onOpenOverlay(ActiveOverlay.WIDGET_PICKER) },
                onDoneEditing = { onToggleEditMode(false) },
            )

            // Default Home Role Banner (only if not yet default home & not dismissed)
            AnimatedVisibility(visible = !state.permissions.isDefaultHome && settings.showDefaultHomeBanner && !state.isEditMode) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .glassSurface(shape = RoundedCornerShape(16.dp), fillAlpha = 0.72f)
                        .clickable { onRequestDefaultHome() }
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                        .testTag("default_home_banner"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResource(R.string.default_home_banner),
                        color = glass.textOnGlass,
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.weight(1f),
                        maxLines = 2,
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.done),
                        color = TitaniumBlue,
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable { onDismissDefaultHomeBanner() }
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                    )
                }
            }

            if (state.isEditMode) {
                Text(
                    text = stringResource(R.string.edit_mode_hint),
                    color = glass.textOnGlass.copy(alpha = 0.9f),
                    style = MaterialTheme.typography.labelSmall,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 4.dp),
                )
            }

            // Main Multi-Page Horizontal Pager (Home Pages + App Library)
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 4.dp),
            ) { pageIndex ->
                if (pageIndex < state.totalHomePages) {
                    val pageSlots = remember(state.homeSlots, pageIndex) {
                        state.homeSlots.filter { it.page == pageIndex }.sortedBy { it.position }
                    }
                    HomeGridPage(
                        slots = pageSlots,
                        appByPkg = appByPkg,
                        folders = state.folders,
                        customIcons = state.customIcons,
                        settings = settings,
                        notificationCounts = notificationCounts,
                        battery = state.controlCenter.battery,
                        isEditMode = state.isEditMode,
                        appWidgetHost = appWidgetHost,
                        onLaunchApp = onLaunchApp,
                        onOpenFolder = onOpenFolder,
                        onLongPressSlot = { slot ->
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onLongPressSlot(slot)
                        },
                        onRemoveSlot = onRemoveSlot,
                        onEmptyLongPress = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onToggleEditMode(!state.isEditMode)
                        },
                        onOpenClock = {
                            val clockApp = state.installedApps.firstOrNull { it.suggestedCuratedIcon == CuratedIconKey.CLOCK }
                            if (clockApp != null) onLaunchApp(clockApp.packageName, clockApp.activityName)
                            else onOpenOverlay(ActiveOverlay.LOCK_COMPANION)
                        },
                        onOpenBattery = { onOpenOverlay(ActiveOverlay.CONTROL_CENTER) },
                    )
                } else {
                    AppLibraryPage(
                        apps = state.installedApps,
                        customIcons = state.customIcons,
                        settings = settings,
                        notificationCounts = notificationCounts,
                        onLaunchApp = { app -> onLaunchApp(app.packageName, app.activityName) },
                        onAddToHome = onAddAppToHome,
                        onAppInfo = onAppInfo,
                        onUninstall = onUninstallApp,
                    )
                }
            }

            // Page Dots + Search Pill + Dock (hidden on App Library for cleaner layout)
            if (!isOnAppLibrary) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp, bottom = 10.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // Dots for home pages + grid icon dot for App Library
                    Row(
                        modifier = Modifier
                            .glassSurface(shape = RoundedCornerShape(14.dp), fillAlpha = 0.44f)
                            .clickable { onOpenOverlay(ActiveOverlay.SEARCH) }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                            .testTag("search_pill"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = stringResource(R.string.search_placeholder),
                            tint = glass.textOnGlass.copy(alpha = 0.9f),
                            modifier = Modifier.size(14.dp),
                        )
                        repeat(state.totalHomePages) { idx ->
                            val selected = pagerState.currentPage == idx
                            Box(
                                modifier = Modifier
                                    .size(if (selected) 7.dp else 5.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (selected) glass.textOnGlass
                                        else glass.textOnGlass.copy(alpha = 0.4f),
                                    ),
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.GridView,
                            contentDescription = stringResource(R.string.app_library_title),
                            tint = glass.textOnGlass.copy(alpha = 0.55f),
                            modifier = Modifier.size(12.dp),
                        )
                    }
                }

                // Floating Dock Bar
                HomeDockBar(
                    dockSlots = state.dockSlots,
                    appByPkg = appByPkg,
                    customIcons = state.customIcons,
                    settings = settings,
                    notificationCounts = notificationCounts,
                    isEditMode = state.isEditMode,
                    onLaunchApp = onLaunchApp,
                    onLongPressSlot = { slot ->
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onLongPressSlot(slot)
                    },
                    onRemoveSlot = onRemoveSlot,
                )
            } else {
                Spacer(Modifier.height(10.dp))
            }
        }
    }
}

@Composable
private fun HomeTopBar(
    isEditMode: Boolean,
    notificationCount: Int,
    onOpenNotifications: () -> Unit,
    onOpenControlCenter: () -> Unit,
    onOpenLockCompanion: () -> Unit,
    onOpenAppSwitcher: () -> Unit,
    onOpenSettings: () -> Unit,
    onAddWidget: () -> Unit,
    onDoneEditing: () -> Unit,
) {
    val glass = LocalOsGlassColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (isEditMode) {
            Surface(
                onClick = onAddWidget,
                shape = RoundedCornerShape(20.dp),
                color = glass.glassFill,
                modifier = Modifier.testTag("add_widget_button"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, tint = glass.textOnGlass, modifier = Modifier.size(18.dp))
                    Text(stringResource(R.string.action_add_widget), color = glass.textOnGlass, style = MaterialTheme.typography.labelLarge)
                }
            }
            Surface(
                onClick = onDoneEditing,
                shape = RoundedCornerShape(20.dp),
                color = TitaniumBlue,
                modifier = Modifier.testTag("edit_done_button"),
            ) {
                Text(
                    text = stringResource(R.string.done),
                    color = Color.White,
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp),
                )
            }
        } else {
            // Left cluster: Notifications + Lock Companion
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                TopGlassIconPill(
                    icon = Icons.Rounded.Notifications,
                    contentDescription = stringResource(R.string.notifications),
                    badgeCount = notificationCount,
                    onClick = onOpenNotifications,
                    testTag = "open_notifications_button",
                )
                TopGlassIconPill(
                    icon = Icons.Rounded.Lock,
                    contentDescription = stringResource(R.string.lock_screen_companion),
                    onClick = onOpenLockCompanion,
                    testTag = "open_lock_companion_button",
                )
            }

            // Right cluster: App Switcher + Settings + Control Center
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                TopGlassIconPill(
                    icon = Icons.Rounded.GridView,
                    contentDescription = stringResource(R.string.app_switcher),
                    onClick = onOpenAppSwitcher,
                    testTag = "open_app_switcher_button",
                )
                TopGlassIconPill(
                    icon = Icons.Rounded.Settings,
                    contentDescription = stringResource(R.string.settings_title),
                    onClick = onOpenSettings,
                    testTag = "open_settings_button",
                )
                TopGlassIconPill(
                    icon = Icons.Rounded.Tune,
                    contentDescription = stringResource(R.string.control_center),
                    onClick = onOpenControlCenter,
                    testTag = "open_control_center_button",
                )
            }
        }
    }
}

@Composable
private fun TopGlassIconPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    badgeCount: Int = 0,
    onClick: () -> Unit,
    testTag: String,
) {
    val glass = LocalOsGlassColors.current
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag(testTag)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .glassSurface(shape = CircleShape, fillAlpha = if (glass.isDark) 0.44f else 0.70f),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = glass.textOnGlass,
                modifier = Modifier.size(17.dp),
            )
        }
        if (badgeCount > 0) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset { IntOffset(-4, 4) }
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(SignalRed),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (badgeCount > 9) "9+" else badgeCount.toString(),
                    color = Color.White,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HomeGridPage(
    slots: List<HomeGridItem>,
    appByPkg: Map<String, InstalledApp>,
    folders: Map<String, FolderData>,
    customIcons: Map<String, com.example.data.model.CustomIconConfig>,
    settings: LauncherSettings,
    notificationCounts: Map<String, Int>,
    battery: com.example.data.model.BatteryTelemetry,
    isEditMode: Boolean,
    appWidgetHost: AppWidgetHost?,
    onLaunchApp: (String, String?) -> Unit,
    onOpenFolder: (String) -> Unit,
    onLongPressSlot: (HomeGridItem) -> Unit,
    onRemoveSlot: (String) -> Unit,
    onEmptyLongPress: () -> Unit,
    onOpenClock: () -> Unit,
    onOpenBattery: () -> Unit,
) {
    val cols = settings.gridColumns
    val iconSize = (58.dp * settings.iconScale).coerceIn(48.dp, 68.dp)
    val glass = LocalOsGlassColors.current
    val jiggle = rememberJiggleAngle(isEditMode && settings.motionMode != MotionMode.REDUCED)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .combinedClickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() },
                onClick = {},
                onLongClick = onEmptyLongPress,
            ),
    ) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(cols),
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            items(
                items = slots,
                key = { it.id },
                span = { item ->
                    val span = when (item.type) {
                        HomeSlotType.BUILTIN_WIDGET -> item.spanX.coerceAtMost(cols)
                        HomeSlotType.ANDROID_WIDGET -> item.spanX.coerceAtMost(cols)
                        else -> 1
                    }
                    GridItemSpan(span)
                },
            ) { slot ->
                Box(
                    modifier = Modifier.graphicsLayer { rotationZ = if (isEditMode) jiggle else 0f },
                ) {
                    when (slot.type) {
                        HomeSlotType.BUILTIN_WIDGET -> {
                            val kind = slot.widgetKind ?: return@Box
                            val h: Dp = if (kind.spanY >= 2) 152.dp else 74.dp
                            BuiltInWidgetCard(
                                kind = kind,
                                battery = battery,
                                onClick = {
                                    if (isEditMode) onLongPressSlot(slot)
                                    else when (kind) {
                                        com.example.data.model.BuiltInWidgetKind.CLOCK_DATE -> onOpenClock()
                                        com.example.data.model.BuiltInWidgetKind.BATTERY_RINGS -> onOpenBattery()
                                        else -> onOpenBattery()
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(h),
                            )
                        }

                        HomeSlotType.ANDROID_WIDGET -> {
                            val wid = slot.appWidgetId ?: return@Box
                            AndroidWidgetHostCard(
                                appWidgetId = wid,
                                appWidgetHost = appWidgetHost,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height((slot.spanY * 78).dp.coerceIn(76.dp, 240.dp)),
                            )
                        }

                        HomeSlotType.FOLDER -> {
                            val folder = folders[slot.folderId] ?: return@Box
                            FolderTile(
                                folder = folder,
                                settings = settings,
                                iconSize = iconSize,
                                onClick = {
                                    if (isEditMode) onLongPressSlot(slot) else onOpenFolder(folder.id)
                                },
                                onLongClick = { onLongPressSlot(slot) },
                            )
                        }

                        HomeSlotType.APP -> {
                            val app = appByPkg[slot.packageName] ?: return@Box
                            val custom = customIcons[app.packageName]
                            AppTile(
                                app = app,
                                label = custom?.customLabel ?: app.label,
                                overrideKey = custom?.iconKey ?: CuratedIconKey.AUTO,
                                settings = settings,
                                iconSize = iconSize,
                                badgeCount = notificationCounts[app.packageName] ?: 0,
                                onClick = {
                                    if (isEditMode) onLongPressSlot(slot) else onLaunchApp(app.packageName, app.activityName)
                                },
                                onLongClick = { onLongPressSlot(slot) },
                            )
                        }
                    }

                    // Edit mode remove badge
                    if (isEditMode) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .minimumInteractiveComponentSize()
                                .clickable { onRemoveSlot(slot.id) }
                                .testTag("remove_slot_${slot.id}"),
                            contentAlignment = Alignment.TopStart,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(glass.glassFill.copy(alpha = 0.92f))
                                    .border(1.dp, glass.border, CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Remove,
                                    contentDescription = stringResource(R.string.action_remove_home),
                                    tint = glass.textOnGlass,
                                    modifier = Modifier.size(14.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AppTile(
    app: InstalledApp,
    label: String,
    overrideKey: CuratedIconKey,
    settings: LauncherSettings,
    iconSize: Dp,
    badgeCount: Int,
    showLabel: Boolean = settings.showAppLabels,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val glass = LocalOsGlassColors.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.90f else 1f,
        animationSpec = tween(if (settings.motionMode == MotionMode.REDUCED) 40 else 110),
        label = "icon_press_scale",
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .combinedClickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick,
                onLongClick = onLongClick,
            )
            .padding(vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        SquircleAppIcon(
            app = app,
            overrideKey = overrideKey,
            styleMode = settings.iconStyleMode,
            tintColor = Color(settings.iconTintColorArgb),
            cornerFraction = settings.iconCornerFraction,
            size = iconSize,
            badgeCount = badgeCount,
        )
        if (showLabel) {
            Spacer(Modifier.height(5.dp))
            Text(
                text = label,
                color = glass.textOnGlass,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FolderTile(
    folder: FolderData,
    settings: LauncherSettings,
    iconSize: Dp,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val glass = LocalOsGlassColors.current
    val shape = RoundedCornerShape(percent = (settings.iconCornerFraction * 100f).toInt().coerceIn(14, 36))

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick,
            )
            .padding(vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(iconSize)
                .glassSurface(shape = shape, fillAlpha = if (glass.isDark) 0.56f else 0.78f)
                .padding(6.dp),
        ) {
            val previewApps = folder.apps.take(4)
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                for (row in 0..1) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        for (col in 0..1) {
                            val idx = row * 2 + col
                            val item = previewApps.getOrNull(idx)
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxSize(),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (item != null) {
                                    SquircleAppIcon(
                                        app = item,
                                        styleMode = settings.iconStyleMode,
                                        tintColor = Color(settings.iconTintColorArgb),
                                        cornerFraction = 0.25f,
                                        size = (iconSize - 16.dp) / 2,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        if (settings.showAppLabels) {
            Spacer(Modifier.height(5.dp))
            Text(
                text = folder.name,
                color = glass.textOnGlass,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun HomeDockBar(
    dockSlots: List<HomeGridItem>,
    appByPkg: Map<String, InstalledApp>,
    customIcons: Map<String, com.example.data.model.CustomIconConfig>,
    settings: LauncherSettings,
    notificationCounts: Map<String, Int>,
    isEditMode: Boolean,
    onLaunchApp: (String, String?) -> Unit,
    onLongPressSlot: (HomeGridItem) -> Unit,
    onRemoveSlot: (String) -> Unit,
) {
    val glass = LocalOsGlassColors.current
    val dockShape = when (settings.dockStyle) {
        DockStyle.GLASS -> RoundedCornerShape(32.dp)
        DockStyle.CAPSULE -> RoundedCornerShape(percent = 50)
        DockStyle.MINIMAL -> RoundedCornerShape(24.dp)
    }
    val dockAlpha = when (settings.dockStyle) {
        DockStyle.GLASS -> if (glass.isDark) 0.56f else 0.74f
        DockStyle.CAPSULE -> if (glass.isDark) 0.70f else 0.85f
        DockStyle.MINIMAL -> 0.14f
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .glassSurface(
                    shape = dockShape,
                    fillAlpha = dockAlpha,
                    borderWidth = if (settings.dockStyle == DockStyle.MINIMAL) 0.dp else 0.9.dp,
                )
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            dockSlots.forEach { slot ->
                val app = appByPkg[slot.packageName] ?: return@forEach
                val custom = customIcons[app.packageName]
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    AppTile(
                        app = app,
                        label = custom?.customLabel ?: app.label,
                        overrideKey = custom?.iconKey ?: CuratedIconKey.AUTO,
                        settings = settings,
                        iconSize = (56.dp * settings.iconScale).coerceIn(48.dp, 64.dp),
                        badgeCount = notificationCounts[app.packageName] ?: 0,
                        showLabel = false,
                        onClick = {
                            if (isEditMode) onLongPressSlot(slot) else onLaunchApp(app.packageName, app.activityName)
                        },
                        onLongClick = { onLongPressSlot(slot) },
                    )
                    if (isEditMode) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .minimumInteractiveComponentSize()
                                .clickable { onRemoveSlot(slot.id) },
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(glass.glassFill),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Rounded.Remove, contentDescription = null, tint = glass.textOnGlass, modifier = Modifier.size(12.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun rememberJiggleAngle(enabled: Boolean): Float {
    if (!enabled) return 0f
    val transition = rememberInfiniteTransition(label = "jiggle")
    val angle by transition.animateFloat(
        initialValue = -1.6f,
        targetValue = 1.6f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 150),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "jiggle_angle",
    )
    return angle
}
