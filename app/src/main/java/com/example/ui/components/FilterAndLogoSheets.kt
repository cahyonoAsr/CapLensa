package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.ScreenLockLandscape
import androidx.compose.material.icons.rounded.ScreenLockPortrait
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.camera.ColorMatrixHelper
import com.example.camera.MediaEncodingHelper
import com.example.model.AspectRatioOption
import com.example.model.BuiltInLogoStyle
import com.example.model.ColorFilterPreset
import com.example.model.FilterAdjustments
import com.example.model.LogoWatermarkConfig
import com.example.model.PhotoFormatOption
import com.example.model.PhotoResolution
import com.example.model.ScreenCoverSpeed
import com.example.model.ScreenCoverTheme
import com.example.model.ScreenOrientationMode
import com.example.model.StampPosition
import com.example.model.VideoCodecOption
import com.example.model.VideoQualityOption
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.GunmetalElevated
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.OpticalIce
import com.example.ui.theme.OpticalMuted
import com.example.ui.theme.ShutterAmber
import com.example.ui.theme.ShutterAmberContainer
import com.example.ui.theme.SlateOutline
import java.io.File
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FilterEditorSheet(
    selectedPreset: ColorFilterPreset,
    adjustments: FilterAdjustments,
    onDismiss: () -> Unit,
    onSelectPreset: (ColorFilterPreset) -> Unit,
    onUpdateAdjustments: ((FilterAdjustments) -> FilterAdjustments) -> Unit,
    onReset: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = CarbonSurface.copy(alpha = 0.94f),
        contentColor = OpticalIce,
        scrimColor = Color.Transparent // Keep viewfinder unobstructed for live color preview!
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .displayCutoutPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Filter Warna Kustom", style = MaterialTheme.typography.titleLarge, color = OpticalIce)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(
                        onClick = onReset,
                        modifier = Modifier.testTag("reset_filter_button")
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, tint = ShutterAmber, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Reset", color = ShutterAmber)
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Tutup", tint = OpticalMuted)
                    }
                }
            }

            // Preset chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ColorFilterPreset.entries.forEach { preset ->
                    val isSelected = selectedPreset == preset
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
                                pressScale = 0.85f,
                                pressTranslateY = 3.5.dp,
                                restElevation = 4.dp,
                                onClick = { onSelectPreset(preset) }
                            )
                            .padding(vertical = 10.dp, horizontal = 6.dp)
                            .testTag("filter_preset_${preset.name.lowercase()}")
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

            // Custom fine-tuning sliders
            FilterSliderRow(
                label = "Kecerahan",
                valueText = "${(adjustments.brightness * 100).roundToInt()}%",
                value = adjustments.brightness,
                valueRange = -0.35f..0.35f,
                onValueChange = { v -> onUpdateAdjustments { it.copy(brightness = v) } }
            )
            FilterSliderRow(
                label = "Kontras",
                valueText = "${(adjustments.contrast * 100).roundToInt()}%",
                value = adjustments.contrast,
                valueRange = 0.70f..1.45f,
                onValueChange = { v -> onUpdateAdjustments { it.copy(contrast = v) } }
            )
            FilterSliderRow(
                label = "Saturasi Warna",
                valueText = "${(adjustments.saturation * 100).roundToInt()}%",
                value = adjustments.saturation,
                valueRange = 0f..1.60f,
                onValueChange = { v -> onUpdateAdjustments { it.copy(saturation = v) } }
            )
            FilterSliderRow(
                label = "Kehangatan / Tint",
                valueText = "${(adjustments.warmth * 100).roundToInt()}",
                value = adjustments.warmth,
                valueRange = -0.35f..0.35f,
                onValueChange = { v -> onUpdateAdjustments { it.copy(warmth = v) } }
            )
        }
    }
}

@Composable
private fun FilterSliderRow(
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
            Text(text = label, style = MaterialTheme.typography.bodyMedium, color = OpticalIce)
            Text(
                text = valueText,
                fontFamily = JetBrainsMonoFamily,
                fontSize = 12.sp,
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
            modifier = Modifier.height(28.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LogoWatermarkSheet(
    logoConfig: LogoWatermarkConfig,
    onDismiss: () -> Unit,
    onUpdateLogo: ((LogoWatermarkConfig) -> LogoWatermarkConfig) -> Unit,
    onPickCustomLogoImage: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = CarbonSurface,
        contentColor = OpticalIce
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .displayCutoutPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 22.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Logo Watermark Khusus", style = MaterialTheme.typography.titleLarge, color = OpticalIce)
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Tutup", tint = OpticalMuted)
                }
            }

            SettingToggleRow(
                title = "Aktifkan Watermark Logo",
                subtitle = "Tempelkan logo khusus otomatis di setiap hasil jepretan",
                checked = logoConfig.enabled,
                onCheckedChange = { enabled -> onUpdateLogo { it.copy(enabled = enabled) } }
            )

            // Upload custom logo from Photo Picker (zero storage permission!)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val customFile = logoConfig.customLogoPath?.let { File(it) }?.takeIf { it.exists() }
                if (customFile != null) {
                    AsyncImage(
                        model = customFile,
                        contentDescription = "Pratinjau logo kustom",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(GunmetalElevated)
                            .border(1.dp, ShutterAmber, RoundedCornerShape(12.dp))
                            .padding(4.dp)
                    )
                }
                val pickLogoInteraction = remember { MutableInteractionSource() }
                Button(
                    onClick = onPickCustomLogoImage,
                    interactionSource = pickLogoInteraction,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ShutterAmber,
                        contentColor = ObsidianBlack
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .tactileButtonFeel(
                            interactionSource = pickLogoInteraction,
                            bevelColor = Color(0xFFB37400),
                            bevelCornerRadius = 14.dp
                        )
                        .testTag("pick_custom_logo_button")
                ) {
                    Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Pilih Gambar Logo dari Galeri", fontWeight = FontWeight.Bold)
                }
            }

            Text("Gaya Logo Bawaan / Kustom", style = MaterialTheme.typography.labelLarge, color = OpticalMuted)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BuiltInLogoStyle.entries.forEach { style ->
                    FilterChip(
                        selected = logoConfig.style == style,
                        onClick = { onUpdateLogo { it.copy(style = style, enabled = true) } },
                        label = { Text(style.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ShutterAmberContainer,
                            selectedLabelColor = ShutterAmber
                        ),
                        modifier = Modifier.testTag("logo_style_${style.name.lowercase()}")
                    )
                }
            }

            if (logoConfig.style == BuiltInLogoStyle.MONOGRAM_BADGE || logoConfig.style == BuiltInLogoStyle.STAMP_SEAL) {
                OutlinedTextField(
                    value = logoConfig.brandText,
                    onValueChange = { txt -> onUpdateLogo { it.copy(brandText = txt) } },
                    label = { Text("Teks / Inisial Brand Logo") },
                    singleLine = true,
                    colors = darkTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("logo_brand_text_input")
                )
            }

            Text("Posisi Logo", style = MaterialTheme.typography.labelLarge, color = OpticalMuted)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StampPosition.entries.forEach { pos ->
                    FilterChip(
                        selected = !logoConfig.useCustomPosition && logoConfig.position == pos,
                        onClick = { onUpdateLogo { it.copy(position = pos, useCustomPosition = false) } },
                        label = { Text(pos.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ShutterAmberContainer,
                            selectedLabelColor = ShutterAmber
                        )
                    )
                }
            }

            FilterSliderRow(
                label = "Ukuran Logo",
                valueText = "${(logoConfig.sizeScale * 100).roundToInt()}%",
                value = logoConfig.sizeScale,
                valueRange = 0.6f..1.6f,
                onValueChange = { v -> onUpdateLogo { it.copy(sizeScale = v) } }
            )

            FilterSliderRow(
                label = "Opasitas / Transparansi",
                valueText = "${(logoConfig.opacity * 100).roundToInt()}%",
                value = logoConfig.opacity,
                valueRange = 0.25f..1.0f,
                onValueChange = { v -> onUpdateLogo { it.copy(opacity = v) } }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CameraSettingsSheet(
    userEmail: String,
    userDisplayName: String,
    isSuperUser: Boolean,
    orientationMode: ScreenOrientationMode,
    photoResolution: PhotoResolution,
    photoFormat: PhotoFormatOption,
    videoQuality: VideoQualityOption,
    videoCodec: VideoCodecOption,
    aspectRatio: AspectRatioOption,
    fullScreenCamera: Boolean,
    screenCoverTimeoutSeconds: Int,
    screenCoverTheme: ScreenCoverTheme,
    screenCoverSpeed: ScreenCoverSpeed,
    screenCoverIntensity: Float,
    screenCoverShowClock: Boolean,
    showGridLines: Boolean,
    keepScreenOn: Boolean,
    audioEnabledForVideo: Boolean,
    onDismiss: () -> Unit,
    onSelectOrientationMode: (ScreenOrientationMode) -> Unit,
    onSelectPhotoResolution: (PhotoResolution) -> Unit,
    onSelectPhotoFormat: (PhotoFormatOption) -> Unit,
    onSelectVideoQuality: (VideoQualityOption) -> Unit,
    onSelectVideoCodec: (VideoCodecOption) -> Unit,
    onSelectAspectRatio: (AspectRatioOption) -> Unit,
    onToggleFullScreenCamera: () -> Unit,
    onSelectScreenCoverTimeout: (Int) -> Unit,
    onSelectScreenCoverTheme: (ScreenCoverTheme) -> Unit,
    onSelectScreenCoverSpeed: (ScreenCoverSpeed) -> Unit,
    onChangeScreenCoverIntensity: (Float) -> Unit,
    onToggleScreenCoverShowClock: () -> Unit,
    onPreviewScreenCover: () -> Unit,
    onToggleGrid: () -> Unit,
    onToggleKeepScreenOn: () -> Unit,
    onToggleVideoAudio: () -> Unit,
    onOpenUserManagement: () -> Unit,
    onSignOut: () -> Unit
) {
    val heifSupported = remember { MediaEncodingHelper.isHeifEncodingSupported() }
    val hevcSupported = remember { MediaEncodingHelper.isHevcVideoSupported() }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = CarbonSurface,
        contentColor = OpticalIce
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .displayCutoutPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 22.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Resolusi & Pengaturan Kamera", style = MaterialTheme.typography.titleLarge, color = OpticalIce)
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Tutup", tint = OpticalMuted)
                }
            }

            // Manual Screen Orientation Mode (Auto-rotation disabled)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Mode Layar (Kunci Orientasi)", style = MaterialTheme.typography.titleMedium, color = OpticalIce)
                Text(
                    text = "Rotasi layar otomatis dinonaktifkan. Pilih Potret atau Landscape secara manual.",
                    style = MaterialTheme.typography.bodyMedium,
                    fontSize = 11.5.sp,
                    color = OpticalMuted
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ScreenOrientationMode.entries.forEach { mode ->
                        val selected = orientationMode == mode
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .tactileSurfaceClickable(
                                    shape = RoundedCornerShape(14.dp),
                                    backgroundColor = if (selected) ShutterAmberContainer else GunmetalElevated,
                                    borderColor = if (selected) ShutterAmber else SlateOutline,
                                    borderWidth = if (selected) 1.5.dp else 1.dp,
                                    pressScale = 0.89f,
                                    pressTranslateY = 3.5.dp,
                                    restElevation = 4.dp,
                                    onClick = { onSelectOrientationMode(mode) }
                                )
                                .padding(horizontal = 12.dp)
                                .testTag("settings_orientation_${mode.name.lowercase()}")
                        ) {
                            Icon(
                                imageVector = if (mode == ScreenOrientationMode.PORTRAIT) {
                                    Icons.Rounded.ScreenLockPortrait
                                } else {
                                    Icons.Rounded.ScreenLockLandscape
                                },
                                contentDescription = mode.label,
                                tint = if (selected) ShutterAmber else OpticalIce,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = mode.label,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) ShutterAmber else OpticalIce
                            )
                        }
                    }
                }
            }

            // Photo Resolution
            Text("Resolusi Foto", style = MaterialTheme.typography.titleMedium, color = OpticalIce)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PhotoResolution.entries.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEach { res ->
                            val selected = photoResolution == res
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .tactileSurfaceClickable(
                                        shape = RoundedCornerShape(14.dp),
                                        backgroundColor = if (selected) ShutterAmberContainer else GunmetalElevated,
                                        borderColor = if (selected) ShutterAmber else SlateOutline,
                                        borderWidth = if (selected) 1.5.dp else 1.dp,
                                        pressScale = 0.90f,
                                        pressTranslateY = 3.5.dp,
                                        restElevation = 4.dp,
                                        onClick = { onSelectPhotoResolution(res) }
                                    )
                                    .padding(12.dp)
                                    .testTag("resolution_${res.name.lowercase()}")
                            ) {
                                Column {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = res.label,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (selected) ShutterAmber else OpticalIce
                                        )
                                        if (selected) {
                                            Icon(Icons.Rounded.Check, contentDescription = null, tint = ShutterAmber, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                    Text(
                                        text = res.detail,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontSize = 11.sp,
                                        color = OpticalMuted
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Full Screen Camera Viewfinder Toggle
            SettingToggleRow(
                title = "Tampilan Kamera Full Layar",
                subtitle = "Pratinjau kamera memenuhi seluruh layar dengan semua tombol mengambang",
                checked = fullScreenCamera,
                onCheckedChange = { onToggleFullScreenCamera() },
                modifier = Modifier.testTag("toggle_fullscreen_camera")
            )

            // Aspect Ratio
            Text("Rasio Bingkai Foto", style = MaterialTheme.typography.titleMedium, color = OpticalIce)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AspectRatioOption.entries.forEach { ratio ->
                    val selected = aspectRatio == ratio
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .tactileSurfaceClickable(
                                shape = RoundedCornerShape(12.dp),
                                backgroundColor = if (selected) ShutterAmberContainer else GunmetalElevated,
                                borderColor = if (selected) ShutterAmber else SlateOutline,
                                borderWidth = if (selected) 1.5.dp else 1.dp,
                                pressScale = 0.88f,
                                pressTranslateY = 3.5.dp,
                                restElevation = 4.dp,
                                onClick = { onSelectAspectRatio(ratio) }
                            )
                            .padding(vertical = 12.dp)
                            .testTag("aspect_${ratio.name.lowercase()}")
                    ) {
                        Text(
                            text = ratio.label,
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            color = if (selected) ShutterAmber else OpticalIce
                        )
                    }
                }
            }

            // Video Quality
            Text("Resolusi Video", style = MaterialTheme.typography.titleMedium, color = OpticalIce)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                VideoQualityOption.entries.forEach { q ->
                    val selected = videoQuality == q
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .weight(1f)
                            .tactileSurfaceClickable(
                                shape = RoundedCornerShape(12.dp),
                                backgroundColor = if (selected) ShutterAmberContainer else GunmetalElevated,
                                borderColor = if (selected) ShutterAmber else SlateOutline,
                                borderWidth = if (selected) 1.5.dp else 1.dp,
                                pressScale = 0.88f,
                                pressTranslateY = 3.5.dp,
                                restElevation = 4.dp,
                                onClick = { onSelectVideoQuality(q) }
                            )
                            .padding(vertical = 10.dp, horizontal = 6.dp)
                            .testTag("video_quality_${q.name.lowercase()}")
                    ) {
                        Text(
                            text = q.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) ShutterAmber else OpticalIce
                        )
                        Text(
                            text = q.detail,
                            fontSize = 10.sp,
                            color = OpticalMuted,
                            maxLines = 1
                        )
                    }
                }
            }

            // Photo Format — JPEG vs HEIF / HEIC
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Format Foto", style = MaterialTheme.typography.titleMedium, color = OpticalIce)
                    Text(
                        text = if (heifSupported) "HEIC Siap" else "Auto JPEG",
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        color = if (heifSupported) ShutterAmber else OpticalMuted,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(GunmetalElevated)
                            .border(1.dp, if (heifSupported) ShutterAmber.copy(alpha = 0.6f) else SlateOutline, CircleShape)
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
                Text(
                    text = "HEIF / HEIC menggantikan JPEG standar dengan ukuran file hampir setengahnya dan dukungan warna yang lebih kaya.",
                    style = MaterialTheme.typography.bodyMedium,
                    fontSize = 11.5.sp,
                    color = OpticalMuted
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    PhotoFormatOption.entries.forEach { fmt ->
                        val selected = photoFormat == fmt
                        Column(
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .weight(1f)
                                .tactileSurfaceClickable(
                                    shape = RoundedCornerShape(14.dp),
                                    backgroundColor = if (selected) ShutterAmberContainer else GunmetalElevated,
                                    borderColor = if (selected) ShutterAmber else SlateOutline,
                                    borderWidth = if (selected) 1.5.dp else 1.dp,
                                    pressScale = 0.90f,
                                    pressTranslateY = 3.5.dp,
                                    restElevation = 4.dp,
                                    onClick = { onSelectPhotoFormat(fmt) }
                                )
                                .padding(12.dp)
                                .testTag("photo_format_${fmt.name.lowercase()}")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = fmt.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) ShutterAmber else OpticalIce
                                )
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = ShutterAmber,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            Text(
                                text = fmt.detail,
                                style = MaterialTheme.typography.bodyMedium,
                                fontSize = 10.5.sp,
                                lineHeight = 14.sp,
                                color = OpticalMuted
                            )
                        }
                    }
                }
            }

            // Video Codec — H.264 vs HEVC / H.265
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Format Video (Codec)", style = MaterialTheme.typography.titleMedium, color = OpticalIce)
                    Text(
                        text = if (hevcSupported) "H.265 Siap" else "Hemat Bitrate",
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        color = if (hevcSupported) ShutterAmber else OpticalMuted,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(GunmetalElevated)
                            .border(1.dp, if (hevcSupported) ShutterAmber.copy(alpha = 0.6f) else SlateOutline, CircleShape)
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
                Text(
                    text = "HEVC / H.265 menggantikan H.264 standar agar rekaman video 1080p atau 4K memakan memori jauh lebih sedikit.",
                    style = MaterialTheme.typography.bodyMedium,
                    fontSize = 11.5.sp,
                    color = OpticalMuted
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    VideoCodecOption.entries.forEach { codec ->
                        val selected = videoCodec == codec
                        Column(
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .weight(1f)
                                .tactileSurfaceClickable(
                                    shape = RoundedCornerShape(14.dp),
                                    backgroundColor = if (selected) ShutterAmberContainer else GunmetalElevated,
                                    borderColor = if (selected) ShutterAmber else SlateOutline,
                                    borderWidth = if (selected) 1.5.dp else 1.dp,
                                    pressScale = 0.90f,
                                    pressTranslateY = 3.5.dp,
                                    restElevation = 4.dp,
                                    onClick = { onSelectVideoCodec(codec) }
                                )
                                .padding(12.dp)
                                .testTag("video_codec_${codec.name.lowercase()}")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = codec.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) ShutterAmber else OpticalIce
                                )
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = ShutterAmber,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            Text(
                                text = codec.detail,
                                style = MaterialTheme.typography.bodyMedium,
                                fontSize = 10.5.sp,
                                lineHeight = 14.sp,
                                color = OpticalMuted
                            )
                        }
                    }
                }
            }

            SettingToggleRow(
                title = "Layar Tetap Menyala",
                subtitle = "Cegah layar mati atau redup selama aplikasi digunakan",
                checked = keepScreenOn,
                onCheckedChange = { onToggleKeepScreenOn() },
                modifier = Modifier.testTag("toggle_keep_screen_on")
            )

            // Full-Screen Animated Screen Cover Settings (6 Themes + Configurable Time, Speed, Intensity & Clock)
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(GunmetalElevated)
                    .border(1.dp, SlateOutline, RoundedCornerShape(16.dp))
                    .padding(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AcUnit,
                            contentDescription = null,
                            tint = Color(screenCoverTheme.accentArgb),
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Penutup Layar & Animasi",
                            style = MaterialTheme.typography.titleMedium,
                            color = OpticalIce
                        )
                    }
                    Text(
                        text = formatScreenCoverTimeoutLabel(screenCoverTimeoutSeconds),
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        color = if (screenCoverTimeoutSeconds > 0) ShutterAmber else OpticalMuted,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(CarbonSurface)
                            .border(
                                1.dp,
                                if (screenCoverTimeoutSeconds > 0) ShutterAmber.copy(alpha = 0.65f) else SlateOutline,
                                CircleShape
                            )
                            .padding(horizontal = 9.dp, vertical = 3.dp)
                    )
                }

                Text(
                    text = "Tutup layar penuh secara otomatis dengan animasi setelah kamera tidak disentuh dalam waktu pilihan Anda.",
                    style = MaterialTheme.typography.bodyMedium,
                    fontSize = 11.5.sp,
                    color = OpticalMuted
                )

                // 6 Animation Themes (2-column grid)
                Text("Tema Animasi (6 Tema)", style = MaterialTheme.typography.labelLarge, color = OpticalIce)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ScreenCoverTheme.entries.chunked(2).forEach { rowThemes ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowThemes.forEach { itemTheme ->
                                val selected = screenCoverTheme == itemTheme
                                val dotColor = Color(itemTheme.accentArgb)
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .tactileSurfaceClickable(
                                            shape = RoundedCornerShape(12.dp),
                                            backgroundColor = if (selected) dotColor.copy(alpha = 0.18f) else CarbonSurface,
                                            borderColor = if (selected) dotColor else SlateOutline,
                                            borderWidth = if (selected) 1.5.dp else 1.dp,
                                            pressScale = 0.90f,
                                            pressTranslateY = 3.dp,
                                            restElevation = 3.dp,
                                            onClick = { onSelectScreenCoverTheme(itemTheme) }
                                        )
                                        .padding(horizontal = 10.dp)
                                        .testTag("screen_cover_theme_${itemTheme.name.lowercase()}")
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(dotColor)
                                    )
                                    Text(
                                        text = itemTheme.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) dotColor else OpticalIce,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }

                // Auto-Trigger Timeout Presets
                Text("Waktu Aktif Otomatis", style = MaterialTheme.typography.labelLarge, color = OpticalIce)
                val timeoutPresets = listOf(0, 10, 30, 60, 120, 300)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    timeoutPresets.forEach { sec ->
                        val selected = screenCoverTimeoutSeconds == sec
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .height(48.dp)
                                .tactileSurfaceClickable(
                                    shape = RoundedCornerShape(12.dp),
                                    backgroundColor = if (selected) ShutterAmberContainer else CarbonSurface,
                                    borderColor = if (selected) ShutterAmber else SlateOutline,
                                    borderWidth = if (selected) 1.5.dp else 1.dp,
                                    pressScale = 0.88f,
                                    pressTranslateY = 3.dp,
                                    restElevation = 3.dp,
                                    onClick = { onSelectScreenCoverTimeout(sec) }
                                )
                                .padding(horizontal = 12.dp)
                                .testTag("screen_cover_timeout_$sec")
                        ) {
                            Text(
                                text = formatScreenCoverTimeoutLabel(sec),
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = if (selected) ShutterAmber else OpticalIce
                            )
                        }
                    }
                }

                // Custom Fine-Tune Time Slider (5 dtk .. 300 dtk)
                if (screenCoverTimeoutSeconds > 0) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Atur Waktu Bebas", style = MaterialTheme.typography.labelMedium, color = OpticalMuted)
                            Text(
                                text = formatScreenCoverTimeoutLabel(screenCoverTimeoutSeconds),
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = ShutterAmber
                            )
                        }
                        Slider(
                            value = screenCoverTimeoutSeconds.toFloat(),
                            onValueChange = { raw ->
                                val snapped = ((raw / 5f).toInt() * 5).coerceIn(5, 300)
                                onSelectScreenCoverTimeout(snapped)
                            },
                            valueRange = 5f..300f,
                            colors = SliderDefaults.colors(
                                thumbColor = ShutterAmber,
                                activeTrackColor = ShutterAmber,
                                inactiveTrackColor = SlateOutline
                            ),
                            modifier = Modifier.testTag("screen_cover_timeout_slider")
                        )
                    }
                }

                // Animation Speed Selector
                Text("Kecepatan Animasi", style = MaterialTheme.typography.labelLarge, color = OpticalIce)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ScreenCoverSpeed.entries.forEach { spd ->
                        val selected = screenCoverSpeed == spd
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .tactileSurfaceClickable(
                                    shape = RoundedCornerShape(12.dp),
                                    backgroundColor = if (selected) ShutterAmberContainer else CarbonSurface,
                                    borderColor = if (selected) ShutterAmber else SlateOutline,
                                    borderWidth = if (selected) 1.5.dp else 1.dp,
                                    pressScale = 0.88f,
                                    pressTranslateY = 3.dp,
                                    restElevation = 3.dp,
                                    onClick = { onSelectScreenCoverSpeed(spd) }
                                )
                                .testTag("screen_cover_speed_${spd.name.lowercase()}")
                        ) {
                            Text(
                                text = spd.label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) ShutterAmber else OpticalIce
                            )
                        }
                    }
                }

                // Effect / Particle Intensity Slider
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Kepadatan Efek & Partikel", style = MaterialTheme.typography.labelMedium, color = OpticalMuted)
                        Text(
                            text = "${(screenCoverIntensity * 100).toInt()}%",
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = ShutterAmber
                        )
                    }
                    Slider(
                        value = screenCoverIntensity,
                        onValueChange = onChangeScreenCoverIntensity,
                        valueRange = 0.35f..1.0f,
                        colors = SliderDefaults.colors(
                            thumbColor = ShutterAmber,
                            activeTrackColor = ShutterAmber,
                            inactiveTrackColor = SlateOutline
                        ),
                        modifier = Modifier.testTag("screen_cover_intensity_slider")
                    )
                }

                // Show / Hide Clock Info Card Toggle
                SettingToggleRow(
                    title = "Tampilkan Jam & Tanggal",
                    subtitle = "Tampilkan info waktu langsung di layar penutup animasi",
                    checked = screenCoverShowClock,
                    onCheckedChange = { onToggleScreenCoverShowClock() },
                    modifier = Modifier.testTag("toggle_screen_cover_clock")
                )

                // Instant Preview Button
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .tactileSurfaceClickable(
                            shape = RoundedCornerShape(14.dp),
                            backgroundColor = Color(screenCoverTheme.accentArgb).copy(alpha = 0.22f),
                            borderColor = Color(screenCoverTheme.accentArgb),
                            borderWidth = 1.2.dp,
                            pressScale = 0.92f,
                            pressTranslateY = 3.5.dp,
                            restElevation = 4.dp,
                            onClick = onPreviewScreenCover
                        )
                        .testTag("preview_screen_cover_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = Color(screenCoverTheme.accentArgb),
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Pratinjau Animasi Sekarang",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = OpticalIce
                    )
                }
            }

            SettingToggleRow(
                title = "Garis Bantu Komposisi (3×3)",
                subtitle = "Membantu menyelaraskan horizon dan sudut foto",
                checked = showGridLines,
                onCheckedChange = { onToggleGrid() }
            )

            SettingToggleRow(
                title = "Rekam Audio Mikrofon",
                subtitle = "Aktifkan suara saat merekam video",
                checked = audioEnabledForVideo,
                onCheckedChange = { onToggleVideoAudio() }
            )

            // Super User Exclusive Additional Setting: Pengaturan User
            if (isSuperUser) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .tactileSurfaceClickable(
                            shape = RoundedCornerShape(16.dp),
                            backgroundColor = ShutterAmberContainer,
                            borderColor = ShutterAmber,
                            borderWidth = 1.5.dp,
                            pressScale = 0.92f,
                            pressTranslateY = 4.dp,
                            restElevation = 5.dp,
                            onClick = { onOpenUserManagement() }
                        )
                        .padding(horizontal = 14.dp, vertical = 14.dp)
                        .testTag("open_user_management_button")
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(ShutterAmber.copy(alpha = 0.2f))
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AdminPanelSettings,
                            contentDescription = "Pengaturan User",
                            tint = ShutterAmber,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Pengaturan User",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = ShutterAmber
                        )
                        Text(
                            text = "Tambah, edit, hapus, atau blok akun user",
                            style = MaterialTheme.typography.bodyMedium,
                            fontSize = 11.5.sp,
                            color = OpticalIce.copy(alpha = 0.85f)
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = ShutterAmber
                    )
                }
            }

            // Signed-in Google Account Card & Sign Out
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(GunmetalElevated)
                    .border(1.dp, SlateOutline, RoundedCornerShape(16.dp))
                    .padding(14.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.AccountCircle,
                        contentDescription = null,
                        tint = ShutterAmber,
                        modifier = Modifier.size(34.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = userDisplayName.ifBlank { "Akun Google Aktif" },
                                style = MaterialTheme.typography.titleMedium,
                                color = OpticalIce
                            )
                            Text(
                                text = if (isSuperUser) "SUPER USER" else "USER",
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 9.5.sp,
                                color = if (isSuperUser) ObsidianBlack else OpticalIce,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(if (isSuperUser) ShutterAmber else SlateOutline)
                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                        Text(
                            text = userEmail.ifBlank { "-" },
                            style = MaterialTheme.typography.labelMedium,
                            color = OpticalMuted
                        )
                    }
                }
                val signOutInteraction = remember { MutableInteractionSource() }
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onSignOut()
                    },
                    interactionSource = signOutInteraction,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .tactileButtonFeel(interactionSource = signOutInteraction)
                        .testTag("sign_out_google_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Logout,
                        contentDescription = null,
                        tint = ShutterAmber,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Keluar / Ganti Akun Google", color = OpticalIce, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}
