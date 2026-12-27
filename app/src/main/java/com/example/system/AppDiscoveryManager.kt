package com.example.system

import android.content.ActivityNotFoundException
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ApplicationInfo
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Process
import android.provider.Settings
import com.example.data.model.AppCategory
import com.example.data.model.AppShortcutItem
import com.example.data.model.CuratedIconKey
import com.example.data.model.InstalledApp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

class AppDiscoveryManager(private val context: Context) {

    private val packageManager: PackageManager = context.packageManager
    private val launcherApps: LauncherApps? = context.getSystemService(LauncherApps::class.java)

    private val _installedApps = MutableStateFlow<List<InstalledApp>>(emptyList())
    val installedApps: StateFlow<List<InstalledApp>> = _installedApps.asStateFlow()

    private var receiverRegistered = false

    private val packageReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            // Trigger async refresh via callback hook
            onPackagesChangedListener?.invoke()
        }
    }

    var onPackagesChangedListener: (() -> Unit)? = null

    fun startWatchingPackages() {
        if (receiverRegistered) return
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addAction(Intent.ACTION_PACKAGE_REPLACED)
            addDataScheme("package")
        }
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.registerReceiver(packageReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
            } else {
                @Suppress("UnspecifiedRegisterReceiverFlag")
                context.registerReceiver(packageReceiver, filter)
            }
            receiverRegistered = true
        }
    }

    fun stopWatchingPackages() {
        if (!receiverRegistered) return
        runCatching { context.unregisterReceiver(packageReceiver) }
        receiverRegistered = false
    }

    suspend fun refreshInstalledApps(): List<InstalledApp> = withContext(Dispatchers.IO) {
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolveInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packageManager.queryIntentActivities(
                intent,
                PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_ALL.toLong()),
            )
        } else {
            @Suppress("DEPRECATION")
            packageManager.queryIntentActivities(intent, 0)
        }

        val myPkg = context.packageName
        val apps = resolveInfos
            .filter { it.activityInfo.packageName != myPkg }
            .distinctBy { it.activityInfo.packageName }
            .map { info ->
                val pkg = info.activityInfo.packageName
                val actName = info.activityInfo.name
                val label = runCatching { info.loadLabel(packageManager).toString() }.getOrDefault(pkg)
                val icon = runCatching { info.loadIcon(packageManager) }.getOrNull()
                val appInfo = info.activityInfo.applicationInfo
                val isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
                val category = classifyApp(pkg, label, appInfo)
                val suggested = detectCuratedIcon(pkg, label)
                InstalledApp(
                    packageName = pkg,
                    activityName = actName,
                    label = label,
                    icon = icon,
                    category = category,
                    suggestedCuratedIcon = suggested,
                    isSystemApp = isSystem,
                )
            }
            .sortedBy { it.label.lowercase() }

        _installedApps.value = apps
        apps
    }

    fun launchApp(packageName: String, activityName: String? = null): Boolean {
        return try {
            val component = if (!activityName.isNullOrBlank()) {
                ComponentName(packageName, activityName)
            } else {
                null
            }
            if (component != null && launcherApps != null) {
                launcherApps.startMainActivity(component, Process.myUserHandle(), null, null)
                true
            } else {
                val launchIntent = packageManager.getLaunchIntentForPackage(packageName)
                    ?: return false
                launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
                context.startActivity(launchIntent)
                true
            }
        } catch (_: SecurityException) {
            launchByPackageFallback(packageName)
        } catch (_: ActivityNotFoundException) {
            false
        } catch (_: Exception) {
            launchByPackageFallback(packageName)
        }
    }

    private fun launchByPackageFallback(packageName: String): Boolean {
        return runCatching {
            val launchIntent = packageManager.getLaunchIntentForPackage(packageName) ?: return false
            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
            context.startActivity(launchIntent)
            true
        }.getOrDefault(false)
    }

    fun getAppShortcuts(packageName: String): List<AppShortcutItem> {
        val appsService = launcherApps ?: return emptyList()
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N_MR1) return emptyList()
        return runCatching {
            if (!appsService.hasShortcutHostPermission()) return emptyList()
            val query = LauncherApps.ShortcutQuery().apply {
                setPackage(packageName)
                setQueryFlags(
                    LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or
                        LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST or
                        LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED,
                )
            }
            val list = appsService.getShortcuts(query, Process.myUserHandle()).orEmpty()
            list.take(4).map { sc ->
                AppShortcutItem(
                    id = sc.id,
                    packageName = sc.`package`,
                    shortLabel = sc.shortLabel?.toString().orEmpty().ifBlank { sc.id },
                    longLabel = sc.longLabel?.toString().orEmpty().ifBlank { sc.shortLabel?.toString().orEmpty() },
                )
            }
        }.getOrDefault(emptyList())
    }

    fun launchShortcut(shortcut: AppShortcutItem): Boolean {
        val appsService = launcherApps ?: return false
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N_MR1) return false
        return runCatching {
            appsService.startShortcut(shortcut.packageName, shortcut.id, null, null, Process.myUserHandle())
            true
        }.getOrDefault(false)
    }

    fun openAppInfo(packageName: String) {
        runCatching {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", packageName, null)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    fun requestUninstall(packageName: String) {
        runCatching {
            val intent = Intent(Intent.ACTION_DELETE).apply {
                data = Uri.fromParts("package", packageName, null)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    fun findPackageForIntent(intent: Intent): String? {
        return runCatching {
            val info = packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
            info?.activityInfo?.packageName
        }.getOrNull()
    }

    fun getAppLabel(packageName: String): String {
        return _installedApps.value.firstOrNull { it.packageName == packageName }?.label
            ?: runCatching {
                val ai = packageManager.getApplicationInfo(packageName, 0)
                packageManager.getApplicationLabel(ai).toString()
            }.getOrDefault(packageName)
    }

    private fun detectCuratedIcon(pkg: String, label: String): CuratedIconKey {
        val p = pkg.lowercase()
        val l = label.lowercase()
        return when {
            p.contains("dialer") || p.contains("telecom") || p.contains("incallui") || l == "phone" || l == "الهاتف" -> CuratedIconKey.PHONE
            p.contains("mms") || p.contains("messaging") || p.contains("message") || l == "messages" || l == "الرسائل" -> CuratedIconKey.MESSAGES
            p.contains("camera") || l == "camera" || l == "الكاميرا" -> CuratedIconKey.CAMERA
            p.contains("gallery") || p.contains("photos") || l == "photos" || l == "gallery" || l == "المعرض" || l == "الصور" -> CuratedIconKey.PHOTOS
            p.contains("settings") || l == "settings" || l == "الإعدادات" -> CuratedIconKey.SETTINGS
            p.contains("deskclock") || p.contains("clock") || l == "clock" || l == "الساعة" -> CuratedIconKey.CLOCK
            p.contains("calendar") || l == "calendar" || l == "التقويم" -> CuratedIconKey.CALENDAR
            p.contains("weather") || l == "weather" || l == "الطقس" -> CuratedIconKey.WEATHER
            p.contains("maps") || p.contains("petalmaps") || l == "maps" || l == "الخرائط" -> CuratedIconKey.MAPS
            p.contains("music") || p.contains("mediacenter") || l == "music" || l == "الموسيقى" -> CuratedIconKey.MUSIC
            p.contains("filemanager") || p.contains("documentsui") || p.contains("hidisk") || l == "files" || l == "الملفات" -> CuratedIconKey.FILES
            p.contains("calculator") || l == "calculator" || l == "الحاسبة" -> CuratedIconKey.CALCULATOR
            p.contains("browser") || p.contains("chrome") || l == "browser" || l == "المتصفح" -> CuratedIconKey.BROWSER
            p.contains("notepad") || p.contains("notes") || l == "notes" || l == "الملاحظات" -> CuratedIconKey.NOTES
            p.contains("contacts") || l == "contacts" || l == "جهات الاتصال" -> CuratedIconKey.CONTACTS
            else -> CuratedIconKey.AUTO
        }
    }

    private fun classifyApp(pkg: String, label: String, info: ApplicationInfo): AppCategory {
        val p = pkg.lowercase()
        val l = label.lowercase()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            when (info.category) {
                ApplicationInfo.CATEGORY_GAME -> return AppCategory.GAMES
                ApplicationInfo.CATEGORY_SOCIAL -> return AppCategory.COMMUNICATION
                ApplicationInfo.CATEGORY_AUDIO, ApplicationInfo.CATEGORY_VIDEO, ApplicationInfo.CATEGORY_IMAGE -> return AppCategory.MEDIA
                ApplicationInfo.CATEGORY_PRODUCTIVITY -> return AppCategory.PRODUCTIVITY
                ApplicationInfo.CATEGORY_MAPS -> return AppCategory.UTILITIES
            }
        }
        return when {
            p.containsAny("whatsapp", "telegram", "mms", "dialer", "telecom", "message", "mail", "chat", "signal", "viber", "instagram", "twitter", "facebook", "tiktok", "snapchat", "contacts") ||
                l.containsAny("phone", "messages", "mail", "chat", "الهاتف", "الرسائل") -> AppCategory.COMMUNICATION
            p.containsAny("camera", "gallery", "photo", "music", "video", "youtube", "spotify", "netflix", "audio", "media", "sound") -> AppCategory.MEDIA
            p.containsAny("calendar", "note", "office", "docs", "drive", "pdf", "sheets", "task", "todo", "notion", "outlook") -> AppCategory.PRODUCTIVITY
            p.containsAny("game", "play", "pubg", "roblox", "minecraft", "chess") -> AppCategory.GAMES
            p.containsAny("calc", "clock", "weather", "map", "compass", "file", "browser", "chrome", "translate", "scanner", "torch", "recorder") -> AppCategory.UTILITIES
            else -> AppCategory.SYSTEM
        }
    }

    private fun String.containsAny(vararg tokens: String): Boolean = tokens.any { this.contains(it) }
}
