package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import coil.compose.AsyncImage
import com.example.model.BuiltInLogoStyle
import com.example.model.LogoWatermarkConfig
import com.example.model.StampFontStyle
import com.example.model.StampPosition
import com.example.model.WatermarkConfig
import com.example.model.WatermarkTemplate
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.PlayfairDisplayFamily
import com.example.ui.theme.PlusJakartaSansFamily
import com.example.ui.theme.ShutterAmber
import com.example.ui.theme.ShutterAmberBright
import com.example.ui.theme.TelemetryEmerald
import com.example.ui.theme.resolveStampFontFamily
import java.io.File
import java.util.Locale

@Composable
fun LiveWatermarkOverlay(
    watermark: WatermarkConfig,
    logoConfig: LogoWatermarkConfig,
    resolvedDateTime: String,
    onTapStamp: () -> Unit,
    onTapLogo: () -> Unit,
    onDragStamp: (Float, Float) -> Unit,
    onDragLogo: (Float, Float) -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .padding(contentPadding)
    ) {
        val boxWidthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
        val boxHeightPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)
        val isCompactHeight = maxHeight < 360.dp

        // 1. Live Custom Logo Watermark Preview (tappable & draggable)
        if (logoConfig.enabled) {
            var logoDragX by remember(logoConfig.useCustomPosition, logoConfig.offsetXFraction, logoConfig.position) {
                mutableFloatStateOf(
                    if (logoConfig.useCustomPosition) logoConfig.offsetXFraction
                    else defaultXFraction(logoConfig.position, isLogo = true)
                )
            }
            var logoDragY by remember(logoConfig.useCustomPosition, logoConfig.offsetYFraction, logoConfig.position) {
                mutableFloatStateOf(
                    if (logoConfig.useCustomPosition) logoConfig.offsetYFraction
                    else defaultYFraction(logoConfig.position, isLogo = true)
                )
            }

            val logoModifier = if (logoConfig.useCustomPosition) {
                Modifier
                    .offset {
                        IntOffset(
                            (boxWidthPx * logoDragX).roundToInt(),
                            (boxHeightPx * logoDragY).roundToInt()
                        )
                    }
            } else {
                Modifier
                    .align(logoConfig.position.toAlignment())
                    .padding(if (isCompactHeight) 10.dp else 14.dp)
            }

            Box(
                modifier = logoModifier
                    .pointerInput(boxWidthPx, boxHeightPx) {
                        detectDragGestures(
                            onDragEnd = { onDragLogo(logoDragX, logoDragY) }
                        ) { change, dragAmount ->
                            change.consume()
                            logoDragX = (logoDragX + dragAmount.x / boxWidthPx).coerceIn(0.02f, 0.84f)
                            logoDragY = (logoDragY + dragAmount.y / boxHeightPx).coerceIn(0.02f, 0.84f)
                            onDragLogo(logoDragX, logoDragY)
                        }
                    }
                    .clickable(onClick = onTapLogo)
                    .testTag("live_logo_watermark")
            ) {
                LiveLogoBadge(logoConfig = logoConfig, isCompactHeight = isCompactHeight)
            }
        }

        // 2. Live Stamp Watermark Preview (tappable & dynamically draggable)
        if (watermark.template != WatermarkTemplate.NONE) {
            val nameLine = buildString {
                if (watermark.showName && watermark.photographerName.isNotBlank()) {
                    append(watermark.photographerName.trim())
                }
                if (watermark.customNote.isNotBlank()) {
                    if (isNotEmpty()) append(" • ")
                    append(watermark.customNote.trim())
                }
            }
            val locationLine = buildString {
                if (watermark.showLocation && watermark.locationText.isNotBlank()) {
                    append(watermark.locationText.trim())
                }
                if (watermark.showCoordinates && watermark.coordinatesText.isNotBlank()) {
                    if (isNotEmpty()) append(" | ")
                    append(watermark.coordinatesText.trim())
                }
            }
            val dateLine = if (watermark.showDateTime) resolvedDateTime else ""
            val visualStyle = StampVisualStyle.from(watermark)

            when (watermark.template) {
                WatermarkTemplate.CAMERA_FRAME -> {
                    CameraFrameLiveFooter(
                        nameLine = nameLine.ifEmpty { "CapLensa" },
                        noteLine = watermark.customNote.ifBlank { "SHOT ON CAPLENSA PRO" },
                        dateLine = dateLine,
                        locationLine = locationLine,
                        style = visualStyle,
                        isCompact = isCompactHeight,
                        onClick = onTapStamp,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .testTag("live_watermark_stamp")
                    )
                }

                WatermarkTemplate.POLAROID_CARD -> {
                    PolaroidLiveFooter(
                        titleLine = nameLine.ifEmpty { "Kenangan CapLensa" },
                        dateLine = dateLine,
                        locationLine = locationLine,
                        style = visualStyle,
                        isCompact = isCompactHeight,
                        onClick = onTapStamp,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .testTag("live_watermark_stamp")
                    )
                }

                else -> {
                    var stampDragX by remember(watermark.useCustomPosition, watermark.offsetXFraction, watermark.position) {
                        mutableFloatStateOf(
                            if (watermark.useCustomPosition) watermark.offsetXFraction
                            else defaultXFraction(watermark.position, isLogo = false)
                        )
                    }
                    var stampDragY by remember(watermark.useCustomPosition, watermark.offsetYFraction, watermark.position) {
                        mutableFloatStateOf(
                            if (watermark.useCustomPosition) watermark.offsetYFraction
                            else defaultYFraction(watermark.position, isLogo = false)
                        )
                    }

                    val stampPosModifier = if (watermark.useCustomPosition) {
                        Modifier.offset {
                            IntOffset(
                                (boxWidthPx * stampDragX).roundToInt(),
                                (boxHeightPx * stampDragY).roundToInt()
                            )
                        }
                    } else {
                        Modifier
                            .align(watermark.position.toAlignment())
                            .padding(14.dp)
                    }

                    Box(
                        modifier = stampPosModifier
                            .pointerInput(boxWidthPx, boxHeightPx) {
                                detectDragGestures(
                                    onDragEnd = { onDragStamp(stampDragX, stampDragY) }
                                ) { change, dragAmount ->
                                    change.consume()
                                    stampDragX = (stampDragX + dragAmount.x / boxWidthPx).coerceIn(0.02f, 0.72f)
                                    stampDragY = (stampDragY + dragAmount.y / boxHeightPx).coerceIn(0.04f, 0.86f)
                                    onDragStamp(stampDragX, stampDragY)
                                }
                            }
                            .clickable(onClick = onTapStamp)
                            .testTag("live_watermark_stamp")
                    ) {
                        when (watermark.template) {
                            WatermarkTemplate.CLASSIC_MINIMAL -> ClassicMinimalPreview(
                                dateLine = dateLine,
                                nameLine = nameLine,
                                locationLine = locationLine,
                                style = visualStyle,
                                alignEnd = !watermark.useCustomPosition && watermark.position.isRightAligned()
                            )
                            WatermarkTemplate.GPS_FIELD_LOG -> GpsFieldLogPreview(
                                dateLine = dateLine,
                                nameLine = nameLine,
                                locationLine = locationLine,
                                style = visualStyle
                            )
                            WatermarkTemplate.TACTICAL_GRID -> TacticalGridPreview(
                                dateLine = dateLine,
                                nameLine = nameLine,
                                locationLine = locationLine,
                                style = visualStyle
                            )
                            WatermarkTemplate.EDITORIAL_MAG -> EditorialMagPreview(
                                dateLine = dateLine,
                                nameLine = nameLine,
                                locationLine = locationLine,
                                style = visualStyle,
                                alignEnd = !watermark.useCustomPosition && watermark.position.isRightAligned()
                            )
                            WatermarkTemplate.RETRO_DATE -> RetroDatePreview(
                                dateLine = dateLine,
                                nameLine = nameLine,
                                locationLine = locationLine,
                                style = visualStyle,
                                alignEnd = !watermark.useCustomPosition && watermark.position.isRightAligned()
                            )
                            WatermarkTemplate.GLASS_BADGE -> GlassBadgePreview(
                                dateLine = dateLine,
                                nameLine = nameLine,
                                locationLine = locationLine,
                                style = visualStyle
                            )
                            else -> Unit
                        }
                    }
                }
            }
        }
    }
}

private data class StampVisualStyle(
    val dateTimeScale: Float,
    val fontScale: Float,
    val dateTimeColorArgb: Long,
    val textColorArgb: Long,
    val fontStyle: StampFontStyle
) {
    val maxScale: Float get() = maxOf(dateTimeScale, fontScale)

    fun font(defaultFamily: FontFamily): FontFamily = resolveStampFontFamily(fontStyle, defaultFamily)

    fun dateColor(defaultColor: Color): Color =
        if (dateTimeColorArgb != 0L) Color(dateTimeColorArgb) else defaultColor

    fun textColor(defaultColor: Color): Color =
        if (textColorArgb != 0L) Color(textColorArgb) else defaultColor

    fun subTextColor(defaultColor: Color): Color =
        if (textColorArgb != 0L) Color(textColorArgb).copy(alpha = 0.88f) else defaultColor

    fun dateSp(baseSp: Float): TextUnit = (baseSp * dateTimeScale).sp

    fun fontSp(baseSp: Float): TextUnit = (baseSp * fontScale).sp

    companion object {
        fun from(wm: WatermarkConfig) = StampVisualStyle(
            dateTimeScale = wm.dateTimeScale.coerceIn(0.7f, 1.8f),
            fontScale = wm.fontScale.coerceIn(0.7f, 1.8f),
            dateTimeColorArgb = wm.dateTimeColorArgb,
            textColorArgb = wm.textColorArgb,
            fontStyle = wm.fontStyle
        )
    }
}

private fun defaultXFraction(position: StampPosition, isLogo: Boolean): Float = when (position) {
    StampPosition.TOP_LEFT, StampPosition.BOTTOM_LEFT -> 0.04f
    StampPosition.TOP_RIGHT, StampPosition.BOTTOM_RIGHT -> if (isLogo) 0.78f else 0.36f
}

private fun defaultYFraction(position: StampPosition, isLogo: Boolean): Float = when (position) {
    StampPosition.TOP_LEFT, StampPosition.TOP_RIGHT -> 0.04f
    StampPosition.BOTTOM_LEFT, StampPosition.BOTTOM_RIGHT -> if (isLogo) 0.80f else 0.78f
}

@Composable
private fun LiveLogoBadge(
    logoConfig: LogoWatermarkConfig,
    isCompactHeight: Boolean = false
) {
    val baseDp = if (isCompactHeight) 38f else 46f
    val sizeDp = (baseDp * logoConfig.sizeScale.coerceIn(0.6f, 1.6f)).dp
    val customFile = logoConfig.customLogoPath?.let { File(it) }?.takeIf { it.exists() }

    if (logoConfig.style == BuiltInLogoStyle.CUSTOM_IMAGE && customFile != null) {
        AsyncImage(
            model = customFile,
            contentDescription = "Logo watermark khusus",
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .size(sizeDp)
                .alpha(logoConfig.opacity)
        )
        return
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(sizeDp)
            .alpha(logoConfig.opacity)
    ) {
        when (logoConfig.style) {
            BuiltInLogoStyle.MONOGRAM_BADGE -> {
                val initials = logoConfig.brandText.trim()
                    .split(" ")
                    .filter { it.isNotBlank() }
                    .take(2)
                    .joinToString("") { it.first().uppercase() }
                    .ifEmpty { "CL" }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .background(Color(0xC20F1115))
                        .border(2.dp, ShutterAmber, CircleShape)
                ) {
                    Text(
                        text = initials,
                        color = Color.White,
                        fontFamily = PlusJakartaSansFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = (14f * logoConfig.sizeScale).coerceIn(10f, 22f).sp
                    )
                }
            }

            BuiltInLogoStyle.STAMP_SEAL -> {
                val label = logoConfig.brandText.trim().take(8).uppercase(Locale.getDefault()).ifEmpty { "CAPLENSA" }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .border(1.8.dp, Color.White, CircleShape)
                        .padding(3.dp)
                        .border(1.dp, ShutterAmber, CircleShape)
                ) {
                    Text(
                        text = label,
                        color = Color.White,
                        fontFamily = PlusJakartaSansFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = (7f * logoConfig.sizeScale).coerceIn(6f, 11f).sp,
                        maxLines = 1
                    )
                }
            }

            else -> {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val r = size.minDimension * 0.45f
                    drawCircle(color = Color(0xB80F1115), radius = r)
                    drawCircle(color = Color.White, radius = r, style = Stroke(width = size.minDimension * 0.06f))
                    drawCircle(color = ShutterAmber, radius = r * 0.56f, style = Stroke(width = size.minDimension * 0.05f))
                    drawCircle(color = ShutterAmber, radius = r * 0.18f)
                }
            }
        }
    }
}

@Composable
private fun ClassicMinimalPreview(
    dateLine: String,
    nameLine: String,
    locationLine: String,
    style: StampVisualStyle,
    alignEnd: Boolean
) {
    val textShadow = Shadow(color = Color(0xC0000000), offset = Offset(0f, 2f), blurRadius = 6f)
    Column(
        horizontalAlignment = if (alignEnd) Alignment.End else Alignment.Start,
        modifier = Modifier.widthIn(max = (260f * style.maxScale.coerceAtLeast(1f)).coerceAtMost(350f).dp)
    ) {
        if (dateLine.isNotEmpty()) {
            Text(
                text = dateLine,
                style = TextStyle(
                    fontFamily = style.font(JetBrainsMonoFamily),
                    fontWeight = FontWeight.Bold,
                    fontSize = style.dateSp(13f),
                    color = style.dateColor(ShutterAmberBright),
                    shadow = textShadow
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (nameLine.isNotEmpty()) {
            Text(
                text = nameLine,
                style = TextStyle(
                    fontFamily = style.font(PlusJakartaSansFamily),
                    fontWeight = FontWeight.Bold,
                    fontSize = style.fontSp(12f),
                    color = style.textColor(Color.White),
                    shadow = textShadow
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (locationLine.isNotEmpty()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.LocationOn,
                    contentDescription = null,
                    tint = style.subTextColor(Color(0xFFE5E7EB)),
                    modifier = Modifier.size((12f * style.fontScale).coerceIn(10f, 20f).dp)
                )
                Spacer(Modifier.width(2.dp))
                Text(
                    text = locationLine,
                    style = TextStyle(
                        fontFamily = style.font(PlusJakartaSansFamily),
                        fontSize = style.fontSp(10f),
                        color = style.subTextColor(Color(0xFFE5E7EB)),
                        shadow = textShadow
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(top = 2.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Edit,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.65f),
                modifier = Modifier.size(9.dp)
            )
            Spacer(Modifier.width(3.dp))
            Text(
                text = "Ketuk untuk edit",
                fontFamily = PlusJakartaSansFamily,
                fontSize = 9.sp,
                color = Color.White.copy(alpha = 0.65f)
            )
        }
    }
}

@Composable
private fun GpsFieldLogPreview(
    dateLine: String,
    nameLine: String,
    locationLine: String,
    style: StampVisualStyle
) {
    Row(
        modifier = Modifier
            .widthIn(max = (270f * style.maxScale.coerceAtLeast(1f)).coerceAtMost(355f).dp)
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xBA0D1016))
            .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .height((42f * style.maxScale).coerceIn(32f, 76f).dp)
                .clip(RoundedCornerShape(2.dp))
                .background(TelemetryEmerald)
        )
        Spacer(Modifier.width(8.dp))
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = "● GPS FIELD STAMP",
                fontFamily = style.font(JetBrainsMonoFamily),
                fontWeight = FontWeight.Bold,
                fontSize = style.fontSp(8.5f),
                color = TelemetryEmerald
            )
            if (nameLine.isNotEmpty()) {
                Text(
                    text = nameLine,
                    fontFamily = style.font(PlusJakartaSansFamily),
                    fontWeight = FontWeight.Bold,
                    fontSize = style.fontSp(11.5f),
                    color = style.textColor(Color.White),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (dateLine.isNotEmpty()) {
                Text(
                    text = dateLine,
                    fontFamily = style.font(JetBrainsMonoFamily),
                    fontSize = style.dateSp(9.5f),
                    color = style.dateColor(Color(0xFFD1D5DB)),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (locationLine.isNotEmpty()) {
                Text(
                    text = locationLine,
                    fontFamily = style.font(JetBrainsMonoFamily),
                    fontSize = style.fontSp(9f),
                    color = style.subTextColor(Color(0xFFD1D5DB)),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun TacticalGridPreview(
    dateLine: String,
    nameLine: String,
    locationLine: String,
    style: StampVisualStyle
) {
    Box(
        modifier = Modifier
            .widthIn(max = (270f * style.maxScale.coerceAtLeast(1f)).coerceAtMost(355f).dp)
            .background(Color(0x9E0A0C10))
            .border(1.2.dp, ShutterAmber.copy(alpha = 0.85f))
            .padding(horizontal = 10.dp, vertical = 7.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = "[ REC // CAPLENSA HUD ]",
                fontFamily = style.font(JetBrainsMonoFamily),
                fontWeight = FontWeight.Bold,
                fontSize = style.fontSp(8.5f),
                color = ShutterAmber
            )
            if (dateLine.isNotEmpty()) {
                Text(
                    text = "TIME : $dateLine",
                    fontFamily = style.font(JetBrainsMonoFamily),
                    fontSize = style.dateSp(9.5f),
                    color = style.dateColor(Color.White),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (nameLine.isNotEmpty()) {
                Text(
                    text = "USER : $nameLine",
                    fontFamily = style.font(JetBrainsMonoFamily),
                    fontSize = style.fontSp(9.5f),
                    color = style.textColor(Color.White),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (locationLine.isNotEmpty()) {
                Text(
                    text = "LOC  : $locationLine",
                    fontFamily = style.font(JetBrainsMonoFamily),
                    fontSize = style.fontSp(9f),
                    color = style.subTextColor(Color.White),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun EditorialMagPreview(
    dateLine: String,
    nameLine: String,
    locationLine: String,
    style: StampVisualStyle,
    alignEnd: Boolean
) {
    val textShadow = Shadow(color = Color(0xB8000000), offset = Offset(0f, 2f), blurRadius = 8f)
    Column(
        horizontalAlignment = if (alignEnd) Alignment.End else Alignment.Start,
        modifier = Modifier.widthIn(max = (260f * style.maxScale.coerceAtLeast(1f)).coerceAtMost(350f).dp)
    ) {
        Text(
            text = nameLine.ifEmpty { "CapLensa Edition" },
            style = TextStyle(
                fontFamily = style.font(PlayfairDisplayFamily),
                fontWeight = FontWeight.Bold,
                fontSize = style.fontSp(17f),
                color = style.textColor(Color.White),
                shadow = textShadow
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Box(
            modifier = Modifier
                .padding(vertical = 3.dp)
                .width(42.dp)
                .height(1.5.dp)
                .background(ShutterAmber)
        )
        if (dateLine.isNotEmpty()) {
            Text(
                text = dateLine.uppercase(Locale.getDefault()),
                style = TextStyle(
                    fontFamily = style.font(PlusJakartaSansFamily),
                    fontWeight = FontWeight.SemiBold,
                    fontSize = style.dateSp(9f),
                    letterSpacing = 0.8.sp,
                    color = style.dateColor(Color(0xFFF3F4F6)),
                    shadow = textShadow
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (locationLine.isNotEmpty()) {
            Text(
                text = locationLine.uppercase(Locale.getDefault()),
                style = TextStyle(
                    fontFamily = style.font(PlusJakartaSansFamily),
                    fontSize = style.fontSp(8.5f),
                    letterSpacing = 1.sp,
                    color = style.subTextColor(Color(0xFFE5E7EB)),
                    shadow = textShadow
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun RetroDatePreview(
    dateLine: String,
    nameLine: String,
    locationLine: String,
    style: StampVisualStyle,
    alignEnd: Boolean
) {
    val resolvedDateColor = style.dateColor(Color(0xFFFF6B1A))
    val glowShadow = Shadow(color = resolvedDateColor.copy(alpha = 0.85f), offset = Offset.Zero, blurRadius = 10f)
    Column(
        horizontalAlignment = if (alignEnd) Alignment.End else Alignment.Start,
        modifier = Modifier.widthIn(max = (260f * style.maxScale.coerceAtLeast(1f)).coerceAtMost(350f).dp)
    ) {
        if (dateLine.isNotEmpty()) {
            Text(
                text = dateLine,
                style = TextStyle(
                    fontFamily = style.font(JetBrainsMonoFamily),
                    fontWeight = FontWeight.Bold,
                    fontSize = style.dateSp(15f),
                    letterSpacing = 1.2.sp,
                    color = resolvedDateColor,
                    shadow = glowShadow
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        val sub = listOf(nameLine, locationLine).filter { it.isNotBlank() }.joinToString(" • ")
        if (sub.isNotEmpty()) {
            Text(
                text = sub,
                style = TextStyle(
                    fontFamily = style.font(JetBrainsMonoFamily),
                    fontSize = style.fontSp(9.5f),
                    color = style.textColor(Color(0xFFFFAD66)),
                    shadow = glowShadow
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun GlassBadgePreview(
    dateLine: String,
    nameLine: String,
    locationLine: String,
    style: StampVisualStyle
) {
    Column(
        modifier = Modifier
            .widthIn(max = (270f * style.maxScale.coerceAtLeast(1f)).coerceAtMost(355f).dp)
            .clip(RoundedCornerShape(24.dp))
            .background(Color(0xAD12141A))
            .border(1.dp, ShutterAmber.copy(alpha = 0.65f), RoundedCornerShape(24.dp))
            .padding(horizontal = 14.dp, vertical = 7.dp)
    ) {
        if (nameLine.isNotEmpty()) {
            Text(
                text = nameLine,
                fontFamily = style.font(PlusJakartaSansFamily),
                fontWeight = FontWeight.Bold,
                fontSize = style.fontSp(11.5f),
                color = style.textColor(Color.White),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (dateLine.isNotEmpty()) {
            Text(
                text = dateLine,
                fontFamily = style.font(JetBrainsMonoFamily),
                fontWeight = FontWeight.SemiBold,
                fontSize = style.dateSp(9.5f),
                color = style.dateColor(ShutterAmberBright),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (locationLine.isNotEmpty()) {
            Text(
                text = locationLine,
                fontFamily = style.font(PlusJakartaSansFamily),
                fontSize = style.fontSp(8.5f),
                color = style.subTextColor(Color(0xFFE5E7EB)),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun CameraFrameLiveFooter(
    nameLine: String,
    noteLine: String,
    dateLine: String,
    locationLine: String,
    style: StampVisualStyle,
    isCompact: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .background(Color.White.copy(alpha = 0.96f))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = if (isCompact) 6.dp else 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(ShutterAmber)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF111318))
                )
            }
            Spacer(Modifier.width(8.dp))
            Column {
                Text(
                    text = nameLine,
                    fontFamily = style.font(PlusJakartaSansFamily),
                    fontWeight = FontWeight.Bold,
                    fontSize = style.fontSp(12f),
                    color = style.textColor(Color(0xFF111318)),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = noteLine,
                    fontFamily = style.font(PlusJakartaSansFamily),
                    fontSize = style.fontSp(8.5f),
                    color = style.subTextColor(Color(0xFF6B7280)),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        Column(horizontalAlignment = Alignment.End) {
            if (dateLine.isNotEmpty()) {
                Text(
                    text = dateLine,
                    fontFamily = style.font(JetBrainsMonoFamily),
                    fontWeight = FontWeight.Bold,
                    fontSize = style.dateSp(9.5f),
                    color = style.dateColor(Color(0xFF111318)),
                    maxLines = 1
                )
            }
            if (locationLine.isNotEmpty()) {
                Text(
                    text = locationLine,
                    fontFamily = style.font(PlusJakartaSansFamily),
                    fontSize = style.fontSp(8.5f),
                    color = style.subTextColor(Color(0xFF4B5563)),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun PolaroidLiveFooter(
    titleLine: String,
    dateLine: String,
    locationLine: String,
    style: StampVisualStyle,
    isCompact: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .background(Color(0xF7FAF6EE))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = if (isCompact) 7.dp else 12.dp)
    ) {
        Text(
            text = titleLine,
            fontFamily = style.font(PlayfairDisplayFamily),
            fontWeight = FontWeight.Bold,
            fontSize = style.fontSp(if (isCompact) 13f else 15f),
            color = style.textColor(Color(0xFF1F2329)),
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (dateLine.isNotEmpty()) {
            Spacer(Modifier.height(2.dp))
            Text(
                text = dateLine,
                fontFamily = style.font(JetBrainsMonoFamily),
                fontSize = style.dateSp(9f),
                color = style.dateColor(Color(0xFF6B7280)),
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (locationLine.isNotEmpty()) {
            Text(
                text = locationLine,
                fontFamily = style.font(PlusJakartaSansFamily),
                fontSize = style.fontSp(8.5f),
                color = style.subTextColor(Color(0xFF6B7280)),
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun StampPosition.toAlignment(): Alignment = when (this) {
    StampPosition.BOTTOM_LEFT -> Alignment.BottomStart
    StampPosition.BOTTOM_RIGHT -> Alignment.BottomEnd
    StampPosition.TOP_LEFT -> Alignment.TopStart
    StampPosition.TOP_RIGHT -> Alignment.TopEnd
}

private fun StampPosition.isRightAligned(): Boolean =
    this == StampPosition.BOTTOM_RIGHT || this == StampPosition.TOP_RIGHT
