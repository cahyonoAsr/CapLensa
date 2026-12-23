package com.example.camera

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrixColorFilter
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.model.AspectRatioOption
import com.example.model.BuiltInLogoStyle
import com.example.model.ColorFilterPreset
import com.example.model.FilterAdjustments
import com.example.model.LogoWatermarkConfig
import com.example.model.PhotoFormatOption
import com.example.model.PhotoResolution
import com.example.model.StampFontStyle
import com.example.model.StampPosition
import com.example.model.WatermarkConfig
import com.example.model.WatermarkTemplate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.min
import kotlin.math.roundToInt

data class PhotoRenderRequest(
    val jpegBytes: ByteArray,
    val rotationDegrees: Int,
    val isFrontCamera: Boolean,
    val resolution: PhotoResolution,
    val aspectRatio: AspectRatioOption,
    val filterPreset: ColorFilterPreset,
    val filterAdjustments: FilterAdjustments,
    val applySoftwareNightBoost: Boolean,
    val watermark: WatermarkConfig,
    val resolvedDateTimeText: String,
    val logoConfig: LogoWatermarkConfig,
    val photoFormat: PhotoFormatOption = PhotoFormatOption.JPEG
)

object WatermarkRenderer {

    @Volatile
    private var cachedStampFonts: StampFonts? = null

    private fun getOrLoadStampFonts(context: Context): StampFonts {
        cachedStampFonts?.let { return it }
        val appCtx = context.applicationContext
        val loaded = StampFonts(
            sans = ResourcesCompat.getFont(appCtx, R.font.plus_jakarta_sans) ?: Typeface.SANS_SERIF,
            mono = ResourcesCompat.getFont(appCtx, R.font.jetbrains_mono) ?: Typeface.MONOSPACE,
            serif = ResourcesCompat.getFont(appCtx, R.font.playfair_display) ?: Typeface.SERIF,
            poster = ResourcesCompat.getFont(appCtx, R.font.bebas_neue) ?: Typeface.SANS_SERIF,
            digital = ResourcesCompat.getFont(appCtx, R.font.orbitron) ?: Typeface.MONOSPACE,
            script = ResourcesCompat.getFont(appCtx, R.font.dancing_script) ?: Typeface.SERIF
        )
        cachedStampFonts = loaded
        return loaded
    }

    suspend fun processAndSavePhoto(
        context: Context,
        request: PhotoRenderRequest
    ): PhotoSaveResult = withContext(Dispatchers.Default) {
        // 1. Decode with subsampling when needed to keep memory light & fast
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(request.jpegBytes, 0, request.jpegBytes.size, boundsOpts)

        val targetMax = request.resolution.maxDimensionPx
        val sampleSize = if (targetMax > 0) {
            calculateInSampleSize(boundsOpts.outWidth, boundsOpts.outHeight, targetMax)
        } else {
            1
        }

        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }

        val rawBitmap = BitmapFactory.decodeByteArray(
            request.jpegBytes,
            0,
            request.jpegBytes.size,
            decodeOpts
        ) ?: return@withContext PhotoSaveResult(null)

        // 2. Rotate & mirror front camera if needed
        val orientedBitmap = orientBitmap(rawBitmap, request.rotationDegrees, request.isFrontCamera)
        if (orientedBitmap !== rawBitmap) rawBitmap.recycle()

        // 3. Crop to chosen aspect ratio (4:3, 16:9, 1:1)
        val croppedBitmap = cropToAspectRatio(orientedBitmap, request.aspectRatio)
        if (croppedBitmap !== orientedBitmap) orientedBitmap.recycle()

        // 4. Scale down to exact selected resolution cap if larger
        val sizedBitmap = scaleToMaxDimension(croppedBitmap, targetMax)
        if (sizedBitmap !== croppedBitmap) croppedBitmap.recycle()

        // 5. Composite color filter + frame/stamp watermark + custom logo watermark
        val finalBitmap = renderComposite(context, sizedBitmap, request)
        if (finalBitmap !== sizedBitmap) sizedBitmap.recycle()

        // 6. Save atomically to MediaStore Gallery (Pictures/CapLensa) in JPEG or HEIF/HEIC format
        val saveResult = withContext(Dispatchers.IO) {
            MediaEncodingHelper.saveBitmapToGallery(
                context = context,
                bitmap = finalBitmap,
                format = request.photoFormat,
                filePrefix = "CapLensa"
            )
        }
        finalBitmap.recycle()
        saveResult
    }

    private fun calculateInSampleSize(srcW: Int, srcH: Int, maxDim: Int): Int {
        var inSampleSize = 1
        val largest = maxOf(srcW, srcH)
        while (largest / (inSampleSize * 2) >= maxDim) {
            inSampleSize *= 2
        }
        return inSampleSize
    }

    private fun orientBitmap(source: Bitmap, rotationDegrees: Int, mirrorHorizontal: Boolean): Bitmap {
        if (rotationDegrees == 0 && !mirrorHorizontal) return source
        val matrix = Matrix()
        if (rotationDegrees != 0) {
            matrix.postRotate(rotationDegrees.toFloat())
        }
        if (mirrorHorizontal) {
            matrix.postScale(-1f, 1f)
        }
        return Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
    }

    private fun cropToAspectRatio(source: Bitmap, aspectRatio: AspectRatioOption): Bitmap {
        if (aspectRatio == AspectRatioOption.RATIO_FULL || aspectRatio.ratioWidth <= 0 || aspectRatio.ratioHeight <= 0) {
            return source
        }
        val w = source.width
        val h = source.height
        val isPortrait = h >= w
        val targetRatio = if (isPortrait) {
            aspectRatio.ratioWidth.toFloat() / aspectRatio.ratioHeight.toFloat()
        } else {
            aspectRatio.ratioHeight.toFloat() / aspectRatio.ratioWidth.toFloat()
        }
        val currentRatio = w.toFloat() / h.toFloat()
        if (kotlin.math.abs(currentRatio - targetRatio) < 0.02f) return source

        val cropW: Int
        val cropH: Int
        if (currentRatio > targetRatio) {
            cropH = h
            cropW = (h * targetRatio).roundToInt().coerceAtMost(w)
        } else {
            cropW = w
            cropH = (w / targetRatio).roundToInt().coerceAtMost(h)
        }
        val startX = ((w - cropW) / 2).coerceAtLeast(0)
        val startY = ((h - cropH) / 2).coerceAtLeast(0)
        return Bitmap.createBitmap(source, startX, startY, cropW, cropH)
    }

    private fun scaleToMaxDimension(source: Bitmap, maxDim: Int): Bitmap {
        if (maxDim <= 0) return source
        val largest = maxOf(source.width, source.height)
        if (largest <= maxDim) return source
        val scale = maxDim.toFloat() / largest.toFloat()
        val newW = (source.width * scale).roundToInt().coerceAtLeast(1)
        val newH = (source.height * scale).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(source, newW, newH, true)
    }

    private fun renderComposite(
        context: Context,
        photo: Bitmap,
        request: PhotoRenderRequest
    ): Bitmap {
        val photoW = photo.width
        val photoH = photo.height
        val baseUnit = min(photoW, photoH).toFloat()

        val stampFonts = getOrLoadStampFonts(context)

        val filterPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        if (!ColorMatrixHelper.isIdentity(
                request.filterPreset,
                request.filterAdjustments,
                request.applySoftwareNightBoost
            )
        ) {
            val cm = ColorMatrixHelper.buildColorMatrix(
                request.filterPreset,
                request.filterAdjustments,
                request.applySoftwareNightBoost
            )
            filterPaint.colorFilter = ColorMatrixColorFilter(cm)
        }

        // Handle framed templates (CAMERA_FRAME and POLAROID_CARD) vs overlay templates
        val wm = request.watermark
        val maxScale = maxOf(wm.dateTimeScale.coerceIn(0.7f, 1.8f), wm.fontScale.coerceIn(0.7f, 1.8f))
        return when (wm.template) {
            WatermarkTemplate.CAMERA_FRAME -> {
                val frameScaleBoost = if (maxScale > 1.0f) 1f + (maxScale - 1f) * 0.55f else 1f
                val barHeight = (baseUnit * 0.145f * frameScaleBoost).roundToInt().coerceAtLeast(96)
                val out = Bitmap.createBitmap(photoW, photoH + barHeight, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(out)
                canvas.drawColor(Color.WHITE)
                canvas.drawBitmap(photo, 0f, 0f, filterPaint)
                if (request.logoConfig.enabled) {
                    drawLogoWatermark(canvas, RectF(0f, 0f, photoW.toFloat(), photoH.toFloat()), request.logoConfig, stampFonts.sans)
                }
                drawCameraFrameFooter(
                    canvas = canvas,
                    photoW = photoW.toFloat(),
                    photoH = photoH.toFloat(),
                    barHeight = barHeight.toFloat(),
                    baseUnit = baseUnit,
                    wm = wm,
                    dateTimeText = request.resolvedDateTimeText,
                    fonts = stampFonts
                )
                out
            }

            WatermarkTemplate.POLAROID_CARD -> {
                val sidePad = (baseUnit * 0.045f).roundToInt().coerceAtLeast(24)
                val frameScaleBoost = if (maxScale > 1.0f) 1f + (maxScale - 1f) * 0.55f else 1f
                val bottomPad = (baseUnit * 0.21f * frameScaleBoost).roundToInt().coerceAtLeast(132)
                val outW = photoW + sidePad * 2
                val outH = photoH + sidePad + bottomPad
                val out = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(out)
                canvas.drawColor(Color.parseColor("#FAF6EE"))
                canvas.drawBitmap(photo, sidePad.toFloat(), sidePad.toFloat(), filterPaint)
                // Crisp inner hairline around photo
                val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = (baseUnit * 0.002f).coerceAtLeast(1.5f)
                    color = Color.parseColor("#E5DED0")
                }
                canvas.drawRect(
                    sidePad.toFloat(),
                    sidePad.toFloat(),
                    (sidePad + photoW).toFloat(),
                    (sidePad + photoH).toFloat(),
                    borderPaint
                )
                if (request.logoConfig.enabled) {
                    drawLogoWatermark(
                        canvas,
                        RectF(sidePad.toFloat(), sidePad.toFloat(), (sidePad + photoW).toFloat(), (sidePad + photoH).toFloat()),
                        request.logoConfig,
                        stampFonts.sans
                    )
                }
                drawPolaroidFooter(
                    canvas = canvas,
                    outW = outW.toFloat(),
                    photoBottomY = (sidePad + photoH).toFloat(),
                    bottomPad = bottomPad.toFloat(),
                    sidePad = sidePad.toFloat(),
                    baseUnit = baseUnit,
                    wm = wm,
                    dateTimeText = request.resolvedDateTimeText,
                    fonts = stampFonts
                )
                out
            }

            else -> {
                val out = Bitmap.createBitmap(photoW, photoH, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(out)
                canvas.drawBitmap(photo, 0f, 0f, filterPaint)
                val photoBounds = RectF(0f, 0f, photoW.toFloat(), photoH.toFloat())
                if (request.logoConfig.enabled) {
                    drawLogoWatermark(canvas, photoBounds, request.logoConfig, stampFonts.sans)
                }
                if (wm.template != WatermarkTemplate.NONE) {
                    drawOverlayWatermark(
                        canvas = canvas,
                        w = photoW.toFloat(),
                        h = photoH.toFloat(),
                        wm = wm,
                        dateTimeText = request.resolvedDateTimeText,
                        fonts = stampFonts
                    )
                }
                out
            }
        }
    }

    private data class StampFonts(
        val sans: Typeface,
        val mono: Typeface,
        val serif: Typeface,
        val poster: Typeface,
        val digital: Typeface,
        val script: Typeface
    ) {
        fun resolve(style: StampFontStyle, defaultTypeface: Typeface): Typeface = when (style) {
            StampFontStyle.DEFAULT -> defaultTypeface
            StampFontStyle.MODERN -> sans
            StampFontStyle.MONO -> mono
            StampFontStyle.SERIF -> serif
            StampFontStyle.POSTER -> poster
            StampFontStyle.DIGITAL -> digital
            StampFontStyle.SCRIPT -> script
        }
    }

    private fun resolveDateColor(wm: WatermarkConfig, defaultColor: Int): Int =
        if (wm.dateTimeColorArgb != 0L) wm.dateTimeColorArgb.toInt() else defaultColor

    private fun resolveTextColor(wm: WatermarkConfig, defaultColor: Int): Int =
        if (wm.textColorArgb != 0L) wm.textColorArgb.toInt() else defaultColor

    private fun resolveSubTextColor(wm: WatermarkConfig, defaultColor: Int): Int {
        if (wm.textColorArgb == 0L) return defaultColor
        val c = wm.textColorArgb.toInt()
        return Color.argb(225, Color.red(c), Color.green(c), Color.blue(c))
    }

    private fun drawOverlayWatermark(
        canvas: Canvas,
        w: Float,
        h: Float,
        wm: WatermarkConfig,
        dateTimeText: String,
        fonts: StampFonts
    ) {
        val unit = min(w, h)
        val margin = unit * 0.042f

        val nameLine = buildString {
            if (wm.showName && wm.photographerName.isNotBlank()) append(wm.photographerName.trim())
            if (wm.customNote.isNotBlank()) {
                if (isNotEmpty()) append(" • ")
                append(wm.customNote.trim())
            }
        }
        val locationLine = buildString {
            if (wm.showLocation && wm.locationText.isNotBlank()) append(wm.locationText.trim())
            if (wm.showCoordinates && wm.coordinatesText.isNotBlank()) {
                if (isNotEmpty()) append("  |  ")
                append(wm.coordinatesText.trim())
            }
        }
        val dateLine = if (wm.showDateTime) dateTimeText else ""
        if (nameLine.isEmpty() && locationLine.isEmpty() && dateLine.isEmpty()) return

        when (wm.template) {
            WatermarkTemplate.CLASSIC_MINIMAL -> {
                drawClassicMinimal(canvas, w, h, unit, margin, wm, dateLine, nameLine, locationLine, fonts)
            }
            WatermarkTemplate.GPS_FIELD_LOG -> {
                drawGpsFieldLog(canvas, w, h, unit, margin, wm, dateLine, nameLine, locationLine, fonts)
            }
            WatermarkTemplate.TACTICAL_GRID -> {
                drawTacticalGrid(canvas, w, h, unit, margin, wm, dateLine, nameLine, locationLine, fonts)
            }
            WatermarkTemplate.EDITORIAL_MAG -> {
                drawEditorialMag(canvas, w, h, unit, margin, wm, dateLine, nameLine, locationLine, fonts)
            }
            WatermarkTemplate.RETRO_DATE -> {
                drawRetroDate(canvas, w, h, unit, margin, wm, dateLine, nameLine, locationLine, fonts)
            }
            WatermarkTemplate.GLASS_BADGE -> {
                drawGlassBadge(canvas, w, h, unit, margin, wm, dateLine, nameLine, locationLine, fonts)
            }
            else -> Unit
        }
    }

    private fun drawClassicMinimal(
        canvas: Canvas,
        w: Float,
        h: Float,
        unit: Float,
        margin: Float,
        wm: WatermarkConfig,
        dateLine: String,
        nameLine: String,
        locationLine: String,
        fonts: StampFonts
    ) {
        val dtScale = wm.dateTimeScale.coerceIn(0.7f, 1.8f)
        val fScale = wm.fontScale.coerceIn(0.7f, 1.8f)
        val position = wm.position
        val isRight = !wm.useCustomPosition && (position == StampPosition.BOTTOM_RIGHT || position == StampPosition.TOP_RIGHT)
        val isTop = !wm.useCustomPosition && (position == StampPosition.TOP_LEFT || position == StampPosition.TOP_RIGHT)
        val align = if (isRight) Paint.Align.RIGHT else Paint.Align.LEFT
        val anchorX = if (wm.useCustomPosition) {
            (w * wm.offsetXFraction).coerceIn(margin, w - margin)
        } else if (isRight) {
            w - margin
        } else {
            margin
        }

        val datePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(fonts.resolve(wm.fontStyle, fonts.mono), Typeface.BOLD)
            textSize = unit * 0.036f * dtScale
            color = resolveDateColor(wm, Color.parseColor("#FBBF24"))
            textAlign = align
            setShadowLayer(unit * 0.008f, 0f, unit * 0.003f, Color.argb(190, 0, 0, 0))
        }
        val namePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(fonts.resolve(wm.fontStyle, fonts.sans), Typeface.BOLD)
            textSize = unit * 0.032f * fScale
            color = resolveTextColor(wm, Color.WHITE)
            textAlign = align
            setShadowLayer(unit * 0.008f, 0f, unit * 0.003f, Color.argb(190, 0, 0, 0))
        }
        val locPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = fonts.resolve(wm.fontStyle, fonts.sans)
            textSize = unit * 0.026f * fScale
            color = resolveSubTextColor(wm, Color.parseColor("#E5E7EB"))
            textAlign = align
            setShadowLayer(unit * 0.008f, 0f, unit * 0.003f, Color.argb(190, 0, 0, 0))
        }

        val lines = mutableListOf<Pair<String, Paint>>()
        if (dateLine.isNotEmpty()) lines += dateLine to datePaint
        if (nameLine.isNotEmpty()) lines += nameLine to namePaint
        if (locationLine.isNotEmpty()) lines += "⌖ $locationLine" to locPaint

        val lineGap = unit * 0.012f * maxOf(dtScale, fScale).coerceAtMost(1.35f)
        val totalHeight = lines.sumOf { (it.second.textSize + lineGap).toDouble() }.toFloat()
        val maxTextW = (w - margin * 2f).coerceAtLeast(100f)

        // Subtle local gradient scrim behind stamp for crisp readability on bright skies
        if (!wm.useCustomPosition) {
            val scrimH = totalHeight + margin * 2.1f
            val scrimPaint = Paint()
            if (isTop) {
                scrimPaint.shader = LinearGradient(0f, 0f, 0f, scrimH, Color.argb(135, 0, 0, 0), Color.TRANSPARENT, Shader.TileMode.CLAMP)
                canvas.drawRect(0f, 0f, w, scrimH, scrimPaint)
            } else {
                scrimPaint.shader = LinearGradient(0f, h - scrimH, 0f, h, Color.TRANSPARENT, Color.argb(145, 0, 0, 0), Shader.TileMode.CLAMP)
                canvas.drawRect(0f, h - scrimH, w, h, scrimPaint)
            }
        }

        var y = if (wm.useCustomPosition) {
            (h * wm.offsetYFraction + lines.first().second.textSize).coerceIn(
                margin + lines.first().second.textSize,
                (h - totalHeight).coerceAtLeast(margin + lines.first().second.textSize)
            )
        } else if (isTop) {
            margin + lines.first().second.textSize
        } else {
            h - margin - totalHeight + lines.first().second.textSize
        }
        lines.forEach { (text, paint) ->
            canvas.drawText(ellipsize(text, paint, maxTextW), anchorX, y, paint)
            y += paint.textSize + lineGap
        }
    }

    private fun drawGpsFieldLog(
        canvas: Canvas,
        w: Float,
        h: Float,
        unit: Float,
        margin: Float,
        wm: WatermarkConfig,
        dateLine: String,
        nameLine: String,
        locationLine: String,
        fonts: StampFonts
    ) {
        val dtScale = wm.dateTimeScale.coerceIn(0.7f, 1.8f)
        val fScale = wm.fontScale.coerceIn(0.7f, 1.8f)
        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(fonts.resolve(wm.fontStyle, fonts.mono), Typeface.BOLD)
            textSize = unit * 0.022f * fScale
            color = Color.parseColor("#10B981")
        }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(fonts.resolve(wm.fontStyle, fonts.sans), Typeface.BOLD)
            textSize = unit * 0.030f * fScale
            color = resolveTextColor(wm, Color.WHITE)
        }
        val datePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = fonts.resolve(wm.fontStyle, fonts.mono)
            textSize = unit * 0.024f * dtScale
            color = resolveDateColor(wm, Color.parseColor("#D1D5DB"))
        }
        val locPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = fonts.resolve(wm.fontStyle, fonts.mono)
            textSize = unit * 0.024f * fScale
            color = resolveSubTextColor(wm, Color.parseColor("#D1D5DB"))
        }

        val rows = mutableListOf<Pair<String, Paint>>()
        rows += "● GPS FIELD STAMP" to headerPaint
        if (nameLine.isNotEmpty()) rows += nameLine to titlePaint
        if (dateLine.isNotEmpty()) rows += dateLine to datePaint
        if (locationLine.isNotEmpty()) rows += locationLine to locPaint

        val padX = unit * 0.032f
        val padY = unit * 0.026f
        val gap = unit * 0.012f
        val maxTextW = rows.maxOf { (txt, p) -> p.measureText(txt) }.coerceAtMost(w - margin * 2 - padX * 2)
        val boxW = maxTextW + padX * 2 + unit * 0.016f
        val boxH = padY * 2 + rows.sumOf { (it.second.textSize + gap).toDouble() }.toFloat() - gap

        val left = if (wm.useCustomPosition) {
            (w * wm.offsetXFraction).coerceIn(margin, (w - margin - boxW).coerceAtLeast(margin))
        } else when (wm.position) {
            StampPosition.BOTTOM_RIGHT, StampPosition.TOP_RIGHT -> w - margin - boxW
            else -> margin
        }
        val top = if (wm.useCustomPosition) {
            (h * wm.offsetYFraction).coerceIn(margin, (h - margin - boxH).coerceAtLeast(margin))
        } else when (wm.position) {
            StampPosition.TOP_LEFT, StampPosition.TOP_RIGHT -> margin
            else -> h - margin - boxH
        }
        val rect = RectF(left, top, left + boxW, top + boxH)
        val radius = unit * 0.024f

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(182, 13, 16, 22)
        }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = (unit * 0.0025f).coerceAtLeast(2f)
            color = Color.argb(115, 255, 255, 255)
        }
        val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#10B981")
        }

        canvas.drawRoundRect(rect, radius, radius, bgPaint)
        canvas.drawRoundRect(rect, radius, radius, borderPaint)
        canvas.drawRoundRect(
            RectF(left + unit * 0.014f, top + padY, left + unit * 0.022f, top + boxH - padY),
            4f, 4f, accentPaint
        )

        var y = top + padY
        val textX = left + padX + unit * 0.012f
        rows.forEach { (txt, paint) ->
            y += paint.textSize
            canvas.drawText(ellipsize(txt, paint, maxTextW), textX, y, paint)
            y += gap
        }
    }

    private fun drawTacticalGrid(
        canvas: Canvas,
        w: Float,
        h: Float,
        unit: Float,
        margin: Float,
        wm: WatermarkConfig,
        dateLine: String,
        nameLine: String,
        locationLine: String,
        fonts: StampFonts
    ) {
        val dtScale = wm.dateTimeScale.coerceIn(0.7f, 1.8f)
        val fScale = wm.fontScale.coerceIn(0.7f, 1.8f)
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(fonts.resolve(wm.fontStyle, fonts.mono), Typeface.BOLD)
            textSize = unit * 0.024f * fScale
            color = Color.parseColor("#F59E0B")
        }
        val datePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = fonts.resolve(wm.fontStyle, fonts.mono)
            textSize = unit * 0.025f * dtScale
            color = resolveDateColor(wm, Color.WHITE)
        }
        val dataPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = fonts.resolve(wm.fontStyle, fonts.mono)
            textSize = unit * 0.025f * fScale
            color = resolveTextColor(wm, Color.WHITE)
        }
        val locPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = fonts.resolve(wm.fontStyle, fonts.mono)
            textSize = unit * 0.025f * fScale
            color = resolveSubTextColor(wm, Color.WHITE)
        }

        val lines = mutableListOf<Pair<String, Paint>>()
        lines += "[ REC // CAPLENSA HUD ]" to labelPaint
        if (dateLine.isNotEmpty()) lines += "TIME : $dateLine" to datePaint
        if (nameLine.isNotEmpty()) lines += "USER : $nameLine" to dataPaint
        if (locationLine.isNotEmpty()) lines += "LOC  : $locationLine" to locPaint

        val pad = unit * 0.028f
        val gap = unit * 0.011f
        val maxW = lines.maxOf { (t, p) -> p.measureText(t) }.coerceAtMost(w - margin * 2 - pad * 2)
        val boxW = maxW + pad * 2
        val boxH = pad * 2 + lines.sumOf { (it.second.textSize + gap).toDouble() }.toFloat() - gap

        val left = if (wm.useCustomPosition) {
            (w * wm.offsetXFraction).coerceIn(margin, (w - margin - boxW).coerceAtLeast(margin))
        } else if (wm.position == StampPosition.BOTTOM_RIGHT || wm.position == StampPosition.TOP_RIGHT) {
            w - margin - boxW
        } else {
            margin
        }
        val top = if (wm.useCustomPosition) {
            (h * wm.offsetYFraction).coerceIn(margin, (h - margin - boxH).coerceAtLeast(margin))
        } else if (wm.position == StampPosition.TOP_LEFT || wm.position == StampPosition.TOP_RIGHT) {
            margin
        } else {
            h - margin - boxH
        }
        val rect = RectF(left, top, left + boxW, top + boxH)

        canvas.drawRect(rect, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(150, 10, 12, 16) })

        val bracketPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F59E0B")
            strokeWidth = (unit * 0.004f).coerceAtLeast(3f)
            style = Paint.Style.STROKE
        }
        val cornerLen = unit * 0.025f
        // 4 tactical corner brackets
        canvas.drawLine(rect.left, rect.top, rect.left + cornerLen, rect.top, bracketPaint)
        canvas.drawLine(rect.left, rect.top, rect.left, rect.top + cornerLen, bracketPaint)
        canvas.drawLine(rect.right, rect.top, rect.right - cornerLen, rect.top, bracketPaint)
        canvas.drawLine(rect.right, rect.top, rect.right, rect.top + cornerLen, bracketPaint)
        canvas.drawLine(rect.left, rect.bottom, rect.left + cornerLen, rect.bottom, bracketPaint)
        canvas.drawLine(rect.left, rect.bottom, rect.left, rect.bottom - cornerLen, bracketPaint)
        canvas.drawLine(rect.right, rect.bottom, rect.right - cornerLen, rect.bottom, bracketPaint)
        canvas.drawLine(rect.right, rect.bottom, rect.right, rect.bottom - cornerLen, bracketPaint)

        var y = top + pad
        lines.forEach { (txt, paint) ->
            y += paint.textSize
            canvas.drawText(ellipsize(txt, paint, maxW), left + pad, y, paint)
            y += gap
        }
    }

    private fun drawEditorialMag(
        canvas: Canvas,
        w: Float,
        h: Float,
        unit: Float,
        margin: Float,
        wm: WatermarkConfig,
        dateLine: String,
        nameLine: String,
        locationLine: String,
        fonts: StampFonts
    ) {
        val dtScale = wm.dateTimeScale.coerceIn(0.7f, 1.8f)
        val fScale = wm.fontScale.coerceIn(0.7f, 1.8f)
        val isRight = !wm.useCustomPosition && (wm.position == StampPosition.BOTTOM_RIGHT || wm.position == StampPosition.TOP_RIGHT)
        val isTop = !wm.useCustomPosition && (wm.position == StampPosition.TOP_LEFT || wm.position == StampPosition.TOP_RIGHT)
        val align = if (isRight) Paint.Align.RIGHT else Paint.Align.LEFT
        val anchorX = if (wm.useCustomPosition) (w * wm.offsetXFraction).coerceIn(margin, w - margin) else if (isRight) w - margin else margin
        val maxTextW = (w - margin * 2f).coerceAtLeast(100f)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(fonts.resolve(wm.fontStyle, fonts.serif), Typeface.BOLD)
            textSize = unit * 0.046f * fScale
            color = resolveTextColor(wm, Color.WHITE)
            textAlign = align
            setShadowLayer(unit * 0.01f, 0f, unit * 0.004f, Color.argb(180, 0, 0, 0))
        }
        val datePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(fonts.resolve(wm.fontStyle, fonts.sans), Typeface.BOLD)
            textSize = unit * 0.024f * dtScale
            letterSpacing = 0.12f
            color = resolveDateColor(wm, Color.parseColor("#F3F4F6"))
            textAlign = align
            setShadowLayer(unit * 0.008f, 0f, unit * 0.003f, Color.argb(180, 0, 0, 0))
        }
        val locPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = fonts.resolve(wm.fontStyle, fonts.sans)
            textSize = unit * 0.022f * fScale
            letterSpacing = 0.14f
            color = resolveSubTextColor(wm, Color.parseColor("#E5E7EB"))
            textAlign = align
            setShadowLayer(unit * 0.008f, 0f, unit * 0.003f, Color.argb(180, 0, 0, 0))
        }

        val title = nameLine.ifEmpty { "CapLensa Edition" }
        val dateUpper = dateLine.uppercase(Locale.getDefault())
        val locUpper = locationLine.uppercase(Locale.getDefault())

        val gap = unit * 0.012f
        val blockH = titlePaint.textSize + unit * 0.026f +
            (if (dateUpper.isNotEmpty()) datePaint.textSize + gap else 0f) +
            (if (locUpper.isNotEmpty()) locPaint.textSize + gap else 0f)

        val startY = if (wm.useCustomPosition) {
            (h * wm.offsetYFraction + titlePaint.textSize).coerceIn(
                margin + titlePaint.textSize,
                (h - blockH).coerceAtLeast(margin + titlePaint.textSize)
            )
        } else if (isTop) {
            margin + titlePaint.textSize
        } else {
            h - margin - blockH + titlePaint.textSize
        }

        canvas.drawText(ellipsize(title, titlePaint, maxTextW), anchorX, startY, titlePaint)

        val lineY = startY + unit * 0.014f
        val ruleWidth = unit * 0.14f
        val rulePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F59E0B")
            strokeWidth = (unit * 0.003f).coerceAtLeast(2.5f)
        }
        if (isRight) {
            canvas.drawLine(anchorX - ruleWidth, lineY, anchorX, lineY, rulePaint)
        } else {
            canvas.drawLine(anchorX, lineY, anchorX + ruleWidth, lineY, rulePaint)
        }

        var cursorY = lineY
        if (dateUpper.isNotEmpty()) {
            cursorY += datePaint.textSize + gap
            canvas.drawText(ellipsize(dateUpper, datePaint, maxTextW), anchorX, cursorY, datePaint)
        }
        if (locUpper.isNotEmpty()) {
            cursorY += locPaint.textSize + gap
            canvas.drawText(ellipsize(locUpper, locPaint, maxTextW), anchorX, cursorY, locPaint)
        }
    }

    private fun drawRetroDate(
        canvas: Canvas,
        w: Float,
        h: Float,
        unit: Float,
        margin: Float,
        wm: WatermarkConfig,
        dateLine: String,
        nameLine: String,
        locationLine: String,
        fonts: StampFonts
    ) {
        val dtScale = wm.dateTimeScale.coerceIn(0.7f, 1.8f)
        val fScale = wm.fontScale.coerceIn(0.7f, 1.8f)
        val isRight = !wm.useCustomPosition && (wm.position == StampPosition.BOTTOM_RIGHT || wm.position == StampPosition.TOP_RIGHT)
        val isTop = !wm.useCustomPosition && (wm.position == StampPosition.TOP_LEFT || wm.position == StampPosition.TOP_RIGHT)
        val align = if (isRight) Paint.Align.RIGHT else Paint.Align.LEFT
        val anchorX = if (wm.useCustomPosition) (w * wm.offsetXFraction).coerceIn(margin, w - margin) else if (isRight) w - margin else margin
        val maxTextW = (w - margin * 2f).coerceAtLeast(100f)

        val dateColorInt = resolveDateColor(wm, Color.parseColor("#FF6B1A"))
        val glowColor = Color.argb(215, Color.red(dateColorInt), Color.green(dateColorInt), Color.blue(dateColorInt))

        val quartzPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(fonts.resolve(wm.fontStyle, fonts.mono), Typeface.BOLD)
            textSize = unit * 0.044f * dtScale
            letterSpacing = 0.08f
            color = dateColorInt
            textAlign = align
            setShadowLayer(unit * 0.018f, 0f, 0f, glowColor)
        }
        val subQuartzPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = fonts.resolve(wm.fontStyle, fonts.mono)
            textSize = unit * 0.023f * fScale
            letterSpacing = 0.06f
            color = resolveTextColor(wm, Color.parseColor("#FFAD66"))
            textAlign = align
            setShadowLayer(unit * 0.012f, 0f, 0f, glowColor)
        }

        val subLine = listOf(nameLine, locationLine).filter { it.isNotBlank() }.joinToString(" • ")
        val totalH = quartzPaint.textSize + if (subLine.isNotEmpty()) subQuartzPaint.textSize + unit * 0.012f else 0f
        var y = if (wm.useCustomPosition) {
            (h * wm.offsetYFraction + quartzPaint.textSize).coerceIn(
                margin + quartzPaint.textSize,
                (h - totalH).coerceAtLeast(margin + quartzPaint.textSize)
            )
        } else if (isTop) {
            margin + quartzPaint.textSize
        } else {
            h - margin - totalH + quartzPaint.textSize
        }

        if (dateLine.isNotEmpty()) {
            canvas.drawText(ellipsize(dateLine, quartzPaint, maxTextW), anchorX, y, quartzPaint)
            y += subQuartzPaint.textSize + unit * 0.012f
        }
        if (subLine.isNotEmpty()) {
            canvas.drawText(ellipsize(subLine, subQuartzPaint, maxTextW), anchorX, y, subQuartzPaint)
        }
    }

    private fun drawGlassBadge(
        canvas: Canvas,
        w: Float,
        h: Float,
        unit: Float,
        margin: Float,
        wm: WatermarkConfig,
        dateLine: String,
        nameLine: String,
        locationLine: String,
        fonts: StampFonts
    ) {
        val dtScale = wm.dateTimeScale.coerceIn(0.7f, 1.8f)
        val fScale = wm.fontScale.coerceIn(0.7f, 1.8f)
        val primaryPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(fonts.resolve(wm.fontStyle, fonts.sans), Typeface.BOLD)
            textSize = unit * 0.029f * fScale
            color = resolveTextColor(wm, Color.WHITE)
        }
        val datePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = fonts.resolve(wm.fontStyle, fonts.mono)
            textSize = unit * 0.023f * dtScale
            color = resolveDateColor(wm, Color.parseColor("#FCD34D"))
        }
        val locPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = fonts.resolve(wm.fontStyle, fonts.sans)
            textSize = unit * 0.021f * fScale
            color = resolveSubTextColor(wm, Color.parseColor("#E5E7EB"))
        }

        val rows = mutableListOf<Pair<String, Paint>>()
        if (nameLine.isNotEmpty()) rows += nameLine to primaryPaint
        if (dateLine.isNotEmpty()) rows += dateLine to datePaint
        if (locationLine.isNotEmpty()) rows += locationLine to locPaint
        if (rows.isEmpty()) return

        val padX = unit * 0.036f
        val padY = unit * 0.022f
        val gap = unit * 0.01f
        val maxTextW = rows.maxOf { (t, p) -> p.measureText(t) }
            .coerceAtMost(w - margin * 2 - padX * 2)
        val pillW = maxTextW + padX * 2
        val pillH = padY * 2 + rows.sumOf { (it.second.textSize + gap).toDouble() }.toFloat() - gap

        val left = if (wm.useCustomPosition) {
            (w * wm.offsetXFraction).coerceIn(margin, (w - margin - pillW).coerceAtLeast(margin))
        } else if (wm.position == StampPosition.BOTTOM_RIGHT || wm.position == StampPosition.TOP_RIGHT) {
            w - margin - pillW
        } else {
            margin
        }
        val top = if (wm.useCustomPosition) {
            (h * wm.offsetYFraction).coerceIn(margin, (h - margin - pillH).coerceAtLeast(margin))
        } else if (wm.position == StampPosition.TOP_LEFT || wm.position == StampPosition.TOP_RIGHT) {
            margin
        } else {
            h - margin - pillH
        }
        val rect = RectF(left, top, left + pillW, top + pillH)
        val cornerRadius = (pillH * 0.38f).coerceAtMost(unit * 0.06f)

        canvas.drawRoundRect(rect, cornerRadius, cornerRadius, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(168, 18, 20, 26)
        })
        canvas.drawRoundRect(rect, cornerRadius, cornerRadius, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = (unit * 0.0025f).coerceAtLeast(2f)
            color = Color.argb(140, 245, 158, 11)
        })

        var y = top + padY
        rows.forEach { (txt, paint) ->
            y += paint.textSize
            canvas.drawText(ellipsize(txt, paint, maxTextW), left + padX, y, paint)
            y += gap
        }
    }

    private fun drawCameraFrameFooter(
        canvas: Canvas,
        photoW: Float,
        photoH: Float,
        barHeight: Float,
        baseUnit: Float,
        wm: WatermarkConfig,
        dateTimeText: String,
        fonts: StampFonts
    ) {
        val dtScale = wm.dateTimeScale.coerceIn(0.7f, 1.8f)
        val fScale = wm.fontScale.coerceIn(0.7f, 1.8f)
        val padX = photoW * 0.048f
        val centerY = photoH + barHeight * 0.5f
        val baseBar = baseUnit * 0.145f

        val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(fonts.resolve(wm.fontStyle, fonts.sans), Typeface.BOLD)
            textSize = baseBar * 0.27f * fScale
            color = resolveTextColor(wm, Color.parseColor("#111318"))
        }
        val subBrandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = fonts.resolve(wm.fontStyle, fonts.sans)
            textSize = baseBar * 0.17f * fScale
            color = resolveSubTextColor(wm, Color.parseColor("#6B7280"))
        }
        val rightTopPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(fonts.resolve(wm.fontStyle, fonts.mono), Typeface.BOLD)
            textSize = baseBar * 0.19f * dtScale
            color = resolveDateColor(wm, Color.parseColor("#111318"))
            textAlign = Paint.Align.RIGHT
        }
        val rightBottomPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = fonts.resolve(wm.fontStyle, fonts.sans)
            textSize = baseBar * 0.17f * fScale
            color = resolveSubTextColor(wm, Color.parseColor("#4B5563"))
            textAlign = Paint.Align.RIGHT
        }

        // Amber emblem dot on left
        val dotRadius = baseBar * 0.13f
        canvas.drawCircle(padX + dotRadius, centerY, dotRadius, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F59E0B")
        })
        canvas.drawCircle(padX + dotRadius, centerY, dotRadius * 0.42f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#111318")
        })

        val leftTextX = padX + dotRadius * 2f + baseBar * 0.14f
        val leftMaxW = photoW * 0.44f
        val rightMaxW = photoW * 0.46f
        val title = if (wm.showName && wm.photographerName.isNotBlank()) wm.photographerName else "CapLensa"
        val note = wm.customNote.ifBlank { "SHOT ON CAPLENSA PRO" }
        canvas.drawText(ellipsize(title, brandPaint, leftMaxW), leftTextX, centerY - barHeight * 0.05f, brandPaint)
        canvas.drawText(ellipsize(note, subBrandPaint, leftMaxW), leftTextX, centerY + barHeight * 0.24f, subBrandPaint)

        // Right side: date/time and location
        val dateText = if (wm.showDateTime) dateTimeText else ""
        val locText = buildString {
            if (wm.showLocation && wm.locationText.isNotBlank()) append(wm.locationText)
            if (wm.showCoordinates && wm.coordinatesText.isNotBlank()) {
                if (isNotEmpty()) append(" • ")
                append(wm.coordinatesText)
            }
        }
        if (dateText.isNotEmpty()) {
            canvas.drawText(ellipsize(dateText, rightTopPaint, rightMaxW), photoW - padX, centerY - barHeight * 0.05f, rightTopPaint)
        }
        if (locText.isNotEmpty()) {
            canvas.drawText(ellipsize(locText, rightBottomPaint, rightMaxW), photoW - padX, centerY + barHeight * 0.24f, rightBottomPaint)
        }
    }

    private fun drawPolaroidFooter(
        canvas: Canvas,
        outW: Float,
        photoBottomY: Float,
        bottomPad: Float,
        sidePad: Float,
        baseUnit: Float,
        wm: WatermarkConfig,
        dateTimeText: String,
        fonts: StampFonts
    ) {
        val dtScale = wm.dateTimeScale.coerceIn(0.7f, 1.8f)
        val fScale = wm.fontScale.coerceIn(0.7f, 1.8f)
        val baseBottom = baseUnit * 0.19f

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(fonts.resolve(wm.fontStyle, fonts.serif), Typeface.BOLD)
            textSize = baseBottom * 0.24f * fScale
            color = resolveTextColor(wm, Color.parseColor("#1F2329"))
            textAlign = Paint.Align.CENTER
        }
        val datePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = fonts.resolve(wm.fontStyle, fonts.mono)
            textSize = baseBottom * 0.135f * dtScale
            color = resolveDateColor(wm, Color.parseColor("#6B7280"))
            textAlign = Paint.Align.CENTER
        }
        val locPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = fonts.resolve(wm.fontStyle, fonts.sans)
            textSize = baseBottom * 0.125f * fScale
            color = resolveSubTextColor(wm, Color.parseColor("#6B7280"))
            textAlign = Paint.Align.CENTER
        }

        val title = buildString {
            if (wm.showName && wm.photographerName.isNotBlank()) append(wm.photographerName)
            if (wm.customNote.isNotBlank()) {
                if (isNotEmpty()) append(" — ")
                append(wm.customNote)
            }
        }.ifEmpty { "Kenangan CapLensa" }

        val datePart = if (wm.showDateTime && dateTimeText.isNotBlank()) dateTimeText else ""
        val locPart = if (wm.showLocation && wm.locationText.isNotBlank()) wm.locationText else ""

        val maxW = outW - sidePad * 2
        val gap = baseBottom * 0.08f
        val totalTextH = titlePaint.textSize +
            (if (datePart.isNotEmpty()) datePaint.textSize + gap else 0f) +
            (if (locPart.isNotEmpty()) locPaint.textSize + gap else 0f)

        var y = photoBottomY + ((bottomPad - totalTextH) / 2f).coerceAtLeast(baseBottom * 0.14f) + titlePaint.textSize
        canvas.drawText(ellipsize(title, titlePaint, maxW), outW / 2f, y, titlePaint)
        if (datePart.isNotEmpty()) {
            y += datePaint.textSize + gap
            canvas.drawText(ellipsize(datePart, datePaint, maxW), outW / 2f, y, datePaint)
        }
        if (locPart.isNotEmpty()) {
            y += locPaint.textSize + gap
            canvas.drawText(ellipsize(locPart, locPaint, maxW), outW / 2f, y, locPaint)
        }
    }

    private fun drawLogoWatermark(
        canvas: Canvas,
        bounds: RectF,
        logoConfig: LogoWatermarkConfig,
        sans: Typeface
    ) {
        val unit = min(bounds.width(), bounds.height())
        val margin = unit * 0.042f
        val alphaInt = (logoConfig.opacity.coerceIn(0.2f, 1f) * 255f).roundToInt()
        val logoSize = unit * 0.135f * logoConfig.sizeScale.coerceIn(0.6f, 1.6f)

        val customFile = logoConfig.customLogoPath?.let { File(it) }?.takeIf { it.exists() }
        if (logoConfig.style == BuiltInLogoStyle.CUSTOM_IMAGE && customFile != null) {
            val logoBitmap = BitmapFactory.decodeFile(customFile.absolutePath)
            if (logoBitmap != null) {
                val aspect = logoBitmap.width.toFloat() / logoBitmap.height.coerceAtLeast(1).toFloat()
                val drawW = if (aspect >= 1f) logoSize else logoSize * aspect
                val drawH = if (aspect >= 1f) logoSize / aspect else logoSize
                val dst = positionLogoRect(bounds, margin, drawW, drawH, logoConfig)
                val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                    alpha = alphaInt
                }
                canvas.drawBitmap(logoBitmap, null, dst, paint)
                logoBitmap.recycle()
                return
            }
        }

        // Crisp procedural built-in logo emblems
        val dst = positionLogoRect(bounds, margin, logoSize, logoSize, logoConfig)
        val cx = dst.centerX()
        val cy = dst.centerY()
        val r = logoSize * 0.45f

        when (logoConfig.style) {
            BuiltInLogoStyle.MONOGRAM_BADGE -> {
                val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb((alphaInt * 0.78f).roundToInt(), 15, 17, 21)
                }
                val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = logoSize * 0.055f
                    color = Color.argb(alphaInt, 245, 158, 11)
                }
                canvas.drawCircle(cx, cy, r, bg)
                canvas.drawCircle(cx, cy, r, ring)

                val initials = logoConfig.brandText
                    .trim()
                    .split(" ")
                    .filter { it.isNotBlank() }
                    .take(2)
                    .joinToString("") { it.first().uppercase() }
                    .ifEmpty { "CL" }

                val txtPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    typeface = Typeface.create(sans, Typeface.BOLD)
                    textSize = logoSize * 0.34f
                    color = Color.argb(alphaInt, 255, 255, 255)
                    textAlign = Paint.Align.CENTER
                }
                val textBounds = Rect()
                txtPaint.getTextBounds(initials, 0, initials.length, textBounds)
                canvas.drawText(initials, cx, cy - textBounds.exactCenterY(), txtPaint)
            }

            BuiltInLogoStyle.STAMP_SEAL -> {
                val outer = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = logoSize * 0.045f
                    color = Color.argb(alphaInt, 255, 255, 255)
                }
                val inner = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = logoSize * 0.02f
                    color = Color.argb(alphaInt, 245, 158, 11)
                }
                canvas.drawCircle(cx, cy, r, outer)
                canvas.drawCircle(cx, cy, r * 0.80f, inner)
                val label = logoConfig.brandText.trim().take(8).uppercase(Locale.getDefault()).ifEmpty { "CAPLENSA" }
                val txtPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    typeface = Typeface.create(sans, Typeface.BOLD)
                    textSize = logoSize * 0.145f
                    letterSpacing = 0.08f
                    color = Color.argb(alphaInt, 255, 255, 255)
                    textAlign = Paint.Align.CENTER
                }
                val tb = Rect()
                txtPaint.getTextBounds(label, 0, label.length, tb)
                canvas.drawText(label, cx, cy - tb.exactCenterY(), txtPaint)
            }

            else -> {
                // APERTURE_RING default built-in emblem
                val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb((alphaInt * 0.72f).roundToInt(), 15, 17, 21)
                }
                val outerRing = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = logoSize * 0.055f
                    color = Color.argb(alphaInt, 255, 255, 255)
                }
                val innerRing = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = logoSize * 0.045f
                    color = Color.argb(alphaInt, 245, 158, 11)
                }
                val centerDot = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(alphaInt, 245, 158, 11)
                }
                canvas.drawCircle(cx, cy, r, bg)
                canvas.drawCircle(cx, cy, r, outerRing)
                canvas.drawCircle(cx, cy, r * 0.56f, innerRing)
                canvas.drawCircle(cx, cy, r * 0.18f, centerDot)
            }
        }
    }

    private fun positionLogoRect(
        bounds: RectF,
        margin: Float,
        w: Float,
        h: Float,
        logoConfig: LogoWatermarkConfig
    ): RectF {
        if (logoConfig.useCustomPosition) {
            val left = (bounds.left + bounds.width() * logoConfig.offsetXFraction)
                .coerceIn(bounds.left + margin, (bounds.right - margin - w).coerceAtLeast(bounds.left + margin))
            val top = (bounds.top + bounds.height() * logoConfig.offsetYFraction)
                .coerceIn(bounds.top + margin, (bounds.bottom - margin - h).coerceAtLeast(bounds.top + margin))
            return RectF(left, top, left + w, top + h)
        }
        val left = when (logoConfig.position) {
            StampPosition.TOP_LEFT, StampPosition.BOTTOM_LEFT -> bounds.left + margin
            StampPosition.TOP_RIGHT, StampPosition.BOTTOM_RIGHT -> bounds.right - margin - w
        }
        val top = when (logoConfig.position) {
            StampPosition.TOP_LEFT, StampPosition.TOP_RIGHT -> bounds.top + margin
            StampPosition.BOTTOM_LEFT, StampPosition.BOTTOM_RIGHT -> bounds.bottom - margin - h
        }
        return RectF(left, top, left + w, top + h)
    }

    private fun ellipsize(text: String, paint: Paint, maxWidth: Float): String {
        if (paint.measureText(text) <= maxWidth) return text
        var end = text.length
        while (end > 1 && paint.measureText(text.substring(0, end) + "…") > maxWidth) {
            end--
        }
        return text.substring(0, end) + "…"
    }
}
