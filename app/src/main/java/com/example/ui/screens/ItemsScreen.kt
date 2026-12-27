package com.example.ui.screens

import android.net.Uri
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SwapHoriz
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
import com.example.data.EquipmentEntity
import com.example.data.PhotoStorage
import com.example.model.EquipmentCategory
import com.example.model.EquipmentStatus
import com.example.model.PhotoViewerPayload
import com.example.ui.categoryIcon
import com.example.ui.components.AssetCodeBadge
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.InlineAddPhotosButton
import com.example.ui.components.PhotoThumbnailStrip
import com.example.ui.components.StatusBadge
import com.example.ui.theme.CautionAmber
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricBlueBright
import com.example.ui.theme.ElectricBlueContainer
import com.example.ui.theme.IndustrialBg
import com.example.ui.theme.IndustrialBorder
import com.example.ui.theme.IndustrialSurface
import com.example.ui.theme.IndustrialSurfaceElevated
import com.example.ui.theme.InfoCyan
import com.example.ui.theme.LocalAppStrings
import com.example.ui.theme.OperationalGreen
import com.example.ui.theme.SlateTextMuted
import com.example.ui.theme.SlateTextPrimary
import com.example.ui.theme.SlateTextSecondary
import java.io.File

@Composable
fun ItemsScreen(
    items: List<EquipmentEntity>,
    onAddItemClick: () -> Unit,
    onMoveLocationClick: (EquipmentEntity) -> Unit,
    onFullHistoryClick: (EquipmentEntity) -> Unit,
    onPickUris: suspend (List<Uri>, Int) -> List<String>,
    onCaptureFile: suspend (File) -> String?,
    onAddPhotosToItem: (EquipmentEntity, List<String>) -> Unit,
    onOpenPhotoViewer: (PhotoViewerPayload) -> Unit
) {
    val strings = LocalAppStrings.current
    var search by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("ALL") }

    val filtered = remember(items, search, selectedCategory) {
        items.filter { item ->
            val matchCat = selectedCategory == "ALL" || item.category == selectedCategory
            val q = search.trim().lowercase()
            val matchQ = q.isEmpty() ||
                item.assetCode.lowercase().contains(q) ||
                item.name.lowercase().contains(q) ||
                item.serialNo.lowercase().contains(q) ||
                item.currentLocation.lowercase().contains(q) ||
                item.previousLocation.lowercase().contains(q) ||
                item.removedFrom.lowercase().contains(q)
            matchCat && matchQ
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(IndustrialBg),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "header_search") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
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
                        .weight(1f)
                        .testTag("items_search_input")
                )
                Button(
                    onClick = onAddItemClick,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                    modifier = Modifier.testTag("add_equipment_btn")
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = strings.addItemBtn, modifier = Modifier.size(20.dp))
                }
            }
        }

        item(key = "category_chips") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedCategory == "ALL",
                    onClick = { selectedCategory = "ALL" },
                    label = { Text(strings.filterAll) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ElectricBlueContainer,
                        selectedLabelColor = ElectricBlueBright,
                        containerColor = IndustrialSurface,
                        labelColor = SlateTextSecondary
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = selectedCategory == "ALL",
                        borderColor = IndustrialBorder,
                        selectedBorderColor = ElectricBlue
                    )
                )
                EquipmentCategory.entries.forEach { cat ->
                    val selected = selectedCategory == cat.code
                    FilterChip(
                        selected = selected,
                        onClick = { selectedCategory = cat.code },
                        label = { Text(strings.categoryLabel(cat), maxLines = 1) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ElectricBlueContainer,
                            selectedLabelColor = ElectricBlueBright,
                            containerColor = IndustrialSurface,
                            labelColor = SlateTextSecondary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = IndustrialBorder,
                            selectedBorderColor = ElectricBlue
                        )
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item(key = "empty_items") {
                EmptyStateCard(
                    icon = Icons.Outlined.Inventory2,
                    message = strings.noItemsFound
                )
            }
        } else {
            items(filtered, key = { it.id }) { item ->
                EquipmentLocationCard(
                    item = item,
                    onMoveClick = { onMoveLocationClick(item) },
                    onHistoryClick = { onFullHistoryClick(item) },
                    onPickUris = onPickUris,
                    onCaptureFile = onCaptureFile,
                    onAddPhotos = { paths -> onAddPhotosToItem(item, paths) },
                    onOpenPhotoViewer = onOpenPhotoViewer
                )
            }
        }
    }
}

@Composable
private fun EquipmentLocationCard(
    item: EquipmentEntity,
    onMoveClick: () -> Unit,
    onHistoryClick: () -> Unit,
    onPickUris: suspend (List<Uri>, Int) -> List<String>,
    onCaptureFile: suspend (File) -> String?,
    onAddPhotos: (List<String>) -> Unit,
    onOpenPhotoViewer: (PhotoViewerPayload) -> Unit
) {
    val strings = LocalAppStrings.current
    val category = EquipmentCategory.fromCode(item.category)
    val status = EquipmentStatus.fromCode(item.status)
    val photos = remember(item.photoPathsJson) { PhotoStorage.parsePaths(item.photoPathsJson) }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = IndustrialSurface,
        border = BorderStroke(1.dp, IndustrialBorder)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = IndustrialSurfaceElevated,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = categoryIcon(category),
                                contentDescription = null,
                                tint = ElectricBlueBright,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    AssetCodeBadge(item.assetCode)
                }
                StatusBadge(status)
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = SlateTextPrimary
                )
                Text(
                    text = buildString {
                        append(strings.categoryLabel(category))
                        if (item.serialNo.isNotBlank()) append(" · SN: ${item.serialNo}")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateTextSecondary
                )
            }

            // 4-point Location Tracking Grid
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = IndustrialBg,
                border = BorderStroke(1.dp, IndustrialBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LocationCell(
                            label = strings.previousLocation,
                            value = item.previousLocation.ifBlank { strings.noLocationSet },
                            accent = SlateTextSecondary,
                            modifier = Modifier.weight(1f)
                        )
                        LocationCell(
                            label = strings.removedFrom,
                            value = item.removedFrom.ifBlank { strings.noLocationSet },
                            accent = CautionAmber,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LocationCell(
                            label = strings.currentLocation,
                            value = item.currentLocation.ifBlank { strings.noLocationSet },
                            accent = InfoCyan,
                            modifier = Modifier.weight(1f)
                        )
                        LocationCell(
                            label = strings.newInstalledLocation,
                            value = item.newInstalledLocation.ifBlank { strings.noLocationSet },
                            accent = OperationalGreen,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            if (photos.isNotEmpty()) {
                PhotoThumbnailStrip(
                    paths = photos,
                    onPhotoClick = { idx ->
                        onOpenPhotoViewer(PhotoViewerPayload(photos, idx, "${item.assetCode} · ${item.name}"))
                    },
                    caption = item.assetCode
                )
            }

            // Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onMoveClick,
                    shape = RoundedCornerShape(9.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("move_item_btn_${item.assetCode}")
                ) {
                    Icon(Icons.Outlined.SwapHoriz, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = strings.moveInstallRemove,
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                OutlinedButton(
                    onClick = onHistoryClick,
                    shape = RoundedCornerShape(9.dp),
                    border = BorderStroke(1.dp, InfoCyan.copy(alpha = 0.6f)),
                    modifier = Modifier.testTag("history_item_btn_${item.assetCode}")
                ) {
                    Icon(Icons.Outlined.History, null, modifier = Modifier.size(16.dp), tint = InfoCyan)
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = strings.fullHistory,
                        style = MaterialTheme.typography.labelMedium,
                        color = InfoCyan,
                        maxLines = 1
                    )
                }
            }

            InlineAddPhotosButton(
                currentCount = photos.size,
                onPickUris = onPickUris,
                onCaptureFile = onCaptureFile,
                onPhotosAdded = onAddPhotos,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun LocationCell(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = IndustrialSurface
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(Icons.Outlined.LocationOn, null, modifier = Modifier.size(12.dp), tint = accent)
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = accent,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.bodySmall,
                color = SlateTextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
