package com.example.model

enum class UserRole(val code: String) {
    ELECTRICIAN("ELECTRICIAN"),
    COLLEAGUE("COLLEAGUE");

    companion object {
        fun fromCode(code: String?): UserRole =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: COLLEAGUE
    }
}

enum class AppLanguage(val code: String, val nativeLabel: String, val shortLabel: String, val aiName: String) {
    EN("en", "English", "EN", "English"),
    MR("mr", "मराठी", "मरा", "Marathi"),
    HI("hi", "हिंदी", "हिं", "Hindi");

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: EN
    }
}

enum class EquipmentCategory(val code: String) {
    MOTOR("MOTOR"),
    VFD("VFD"),
    CONTACTOR("CONTACTOR"),
    SENSOR("SENSOR"),
    PANEL("PANEL"),
    OTHER("OTHER");

    companion object {
        fun fromCode(code: String?): EquipmentCategory =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: OTHER
    }
}

enum class FaultPriority(val code: String) {
    URGENT("URGENT"),
    NORMAL("NORMAL");

    companion object {
        fun fromCode(code: String?): FaultPriority =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: NORMAL
    }
}

enum class EquipmentStatus(val code: String) {
    OPERATIONAL("OPERATIONAL"),
    REPORTED("REPORTED"),
    IN_STORE("IN_STORE"),
    SENT_FOR_REPAIR("SENT_FOR_REPAIR"),
    RETURNED_READY("RETURNED_READY"),
    REINSTALLED("REINSTALLED"),
    SCRAPPED("SCRAPPED");

    companion object {
        val workflowSteps = listOf(
            REPORTED,
            IN_STORE,
            SENT_FOR_REPAIR,
            RETURNED_READY,
            REINSTALLED,
            SCRAPPED
        )

        fun fromCode(code: String?): EquipmentStatus =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: REPORTED
    }
}

enum class HistoryEventType(val code: String) {
    ITEM_CREATED("ITEM_CREATED"),
    FAULT_REPORTED("FAULT_REPORTED"),
    STATUS_CHANGED("STATUS_CHANGED"),
    REPAIR_UPDATED("REPAIR_UPDATED"),
    LOCATION_MOVED("LOCATION_MOVED"),
    INSTALLED("INSTALLED"),
    REMOVED("REMOVED"),
    PHOTOS_ADDED("PHOTOS_ADDED");

    companion object {
        fun fromCode(code: String?): HistoryEventType =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: REPAIR_UPDATED
    }
}

enum class LocationActionType {
    MOVE,
    INSTALL,
    REMOVE
}

enum class MainTab {
    FAULTS,
    ITEMS,
    COLLEAGUES,
    SETTINGS
}

sealed interface TranslationState {
    data object Idle : TranslationState
    data class Translating(val count: Int) : TranslationState
    data class Ready(val translatedCount: Int) : TranslationState
    data class Error(val message: String) : TranslationState
}

sealed interface SyncState {
    data object Idle : SyncState
    data class Working(val label: String) : SyncState
    data class Success(val message: String) : SyncState
    data class Error(val message: String) : SyncState
}

data class MergeSummary(
    val usersAdded: Int,
    val equipmentAdded: Int,
    val equipmentUpdated: Int,
    val faultsAdded: Int,
    val faultsUpdated: Int,
    val historyAdded: Int,
    val photosRestored: Int
)

data class ColleagueSummary(
    val userId: String,
    val name: String,
    val username: String,
    val role: UserRole,
    val department: String,
    val totalFaultsReported: Int,
    val openFaults: Int,
    val totalActions: Int,
    val lastActiveAt: Long
)

data class PhotoViewerPayload(
    val paths: List<String>,
    val initialIndex: Int = 0,
    val caption: String = ""
)
