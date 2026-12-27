package com.example.data.repository

import com.example.data.db.CustomIconEntity
import com.example.data.db.FolderEntity
import com.example.data.db.FolderItemEntity
import com.example.data.db.HomeSlotEntity
import com.example.data.db.LauncherDao
import com.example.data.db.RecentAppEntity
import com.example.data.model.BuiltInWidgetKind
import com.example.data.model.CuratedIconKey
import com.example.data.model.CustomIconConfig
import com.example.data.model.FolderData
import com.example.data.model.HomeGridItem
import com.example.data.model.HomeSlotType
import com.example.data.model.InstalledApp
import com.example.data.prefs.SettingsPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import java.util.UUID

class LauncherRepository(
    private val dao: LauncherDao,
    private val prefs: SettingsPreferences,
) {
    val homeSlots: Flow<List<HomeGridItem>> = dao.observeHomeSlots().map { list ->
        list.map { it.toDomain() }
    }

    val customIcons: Flow<Map<String, CustomIconConfig>> = dao.observeCustomIcons().map { list ->
        list.associate { entity ->
            entity.packageName to CustomIconConfig(
                packageName = entity.packageName,
                customLabel = entity.customLabel,
                iconKey = runCatching { CuratedIconKey.valueOf(entity.curatedIconKey) }.getOrDefault(CuratedIconKey.AUTO),
            )
        }
    }

    val recentPackages: Flow<List<Pair<String, Long>>> = dao.observeRecentApps().map { list ->
        list.map { it.packageName to it.lastUsedMillis }
    }

    fun observeFolders(installedAppsFlow: Flow<List<InstalledApp>>): Flow<Map<String, FolderData>> {
        return combine(
            dao.observeFolders(),
            dao.observeFolderItems(),
            installedAppsFlow,
        ) { folders, items, apps ->
            val appByPkg = apps.associateBy { it.packageName }
            val itemsByFolder = items.groupBy { it.folderId }
            folders.associate { folder ->
                val folderApps = itemsByFolder[folder.id].orEmpty()
                    .sortedBy { it.orderIndex }
                    .mapNotNull { appByPkg[it.packageName] }
                folder.id to FolderData(
                    id = folder.id,
                    name = folder.name,
                    apps = folderApps,
                )
            }
        }
    }

    suspend fun seedInitialLayoutIfNeeded(apps: List<InstalledApp>, forceReset: Boolean = false) {
        val existing = dao.getHomeSlotsOnce()
        if (!forceReset && existing.isNotEmpty()) {
            prefs.markInitialized()
            return
        }
        if (forceReset) {
            dao.resetAllLayoutData()
        }

        val slots = mutableListOf<HomeSlotEntity>()

        // Preferred dock apps (real installed apps matching Phone, Messages, Browser, Camera/Music)
        val dockPriorities = listOf(
            CuratedIconKey.PHONE,
            CuratedIconKey.MESSAGES,
            CuratedIconKey.BROWSER,
            CuratedIconKey.CAMERA,
        )
        val chosenDock = mutableListOf<InstalledApp>()
        for (target in dockPriorities) {
            val match = apps.firstOrNull { it.suggestedCuratedIcon == target && it !in chosenDock }
            if (match != null) chosenDock.add(match)
        }
        for (fallback in apps) {
            if (chosenDock.size >= 4) break
            if (fallback !in chosenDock) chosenDock.add(fallback)
        }
        chosenDock.forEachIndexed { idx, app ->
            slots.add(
                HomeSlotEntity(
                    id = "dock_${idx}_${app.packageName}",
                    slotType = HomeSlotType.APP.name,
                    page = 0,
                    position = idx,
                    isDock = true,
                    packageName = app.packageName,
                    activityName = app.activityName,
                ),
            )
        }

        // Page 0: Featured built-in widgets at top (Clock & Battery)
        slots.add(
            HomeSlotEntity(
                id = "widget_clock_0",
                slotType = HomeSlotType.BUILTIN_WIDGET.name,
                page = 0,
                position = 0,
                widgetKind = BuiltInWidgetKind.CLOCK_DATE.name,
                spanX = 2,
                spanY = 2,
            ),
        )
        slots.add(
            HomeSlotEntity(
                id = "widget_battery_0",
                slotType = HomeSlotType.BUILTIN_WIDGET.name,
                page = 0,
                position = 1,
                widgetKind = BuiltInWidgetKind.BATTERY_RINGS.name,
                spanX = 2,
                spanY = 2,
            ),
        )

        // Prioritize flagship-style apps on Page 0
        val remaining = apps.filter { it !in chosenDock }.toMutableList()
        val page0Preferred = listOf(
            CuratedIconKey.PHOTOS,
            CuratedIconKey.CALENDAR,
            CuratedIconKey.CLOCK,
            CuratedIconKey.WEATHER,
            CuratedIconKey.MAPS,
            CuratedIconKey.MUSIC,
            CuratedIconKey.FILES,
            CuratedIconKey.CALCULATOR,
            CuratedIconKey.NOTES,
            CuratedIconKey.SETTINGS,
            CuratedIconKey.CONTACTS,
        )
        val ordered = mutableListOf<InstalledApp>()
        for (key in page0Preferred) {
            val match = remaining.firstOrNull { it.suggestedCuratedIcon == key }
            if (match != null) {
                ordered.add(match)
                remaining.remove(match)
            }
        }
        ordered.addAll(remaining)

        val page0Capacity = 12
        val perNextPage = 20

        ordered.take(page0Capacity).forEachIndexed { idx, app ->
            slots.add(
                HomeSlotEntity(
                    id = "app_p0_${idx}_${app.packageName}",
                    slotType = HomeSlotType.APP.name,
                    page = 0,
                    position = idx + 2,
                    packageName = app.packageName,
                    activityName = app.activityName,
                ),
            )
        }

        // If plenty of apps remain, group a few extras neatly on page 1
        val afterPage0 = ordered.drop(page0Capacity)
        afterPage0.forEachIndexed { idx, app ->
            val page = 1 + (idx / perNextPage)
            val pos = idx % perNextPage
            slots.add(
                HomeSlotEntity(
                    id = "app_p${page}_${pos}_${app.packageName}",
                    slotType = HomeSlotType.APP.name,
                    page = page,
                    position = pos,
                    packageName = app.packageName,
                    activityName = app.activityName,
                ),
            )
        }

        dao.upsertSlots(slots)
        prefs.markInitialized()
    }

    suspend fun removeUninstalledPackages(validPackages: Set<String>) {
        if (validPackages.isEmpty()) return
        val slots = dao.getHomeSlotsOnce()
        for (slot in slots) {
            if (slot.slotType == HomeSlotType.APP.name && slot.packageName != null && slot.packageName !in validPackages) {
                dao.deleteSlotById(slot.id)
            }
        }
    }

    suspend fun recordAppLaunch(packageName: String) {
        dao.upsertRecentApp(RecentAppEntity(packageName, System.currentTimeMillis()))
    }

    suspend fun removeRecentApp(packageName: String) {
        dao.deleteRecentApp(packageName)
    }

    suspend fun removeHomeSlot(slotId: String) {
        dao.deleteSlotById(slotId)
    }

    suspend fun addAppToDock(app: InstalledApp) {
        val current = dao.getHomeSlotsOnce().filter { it.isDock }
        if (current.any { it.packageName == app.packageName }) return
        val nextPos = current.size.coerceAtMost(4)
        if (current.size >= 5) return
        dao.upsertSlot(
            HomeSlotEntity(
                id = "dock_${UUID.randomUUID()}",
                slotType = HomeSlotType.APP.name,
                page = 0,
                position = nextPos,
                isDock = true,
                packageName = app.packageName,
                activityName = app.activityName,
            ),
        )
    }

    suspend fun removeAppFromDock(packageName: String) {
        val dockSlots = dao.getHomeSlotsOnce().filter { it.isDock && it.packageName == packageName }
        dockSlots.forEach { dao.deleteSlotById(it.id) }
    }

    suspend fun addAppToHome(app: InstalledApp, targetPage: Int = 0) {
        val existing = dao.getHomeSlotsOnce().filter { !it.isDock && it.page == targetPage }
        val nextPos = (existing.maxOfOrNull { it.position } ?: -1) + 1
        dao.upsertSlot(
            HomeSlotEntity(
                id = "app_${UUID.randomUUID()}",
                slotType = HomeSlotType.APP.name,
                page = targetPage,
                position = nextPos,
                isDock = false,
                packageName = app.packageName,
                activityName = app.activityName,
            ),
        )
    }

    suspend fun swapOrReorderSlots(sourceId: String, targetId: String) {
        val all = dao.getHomeSlotsOnce()
        val src = all.firstOrNull { it.id == sourceId } ?: return
        val dst = all.firstOrNull { it.id == targetId } ?: return
        if (src.isDock != dst.isDock && src.page == dst.page) {
            dao.upsertSlots(
                listOf(
                    src.copy(position = dst.position, page = dst.page, isDock = dst.isDock),
                    dst.copy(position = src.position, page = src.page, isDock = src.isDock),
                ),
            )
            return
        }
        dao.upsertSlots(
            listOf(
                src.copy(position = dst.position, page = dst.page, isDock = dst.isDock),
                dst.copy(position = src.position, page = src.page, isDock = src.isDock),
            ),
        )
    }

    suspend fun moveSlotStep(slotId: String, delta: Int) {
        val all = dao.getHomeSlotsOnce()
        val src = all.firstOrNull { it.id == slotId } ?: return
        val siblings = all.filter { it.isDock == src.isDock && it.page == src.page }
            .sortedBy { it.position }
        val idx = siblings.indexOfFirst { it.id == slotId }
        val targetIdx = idx + delta
        if (idx < 0 || targetIdx !in siblings.indices) return
        swapOrReorderSlots(slotId, siblings[targetIdx].id)
    }

    suspend fun moveSlotToPage(slotId: String, targetPage: Int) {
        if (targetPage < 0) return
        val all = dao.getHomeSlotsOnce()
        val src = all.firstOrNull { it.id == slotId } ?: return
        val maxPos = all.filter { !it.isDock && it.page == targetPage }.maxOfOrNull { it.position } ?: -1
        dao.upsertSlot(src.copy(page = targetPage, isDock = false, position = maxPos + 1))
    }

    suspend fun createFolderFromTwoSlots(sourceSlotId: String, targetSlotId: String, defaultName: String) {
        val all = dao.getHomeSlotsOnce()
        val src = all.firstOrNull { it.id == sourceSlotId } ?: return
        val dst = all.firstOrNull { it.id == targetSlotId } ?: return
        if (src.id == dst.id || src.slotType != HomeSlotType.APP.name) return

        // If dropping onto an existing folder, append to it
        if (dst.slotType == HomeSlotType.FOLDER.name && dst.folderId != null && src.packageName != null) {
            val items = dao.getFolderItemsOnce(dst.folderId)
            if (items.none { it.packageName == src.packageName }) {
                dao.upsertFolderItems(
                    listOf(
                        FolderItemEntity(
                            folderId = dst.folderId,
                            packageName = src.packageName,
                            activityName = src.activityName.orEmpty(),
                            orderIndex = items.size,
                        ),
                    ),
                )
            }
            dao.deleteSlotById(src.id)
            return
        }

        if (dst.slotType != HomeSlotType.APP.name || src.packageName == null || dst.packageName == null) return

        val folderId = "folder_${UUID.randomUUID()}"
        dao.upsertFolder(FolderEntity(id = folderId, name = defaultName))
        dao.upsertFolderItems(
            listOf(
                FolderItemEntity(folderId, dst.packageName, dst.activityName.orEmpty(), 0),
                FolderItemEntity(folderId, src.packageName, src.activityName.orEmpty(), 1),
            ),
        )
        dao.upsertSlot(
            HomeSlotEntity(
                id = "slot_$folderId",
                slotType = HomeSlotType.FOLDER.name,
                page = dst.page,
                position = dst.position,
                isDock = dst.isDock,
                folderId = folderId,
            ),
        )
        dao.deleteSlotById(src.id)
        dao.deleteSlotById(dst.id)
    }

    suspend fun createSingleFolderFromSlot(slotId: String, name: String) {
        val src = dao.getHomeSlotsOnce().firstOrNull { it.id == slotId } ?: return
        if (src.slotType != HomeSlotType.APP.name || src.packageName == null) return
        val folderId = "folder_${UUID.randomUUID()}"
        dao.upsertFolder(FolderEntity(id = folderId, name = name))
        dao.upsertFolderItems(
            listOf(
                FolderItemEntity(folderId, src.packageName, src.activityName.orEmpty(), 0),
            ),
        )
        dao.upsertSlot(
            HomeSlotEntity(
                id = "slot_$folderId",
                slotType = HomeSlotType.FOLDER.name,
                page = src.page,
                position = src.position,
                isDock = src.isDock,
                folderId = folderId,
            ),
        )
        dao.deleteSlotById(src.id)
    }

    suspend fun renameFolder(folderId: String, name: String) {
        dao.renameFolder(folderId, name.trim().ifEmpty { "Folder" })
    }

    suspend fun removeAppFromFolderToHome(folderId: String, packageName: String, activityName: String, page: Int) {
        dao.removeAppFromFolder(folderId, packageName)
        val remaining = dao.getFolderItemsOnce(folderId)
        val all = dao.getHomeSlotsOnce()
        val nextPos = (all.filter { !it.isDock && it.page == page }.maxOfOrNull { it.position } ?: -1) + 1
        dao.upsertSlot(
            HomeSlotEntity(
                id = "app_${UUID.randomUUID()}",
                slotType = HomeSlotType.APP.name,
                page = page,
                position = nextPos,
                packageName = packageName,
                activityName = activityName,
            ),
        )
        if (remaining.isEmpty()) {
            all.firstOrNull { it.folderId == folderId }?.let { dao.deleteSlotById(it.id) }
            dao.deleteFolder(folderId)
        }
    }

    suspend fun dissolveFolder(folderId: String) {
        val all = dao.getHomeSlotsOnce()
        val folderSlot = all.firstOrNull { it.folderId == folderId } ?: return
        val items = dao.getFolderItemsOnce(folderId)
        var nextPos = (all.filter { !it.isDock && it.page == folderSlot.page }.maxOfOrNull { it.position } ?: -1) + 1
        val newSlots = items.map { item ->
            HomeSlotEntity(
                id = "app_${UUID.randomUUID()}",
                slotType = HomeSlotType.APP.name,
                page = folderSlot.page,
                position = nextPos++,
                packageName = item.packageName,
                activityName = item.activityName,
            )
        }
        dao.upsertSlots(newSlots)
        dao.deleteSlotById(folderSlot.id)
        dao.deleteFolderItems(folderId)
        dao.deleteFolder(folderId)
    }

    suspend fun addBuiltInWidget(kind: BuiltInWidgetKind, page: Int) {
        val all = dao.getHomeSlotsOnce()
        val nextPos = (all.filter { !it.isDock && it.page == page }.maxOfOrNull { it.position } ?: -1) + 1
        dao.upsertSlot(
            HomeSlotEntity(
                id = "widget_${UUID.randomUUID()}",
                slotType = HomeSlotType.BUILTIN_WIDGET.name,
                page = page,
                position = nextPos,
                widgetKind = kind.name,
                spanX = kind.spanX,
                spanY = kind.spanY,
            ),
        )
    }

    suspend fun addAndroidWidget(appWidgetId: Int, spanX: Int, spanY: Int, page: Int) {
        val all = dao.getHomeSlotsOnce()
        val nextPos = (all.filter { !it.isDock && it.page == page }.maxOfOrNull { it.position } ?: -1) + 1
        dao.upsertSlot(
            HomeSlotEntity(
                id = "awidget_$appWidgetId",
                slotType = HomeSlotType.ANDROID_WIDGET.name,
                page = page,
                position = nextPos,
                appWidgetId = appWidgetId,
                spanX = spanX.coerceIn(1, 4),
                spanY = spanY.coerceIn(1, 3),
            ),
        )
    }

    suspend fun saveCustomIcon(packageName: String, customLabel: String?, iconKey: CuratedIconKey) {
        dao.upsertCustomIcon(
            CustomIconEntity(
                packageName = packageName,
                customLabel = customLabel?.trim()?.takeIf { it.isNotEmpty() },
                curatedIconKey = iconKey.name,
            ),
        )
    }

    suspend fun resetAll(apps: List<InstalledApp>) {
        prefs.resetDefaults()
        seedInitialLayoutIfNeeded(apps, forceReset = true)
    }

    private fun HomeSlotEntity.toDomain(): HomeGridItem = HomeGridItem(
        id = id,
        type = runCatching { HomeSlotType.valueOf(slotType) }.getOrDefault(HomeSlotType.APP),
        page = page,
        position = position,
        isDock = isDock,
        packageName = packageName,
        activityName = activityName,
        folderId = folderId,
        widgetKind = widgetKind?.let { runCatching { BuiltInWidgetKind.valueOf(it) }.getOrNull() },
        appWidgetId = appWidgetId,
        spanX = spanX,
        spanY = spanY,
    )
}
