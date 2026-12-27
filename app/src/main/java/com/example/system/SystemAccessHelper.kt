package com.example.system

import android.app.ActivityManager
import android.app.AlarmManager
import android.app.AppOpsManager
import android.app.role.RoleManager
import android.app.usage.UsageStatsManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.display.DisplayManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.Process
import android.os.StatFs
import android.provider.Settings
import android.view.Display
import com.example.data.model.DeviceDiagnostics
import com.example.data.model.PermissionStatus
import java.io.BufferedReader
import java.io.InputStreamReader

object SystemAccessHelper {

    fun isDefaultHome(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = context.getSystemService(RoleManager::class.java)
            roleManager?.isRoleHeld(RoleManager.ROLE_HOME) == true
        } else {
            val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
            val info = context.packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
            info?.activityInfo?.packageName == context.packageName
        }
    }

    fun hasNotificationAccess(context: Context): Boolean {
        val enabledListeners = Settings.Secure.getString(
            context.contentResolver,
            "enabled_notification_listeners",
        ).orEmpty()
        val cn = ComponentName(context, OsNotificationListenerService::class.java).flattenToString()
        return enabledListeners.contains(cn) || enabledListeners.contains(context.packageName)
    }

    fun canWriteSettings(context: Context): Boolean = Settings.System.canWrite(context)

    fun hasUsageAccess(context: Context): Boolean {
        val appOps = context.getSystemService(AppOpsManager::class.java) ?: return false
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
        } else {
            @Suppress("DEPRECATION")
            appOps.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun getPermissionStatus(context: Context): PermissionStatus = PermissionStatus(
        isDefaultHome = isDefaultHome(context),
        hasNotificationAccess = hasNotificationAccess(context),
        canWriteSettings = canWriteSettings(context),
        hasUsageAccess = hasUsageAccess(context),
    )

    fun buildDefaultHomeIntent(context: Context): Intent {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = context.getSystemService(RoleManager::class.java)
            if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_HOME) && !roleManager.isRoleHeld(RoleManager.ROLE_HOME)) {
                return roleManager.createRequestRoleIntent(RoleManager.ROLE_HOME)
            }
        }
        return Intent(Settings.ACTION_HOME_SETTINGS)
    }

    fun openHomeSettings(context: Context) {
        safeStart(context, Intent(Settings.ACTION_HOME_SETTINGS), Intent(Settings.ACTION_SETTINGS))
    }

    fun openNotificationAccessSettings(context: Context) {
        safeStart(context, Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS), Intent(Settings.ACTION_SETTINGS))
    }

    fun openWriteSettings(context: Context) {
        val intent = Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS).apply {
            data = Uri.parse("package:${context.packageName}")
        }
        safeStart(context, intent, Intent(Settings.ACTION_SETTINGS))
    }

    fun openUsageAccessSettings(context: Context) {
        safeStart(context, Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS), Intent(Settings.ACTION_SETTINGS))
    }

    fun openAppSettings(context: Context) {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", context.packageName, null)
        }
        safeStart(context, intent, Intent(Settings.ACTION_SETTINGS))
    }

    fun openBatterySettings(context: Context) {
        safeStart(
            context,
            Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS),
            Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS),
        )
    }

    fun getNextAlarmTimeMillis(context: Context): Long? {
        return runCatching {
            val alarmManager = context.getSystemService(AlarmManager::class.java)
            alarmManager?.nextAlarmClock?.triggerTime
        }.getOrNull()
    }

    fun queryRecentSystemPackages(context: Context): List<Pair<String, Long>> {
        if (!hasUsageAccess(context)) return emptyList()
        return runCatching {
            val usm = context.getSystemService(UsageStatsManager::class.java) ?: return emptyList()
            val end = System.currentTimeMillis()
            val start = end - 1000L * 60 * 60 * 24 * 3 // last 3 days
            usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, start, end)
                .orEmpty()
                .filter { it.packageName != context.packageName && it.lastTimeUsed > 0L }
                .groupBy { it.packageName }
                .mapValues { (_, list) -> list.maxOf { it.lastTimeUsed } }
                .entries
                .sortedByDescending { it.value }
                .take(14)
                .map { it.key to it.value }
        }.getOrDefault(emptyList())
    }

    fun getDeviceDiagnostics(context: Context, installedAppCount: Int): DeviceDiagnostics {
        val displayManager = context.getSystemService(DisplayManager::class.java)
        val refreshRate = displayManager?.getDisplay(Display.DEFAULT_DISPLAY)?.refreshRate?.toInt() ?: 60

        val statFs = runCatching { StatFs(Environment.getDataDirectory().path) }.getOrNull()
        val totalStorage = statFs?.let { (it.totalBytes / (1024f * 1024f * 1024f)) } ?: 256f
        val availStorage = statFs?.let { (it.availableBytes / (1024f * 1024f * 1024f)) } ?: 128f

        val activityManager = context.getSystemService(ActivityManager::class.java)
        val memInfo = ActivityManager.MemoryInfo()
        activityManager?.getMemoryInfo(memInfo)
        val totalRam = memInfo.totalMem / (1024f * 1024f * 1024f)
        val availRam = memInfo.availMem / (1024f * 1024f * 1024f)

        val emui = readSystemProperty("ro.build.version.emui").ifBlank {
            if (Build.MANUFACTURER.equals("huawei", ignoreCase = true)) "EMUI (Detected)" else "Standard Android"
        }

        return DeviceDiagnostics(
            manufacturer = Build.MANUFACTURER.replaceFirstChar { it.uppercase() },
            model = Build.MODEL,
            androidVersion = Build.VERSION.RELEASE ?: "15",
            sdkInt = Build.VERSION.SDK_INT,
            emuiVersion = emui,
            refreshRateHz = refreshRate,
            totalStorageGb = totalStorage,
            usedStorageGb = (totalStorage - availStorage).coerceAtLeast(0f),
            totalRamGb = totalRam,
            usedRamGb = (totalRam - availRam).coerceAtLeast(0f),
            installedAppCount = installedAppCount,
        )
    }

    private fun readSystemProperty(key: String): String {
        return runCatching {
            val process = Runtime.getRuntime().exec(arrayOf("getprop", key))
            BufferedReader(InputStreamReader(process.inputStream)).use { it.readLine().orEmpty().trim() }
        }.getOrDefault("")
    }

    private fun safeStart(context: Context, primary: Intent, fallback: Intent? = null) {
        try {
            primary.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(primary)
        } catch (_: Exception) {
            fallback?.let {
                runCatching {
                    it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(it)
                }
            }
        }
    }
}
