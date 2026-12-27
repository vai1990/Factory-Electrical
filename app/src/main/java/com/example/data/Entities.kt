package com.example.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "users",
    indices = [Index(value = ["username"], unique = true)]
)
data class UserEntity(
    @PrimaryKey val id: String,
    val name: String,
    val username: String,
    val pin: String,
    val role: String,
    val department: String,
    val createdAt: Long,
    val lastActiveAt: Long
)

@Entity(
    tableName = "equipment",
    indices = [Index(value = ["assetCode"], unique = true)]
)
data class EquipmentEntity(
    @PrimaryKey val id: String,
    val assetCode: String,
    val name: String,
    val category: String,
    val serialNo: String,
    val previousLocation: String,
    val removedFrom: String,
    val currentLocation: String,
    val newInstalledLocation: String,
    val status: String,
    val photoPathsJson: String,
    val createdById: String,
    val createdByName: String,
    val createdByRole: String,
    val createdAt: Long,
    val updatedAt: Long
)

@Entity(
    tableName = "fault_reports",
    indices = [Index(value = ["equipmentId"]), Index(value = ["reportedAt"])]
)
data class FaultReportEntity(
    @PrimaryKey val id: String,
    val equipmentId: String,
    val assetCode: String,
    val itemName: String,
    val category: String,
    val serialNo: String,
    val removedFromLocation: String,
    val priority: String,
    val description: String,
    val sourceLang: String,
    val status: String,
    val reportedById: String,
    val reportedByName: String,
    val reportedByRole: String,
    val reportedAt: Long,
    val isReadByElectrician: Boolean,
    val vendorName: String,
    val workToBeDone: String,
    val sentDate: String,
    val expectedReturnDate: String,
    val actualReturnDate: String,
    val repairCost: String,
    val reinstalledLocation: String,
    val electricianNotes: String,
    val electricianUpdatedByName: String,
    val faultPhotoPathsJson: String,
    val repairPhotoPathsJson: String,
    val updatedAt: Long
)

@Entity(
    tableName = "history_events",
    indices = [Index(value = ["equipmentId"]), Index(value = ["timestamp"]), Index(value = ["actorId"])]
)
data class HistoryEventEntity(
    @PrimaryKey val id: String,
    val equipmentId: String,
    val assetCode: String,
    val faultId: String?,
    val eventType: String,
    val title: String,
    val notes: String,
    val fromLocation: String,
    val toLocation: String,
    val actorId: String,
    val actorName: String,
    val actorRole: String,
    val photoPathsJson: String,
    val sourceLang: String,
    val timestamp: Long
)

@Entity(tableName = "translation_cache")
data class TranslationCacheEntity(
    @PrimaryKey val cacheKey: String,
    val targetLang: String,
    val sourceText: String,
    val translatedText: String,
    val updatedAt: Long
)
