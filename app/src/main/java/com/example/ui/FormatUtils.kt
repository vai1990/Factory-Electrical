package com.example.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.ElectricalServices
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.PrecisionManufacturing
import androidx.compose.material.icons.outlined.Sensors
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.model.EquipmentCategory
import com.example.model.EquipmentStatus
import com.example.model.FaultPriority
import com.example.model.HistoryEventType
import com.example.ui.theme.CautionAmber
import com.example.ui.theme.CautionAmberContainer
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricBlueContainer
import com.example.ui.theme.HazardRed
import com.example.ui.theme.HazardRedContainer
import com.example.ui.theme.InfoCyan
import com.example.ui.theme.InfoCyanContainer
import com.example.ui.theme.OperationalGreen
import com.example.ui.theme.OperationalGreenContainer
import com.example.ui.theme.SlateTextMuted
import com.example.ui.theme.IndustrialSurfaceBright
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun formatTimestamp(epochMs: Long): String {
    if (epochMs <= 0L) return "—"
    val fmt = SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault())
    return fmt.format(Date(epochMs))
}

fun formatShortDate(epochMs: Long): String {
    if (epochMs <= 0L) return ""
    val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    return fmt.format(Date(epochMs))
}

fun formatRelativeTime(epochMs: Long): String {
    if (epochMs <= 0L) return "—"
    val diff = (System.currentTimeMillis() - epochMs).coerceAtLeast(0L)
    val mins = diff / 60_000L
    return when {
        mins < 1 -> "Just now"
        mins < 60 -> "${mins}m ago"
        mins < 1440 -> "${mins / 60}h ago"
        else -> formatTimestamp(epochMs)
    }
}

fun statusColors(status: EquipmentStatus): Pair<Color, Color> = when (status) {
    EquipmentStatus.OPERATIONAL -> OperationalGreen to OperationalGreenContainer
    EquipmentStatus.REPORTED -> HazardRed to HazardRedContainer
    EquipmentStatus.IN_STORE -> CautionAmber to CautionAmberContainer
    EquipmentStatus.SENT_FOR_REPAIR -> InfoCyan to InfoCyanContainer
    EquipmentStatus.RETURNED_READY -> OperationalGreen to OperationalGreenContainer
    EquipmentStatus.REINSTALLED -> ElectricBlue to ElectricBlueContainer
    EquipmentStatus.SCRAPPED -> SlateTextMuted to IndustrialSurfaceBright
}

fun priorityColors(priority: FaultPriority): Pair<Color, Color> = when (priority) {
    FaultPriority.URGENT -> HazardRed to HazardRedContainer
    FaultPriority.NORMAL -> ElectricBlue to ElectricBlueContainer
}

fun categoryIcon(cat: EquipmentCategory): ImageVector = when (cat) {
    EquipmentCategory.MOTOR -> Icons.Outlined.PrecisionManufacturing
    EquipmentCategory.VFD -> Icons.Outlined.Tune
    EquipmentCategory.CONTACTOR -> Icons.Outlined.Bolt
    EquipmentCategory.SENSOR -> Icons.Outlined.Sensors
    EquipmentCategory.PANEL -> Icons.Outlined.ElectricalServices
    EquipmentCategory.OTHER -> Icons.Outlined.Memory
}

fun eventColor(type: HistoryEventType): Color = when (type) {
    HistoryEventType.FAULT_REPORTED -> HazardRed
    HistoryEventType.STATUS_CHANGED -> InfoCyan
    HistoryEventType.REPAIR_UPDATED -> CautionAmber
    HistoryEventType.INSTALLED -> OperationalGreen
    HistoryEventType.REMOVED -> HazardRed
    HistoryEventType.LOCATION_MOVED -> ElectricBlue
    HistoryEventType.PHOTOS_ADDED -> InfoCyan
    HistoryEventType.ITEM_CREATED -> OperationalGreen
}
