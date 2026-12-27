package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.outlined.AddAPhoto
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.data.PhotoStorage
import com.example.model.AppLanguage
import com.example.model.EquipmentStatus
import com.example.model.FaultPriority
import com.example.model.PhotoViewerPayload
import com.example.model.UserRole
import com.example.ui.priorityColors
import com.example.ui.statusColors
import com.example.ui.theme.CautionAmber
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricBlueBright
import com.example.ui.theme.ElectricBlueContainer
import com.example.ui.theme.IndustrialBg
import com.example.ui.theme.IndustrialBorder
import com.example.ui.theme.IndustrialSurface
import com.example.ui.theme.IndustrialSurfaceElevated
import com.example.ui.theme.InfoCyan
import com.example.ui.theme.InfoCyanContainer
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalAppStrings
import com.example.ui.theme.OperationalGreen
import com.example.ui.theme.OperationalGreenContainer
import com.example.ui.theme.SlateTextMuted
import com.example.ui.theme.SlateTextPrimary
import com.example.ui.theme.SlateTextSecondary
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun LanguageSwitcherPills(
    current: AppLanguage,
    onSelect: (AppLanguage) -> Unit,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = IndustrialSurfaceElevated,
        border = BorderStroke(1.dp, IndustrialBorder)
    ) {
        Row(
            modifier = Modifier.padding(2.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppLanguage.entries.forEach { lang ->
                val selected = lang == current
                Surface(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onSelect(lang) }
                        .testTag("lang_pill_${lang.code}"),
                    shape = RoundedCornerShape(8.dp),
                    color = if (selected) ElectricBlue else Color.Transparent
                ) {
                    Box(
                        modifier = Modifier.padding(
                            horizontal = if (compact) 8.dp else 12.dp,
                            vertical = 6.dp
                        ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (compact) lang.shortLabel else lang.nativeLabel,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) Color.White else SlateTextSecondary,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun StatusBadge(status: EquipmentStatus, modifier: Modifier = Modifier) {
    val strings = LocalAppStrings.current
    val (fg, bg) = statusColors(status)
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(6.dp),
        color = bg,
        border = BorderStroke(1.dp, fg.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(fg)
            )
            Text(
                text = strings.statusLabel(status),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = fg,
                maxLines = 1
            )
        }
    }
}

@Composable
fun PriorityBadge(priority: FaultPriority, modifier: Modifier = Modifier) {
    val strings = LocalAppStrings.current
    val (fg, bg) = priorityColors(priority)
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(6.dp),
        color = bg,
        border = BorderStroke(1.dp, fg.copy(alpha = 0.55f))
    ) {
        Text(
            text = strings.priorityLabel(priority).uppercase(),
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = fg,
            maxLines = 1
        )
    }
}

@Composable
fun RoleBadge(role: UserRole, modifier: Modifier = Modifier) {
    val strings = LocalAppStrings.current
    val isElec = role == UserRole.ELECTRICIAN
    val fg = if (isElec) ElectricBlueBright else OperationalGreen
    val bg = if (isElec) ElectricBlueContainer else OperationalGreenContainer
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(6.dp),
        color = bg
    ) {
        Text(
            text = strings.roleLabel(role),
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = fg,
            maxLines = 1
        )
    }
}

@Composable
fun AssetCodeBadge(code: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(6.dp),
        color = IndustrialBg,
        border = BorderStroke(1.dp, IndustrialBorder)
    ) {
        Text(
            text = code,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
            fontFamily = JetBrainsMonoFontFamily,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = InfoCyan,
            maxLines = 1
        )
    }
}

@Composable
fun TranslatedTextBlock(
    originalText: String,
    translatedText: String,
    isTranslated: Boolean,
    sourceLangCode: String,
    modifier: Modifier = Modifier,
    maxLines: Int = Int.MAX_VALUE
) {
    val strings = LocalAppStrings.current
    var showOriginal by remember(originalText, translatedText) { mutableStateOf(false) }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = if (showOriginal || !isTranslated) originalText else translatedText,
            style = MaterialTheme.typography.bodyMedium,
            color = SlateTextPrimary,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis
        )
        if (isTranslated) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(5.dp),
                    color = InfoCyanContainer
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AutoAwesome,
                            contentDescription = null,
                            modifier = Modifier.size(11.dp),
                            tint = InfoCyan
                        )
                        Text(
                            text = "${strings.autoTranslatedBadge} · ${sourceLangCode.uppercase()}",
                            style = MaterialTheme.typography.labelSmall,
                            color = InfoCyan
                        )
                    }
                }
                Text(
                    text = if (showOriginal) strings.showTranslated else strings.showOriginal,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clickable { showOriginal = !showOriginal }
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = ElectricBlueBright
                )
            }
        }
    }
}

@Composable
fun PhotoThumbnailStrip(
    paths: List<String>,
    onPhotoClick: (Int) -> Unit,
    onRemoveAt: ((Int) -> Unit)? = null,
    caption: String = ""
) {
    if (paths.isEmpty()) return
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        paths.forEachIndexed { index, path ->
            val file = remember(path) { File(path) }
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .border(1.dp, IndustrialBorder, RoundedCornerShape(10.dp))
                    .clickable { onPhotoClick(index) }
            ) {
                AsyncImage(
                    model = file,
                    contentDescription = "$caption ${index + 1}",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                if (onRemoveAt != null) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(2.dp)
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.72f))
                            .clickable { onRemoveAt(index) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Remove photo",
                            modifier = Modifier.size(13.dp),
                            tint = Color.White
                        )
                    }
                }
            }
        }
    }
}

/**
 * Reusable zero-permission Gallery + runtime-permission Camera picker that enforces up to 10 photos.
 */
@Composable
fun InlineAddPhotosButton(
    currentCount: Int,
    onPickUris: suspend (List<Uri>, Int) -> List<String>,
    onCaptureFile: suspend (File) -> String?,
    onPhotosAdded: (List<String>) -> Unit,
    label: String? = null,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val remaining = (PhotoStorage.MAX_PHOTOS - currentCount).coerceAtLeast(0)
    var pendingCameraFile by remember { mutableStateOf<File?>(null) }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = PhotoStorage.MAX_PHOTOS)
    ) { uris ->
        if (uris.isNotEmpty()) {
            scope.launch {
                val saved = onPickUris(uris, remaining)
                if (saved.isNotEmpty()) onPhotosAdded(saved)
            }
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val file = pendingCameraFile
        pendingCameraFile = null
        if (success && file != null) {
            scope.launch {
                val saved = onCaptureFile(file)
                if (saved != null) onPhotosAdded(listOf(saved))
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val (uri, file) = PhotoStorage.createCameraOutputUri(context)
            pendingCameraFile = file
            cameraLauncher.launch(uri)
        } else {
            Toast.makeText(context, "Camera permission denied. Use Gallery instead.", Toast.LENGTH_SHORT).show()
        }
    }

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        OutlinedButton(
            onClick = {
                if (remaining == 0) {
                    Toast.makeText(context, strings.maxPhotosReached, Toast.LENGTH_SHORT).show()
                } else {
                    galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }
            },
            border = BorderStroke(1.dp, IndustrialBorder),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.testTag("add_photos_gallery_btn")
        ) {
            Icon(
                imageVector = Icons.Outlined.PhotoLibrary,
                contentDescription = strings.gallery,
                modifier = Modifier.size(16.dp),
                tint = InfoCyan
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = label ?: "${strings.addPhotos} ($currentCount/10)",
                style = MaterialTheme.typography.labelMedium,
                color = SlateTextPrimary,
                maxLines = 1
            )
        }
        IconButton(
            onClick = {
                if (remaining == 0) {
                    Toast.makeText(context, strings.maxPhotosReached, Toast.LENGTH_SHORT).show()
                } else {
                    val hasPerm = ContextCompat.checkSelfPermission(
                        context, Manifest.permission.CAMERA
                    ) == PackageManager.PERMISSION_GRANTED
                    if (hasPerm) {
                        val (uri, file) = PhotoStorage.createCameraOutputUri(context)
                        pendingCameraFile = file
                        cameraLauncher.launch(uri)
                    } else {
                        permissionLauncher.launch(Manifest.permission.CAMERA)
                    }
                }
            },
            modifier = Modifier
                .border(1.dp, IndustrialBorder, RoundedCornerShape(8.dp))
                .testTag("add_photos_camera_btn")
        ) {
            Icon(
                imageVector = Icons.Outlined.CameraAlt,
                contentDescription = strings.camera,
                modifier = Modifier.size(18.dp),
                tint = ElectricBlueBright
            )
        }
    }
}

@Composable
fun PhotoPickerSection(
    paths: List<String>,
    onPickUris: suspend (List<Uri>, Int) -> List<String>,
    onCaptureFile: suspend (File) -> String?,
    onAddPhotos: (List<String>) -> Unit,
    onRemoveAt: (Int) -> Unit,
    onPreview: (Int) -> Unit,
    title: String? = null
) {
    val strings = LocalAppStrings.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.AddAPhoto,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = SlateTextSecondary
                )
                Text(
                    text = title ?: strings.photosSection,
                    style = MaterialTheme.typography.titleSmall,
                    color = SlateTextPrimary
                )
            }
            Text(
                text = "${paths.size}/${PhotoStorage.MAX_PHOTOS}",
                fontFamily = JetBrainsMonoFontFamily,
                style = MaterialTheme.typography.labelMedium,
                color = if (paths.size >= PhotoStorage.MAX_PHOTOS) CautionAmber else SlateTextSecondary
            )
        }
        InlineAddPhotosButton(
            currentCount = paths.size,
            onPickUris = onPickUris,
            onCaptureFile = onCaptureFile,
            onPhotosAdded = onAddPhotos,
            label = strings.gallery
        )
        if (paths.isNotEmpty()) {
            PhotoThumbnailStrip(
                paths = paths,
                onPhotoClick = onPreview,
                onRemoveAt = onRemoveAt,
                caption = strings.equipmentPhotoTitle
            )
        }
    }
}

@Composable
fun PhotoViewerDialog(
    payload: PhotoViewerPayload,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    var currentIndex by remember(payload) {
        mutableIntStateOf(payload.initialIndex.coerceIn(0, (payload.paths.size - 1).coerceAtLeast(0)))
    }
    var scale by remember(currentIndex) { mutableFloatStateOf(1f) }
    var offset by remember(currentIndex) { mutableStateOf(Offset.Zero) }

    val transformState = rememberTransformableState { zoomChange, panChange, _ ->
        val newScale = (scale * zoomChange).coerceIn(1f, 4f)
        scale = newScale
        offset = if (newScale > 1f) offset + panChange else Offset.Zero
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.96f))
        ) {
            val currentPath = payload.paths.getOrNull(currentIndex)
            if (currentPath != null) {
                AsyncImage(
                    model = File(currentPath),
                    contentDescription = "Zoomable photo ${currentIndex + 1}",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer(
                            scaleX = scale,
                            scaleY = scale,
                            translationX = offset.x,
                            translationY = offset.y
                        )
                        .pointerInput(currentIndex) {
                            detectTapGestures(
                                onDoubleTap = {
                                    if (scale > 1.2f) {
                                        scale = 1f
                                        offset = Offset.Zero
                                    } else {
                                        scale = 2.5f
                                    }
                                }
                            )
                        }
                        .transformable(state = transformState)
                )
            }

            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "${currentIndex + 1} / ${payload.paths.size}",
                        fontFamily = JetBrainsMonoFontFamily,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )
                    if (payload.caption.isNotBlank()) {
                        Text(
                            text = payload.caption,
                            style = MaterialTheme.typography.bodySmall,
                            color = SlateTextSecondary
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = strings.close,
                        tint = Color.White
                    )
                }
            }

            // Prev / Next controls
            if (payload.paths.size > 1) {
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(24.dp),
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            if (currentIndex > 0) currentIndex--
                        },
                        enabled = currentIndex > 0
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Previous photo",
                            tint = if (currentIndex > 0) Color.White else SlateTextMuted
                        )
                    }
                    TextButton(onClick = {
                        scale = 1f
                        offset = Offset.Zero
                    }) {
                        Text("100%", color = SlateTextSecondary, fontFamily = JetBrainsMonoFontFamily)
                    }
                    IconButton(
                        onClick = {
                            if (currentIndex < payload.paths.lastIndex) currentIndex++
                        },
                        enabled = currentIndex < payload.paths.lastIndex
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "Next photo",
                            tint = if (currentIndex < payload.paths.lastIndex) Color.White else SlateTextMuted
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun EmptyStateCard(
    icon: ImageVector,
    message: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = IndustrialSurface,
        border = BorderStroke(1.dp, IndustrialBorder)
    ) {
        Column(
            modifier = Modifier.padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(40.dp),
                tint = SlateTextMuted
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = SlateTextSecondary
            )
        }
    }
}
