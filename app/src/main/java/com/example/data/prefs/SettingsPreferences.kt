package com.example.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "os18_settings")

enum class ThemeMode { SYSTEM, LIGHT, DARK }
enum class IconStyleMode { STANDARD, DARK, TINTED }
enum class DockStyle { GLASS, CAPSULE, MINIMAL }
enum class MotionMode { FLUID, SNAPPY, REDUCED }
enum class WallpaperPreset(val id: String, val label: String) {
    TITANIUM_BLUE("titanium_blue", "Titanium Blue"),
    DESERT_GOLD("desert_gold", "Desert Gold"),
    AURORA_GLASS("aurora_glass", "Aurora Glass"),
    FROST_LIGHT("frost_light", "Pearl Frost"),
    CUSTOM_PHOTO("custom_photo", "Custom Photo"),
}

data class LauncherSettings(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val wallpaperPreset: WallpaperPreset = WallpaperPreset.TITANIUM_BLUE,
    val customWallpaperUri: String? = null,
    val iconStyleMode: IconStyleMode = IconStyleMode.STANDARD,
    val iconTintColorArgb: Long = 0xFF2E7CF6,
    val iconScale: Float = 1.0f,
    val iconCornerFraction: Float = 0.24f,
    val showAppLabels: Boolean = true,
    val gridColumns: Int = 4,
    val dockStyle: DockStyle = DockStyle.GLASS,
    val motionMode: MotionMode = MotionMode.FLUID,
    val hideSensitiveNotifications: Boolean = true,
    val lockClockColorArgb: Long = 0xFFFFFFFF,
    val showDefaultHomeBanner: Boolean = true,
    val isInitialized: Boolean = false,
)

class SettingsPreferences(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val WALLPAPER_PRESET = stringPreferencesKey("wallpaper_preset")
        val CUSTOM_WALLPAPER_URI = stringPreferencesKey("custom_wallpaper_uri")
        val ICON_STYLE = stringPreferencesKey("icon_style")
        val ICON_TINT_ARGB = stringPreferencesKey("icon_tint_argb")
        val ICON_SCALE = floatPreferencesKey("icon_scale")
        val ICON_CORNER = floatPreferencesKey("icon_corner")
        val SHOW_LABELS = booleanPreferencesKey("show_labels")
        val GRID_COLUMNS = intPreferencesKey("grid_columns")
        val DOCK_STYLE = stringPreferencesKey("dock_style")
        val MOTION_MODE = stringPreferencesKey("motion_mode")
        val HIDE_SENSITIVE = booleanPreferencesKey("hide_sensitive_notifications")
        val LOCK_CLOCK_COLOR = stringPreferencesKey("lock_clock_color")
        val SHOW_DEFAULT_BANNER = booleanPreferencesKey("show_default_banner")
        val INITIALIZED = booleanPreferencesKey("layout_initialized")
    }

    val settingsFlow: Flow<LauncherSettings> = context.settingsDataStore.data
        .catch { ex ->
            if (ex is IOException) emit(androidx.datastore.preferences.core.emptyPreferences())
            else throw ex
        }
        .map { prefs ->
            LauncherSettings(
                themeMode = prefs[Keys.THEME_MODE]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() } ?: ThemeMode.DARK,
                wallpaperPreset = prefs[Keys.WALLPAPER_PRESET]?.let { id -> WallpaperPreset.entries.find { it.id == id } } ?: WallpaperPreset.TITANIUM_BLUE,
                customWallpaperUri = prefs[Keys.CUSTOM_WALLPAPER_URI],
                iconStyleMode = prefs[Keys.ICON_STYLE]?.let { runCatching { IconStyleMode.valueOf(it) }.getOrNull() } ?: IconStyleMode.STANDARD,
                iconTintColorArgb = prefs[Keys.ICON_TINT_ARGB]?.toLongOrNull() ?: 0xFF2E7CF6,
                iconScale = prefs[Keys.ICON_SCALE] ?: 1.0f,
                iconCornerFraction = prefs[Keys.ICON_CORNER] ?: 0.24f,
                showAppLabels = prefs[Keys.SHOW_LABELS] ?: true,
                gridColumns = (prefs[Keys.GRID_COLUMNS] ?: 4).coerceIn(4, 5),
                dockStyle = prefs[Keys.DOCK_STYLE]?.let { runCatching { DockStyle.valueOf(it) }.getOrNull() } ?: DockStyle.GLASS,
                motionMode = prefs[Keys.MOTION_MODE]?.let { runCatching { MotionMode.valueOf(it) }.getOrNull() } ?: MotionMode.FLUID,
                hideSensitiveNotifications = prefs[Keys.HIDE_SENSITIVE] ?: true,
                lockClockColorArgb = prefs[Keys.LOCK_CLOCK_COLOR]?.toLongOrNull() ?: 0xFFFFFFFF,
                showDefaultHomeBanner = prefs[Keys.SHOW_DEFAULT_BANNER] ?: true,
                isInitialized = prefs[Keys.INITIALIZED] ?: false,
            )
        }

    suspend fun updateThemeMode(mode: ThemeMode) = context.settingsDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    suspend fun updateWallpaper(preset: WallpaperPreset, customUri: String? = null) = context.settingsDataStore.edit {
        it[Keys.WALLPAPER_PRESET] = preset.id
        if (customUri != null) {
            it[Keys.CUSTOM_WALLPAPER_URI] = customUri
        }
    }
    suspend fun updateIconStyle(mode: IconStyleMode) = context.settingsDataStore.edit { it[Keys.ICON_STYLE] = mode.name }
    suspend fun updateIconTint(argb: Long) = context.settingsDataStore.edit { it[Keys.ICON_TINT_ARGB] = argb.toString() }
    suspend fun updateIconScale(scale: Float) = context.settingsDataStore.edit { it[Keys.ICON_SCALE] = scale.coerceIn(0.82f, 1.16f) }
    suspend fun updateIconCorner(fraction: Float) = context.settingsDataStore.edit { it[Keys.ICON_CORNER] = fraction.coerceIn(0.16f, 0.36f) }
    suspend fun updateShowLabels(show: Boolean) = context.settingsDataStore.edit { it[Keys.SHOW_LABELS] = show }
    suspend fun updateGridColumns(cols: Int) = context.settingsDataStore.edit { it[Keys.GRID_COLUMNS] = cols.coerceIn(4, 5) }
    suspend fun updateDockStyle(style: DockStyle) = context.settingsDataStore.edit { it[Keys.DOCK_STYLE] = style.name }
    suspend fun updateMotionMode(mode: MotionMode) = context.settingsDataStore.edit { it[Keys.MOTION_MODE] = mode.name }
    suspend fun updateHideSensitive(hide: Boolean) = context.settingsDataStore.edit { it[Keys.HIDE_SENSITIVE] = hide }
    suspend fun updateLockClockColor(argb: Long) = context.settingsDataStore.edit { it[Keys.LOCK_CLOCK_COLOR] = argb.toString() }
    suspend fun dismissDefaultHomeBanner() = context.settingsDataStore.edit { it[Keys.SHOW_DEFAULT_BANNER] = false }
    suspend fun markInitialized() = context.settingsDataStore.edit { it[Keys.INITIALIZED] = true }
    suspend fun resetDefaults() = context.settingsDataStore.edit {
        it.clear()
    }
}
