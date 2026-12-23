package com.example.camera

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorMatrixColorFilter
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.graphics.Paint
import android.media.MediaCodecList
import android.media.MediaFormat
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.annotation.RequiresApi
import androidx.heifwriter.HeifWriter
import com.example.model.PhotoEditParams
import com.example.model.PhotoFormatOption
import com.example.model.VideoQualityOption
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

data class PhotoSaveResult(
    val uri: Uri?,
    val savedAsHeif: Boolean = false,
    val fellBackToJpeg: Boolean = false
)

object MediaEncodingHelper {

    fun cleanupStaleTempFiles(context: Context) {
        runCatching {
            val cutoffMs = System.currentTimeMillis() - 5 * 60 * 1000L
            context.cacheDir?.listFiles { file ->
                file.isFile &&
                    (file.name.endsWith(".heic", ignoreCase = true) ||
                        file.name.endsWith(".tmp", ignoreCase = true)) &&
                    file.lastModified() < cutoffMs
            }?.forEach { stale ->
                runCatching { stale.delete() }
            }
        }
    }

    fun isHeifEncodingSupported(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return false
        return runCatching {
            val codecList = MediaCodecList(MediaCodecList.REGULAR_CODECS)
            codecList.codecInfos.any { info ->
                info.isEncoder && info.supportedTypes.any { mime ->
                    mime.equals(MediaFormat.MIMETYPE_IMAGE_ANDROID_HEIC, ignoreCase = true) ||
                        mime.equals(MediaFormat.MIMETYPE_VIDEO_HEVC, ignoreCase = true)
                }
            }
        }.getOrDefault(false)
    }

    fun isHevcVideoSupported(): Boolean {
        return runCatching {
            val codecList = MediaCodecList(MediaCodecList.REGULAR_CODECS)
            codecList.codecInfos.any { info ->
                info.isEncoder && info.supportedTypes.any { mime ->
                    mime.equals(MediaFormat.MIMETYPE_VIDEO_HEVC, ignoreCase = true)
                }
            }
        }.getOrDefault(false)
    }

    /**
     * Target high-efficiency bitrate for HEVC / H.265 mode (~45-50% smaller files than standard H.264
     * at 1080p and 4K while preserving crisp detail).
     */
    fun hevcTargetBitrateBps(quality: VideoQualityOption): Int = when (quality) {
        VideoQualityOption.HD -> 2_800_000    // 2.8 Mbps for 720p
        VideoQualityOption.FHD -> 5_500_000   // 5.5 Mbps for 1080p
        VideoQualityOption.UHD -> 14_000_000  // 14 Mbps for 4K UHD
    }

    /**
     * Saves a Bitmap to Pictures/CapLensa using the selected format (HEIF / HEIC or JPEG).
     * Automatically falls back to JPEG if HEIF hardware/OS encoding is unavailable so a capture never fails.
     */
    fun saveBitmapToGallery(
        context: Context,
        bitmap: Bitmap,
        format: PhotoFormatOption,
        filePrefix: String = "CapLensa"
    ): PhotoSaveResult {
        if (format == PhotoFormatOption.HEIF && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val heifUri = saveAsHeif(context, bitmap, filePrefix)
            if (heifUri != null) {
                return PhotoSaveResult(uri = heifUri, savedAsHeif = true, fellBackToJpeg = false)
            }
            val fallbackUri = saveAsJpeg(context, bitmap, filePrefix)
            return PhotoSaveResult(uri = fallbackUri, savedAsHeif = false, fellBackToJpeg = fallbackUri != null)
        }
        val jpegUri = saveAsJpeg(context, bitmap, filePrefix)
        return PhotoSaveResult(uri = jpegUri, savedAsHeif = false, fellBackToJpeg = false)
    }

    @RequiresApi(Build.VERSION_CODES.P)
    private fun saveAsHeif(
        context: Context,
        sourceBitmap: Bitmap,
        filePrefix: String
    ): Uri? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return null
        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss_SSS", Locale.US).format(Date())
        val tempFile = File(context.cacheDir, "${filePrefix}_${timestamp}.heic")

        // Ensure even dimensions for YUV420 HEIC/HEVC hardware encoder compatibility
        val evenW = (sourceBitmap.width and 1.inv()).coerceAtLeast(2)
        val evenH = (sourceBitmap.height and 1.inv()).coerceAtLeast(2)
        val encodeBitmap = if (evenW != sourceBitmap.width || evenH != sourceBitmap.height) {
            Bitmap.createBitmap(sourceBitmap, 0, 0, evenW, evenH)
        } else {
            sourceBitmap
        }

        val encodedOk = try {
            val writer = HeifWriter.Builder(
                tempFile.absolutePath,
                encodeBitmap.width,
                encodeBitmap.height,
                HeifWriter.INPUT_MODE_BITMAP
            )
                .setQuality(90)
                .setMaxImages(1)
                .build()
            try {
                writer.start()
                writer.addBitmap(encodeBitmap)
                writer.stop(6000L)
            } finally {
                runCatching { writer.close() }
            }
            tempFile.exists() && tempFile.length() > 0L
        } catch (_: Throwable) {
            false
        } finally {
            if (encodeBitmap !== sourceBitmap) {
                encodeBitmap.recycle()
            }
        }

        if (!encodedOk) {
            runCatching { tempFile.delete() }
            return null
        }

        val fileName = "${filePrefix}_${timestamp}.heic"
        val resolver = context.contentResolver
        val contentValues = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
            put(MediaStore.Images.Media.MIME_TYPE, "image/heif")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/CapLensa")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
        }

        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
        if (uri == null) {
            runCatching { tempFile.delete() }
            return null
        }

        return try {
            resolver.openOutputStream(uri)?.use { out ->
                tempFile.inputStream().use { input ->
                    input.copyTo(out)
                }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val doneValues = ContentValues().apply {
                    put(MediaStore.Images.Media.IS_PENDING, 0)
                }
                resolver.update(uri, doneValues, null, null)
            }
            uri
        } catch (_: Throwable) {
            runCatching { resolver.delete(uri, null, null) }
            null
        } finally {
            runCatching { tempFile.delete() }
        }
    }

    private fun saveAsJpeg(
        context: Context,
        bitmap: Bitmap,
        filePrefix: String
    ): Uri? {
        val fileName = "${filePrefix}_${SimpleDateFormat("yyyyMMdd_HHmmss_SSS", Locale.US).format(Date())}.jpg"
        val resolver = context.contentResolver
        val contentValues = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
            put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/CapLensa")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
        }

        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
            ?: return null

        return try {
            resolver.openOutputStream(uri)?.use { stream ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 93, stream)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val doneValues = ContentValues().apply {
                    put(MediaStore.Images.Media.IS_PENDING, 0)
                }
                resolver.update(uri, doneValues, null, null)
            }
            uri
        } catch (_: Throwable) {
            runCatching { resolver.delete(uri, null, null) }
            null
        }
    }

    /**
     * Decodes a Gallery photo URI, applies user edits (rotate, flip, aspect crop, color filter + sliders),
     * and saves the edited copy into Pictures/CapLensa using the active PhotoFormatOption.
     */
    suspend fun applyEditsAndSavePhoto(
        context: Context,
        sourceUri: Uri,
        edits: PhotoEditParams,
        format: PhotoFormatOption
    ): PhotoSaveResult = withContext(Dispatchers.Default) {
        val decoded = decodeUriToBitmap(context, sourceUri) ?: return@withContext PhotoSaveResult(null)
        var current: Bitmap = decoded
        try {
            // 1. Rotate & horizontal flip
            if (edits.rotationDegrees % 360 != 0 || edits.flipHorizontal) {
                val matrix = Matrix().apply {
                    if (edits.rotationDegrees % 360 != 0) {
                        postRotate((edits.rotationDegrees % 360).toFloat())
                    }
                    if (edits.flipHorizontal) {
                        postScale(-1f, 1f)
                    }
                }
                val rotated = Bitmap.createBitmap(current, 0, 0, current.width, current.height, matrix, true)
                if (rotated !== current) {
                    current.recycle()
                    current = rotated
                }
            }

            // 2. Center crop to selected aspect ratio if requested
            edits.cropRatio.aspectRatio?.let { targetRatio ->
                val cropped = cropBitmapCenter(current, targetRatio)
                if (cropped !== current) {
                    current.recycle()
                    current = cropped
                }
            }

            // 3. Apply ColorFilterPreset + fine-tuned adjustments
            if (!ColorMatrixHelper.isIdentity(edits.filterPreset, edits.adjustments, false)) {
                val out = Bitmap.createBitmap(current.width, current.height, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(out)
                val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                    colorFilter = ColorMatrixColorFilter(
                        ColorMatrixHelper.buildColorMatrix(
                            preset = edits.filterPreset,
                            adjustments = edits.adjustments,
                            softwareNightBoost = false
                        )
                    )
                }
                canvas.drawBitmap(current, 0f, 0f, paint)
                current.recycle()
                current = out
            }

            withContext(Dispatchers.IO) {
                saveBitmapToGallery(
                    context = context,
                    bitmap = current,
                    format = format,
                    filePrefix = "CapLensa_Edit"
                )
            }
        } finally {
            if (!current.isRecycled) {
                current.recycle()
            }
        }
    }

    private fun decodeUriToBitmap(context: Context, uri: Uri): Bitmap? {
        val scheme = uri.scheme?.lowercase(Locale.US)
        if (scheme != "content" && scheme != "file") return null
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val source = ImageDecoder.createSource(context.contentResolver, uri)
                ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    val largest = maxOf(info.size.width, info.size.height)
                    if (largest > 3840) {
                        val scale = 3840f / largest.toFloat()
                        decoder.setTargetSize(
                            (info.size.width * scale).roundToInt().coerceAtLeast(1),
                            (info.size.height * scale).roundToInt().coerceAtLeast(1)
                        )
                    }
                }
            } else {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream)
                }
            }
        }.getOrNull()
    }

    private fun cropBitmapCenter(source: Bitmap, targetRatio: Float): Bitmap {
        val w = source.width
        val h = source.height
        val currentRatio = w.toFloat() / h.toFloat()
        if (kotlin.math.abs(currentRatio - targetRatio) < 0.015f) return source

        val cropW: Int
        val cropH: Int
        if (currentRatio > targetRatio) {
            cropH = h
            cropW = (h * targetRatio).roundToInt().coerceIn(1, w)
        } else {
            cropW = w
            cropH = (w / targetRatio).roundToInt().coerceIn(1, h)
        }
        val left = ((w - cropW) / 2).coerceAtLeast(0)
        val top = ((h - cropH) / 2).coerceAtLeast(0)
        return Bitmap.createBitmap(source, left, top, cropW, cropH)
    }
}
