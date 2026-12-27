package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        UserEntity::class,
        EquipmentEntity::class,
        FaultReportEntity::class,
        HistoryEventEntity::class,
        TranslationCacheEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
    abstract fun equipmentDao(): EquipmentDao
    abstract fun faultReportDao(): FaultReportDao
    abstract fun historyEventDao(): HistoryEventDao
    abstract fun translationCacheDao(): TranslationCacheDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "factory_electrical_tracker.db"
                )
                    .addCallback(SeedCallback(context.applicationContext))
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }

    private class SeedCallback(private val context: Context) : Callback() {
        override fun onCreate(db: SupportSQLiteDatabase) {
            super.onCreate(db)
            CoroutineScope(Dispatchers.IO).launch {
                val appDb = getInstance(context)
                seedIfEmpty(appDb)
            }
        }
    }
}

suspend fun seedIfEmpty(db: AppDatabase) {
    if (db.userDao().getAll().isNotEmpty()) return

    val now = System.currentTimeMillis()
    val hour = 3_600_000L
    val day = 86_400_000L

    val electrician = UserEntity(
        id = "user_electrician",
        name = "Vikram Deshmukh",
        username = "electrician",
        pin = "1234",
        role = "ELECTRICIAN",
        department = "Main Electrical Maintenance",
        createdAt = now - 30 * day,
        lastActiveAt = now - 2 * hour
    )
    val ramesh = UserEntity(
        id = "user_ramesh",
        name = "Ramesh Patil",
        username = "ramesh",
        pin = "1234",
        role = "COLLEAGUE",
        department = "Extrusion Line 2",
        createdAt = now - 28 * day,
        lastActiveAt = now - 25 * 60_000L
    )
    val suresh = UserEntity(
        id = "user_suresh",
        name = "Suresh Shinde",
        username = "suresh",
        pin = "1234",
        role = "COLLEAGUE",
        department = "Packaging Line 1",
        createdAt = now - 25 * day,
        lastActiveAt = now - 5 * hour
    )
    db.userDao().upsertAll(listOf(electrician, ramesh, suresh))

    val eq1 = EquipmentEntity(
        id = "eq_mtr_101",
        assetCode = "MTR-101",
        name = "15 HP Induction Motor (Siemens)",
        category = "MOTOR",
        serialNo = "SM-2024-88412",
        previousLocation = "Extrusion Line 1 - Bay A",
        removedFrom = "Extrusion Line 2 - Main Drive",
        currentLocation = "Electrical Maintenance Store",
        newInstalledLocation = "",
        status = "REPORTED",
        photoPathsJson = "[]",
        createdById = electrician.id,
        createdByName = electrician.name,
        createdByRole = electrician.role,
        createdAt = now - 20 * day,
        updatedAt = now - 25 * 60_000L
    )
    val eq2 = EquipmentEntity(
        id = "eq_vfd_204",
        assetCode = "VFD-204",
        name = "ABB ACS580 Drive 22kW",
        category = "VFD",
        serialNo = "ABB-580-33291",
        previousLocation = "Cooling Tower Pump 1",
        removedFrom = "Packaging Line 1 - Conveyor",
        currentLocation = "Apex Industrial Drives Workshop",
        newInstalledLocation = "",
        status = "SENT_FOR_REPAIR",
        photoPathsJson = "[]",
        createdById = electrician.id,
        createdByName = electrician.name,
        createdByRole = electrician.role,
        createdAt = now - 18 * day,
        updatedAt = now - 5 * hour
    )
    val eq3 = EquipmentEntity(
        id = "eq_cnt_312",
        assetCode = "CNT-312",
        name = "Schneider 65A Power Contactor",
        category = "CONTACTOR",
        serialNo = "SCH-LC1D65-09",
        previousLocation = "Compressor Panel B",
        removedFrom = "Boiler Feed Panel C",
        currentLocation = "Spare Rack A3 (Ready)",
        newInstalledLocation = "Compressor Panel B (Standby)",
        status = "RETURNED_READY",
        photoPathsJson = "[]",
        createdById = suresh.id,
        createdByName = suresh.name,
        createdByRole = suresh.role,
        createdAt = now - 15 * day,
        updatedAt = now - day
    )
    val eq4 = EquipmentEntity(
        id = "eq_sns_408",
        assetCode = "SNS-408",
        name = "Omron Proximity Sensor M18",
        category = "SENSOR",
        serialNo = "OMR-E2E-447",
        previousLocation = "Filling Line 3",
        removedFrom = "",
        currentLocation = "Packaging Line 1 - Gate 2",
        newInstalledLocation = "Packaging Line 1 - Gate 2",
        status = "OPERATIONAL",
        photoPathsJson = "[]",
        createdById = electrician.id,
        createdByName = electrician.name,
        createdByRole = electrician.role,
        createdAt = now - 12 * day,
        updatedAt = now - 3 * day
    )
    val eq5 = EquipmentEntity(
        id = "eq_pnl_501",
        assetCode = "PNL-501",
        name = "MCCB 250A 3-Pole Feeder",
        category = "PANEL",
        serialNo = "LNT-DN2-250A",
        previousLocation = "Substation Panel 2",
        removedFrom = "",
        currentLocation = "Main LT Panel - Section D",
        newInstalledLocation = "Main LT Panel - Section D",
        status = "OPERATIONAL",
        photoPathsJson = "[]",
        createdById = electrician.id,
        createdByName = electrician.name,
        createdByRole = electrician.role,
        createdAt = now - 22 * day,
        updatedAt = now - 6 * day
    )
    db.equipmentDao().upsertAll(listOf(eq1, eq2, eq3, eq4, eq5))

    val fault1 = FaultReportEntity(
        id = "flt_1001",
        equipmentId = eq1.id,
        assetCode = eq1.assetCode,
        itemName = eq1.name,
        category = eq1.category,
        serialNo = eq1.serialNo,
        removedFromLocation = "Extrusion Line 2 - Main Drive",
        priority = "URGENT",
        description = "मोटर खूप गरम होत आहे आणि बेअरिंगमधून मोठा आवाज येत आहे. ट्रिपिंग वाढले आहे.",
        sourceLang = "mr",
        status = "REPORTED",
        reportedById = ramesh.id,
        reportedByName = ramesh.name,
        reportedByRole = ramesh.role,
        reportedAt = now - 25 * 60_000L,
        isReadByElectrician = false,
        vendorName = "",
        workToBeDone = "",
        sentDate = "",
        expectedReturnDate = "",
        actualReturnDate = "",
        repairCost = "",
        reinstalledLocation = "",
        electricianNotes = "",
        electricianUpdatedByName = "",
        faultPhotoPathsJson = "[]",
        repairPhotoPathsJson = "[]",
        updatedAt = now - 25 * 60_000L
    )
    val fault2 = FaultReportEntity(
        id = "flt_1002",
        equipmentId = eq2.id,
        assetCode = eq2.assetCode,
        itemName = eq2.name,
        category = eq2.category,
        serialNo = eq2.serialNo,
        removedFromLocation = "Packaging Line 1 - Conveyor",
        priority = "URGENT",
        description = "ड्राइव डिस्प्ले पर बार-बार ओवरवोल्टेज फॉल्ट आ रहा है और कन्वेयर बंद हो रहा है।",
        sourceLang = "hi",
        status = "SENT_FOR_REPAIR",
        reportedById = suresh.id,
        reportedByName = suresh.name,
        reportedByRole = suresh.role,
        reportedAt = now - 2 * day,
        isReadByElectrician = true,
        vendorName = "Apex Industrial Drives Workshop",
        workToBeDone = "Replace DC bus capacitors, clean heatsink, and run full load bench test.",
        sentDate = "2026-12-25",
        expectedReturnDate = "2026-12-29",
        actualReturnDate = "",
        repairCost = "8500",
        reinstalledLocation = "",
        electricianNotes = "Sent with cooling fan guard. Urgent follow-up needed with vendor.",
        electricianUpdatedByName = electrician.name,
        faultPhotoPathsJson = "[]",
        repairPhotoPathsJson = "[]",
        updatedAt = now - 5 * hour
    )
    val fault3 = FaultReportEntity(
        id = "flt_1003",
        equipmentId = eq3.id,
        assetCode = eq3.assetCode,
        itemName = eq3.name,
        category = eq3.category,
        serialNo = eq3.serialNo,
        removedFromLocation = "Boiler Feed Panel C",
        priority = "NORMAL",
        description = "Contactor coil chattering under peak load and terminal contacts show pitting marks.",
        sourceLang = "en",
        status = "RETURNED_READY",
        reportedById = suresh.id,
        reportedByName = suresh.name,
        reportedByRole = suresh.role,
        reportedAt = now - 5 * day,
        isReadByElectrician = true,
        vendorName = "Shree Ganesh Electrical Works",
        workToBeDone = "Replace 230V coil assembly and refurbish silver contact tips.",
        sentDate = "2026-12-23",
        expectedReturnDate = "2026-12-26",
        actualReturnDate = "2026-12-26",
        repairCost = "1850",
        reinstalledLocation = "Compressor Panel B (Standby)",
        electricianNotes = "Tested on bench for 2 hours. Ready for installation.",
        electricianUpdatedByName = electrician.name,
        faultPhotoPathsJson = "[]",
        repairPhotoPathsJson = "[]",
        updatedAt = now - day
    )
    db.faultReportDao().upsertAll(listOf(fault1, fault2, fault3))

    val events = listOf(
        HistoryEventEntity(
            id = "evt_1",
            equipmentId = eq1.id,
            assetCode = eq1.assetCode,
            faultId = null,
            eventType = "INSTALLED",
            title = "Initial Installation",
            notes = "Commissioned on Extrusion Line 2 after alignment check.",
            fromLocation = "Extrusion Line 1 - Bay A",
            toLocation = "Extrusion Line 2 - Main Drive",
            actorId = electrician.id,
            actorName = electrician.name,
            actorRole = electrician.role,
            photoPathsJson = "[]",
            sourceLang = "en",
            timestamp = now - 20 * day
        ),
        HistoryEventEntity(
            id = "evt_2",
            equipmentId = eq1.id,
            assetCode = eq1.assetCode,
            faultId = fault1.id,
            eventType = "FAULT_REPORTED",
            title = "Urgent Fault Reported",
            notes = fault1.description,
            fromLocation = "Extrusion Line 2 - Main Drive",
            toLocation = "Electrical Maintenance Store",
            actorId = ramesh.id,
            actorName = ramesh.name,
            actorRole = ramesh.role,
            photoPathsJson = "[]",
            sourceLang = "mr",
            timestamp = now - 25 * 60_000L
        ),
        HistoryEventEntity(
            id = "evt_3",
            equipmentId = eq2.id,
            assetCode = eq2.assetCode,
            faultId = fault2.id,
            eventType = "FAULT_REPORTED",
            title = "Urgent Fault Reported",
            notes = fault2.description,
            fromLocation = "Packaging Line 1 - Conveyor",
            toLocation = "Electrical Maintenance Store",
            actorId = suresh.id,
            actorName = suresh.name,
            actorRole = suresh.role,
            photoPathsJson = "[]",
            sourceLang = "hi",
            timestamp = now - 2 * day
        ),
        HistoryEventEntity(
            id = "evt_4",
            equipmentId = eq2.id,
            assetCode = eq2.assetCode,
            faultId = fault2.id,
            eventType = "STATUS_CHANGED",
            title = "Dispatched to Vendor",
            notes = "Sent to Apex Industrial Drives Workshop. DC bus capacitor replacement & load test.",
            fromLocation = "Electrical Maintenance Store",
            toLocation = "Apex Industrial Drives Workshop",
            actorId = electrician.id,
            actorName = electrician.name,
            actorRole = electrician.role,
            photoPathsJson = "[]",
            sourceLang = "en",
            timestamp = now - 5 * hour
        ),
        HistoryEventEntity(
            id = "evt_5",
            equipmentId = eq3.id,
            assetCode = eq3.assetCode,
            faultId = fault3.id,
            eventType = "FAULT_REPORTED",
            title = "Normal Fault Reported",
            notes = fault3.description,
            fromLocation = "Boiler Feed Panel C",
            toLocation = "Electrical Maintenance Store",
            actorId = suresh.id,
            actorName = suresh.name,
            actorRole = suresh.role,
            photoPathsJson = "[]",
            sourceLang = "en",
            timestamp = now - 5 * day
        ),
        HistoryEventEntity(
            id = "evt_6",
            equipmentId = eq3.id,
            assetCode = eq3.assetCode,
            faultId = fault3.id,
            eventType = "REPAIR_UPDATED",
            title = "Returned Ready from Workshop",
            notes = "Coil replaced by Shree Ganesh Electrical Works. Tested OK for 2 hrs.",
            fromLocation = "Shree Ganesh Electrical Works",
            toLocation = "Spare Rack A3 (Ready)",
            actorId = electrician.id,
            actorName = electrician.name,
            actorRole = electrician.role,
            photoPathsJson = "[]",
            sourceLang = "en",
            timestamp = now - day
        ),
        HistoryEventEntity(
            id = "evt_7",
            equipmentId = eq4.id,
            assetCode = eq4.assetCode,
            faultId = null,
            eventType = "LOCATION_MOVED",
            title = "Relocated Sensor",
            notes = "Shifted from Filling Line 3 during changeover maintenance.",
            fromLocation = "Filling Line 3",
            toLocation = "Packaging Line 1 - Gate 2",
            actorId = electrician.id,
            actorName = electrician.name,
            actorRole = electrician.role,
            photoPathsJson = "[]",
            sourceLang = "en",
            timestamp = now - 3 * day
        )
    )
    db.historyEventDao().insertAllIgnore(events)
}
