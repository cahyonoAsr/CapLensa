package com.example.viewmodel

import android.app.Application
import android.content.ContentUris
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.MediaStore
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.camera.LocationHelper
import com.example.camera.MediaEncodingHelper
import com.example.camera.PhotoRenderRequest
import com.example.camera.WatermarkRenderer
import com.example.data.CameraPreferencesRepository
import com.example.data.PersistedCameraSettings
import com.example.model.ActiveSheet
import com.example.model.AspectRatioOption
import com.example.model.BuiltInLogoStyle
import com.example.model.CameraUiState
import com.example.model.CaptureMode
import com.example.model.CapturedMediaItem
import com.example.model.ColorFilterPreset
import com.example.model.DateFormatStyle
import com.example.model.FilterAdjustments
import com.example.model.FlashMode
import com.example.model.LogoWatermarkConfig
import com.example.model.PhotoEditParams
import com.example.model.PhotoFormatOption
import com.example.model.PhotoResolution
import com.example.model.ScreenOrientationMode
import com.example.model.StampPosition
import com.example.model.TimerDuration
import com.example.model.VideoCodecOption
import com.example.model.VideoQualityOption
import com.example.model.WatermarkConfig
import com.example.model.WatermarkTemplate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

class CameraViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val prefsRepo = CameraPreferencesRepository(appContext)
    private val localeId = Locale("id", "ID")

    private val _uiState = MutableStateFlow(
        CameraUiState(
            liveFormattedDateTime = formatNow(DateFormatStyle.STANDARD)
        )
    )
    val uiState: StateFlow<CameraUiState> = _uiState.asStateFlow()

    private var savePrefsJob: Job? = null
    private var countdownJob: Job? = null
    private var bannerJob: Job? = null
    private var recordingTickerJob: Job? = null
    private var clockTickerJob: Job? = null
    private val photoProcessingSemaphore = Semaphore(permits = 2)

    init {
        loadPersistedSettings()
        setClockActive(true)
        fetchLatestThumbnailFast()
        viewModelScope.launch(Dispatchers.IO) {
            MediaEncodingHelper.cleanupStaleTempFiles(appContext)
        }
    }

    fun setAuthenticatedUser(
        email: String,
        displayName: String,
        isSuperUser: Boolean,
        canEditTimeAndLocation: Boolean
    ) {
        _uiState.update { current ->
            val sanitizedWatermark = if (canEditTimeAndLocation) {
                current.watermark
            } else {
                current.watermark.copy(useAutoTime = true)
            }
            val safeSheet = if (!isSuperUser && current.activeSheet == ActiveSheet.USER_MANAGEMENT) {
                ActiveSheet.NONE
            } else {
                current.activeSheet
            }
            current.copy(
                userEmail = email,
                userDisplayName = displayName,
                isSuperUser = isSuperUser,
                canEditTimeAndLocation = canEditTimeAndLocation,
                activeSheet = safeSheet,
                watermark = sanitizedWatermark,
                liveFormattedDateTime = resolveDisplayDateTime(sanitizedWatermark, canEditTimeAndLocation)
            )
        }
    }

    private fun loadPersistedSettings() {
        viewModelScope.launch {
            val saved = withContext(Dispatchers.IO) {
                runCatching { prefsRepo.settingsFlow.first() }.getOrNull()
            }
            if (saved == null) {
                _uiState.update { it.copy(isSettingsLoaded = true) }
                return@launch
            }
            _uiState.update { current ->
                val effectiveWatermark = if (current.canEditTimeAndLocation) {
                    saved.watermark
                } else {
                    saved.watermark.copy(useAutoTime = true)
                }
                val resolvedTime = resolveDisplayDateTime(effectiveWatermark, current.canEditTimeAndLocation)
                current.copy(
                    isSettingsLoaded = true,
                    orientationMode = saved.orientationMode,
                    flashMode = saved.flashMode,
                    timerDuration = saved.timerDuration,
                    photoResolution = saved.photoResolution,
                    photoFormat = saved.photoFormat,
                    videoQuality = saved.videoQuality,
                    videoCodec = saved.videoCodec,
                    aspectRatio = saved.aspectRatio,
                    fullScreenCamera = saved.fullScreenCamera,
                    screenCoverTimeoutSeconds = saved.screenCoverTimeoutSeconds,
                    screenCoverTheme = saved.screenCoverTheme,
                    screenCoverSpeed = saved.screenCoverSpeed,
                    screenCoverIntensity = saved.screenCoverIntensity,
                    screenCoverShowClock = saved.screenCoverShowClock,
                    showGridLines = saved.showGridLines,
                    keepScreenOn = saved.keepScreenOn,
                    audioEnabledForVideo = saved.audioEnabledForVideo,
                    filterPreset = saved.filterPreset,
                    filterAdjustments = saved.filterAdjustments,
                    watermark = effectiveWatermark,
                    logoConfig = saved.logoConfig,
                    markedMediaUris = saved.markedMediaUris,
                    liveFormattedDateTime = resolvedTime
                )
            }
        }
    }

    /**
     * Battery-friendly clock ticker: runs only while the camera viewfinder is foreground & active,
     * eliminating unnecessary background CPU wakeups when paused or browsing Gallery.
     */
    fun setClockActive(active: Boolean) {
        if (!active) {
            clockTickerJob?.cancel()
            clockTickerJob = null
            return
        }
        if (clockTickerJob?.isActive == true) return
        clockTickerJob = viewModelScope.launch {
            while (isActive) {
                val wm = _uiState.value.watermark
                val formatted = resolveDisplayDateTime(wm)
                if (_uiState.value.liveFormattedDateTime != formatted) {
                    _uiState.update { it.copy(liveFormattedDateTime = formatted) }
                }
                val effectiveMs = System.currentTimeMillis() + if (wm.useAutoTime) 0L else wm.manualTimeOffsetMs
                val msToNextSecond = (1000L - (effectiveMs.mod(1000L))).coerceIn(80L, 1000L) + 15L
                delay(msToNextSecond)
            }
        }
    }

    private fun fetchLatestThumbnailFast() {
        viewModelScope.launch {
            val latestUri = withContext(Dispatchers.IO) {
                var bestUri: Uri? = null
                var bestDate = -1L
                runCatching {
                    appContext.contentResolver.query(
                        MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                        arrayOf(MediaStore.Images.Media._ID, MediaStore.Images.Media.DATE_ADDED),
                        "${MediaStore.Images.Media.DISPLAY_NAME} LIKE ?",
                        arrayOf("CapLensa_%"),
                        "${MediaStore.Images.Media.DATE_ADDED} DESC"
                    )?.use { cursor ->
                        if (cursor.moveToFirst()) {
                            val id = cursor.getLong(cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID))
                            val dateAdded = cursor.getLong(cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_ADDED))
                            bestUri = ContentUris.withAppendedId(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, id)
                            bestDate = dateAdded
                        }
                    }
                }
                runCatching {
                    appContext.contentResolver.query(
                        MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                        arrayOf(MediaStore.Video.Media._ID, MediaStore.Video.Media.DATE_ADDED),
                        "${MediaStore.Video.Media.DISPLAY_NAME} LIKE ?",
                        arrayOf("CapLensa_%"),
                        "${MediaStore.Video.Media.DATE_ADDED} DESC"
                    )?.use { cursor ->
                        if (cursor.moveToFirst()) {
                            val id = cursor.getLong(cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID))
                            val dateAdded = cursor.getLong(cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DATE_ADDED))
                            if (dateAdded > bestDate) {
                                bestUri = ContentUris.withAppendedId(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, id)
                            }
                        }
                    }
                }
                bestUri
            }
            if (latestUri != null) {
                _uiState.update { state ->
                    if (state.latestCapturedUri == null) state.copy(latestCapturedUri = latestUri) else state
                }
            }
        }
    }

    private fun schedulePersist() {
        savePrefsJob?.cancel()
        savePrefsJob = viewModelScope.launch(Dispatchers.IO) {
            delay(250L)
            val s = _uiState.value
            runCatching {
                prefsRepo.saveSettings(
                    PersistedCameraSettings(
                        orientationMode = s.orientationMode,
                        flashMode = s.flashMode,
                        timerDuration = s.timerDuration,
                        photoResolution = s.photoResolution,
                        photoFormat = s.photoFormat,
                        videoQuality = s.videoQuality,
                        videoCodec = s.videoCodec,
                        aspectRatio = s.aspectRatio,
                        fullScreenCamera = s.fullScreenCamera,
                        screenCoverTimeoutSeconds = s.screenCoverTimeoutSeconds,
                        screenCoverTheme = s.screenCoverTheme,
                        screenCoverSpeed = s.screenCoverSpeed,
                        screenCoverIntensity = s.screenCoverIntensity,
                        screenCoverShowClock = s.screenCoverShowClock,
                        showGridLines = s.showGridLines,
                        audioEnabledForVideo = s.audioEnabledForVideo,
                        keepScreenOn = s.keepScreenOn,
                        filterPreset = s.filterPreset,
                        filterAdjustments = s.filterAdjustments,
                        watermark = s.watermark,
                        logoConfig = s.logoConfig,
                        markedMediaUris = s.markedMediaUris
                    )
                )
            }
        }
    }

    fun formatDate(date: Date, style: DateFormatStyle): String {
        return SimpleDateFormat(style.pattern, localeId).format(date)
    }

    fun formatNow(style: DateFormatStyle): String {
        return formatDate(Date(), style)
    }

    fun resolveDisplayDateTime(
        wm: WatermarkConfig,
        allowManualTime: Boolean = _uiState.value.canEditTimeAndLocation
    ): String {
        if (!allowManualTime || wm.useAutoTime) {
            return formatNow(wm.dateFormatStyle)
        }
        val effectiveDate = Date(System.currentTimeMillis() + wm.manualTimeOffsetMs)
        val rawDate = wm.manualDateText.trim()
        // If user entered a custom non-standard date text that doesn't parse as a calendar date,
        // preserve their custom date label while keeping the edited clock running with seconds.
        if (rawDate.isNotEmpty() && parseManualDate(rawDate) == null) {
            val runningTime = SimpleDateFormat("HH:mm:ss", localeId).format(effectiveDate)
            return "$rawDate • $runningTime"
        }
        return formatDate(effectiveDate, wm.dateFormatStyle)
    }

    private fun parseManualDate(text: String): Calendar? {
        val clean = text.trim()
        if (clean.isEmpty()) return null
        val patterns = listOf(
            "dd MMM yyyy" to localeId,
            "dd MMM yyyy" to Locale.US,
            "d MMM yyyy" to localeId,
            "d MMM yyyy" to Locale.US,
            "dd MMMM yyyy" to localeId,
            "dd/MM/yyyy" to Locale.US,
            "d/M/yyyy" to Locale.US,
            "dd-MM-yyyy" to Locale.US,
            "yyyy-MM-dd" to Locale.US,
            "yyyy.MM.dd" to Locale.US
        )
        for ((pattern, loc) in patterns) {
            val sdf = SimpleDateFormat(pattern, loc).apply { isLenient = false }
            val parsed = runCatching { sdf.parse(clean) }.getOrNull()
            if (parsed != null) {
                return Calendar.getInstance().apply { time = parsed }
            }
        }
        return null
    }

    private fun parseManualTime(text: String): Triple<Int, Int, Int>? {
        val clean = text.trim().replace('.', ':')
        val match = Regex("^(\\d{1,2}):(\\d{2})(?::(\\d{2}))?$").matchEntire(clean) ?: return null
        val hour = match.groupValues[1].toIntOrNull() ?: return null
        val minute = match.groupValues[2].toIntOrNull() ?: return null
        val second = match.groupValues[3].takeIf { it.isNotEmpty() }?.toIntOrNull() ?: 0
        if (hour !in 0..23 || minute !in 0..59 || second !in 0..59) return null
        return Triple(hour, minute, second)
    }

    private fun recalculateManualClockOffset(
        previous: WatermarkConfig,
        updated: WatermarkConfig
    ): WatermarkConfig {
        if (updated.useAutoTime) return updated
        val dateChanged = updated.manualDateText != previous.manualDateText
        val timeChanged = updated.manualTimeText != previous.manualTimeText
        val switchedToManual = previous.useAutoTime && !updated.useAutoTime
        if (!dateChanged && !timeChanged && !switchedToManual) return updated

        val nowMs = System.currentTimeMillis()
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMs + previous.manualTimeOffsetMs
        }
        var appliedChange = false

        if (dateChanged || switchedToManual) {
            parseManualDate(updated.manualDateText)?.let { parsedDate ->
                cal.set(Calendar.YEAR, parsedDate.get(Calendar.YEAR))
                cal.set(Calendar.MONTH, parsedDate.get(Calendar.MONTH))
                cal.set(Calendar.DAY_OF_MONTH, parsedDate.get(Calendar.DAY_OF_MONTH))
                appliedChange = true
            }
        }

        if (timeChanged || switchedToManual) {
            parseManualTime(updated.manualTimeText)?.let { (h, m, s) ->
                cal.set(Calendar.HOUR_OF_DAY, h)
                cal.set(Calendar.MINUTE, m)
                cal.set(Calendar.SECOND, s)
                cal.set(Calendar.MILLISECOND, 0)
                appliedChange = true
            }
        }

        return if (appliedChange) {
            updated.copy(manualTimeOffsetMs = cal.timeInMillis - nowMs)
        } else {
            updated
        }
    }

    // --- Top Bar & Capture Mode ---

    fun setCaptureMode(mode: CaptureMode) {
        if (_uiState.value.isRecordingVideo) return
        cancelCountdown()
        _uiState.update { it.copy(captureMode = mode) }
    }

    fun setOrientationMode(mode: ScreenOrientationMode) {
        if (_uiState.value.isRecordingVideo) return
        if (_uiState.value.orientationMode == mode) return
        _uiState.update { it.copy(orientationMode = mode) }
        schedulePersist()
        showBanner(
            if (mode == ScreenOrientationMode.LANDSCAPE) "Mode Landscape dikunci"
            else "Mode Potret dikunci",
            isSuccess = true
        )
    }

    fun toggleOrientationMode() {
        val next = if (_uiState.value.orientationMode == ScreenOrientationMode.PORTRAIT) {
            ScreenOrientationMode.LANDSCAPE
        } else {
            ScreenOrientationMode.PORTRAIT
        }
        setOrientationMode(next)
    }

    fun toggleCameraLens() {
        if (_uiState.value.isRecordingVideo) return
        cancelCountdown()
        _uiState.update { it.copy(isFrontCamera = !it.isFrontCamera, zoomRatio = 1.0f) }
    }

    fun cycleFlashMode() {
        _uiState.update { state ->
            val next = when (state.flashMode) {
                FlashMode.AUTO -> FlashMode.ON
                FlashMode.ON -> FlashMode.OFF
                FlashMode.OFF -> FlashMode.TORCH
                FlashMode.TORCH -> FlashMode.AUTO
            }
            state.copy(flashMode = next)
        }
        schedulePersist()
    }

    fun toggleNightMode() {
        if (_uiState.value.isRecordingVideo) return
        val newVal = !_uiState.value.nightModeEnabled
        _uiState.update { it.copy(nightModeEnabled = newVal) }
        if (newVal) {
            showBanner("Mode Malam Aktif — pencahayaan rendah dioptimalkan", isSuccess = true)
        }
    }

    fun updateHardwareNightSupport(supported: Boolean) {
        _uiState.update { it.copy(hardwareNightSupported = supported) }
    }

    fun cycleTimerDuration() {
        cancelCountdown()
        _uiState.update { state ->
            val next = when (state.timerDuration) {
                TimerDuration.OFF -> TimerDuration.SEC_3
                TimerDuration.SEC_3 -> TimerDuration.SEC_5
                TimerDuration.SEC_5 -> TimerDuration.SEC_10
                TimerDuration.SEC_10 -> TimerDuration.OFF
            }
            state.copy(timerDuration = next)
        }
        schedulePersist()
    }

    fun toggleGridLines() {
        _uiState.update { it.copy(showGridLines = !it.showGridLines) }
        schedulePersist()
    }

    fun toggleKeepScreenOn() {
        val next = !_uiState.value.keepScreenOn
        _uiState.update { it.copy(keepScreenOn = next) }
        schedulePersist()
        showBanner(
            if (next) "Layar tetap menyala saat digunakan aktif"
            else "Layar tetap menyala dinonaktifkan",
            isSuccess = true
        )
    }

    fun setPhotoResolution(resolution: PhotoResolution) {
        _uiState.update { it.copy(photoResolution = resolution) }
        schedulePersist()
    }

    fun setPhotoFormat(format: PhotoFormatOption) {
        _uiState.update { it.copy(photoFormat = format) }
        schedulePersist()
        showBanner(
            if (format == PhotoFormatOption.HEIF) "Format foto HEIF / HEIC aktif — hemat ruang ~50%"
            else "Format foto JPEG standar aktif",
            isSuccess = true
        )
    }

    fun setVideoQuality(quality: VideoQualityOption) {
        _uiState.update { it.copy(videoQuality = quality) }
        schedulePersist()
    }

    fun setVideoCodec(codec: VideoCodecOption) {
        if (_uiState.value.isRecordingVideo) return
        _uiState.update { it.copy(videoCodec = codec) }
        schedulePersist()
        showBanner(
            if (codec == VideoCodecOption.HEVC) "Video HEVC / H.265 aktif — hemat memori di 1080p & 4K"
            else "Video H.264 (AVC) standar aktif",
            isSuccess = true
        )
    }

    fun toggleFullScreenCamera() {
        val next = !_uiState.value.fullScreenCamera
        _uiState.update { it.copy(fullScreenCamera = next) }
        schedulePersist()
        showBanner(
            if (next) "Tampilan kamera Full Layar aktif"
            else "Tampilan kamera bingkai rasio aktif",
            isSuccess = true
        )
    }

    fun setScreenCoverTimeoutSeconds(seconds: Int) {
        val clamped = seconds.coerceIn(0, 300)
        _uiState.update {
            it.copy(
                screenCoverTimeoutSeconds = clamped,
                isScreenCoverVisible = if (clamped == 0) false else it.isScreenCoverVisible
            )
        }
        schedulePersist()
    }

    fun setScreenCoverTheme(theme: com.example.model.ScreenCoverTheme) {
        _uiState.update { it.copy(screenCoverTheme = theme) }
        schedulePersist()
    }

    fun setScreenCoverSpeed(speed: com.example.model.ScreenCoverSpeed) {
        _uiState.update { it.copy(screenCoverSpeed = speed) }
        schedulePersist()
    }

    fun setScreenCoverIntensity(intensity: Float) {
        _uiState.update { it.copy(screenCoverIntensity = intensity.coerceIn(0.35f, 1.0f)) }
        schedulePersist()
    }

    fun toggleScreenCoverShowClock() {
        _uiState.update { it.copy(screenCoverShowClock = !it.screenCoverShowClock) }
        schedulePersist()
    }

    fun showScreenCover() {
        val state = _uiState.value
        if (state.isRecordingVideo || state.activeCountdownSeconds > 0) return
        _uiState.update { it.copy(isScreenCoverVisible = true) }
    }

    fun previewScreenCoverNow() {
        if (_uiState.value.isRecordingVideo) return
        _uiState.update {
            it.copy(
                activeSheet = ActiveSheet.NONE,
                isScreenCoverVisible = true
            )
        }
    }

    fun dismissScreenCover() {
        if (!_uiState.value.isScreenCoverVisible) return
        _uiState.update { it.copy(isScreenCoverVisible = false) }
    }

    fun setAspectRatio(ratio: AspectRatioOption) {
        if (_uiState.value.isRecordingVideo) return
        _uiState.update { it.copy(aspectRatio = ratio) }
        schedulePersist()
    }

    fun toggleVideoAudio() {
        if (_uiState.value.isRecordingVideo) return
        _uiState.update { it.copy(audioEnabledForVideo = !it.audioEnabledForVideo) }
        schedulePersist()
    }

    fun updateZoomBounds(minZoom: Float, maxZoom: Float) {
        _uiState.update {
            it.copy(
                minZoomRatio = minZoom.coerceAtLeast(0.5f),
                maxZoomRatio = maxZoom.coerceAtLeast(1.0f),
                zoomRatio = it.zoomRatio.coerceIn(minZoom.coerceAtLeast(0.5f), maxZoom.coerceAtLeast(1.0f))
            )
        }
    }

    fun setZoomRatio(zoom: Float) {
        _uiState.update {
            it.copy(zoomRatio = zoom.coerceIn(it.minZoomRatio, it.maxZoomRatio))
        }
    }

    // --- Sheets ---

    fun openSheet(sheet: ActiveSheet) {
        if (sheet == ActiveSheet.USER_MANAGEMENT && !_uiState.value.isSuperUser) return
        if (sheet == ActiveSheet.GALLERY_PREVIEW) {
            refreshRecentMedia()
        }
        _uiState.update { it.copy(activeSheet = sheet) }
    }

    fun closeSheet() {
        _uiState.update { it.copy(activeSheet = ActiveSheet.NONE) }
    }

    // --- Shutter & Countdown ---

    fun requestPhotoCapture(onExecuteImmediateCapture: () -> Unit) {
        val current = _uiState.value
        if (current.activeCountdownSeconds > 0) {
            cancelCountdown()
            return
        }
        val seconds = current.timerDuration.seconds
        if (seconds <= 0) {
            triggerShutterFlash()
            onExecuteImmediateCapture()
        } else {
            countdownJob?.cancel()
            countdownJob = viewModelScope.launch {
                for (remaining in seconds downTo 1) {
                    _uiState.update { it.copy(activeCountdownSeconds = remaining) }
                    delay(1000L)
                }
                _uiState.update { it.copy(activeCountdownSeconds = 0) }
                triggerShutterFlash()
                onExecuteImmediateCapture()
            }
        }
    }

    fun cancelCountdown() {
        countdownJob?.cancel()
        countdownJob = null
        if (_uiState.value.activeCountdownSeconds != 0) {
            _uiState.update { it.copy(activeCountdownSeconds = 0) }
        }
    }

    private fun triggerShutterFlash() {
        viewModelScope.launch {
            _uiState.update { it.copy(isShutterFlashing = true) }
            delay(110L)
            _uiState.update { it.copy(isShutterFlashing = false) }
        }
    }

    /**
     * Non-blocking background pipeline: processes color filter, watermark stamp, and custom logo,
     * then writes atomically to MediaStore Gallery while the camera stays completely responsive!
     */
    fun onPhotoCapturedBytes(jpegBytes: ByteArray, rotationDegrees: Int) {
        val snapshot = _uiState.value
        val resolvedTime = resolveDisplayDateTime(snapshot.watermark)
        _uiState.update { it.copy(pendingSaveCount = it.pendingSaveCount + 1) }

        viewModelScope.launch {
            val saveResult = photoProcessingSemaphore.withPermit {
                runCatching {
                    WatermarkRenderer.processAndSavePhoto(
                        context = appContext,
                        request = PhotoRenderRequest(
                            jpegBytes = jpegBytes,
                            rotationDegrees = rotationDegrees,
                            isFrontCamera = snapshot.isFrontCamera,
                            resolution = snapshot.photoResolution,
                            aspectRatio = snapshot.aspectRatio,
                            filterPreset = snapshot.filterPreset,
                            filterAdjustments = snapshot.filterAdjustments,
                            applySoftwareNightBoost = snapshot.nightModeEnabled && !snapshot.hardwareNightSupported,
                            watermark = snapshot.watermark,
                            resolvedDateTimeText = resolvedTime,
                            logoConfig = snapshot.logoConfig,
                            photoFormat = snapshot.photoFormat
                        )
                    )
                }.getOrNull()
            }

            val savedUri = saveResult?.uri
            _uiState.update {
                it.copy(
                    pendingSaveCount = (it.pendingSaveCount - 1).coerceAtLeast(0),
                    latestCapturedUri = savedUri ?: it.latestCapturedUri
                )
            }

            if (savedUri != null) {
                val msg = when {
                    saveResult.savedAsHeif -> "Foto HEIC tersimpan otomatis ke Galeri"
                    saveResult.fellBackToJpeg -> "Foto tersimpan (JPEG — perangkat belum dukung HEIC)"
                    else -> "Foto tersimpan otomatis ke Galeri"
                }
                showBanner(msg, isSuccess = true)
                refreshRecentMedia()
            } else {
                showBanner("Gagal menyimpan foto ke Galeri", isSuccess = false)
            }
        }
    }

    fun onCaptureFailed(message: String) {
        showBanner("Gagal memotret: $message", isSuccess = false)
    }

    // --- Video Recording ---

    fun onVideoRecordingStarted() {
        recordingTickerJob?.cancel()
        _uiState.update { it.copy(isRecordingVideo = true, recordingDurationSeconds = 0L) }
        recordingTickerJob = viewModelScope.launch {
            while (isActive) {
                delay(1000L)
                _uiState.update { it.copy(recordingDurationSeconds = it.recordingDurationSeconds + 1L) }
            }
        }
    }

    fun onVideoRecordingFinished(savedUri: Uri?, errorMessage: String?) {
        recordingTickerJob?.cancel()
        recordingTickerJob = null
        val isHevc = _uiState.value.videoCodec == VideoCodecOption.HEVC
        _uiState.update {
            it.copy(
                isRecordingVideo = false,
                recordingDurationSeconds = 0L,
                latestCapturedUri = savedUri ?: it.latestCapturedUri
            )
        }
        if (errorMessage != null) {
            showBanner(errorMessage, isSuccess = false)
        } else if (savedUri != null) {
            showBanner(
                if (isHevc) "Video H.265 tersimpan otomatis ke Galeri"
                else "Video tersimpan otomatis ke Galeri",
                isSuccess = true
            )
            refreshRecentMedia()
        }
    }

    // --- Filter Editing ---

    fun selectFilterPreset(preset: ColorFilterPreset) {
        _uiState.update { it.copy(filterPreset = preset) }
        schedulePersist()
    }

    fun updateFilterAdjustments(transform: (FilterAdjustments) -> FilterAdjustments) {
        _uiState.update { it.copy(filterAdjustments = transform(it.filterAdjustments)) }
        schedulePersist()
    }

    fun resetFilters() {
        _uiState.update {
            it.copy(
                filterPreset = ColorFilterPreset.NORMAL,
                filterAdjustments = FilterAdjustments()
            )
        }
        schedulePersist()
    }

    // --- Watermark Stamp Editing ---

    fun updateWatermark(transform: (WatermarkConfig) -> WatermarkConfig) {
        _uiState.update { state ->
            val rawUpdated = transform(state.watermark)
            val safeUpdated = if (state.canEditTimeAndLocation) {
                recalculateManualClockOffset(state.watermark, rawUpdated)
            } else {
                // Non-privileged accounts cannot alter manual time or custom location text
                rawUpdated.copy(
                    useAutoTime = true,
                    manualDateText = state.watermark.manualDateText,
                    manualTimeText = state.watermark.manualTimeText,
                    manualTimeOffsetMs = state.watermark.manualTimeOffsetMs,
                    locationText = state.watermark.locationText,
                    savedLocations = state.watermark.savedLocations
                )
            }
            state.copy(
                watermark = safeUpdated,
                liveFormattedDateTime = resolveDisplayDateTime(safeUpdated, state.canEditTimeAndLocation)
            )
        }
        schedulePersist()
    }

    fun setWatermarkTemplate(template: WatermarkTemplate) {
        updateWatermark { it.copy(template = template) }
    }

    fun setStampPosition(position: StampPosition) {
        updateWatermark { it.copy(position = position, useCustomPosition = false) }
    }

    fun onDragStampPosition(xFraction: Float, yFraction: Float) {
        updateWatermark {
            it.copy(
                useCustomPosition = true,
                offsetXFraction = xFraction.coerceIn(0.02f, 0.72f),
                offsetYFraction = yFraction.coerceIn(0.04f, 0.86f)
            )
        }
    }

    fun onDragLogoPosition(xFraction: Float, yFraction: Float) {
        updateLogoConfig {
            it.copy(
                useCustomPosition = true,
                offsetXFraction = xFraction.coerceIn(0.02f, 0.84f),
                offsetYFraction = yFraction.coerceIn(0.02f, 0.84f)
            )
        }
    }

    fun toggleAutoTime(useAuto: Boolean) {
        if (!_uiState.value.canEditTimeAndLocation) return
        updateWatermark { wm ->
            if (useAuto) {
                wm.copy(useAutoTime = true, manualTimeOffsetMs = 0L)
            } else {
                val baseDate = Date(System.currentTimeMillis() + wm.manualTimeOffsetMs)
                val defaultDate = SimpleDateFormat("dd MMM yyyy", localeId).format(baseDate)
                val defaultTime = SimpleDateFormat("HH:mm:ss", localeId).format(baseDate)
                wm.copy(
                    useAutoTime = false,
                    manualDateText = defaultDate,
                    manualTimeText = defaultTime
                )
            }
        }
    }

    fun setManualDateMillis(utcSelectedMillis: Long) {
        if (!_uiState.value.canEditTimeAndLocation) return
        val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = utcSelectedMillis
        }
        val year = utcCal.get(Calendar.YEAR)
        val month = utcCal.get(Calendar.MONTH)
        val day = utcCal.get(Calendar.DAY_OF_MONTH)

        _uiState.update { state ->
            val nowMs = System.currentTimeMillis()
            val localCal = Calendar.getInstance().apply {
                timeInMillis = nowMs + state.watermark.manualTimeOffsetMs
                set(Calendar.YEAR, year)
                set(Calendar.MONTH, month)
                set(Calendar.DAY_OF_MONTH, day)
            }
            val formattedDate = SimpleDateFormat("dd MMM yyyy", localeId).format(localCal.time)
            val updatedWm = state.watermark.copy(
                useAutoTime = false,
                manualDateText = formattedDate,
                manualTimeOffsetMs = localCal.timeInMillis - nowMs
            )
            state.copy(
                watermark = updatedWm,
                liveFormattedDateTime = resolveDisplayDateTime(updatedWm, state.canEditTimeAndLocation)
            )
        }
        schedulePersist()
    }

    fun setManualTime(hour: Int, minute: Int, second: Int = 0) {
        if (!_uiState.value.canEditTimeAndLocation) return
        _uiState.update { state ->
            val nowMs = System.currentTimeMillis()
            val localCal = Calendar.getInstance().apply {
                timeInMillis = nowMs + state.watermark.manualTimeOffsetMs
                set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
                set(Calendar.MINUTE, minute.coerceIn(0, 59))
                set(Calendar.SECOND, second.coerceIn(0, 59))
                set(Calendar.MILLISECOND, 0)
            }
            val formattedTime = String.format(
                Locale.US,
                "%02d:%02d:%02d",
                localCal.get(Calendar.HOUR_OF_DAY),
                localCal.get(Calendar.MINUTE),
                localCal.get(Calendar.SECOND)
            )
            val updatedWm = state.watermark.copy(
                useAutoTime = false,
                manualTimeText = formattedTime,
                manualTimeOffsetMs = localCal.timeInMillis - nowMs
            )
            state.copy(
                watermark = updatedWm,
                liveFormattedDateTime = resolveDisplayDateTime(updatedWm, state.canEditTimeAndLocation)
            )
        }
        schedulePersist()
    }

    fun setDateFormatStyle(style: DateFormatStyle) {
        updateWatermark { it.copy(dateFormatStyle = style) }
    }

    fun addSavedLocation(location: String) {
        if (!_uiState.value.canEditTimeAndLocation) return
        val clean = location.trim()
        if (clean.isEmpty()) return
        updateWatermark { wm ->
            val updatedList = (listOf(clean) + wm.savedLocations.filterNot { it.equals(clean, ignoreCase = true) })
                .take(10)
            wm.copy(locationText = clean, savedLocations = updatedList)
        }
    }

    fun removeSavedLocation(location: String) {
        if (!_uiState.value.canEditTimeAndLocation) return
        updateWatermark { wm ->
            wm.copy(savedLocations = wm.savedLocations.filterNot { it == location })
        }
    }

    fun fetchGpsLocation() {
        if (_uiState.value.isFetchingGps) return
        _uiState.update { it.copy(isFetchingGps = true) }
        viewModelScope.launch {
            val result = LocationHelper.fetchCurrentLocation(appContext)
            _uiState.update { it.copy(isFetchingGps = false) }
            if (result != null) {
                _uiState.update { state ->
                    val wm = state.watermark
                    val updatedSaved = if (state.canEditTimeAndLocation) {
                        (listOf(result.addressLabel) +
                            wm.savedLocations.filterNot { it.equals(result.addressLabel, ignoreCase = true) }).take(10)
                    } else {
                        wm.savedLocations
                    }
                    val updatedWm = wm.copy(
                        locationText = result.addressLabel,
                        coordinatesText = result.coordinatesLabel,
                        showLocation = true,
                        savedLocations = updatedSaved
                    )
                    state.copy(watermark = updatedWm)
                }
                schedulePersist()
                showBanner("Lokasi GPS diperbarui", isSuccess = true)
            } else {
                val msg = if (_uiState.value.canEditTimeAndLocation) {
                    "GPS tidak ditemukan — silakan ketik lokasi manual"
                } else {
                    "GPS tidak ditemukan — pastikan layanan lokasi aktif"
                }
                showBanner(msg, isSuccess = false)
            }
        }
    }

    // --- Custom Logo Watermark ---

    fun updateLogoConfig(transform: (LogoWatermarkConfig) -> LogoWatermarkConfig) {
        _uiState.update { it.copy(logoConfig = transform(it.logoConfig)) }
        schedulePersist()
    }

    fun importCustomLogoFromUri(sourceUri: Uri) {
        val scheme = sourceUri.scheme?.lowercase(Locale.US)
        if (scheme != "content" && scheme != "file") {
            showBanner("Sumber gambar logo tidak valid", isSuccess = false)
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            val savedPath = runCatching {
                val inputStream = appContext.contentResolver.openInputStream(sourceUri) ?: return@runCatching null
                val raw = inputStream.use { BitmapFactory.decodeStream(it) } ?: return@runCatching null
                val maxSide = 512
                val largest = maxOf(raw.width, raw.height)
                val scaled = if (largest > maxSide) {
                    val ratio = maxSide.toFloat() / largest.toFloat()
                    Bitmap.createScaledBitmap(
                        raw,
                        (raw.width * ratio).toInt().coerceAtLeast(1),
                        (raw.height * ratio).toInt().coerceAtLeast(1),
                        true
                    ).also { if (it !== raw) raw.recycle() }
                } else {
                    raw
                }
                val file = File(appContext.filesDir, "custom_logo_${System.currentTimeMillis()}.png")
                // Remove old custom logo files
                appContext.filesDir.listFiles { f -> f.name.startsWith("custom_logo_") }
                    ?.forEach { it.delete() }
                FileOutputStream(file).use { out ->
                    scaled.compress(Bitmap.CompressFormat.PNG, 95, out)
                }
                scaled.recycle()
                file.absolutePath
            }.getOrNull()

            if (savedPath != null) {
                updateLogoConfig {
                    it.copy(
                        enabled = true,
                        style = BuiltInLogoStyle.CUSTOM_IMAGE,
                        customLogoPath = savedPath
                    )
                }
                showBanner("Logo watermark khusus diterapkan", isSuccess = true)
            } else {
                showBanner("Gagal memuat gambar logo", isSuccess = false)
            }
        }
    }

    // --- Gallery / Recent Media ---

    fun refreshRecentMedia() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingMedia = true) }
            val sorted = withContext(Dispatchers.IO) {
                val items = mutableListOf<CapturedMediaItem>()
                runCatching {
                    val imgProjection = arrayOf(
                        MediaStore.Images.Media._ID,
                        MediaStore.Images.Media.DISPLAY_NAME,
                        MediaStore.Images.Media.DATE_ADDED
                    )
                    appContext.contentResolver.query(
                        MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                        imgProjection,
                        "${MediaStore.Images.Media.DISPLAY_NAME} LIKE ?",
                        arrayOf("CapLensa_%"),
                        "${MediaStore.Images.Media.DATE_ADDED} DESC"
                    )?.use { cursor ->
                        val idCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
                        val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME)
                        val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_ADDED)
                        var count = 0
                        while (cursor.moveToNext() && count < 80) {
                            val id = cursor.getLong(idCol)
                            items += CapturedMediaItem(
                                uri = ContentUris.withAppendedId(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, id),
                                displayName = cursor.getString(nameCol) ?: "CapLensa.jpg",
                                isVideo = false,
                                dateAddedSeconds = cursor.getLong(dateCol)
                            )
                            count++
                        }
                    }
                }

                runCatching {
                    val vidProjection = arrayOf(
                        MediaStore.Video.Media._ID,
                        MediaStore.Video.Media.DISPLAY_NAME,
                        MediaStore.Video.Media.DATE_ADDED,
                        MediaStore.Video.Media.DURATION
                    )
                    appContext.contentResolver.query(
                        MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                        vidProjection,
                        "${MediaStore.Video.Media.DISPLAY_NAME} LIKE ?",
                        arrayOf("CapLensa_%"),
                        "${MediaStore.Video.Media.DATE_ADDED} DESC"
                    )?.use { cursor ->
                        val idCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
                        val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)
                        val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DATE_ADDED)
                        val durCol = cursor.getColumnIndex(MediaStore.Video.Media.DURATION)
                        var count = 0
                        while (cursor.moveToNext() && count < 40) {
                            val id = cursor.getLong(idCol)
                            val durMs = if (durCol >= 0) cursor.getLong(durCol) else 0L
                            items += CapturedMediaItem(
                                uri = ContentUris.withAppendedId(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, id),
                                displayName = cursor.getString(nameCol) ?: "CapLensa.mp4",
                                isVideo = true,
                                dateAddedSeconds = cursor.getLong(dateCol),
                                durationMs = durMs
                            )
                            count++
                        }
                    }
                }

                items.sortedByDescending { it.dateAddedSeconds }
            }

            _uiState.update { state ->
                state.copy(
                    recentMedia = sorted,
                    isLoadingMedia = false,
                    latestCapturedUri = sorted.firstOrNull()?.uri
                )
            }
        }
    }

    fun toggleMarkMedia(uri: Uri) {
        val key = uri.toString()
        val nowMarked = key !in _uiState.value.markedMediaUris
        _uiState.update { state ->
            val updated = if (nowMarked) {
                state.markedMediaUris + key
            } else {
                state.markedMediaUris - key
            }
            state.copy(markedMediaUris = updated)
        }
        schedulePersist()
        showBanner(
            if (nowMarked) "Media ditandai" else "Tanda media dihapus",
            isSuccess = true
        )
    }

    fun setMarkedForMedia(uris: Set<Uri>, marked: Boolean) {
        if (uris.isEmpty()) return
        val keys = uris.map { it.toString() }.toSet()
        _uiState.update { state ->
            val updated = if (marked) {
                state.markedMediaUris + keys
            } else {
                state.markedMediaUris - keys
            }
            state.copy(markedMediaUris = updated)
        }
        schedulePersist()
        showBanner(
            if (marked) "${uris.size} media ditandai" else "Tanda pada ${uris.size} media dihapus",
            isSuccess = true
        )
    }

    fun deleteMediaItem(item: CapturedMediaItem) {
        deleteMediaItems(listOf(item))
    }

    fun deleteMediaItems(items: List<CapturedMediaItem>) {
        if (items.isEmpty()) return
        viewModelScope.launch {
            val deletedKeys = withContext(Dispatchers.IO) {
                val removed = mutableSetOf<String>()
                items.forEach { item ->
                    val ok = runCatching {
                        appContext.contentResolver.delete(item.uri, null, null) > 0
                    }.getOrDefault(false)
                    if (ok) removed += item.uri.toString()
                }
                removed
            }
            if (deletedKeys.isNotEmpty()) {
                _uiState.update { state ->
                    state.copy(markedMediaUris = state.markedMediaUris - deletedKeys)
                }
                schedulePersist()
                val msg = if (deletedKeys.size == 1) {
                    val only = items.first()
                    if (only.isVideo) "Video dihapus dari Galeri" else "Foto dihapus dari Galeri"
                } else {
                    "${deletedKeys.size} media dihapus dari Galeri"
                }
                showBanner(msg, isSuccess = true)
                refreshRecentMedia()
            } else {
                showBanner("Tidak dapat menghapus media", isSuccess = false)
            }
        }
    }

    fun saveEditedPhoto(
        sourceUri: Uri,
        edits: PhotoEditParams,
        onComplete: (Uri?) -> Unit
    ) {
        val currentFormat = _uiState.value.photoFormat
        viewModelScope.launch {
            val result = runCatching {
                MediaEncodingHelper.applyEditsAndSavePhoto(
                    context = appContext,
                    sourceUri = sourceUri,
                    edits = edits,
                    format = currentFormat
                )
            }.getOrNull()

            val savedUri = result?.uri
            if (savedUri != null) {
                _uiState.update { it.copy(latestCapturedUri = savedUri) }
                val msg = if (result.savedAsHeif) {
                    "Hasil edit foto HEIC tersimpan ke Galeri"
                } else {
                    "Hasil edit foto tersimpan ke Galeri"
                }
                showBanner(msg, isSuccess = true)
                refreshRecentMedia()
            } else {
                showBanner("Gagal menyimpan hasil edit foto", isSuccess = false)
            }
            onComplete(savedUri)
        }
    }

    fun showBanner(message: String, isSuccess: Boolean = true) {
        bannerJob?.cancel()
        _uiState.update { it.copy(statusBannerMessage = message, statusBannerIsSuccess = isSuccess) }
        bannerJob = viewModelScope.launch {
            delay(2600L)
            _uiState.update { it.copy(statusBannerMessage = null) }
        }
    }
}
