package com.example

import android.content.Context
import com.example.data.db.LauncherDatabase
import com.example.data.prefs.SettingsPreferences
import com.example.data.repository.LauncherRepository
import com.example.system.AppDiscoveryManager
import com.example.system.ControlCenterManager

class AppContainer(context: Context) {
    val database: LauncherDatabase = LauncherDatabase.getInstance(context)
    val settingsPreferences: SettingsPreferences = SettingsPreferences(context)
    val appDiscoveryManager: AppDiscoveryManager = AppDiscoveryManager(context)
    val controlCenterManager: ControlCenterManager = ControlCenterManager(context)
    val launcherRepository: LauncherRepository = LauncherRepository(
        dao = database.launcherDao(),
        prefs = settingsPreferences,
    )
}
