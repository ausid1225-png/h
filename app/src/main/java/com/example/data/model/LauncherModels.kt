package com.example.data.model

import android.graphics.drawable.Drawable

enum class AppCategory {
    COMMUNICATION,
    MEDIA,
    PRODUCTIVITY,
    GAMES,
    UTILITIES,
    SYSTEM,
}

enum class CuratedIconKey(val label: String) {
    AUTO("Auto"),
    PHONE("Phone"),
    MESSAGES("Messages"),
    CAMERA("Camera"),
    PHOTOS("Photos"),
    SETTINGS("Settings"),
    CLOCK("Clock"),
    CALENDAR("Calendar"),
    WEATHER("Weather"),
    MAPS("Maps"),
    MUSIC("Music"),
    FILES("Files"),
    CALCULATOR("Calculator"),
    BROWSER("Browser"),
    NOTES("Notes"),
    CONTACTS("Contacts"),
}

data class InstalledApp(
    val packageName: String,
    val activityName: String,
    val label: String,
    val icon: Drawable?,
    val category: AppCategory,
    val suggestedCuratedIcon: CuratedIconKey = CuratedIconKey.AUTO,
    val isSystemApp: Boolean = false,
) {
    val componentKey: String get() = "$packageName/$activityName"
}

data class AppShortcutItem(
    val id: String,
    val packageName: String,
    val shortLabel: String,
    val longLabel: String,
)

enum class HomeSlotType {
    APP,
    FOLDER,
    BUILTIN_WIDGET,
    ANDROID_WIDGET,
}

enum class BuiltInWidgetKind(val spanX: Int, val spanY: Int) {
    CLOCK_DATE(2, 2),
    BATTERY_RINGS(2, 2),
    CALENDAR_STRIP(4, 1),
    DEVICE_STATUS(4, 2),
}

data class HomeGridItem(
    val id: String,
    val type: HomeSlotType,
    val page: Int,
    val position: Int,
    val isDock: Boolean = false,
    val packageName: String? = null,
    val activityName: String? = null,
    val folderId: String? = null,
    val widgetKind: BuiltInWidgetKind? = null,
    val appWidgetId: Int? = null,
    val spanX: Int = 1,
    val spanY: Int = 1,
)

data class FolderData(
    val id: String,
    val name: String,
    val apps: List<InstalledApp>,
)

data class CustomIconConfig(
    val packageName: String,
    val customLabel: String? = null,
    val iconKey: CuratedIconKey = CuratedIconKey.AUTO,
)

data class RecentAppEntry(
    val packageName: String,
    val label: String,
    val lastUsedMillis: Long,
)

data class NotificationCard(
    val key: String,
    val packageName: String,
    val appName: String,
    val title: String,
    val text: String,
    val postTimeMillis: Long,
    val isOngoing: Boolean = false,
    val isSensitive: Boolean = false,
)

data class NotificationGroup(
    val packageName: String,
    val appName: String,
    val notifications: List<NotificationCard>,
    val latestTimeMillis: Long,
)

data class BatteryTelemetry(
    val percent: Int = 100,
    val isCharging: Boolean = false,
    val temperatureCelsius: Float = 28.0f,
    val healthLabel: String = "Good",
)

data class ControlCenterState(
    val wifiEnabled: Boolean = false,
    val bluetoothEnabled: Boolean = false,
    val airplaneModeOn: Boolean = false,
    val cellularConnected: Boolean = false,
    val torchAvailable: Boolean = false,
    val torchEnabled: Boolean = false,
    val rotationLocked: Boolean = false,
    val brightness: Float = 0.6f,
    val volume: Float = 0.5f,
    val canWriteSettings: Boolean = false,
    val battery: BatteryTelemetry = BatteryTelemetry(),
    val mediaTitle: String? = null,
    val mediaArtist: String? = null,
    val isMediaPlaying: Boolean = false,
    val feedbackMessage: String? = null,
)

data class PermissionStatus(
    val isDefaultHome: Boolean = false,
    val hasNotificationAccess: Boolean = false,
    val canWriteSettings: Boolean = false,
    val hasUsageAccess: Boolean = false,
)

data class DeviceDiagnostics(
    val manufacturer: String,
    val model: String,
    val androidVersion: String,
    val sdkInt: Int,
    val emuiVersion: String,
    val refreshRateHz: Int,
    val totalStorageGb: Float,
    val usedStorageGb: Float,
    val totalRamGb: Float,
    val usedRamGb: Float,
    val installedAppCount: Int,
)

enum class ActiveOverlay {
    NONE,
    CONTROL_CENTER,
    NOTIFICATIONS,
    SEARCH,
    LOCK_COMPANION,
    APP_SWITCHER,
    SETTINGS,
    WIDGET_PICKER,
}
