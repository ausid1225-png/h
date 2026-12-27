package com.example.ui

import android.app.Application
import android.content.Context
import android.net.Uri
import android.provider.Settings
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.AppContainer
import com.example.data.model.ActiveOverlay
import com.example.data.model.AppShortcutItem
import com.example.data.model.BuiltInWidgetKind
import com.example.data.model.ControlCenterState
import com.example.data.model.CuratedIconKey
import com.example.data.model.CustomIconConfig
import com.example.data.model.DeviceDiagnostics
import com.example.data.model.FolderData
import com.example.data.model.HomeGridItem
import com.example.data.model.HomeSlotType
import com.example.data.model.InstalledApp
import com.example.data.model.NotificationGroup
import com.example.data.model.PermissionStatus
import com.example.data.model.RecentAppEntry
import com.example.data.prefs.DockStyle
import com.example.data.prefs.IconStyleMode
import com.example.data.prefs.LauncherSettings
import com.example.data.prefs.MotionMode
import com.example.data.prefs.ThemeMode
import com.example.data.prefs.WallpaperPreset
import com.example.system.OsNotificationListenerService
import com.example.system.SystemAccessHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class LauncherUiState(
    val isLoading: Boolean = true,
    val settings: LauncherSettings = LauncherSettings(),
    val installedApps: List<InstalledApp> = emptyList(),
    val homeSlots: List<HomeGridItem> = emptyList(),
    val dockSlots: List<HomeGridItem> = emptyList(),
    val totalHomePages: Int = 1,
    val folders: Map<String, FolderData> = emptyMap(),
    val customIcons: Map<String, CustomIconConfig> = emptyMap(),
    val activeOverlay: ActiveOverlay = ActiveOverlay.NONE,
    val isEditMode: Boolean = false,
    val openFolderId: String? = null,
    val contextMenuSlot: HomeGridItem? = null,
    val contextMenuShortcuts: List<AppShortcutItem> = emptyList(),
    val customizingApp: InstalledApp? = null,
    val currentPage: Int = 0,
    val controlCenter: ControlCenterState = ControlCenterState(),
    val notificationGroups: List<NotificationGroup> = emptyList(),
    val notificationConnected: Boolean = false,
    val recentApps: List<RecentAppEntry> = emptyList(),
    val permissions: PermissionStatus = PermissionStatus(),
    val diagnostics: DeviceDiagnostics? = null,
    val nextAlarmMillis: Long? = null,
    val toastMessage: String? = null,
)

class LauncherViewModel(
    application: Application,
    private val container: AppContainer,
) : AndroidViewModel(application) {

    private val repo = container.launcherRepository
    private val prefs = container.settingsPreferences
    private val discovery = container.appDiscoveryManager
    private val control = container.controlCenterManager

    private val _localState = MutableStateFlow(LocalTransientState())
    private val _permissions = MutableStateFlow(SystemAccessHelper.getPermissionStatus(application))
    private val _diagnostics = MutableStateFlow<DeviceDiagnostics?>(null)
    private val _systemRecents = MutableStateFlow<List<Pair<String, Long>>>(emptyList())
    private val _nextAlarm = MutableStateFlow<Long?>(SystemAccessHelper.getNextAlarmTimeMillis(application))
    private val _isBootstrapping = MutableStateFlow(true)

    private val foldersFlow = repo.observeFolders(discovery.installedApps)

    private val baseDataFlow = combine(
        prefs.settingsFlow,
        discovery.installedApps,
        repo.homeSlots,
        foldersFlow,
        repo.customIcons,
    ) { settings, apps, slots, folders, customIcons ->
        BaseData(settings, apps, slots, folders, customIcons)
    }

    private val systemOverlayFlow = combine(
        control.state,
        OsNotificationListenerService.notifications,
        OsNotificationListenerService.isConnected,
        repo.recentPackages,
        _systemRecents,
    ) { cc, notifications, notifConnected, localRecents, sysRecents ->
        SystemOverlayData(cc, notifications, notifConnected, localRecents, sysRecents)
    }

    private val metaFlow = combine(
        _localState,
        _permissions,
        _diagnostics,
        _nextAlarm,
        _isBootstrapping,
    ) { local, perms, diag, alarm, bootstrapping ->
        MetaData(local, perms, diag, alarm, bootstrapping)
    }

    val uiState: StateFlow<LauncherUiState> = combine(
        baseDataFlow,
        systemOverlayFlow,
        metaFlow,
    ) { base, sys, meta ->
        val appByPkg = base.apps.associateBy { it.packageName }
        val homeOnly = base.slots.filter { !it.isDock }
        val dockOnly = base.slots.filter { it.isDock }.sortedBy { it.position }
        val maxPage = homeOnly.maxOfOrNull { it.page } ?: 0

        val groups = sys.notifications
            .groupBy { it.packageName }
            .map { (pkg, cards) ->
                val sorted = cards.sortedByDescending { it.postTimeMillis }
                NotificationGroup(
                    packageName = pkg,
                    appName = sorted.firstOrNull()?.appName ?: pkg,
                    notifications = sorted,
                    latestTimeMillis = sorted.maxOfOrNull { it.postTimeMillis } ?: 0L,
                )
            }
            .sortedByDescending { it.latestTimeMillis }

        val mergedRecents = (sys.localRecents + sys.sysRecents)
            .groupBy { it.first }
            .mapValues { (_, list) -> list.maxOf { it.second } }
            .entries
            .sortedByDescending { it.value }
            .mapNotNull { (pkg, ts) ->
                val app = appByPkg[pkg] ?: return@mapNotNull null
                val customLabel = base.customIcons[pkg]?.customLabel
                RecentAppEntry(pkg, customLabel ?: app.label, ts)
            }
            .take(12)

        LauncherUiState(
            isLoading = meta.bootstrapping,
            settings = base.settings,
            installedApps = base.apps,
            homeSlots = homeOnly,
            dockSlots = dockOnly,
            totalHomePages = (maxPage + 1).coerceAtLeast(1),
            folders = base.folders,
            customIcons = base.customIcons,
            activeOverlay = meta.local.activeOverlay,
            isEditMode = meta.local.isEditMode,
            openFolderId = meta.local.openFolderId,
            contextMenuSlot = meta.local.contextMenuSlot,
            contextMenuShortcuts = meta.local.contextMenuShortcuts,
            customizingApp = meta.local.customizingApp,
            currentPage = meta.local.currentPage,
            controlCenter = sys.cc,
            notificationGroups = groups,
            notificationConnected = sys.notifConnected || meta.perms.hasNotificationAccess,
            recentApps = mergedRecents,
            permissions = meta.perms,
            diagnostics = meta.diag,
            nextAlarmMillis = meta.alarm,
            toastMessage = meta.local.toastMessage,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = LauncherUiState(),
    )

    init {
        discovery.onPackagesChangedListener = {
            refreshAppsAndSync()
        }
        discovery.startWatchingPackages()
        viewModelScope.launch {
            val apps = discovery.refreshInstalledApps()
            repo.seedInitialLayoutIfNeeded(apps)
            refreshSystemSnapshot(apps.size)
            _isBootstrapping.value = false
        }
    }

    override fun onCleared() {
        discovery.stopWatchingPackages()
        control.unregisterCallbacks()
        super.onCleared()
    }

    fun onResumeRefresh() {
        control.refresh()
        viewModelScope.launch {
            refreshSystemSnapshot(discovery.installedApps.value.size)
        }
    }

    private fun refreshAppsAndSync() {
        viewModelScope.launch {
            val apps = discovery.refreshInstalledApps()
            repo.removeUninstalledPackages(apps.map { it.packageName }.toSet())
            refreshSystemSnapshot(apps.size)
        }
    }

    private suspend fun refreshSystemSnapshot(appCount: Int) = withContext(Dispatchers.IO) {
        val ctx = getApplication<Application>()
        _permissions.value = SystemAccessHelper.getPermissionStatus(ctx)
        _nextAlarm.value = SystemAccessHelper.getNextAlarmTimeMillis(ctx)
        _diagnostics.value = SystemAccessHelper.getDeviceDiagnostics(ctx, appCount)
        if (_permissions.value.hasUsageAccess) {
            _systemRecents.value = SystemAccessHelper.queryRecentSystemPackages(ctx)
        }
    }

    fun setCurrentPage(page: Int) {
        _localState.update { it.copy(currentPage = page) }
    }

    fun openOverlay(overlay: ActiveOverlay) {
        if (overlay == ActiveOverlay.CONTROL_CENTER) {
            control.refresh()
        }
        if (overlay == ActiveOverlay.SETTINGS || overlay == ActiveOverlay.APP_SWITCHER || overlay == ActiveOverlay.LOCK_COMPANION) {
            viewModelScope.launch {
                refreshSystemSnapshot(discovery.installedApps.value.size)
            }
        }
        _localState.update {
            it.copy(
                activeOverlay = overlay,
                contextMenuSlot = null,
                openFolderId = null,
            )
        }
    }

    fun closeOverlay() {
        _localState.update {
            it.copy(
                activeOverlay = ActiveOverlay.NONE,
                openFolderId = null,
                contextMenuSlot = null,
                customizingApp = null,
            )
        }
    }

    fun handleBackPress(): Boolean {
        val s = _localState.value
        return when {
            s.customizingApp != null -> {
                _localState.update { it.copy(customizingApp = null) }
                true
            }
            s.contextMenuSlot != null -> {
                _localState.update { it.copy(contextMenuSlot = null, contextMenuShortcuts = emptyList()) }
                true
            }
            s.openFolderId != null -> {
                _localState.update { it.copy(openFolderId = null) }
                true
            }
            s.activeOverlay != ActiveOverlay.NONE -> {
                _localState.update { it.copy(activeOverlay = ActiveOverlay.NONE) }
                true
            }
            s.isEditMode -> {
                _localState.update { it.copy(isEditMode = false) }
                true
            }
            else -> false
        }
    }

    fun toggleEditMode(enabled: Boolean) {
        _localState.update { it.copy(isEditMode = enabled, contextMenuSlot = null) }
    }

    fun launchApp(packageName: String, activityName: String? = null) {
        val launched = discovery.launchApp(packageName, activityName)
        if (launched) {
            viewModelScope.launch { repo.recordAppLaunch(packageName) }
            closeOverlay()
        } else {
            showToast("Unable to launch app")
        }
    }

    fun launchShortcut(shortcut: AppShortcutItem) {
        if (discovery.launchShortcut(shortcut)) {
            viewModelScope.launch { repo.recordAppLaunch(shortcut.packageName) }
            closeOverlay()
        }
    }

    fun openFolder(folderId: String) {
        _localState.update { it.copy(openFolderId = folderId, contextMenuSlot = null) }
    }

    fun closeFolder() {
        _localState.update { it.copy(openFolderId = null) }
    }

    fun showContextMenu(slot: HomeGridItem) {
        val shortcuts = slot.packageName?.let { discovery.getAppShortcuts(it) }.orEmpty()
        _localState.update {
            it.copy(
                contextMenuSlot = slot,
                contextMenuShortcuts = shortcuts,
            )
        }
    }

    fun dismissContextMenu() {
        _localState.update { it.copy(contextMenuSlot = null, contextMenuShortcuts = emptyList()) }
    }

    fun openCustomizeIconDialog(app: InstalledApp) {
        _localState.update { it.copy(customizingApp = app, contextMenuSlot = null) }
    }

    fun closeCustomizeIconDialog() {
        _localState.update { it.copy(customizingApp = null) }
    }

    fun saveCustomIcon(packageName: String, customLabel: String?, iconKey: CuratedIconKey) {
        viewModelScope.launch {
            repo.saveCustomIcon(packageName, customLabel, iconKey)
            closeCustomizeIconDialog()
        }
    }

    fun addAppToDock(app: InstalledApp) {
        viewModelScope.launch {
            repo.addAppToDock(app)
            dismissContextMenu()
        }
    }

    fun removeAppFromDock(packageName: String) {
        viewModelScope.launch {
            repo.removeAppFromDock(packageName)
            dismissContextMenu()
        }
    }

    fun addAppToHome(app: InstalledApp, targetPage: Int = _localState.value.currentPage) {
        viewModelScope.launch {
            repo.addAppToHome(app, targetPage)
            showToast("${app.label} added to Home")
        }
    }

    fun removeHomeSlot(slotId: String) {
        viewModelScope.launch {
            repo.removeHomeSlot(slotId)
            dismissContextMenu()
        }
    }

    fun swapOrReorder(sourceId: String, targetId: String) {
        viewModelScope.launch {
            repo.swapOrReorderSlots(sourceId, targetId)
        }
    }

    fun moveSlotStep(slotId: String, delta: Int) {
        viewModelScope.launch {
            repo.moveSlotStep(slotId, delta)
        }
    }

    fun moveSlotToPage(slotId: String, targetPage: Int) {
        viewModelScope.launch {
            repo.moveSlotToPage(slotId, targetPage)
            dismissContextMenu()
        }
    }

    fun createFolderFromDrop(sourceSlotId: String, targetSlotId: String, defaultName: String) {
        viewModelScope.launch {
            repo.createFolderFromTwoSlots(sourceSlotId, targetSlotId, defaultName)
        }
    }

    fun createFolderForSlot(slotId: String, name: String) {
        viewModelScope.launch {
            repo.createSingleFolderFromSlot(slotId, name)
            dismissContextMenu()
        }
    }

    fun renameFolder(folderId: String, name: String) {
        viewModelScope.launch {
            repo.renameFolder(folderId, name)
        }
    }

    fun removeAppFromFolder(folderId: String, app: InstalledApp) {
        viewModelScope.launch {
            repo.removeAppFromFolderToHome(folderId, app.packageName, app.activityName, _localState.value.currentPage)
        }
    }

    fun dissolveFolder(folderId: String) {
        viewModelScope.launch {
            repo.dissolveFolder(folderId)
            closeFolder()
        }
    }

    fun addBuiltInWidget(kind: BuiltInWidgetKind) {
        viewModelScope.launch {
            repo.addBuiltInWidget(kind, _localState.value.currentPage)
            closeOverlay()
        }
    }

    fun addAndroidWidget(appWidgetId: Int, spanX: Int, spanY: Int) {
        viewModelScope.launch {
            repo.addAndroidWidget(appWidgetId, spanX, spanY, _localState.value.currentPage)
            closeOverlay()
        }
    }

    fun openAppInfo(packageName: String) {
        discovery.openAppInfo(packageName)
        dismissContextMenu()
    }

    fun uninstallApp(packageName: String) {
        discovery.requestUninstall(packageName)
        dismissContextMenu()
    }

    fun removeRecentApp(packageName: String) {
        viewModelScope.launch {
            repo.removeRecentApp(packageName)
            _systemRecents.update { list -> list.filterNot { it.first == packageName } }
        }
    }

    // Control Center actions
    fun toggleFlashlight() = control.toggleFlashlight()
    fun setBrightness(fraction: Float, windowFallback: ((Float) -> Unit)? = null) = control.setBrightness(fraction, windowFallback)
    fun setVolume(fraction: Float) = control.setVolume(fraction)
    fun toggleRotationLock() = control.toggleRotationLock()
    fun openWifiPanel() = control.openWifiPanel()
    fun openInternetPanel() = control.openInternetPanel()
    fun openBluetoothSettings() = control.openBluetoothSettings()
    fun openAirplaneSettings() = control.openAirplaneSettings()
    fun openDndSettings() = control.openDndSettings()
    fun openSystemSettings() = control.openSystemSettings()
    fun openCamera() = control.openCamera()
    fun openCalculator() = control.openCalculator()
    fun sendMediaKey(keyCode: Int) = control.sendMediaKey(keyCode)

    // Notifications
    fun dismissNotification(key: String) = OsNotificationListenerService.dismiss(key)
    fun clearAllNotifications() = OsNotificationListenerService.clearAll()
    fun openNotification(key: String) {
        if (OsNotificationListenerService.open(key)) {
            closeOverlay()
        }
    }

    // Settings mutations
    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch { prefs.updateThemeMode(mode) }
    fun setWallpaper(preset: WallpaperPreset, customUri: Uri? = null) = viewModelScope.launch {
        prefs.updateWallpaper(preset, customUri?.toString())
    }
    fun setIconStyle(mode: IconStyleMode) = viewModelScope.launch { prefs.updateIconStyle(mode) }
    fun setIconTint(argb: Long) = viewModelScope.launch { prefs.updateIconTint(argb) }
    fun setIconScale(scale: Float) = viewModelScope.launch { prefs.updateIconScale(scale) }
    fun setIconCorner(fraction: Float) = viewModelScope.launch { prefs.updateIconCorner(fraction) }
    fun setShowLabels(show: Boolean) = viewModelScope.launch { prefs.updateShowLabels(show) }
    fun setGridColumns(cols: Int) = viewModelScope.launch { prefs.updateGridColumns(cols) }
    fun setDockStyle(style: DockStyle) = viewModelScope.launch { prefs.updateDockStyle(style) }
    fun setMotionMode(mode: MotionMode) = viewModelScope.launch { prefs.updateMotionMode(mode) }
    fun setHideSensitive(hide: Boolean) = viewModelScope.launch { prefs.updateHideSensitive(hide) }
    fun setLockClockColor(argb: Long) = viewModelScope.launch { prefs.updateLockClockColor(argb) }
    fun dismissDefaultHomeBanner() = viewModelScope.launch { prefs.dismissDefaultHomeBanner() }

    fun restoreDefaults() {
        viewModelScope.launch {
            repo.resetAll(discovery.installedApps.value)
            showToast("Default layout & settings restored")
        }
    }

    fun showToast(message: String) {
        _localState.update { it.copy(toastMessage = message) }
    }

    fun clearToast() {
        _localState.update { it.copy(toastMessage = null) }
    }

    fun openPermissionTarget(context: Context, action: () -> Unit) {
        action()
        viewModelScope.launch {
            refreshSystemSnapshot(discovery.installedApps.value.size)
        }
    }

    private data class BaseData(
        val settings: LauncherSettings,
        val apps: List<InstalledApp>,
        val slots: List<HomeGridItem>,
        val folders: Map<String, FolderData>,
        val customIcons: Map<String, CustomIconConfig>,
    )

    private data class SystemOverlayData(
        val cc: ControlCenterState,
        val notifications: List<com.example.data.model.NotificationCard>,
        val notifConnected: Boolean,
        val localRecents: List<Pair<String, Long>>,
        val sysRecents: List<Pair<String, Long>>,
    )

    private data class MetaData(
        val local: LocalTransientState,
        val perms: PermissionStatus,
        val diag: DeviceDiagnostics?,
        val alarm: Long?,
        val bootstrapping: Boolean,
    )

    private data class LocalTransientState(
        val activeOverlay: ActiveOverlay = ActiveOverlay.NONE,
        val isEditMode: Boolean = false,
        val openFolderId: String? = null,
        val contextMenuSlot: HomeGridItem? = null,
        val contextMenuShortcuts: List<AppShortcutItem> = emptyList(),
        val customizingApp: InstalledApp? = null,
        val currentPage: Int = 0,
        val toastMessage: String? = null,
    )

    class Factory(
        private val application: Application,
        private val container: AppContainer,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return LauncherViewModel(application, container) as T
        }
    }
}
