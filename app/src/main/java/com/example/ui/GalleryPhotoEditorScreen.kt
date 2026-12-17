package com.example.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RotateLeft
import androidx.compose.material.icons.rounded.RotateRight
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.camera.ColorMatrixHelper
import com.example.model.CapturedMediaItem
import com.example.model.ColorFilterPreset
import com.example.model.PhotoCropRatio
import com.example.model.PhotoEditParams
import com.example.ui.components.tactileButtonFeel
import com.example.ui.components.tactileSurfaceClickable
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.GunmetalElevated
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.OpticalIce
import com.example.ui.theme.OpticalMuted
import com.example.ui.theme.ShutterAmber
import com.example.ui.theme.ShutterAmberContainer
import com.example.ui.theme.SlateOutline
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

private enum class PhotoEditorTab(val label: String, val icon: ImageVector) {
    FILTER("Filter", Icons.Rounded.AutoAwesome),
    ADJUST("Sesuaikan", Icons.Rounded.Tune),
    CROP_ROTATE("Potong & Putar", Icons.Rounded.Crop)
}

@Composable
fun GalleryPhotoEditorScreen(
    item: CapturedMediaItem,
    onCancel: () -> Unit,
    onSave: (PhotoEditParams, () -> Unit) -> Unit
) {
    val context = LocalContext.current
    var edits by remember(item.uri) { mutableStateOf(PhotoEditParams()) }
    var activeTab by remember { mutableStateOf(PhotoEditorTab.FILTER) }
    var isSaving by remember { mutableStateOf(false) }

    BackHandler(enabled = !isSaving) {
        onCancel()
    }

    // Load a crisp software preview bitmap once for responsive 60fps transform + filter editing
    val baseBitmap by produceState<Bitmap?>(initialValue = null, key1 = item.uri) {
        value = withContext(Dispatchers.IO) {
            decodePreviewBitmap(context, item.uri, maxDim = 1440)
        }
    }

    // Apply rotation & flip cleanly to preview bitmap when transform changes
    val previewBitmap by produceState<Bitmap?>(
        initialValue = null,
        key1 = baseBitmap,
        key2 = edits.rotationDegrees,
        key3 = edits.flipHorizontal
    ) {
        val src = baseBitmap
        value = if (src == null) {
            null
        } else if (edits.rotationDegrees % 360 == 0 && !edits.flipHorizontal) {
            src
        } else {
            withContext(Dispatchers.Default) {
                val matrix = Matrix().apply {
                    if (edits.rotationDegrees % 360 != 0) {
                        postRotate((edits.rotationDegrees % 360).toFloat())
                    }
                    if (edits.flipHorizontal) {
                        postScale(-1f, 1f)
                    }
                }
                Bitmap.createBitmap(src, 0, 0, src.width, src.height, matrix, true)
            }
        }
    }

    val composeColorFilter = remember(edits.filterPreset, edits.adjustments) {
        if (ColorMatrixHelper.isIdentity(edits.filterPreset, edits.adjustments, false)) {
            null
        } else {
            val androidMatrix = ColorMatrixHelper.buildColorMatrix(
                preset = edits.filterPreset,
                adjustments = edits.adjustments,
                softwareNightBoost = false
            )
            ColorFilter.colorMatrix(ColorMatrix(androidMatrix.array))
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .statusBarsPadding()
            .navigationBarsPadding()
            .displayCutoutPadding()
    ) {
        val isLandscape = maxWidth > maxHeight

        val saveAction: () -> Unit = {
            if (!isSaving) {
                isSaving = true
                onSave(edits) {
                    isSaving = false
                }
            }
        }

        if (isLandscape) {
            Row(modifier = Modifier.fillMaxSize()) {
                // Left: Top bar + Live Canvas Preview
                Column(
                    modifier = Modifier
                        .weight(1.15f)
                        .fillMaxHeight()
                ) {
                    EditorTopBar(
                        hasChanges = edits.hasChanges,
                        isSaving = isSaving,
                        onCancel = onCancel,
                        onReset = { edits = PhotoEditParams() },
                        onSave = saveAction
                    )
                    EditorLivePreview(
                        bitmap = previewBitmap,
                        colorFilter = composeColorFilter,
                        cropRatio = edits.cropRatio,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }

                // Right: Controls Panel
                Column(
                    modifier = Modifier
                        .weight(0.85f)
                        .fillMaxHeight()
                        .background(CarbonSurface)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    EditorTabRow(
                        activeTab = activeTab,
                        onSelectTab = { activeTab = it }
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                    ) {
                        EditorActivePanel(
                            activeTab = activeTab,
                            edits = edits,
                            onUpdateEdits = { edits = it }
                        )
                    }
                }
            }
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                EditorTopBar(
                    hasChanges = edits.hasChanges,
                    isSaving = isSaving,
                    onCancel = onCancel,
                    onReset = { edits = PhotoEditParams() },
                    onSave = saveAction
                )

                EditorLivePreview(
                    bitmap = previewBitmap,
                    colorFilter = composeColorFilter,
                    cropRatio = edits.cropRatio,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                )

                // Bottom Studio Control Deck
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
                        .background(CarbonSurface)
                        .border(
                            1.dp,
                            SlateOutline.copy(alpha = 0.6f),
                            RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)
                        )
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    EditorActivePanel(
                        activeTab = activeTab,
                        edits = edits,
                        onUpdateEdits = { edits = it }
                    )

                    EditorTabRow(
                        activeTab = activeTab,
                        onSelectTab = { activeTab = it }
                    )
                }
            }
        }
    }
}

@Composable
private fun EditorTopBar(
    hasChanges: Boolean,
    isSaving: Boolean,
    onCancel: () -> Unit,
    onReset: () -> Unit,
    onSave: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = onCancel,
                enabled = !isSaving,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("photo_editor_cancel_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Batal edit foto",
                    tint = OpticalIce
                )
            }
            Text(
                text = "Edit Foto",
                style = MaterialTheme.typography.titleLarge,
                color = OpticalIce
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (hasChanges && !isSaving) {
                TextButton(
                    onClick = onReset,
                    modifier = Modifier.testTag("photo_editor_reset_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        tint = ShutterAmber,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("Reset", color = ShutterAmber, fontWeight = FontWeight.SemiBold)
                }
            }

            val saveInteraction = remember { MutableInteractionSource() }
            Button(
                onClick = onSave,
                enabled = !isSaving,
                interactionSource = saveInteraction,
                colors = ButtonDefaults.buttonColors(
                    containerColor = ShutterAmber,
                    contentColor = ObsidianBlack
                ),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                modifier = Modifier
                    .height(42.dp)
                    .tactileButtonFeel(
                        interactionSource = saveInteraction,
                        bevelColor = Color(0xFFB37400),
                        bevelCornerRadius = 12.dp
                    )
                    .testTag("photo_editor_save_button")
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        color = ObsidianBlack,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(16.dp)
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Spacer(Modifier.width(5.dp))
                Text(
                    text = if (isSaving) "Menyimpan..." else "Simpan",
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
            }
        }
    }
}

@Composable
private fun EditorLivePreview(
    bitmap: Bitmap?,
    colorFilter: ColorFilter?,
    cropRatio: PhotoCropRatio,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(
        contentAlignment = Alignment.Center,
        modifier = modifier
    ) {
        if (bitmap == null) {
            CircularProgressIndicator(color = ShutterAmber, strokeWidth = 2.5.dp)
            return@BoxWithConstraints
        }

        val naturalAspect = (bitmap.width.toFloat() / bitmap.height.toFloat()).coerceIn(0.25f, 4f)
        val displayAspect = cropRatio.aspectRatio ?: naturalAspect
        val containerAspect = if (maxHeight > 0.dp) maxWidth / maxHeight else displayAspect

        val frameModifier = if (containerAspect > displayAspect) {
            Modifier
                .fillMaxHeight()
                .aspectRatio(displayAspect)
        } else {
            Modifier
                .fillMaxWidth()
                .aspectRatio(displayAspect)
        }

        Box(
            modifier = frameModifier
                .clip(RoundedCornerShape(14.dp))
                .background(CarbonSurface)
                .border(
                    width = if (cropRatio != PhotoCropRatio.ORIGINAL) 1.8.dp else 1.dp,
                    color = if (cropRatio != PhotoCropRatio.ORIGINAL) ShutterAmber else SlateOutline,
                    shape = RoundedCornerShape(14.dp)
                )
        ) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = "Pratinjau edit foto",
                contentScale = if (cropRatio != PhotoCropRatio.ORIGINAL) ContentScale.Crop else ContentScale.Fit,
                colorFilter = colorFilter,
                modifier = Modifier.fillMaxSize()
            )

            // Rule-of-thirds crop guide overlay when a crop ratio is active
            if (cropRatio != PhotoCropRatio.ORIGINAL) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val guideColor = Color.White.copy(alpha = 0.35f)
                    val w = size.width
                    val h = size.height
                    drawLine(guideColor, Offset(w / 3f, 0f), Offset(w / 3f, h), strokeWidth = 1.dp.toPx())
                    drawLine(guideColor, Offset(2f * w / 3f, 0f), Offset(2f * w / 3f, h), strokeWidth = 1.dp.toPx())
                    drawLine(guideColor, Offset(0f, h / 3f), Offset(w, h / 3f), strokeWidth = 1.dp.toPx())
                    drawLine(guideColor, Offset(0f, 2f * h / 3f), Offset(w, 2f * h / 3f), strokeWidth = 1.dp.toPx())
                }
            }
        }
    }
}

@Composable
private fun EditorTabRow(
    activeTab: PhotoEditorTab,
    onSelectTab: (PhotoEditorTab) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        PhotoEditorTab.entries.forEach { tab ->
            val selected = activeTab == tab
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .tactileSurfaceClickable(
                        shape = RoundedCornerShape(12.dp),
                        backgroundColor = if (selected) ShutterAmberContainer else GunmetalElevated,
                        borderColor = if (selected) ShutterAmber else SlateOutline,
                        borderWidth = if (selected) 1.5.dp else 1.dp,
                        pressScale = 0.90f,
                        pressTranslateY = 3.dp,
                        restElevation = 3.dp,
                        onClick = { onSelectTab(tab) }
                    )
                    .padding(horizontal = 6.dp)
                    .testTag("photo_editor_tab_${tab.name.lowercase()}")
            ) {
                Icon(
                    imageVector = tab.icon,
                    contentDescription = tab.label,
                    tint = if (selected) ShutterAmber else OpticalMuted,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    text = tab.label,
                    fontSize = 11.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = if (selected) ShutterAmber else OpticalIce,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun EditorActivePanel(
    activeTab: PhotoEditorTab,
    edits: PhotoEditParams,
    onUpdateEdits: (PhotoEditParams) -> Unit
) {
    when (activeTab) {
        PhotoEditorTab.FILTER -> {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ColorFilterPreset.entries.forEach { preset ->
                    val isSelected = edits.filterPreset == preset
                    val swatch = ColorMatrixHelper.presetPreviewAccent(preset)
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .width(68.dp)
                            .tactileSurfaceClickable(
                                shape = RoundedCornerShape(14.dp),
                                backgroundColor = if (isSelected) ShutterAmberContainer else GunmetalElevated,
                                borderColor = if (isSelected) ShutterAmber else SlateOutline,
                                borderWidth = if (isSelected) 1.5.dp else 1.dp,
                                pressScale = 0.86f,
                                pressTranslateY = 3.dp,
                                restElevation = 3.dp,
                                onClick = { onUpdateEdits(edits.copy(filterPreset = preset)) }
                            )
                            .padding(vertical = 10.dp, horizontal = 6.dp)
                            .testTag("editor_filter_${preset.name.lowercase()}")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(swatch.copy(alpha = 0.25f))
                                .border(1.5.dp, swatch, CircleShape)
                        ) {
                            Text(
                                text = preset.shortTag,
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 9.sp,
                                color = swatch
                            )
                        }
                        Spacer(Modifier.height(5.dp))
                        Text(
                            text = preset.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isSelected) ShutterAmber else OpticalIce,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        PhotoEditorTab.ADJUST -> {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                EditorSliderRow(
                    label = "Kecerahan",
                    valueText = "${(edits.adjustments.brightness * 100).roundToInt()}%",
                    value = edits.adjustments.brightness,
                    valueRange = -0.35f..0.35f,
                    onValueChange = { v ->
                        onUpdateEdits(edits.copy(adjustments = edits.adjustments.copy(brightness = v)))
                    }
                )
                EditorSliderRow(
                    label = "Kontras",
                    valueText = "${(edits.adjustments.contrast * 100).roundToInt()}%",
                    value = edits.adjustments.contrast,
                    valueRange = 0.70f..1.45f,
                    onValueChange = { v ->
                        onUpdateEdits(edits.copy(adjustments = edits.adjustments.copy(contrast = v)))
                    }
                )
                EditorSliderRow(
                    label = "Saturasi",
                    valueText = "${(edits.adjustments.saturation * 100).roundToInt()}%",
                    value = edits.adjustments.saturation,
                    valueRange = 0f..1.60f,
                    onValueChange = { v ->
                        onUpdateEdits(edits.copy(adjustments = edits.adjustments.copy(saturation = v)))
                    }
                )
                EditorSliderRow(
                    label = "Kehangatan",
                    valueText = "${(edits.adjustments.warmth * 100).roundToInt()}",
                    value = edits.adjustments.warmth,
                    valueRange = -0.35f..0.35f,
                    onValueChange = { v ->
                        onUpdateEdits(edits.copy(adjustments = edits.adjustments.copy(warmth = v)))
                    }
                )
            }
        }

        PhotoEditorTab.CROP_ROTATE -> {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TransformActionButton(
                        icon = Icons.Rounded.RotateLeft,
                        label = "Putar -90°",
                        active = false,
                        onClick = {
                            val nextRot = (edits.rotationDegrees - 90 + 360) % 360
                            onUpdateEdits(edits.copy(rotationDegrees = nextRot))
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("editor_rotate_left_button")
                    )
                    TransformActionButton(
                        icon = Icons.Rounded.RotateRight,
                        label = "Putar +90°",
                        active = false,
                        onClick = {
                            val nextRot = (edits.rotationDegrees + 90) % 360
                            onUpdateEdits(edits.copy(rotationDegrees = nextRot))
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("editor_rotate_right_button")
                    )
                    TransformActionButton(
                        icon = Icons.Rounded.Flip,
                        label = "Balik",
                        active = edits.flipHorizontal,
                        onClick = {
                            onUpdateEdits(edits.copy(flipHorizontal = !edits.flipHorizontal))
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("editor_flip_horizontal_button")
                    )
                }

                Text(
                    text = "Rasio Potong",
                    style = MaterialTheme.typography.labelLarge,
                    color = OpticalMuted
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PhotoCropRatio.entries.forEach { ratio ->
                        val selected = edits.cropRatio == ratio
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .height(40.dp)
                                .tactileSurfaceClickable(
                                    shape = RoundedCornerShape(10.dp),
                                    backgroundColor = if (selected) ShutterAmberContainer else GunmetalElevated,
                                    borderColor = if (selected) ShutterAmber else SlateOutline,
                                    borderWidth = if (selected) 1.5.dp else 1.dp,
                                    pressScale = 0.88f,
                                    pressTranslateY = 2.5.dp,
                                    restElevation = 3.dp,
                                    onClick = { onUpdateEdits(edits.copy(cropRatio = ratio)) }
                                )
                                .padding(horizontal = 16.dp)
                                .testTag("editor_crop_${ratio.name.lowercase()}")
                        ) {
                            Text(
                                text = ratio.label,
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = if (selected) ShutterAmber else OpticalIce
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TransformActionButton(
    icon: ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = modifier
            .height(48.dp)
            .tactileSurfaceClickable(
                shape = RoundedCornerShape(12.dp),
                backgroundColor = if (active) ShutterAmberContainer else GunmetalElevated,
                borderColor = if (active) ShutterAmber else SlateOutline,
                borderWidth = if (active) 1.5.dp else 1.dp,
                pressScale = 0.88f,
                pressTranslateY = 3.dp,
                restElevation = 3.dp,
                onClick = onClick
            )
            .padding(horizontal = 8.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (active) ShutterAmber else OpticalIce,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (active) ShutterAmber else OpticalIce,
            maxLines = 1
        )
    }
}

@Composable
private fun EditorSliderRow(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = label, style = MaterialTheme.typography.bodyMedium, fontSize = 12.sp, color = OpticalIce)
            Text(
                text = valueText,
                fontFamily = JetBrainsMonoFamily,
                fontSize = 11.5.sp,
                color = ShutterAmber
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = ShutterAmber,
                activeTrackColor = ShutterAmber,
                inactiveTrackColor = SlateOutline
            ),
            modifier = Modifier.height(26.dp)
        )
    }
}

private fun decodePreviewBitmap(context: android.content.Context, uri: Uri, maxDim: Int): Bitmap? {
    return runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val largest = maxOf(info.size.width, info.size.height)
                if (largest > maxDim) {
                    val scale = maxDim.toFloat() / largest.toFloat()
                    decoder.setTargetSize(
                        (info.size.width * scale).roundToInt().coerceAtLeast(1),
                        (info.size.height * scale).roundToInt().coerceAtLeast(1)
                    )
                }
            }
        } else {
            val raw = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream)
            } ?: return null
            val largest = maxOf(raw.width, raw.height)
            if (largest > maxDim) {
                val scale = maxDim.toFloat() / largest.toFloat()
                Bitmap.createScaledBitmap(
                    raw,
                    (raw.width * scale).roundToInt().coerceAtLeast(1),
                    (raw.height * scale).roundToInt().coerceAtLeast(1),
                    true
                ).also { if (it !== raw) raw.recycle() }
            } else {
                raw
            }
        }
    }.getOrNull()
}
