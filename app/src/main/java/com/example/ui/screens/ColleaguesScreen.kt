package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.outlined.History
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.HistoryEventEntity
import com.example.data.PhotoStorage
import com.example.model.ColleagueSummary
import com.example.model.HistoryEventType
import com.example.model.PhotoViewerPayload
import com.example.model.UserRole
import com.example.ui.components.AssetCodeBadge
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.PhotoThumbnailStrip
import com.example.ui.components.RoleBadge
import com.example.ui.components.TranslatedTextBlock
import com.example.ui.eventColor
import com.example.ui.formatRelativeTime
import com.example.ui.formatTimestamp
import com.example.ui.theme.CautionAmber
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricBlueBright
import com.example.ui.theme.ElectricBlueContainer
import com.example.ui.theme.HazardRed
import com.example.ui.theme.IndustrialBg
import com.example.ui.theme.IndustrialBorder
import com.example.ui.theme.IndustrialSurface
import com.example.ui.theme.IndustrialSurfaceElevated
import com.example.ui.theme.InfoCyan
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalAppStrings
import com.example.ui.theme.OperationalGreen
import com.example.ui.theme.OperationalGreenContainer
import com.example.ui.theme.SlateTextMuted
import com.example.ui.theme.SlateTextPrimary
import com.example.ui.theme.SlateTextSecondary

@Composable
fun ColleaguesScreen(
    summaries: List<ColleagueSummary>,
    history: List<HistoryEventEntity>,
    resolveText: (String, String) -> Pair<String, Boolean>,
    onOpenPhotoViewer: (PhotoViewerPayload) -> Unit
) {
    val strings = LocalAppStrings.current
    var selectedUserId by remember { mutableStateOf<String?>(null) }

    val filteredHistory = remember(history, selectedUserId) {
        if (selectedUserId == null) history
        else history.filter { it.actorId == selectedUserId }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(IndustrialBg),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "summary_header") {
            Text(
                text = strings.colleaguesSummaryTitle,
                style = MaterialTheme.typography.titleLarge,
                color = SlateTextPrimary
            )
        }

        // Summary cards horizontal carousel
        item(key = "summary_cards") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                summaries.forEach { person ->
                    val isSelected = selectedUserId == person.userId
                    ColleagueSummaryCard(
                        summary = person,
                        selected = isSelected,
                        onClick = {
                            selectedUserId = if (isSelected) null else person.userId
                        }
                    )
                }
            }
        }

        item(key = "feed_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.activityFeedTitle,
                    style = MaterialTheme.typography.titleLarge,
                    color = SlateTextPrimary
                )
                Text(
                    text = "${filteredHistory.size}",
                    fontFamily = JetBrainsMonoFontFamily,
                    style = MaterialTheme.typography.labelLarge,
                    color = InfoCyan
                )
            }
        }

        // Filter chips by colleague
        item(key = "colleague_chips") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedUserId == null,
                    onClick = { selectedUserId = null },
                    label = { Text(strings.allColleagues) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ElectricBlueContainer,
                        selectedLabelColor = ElectricBlueBright,
                        containerColor = IndustrialSurface,
                        labelColor = SlateTextSecondary
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = selectedUserId == null,
                        borderColor = IndustrialBorder,
                        selectedBorderColor = ElectricBlue
                    )
                )
                summaries.forEach { person ->
                    val selected = selectedUserId == person.userId
                    FilterChip(
                        selected = selected,
                        onClick = { selectedUserId = if (selected) null else person.userId },
                        label = { Text(person.name.substringBefore(" "), maxLines = 1) },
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

        if (filteredHistory.isEmpty()) {
            item(key = "empty_feed") {
                EmptyStateCard(icon = Icons.Outlined.History, message = strings.noActivityFound)
            }
        } else {
            items(filteredHistory, key = { it.id }) { event ->
                ActivityEventCard(
                    event = event,
                    resolveText = resolveText,
                    onOpenPhotoViewer = onOpenPhotoViewer
                )
            }
        }
    }
}

@Composable
private fun ColleagueSummaryCard(
    summary: ColleagueSummary,
    selected: Boolean,
    onClick: () -> Unit
) {
    val strings = LocalAppStrings.current
    val isElec = summary.role == UserRole.ELECTRICIAN
    val accent = if (isElec) ElectricBlueBright else OperationalGreen
    val avatarBg = if (isElec) ElectricBlueContainer else OperationalGreenContainer

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = IndustrialSurface,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) ElectricBlue else IndustrialBorder
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = avatarBg,
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = summary.name.take(1).uppercase(),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = accent
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = summary.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = SlateTextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        RoleBadge(summary.role)
                    }
                    Text(
                        text = "${summary.department} · @${summary.username}",
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MetricPill(strings.totalFaults, summary.totalFaultsReported.toString(), InfoCyan, Modifier.weight(1f))
                MetricPill(strings.openFaults, summary.openFaults.toString(), HazardRed, Modifier.weight(1f))
                MetricPill(strings.totalActions, summary.totalActions.toString(), CautionAmber, Modifier.weight(1f))
                MetricPill(strings.lastActive, formatRelativeTime(summary.lastActiveAt), SlateTextSecondary, Modifier.weight(1.4f))
            }
        }
    }
}

@Composable
private fun MetricPill(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = IndustrialBg
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                fontFamily = JetBrainsMonoFontFamily,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = SlateTextMuted,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun ActivityEventCard(
    event: HistoryEventEntity,
    resolveText: (String, String) -> Pair<String, Boolean>,
    onOpenPhotoViewer: (PhotoViewerPayload) -> Unit
) {
    val strings = LocalAppStrings.current
    val eventType = HistoryEventType.fromCode(event.eventType)
    val accent = eventColor(eventType)
    val photos = remember(event.photoPathsJson) { PhotoStorage.parsePaths(event.photoPathsJson) }
    val (displayTitle, _) = resolveText(event.title, event.sourceLang)
    val (displayNotes, isTranslated) = resolveText(event.notes, event.sourceLang)

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = IndustrialSurface,
        border = BorderStroke(1.dp, IndustrialBorder)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AssetCodeBadge(event.assetCode)
                    Surface(
                        shape = RoundedCornerShape(5.dp),
                        color = accent.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = strings.eventLabel(eventType),
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = accent
                        )
                    }
                }
                Text(
                    text = formatTimestamp(event.timestamp),
                    fontFamily = JetBrainsMonoFontFamily,
                    style = MaterialTheme.typography.labelSmall,
                    color = SlateTextMuted
                )
            }

            Text(
                text = displayTitle,
                style = MaterialTheme.typography.titleSmall,
                color = SlateTextPrimary
            )

            if (event.fromLocation.isNotBlank() || event.toLocation.isNotBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(IndustrialSurfaceElevated, RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = event.fromLocation.ifBlank { "—" },
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateTextSecondary,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = InfoCyan
                    )
                    Text(
                        text = event.toLocation.ifBlank { "—" },
                        style = MaterialTheme.typography.bodySmall,
                        color = OperationalGreen,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (event.notes.isNotBlank()) {
                TranslatedTextBlock(
                    originalText = event.notes,
                    translatedText = displayNotes,
                    isTranslated = isTranslated,
                    sourceLangCode = event.sourceLang
                )
            }

            if (photos.isNotEmpty()) {
                PhotoThumbnailStrip(
                    paths = photos,
                    onPhotoClick = { idx ->
                        onOpenPhotoViewer(PhotoViewerPayload(photos, idx, "${event.assetCode} · ${event.title}"))
                    },
                    caption = event.assetCode
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = event.actorName,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = SlateTextSecondary
                )
                RoleBadge(UserRole.fromCode(event.actorRole))
            }
        }
    }
}
