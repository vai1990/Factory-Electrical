package com.example.data

import android.content.Context
import android.net.Uri
import com.example.model.MergeSummary
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class SyncBundle(
    val appVersion: Int = 1,
    val exportedAt: Long = System.currentTimeMillis(),
    val users: List<SyncUser> = emptyList(),
    val equipment: List<SyncEquipment> = emptyList(),
    val faults: List<SyncFault> = emptyList(),
    val history: List<SyncHistory> = emptyList(),
    val photosBase64: Map<String, String> = emptyMap()
)

@JsonClass(generateAdapter = true)
data class SyncUser(
    val id: String,
    val name: String,
    val username: String,
    val pin: String,
    val role: String,
    val department: String,
    val createdAt: Long,
    val lastActiveAt: Long
)

@JsonClass(generateAdapter = true)
data class SyncEquipment(
    val id: String,
    val assetCode: String,
    val name: String,
    val category: String,
    val serialNo: String,
    val previousLocation: String,
    val removedFrom: String,
    val currentLocation: String,
    val newInstalledLocation: String,
    val status: String,
    val photoPaths: List<String>,
    val createdById: String,
    val createdByName: String,
    val createdByRole: String,
    val createdAt: Long,
    val updatedAt: Long
)

@JsonClass(generateAdapter = true)
data class SyncFault(
    val id: String,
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
    val faultPhotoPaths: List<String>,
    val repairPhotoPaths: List<String>,
    val updatedAt: Long
)

@JsonClass(generateAdapter = true)
data class SyncHistory(
    val id: String,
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
    val photoPaths: List<String>,
    val sourceLang: String,
    val timestamp: Long
)

class SyncAndExportManager(
    private val context: Context,
    private val db: AppDatabase
) {
    private val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
    private val bundleAdapter = moshi.adapter(SyncBundle::class.java).indent("  ")
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(25, TimeUnit.SECONDS)
        .build()

    suspend fun buildExportJson(includePhotos: Boolean): String = withContext(Dispatchers.IO) {
        val users = db.userDao().getAll()
        val equipment = db.equipmentDao().getAll()
        val faults = db.faultReportDao().getAll()
        val history = db.historyEventDao().getAll()

        val allPaths = mutableSetOf<String>()
        equipment.forEach { allPaths.addAll(PhotoStorage.parsePaths(it.photoPathsJson)) }
        faults.forEach {
            allPaths.addAll(PhotoStorage.parsePaths(it.faultPhotoPathsJson))
            allPaths.addAll(PhotoStorage.parsePaths(it.repairPhotoPathsJson))
        }
        history.forEach { allPaths.addAll(PhotoStorage.parsePaths(it.photoPathsJson)) }

        val photosMap = mutableMapOf<String, String>()
        if (includePhotos) {
            allPaths.take(40).forEach { path ->
                val name = File(path).name
                PhotoStorage.encodeFileToBase64(path)?.let { encoded ->
                    photosMap[name] = encoded
                }
            }
        }

        val bundle = SyncBundle(
            appVersion = 1,
            exportedAt = System.currentTimeMillis(),
            users = users.map {
                SyncUser(it.id, it.name, it.username, it.pin, it.role, it.department, it.createdAt, it.lastActiveAt)
            },
            equipment = equipment.map {
                SyncEquipment(
                    it.id, it.assetCode, it.name, it.category, it.serialNo,
                    it.previousLocation, it.removedFrom, it.currentLocation, it.newInstalledLocation,
                    it.status, PhotoStorage.parsePaths(it.photoPathsJson).map { p -> File(p).name },
                    it.createdById, it.createdByName, it.createdByRole, it.createdAt, it.updatedAt
                )
            },
            faults = faults.map {
                SyncFault(
                    it.id, it.equipmentId, it.assetCode, it.itemName, it.category, it.serialNo,
                    it.removedFromLocation, it.priority, it.description, it.sourceLang, it.status,
                    it.reportedById, it.reportedByName, it.reportedByRole, it.reportedAt,
                    it.isReadByElectrician, it.vendorName, it.workToBeDone, it.sentDate,
                    it.expectedReturnDate, it.actualReturnDate, it.repairCost, it.reinstalledLocation,
                    it.electricianNotes, it.electricianUpdatedByName,
                    PhotoStorage.parsePaths(it.faultPhotoPathsJson).map { p -> File(p).name },
                    PhotoStorage.parsePaths(it.repairPhotoPathsJson).map { p -> File(p).name },
                    it.updatedAt
                )
            },
            history = history.map {
                SyncHistory(
                    it.id, it.equipmentId, it.assetCode, it.faultId, it.eventType, it.title, it.notes,
                    it.fromLocation, it.toLocation, it.actorId, it.actorName, it.actorRole,
                    PhotoStorage.parsePaths(it.photoPathsJson).map { p -> File(p).name },
                    it.sourceLang, it.timestamp
                )
            },
            photosBase64 = photosMap
        )
        bundleAdapter.toJson(bundle)
    }

    suspend fun writeJsonToUri(uri: Uri, json: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            context.contentResolver.openOutputStream(uri)?.use { stream ->
                stream.write(json.toByteArray(Charsets.UTF_8))
            } ?: error("Could not open destination file")
        }
    }

    suspend fun readJsonFromUri(uri: Uri): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                stream.bufferedReader(Charsets.UTF_8).readText()
            } ?: error("Could not read selected file")
        }
    }

    suspend fun smartMergeJson(rawJson: String): Result<MergeSummary> = withContext(Dispatchers.IO) {
        runCatching {
            val trimmed = rawJson.trim()
            if (trimmed.isEmpty() || trimmed == "null") {
                return@runCatching MergeSummary(0, 0, 0, 0, 0, 0, 0)
            }
            val bundle = bundleAdapter.fromJson(trimmed)
                ?: error("Invalid JSON backup format")

            val restoredPhotos = mutableMapOf<String, String>()
            var photosRestored = 0
            bundle.photosBase64.forEach { (name, b64) ->
                PhotoStorage.saveBase64Photo(context, name, b64)?.let { fullPath ->
                    restoredPhotos[name] = fullPath
                    photosRestored++
                }
            }

            fun resolvePaths(names: List<String>): List<String> {
                val baseDir = File(context.filesDir, "photos")
                return names.mapNotNull { n ->
                    restoredPhotos[n] ?: File(baseDir, n).takeIf { it.exists() }?.absolutePath
                }
            }

            // Merge users
            val existingUsers = db.userDao().getAll().associateBy { it.id }.toMutableMap()
            val existingUsernames = existingUsers.values.associateBy { it.username.lowercase() }
            var usersAdded = 0
            bundle.users.forEach { incoming ->
                val byId = existingUsers[incoming.id]
                val byName = existingUsernames[incoming.username.lowercase()]
                if (byId == null && byName == null) {
                    db.userDao().upsert(
                        UserEntity(
                            incoming.id, incoming.name, incoming.username, incoming.pin,
                            incoming.role, incoming.department, incoming.createdAt, incoming.lastActiveAt
                        )
                    )
                    usersAdded++
                } else if (byId != null && incoming.lastActiveAt > byId.lastActiveAt) {
                    db.userDao().updateLastActive(byId.id, incoming.lastActiveAt)
                }
            }

            // Merge equipment
            val existingEq = db.equipmentDao().getAll().associateBy { it.id }.toMutableMap()
            var eqAdded = 0
            var eqUpdated = 0
            bundle.equipment.forEach { incoming ->
                val current = existingEq[incoming.id]
                val resolvedIncomingPhotos = resolvePaths(incoming.photoPaths)
                if (current == null) {
                    db.equipmentDao().upsert(
                        EquipmentEntity(
                            incoming.id, incoming.assetCode, incoming.name, incoming.category,
                            incoming.serialNo, incoming.previousLocation, incoming.removedFrom,
                            incoming.currentLocation, incoming.newInstalledLocation, incoming.status,
                            PhotoStorage.encodePaths(resolvedIncomingPhotos),
                            incoming.createdById, incoming.createdByName, incoming.createdByRole,
                            incoming.createdAt, incoming.updatedAt
                        )
                    )
                    eqAdded++
                } else {
                    val mergedPhotos = PhotoStorage.mergePaths(current.photoPathsJson, resolvedIncomingPhotos)
                    if (incoming.updatedAt > current.updatedAt) {
                        db.equipmentDao().upsert(
                            EquipmentEntity(
                                current.id, incoming.assetCode, incoming.name, incoming.category,
                                incoming.serialNo, incoming.previousLocation, incoming.removedFrom,
                                incoming.currentLocation, incoming.newInstalledLocation, incoming.status,
                                mergedPhotos, incoming.createdById, incoming.createdByName,
                                incoming.createdByRole, current.createdAt, incoming.updatedAt
                            )
                        )
                        eqUpdated++
                    } else if (mergedPhotos != current.photoPathsJson) {
                        db.equipmentDao().upsert(current.copy(photoPathsJson = mergedPhotos))
                        eqUpdated++
                    }
                }
            }

            // Merge faults
            val existingFaults = db.faultReportDao().getAll().associateBy { it.id }.toMutableMap()
            var faultsAdded = 0
            var faultsUpdated = 0
            bundle.faults.forEach { incoming ->
                val current = existingFaults[incoming.id]
                val incomingFaultPhotos = resolvePaths(incoming.faultPhotoPaths)
                val incomingRepairPhotos = resolvePaths(incoming.repairPhotoPaths)
                if (current == null) {
                    db.faultReportDao().upsert(
                        FaultReportEntity(
                            incoming.id, incoming.equipmentId, incoming.assetCode, incoming.itemName,
                            incoming.category, incoming.serialNo, incoming.removedFromLocation,
                            incoming.priority, incoming.description, incoming.sourceLang, incoming.status,
                            incoming.reportedById, incoming.reportedByName, incoming.reportedByRole,
                            incoming.reportedAt, incoming.isReadByElectrician, incoming.vendorName,
                            incoming.workToBeDone, incoming.sentDate, incoming.expectedReturnDate,
                            incoming.actualReturnDate, incoming.repairCost, incoming.reinstalledLocation,
                            incoming.electricianNotes, incoming.electricianUpdatedByName,
                            PhotoStorage.encodePaths(incomingFaultPhotos),
                            PhotoStorage.encodePaths(incomingRepairPhotos),
                            incoming.updatedAt
                        )
                    )
                    faultsAdded++
                } else {
                    val mergedFaultPhotos = PhotoStorage.mergePaths(current.faultPhotoPathsJson, incomingFaultPhotos)
                    val mergedRepairPhotos = PhotoStorage.mergePaths(current.repairPhotoPathsJson, incomingRepairPhotos)
                    if (incoming.updatedAt > current.updatedAt) {
                        db.faultReportDao().upsert(
                            FaultReportEntity(
                                current.id, incoming.equipmentId, incoming.assetCode, incoming.itemName,
                                incoming.category, incoming.serialNo, incoming.removedFromLocation,
                                incoming.priority, incoming.description, incoming.sourceLang, incoming.status,
                                incoming.reportedById, incoming.reportedByName, incoming.reportedByRole,
                                current.reportedAt, incoming.isReadByElectrician || current.isReadByElectrician,
                                incoming.vendorName, incoming.workToBeDone, incoming.sentDate,
                                incoming.expectedReturnDate, incoming.actualReturnDate, incoming.repairCost,
                                incoming.reinstalledLocation, incoming.electricianNotes,
                                incoming.electricianUpdatedByName, mergedFaultPhotos, mergedRepairPhotos,
                                incoming.updatedAt
                            )
                        )
                        faultsUpdated++
                    } else if (mergedFaultPhotos != current.faultPhotoPathsJson || mergedRepairPhotos != current.repairPhotoPathsJson) {
                        db.faultReportDao().upsert(
                            current.copy(
                                faultPhotoPathsJson = mergedFaultPhotos,
                                repairPhotoPathsJson = mergedRepairPhotos
                            )
                        )
                        faultsUpdated++
                    }
                }
            }

            // Merge history (union by id)
            val existingHistoryIds = db.historyEventDao().getAll().map { it.id }.toSet()
            val newHistory = bundle.history.filter { it.id !in existingHistoryIds }.map { incoming ->
                HistoryEventEntity(
                    incoming.id, incoming.equipmentId, incoming.assetCode, incoming.faultId,
                    incoming.eventType, incoming.title, incoming.notes, incoming.fromLocation,
                    incoming.toLocation, incoming.actorId, incoming.actorName, incoming.actorRole,
                    PhotoStorage.encodePaths(resolvePaths(incoming.photoPaths)),
                    incoming.sourceLang, incoming.timestamp
                )
            }
            if (newHistory.isNotEmpty()) {
                db.historyEventDao().insertAllIgnore(newHistory)
            }

            MergeSummary(
                usersAdded = usersAdded,
                equipmentAdded = eqAdded,
                equipmentUpdated = eqUpdated,
                faultsAdded = faultsAdded,
                faultsUpdated = faultsUpdated,
                historyAdded = newHistory.size,
                photosRestored = photosRestored
            )
        }
    }

    suspend fun pushToSyncUrl(rawUrl: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val url = normalizeUrl(rawUrl)
            val json = buildExportJson(includePhotos = false)
            val body = json.toRequestBody("application/json; charset=utf-8".toMediaType())
            val request = Request.Builder().url(url).put(body).build()
            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    error("HTTP ${response.code}: ${response.message}")
                }
                "Pushed successfully (HTTP ${response.code})"
            }
        }
    }

    suspend fun pullAndMergeFromSyncUrl(rawUrl: String): Result<MergeSummary> = withContext(Dispatchers.IO) {
        runCatching {
            val url = normalizeUrl(rawUrl)
            val request = Request.Builder().url(url).get().build()
            val responseJson = httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    error("HTTP ${response.code}: ${response.message}")
                }
                response.body?.string() ?: error("Empty response body")
            }
            smartMergeJson(responseJson).getOrThrow()
        }
    }

    private fun normalizeUrl(rawUrl: String): String {
        val trimmed = rawUrl.trim()
        require(trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
            "Sync URL must start with https:// or http://"
        }
        return if (trimmed.contains("firebaseio.com") && !trimmed.contains(".json")) {
            trimmed.trimEnd('/') + "/factory_electrical.json"
        } else {
            trimmed
        }
    }
}
