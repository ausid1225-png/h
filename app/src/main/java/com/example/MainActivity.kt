package com.example

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.ActiveOverlay
import com.example.data.prefs.ThemeMode
import com.example.system.SystemAccessHelper
import com.example.ui.LauncherViewModel
import com.example.ui.components.WallpaperBackground
import com.example.ui.components.motionSpring
import com.example.ui.home.CustomizeIconDialog
import com.example.ui.home.FolderOverlay
import com.example.ui.home.HomeScreen
import com.example.ui.home.IconContextMenuOverlay
import com.example.ui.home.WidgetPickerOverlay
import com.example.ui.overlays.AppSwitcherOverlay
import com.example.ui.overlays.ControlCenterOverlay
import com.example.ui.overlays.LockScreenCompanion
import com.example.ui.overlays.NotificationOverlay
import com.example.ui.overlays.SpotlightSearchOverlay
import com.example.ui.settings.SettingsDashboard
import com.example.ui.theme.Os18Theme
import kotlin.math.ceil

private const val APPWIDGET_HOST_ID = 1818

class MainActivity : ComponentActivity() {

    private val viewModel: LauncherViewModel by viewModels {
        val app = application as LauncherApplication
        LauncherViewModel.Factory(app, app.container)
    }

    private lateinit var appWidgetManager: AppWidgetManager
    private lateinit var appWidgetHost: AppWidgetHost

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        appWidgetManager = AppWidgetManager.getInstance(this)
        appWidgetHost = AppWidgetHost(this, APPWIDGET_HOST_ID)

        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val systemDark = isSystemInDarkTheme()
            val darkTheme = when (state.settings.themeMode) {
                ThemeMode.SYSTEM -> systemDark
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            var pendingWidgetId by remember { mutableStateOf<Int?>(null) }
            var pendingWidgetInfo by remember { mutableStateOf<AppWidgetProviderInfo?>(null) }

            val defaultHomeLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.StartActivityForResult(),
            ) {
                viewModel.onResumeRefresh()
            }

            val widgetBindLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.StartActivityForResult(),
            ) { result ->
                val wid = pendingWidgetId
                val info = pendingWidgetInfo
                if (result.resultCode == RESULT_OK && wid != null && info != null) {
                    val spanX = ceil(info.minWidth / 76f).toInt().coerceIn(2, 4)
                    val spanY = ceil(info.minHeight / 76f).toInt().coerceIn(1, 3)
                    viewModel.addAndroidWidget(wid, spanX, spanY)
                } else if (wid != null) {
                    runCatching { appWidgetHost.deleteAppWidgetId(wid) }
                }
                pendingWidgetId = null
                pendingWidgetInfo = null
            }

            val requestDefaultHome: () -> Unit = {
                val intent = SystemAccessHelper.buildDefaultHomeIntent(this)
                runCatching { defaultHomeLauncher.launch(intent) }
                    .onFailure { SystemAccessHelper.openHomeSettings(this) }
            }

            val onBindAndroidWidget: (AppWidgetProviderInfo) -> Unit = { info ->
                val wid = appWidgetHost.allocateAppWidgetId()
                val bound = runCatching {
                    appWidgetManager.bindAppWidgetIdIfAllowed(wid, info.provider)
                }.getOrDefault(false)
                if (bound) {
                    val spanX = ceil(info.minWidth / 76f).toInt().coerceIn(2, 4)
                    val spanY = ceil(info.minHeight / 76f).toInt().coerceIn(1, 3)
                    viewModel.addAndroidWidget(wid, spanX, spanY)
                } else {
                    pendingWidgetId = wid
                    pendingWidgetInfo = info
                    val bindIntent = Intent(AppWidgetManager.ACTION_APPWIDGET_BIND).apply {
                        putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, wid)
                        putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, info.provider)
                    }
                    runCatching { widgetBindLauncher.launch(bindIntent) }
                        .onFailure { runCatching { appWidgetHost.deleteAppWidgetId(wid) } }
                }
            }

            val applyWindowBrightness: (Float) -> Unit = { fraction ->
                val params = window.attributes
                params.screenBrightness = fraction.coerceIn(0.05f, 1f)
                window.attributes = params
            }

            val snackbarHostState = remember { SnackbarHostState() }
            LaunchedEffect(state.toastMessage) {
                state.toastMessage?.let { msg ->
                    snackbarHostState.showSnackbar(msg)
                    viewModel.clearToast()
                }
            }

            BackHandler(
                enabled = state.activeOverlay != ActiveOverlay.NONE ||
                    state.openFolderId != null ||
                    state.contextMenuSlot != null ||
                    state.customizingApp != null ||
                    state.isEditMode,
            ) {
                viewModel.handleBackPress()
            }

            Os18Theme(darkTheme = darkTheme) {
                Box(modifier = Modifier.fillMaxSize()) {
                    // Persistent Wallpaper Layer
                    WallpaperBackground(
                        preset = state.settings.wallpaperPreset,
                        customWallpaperUri = state.settings.customWallpaperUri,
                        dimAlpha = if (state.activeOverlay != ActiveOverlay.NONE && state.activeOverlay != ActiveOverlay.LOCK_COMPANION) 0.18f else 0f,
                    )

                    if (state.isLoading) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    } else {
                        HomeScreen(
                            state = state,
                            appWidgetHost = appWidgetHost,
                            onSetPage = viewModel::setCurrentPage,
                            onLaunchApp = viewModel::launchApp,
                            onOpenFolder = viewModel::openFolder,
                            onLongPressSlot = viewModel::showContextMenu,
                            onRemoveSlot = viewModel::removeHomeSlot,
                            onToggleEditMode = viewModel::toggleEditMode,
                            onOpenOverlay = viewModel::openOverlay,
                            onRequestDefaultHome = requestDefaultHome,
                            onDismissDefaultHomeBanner = viewModel::dismissDefaultHomeBanner,
                            onAddAppToHome = { app -> viewModel.addAppToHome(app) },
                            onAppInfo = viewModel::openAppInfo,
                            onUninstallApp = viewModel::uninstallApp,
                        )
                    }

                    // Folder Expansion Overlay
                    FolderOverlay(
                        folder = state.openFolderId?.let { state.folders[it] },
                        customIcons = state.customIcons,
                        settings = state.settings,
                        onDismiss = viewModel::closeFolder,
                        onLaunchApp = { app -> viewModel.launchApp(app.packageName, app.activityName) },
                        onRenameFolder = viewModel::renameFolder,
                        onRemoveAppFromFolder = viewModel::removeAppFromFolder,
                        onDissolveFolder = viewModel::dissolveFolder,
                    )

                    // Long-Press Context Menu
                    val menuSlot = state.contextMenuSlot
                    val menuApp = menuSlot?.packageName?.let { pkg -> state.installedApps.firstOrNull { it.packageName == pkg } }
                    val isInDock = menuApp != null && state.dockSlots.any { it.packageName == menuApp.packageName }
                    IconContextMenuOverlay(
                        slot = menuSlot,
                        app = menuApp,
                        shortcuts = state.contextMenuShortcuts,
                        isInDock = isInDock,
                        totalPages = state.totalHomePages,
                        onDismiss = viewModel::dismissContextMenu,
                        onLaunchShortcut = viewModel::launchShortcut,
                        onCustomizeIcon = viewModel::openCustomizeIconDialog,
                        onToggleDock = { app, currentlyInDock ->
                            if (currentlyInDock) viewModel.removeAppFromDock(app.packageName)
                            else viewModel.addAppToDock(app)
                        },
                        onCreateFolder = { slot, defaultName -> viewModel.createFolderForSlot(slot.id, defaultName) },
                        onMoveStep = viewModel::moveSlotStep,
                        onMoveToPage = viewModel::moveSlotToPage,
                        onEditHome = { viewModel.toggleEditMode(true) },
                        onRemoveFromHome = viewModel::removeHomeSlot,
                        onAppInfo = viewModel::openAppInfo,
                        onUninstall = viewModel::uninstallApp,
                    )

                    // Customize Icon Dialog
                    CustomizeIconDialog(
                        app = state.customizingApp,
                        existingConfig = state.customizingApp?.let { state.customIcons[it.packageName] },
                        settings = state.settings,
                        onDismiss = viewModel::closeCustomizeIconDialog,
                        onSave = viewModel::saveCustomIcon,
                    )

                    // Control Center Overlay
                    AnimatedVisibility(
                        visible = state.activeOverlay == ActiveOverlay.CONTROL_CENTER,
                        enter = slideInVertically(initialOffsetY = { -it / 3 }, animationSpec = motionSpring(state.settings.motionMode)) + fadeIn(),
                        exit = slideOutVertically(targetOffsetY = { -it / 3 }) + fadeOut(),
                    ) {
                        ControlCenterOverlay(
                            state = state.controlCenter,
                            onDismiss = viewModel::closeOverlay,
                            onOpenWifi = viewModel::openWifiPanel,
                            onOpenBluetooth = viewModel::openBluetoothSettings,
                            onOpenAirplane = viewModel::openAirplaneSettings,
                            onOpenCellular = viewModel::openInternetPanel,
                            onToggleFlashlight = viewModel::toggleFlashlight,
                            onToggleRotationLock = viewModel::toggleRotationLock,
                            onBrightnessChange = { viewModel.setBrightness(it, applyWindowBrightness) },
                            onVolumeChange = viewModel::setVolume,
                            onMediaKey = viewModel::sendMediaKey,
                            onOpenDnd = viewModel::openDndSettings,
                            onOpenCamera = viewModel::openCamera,
                            onOpenCalculator = viewModel::openCalculator,
                            onOpenSystemSettings = viewModel::openSystemSettings,
                            onOpenLauncherSettings = { viewModel.openOverlay(ActiveOverlay.SETTINGS) },
                            onRequestWriteSettings = { SystemAccessHelper.openWriteSettings(this@MainActivity) },
                        )
                    }

                    // Notifications Overlay
                    AnimatedVisibility(
                        visible = state.activeOverlay == ActiveOverlay.NOTIFICATIONS,
                        enter = slideInVertically(initialOffsetY = { -it / 3 }, animationSpec = motionSpring(state.settings.motionMode)) + fadeIn(),
                        exit = slideOutVertically(targetOffsetY = { -it / 3 }) + fadeOut(),
                    ) {
                        NotificationOverlay(
                            groups = state.notificationGroups,
                            hasAccess = state.permissions.hasNotificationAccess,
                            hideSensitive = state.settings.hideSensitiveNotifications,
                            installedApps = state.installedApps,
                            onDismissOverlay = viewModel::closeOverlay,
                            onGrantAccess = { SystemAccessHelper.openNotificationAccessSettings(this@MainActivity) },
                            onToggleHideSensitive = viewModel::setHideSensitive,
                            onOpenNotification = viewModel::openNotification,
                            onDismissNotification = viewModel::dismissNotification,
                            onClearAll = viewModel::clearAllNotifications,
                        )
                    }

                    // Spotlight Search Overlay
                    AnimatedVisibility(
                        visible = state.activeOverlay == ActiveOverlay.SEARCH,
                        enter = fadeIn(motionSpring(state.settings.motionMode)),
                        exit = fadeOut(),
                    ) {
                        SpotlightSearchOverlay(
                            apps = state.installedApps,
                            folders = state.folders,
                            customIcons = state.customIcons,
                            settings = state.settings,
                            onDismiss = viewModel::closeOverlay,
                            onLaunchApp = { app -> viewModel.launchApp(app.packageName, app.activityName) },
                            onOpenFolder = { id ->
                                viewModel.closeOverlay()
                                viewModel.openFolder(id)
                            },
                            onOpenOverlay = viewModel::openOverlay,
                        )
                    }

                    // Lock Screen Companion Overlay
                    AnimatedVisibility(
                        visible = state.activeOverlay == ActiveOverlay.LOCK_COMPANION,
                        enter = fadeIn(motionSpring(state.settings.motionMode)),
                        exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
                    ) {
                        LockScreenCompanion(
                            settings = state.settings,
                            battery = state.controlCenter.battery,
                            torchEnabled = state.controlCenter.torchEnabled,
                            nextAlarmMillis = state.nextAlarmMillis,
                            onDismiss = viewModel::closeOverlay,
                            onToggleFlashlight = viewModel::toggleFlashlight,
                            onOpenCamera = viewModel::openCamera,
                            onChangeClockColor = viewModel::setLockClockColor,
                        )
                    }

                    // App Switcher Overlay
                    AnimatedVisibility(
                        visible = state.activeOverlay == ActiveOverlay.APP_SWITCHER,
                        enter = slideInVertically(initialOffsetY = { it / 3 }, animationSpec = motionSpring(state.settings.motionMode)) + fadeIn(),
                        exit = slideOutVertically(targetOffsetY = { it / 3 }) + fadeOut(),
                    ) {
                        AppSwitcherOverlay(
                            recentApps = state.recentApps,
                            installedApps = state.installedApps,
                            hasUsageAccess = state.permissions.hasUsageAccess,
                            settings = state.settings,
                            onDismiss = viewModel::closeOverlay,
                            onLaunchApp = { pkg -> viewModel.launchApp(pkg) },
                            onRemoveRecent = viewModel::removeRecentApp,
                            onOpenUsageAccess = { SystemAccessHelper.openUsageAccessSettings(this@MainActivity) },
                        )
                    }

                    // Widget Picker Overlay
                    AnimatedVisibility(
                        visible = state.activeOverlay == ActiveOverlay.WIDGET_PICKER,
                        enter = slideInVertically(initialOffsetY = { it / 2 }, animationSpec = motionSpring(state.settings.motionMode)) + fadeIn(),
                        exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut(),
                    ) {
                        WidgetPickerOverlay(
                            onDismiss = viewModel::closeOverlay,
                            onSelectBuiltIn = viewModel::addBuiltInWidget,
                            onSelectAndroidWidget = onBindAndroidWidget,
                        )
                    }

                    // Settings Dashboard Overlay
                    AnimatedVisibility(
                        visible = state.activeOverlay == ActiveOverlay.SETTINGS,
                        enter = slideInVertically(initialOffsetY = { it / 4 }, animationSpec = motionSpring(state.settings.motionMode)) + fadeIn(),
                        exit = slideOutVertically(targetOffsetY = { it / 4 }) + fadeOut(),
                    ) {
                        SettingsDashboard(
                            state = state,
                            onDismiss = viewModel::closeOverlay,
                            onSelectWallpaper = viewModel::setWallpaper,
                            onSelectIconStyle = viewModel::setIconStyle,
                            onSelectIconTint = viewModel::setIconTint,
                            onIconScaleChange = viewModel::setIconScale,
                            onCornerChange = viewModel::setIconCorner,
                            onShowLabelsChange = viewModel::setShowLabels,
                            onGridColsChange = viewModel::setGridColumns,
                            onSelectDockStyle = viewModel::setDockStyle,
                            onSelectThemeMode = viewModel::setThemeMode,
                            onSelectMotionMode = viewModel::setMotionMode,
                            onHideSensitiveChange = viewModel::setHideSensitive,
                            onRequestDefaultHome = requestDefaultHome,
                            onRestoreDefaults = viewModel::restoreDefaults,
                        )
                    }

                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .padding(bottom = 96.dp),
                    ) { data ->
                        Snackbar(snackbarData = data)
                    }
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        runCatching { appWidgetHost.startListening() }
    }

    override fun onStop() {
        runCatching { appWidgetHost.stopListening() }
        super.onStop()
    }

    override fun onResume() {
        super.onResume()
        viewModel.onResumeRefresh()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.hasCategory(Intent.CATEGORY_HOME)) {
            viewModel.closeOverlay()
        }
    }
}
