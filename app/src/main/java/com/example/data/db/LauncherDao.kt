package com.example.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface LauncherDao {
    @Query("SELECT * FROM home_slots ORDER BY isDock ASC, page ASC, position ASC")
    fun observeHomeSlots(): Flow<List<HomeSlotEntity>>

    @Query("SELECT * FROM home_slots ORDER BY isDock ASC, page ASC, position ASC")
    suspend fun getHomeSlotsOnce(): List<HomeSlotEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSlots(slots: List<HomeSlotEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSlot(slot: HomeSlotEntity)

    @Query("DELETE FROM home_slots WHERE id = :id")
    suspend fun deleteSlotById(id: String)

    @Query("DELETE FROM home_slots WHERE packageName = :packageName")
    suspend fun deleteSlotsByPackage(packageName: String)

    @Query("DELETE FROM home_slots")
    suspend fun clearAllSlots()

    // Folders
    @Query("SELECT * FROM folders ORDER BY createdAt ASC")
    fun observeFolders(): Flow<List<FolderEntity>>

    @Query("SELECT * FROM folder_items ORDER BY folderId ASC, orderIndex ASC")
    fun observeFolderItems(): Flow<List<FolderItemEntity>>

    @Query("SELECT * FROM folder_items WHERE folderId = :folderId ORDER BY orderIndex ASC")
    suspend fun getFolderItemsOnce(folderId: String): List<FolderItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFolder(folder: FolderEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFolderItems(items: List<FolderItemEntity>)

    @Query("UPDATE folders SET name = :name WHERE id = :folderId")
    suspend fun renameFolder(folderId: String, name: String)

    @Query("DELETE FROM folder_items WHERE folderId = :folderId AND packageName = :packageName")
    suspend fun removeAppFromFolder(folderId: String, packageName: String)

    @Query("DELETE FROM folder_items WHERE packageName = :packageName")
    suspend fun removePackageFromAllFolders(packageName: String)

    @Query("DELETE FROM folder_items WHERE folderId = :folderId")
    suspend fun deleteFolderItems(folderId: String)

    @Query("DELETE FROM folders WHERE id = :folderId")
    suspend fun deleteFolder(folderId: String)

    @Query("DELETE FROM folders")
    suspend fun clearAllFolders()

    @Query("DELETE FROM folder_items")
    suspend fun clearAllFolderItems()

    // Custom Icons
    @Query("SELECT * FROM custom_icons")
    fun observeCustomIcons(): Flow<List<CustomIconEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCustomIcon(customIcon: CustomIconEntity)

    @Query("DELETE FROM custom_icons WHERE packageName = :packageName")
    suspend fun deleteCustomIcon(packageName: String)

    @Query("DELETE FROM custom_icons")
    suspend fun clearAllCustomIcons()

    // Recent Apps
    @Query("SELECT * FROM recent_apps ORDER BY lastUsedMillis DESC LIMIT 16")
    fun observeRecentApps(): Flow<List<RecentAppEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRecentApp(entry: RecentAppEntity)

    @Query("DELETE FROM recent_apps WHERE packageName = :packageName")
    suspend fun deleteRecentApp(packageName: String)

    @Query("DELETE FROM recent_apps")
    suspend fun clearRecentApps()

    @Transaction
    suspend fun resetAllLayoutData() {
        clearAllSlots()
        clearAllFolderItems()
        clearAllFolders()
        clearAllCustomIcons()
        clearRecentApps()
    }
}
