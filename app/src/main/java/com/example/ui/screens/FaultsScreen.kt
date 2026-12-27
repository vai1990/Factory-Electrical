package com.example.ui.screens

import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.ReportProblem
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.FaultReportEntity
import com.example.data.PhotoStorage
import com.example.model.EquipmentCategory
import com.example.model.EquipmentStatus
import com.example.model.FaultPriority
import com.example.model.PhotoViewerPayload
import com.example.model.TranslationState
import com.example.model.UserRole
import com.example.ui.components.AssetCodeBadge
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.InlineAddPhotosButton
import com.example.ui.components.PhotoThumbnailStrip
import com.example.ui.components.PriorityBadge
import com.example.ui.components.RoleBadge
import com.example.ui.components.StatusBadge
import com.example.ui.components.TranslatedTextBlock
import com.example.ui.formatRelativeTime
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
fun FaultsScreen(
    faults: List<FaultReportEntity>,
    currentUserRole: UserRole,
    unreadCount: Int,
    translationState: TranslationState,
    resolveText: (String, String) -> Pair<String, Boolean>,
    onRetryTranslate: () -> Unit,
    onMarkAllRead: () -> Unit,
    onOpenRepair: (FaultReportEntity) -> Unit,
    onPickUris: suspend (List<Uri>, Int) -> List<String>,
    onCaptureFile: suspend (File) -> String?,
    onAddPhotosToFault: (FaultReportEntity, List<String>) -> Unit,
    onOpenPhotoViewer: (PhotoViewerPayload) -> Unit
) {
    val strings = LocalAppStrings.current
    var search by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf("ALL") }

    val openCount = remember(faults) {
        faults.count {
            val st = EquipmentStatus.fromCode(it.status)
            st != EquipmentStatus.REINSTALLED && st != EquipmentStatus.SCRAPPED
        }
    }
    val urgentCount = remember(faults) {
        faults.count {
            it.priority == FaultPriority.URGENT.code &&
                it.status != EquipmentStatus.REINSTALLED.code &&
                it.status != EquipmentStatus.SCRAPPED.code
        }
    }
    val repairCount = remember(faults) { faults.count { it.status == EquipmentStatus.SENT_FOR_REPAIR.code } }
    val readyCount = remember(faults) { faults.count { it.status == EquipmentStatus.RETURNED_READY.code } }

    val filtered = remember(faults, search, selectedFilter) {
        faults.filter { f ->
            val matchesFilter = when (selectedFilter) {
                "ALL" -> true
                "URGENT" -> f.priority == FaultPriority.URGENT.code
                else -> f.status == selectedFilter
            }
            val q = search.trim().lowercase()
            val matchesSearch = q.isEmpty() ||
                f.assetCode.lowercase().contains(q) ||
                f.itemName.lowercase().contains(q) ||
                f.removedFromLocation.lowercase().contains(q) ||
                f.description.lowercase().contains(q) ||
                f.reportedByName.lowercase().contains(q)
            matchesFilter && matchesSearch
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(IndustrialBg),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Urgent Electrician Alert Banner
        if (currentUserRole == UserRole.ELECTRICIAN && unreadCount > 0) {
            item(key = "urgent_banner") {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = HazardRedContainer,
                    border = BorderStroke(1.5.dp, HazardRed)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.NotificationsActive,
                            contentDescription = strings.urgentAlertsTitle,
                            tint = HazardRed,
                            modifier = Modifier.size(26.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${strings.urgentAlertsTitle} ($unreadCount)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = HazardRedBright
                            )
                            Text(
                                text = "$unreadCount ${strings.unreadFaultsMsg}",
                                style = MaterialTheme.typography.bodySmall,
                                color = SlateTextPrimary
                            )
                        }
                        TextButton(
                            onClick = onMarkAllRead,
                            modifier = Modifier.testTag("mark_all_read_btn")
                        ) {
                            Text(strings.markAllRead, color = HazardRedBright, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Translation status banner if active or error
        item(key = "translation_status") {
            AnimatedVisibility(visible = translationState is TranslationState.Translating || translationState is TranslationState.Error) {
                when (translationState) {
                    is TranslationState.Translating -> {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = ElectricBlueContainer,
                            border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "${strings.translatingStatus} (${translationState.count})",
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                style = MaterialTheme.typography.bodySmall,
                                color = ElectricBlueBright
                            )
                        }
                    }
                    is TranslationState.Error -> {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = HazardRedContainer,
                            border = BorderStroke(1.dp, HazardRed.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = translationState.message,
                                    modifier = Modifier.weight(1f),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = HazardRedBright,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                TextButton(onClick = onRetryTranslate) {
                                    Text(strings.translationRetry, color = HazardRedBright)
                                }
                            }
                        }
                    }
                    else -> {}
                }
            }
        }

        // KPI Strip
        item(key = "kpi_strip") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                KpiCard(strings.kpiOpen, openCount, ElectricBlueBright, Modifier.weight(1f))
                KpiCard(strings.kpiUrgent, urgentCount, HazardRed, Modifier.weight(1f))
                KpiCard(strings.kpiAtVendor, repairCount, InfoCyan, Modifier.weight(1f))
                KpiCard(strings.kpiReady, readyCount, OperationalGreen, Modifier.weight(1f))
            }
        }

        // Search
        item(key = "search_bar") {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text(strings.searchPlaceholder, color = SlateTextMuted) },
                leadingIcon = { Icon(Icons.Outlined.Search, null, tint = SlateTextSecondary) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = ElectricBlue,
                    unfocusedBorderColor = IndustrialBorder,
                    focusedContainerColor = IndustrialSurface,
                    unfocusedContainerColor = IndustrialSurface,
                    focusedTextColor = SlateTextPrimary,
                    unfocusedTextColor = SlateTextPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("faults_search_input")
            )
        }

        // Filter Chips
        item(key = "filter_chips") {
            val chips = listOf(
                "ALL" to strings.filterAll,
                "URGENT" to strings.priorityUrgent,
                EquipmentStatus.REPORTED.code to strings.statusReported,
                EquipmentStatus.IN_STORE.code to strings.statusInStore,
                EquipmentStatus.SENT_FOR_REPAIR.code to strings.statusSentRepair,
                EquipmentStatus.RETURNED_READY.code to strings.statusReturnedReady,
                EquipmentStatus.REINSTALLED.code to strings.statusReinstalled,
                EquipmentStatus.SCRAPPED.code to strings.statusScrapped
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                chips.forEach { (key, label) ->
                    val selected = selectedFilter == key
                    FilterChip(
                        selected = selected,
                        onClick = { selectedFilter = key },
                        label = { Text(label, maxLines = 1) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = if (key == "URGENT") HazardRedContainer else ElectricBlueContainer,
                            selectedLabelColor = if (key == "URGENT") HazardRedBright else ElectricBlueBright,
                            containerColor = IndustrialSurface,
                            labelColor = SlateTextSecondary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = IndustrialBorder,
                            selectedBorderColor = if (key == "URGENT") HazardRed else ElectricBlue
                        )
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item(key = "empty") {
                EmptyStateCard(
                    icon = Icons.Outlined.CheckCircle,
                    message = strings.noFaultsFound
                )
            }
        } else {
            items(filtered, key = { it.id }) { fault ->
                FaultCard(
                    fault = fault,
                    currentUserRole = currentUserRole,
                    resolveText = resolveText,
                    onOpenRepair = { onOpenRepair(fault) },
                    onPickUris = onPickUris,
                    onCaptureFile = onCaptureFile,
                    onAddPhotos = { paths -> onAddPhotosToFault(fault, paths) },
                    onOpenPhotoViewer = onOpenPhotoViewer
                )
            }
        }
    }
}

@Composable
private fun KpiCard(
    label: String,
    value: Int,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = IndustrialSurface,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.28f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = value.toString(),
                fontFamily = JetBrainsMonoFontFamily,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = accent
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = SlateTextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun FaultCard(
    fault: FaultReportEntity,
    currentUserRole: UserRole,
    resolveText: (String, String) -> Pair<String, Boolean>,
    onOpenRepair: () -> Unit,
    onPickUris: suspend (List<Uri>, Int) -> List<String>,
    onCaptureFile: suspend (File) -> String?,
    onAddPhotos: (List<String>) -> Unit,
    onOpenPhotoViewer: (PhotoViewerPayload) -> Unit
) {
    val strings = LocalAppStrings.current
    val status = EquipmentStatus.fromCode(fault.status)
    val priority = FaultPriority.fromCode(fault.priority)
    val category = EquipmentCategory.fromCode(fault.category)
    val isUnreadAlert = currentUserRole == UserRole.ELECTRICIAN && !fault.isReadByElectrician

    val faultPhotos = remember(fault.faultPhotoPathsJson) { PhotoStorage.parsePaths(fault.faultPhotoPathsJson) }
    val repairPhotos = remember(fault.repairPhotoPathsJson) { PhotoStorage.parsePaths(fault.repairPhotoPathsJson) }
    val combinedPhotos = remember(faultPhotos, repairPhotos) { (faultPhotos + repairPhotos).distinct() }

    val (displayDesc, isDescTranslated) = resolveText(fault.description, fault.sourceLang)
    val (displayWork, isWorkTranslated) = resolveText(fault.workToBeDone, "en")

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = IndustrialSurface,
        border = BorderStroke(
            width = if (isUnreadAlert || priority == FaultPriority.URGENT && status == EquipmentStatus.REPORTED) 1.5.dp else 1.dp,
            color = if (isUnreadAlert) HazardRed else if (priority == FaultPriority.URGENT && status == EquipmentStatus.REPORTED) HazardRed.copy(alpha = 0.65f) else IndustrialBorder
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AssetCodeBadge(fault.assetCode)
                    PriorityBadge(priority)
                    if (isUnreadAlert) {
                        Surface(
                            shape = RoundedCornerShape(5.dp),
                            color = HazardRed
                        ) {
                            Text(
                                text = "NEW",
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }
                StatusBadge(status)
            }

            // Title & category
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = fault.itemName,
                    style = MaterialTheme.typography.titleMedium,
                    color = SlateTextPrimary
                )
                Text(
                    text = buildString {
                        append(strings.categoryLabel(category))
                        if (fault.serialNo.isNotBlank()) append(" · SN: ${fault.serialNo}")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateTextSecondary
                )
            }

            // Removed-from location pill
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.LocationOn,
                    contentDescription = null,
                    modifier = Modifier.size(15.dp),
                    tint = CautionAmber
                )
                Text(
                    text = fault.removedFromLocation.ifBlank { strings.noLocationSet },
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateTextSecondary
                )
            }

            // Fault description with auto-translation
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = IndustrialSurfaceElevated,
                modifier = Modifier.fillMaxWidth()
            ) {
                TranslatedTextBlock(
                    originalText = fault.description,
                    translatedText = displayDesc,
                    isTranslated = isDescTranslated,
                    sourceLangCode = fault.sourceLang,
                    modifier = Modifier.padding(10.dp)
                )
            }

            // Vendor / Cost preview if assigned
            if (fault.vendorName.isNotBlank() || fault.repairCost.isNotBlank() || fault.workToBeDone.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = ElectricBlueContainer.copy(alpha = 0.35f),
                    border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (fault.vendorName.isNotBlank()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Outlined.Storefront, null, modifier = Modifier.size(14.dp), tint = InfoCyan)
                                    Text(
                                        text = fault.vendorName,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = InfoCyan,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            if (fault.repairCost.isNotBlank()) {
                                Text(
                                    text = "₹${fault.repairCost}",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = OperationalGreen
                                )
                            }
                        }
                        if (fault.workToBeDone.isNotBlank()) {
                            TranslatedTextBlock(
                                originalText = fault.workToBeDone,
                                translatedText = displayWork,
                                isTranslated = isWorkTranslated,
                                sourceLangCode = "en",
                                maxLines = 2
                            )
                        }
                        if (fault.expectedReturnDate.isNotBlank()) {
                            Text(
                                text = "${strings.expectedReturnDate}: ${fault.expectedReturnDate}",
                                fontFamily = JetBrainsMonoFontFamily,
                                style = MaterialTheme.typography.labelSmall,
                                color = SlateTextSecondary
                            )
                        }
                    }
                }
            }

            // Photos strip
            if (combinedPhotos.isNotEmpty()) {
                PhotoThumbnailStrip(
                    paths = combinedPhotos,
                    onPhotoClick = { idx ->
                        onOpenPhotoViewer(PhotoViewerPayload(combinedPhotos, idx, "${fault.assetCode} · ${fault.itemName}"))
                    },
                    caption = fault.assetCode
                )
            }

            // Reporter footer
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = fault.reportedByName,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = SlateTextSecondary
                    )
                    RoleBadge(UserRole.fromCode(fault.reportedByRole))
                }
                Text(
                    text = formatRelativeTime(fault.reportedAt),
                    fontFamily = JetBrainsMonoFontFamily,
                    style = MaterialTheme.typography.labelSmall,
                    color = SlateTextMuted
                )
            }

            // Action buttons row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                InlineAddPhotosButton(
                    currentCount = faultPhotos.size,
                    onPickUris = onPickUris,
                    onCaptureFile = onCaptureFile,
                    onPhotosAdded = onAddPhotos,
                    modifier = Modifier.weight(1f)
                )
                if (currentUserRole == UserRole.ELECTRICIAN) {
                    Button(
                        onClick = onOpenRepair,
                        shape = RoundedCornerShape(9.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                        modifier = Modifier.testTag("manage_repair_btn_${fault.id}")
                    ) {
                        Icon(Icons.Outlined.Build, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(strings.manageRepair, maxLines = 1, style = MaterialTheme.typography.labelMedium)
                    }
                } else {
                    OutlinedButton(
                        onClick = onOpenRepair,
                        shape = RoundedCornerShape(9.dp),
                        border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.6f)),
                        modifier = Modifier.testTag("view_fault_btn_${fault.id}")
                    ) {
                        Icon(Icons.Outlined.Visibility, null, modifier = Modifier.size(16.dp), tint = ElectricBlueBright)
                        Spacer(Modifier.width(5.dp))
                        Text(strings.viewDetails, maxLines = 1, style = MaterialTheme.typography.labelMedium, color = ElectricBlueBright)
                    }
                }
            }
        }
    }
}
