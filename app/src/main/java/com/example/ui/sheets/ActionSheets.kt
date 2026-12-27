package com.example.ui.sheets

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.EquipmentEntity
import com.example.data.FaultReportEntity
import com.example.data.HistoryEventEntity
import com.example.data.PhotoStorage
import com.example.model.EquipmentCategory
import com.example.model.EquipmentStatus
import com.example.model.FaultPriority
import com.example.model.HistoryEventType
import com.example.model.LocationActionType
import com.example.model.PhotoViewerPayload
import com.example.model.UserRole
import com.example.ui.components.AssetCodeBadge
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.InlineAddPhotosButton
import com.example.ui.components.PhotoPickerSection
import com.example.ui.components.PhotoThumbnailStrip
import com.example.ui.components.RoleBadge
import com.example.ui.components.StatusBadge
import com.example.ui.components.TranslatedTextBlock
import com.example.ui.eventColor
import com.example.ui.formatShortDate
import com.example.ui.formatTimestamp
import com.example.ui.statusColors
import com.example.ui.theme.CautionAmber
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricBlueBright
import com.example.ui.theme.ElectricBlueContainer
import com.example.ui.theme.HazardRed
import com.example.ui.theme.HazardRedBright
import com.example.ui.theme.HazardRedContainer
import com.example.ui.theme.IndustrialBg
import com.example.ui.theme.IndustrialBorder
import com.example.ui.theme.IndustrialSurface
import com.example.ui.theme.IndustrialSurfaceElevated
import com.example.ui.theme.InfoCyan
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalAppStrings
import com.example.ui.theme.OperationalGreen
import com.example.ui.theme.SlateTextMuted
import com.example.ui.theme.SlateTextPrimary
import com.example.ui.theme.SlateTextSecondary
import java.io.File

@Composable
private fun sheetFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = ElectricBlue,
    unfocusedBorderColor = IndustrialBorder,
    focusedContainerColor = IndustrialBg,
    unfocusedContainerColor = IndustrialBg,
    focusedTextColor = SlateTextPrimary,
    unfocusedTextColor = SlateTextPrimary,
    focusedLabelColor = ElectricBlueBright,
    unfocusedLabelColor = SlateTextSecondary
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportFaultSheet(
    existingItems: List<EquipmentEntity>,
    onPickUris: suspend (List<Uri>, Int) -> List<String>,
    onCaptureFile: suspend (File) -> String?,
    onOpenPhotoViewer: (PhotoViewerPayload) -> Unit,
    onDismiss: () -> Unit,
    onSubmit: (
        existing: EquipmentEntity?,
        assetCode: String,
        itemName: String,
        category: EquipmentCategory,
        serialNo: String,
        removedFromLocation: String,
        priority: FaultPriority,
        description: String,
        photoPaths: List<String>
    ) -> Unit
) {
    val strings = LocalAppStrings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var useExisting by remember { mutableStateOf(existingItems.isNotEmpty()) }
    var selectedExisting by remember { mutableStateOf(existingItems.firstOrNull()) }

    var assetCode by remember { mutableStateOf(selectedExisting?.assetCode.orEmpty()) }
    var itemName by remember { mutableStateOf(selectedExisting?.name.orEmpty()) }
    var category by remember {
        mutableStateOf(EquipmentCategory.fromCode(selectedExisting?.category))
    }
    var serialNo by remember { mutableStateOf(selectedExisting?.serialNo.orEmpty()) }
    var removedFrom by remember { mutableStateOf(selectedExisting?.currentLocation.orEmpty()) }
    var priority by remember { mutableStateOf(FaultPriority.URGENT) }
    var description by remember { mutableStateOf("") }
    var photos by remember { mutableStateOf<List<String>>(emptyList()) }
    var validationError by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = IndustrialSurface,
        contentColor = SlateTextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 8.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SheetHeader(strings.reportFaultTitle, onDismiss)

            // Existing vs New item toggle
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = useExisting,
                    onClick = {
                        useExisting = true
                        selectedExisting?.let {
                            assetCode = it.assetCode
                            itemName = it.name
                            category = EquipmentCategory.fromCode(it.category)
                            serialNo = it.serialNo
                            removedFrom = it.currentLocation
                        }
                    },
                    label = { Text(strings.selectExistingItem) },
                    modifier = Modifier.weight(1f),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ElectricBlueContainer,
                        selectedLabelColor = ElectricBlueBright,
                        containerColor = IndustrialBg,
                        labelColor = SlateTextSecondary
                    )
                )
                FilterChip(
                    selected = !useExisting,
                    onClick = {
                        useExisting = false
                        selectedExisting = null
                        assetCode = ""
                        itemName = ""
                        serialNo = ""
                        removedFrom = ""
                    },
                    label = { Text(strings.registerNewItem) },
                    modifier = Modifier.weight(1f),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ElectricBlueContainer,
                        selectedLabelColor = ElectricBlueBright,
                        containerColor = IndustrialBg,
                        labelColor = SlateTextSecondary
                    )
                )
            }

            if (useExisting && existingItems.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    existingItems.forEach { eq ->
                        val picked = selectedExisting?.id == eq.id
                        FilterChip(
                            selected = picked,
                            onClick = {
                                selectedExisting = eq
                                assetCode = eq.assetCode
                                itemName = eq.name
                                category = EquipmentCategory.fromCode(eq.category)
                                serialNo = eq.serialNo
                                removedFrom = eq.currentLocation
                            },
                            label = {
                                Text(
                                    text = "${eq.assetCode}",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    maxLines = 1
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ElectricBlue,
                                selectedLabelColor = Color.White,
                                containerColor = IndustrialBg,
                                labelColor = SlateTextSecondary
                            )
                        )
                    }
                }
            }

            OutlinedTextField(
                value = assetCode,
                onValueChange = { assetCode = it; validationError = null },
                label = { Text("${strings.assetCode} *") },
                singleLine = true,
                colors = sheetFieldColors(),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth().testTag("fault_asset_code_input")
            )

            OutlinedTextField(
                value = itemName,
                onValueChange = { itemName = it; validationError = null },
                label = { Text("${strings.itemName} *") },
                singleLine = true,
                colors = sheetFieldColors(),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth().testTag("fault_item_name_input")
            )

            Text(strings.category, style = MaterialTheme.typography.labelLarge, color = SlateTextSecondary)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                EquipmentCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = { category = cat },
                        label = { Text(strings.categoryLabel(cat), maxLines = 1) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ElectricBlueContainer,
                            selectedLabelColor = ElectricBlueBright,
                            containerColor = IndustrialBg,
                            labelColor = SlateTextSecondary
                        )
                    )
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = serialNo,
                    onValueChange = { serialNo = it },
                    label = { Text(strings.serialNo) },
                    singleLine = true,
                    colors = sheetFieldColors(),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = removedFrom,
                    onValueChange = { removedFrom = it; validationError = null },
                    label = { Text("${strings.removedFromLocation} *") },
                    singleLine = true,
                    colors = sheetFieldColors(),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1.3f)
                )
            }

            Text(strings.priority, style = MaterialTheme.typography.labelLarge, color = SlateTextSecondary)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FaultPriority.entries.forEach { p ->
                    val selected = priority == p
                    val isUrgent = p == FaultPriority.URGENT
                    FilterChip(
                        selected = selected,
                        onClick = { priority = p },
                        label = { Text(strings.priorityLabel(p)) },
                        modifier = Modifier.weight(1f),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = if (isUrgent) HazardRedContainer else ElectricBlueContainer,
                            selectedLabelColor = if (isUrgent) HazardRedBright else ElectricBlueBright,
                            containerColor = IndustrialBg,
                            labelColor = SlateTextSecondary
                        )
                    )
                }
            }

            OutlinedTextField(
                value = description,
                onValueChange = { description = it; validationError = null },
                label = { Text("${strings.faultDescription} *") },
                minLines = 3,
                colors = sheetFieldColors(),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth().testTag("fault_description_input")
            )

            PhotoPickerSection(
                paths = photos,
                onPickUris = onPickUris,
                onCaptureFile = onCaptureFile,
                onAddPhotos = { incoming -> photos = (photos + incoming).distinct().take(PhotoStorage.MAX_PHOTOS) },
                onRemoveAt = { idx -> photos = photos.toMutableList().also { it.removeAt(idx) } },
                onPreview = { idx -> onOpenPhotoViewer(PhotoViewerPayload(photos, idx, assetCode)) }
            )

            if (!validationError.isNullOrBlank()) {
                Text(validationError!!, style = MaterialTheme.typography.bodySmall, color = HazardRed)
            }

            Button(
                onClick = {
                    if (assetCode.isBlank() || itemName.isBlank() || removedFrom.isBlank() || description.isBlank()) {
                        validationError = strings.fillAllFields
                    } else {
                        onSubmit(
                            if (useExisting) selectedExisting else null,
                            assetCode, itemName, category, serialNo,
                            removedFrom, priority, description, photos
                        )
                    }
                },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = HazardRed),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("submit_fault_btn")
            ) {
                Text(strings.submitFault, fontWeight = FontWeight.Bold, color = Color.White)
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RepairDispatchSheet(
    fault: FaultReportEntity,
    isElectrician: Boolean,
    onPickUris: suspend (List<Uri>, Int) -> List<String>,
    onCaptureFile: suspend (File) -> String?,
    onAddColleaguePhotos: (List<String>) -> Unit,
    onOpenPhotoViewer: (PhotoViewerPayload) -> Unit,
    onDismiss: () -> Unit,
    onSave: (
        status: EquipmentStatus,
        vendorName: String,
        workToBeDone: String,
        sentDate: String,
        expectedReturnDate: String,
        actualReturnDate: String,
        repairCost: String,
        reinstalledLocation: String,
        electricianNotes: String,
        additionalRepairPhotos: List<String>
    ) -> Unit
) {
    val strings = LocalAppStrings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var status by remember(fault) { mutableStateOf(EquipmentStatus.fromCode(fault.status)) }
    var vendorName by remember(fault) { mutableStateOf(fault.vendorName) }
    var workToBeDone by remember(fault) { mutableStateOf(fault.workToBeDone) }
    var sentDate by remember(fault) { mutableStateOf(fault.sentDate) }
    var expectedReturnDate by remember(fault) { mutableStateOf(fault.expectedReturnDate) }
    var actualReturnDate by remember(fault) { mutableStateOf(fault.actualReturnDate) }
    var repairCost by remember(fault) { mutableStateOf(fault.repairCost) }
    var reinstalledLocation by remember(fault) { mutableStateOf(fault.reinstalledLocation) }
    var electricianNotes by remember(fault) { mutableStateOf(fault.electricianNotes) }
    var newRepairPhotos by remember { mutableStateOf<List<String>>(emptyList()) }
    var datePickerTarget by remember { mutableStateOf<String?>(null) }

    val existingFaultPhotos = remember(fault.faultPhotoPathsJson) { PhotoStorage.parsePaths(fault.faultPhotoPathsJson) }
    val existingRepairPhotos = remember(fault.repairPhotoPathsJson) { PhotoStorage.parsePaths(fault.repairPhotoPathsJson) }

    if (datePickerTarget != null) {
        val pickerState = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { datePickerTarget = null },
            confirmButton = {
                TextButton(onClick = {
                    val formatted = pickerState.selectedDateMillis?.let { formatShortDate(it) }.orEmpty()
                    if (formatted.isNotEmpty()) {
                        when (datePickerTarget) {
                            "sent" -> sentDate = formatted
                            "expected" -> expectedReturnDate = formatted
                            "actual" -> actualReturnDate = formatted
                        }
                    }
                    datePickerTarget = null
                }) { Text(strings.save) }
            },
            dismissButton = {
                TextButton(onClick = { datePickerTarget = null }) { Text(strings.cancel) }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = IndustrialSurface,
        contentColor = SlateTextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 8.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SheetHeader("${strings.repairDispatchTitle} · ${fault.assetCode}", onDismiss)

            if (!isElectrician) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = ElectricBlueContainer.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = strings.readOnlyColleagueHint,
                        modifier = Modifier.padding(10.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = ElectricBlueBright
                    )
                }
            }

            Text(strings.statusWorkflow, style = MaterialTheme.typography.labelLarge, color = SlateTextSecondary)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                EquipmentStatus.workflowSteps.forEach { step ->
                    val selected = status == step
                    val (fg, bg) = statusColors(step)
                    FilterChip(
                        selected = selected,
                        onClick = { if (isElectrician) status = step },
                        enabled = isElectrician || selected,
                        label = { Text(strings.statusLabel(step), maxLines = 1) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = bg,
                            selectedLabelColor = fg,
                            containerColor = IndustrialBg,
                            labelColor = SlateTextSecondary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = IndustrialBorder,
                            selectedBorderColor = fg
                        )
                    )
                }
            }

            OutlinedTextField(
                value = vendorName,
                onValueChange = { vendorName = it },
                label = { Text(strings.vendorWorkshop) },
                enabled = isElectrician,
                singleLine = true,
                colors = sheetFieldColors(),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = workToBeDone,
                onValueChange = { workToBeDone = it },
                label = { Text(strings.workToBeDone) },
                enabled = isElectrician,
                minLines = 2,
                colors = sheetFieldColors(),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            )

            // Date buttons
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DateFieldButton(
                    label = strings.sentDate,
                    value = sentDate,
                    enabled = isElectrician,
                    onClick = { datePickerTarget = "sent" },
                    modifier = Modifier.weight(1f)
                )
                DateFieldButton(
                    label = strings.expectedReturnDate,
                    value = expectedReturnDate,
                    enabled = isElectrician,
                    onClick = { datePickerTarget = "expected" },
                    modifier = Modifier.weight(1f)
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DateFieldButton(
                    label = strings.actualReturnDate,
                    value = actualReturnDate,
                    enabled = isElectrician,
                    onClick = { datePickerTarget = "actual" },
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = repairCost,
                    onValueChange = { repairCost = it },
                    label = { Text(strings.repairCost) },
                    enabled = isElectrician,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = sheetFieldColors(),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f)
                )
            }

            OutlinedTextField(
                value = reinstalledLocation,
                onValueChange = { reinstalledLocation = it },
                label = { Text(strings.reinstalledLocation) },
                enabled = isElectrician,
                singleLine = true,
                colors = sheetFieldColors(),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = electricianNotes,
                onValueChange = { electricianNotes = it },
                label = { Text(strings.electricianNotes) },
                enabled = isElectrician,
                minLines = 2,
                colors = sheetFieldColors(),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            )

            if (existingFaultPhotos.isNotEmpty()) {
                Text(strings.photosSection, style = MaterialTheme.typography.titleSmall, color = SlateTextSecondary)
                PhotoThumbnailStrip(
                    paths = existingFaultPhotos,
                    onPhotoClick = { idx -> onOpenPhotoViewer(PhotoViewerPayload(existingFaultPhotos, idx, fault.assetCode)) }
                )
            }

            if (isElectrician) {
                val combinedPreview = (existingRepairPhotos + newRepairPhotos).distinct()
                PhotoPickerSection(
                    paths = combinedPreview,
                    onPickUris = onPickUris,
                    onCaptureFile = onCaptureFile,
                    onAddPhotos = { incoming -> newRepairPhotos = (newRepairPhotos + incoming).distinct().take(PhotoStorage.MAX_PHOTOS) },
                    onRemoveAt = { idx ->
                        val path = combinedPreview.getOrNull(idx)
                        if (path != null && path in newRepairPhotos) {
                            newRepairPhotos = newRepairPhotos - path
                        }
                    },
                    onPreview = { idx -> onOpenPhotoViewer(PhotoViewerPayload(combinedPreview, idx, fault.assetCode)) },
                    title = strings.repairPhotos
                )

                Button(
                    onClick = {
                        onSave(
                            status, vendorName, workToBeDone, sentDate, expectedReturnDate,
                            actualReturnDate, repairCost, reinstalledLocation, electricianNotes, newRepairPhotos
                        )
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("save_repair_btn")
                ) {
                    Text(strings.saveRepairUpdate, fontWeight = FontWeight.Bold, color = Color.White)
                }
            } else {
                InlineAddPhotosButton(
                    currentCount = existingFaultPhotos.size,
                    onPickUris = onPickUris,
                    onCaptureFile = onCaptureFile,
                    onPhotosAdded = onAddColleaguePhotos
                )
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun DateFieldButton(
    label: String,
    value: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(enabled = enabled, onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = IndustrialBg,
        border = BorderStroke(1.dp, IndustrialBorder)
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = SlateTextSecondary, maxLines = 1)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier.padding(top = 3.dp)
            ) {
                Icon(Icons.Outlined.CalendarToday, null, modifier = Modifier.size(13.dp), tint = InfoCyan)
                Text(
                    text = value.ifBlank { "—" },
                    fontFamily = JetBrainsMonoFontFamily,
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateTextPrimary,
                    maxLines = 1
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MoveLocationSheet(
    item: EquipmentEntity,
    onPickUris: suspend (List<Uri>, Int) -> List<String>,
    onCaptureFile: suspend (File) -> String?,
    onOpenPhotoViewer: (PhotoViewerPayload) -> Unit,
    onDismiss: () -> Unit,
    onSave: (action: LocationActionType, newLocation: String, remarks: String, photos: List<String>) -> Unit
) {
    val strings = LocalAppStrings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var action by remember { mutableStateOf(LocationActionType.MOVE) }
    var targetLocation by remember { mutableStateOf("") }
    var remarks by remember { mutableStateOf("") }
    var photos by remember { mutableStateOf<List<String>>(emptyList()) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = IndustrialSurface,
        contentColor = SlateTextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 8.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SheetHeader("${strings.moveInstallRemove} · ${item.assetCode}", onDismiss)

            Text(
                text = "${strings.currentLocation}: ${item.currentLocation.ifBlank { strings.noLocationSet }}",
                style = MaterialTheme.typography.bodySmall,
                color = InfoCyan
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    LocationActionType.MOVE to strings.moveActionMove,
                    LocationActionType.INSTALL to strings.moveActionInstall,
                    LocationActionType.REMOVE to strings.moveActionRemove
                ).forEach { (type, label) ->
                    val selected = action == type
                    FilterChip(
                        selected = selected,
                        onClick = {
                            action = type
                            if (type == LocationActionType.REMOVE && targetLocation.isBlank()) {
                                targetLocation = "Electrical Maintenance Store"
                            }
                        },
                        label = { Text(label) },
                        modifier = Modifier.weight(1f),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ElectricBlueContainer,
                            selectedLabelColor = ElectricBlueBright,
                            containerColor = IndustrialBg,
                            labelColor = SlateTextSecondary
                        )
                    )
                }
            }

            OutlinedTextField(
                value = targetLocation,
                onValueChange = { targetLocation = it },
                label = { Text(strings.targetNewLocation) },
                singleLine = true,
                colors = sheetFieldColors(),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = remarks,
                onValueChange = { remarks = it },
                label = { Text(strings.remarks) },
                minLines = 2,
                colors = sheetFieldColors(),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            )

            PhotoPickerSection(
                paths = photos,
                onPickUris = onPickUris,
                onCaptureFile = onCaptureFile,
                onAddPhotos = { incoming -> photos = (photos + incoming).distinct().take(PhotoStorage.MAX_PHOTOS) },
                onRemoveAt = { idx -> photos = photos.toMutableList().also { it.removeAt(idx) } },
                onPreview = { idx -> onOpenPhotoViewer(PhotoViewerPayload(photos, idx, item.assetCode)) }
            )

            Button(
                onClick = { onSave(action, targetLocation, remarks, photos) },
                enabled = targetLocation.isNotBlank() || action == LocationActionType.REMOVE,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) {
                Text(strings.saveLocationUpdate, fontWeight = FontWeight.Bold, color = Color.White)
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FullHistorySheet(
    item: EquipmentEntity,
    events: List<HistoryEventEntity>,
    resolveText: (String, String) -> Pair<String, Boolean>,
    onPickUris: suspend (List<Uri>, Int) -> List<String>,
    onCaptureFile: suspend (File) -> String?,
    onAddPhotosToItem: (List<String>) -> Unit,
    onOpenPhotoViewer: (PhotoViewerPayload) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val itemPhotos = remember(item.photoPathsJson) { PhotoStorage.parsePaths(item.photoPathsJson) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = IndustrialSurface,
        contentColor = SlateTextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 640.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 8.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SheetHeader("${strings.historyTimelineTitle} · ${item.assetCode}", onDismiss)

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AssetCodeBadge(item.assetCode)
                StatusBadge(EquipmentStatus.fromCode(item.status))
                Text(item.name, style = MaterialTheme.typography.titleSmall, color = SlateTextPrimary)
            }

            InlineAddPhotosButton(
                currentCount = itemPhotos.size,
                onPickUris = onPickUris,
                onCaptureFile = onCaptureFile,
                onPhotosAdded = onAddPhotosToItem
            )

            if (itemPhotos.isNotEmpty()) {
                PhotoThumbnailStrip(
                    paths = itemPhotos,
                    onPhotoClick = { idx -> onOpenPhotoViewer(PhotoViewerPayload(itemPhotos, idx, item.assetCode)) }
                )
            }

            if (events.isEmpty()) {
                EmptyStateCard(icon = Icons.Outlined.CalendarToday, message = strings.noHistoryYet)
            } else {
                events.forEach { ev ->
                    val type = HistoryEventType.fromCode(ev.eventType)
                    val accent = eventColor(type)
                    val evPhotos = PhotoStorage.parsePaths(ev.photoPathsJson)
                    val (title, _) = resolveText(ev.title, ev.sourceLang)
                    val (notes, isTrans) = resolveText(ev.notes, ev.sourceLang)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Timeline node
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                modifier = Modifier
                                    .padding(top = 6.dp)
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(accent)
                            )
                            Box(
                                modifier = Modifier
                                    .width(2.dp)
                                    .height(56.dp)
                                    .background(IndustrialBorder)
                            )
                        }
                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            color = IndustrialBg,
                            border = BorderStroke(1.dp, IndustrialBorder)
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = strings.eventLabel(type),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = accent
                                    )
                                    Text(
                                        text = formatTimestamp(ev.timestamp),
                                        fontFamily = JetBrainsMonoFontFamily,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SlateTextMuted
                                    )
                                }
                                Text(title, style = MaterialTheme.typography.titleSmall, color = SlateTextPrimary)
                                if (ev.fromLocation.isNotBlank() || ev.toLocation.isNotBlank()) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Text(
                                            ev.fromLocation.ifBlank { "—" },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = SlateTextSecondary
                                        )
                                        Icon(
                                            Icons.AutoMirrored.Filled.ArrowForward,
                                            null,
                                            modifier = Modifier.size(12.dp),
                                            tint = InfoCyan
                                        )
                                        Text(
                                            ev.toLocation.ifBlank { "—" },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = OperationalGreen
                                        )
                                    }
                                }
                                if (ev.notes.isNotBlank()) {
                                    TranslatedTextBlock(ev.notes, notes, isTrans, ev.sourceLang)
                                }
                                if (evPhotos.isNotEmpty()) {
                                    PhotoThumbnailStrip(
                                        paths = evPhotos,
                                        onPhotoClick = { idx ->
                                            onOpenPhotoViewer(PhotoViewerPayload(evPhotos, idx, "${ev.assetCode} · $title"))
                                        }
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(ev.actorName, style = MaterialTheme.typography.labelSmall, color = SlateTextSecondary)
                                    RoleBadge(UserRole.fromCode(ev.actorRole))
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddItemSheet(
    onPickUris: suspend (List<Uri>, Int) -> List<String>,
    onCaptureFile: suspend (File) -> String?,
    onOpenPhotoViewer: (PhotoViewerPayload) -> Unit,
    onDismiss: () -> Unit,
    onSave: (assetCode: String, name: String, category: EquipmentCategory, serialNo: String, location: String, photos: List<String>) -> Unit
) {
    val strings = LocalAppStrings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var assetCode by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(EquipmentCategory.MOTOR) }
    var serialNo by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("") }
    var photos by remember { mutableStateOf<List<String>>(emptyList()) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = IndustrialSurface,
        contentColor = SlateTextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 8.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SheetHeader(strings.addItemBtn, onDismiss)
            OutlinedTextField(
                value = assetCode, onValueChange = { assetCode = it },
                label = { Text("${strings.assetCode} *") }, singleLine = true,
                colors = sheetFieldColors(), shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = name, onValueChange = { name = it },
                label = { Text("${strings.itemName} *") }, singleLine = true,
                colors = sheetFieldColors(), shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                EquipmentCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = { category = cat },
                        label = { Text(strings.categoryLabel(cat)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ElectricBlueContainer,
                            selectedLabelColor = ElectricBlueBright,
                            containerColor = IndustrialBg,
                            labelColor = SlateTextSecondary
                        )
                    )
                }
            }
            OutlinedTextField(
                value = serialNo, onValueChange = { serialNo = it },
                label = { Text(strings.serialNo) }, singleLine = true,
                colors = sheetFieldColors(), shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = location, onValueChange = { location = it },
                label = { Text("${strings.currentLocation} *") }, singleLine = true,
                colors = sheetFieldColors(), shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            )
            PhotoPickerSection(
                paths = photos,
                onPickUris = onPickUris,
                onCaptureFile = onCaptureFile,
                onAddPhotos = { incoming -> photos = (photos + incoming).distinct().take(PhotoStorage.MAX_PHOTOS) },
                onRemoveAt = { idx -> photos = photos.toMutableList().also { it.removeAt(idx) } },
                onPreview = { idx -> onOpenPhotoViewer(PhotoViewerPayload(photos, idx, assetCode)) }
            )
            Button(
                onClick = { onSave(assetCode, name, category, serialNo, location, photos) },
                enabled = assetCode.isNotBlank() && name.isNotBlank() && location.isNotBlank(),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) {
                Text(strings.save, fontWeight = FontWeight.Bold, color = Color.White)
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun SheetHeader(title: String, onDismiss: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = SlateTextPrimary,
            modifier = Modifier.weight(1f)
        )
        IconButton(onClick = onDismiss) {
            Icon(Icons.Outlined.Close, contentDescription = "Close", tint = SlateTextSecondary)
        }
    }
}
