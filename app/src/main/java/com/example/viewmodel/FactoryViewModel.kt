package com.example.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.TranslationRepository
import com.example.data.AppDatabase
import com.example.data.EquipmentEntity
import com.example.data.FaultReportEntity
import com.example.data.HistoryEventEntity
import com.example.data.PhotoStorage
import com.example.data.SessionPrefs
import com.example.data.SyncAndExportManager
import com.example.data.UserEntity
import com.example.data.seedIfEmpty
import com.example.model.AppLanguage
import com.example.model.ColleagueSummary
import com.example.model.EquipmentCategory
import com.example.model.EquipmentStatus
import com.example.model.FaultPriority
import com.example.model.HistoryEventType
import com.example.model.LocationActionType
import com.example.model.MergeSummary
import com.example.model.SyncState
import com.example.model.TranslationState
import com.example.model.UserRole
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

class FactoryViewModel(application: Application) : AndroidViewModel(application) {
    private val appContext = application.applicationContext
    private val db = AppDatabase.getInstance(appContext)
    private val prefs = SessionPrefs(appContext)
    private val syncManager = SyncAndExportManager(appContext, db)
    private val translationRepo = TranslationRepository(db.translationCacheDao())

    val users: StateFlow<List<UserEntity>> = db.userDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val equipment: StateFlow<List<EquipmentEntity>> = db.equipmentDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val faults: StateFlow<List<FaultReportEntity>> = db.faultReportDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val history: StateFlow<List<HistoryEventEntity>> = db.historyEventDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _currentUser = MutableStateFlow<UserEntity?>(null)
    val currentUser: StateFlow<UserEntity?> = _currentUser.asStateFlow()

    private val _language = MutableStateFlow(AppLanguage.fromCode(prefs.languageCode))
    val language: StateFlow<AppLanguage> = _language.asStateFlow()

    private val _autoTranslateEnabled = MutableStateFlow(prefs.autoTranslateEnabled)
    val autoTranslateEnabled: StateFlow<Boolean> = _autoTranslateEnabled.asStateFlow()

    private val _translationMap = MutableStateFlow<Map<String, String>>(emptyMap())
    val translationMap: StateFlow<Map<String, String>> = _translationMap.asStateFlow()

    private val _translationState = MutableStateFlow<TranslationState>(TranslationState.Idle)
    val translationState: StateFlow<TranslationState> = _translationState.asStateFlow()

    private val _syncUrl = MutableStateFlow(prefs.syncUrl)
    val syncUrl: StateFlow<String> = _syncUrl.asStateFlow()

    private val _lastSyncedAt = MutableStateFlow(prefs.lastSyncedAt)
    val lastSyncedAt: StateFlow<Long> = _lastSyncedAt.asStateFlow()

    private val _syncState = MutableStateFlow<SyncState>(SyncState.Idle)
    val syncState: StateFlow<SyncState> = _syncState.asStateFlow()

    private val _lastMergeSummary = MutableStateFlow<MergeSummary?>(null)
    val lastMergeSummary: StateFlow<MergeSummary?> = _lastMergeSummary.asStateFlow()

    private val _authError = MutableStateFlow<String?>(null)
    val authError: StateFlow<String?> = _authError.asStateFlow()

    private val _isBootstrapped = MutableStateFlow(false)
    val isBootstrapped: StateFlow<Boolean> = _isBootstrapped.asStateFlow()

    val unreadFaultsCount: StateFlow<Int> = faults.combine(_currentUser) { list, user ->
        if (user == null || UserRole.fromCode(user.role) != UserRole.ELECTRICIAN) 0
        else list.count { !it.isReadByElectrician }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val colleagueSummaries: StateFlow<List<ColleagueSummary>> = combine(
        users, faults, history
    ) { userList, faultList, historyList ->
        userList.map { user ->
            val userFaults = faultList.filter { it.reportedById == user.id }
            val openCount = userFaults.count {
                val st = EquipmentStatus.fromCode(it.status)
                st != EquipmentStatus.REINSTALLED && st != EquipmentStatus.SCRAPPED
            }
            val actionCount = historyList.count { it.actorId == user.id }
            val latestActionTs = historyList.filter { it.actorId == user.id }.maxOfOrNull { it.timestamp } ?: 0L
            ColleagueSummary(
                userId = user.id,
                name = user.name,
                username = user.username,
                role = UserRole.fromCode(user.role),
                department = user.department,
                totalFaultsReported = userFaults.size,
                openFaults = openCount,
                totalActions = actionCount,
                lastActiveAt = maxOf(user.lastActiveAt, latestActionTs)
            )
        }.sortedWith(compareByDescending<ColleagueSummary> { it.role == UserRole.COLLEAGUE }.thenByDescending { it.lastActiveAt })
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        viewModelScope.launch {
            seedIfEmpty(db)
            val cached = translationRepo.loadCachedMap()
            _translationMap.value = cached
            val savedUserId = prefs.activeUserId
            if (!savedUserId.isNullOrBlank()) {
                _currentUser.value = db.userDao().findById(savedUserId)
            }
            _isBootstrapped.value = true
            if (_autoTranslateEnabled.value && _language.value != AppLanguage.EN) {
                translateAllEntries()
            }
        }
    }

    fun clearAuthError() {
        _authError.value = null
    }

    fun login(username: String, pin: String, invalidMsg: String) {
        viewModelScope.launch {
            val cleanUser = username.trim()
            val cleanPin = pin.trim()
            val user = db.userDao().findByUsername(cleanUser)
            if (user == null || user.pin != cleanPin) {
                _authError.value = invalidMsg
                return@launch
            }
            val now = System.currentTimeMillis()
            db.userDao().updateLastActive(user.id, now)
            val updated = user.copy(lastActiveAt = now)
            prefs.activeUserId = updated.id
            _authError.value = null
            _currentUser.value = updated
        }
    }

    fun quickDemoLogin(username: String, pin: String = "1234", invalidMsg: String) {
        login(username, pin, invalidMsg)
    }

    fun register(
        name: String,
        username: String,
        pin: String,
        role: UserRole,
        department: String,
        fillAllMsg: String,
        pinMsg: String,
        takenMsg: String
    ) {
        viewModelScope.launch {
            val cleanName = name.trim()
            val cleanUser = username.trim().lowercase()
            val cleanPin = pin.trim()
            val cleanDept = department.trim()
            when {
                cleanName.isEmpty() || cleanUser.isEmpty() || cleanDept.isEmpty() -> {
                    _authError.value = fillAllMsg
                    return@launch
                }
                cleanPin.length != 4 || !cleanPin.all { it.isDigit() } -> {
                    _authError.value = pinMsg
                    return@launch
                }
                db.userDao().findByUsername(cleanUser) != null -> {
                    _authError.value = takenMsg
                    return@launch
                }
            }
            val now = System.currentTimeMillis()
            val newUser = UserEntity(
                id = "user_${UUID.randomUUID().toString().take(8)}",
                name = cleanName,
                username = cleanUser,
                pin = cleanPin,
                role = role.code,
                department = cleanDept,
                createdAt = now,
                lastActiveAt = now
            )
            db.userDao().upsert(newUser)
            prefs.activeUserId = newUser.id
            _authError.value = null
            _currentUser.value = newUser
        }
    }

    fun logout() {
        prefs.activeUserId = null
        _currentUser.value = null
        _authError.value = null
    }

    fun setLanguage(newLanguage: AppLanguage) {
        if (_language.value == newLanguage) return
        _language.value = newLanguage
        prefs.languageCode = newLanguage.code
        if (_autoTranslateEnabled.value) {
            translateAllEntries()
        }
    }

    fun setAutoTranslate(enabled: Boolean) {
        _autoTranslateEnabled.value = enabled
        prefs.autoTranslateEnabled = enabled
        if (enabled) {
            translateAllEntries()
        }
    }

    fun clearTranslationCache() {
        viewModelScope.launch {
            translationRepo.clearCache()
            _translationMap.value = emptyMap()
            _translationState.value = TranslationState.Idle
        }
    }

    fun translateAllEntries() {
        val targetLang = _language.value
        viewModelScope.launch {
            val texts = buildSet {
                faults.value.forEach { f ->
                    if (f.description.isNotBlank() && TranslationRepository.detectLikelyLanguage(f.description) != targetLang) {
                        add(f.description)
                    }
                    if (f.workToBeDone.isNotBlank() && TranslationRepository.detectLikelyLanguage(f.workToBeDone) != targetLang) {
                        add(f.workToBeDone)
                    }
                    if (f.electricianNotes.isNotBlank() && TranslationRepository.detectLikelyLanguage(f.electricianNotes) != targetLang) {
                        add(f.electricianNotes)
                    }
                }
                history.value.forEach { h ->
                    if (h.title.isNotBlank() && TranslationRepository.detectLikelyLanguage(h.title) != targetLang) {
                        add(h.title)
                    }
                    if (h.notes.isNotBlank() && TranslationRepository.detectLikelyLanguage(h.notes) != targetLang) {
                        add(h.notes)
                    }
                }
            }.toList()

            if (texts.isEmpty()) {
                _translationState.value = TranslationState.Ready(0)
                return@launch
            }

            _translationState.value = TranslationState.Translating(texts.size)
            val result = translationRepo.translateBatch(texts, targetLang)
            result.onSuccess { newEntries ->
                _translationMap.value = _translationMap.value + newEntries
                _translationState.value = TranslationState.Ready(newEntries.size)
            }.onFailure { err ->
                _translationState.value = TranslationState.Error(
                    err.localizedMessage ?: "Translation unavailable."
                )
            }
        }
    }

    fun resolveText(rawText: String, sourceLangCode: String): Pair<String, Boolean> {
        if (rawText.isBlank() || !_autoTranslateEnabled.value) return rawText to false
        val target = _language.value
        val detected = if (sourceLangCode.isNotBlank()) AppLanguage.fromCode(sourceLangCode)
        else TranslationRepository.detectLikelyLanguage(rawText)
        val actualSource = TranslationRepository.detectLikelyLanguage(rawText)
        if (actualSource == target && detected == target) return rawText to false
        val key = TranslationRepository.cacheKey(target, rawText)
        val translated = _translationMap.value[key]
        return if (!translated.isNullOrBlank() && translated != rawText) {
            translated to true
        } else {
            rawText to false
        }
    }

    fun markAllFaultsRead() {
        viewModelScope.launch {
            db.faultReportDao().markAllReadByElectrician()
        }
    }

    fun markFaultRead(faultId: String) {
        viewModelScope.launch {
            db.faultReportDao().markReadByElectrician(faultId)
        }
    }

    fun submitFaultReport(
        existingEquipment: EquipmentEntity?,
        assetCode: String,
        itemName: String,
        category: EquipmentCategory,
        serialNo: String,
        removedFromLocation: String,
        priority: FaultPriority,
        description: String,
        photoPaths: List<String>,
        onDone: () -> Unit
    ) {
        val actor = _currentUser.value ?: return
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val cleanCode = assetCode.trim().uppercase()
            val cleanName = itemName.trim()
            val cleanLocation = removedFromLocation.trim()
            val cleanDesc = description.trim()
            val sourceLang = TranslationRepository.detectLikelyLanguage(cleanDesc).code

            val targetEquipment = existingEquipment ?: db.equipmentDao().findByAssetCode(cleanCode)
            val equipmentId = if (targetEquipment != null) {
                val updatedEq = targetEquipment.copy(
                    name = cleanName.ifBlank { targetEquipment.name },
                    serialNo = serialNo.trim().ifBlank { targetEquipment.serialNo },
                    previousLocation = targetEquipment.currentLocation.ifBlank { targetEquipment.previousLocation },
                    removedFrom = cleanLocation.ifBlank { targetEquipment.currentLocation },
                    currentLocation = "Electrical Maintenance Store",
                    status = EquipmentStatus.REPORTED.code,
                    photoPathsJson = PhotoStorage.mergePaths(targetEquipment.photoPathsJson, photoPaths),
                    updatedAt = now
                )
                db.equipmentDao().upsert(updatedEq)
                updatedEq.id
            } else {
                val newEq = EquipmentEntity(
                    id = "eq_${UUID.randomUUID().toString().take(8)}",
                    assetCode = cleanCode,
                    name = cleanName,
                    category = category.code,
                    serialNo = serialNo.trim(),
                    previousLocation = cleanLocation,
                    removedFrom = cleanLocation,
                    currentLocation = "Electrical Maintenance Store",
                    newInstalledLocation = "",
                    status = EquipmentStatus.REPORTED.code,
                    photoPathsJson = PhotoStorage.encodePaths(photoPaths),
                    createdById = actor.id,
                    createdByName = actor.name,
                    createdByRole = actor.role,
                    createdAt = now,
                    updatedAt = now
                )
                db.equipmentDao().upsert(newEq)
                db.historyEventDao().insertIgnore(
                    HistoryEventEntity(
                        id = "evt_${UUID.randomUUID().toString().take(8)}",
                        equipmentId = newEq.id,
                        assetCode = newEq.assetCode,
                        faultId = null,
                        eventType = HistoryEventType.ITEM_CREATED.code,
                        title = "Item Registered",
                        notes = "Registered on the spot during fault report.",
                        fromLocation = "",
                        toLocation = cleanLocation,
                        actorId = actor.id,
                        actorName = actor.name,
                        actorRole = actor.role,
                        photoPathsJson = "[]",
                        sourceLang = "en",
                        timestamp = now - 1000L
                    )
                )
                newEq.id
            }

            val faultId = "flt_${UUID.randomUUID().toString().take(8)}"
            val isElectrician = UserRole.fromCode(actor.role) == UserRole.ELECTRICIAN
            val fault = FaultReportEntity(
                id = faultId,
                equipmentId = equipmentId,
                assetCode = cleanCode.ifBlank { targetEquipment?.assetCode.orEmpty() },
                itemName = cleanName.ifBlank { targetEquipment?.name.orEmpty() },
                category = category.code,
                serialNo = serialNo.trim().ifBlank { targetEquipment?.serialNo.orEmpty() },
                removedFromLocation = cleanLocation,
                priority = priority.code,
                description = cleanDesc,
                sourceLang = sourceLang,
                status = EquipmentStatus.REPORTED.code,
                reportedById = actor.id,
                reportedByName = actor.name,
                reportedByRole = actor.role,
                reportedAt = now,
                isReadByElectrician = isElectrician,
                vendorName = "",
                workToBeDone = "",
                sentDate = "",
                expectedReturnDate = "",
                actualReturnDate = "",
                repairCost = "",
                reinstalledLocation = "",
                electricianNotes = "",
                electricianUpdatedByName = "",
                faultPhotoPathsJson = PhotoStorage.encodePaths(photoPaths),
                repairPhotoPathsJson = "[]",
                updatedAt = now
            )
            db.faultReportDao().upsert(fault)
            db.historyEventDao().insertIgnore(
                HistoryEventEntity(
                    id = "evt_${UUID.randomUUID().toString().take(8)}",
                    equipmentId = equipmentId,
                    assetCode = fault.assetCode,
                    faultId = faultId,
                    eventType = HistoryEventType.FAULT_REPORTED.code,
                    title = if (priority == FaultPriority.URGENT) "Urgent Fault Reported" else "Normal Fault Reported",
                    notes = cleanDesc,
                    fromLocation = cleanLocation,
                    toLocation = "Electrical Maintenance Store",
                    actorId = actor.id,
                    actorName = actor.name,
                    actorRole = actor.role,
                    photoPathsJson = PhotoStorage.encodePaths(photoPaths),
                    sourceLang = sourceLang,
                    timestamp = now
                )
            )
            db.userDao().updateLastActive(actor.id, now)
            onDone()
            if (_autoTranslateEnabled.value && _language.value.code != sourceLang) {
                translateAllEntries()
            }
        }
    }

    fun updateRepairDispatch(
        fault: FaultReportEntity,
        newStatus: EquipmentStatus,
        vendorName: String,
        workToBeDone: String,
        sentDate: String,
        expectedReturnDate: String,
        actualReturnDate: String,
        repairCost: String,
        reinstalledLocation: String,
        electricianNotes: String,
        additionalRepairPhotos: List<String>,
        onDone: () -> Unit
    ) {
        val actor = _currentUser.value ?: return
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val mergedRepairPhotos = PhotoStorage.mergePaths(fault.repairPhotoPathsJson, additionalRepairPhotos)
            val updatedFault = fault.copy(
                status = newStatus.code,
                vendorName = vendorName.trim(),
                workToBeDone = workToBeDone.trim(),
                sentDate = sentDate.trim(),
                expectedReturnDate = expectedReturnDate.trim(),
                actualReturnDate = actualReturnDate.trim(),
                repairCost = repairCost.trim(),
                reinstalledLocation = reinstalledLocation.trim(),
                electricianNotes = electricianNotes.trim(),
                electricianUpdatedByName = actor.name,
                repairPhotoPathsJson = mergedRepairPhotos,
                isReadByElectrician = true,
                updatedAt = now
            )
            db.faultReportDao().upsert(updatedFault)

            val eq = db.equipmentDao().findById(fault.equipmentId)
            val fromLoc = eq?.currentLocation.orEmpty().ifBlank { fault.removedFromLocation }
            val toLoc = when (newStatus) {
                EquipmentStatus.IN_STORE -> "Electrical Maintenance Store"
                EquipmentStatus.SENT_FOR_REPAIR -> vendorName.trim().ifBlank { "External Repair Workshop" }
                EquipmentStatus.RETURNED_READY -> "Spare Rack (Tested Ready)"
                EquipmentStatus.REINSTALLED -> reinstalledLocation.trim().ifBlank { fault.removedFromLocation }
                EquipmentStatus.SCRAPPED -> "Scrap Yard"
                else -> fromLoc
            }

            if (eq != null) {
                val updatedEq = eq.copy(
                    previousLocation = if (toLoc != eq.currentLocation) eq.currentLocation else eq.previousLocation,
                    currentLocation = toLoc,
                    newInstalledLocation = if (newStatus == EquipmentStatus.REINSTALLED) toLoc else eq.newInstalledLocation,
                    status = newStatus.code,
                    photoPathsJson = PhotoStorage.mergePaths(eq.photoPathsJson, additionalRepairPhotos),
                    updatedAt = now
                )
                db.equipmentDao().upsert(updatedEq)
            }

            val summaryNotes = buildString {
                if (vendorName.isNotBlank()) append("Vendor: ${vendorName.trim()}. ")
                if (workToBeDone.isNotBlank()) append("Work: ${workToBeDone.trim()}. ")
                if (repairCost.isNotBlank()) append("Cost: ₹${repairCost.trim()}. ")
                if (electricianNotes.isNotBlank()) append(electricianNotes.trim())
            }.trim().ifBlank { "Status changed to ${newStatus.code}" }

            db.historyEventDao().insertIgnore(
                HistoryEventEntity(
                    id = "evt_${UUID.randomUUID().toString().take(8)}",
                    equipmentId = fault.equipmentId,
                    assetCode = fault.assetCode,
                    faultId = fault.id,
                    eventType = if (newStatus == EquipmentStatus.REINSTALLED) {
                        HistoryEventType.INSTALLED.code
                    } else {
                        HistoryEventType.STATUS_CHANGED.code
                    },
                    title = "Status → ${newStatus.name.replace('_', ' ')}",
                    notes = summaryNotes,
                    fromLocation = fromLoc,
                    toLocation = toLoc,
                    actorId = actor.id,
                    actorName = actor.name,
                    actorRole = actor.role,
                    photoPathsJson = PhotoStorage.encodePaths(additionalRepairPhotos),
                    sourceLang = TranslationRepository.detectLikelyLanguage(summaryNotes).code,
                    timestamp = now
                )
            )
            db.userDao().updateLastActive(actor.id, now)
            onDone()
        }
    }

    fun registerStandaloneEquipment(
        assetCode: String,
        name: String,
        category: EquipmentCategory,
        serialNo: String,
        location: String,
        photoPaths: List<String>,
        onDone: () -> Unit
    ) {
        val actor = _currentUser.value ?: return
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val cleanCode = assetCode.trim().uppercase()
            val existing = db.equipmentDao().findByAssetCode(cleanCode)
            if (existing != null) {
                db.equipmentDao().upsert(
                    existing.copy(
                        name = name.trim().ifBlank { existing.name },
                        serialNo = serialNo.trim().ifBlank { existing.serialNo },
                        currentLocation = location.trim().ifBlank { existing.currentLocation },
                        photoPathsJson = PhotoStorage.mergePaths(existing.photoPathsJson, photoPaths),
                        updatedAt = now
                    )
                )
                onDone()
                return@launch
            }
            val eq = EquipmentEntity(
                id = "eq_${UUID.randomUUID().toString().take(8)}",
                assetCode = cleanCode,
                name = name.trim(),
                category = category.code,
                serialNo = serialNo.trim(),
                previousLocation = "",
                removedFrom = "",
                currentLocation = location.trim(),
                newInstalledLocation = location.trim(),
                status = EquipmentStatus.OPERATIONAL.code,
                photoPathsJson = PhotoStorage.encodePaths(photoPaths),
                createdById = actor.id,
                createdByName = actor.name,
                createdByRole = actor.role,
                createdAt = now,
                updatedAt = now
            )
            db.equipmentDao().upsert(eq)
            db.historyEventDao().insertIgnore(
                HistoryEventEntity(
                    id = "evt_${UUID.randomUUID().toString().take(8)}",
                    equipmentId = eq.id,
                    assetCode = eq.assetCode,
                    faultId = null,
                    eventType = HistoryEventType.ITEM_CREATED.code,
                    title = "Item Registered",
                    notes = "Added to factory electrical inventory at ${location.trim()}.",
                    fromLocation = "",
                    toLocation = location.trim(),
                    actorId = actor.id,
                    actorName = actor.name,
                    actorRole = actor.role,
                    photoPathsJson = PhotoStorage.encodePaths(photoPaths),
                    sourceLang = "en",
                    timestamp = now
                )
            )
            db.userDao().updateLastActive(actor.id, now)
            onDone()
        }
    }

    fun updateEquipmentLocation(
        equipmentItem: EquipmentEntity,
        action: LocationActionType,
        newLocation: String,
        remarks: String,
        photoPaths: List<String>,
        onDone: () -> Unit
    ) {
        val actor = _currentUser.value ?: return
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val cleanNew = newLocation.trim()
            val oldLoc = equipmentItem.currentLocation

            val updatedEq = when (action) {
                LocationActionType.MOVE -> equipmentItem.copy(
                    previousLocation = oldLoc,
                    currentLocation = cleanNew,
                    photoPathsJson = PhotoStorage.mergePaths(equipmentItem.photoPathsJson, photoPaths),
                    updatedAt = now
                )
                LocationActionType.INSTALL -> equipmentItem.copy(
                    previousLocation = oldLoc,
                    currentLocation = cleanNew,
                    newInstalledLocation = cleanNew,
                    status = EquipmentStatus.OPERATIONAL.code,
                    photoPathsJson = PhotoStorage.mergePaths(equipmentItem.photoPathsJson, photoPaths),
                    updatedAt = now
                )
                LocationActionType.REMOVE -> equipmentItem.copy(
                    previousLocation = oldLoc,
                    removedFrom = oldLoc,
                    currentLocation = cleanNew.ifBlank { "Electrical Maintenance Store" },
                    status = EquipmentStatus.IN_STORE.code,
                    photoPathsJson = PhotoStorage.mergePaths(equipmentItem.photoPathsJson, photoPaths),
                    updatedAt = now
                )
            }
            db.equipmentDao().upsert(updatedEq)

            val eventType = when (action) {
                LocationActionType.MOVE -> HistoryEventType.LOCATION_MOVED
                LocationActionType.INSTALL -> HistoryEventType.INSTALLED
                LocationActionType.REMOVE -> HistoryEventType.REMOVED
            }
            val title = when (action) {
                LocationActionType.MOVE -> "Equipment Moved"
                LocationActionType.INSTALL -> "Equipment Installed"
                LocationActionType.REMOVE -> "Equipment Removed"
            }
            val cleanRemarks = remarks.trim().ifBlank { "$title: $oldLoc → ${updatedEq.currentLocation}" }
            db.historyEventDao().insertIgnore(
                HistoryEventEntity(
                    id = "evt_${UUID.randomUUID().toString().take(8)}",
                    equipmentId = equipmentItem.id,
                    assetCode = equipmentItem.assetCode,
                    faultId = null,
                    eventType = eventType.code,
                    title = title,
                    notes = cleanRemarks,
                    fromLocation = oldLoc,
                    toLocation = updatedEq.currentLocation,
                    actorId = actor.id,
                    actorName = actor.name,
                    actorRole = actor.role,
                    photoPathsJson = PhotoStorage.encodePaths(photoPaths),
                    sourceLang = TranslationRepository.detectLikelyLanguage(cleanRemarks).code,
                    timestamp = now
                )
            )
            db.userDao().updateLastActive(actor.id, now)
            onDone()
        }
    }

    fun attachPhotosToEquipment(item: EquipmentEntity, newPaths: List<String>) {
        if (newPaths.isEmpty()) return
        val actor = _currentUser.value ?: return
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val merged = PhotoStorage.mergePaths(item.photoPathsJson, newPaths)
            db.equipmentDao().upsert(item.copy(photoPathsJson = merged, updatedAt = now))
            db.historyEventDao().insertIgnore(
                HistoryEventEntity(
                    id = "evt_${UUID.randomUUID().toString().take(8)}",
                    equipmentId = item.id,
                    assetCode = item.assetCode,
                    faultId = null,
                    eventType = HistoryEventType.PHOTOS_ADDED.code,
                    title = "${newPaths.size} Photo(s) Attached",
                    notes = "Additional photo documentation attached to equipment record.",
                    fromLocation = item.currentLocation,
                    toLocation = item.currentLocation,
                    actorId = actor.id,
                    actorName = actor.name,
                    actorRole = actor.role,
                    photoPathsJson = PhotoStorage.encodePaths(newPaths),
                    sourceLang = "en",
                    timestamp = now
                )
            )
            db.userDao().updateLastActive(actor.id, now)
        }
    }

    fun attachPhotosToFault(fault: FaultReportEntity, newPaths: List<String>, asRepair: Boolean) {
        if (newPaths.isEmpty()) return
        val actor = _currentUser.value ?: return
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val updatedFault = if (asRepair) {
                fault.copy(
                    repairPhotoPathsJson = PhotoStorage.mergePaths(fault.repairPhotoPathsJson, newPaths),
                    updatedAt = now
                )
            } else {
                fault.copy(
                    faultPhotoPathsJson = PhotoStorage.mergePaths(fault.faultPhotoPathsJson, newPaths),
                    updatedAt = now
                )
            }
            db.faultReportDao().upsert(updatedFault)
            db.equipmentDao().findById(fault.equipmentId)?.let { eq ->
                db.equipmentDao().upsert(
                    eq.copy(
                        photoPathsJson = PhotoStorage.mergePaths(eq.photoPathsJson, newPaths),
                        updatedAt = now
                    )
                )
            }
            db.historyEventDao().insertIgnore(
                HistoryEventEntity(
                    id = "evt_${UUID.randomUUID().toString().take(8)}",
                    equipmentId = fault.equipmentId,
                    assetCode = fault.assetCode,
                    faultId = fault.id,
                    eventType = HistoryEventType.PHOTOS_ADDED.code,
                    title = "${newPaths.size} Photo(s) Added",
                    notes = if (asRepair) "Repair inspection photos attached." else "Fault report photos attached.",
                    fromLocation = fault.removedFromLocation,
                    toLocation = "",
                    actorId = actor.id,
                    actorName = actor.name,
                    actorRole = actor.role,
                    photoPathsJson = PhotoStorage.encodePaths(newPaths),
                    sourceLang = "en",
                    timestamp = now
                )
            )
            db.userDao().updateLastActive(actor.id, now)
        }
    }

    suspend fun compressPickedUris(uris: List<Uri>, remainingSlots: Int): List<String> {
        return withContext(Dispatchers.IO) {
            uris.take(remainingSlots).mapNotNull { uri ->
                PhotoStorage.compressAndSaveUri(appContext, uri)
            }
        }
    }

    suspend fun compressCapturedFile(file: File): String? {
        return PhotoStorage.compressAndSaveFile(appContext, file)
    }

    fun exportJsonToUri(uri: Uri, includePhotos: Boolean) {
        viewModelScope.launch {
            _syncState.value = SyncState.Working("Exporting JSON backup...")
            val result = runCatching {
                val json = syncManager.buildExportJson(includePhotos)
                syncManager.writeJsonToUri(uri, json).getOrThrow()
            }
            _syncState.value = result.fold(
                onSuccess = { SyncState.Success("Backup exported successfully.") },
                onFailure = { SyncState.Error(it.localizedMessage ?: "Export failed.") }
            )
        }
    }

    fun importJsonFromUri(uri: Uri) {
        viewModelScope.launch {
            _syncState.value = SyncState.Working("Smart merging JSON backup...")
            val result = runCatching {
                val raw = syncManager.readJsonFromUri(uri).getOrThrow()
                syncManager.smartMergeJson(raw).getOrThrow()
            }
            result.onSuccess { summary ->
                _lastMergeSummary.value = summary
                _syncState.value = SyncState.Success(
                    "Merged +${summary.equipmentAdded} items, +${summary.faultsAdded} faults, +${summary.historyAdded} events"
                )
            }.onFailure { err ->
                _syncState.value = SyncState.Error(err.localizedMessage ?: "Import failed.")
            }
        }
    }

    fun saveSyncUrl(url: String) {
        val clean = url.trim()
        prefs.syncUrl = clean
        _syncUrl.value = clean
        _syncState.value = SyncState.Success("Sync URL saved.")
    }

    fun pushToCloud() {
        val url = _syncUrl.value
        if (url.isBlank()) {
            _syncState.value = SyncState.Error("Enter and save a Sync URL first.")
            return
        }
        viewModelScope.launch {
            _syncState.value = SyncState.Working("Pushing to Sync URL...")
            syncManager.pushToSyncUrl(url).onSuccess { msg ->
                val now = System.currentTimeMillis()
                prefs.lastSyncedAt = now
                _lastSyncedAt.value = now
                _syncState.value = SyncState.Success(msg)
            }.onFailure { err ->
                _syncState.value = SyncState.Error(err.localizedMessage ?: "Push failed.")
            }
        }
    }

    fun pullAndMergeFromCloud() {
        val url = _syncUrl.value
        if (url.isBlank()) {
            _syncState.value = SyncState.Error("Enter and save a Sync URL first.")
            return
        }
        viewModelScope.launch {
            _syncState.value = SyncState.Working("Pulling & merging from Sync URL...")
            syncManager.pullAndMergeFromSyncUrl(url).onSuccess { summary ->
                val now = System.currentTimeMillis()
                prefs.lastSyncedAt = now
                _lastSyncedAt.value = now
                _lastMergeSummary.value = summary
                _syncState.value = SyncState.Success(
                    "Synced: +${summary.equipmentAdded} items, ~${summary.equipmentUpdated} upd, +${summary.faultsAdded} faults"
                )
            }.onFailure { err ->
                _syncState.value = SyncState.Error(err.localizedMessage ?: "Pull failed.")
            }
        }
    }

    fun clearSyncMessage() {
        _syncState.value = SyncState.Idle
    }
}
