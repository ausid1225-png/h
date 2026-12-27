package com.example.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "home_slots")
data class HomeSlotEntity(
    @PrimaryKey val id: String,
    val slotType: String, // APP, FOLDER, BUILTIN_WIDGET, ANDROID_WIDGET
    val page: Int,
    val position: Int,
    val isDock: Boolean = false,
    val packageName: String? = null,
    val activityName: String? = null,
    val folderId: String? = null,
    val widgetKind: String? = null,
    val appWidgetId: Int? = null,
    val spanX: Int = 1,
    val spanY: Int = 1,
)

@Entity(tableName = "folders")
data class FolderEntity(
    @PrimaryKey val id: String,
    val name: String,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "folder_items", primaryKeys = ["folderId", "packageName"])
data class FolderItemEntity(
    val folderId: String,
    val packageName: String,
    val activityName: String,
    val orderIndex: Int,
)

@Entity(tableName = "custom_icons")
data class CustomIconEntity(
    @PrimaryKey val packageName: String,
    val customLabel: String? = null,
    val curatedIconKey: String = "AUTO",
)

@Entity(tableName = "recent_apps")
data class RecentAppEntity(
    @PrimaryKey val packageName: String,
    val lastUsedMillis: Long,
)
