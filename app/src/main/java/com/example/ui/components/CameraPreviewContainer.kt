package com.example.ui.components

import android.Manifest
import android.annotation.SuppressLint
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.ColorMatrixColorFilter
import android.graphics.RenderEffect
import android.hardware.display.DisplayManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.view.Surface
import android.view.View
import android.view.WindowManager
import androidx.camera.core.AspectRatio
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.DynamicRange
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.AspectRatioStrategy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.extensions.ExtensionMode
import androidx.camera.extensions.ExtensionsManager
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.FallbackStrategy
import androidx.camera.video.MediaStoreOutputOptions
import androidx.camera.video.Quality
import androidx.camera.video.QualitySelector
import androidx.camera.video.Recorder
import androidx.camera.video.Recording
import androidx.camera.video.VideoCapture
import androidx.camera.video.VideoRecordEvent
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.camera.ColorMatrixHelper
import com.example.camera.MediaEncodingHelper
import com.example.model.AspectRatioOption
import com.example.model.CameraUiState
import com.example.model.CaptureMode
import com.example.model.FlashMode
import com.example.model.ScreenOrientationMode
import com.example.model.VideoCodecOption
import com.example.model.VideoQualityOption
import com.example.ui.theme.ShutterAmber
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.suspendCancellableCoroutine
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executor
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.math.roundToInt

class CameraActionsBridge {
    internal var onCapturePhoto: (() -> Unit)? = null
    internal var onToggleVideoRecording: (() -> Unit)? = null

    fun capturePhoto() {
        onCapturePhoto?.invoke()
    }

    fun toggleVideoRecording() {
        onToggleVideoRecording?.invoke()
    }
}

@Composable
fun CameraPreviewContainer(
    uiState: CameraUiState,
    bridge: CameraActionsBridge,
    onZoomChanged: (Float) -> Unit,
    onZoomBoundsDetected: (Float, Float) -> Unit,
    onHardwareNightSupportDetected: (Boolean) -> Unit,
    onPhotoCapturedBytes: (ByteArray, Int) -> Unit,
    onCaptureError: (String) -> Unit,
    onVideoStarted: () -> Unit,
    onVideoFinished: (Uri?, String?) -> Unit,
    isCameraActive: Boolean = true,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val density = LocalDensity.current

    val cameraExecutor = remember { Executors.newSingleThreadExecutor() }
    val previewView = remember {
        PreviewView(context).apply {
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }

    var cameraProvider by remember { mutableStateOf<ProcessCameraProvider?>(null) }
    var boundCamera by remember { mutableStateOf<Camera?>(null) }
    var previewUseCase by remember { mutableStateOf<Preview?>(null) }
    var imageCaptureUseCase by remember { mutableStateOf<ImageCapture?>(null) }
    var videoCaptureUseCase by remember { mutableStateOf<VideoCapture<Recorder>?>(null) }
    var activeRecording by remember { mutableStateOf<Recording?>(null) }

    var focusPoint by remember { mutableStateOf<Offset?>(null) }
    var showFocusRing by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { activeRecording?.stop() }
            cameraExecutor.shutdown()
        }
    }

    // Resolve ProcessCameraProvider once cleanly without being cancelled by Camera config recompositions
    DisposableEffect(context) {
        var active = true
        val future = ProcessCameraProvider.getInstance(context)
        future.addListener({
            if (!active) return@addListener
            try {
                cameraProvider = future.get()
            } catch (err: Throwable) {
                onCaptureError(err.localizedMessage ?: "Kamera tidak dapat dibuka")
            }
        }, ContextCompat.getMainExecutor(context))
        onDispose {
            active = false
        }
    }

    // Reconnect PreviewView surface seamlessly whenever PreviewView attaches to window (e.g., initial attach or Portrait/Landscape switch)
    DisposableEffect(previewView, previewUseCase) {
        val attachListener = object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(v: View) {
                previewUseCase?.surfaceProvider = previewView.surfaceProvider
            }

            override fun onViewDetachedFromWindow(v: View) = Unit
        }
        previewView.addOnAttachStateChangeListener(attachListener)
        if (previewView.isAttachedToWindow) {
            previewUseCase?.surfaceProvider = previewView.surfaceProvider
        }
        onDispose {
            previewView.removeOnAttachStateChangeListener(attachListener)
        }
    }

    // Battery & stability lifecycle observer: disable torch on background stop & ensure preview surface resumes cleanly
    DisposableEffect(lifecycleOwner, boundCamera, previewUseCase, previewView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> {
                    runCatching { boundCamera?.cameraControl?.enableTorch(false) }
                }
                Lifecycle.Event.ON_RESUME -> {
                    if (previewView.isAttachedToWindow) {
                        previewUseCase?.surfaceProvider = previewView.surfaceProvider
                    }
                    if (uiState.flashMode == FlashMode.TORCH) {
                        runCatching { boundCamera?.cameraControl?.enableTorch(true) }
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Strictly lock CameraX targetRotation to user's chosen Portrait/Landscape mode (no sensor auto-rotation)
    DisposableEffect(
        context,
        previewView,
        uiState.orientationMode,
        previewUseCase,
        imageCaptureUseCase,
        videoCaptureUseCase
    ) {
        val displayManager = context.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager

        fun syncLockedRotation() {
            val lockedRot = resolveLockedTargetRotation(context, previewView, uiState.orientationMode)
            previewUseCase?.targetRotation = lockedRot
            imageCaptureUseCase?.targetRotation = lockedRot
            videoCaptureUseCase?.targetRotation = lockedRot
        }

        syncLockedRotation()

        val displayListener = object : DisplayManager.DisplayListener {
            override fun onDisplayAdded(displayId: Int) = Unit
            override fun onDisplayRemoved(displayId: Int) = Unit
            override fun onDisplayChanged(displayId: Int) {
                val currentDisplayId = previewView.display?.displayId
                if (currentDisplayId == null || currentDisplayId == displayId) {
                    syncLockedRotation()
                }
            }
        }
        displayManager?.registerDisplayListener(displayListener, null)

        onDispose {
            displayManager?.unregisterDisplayListener(displayListener)
        }
    }

    // Hide tap-to-focus reticle smoothly after 1.1s
    LaunchedEffect(focusPoint) {
        if (focusPoint != null) {
            showFocusRing = true
            delay(1100L)
            showFocusRing = false
        }
    }

    // Apply live GPU color filter RenderEffect on Android 12+ (API 31+)
    LaunchedEffect(
        uiState.filterPreset,
        uiState.filterAdjustments,
        uiState.nightModeEnabled,
        uiState.hardwareNightSupported
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val useSoftwareNight = uiState.nightModeEnabled && !uiState.hardwareNightSupported
            if (ColorMatrixHelper.isIdentity(uiState.filterPreset, uiState.filterAdjustments, useSoftwareNight)) {
                previewView.setRenderEffect(null)
            } else {
                val cm = ColorMatrixHelper.buildColorMatrix(
                    preset = uiState.filterPreset,
                    adjustments = uiState.filterAdjustments,
                    softwareNightBoost = useSoftwareNight
                )
                previewView.setRenderEffect(
                    RenderEffect.createColorFilterEffect(ColorMatrixColorFilter(cm))
                )
            }
        }
    }

    // Only trigger rebinds for configs that actually affect the active capture mode
    val effectiveNightMode = uiState.captureMode == CaptureMode.PHOTO && uiState.nightModeEnabled
    val effectiveVideoQuality = if (uiState.captureMode == CaptureMode.VIDEO) uiState.videoQuality else null
    val effectiveVideoCodec = if (uiState.captureMode == CaptureMode.VIDEO) uiState.videoCodec else null

    // Bind camera cleanly once CameraProvider and persisted settings are ready.
    // Power down camera hardware (unbindAll) when full-screen Gallery or User Management covers the camera.
    // Never swallow CancellationException (e.g., LeftCompositionCancellationException) into onCaptureError.
    LaunchedEffect(
        cameraProvider,
        lifecycleOwner,
        isCameraActive,
        uiState.isSettingsLoaded,
        uiState.isFrontCamera,
        uiState.captureMode,
        effectiveNightMode,
        uiState.aspectRatio,
        effectiveVideoQuality,
        effectiveVideoCodec
    ) {
        val provider = cameraProvider ?: return@LaunchedEffect
        if (!uiState.isSettingsLoaded) return@LaunchedEffect

        if (!isCameraActive) {
            runCatching {
                boundCamera?.cameraControl?.enableTorch(false)
                provider.unbindAll()
            }
            boundCamera = null
            previewUseCase = null
            imageCaptureUseCase = null
            videoCaptureUseCase = null
            return@LaunchedEffect
        }

        withFrameNanos { }
        if (!isActive) return@LaunchedEffect

        val mainExecutor = ContextCompat.getMainExecutor(context)

        val baseSelector = if (uiState.isFrontCamera) {
            CameraSelector.DEFAULT_FRONT_CAMERA
        } else {
            CameraSelector.DEFAULT_BACK_CAMERA
        }

        val (targetSelector, hardwareNightActive) = if (effectiveNightMode) {
            val extManager = try {
                ExtensionsManager.getInstanceAsync(context, provider).awaitOnExecutor(mainExecutor)
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
                null
            }
            if (extManager != null && extManager.isExtensionAvailable(baseSelector, ExtensionMode.NIGHT)) {
                extManager.getExtensionEnabledCameraSelector(baseSelector, ExtensionMode.NIGHT) to true
            } else {
                baseSelector to false
            }
        } else {
            baseSelector to false
        }

        if (!isActive) return@LaunchedEffect

        try {
            provider.unbindAll()

            val aspectStrategy = when (uiState.aspectRatio) {
                AspectRatioOption.RATIO_16_9,
                AspectRatioOption.RATIO_FULL -> AspectRatioStrategy(
                    AspectRatio.RATIO_16_9,
                    AspectRatioStrategy.FALLBACK_RULE_AUTO
                )
                else -> AspectRatioStrategy(
                    AspectRatio.RATIO_4_3,
                    AspectRatioStrategy.FALLBACK_RULE_AUTO
                )
            }
            val resolutionSelector = ResolutionSelector.Builder()
                .setAspectRatioStrategy(aspectStrategy)
                .build()

            val initialRotation = resolveLockedTargetRotation(context, previewView, uiState.orientationMode)

            val preview = Preview.Builder()
                .setResolutionSelector(resolutionSelector)
                .setTargetRotation(initialRotation)
                .build()
                .also { it.surfaceProvider = previewView.surfaceProvider }
            previewUseCase = preview

            val camera = if (uiState.captureMode == CaptureMode.PHOTO) {
                val imgCapture = ImageCapture.Builder()
                    .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                    .setResolutionSelector(resolutionSelector)
                    .setTargetRotation(initialRotation)
                    .setFlashMode(mapFlashMode(uiState.flashMode))
                    .build()
                imageCaptureUseCase = imgCapture
                videoCaptureUseCase = null
                provider.bindToLifecycle(lifecycleOwner, targetSelector, preview, imgCapture)
            } else {
                val desiredQuality = when (uiState.videoQuality) {
                    VideoQualityOption.UHD -> Quality.UHD
                    VideoQualityOption.FHD -> Quality.FHD
                    VideoQualityOption.HD -> Quality.HD
                }
                val qualitySelector = when (uiState.videoQuality) {
                    VideoQualityOption.UHD -> QualitySelector.fromOrderedList(
                        listOf(Quality.UHD, Quality.FHD, Quality.HD, Quality.SD),
                        FallbackStrategy.lowerQualityOrHigherThan(Quality.SD)
                    )
                    VideoQualityOption.FHD -> QualitySelector.fromOrderedList(
                        listOf(Quality.FHD, Quality.HD, Quality.SD),
                        FallbackStrategy.lowerQualityOrHigherThan(Quality.SD)
                    )
                    VideoQualityOption.HD -> QualitySelector.fromOrderedList(
                        listOf(Quality.HD, Quality.SD),
                        FallbackStrategy.lowerQualityOrHigherThan(Quality.SD)
                    )
                }

                // Detect if hardware camera supports 10-bit HLG (which uses native HEVC / H.265 encoder in CameraX)
                val matchedCameraInfo = runCatching {
                    targetSelector.filter(provider.availableCameraInfos).firstOrNull()
                }.getOrNull()
                val videoCapabilities = matchedCameraInfo?.let {
                    runCatching { Recorder.getVideoCapabilities(it) }.getOrNull()
                }
                val supportsHlg10Hevc = uiState.videoCodec == VideoCodecOption.HEVC &&
                    videoCapabilities?.supportedDynamicRanges?.contains(DynamicRange.HLG_10_BIT) == true &&
                    videoCapabilities.getSupportedQualities(DynamicRange.HLG_10_BIT).isNotEmpty()
                val hlgSupportsDesired = supportsHlg10Hevc &&
                    videoCapabilities?.getSupportedQualities(DynamicRange.HLG_10_BIT)?.contains(desiredQuality) == true

                val recorderBuilder = Recorder.Builder()
                    .setQualitySelector(qualitySelector)
                if (uiState.videoCodec == VideoCodecOption.HEVC) {
                    // High-efficiency target bitrate reduces 1080p/4K file size substantially
                    recorderBuilder.setTargetVideoEncodingBitRate(
                        MediaEncodingHelper.hevcTargetBitrateBps(uiState.videoQuality)
                    )
                }
                val recorder = recorderBuilder.build()

                val vidCaptureBuilder = VideoCapture.Builder(recorder)
                    .setTargetRotation(initialRotation)
                if (supportsHlg10Hevc && hlgSupportsDesired) {
                    vidCaptureBuilder.setDynamicRange(DynamicRange.HLG_10_BIT)
                }
                if (videoCapabilities?.isStabilizationSupported == true) {
                    vidCaptureBuilder.setVideoStabilizationEnabled(true)
                }

                val vidCapture = vidCaptureBuilder.build()
                videoCaptureUseCase = vidCapture
                imageCaptureUseCase = null
                runCatching {
                    provider.bindToLifecycle(lifecycleOwner, targetSelector, preview, vidCapture)
                }.getOrElse {
                    // Safe SDR fallback if HLG 10-bit + Preview combination is rejected by a specific sensor
                    val fallbackVid = VideoCapture.Builder(recorder)
                        .setTargetRotation(initialRotation)
                        .build()
                    videoCaptureUseCase = fallbackVid
                    provider.bindToLifecycle(lifecycleOwner, targetSelector, preview, fallbackVid)
                }
            }

            boundCamera = camera
            onHardwareNightSupportDetected(hardwareNightActive)

            val zoomState = camera.cameraInfo.zoomState.value
            if (zoomState != null) {
                onZoomBoundsDetected(zoomState.minZoomRatio, zoomState.maxZoomRatio)
            }

            // Apply Low-Light Boost / gentle exposure lift when Night Mode is requested without HW extension
            val exposureRange = camera.cameraInfo.exposureState.exposureCompensationRange
            if (effectiveNightMode && !hardwareNightActive) {
                runCatching { camera.cameraControl.enableLowLightBoostAsync(true) }
                if (exposureRange.upper > 0) {
                    val targetEv = (exposureRange.upper * 0.45f).roundToInt()
                        .coerceIn(exposureRange.lower, exposureRange.upper)
                    camera.cameraControl.setExposureCompensationIndex(targetEv)
                }
            } else {
                runCatching { camera.cameraControl.enableLowLightBoostAsync(false) }
                if (exposureRange.contains(0)) {
                    camera.cameraControl.setExposureCompensationIndex(0)
                }
            }

            camera.cameraControl.enableTorch(uiState.flashMode == FlashMode.TORCH)
            camera.cameraControl.setZoomRatio(
                uiState.zoomRatio.coerceIn(
                    zoomState?.minZoomRatio ?: 1f,
                    zoomState?.maxZoomRatio ?: 1f
                )
            )
        } catch (ce: CancellationException) {
            throw ce
        } catch (err: Throwable) {
            onCaptureError(err.localizedMessage ?: "Kamera tidak dapat dibuka")
        }
    }

    // Sync Flash & Torch immediately without rebinding camera
    LaunchedEffect(uiState.flashMode, boundCamera, imageCaptureUseCase) {
        imageCaptureUseCase?.flashMode = mapFlashMode(uiState.flashMode)
        boundCamera?.cameraControl?.enableTorch(uiState.flashMode == FlashMode.TORCH)
    }

    // Sync Zoom smoothly without rebinding camera
    LaunchedEffect(uiState.zoomRatio, boundCamera) {
        boundCamera?.cameraControl?.setZoomRatio(uiState.zoomRatio)
    }

    // Wire imperative capture actions
    DisposableEffect(
        imageCaptureUseCase,
        videoCaptureUseCase,
        uiState.orientationMode,
        uiState.audioEnabledForVideo,
        uiState.isRecordingVideo
    ) {
        bridge.onCapturePhoto = {
            val capture = imageCaptureUseCase
            if (capture == null) {
                onCaptureError("Kamera sedang bersiap")
            } else {
                capture.targetRotation = resolveLockedTargetRotation(context, previewView, uiState.orientationMode)
                capture.takePicture(
                    cameraExecutor,
                    object : ImageCapture.OnImageCapturedCallback() {
                        override fun onCaptureSuccess(image: ImageProxy) {
                            try {
                                val buffer = image.planes[0].buffer
                                val bytes = ByteArray(buffer.remaining())
                                buffer.get(bytes)
                                val rotation = image.imageInfo.rotationDegrees
                                onPhotoCapturedBytes(bytes, rotation)
                            } catch (e: Exception) {
                                onCaptureError(e.localizedMessage ?: "Gagal membaca gambar")
                            } finally {
                                image.close()
                            }
                        }

                        override fun onError(exception: ImageCaptureException) {
                            onCaptureError(exception.localizedMessage ?: "Gagal mengambil foto")
                        }
                    }
                )
            }
        }

        bridge.onToggleVideoRecording = {
            val currentRec = activeRecording
            if (currentRec != null) {
                currentRec.stop()
                activeRecording = null
            } else {
                val vidCapture = videoCaptureUseCase
                if (vidCapture == null) {
                    onVideoFinished(null, "Perekam video belum siap")
                } else {
                    vidCapture.targetRotation = resolveLockedTargetRotation(context, previewView, uiState.orientationMode)
                    startMediaStoreRecording(
                        context = context,
                        videoCapture = vidCapture,
                        audioEnabled = uiState.audioEnabledForVideo,
                        onStarted = { rec ->
                            activeRecording = rec
                            onVideoStarted()
                        },
                        onFinalized = { uri, err ->
                            activeRecording = null
                            onVideoFinished(uri, err)
                        }
                    )
                }
            }
        }
        onDispose { }
    }

    val focusScale by animateFloatAsState(
        targetValue = if (showFocusRing) 1f else 1.35f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 420f),
        label = "focus_ring_scale"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(boundCamera, uiState.minZoomRatio, uiState.maxZoomRatio) {
                detectTransformGestures { _, _, zoom, _ ->
                    if (zoom != 1f) {
                        val currentZoom = boundCamera?.cameraInfo?.zoomState?.value?.zoomRatio ?: uiState.zoomRatio
                        val target = (currentZoom * zoom).coerceIn(uiState.minZoomRatio, uiState.maxZoomRatio)
                        boundCamera?.cameraControl?.setZoomRatio(target)
                        onZoomChanged(target)
                    }
                }
            }
            .pointerInput(boundCamera) {
                detectTapGestures { offset ->
                    val cam = boundCamera ?: return@detectTapGestures
                    focusPoint = offset
                    val factory = previewView.meteringPointFactory
                    val meteringPoint = factory.createPoint(offset.x, offset.y)
                    val action = FocusMeteringAction.Builder(meteringPoint)
                        .setAutoCancelDuration(3, TimeUnit.SECONDS)
                        .build()
                    cam.cameraControl.startFocusAndMetering(action)
                }
            }
    ) {
        AndroidView(
            factory = { previewView },
            modifier = Modifier.fillMaxSize()
        )

        // Fallback subtle color filter overlay for Android API 24-30 without RenderEffect
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            val fallbackTint = ColorMatrixHelper.fallbackPreviewOverlayColor(
                uiState.filterPreset,
                uiState.filterAdjustments
            )
            if (fallbackTint.alpha > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(fallbackTint)
                )
            }
        }

        // Animated amber tap-to-focus reticle
        val ringPx = with(density) { 68.dp.toPx() }
        AnimatedVisibility(
            visible = showFocusRing && focusPoint != null,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            focusPoint?.let { pt ->
                Box(
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                (pt.x - ringPx / 2f).roundToInt(),
                                (pt.y - ringPx / 2f).roundToInt()
                            )
                        }
                        .size(68.dp)
                        .scale(focusScale)
                        .border(1.8.dp, ShutterAmber, CircleShape)
                )
            }
        }
    }
}

private suspend fun <T> ListenableFuture<T>.awaitOnExecutor(executor: Executor): T =
    suspendCancellableCoroutine { cont ->
        addListener({
            if (!cont.isActive) return@addListener
            try {
                cont.resume(get())
            } catch (t: Throwable) {
                cont.resumeWithException(t)
            }
        }, executor)
    }

private fun mapFlashMode(mode: FlashMode): Int = when (mode) {
    FlashMode.AUTO -> ImageCapture.FLASH_MODE_AUTO
    FlashMode.ON -> ImageCapture.FLASH_MODE_ON
    FlashMode.OFF, FlashMode.TORCH -> ImageCapture.FLASH_MODE_OFF
}

@Suppress("DEPRECATION")
private fun resolveDisplayRotation(context: Context, previewView: PreviewView): Int {
    previewView.display?.rotation?.let { return it }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        runCatching { context.display?.rotation }.getOrNull()?.let { return it }
    }
    val wm = context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
    return runCatching { wm?.defaultDisplay?.rotation }.getOrNull() ?: Surface.ROTATION_0
}

private fun resolveLockedTargetRotation(
    context: Context,
    previewView: PreviewView,
    mode: ScreenOrientationMode
): Int {
    val displayRot = resolveDisplayRotation(context, previewView)
    return when (mode) {
        ScreenOrientationMode.PORTRAIT -> when (displayRot) {
            Surface.ROTATION_0, Surface.ROTATION_180 -> displayRot
            else -> Surface.ROTATION_0
        }
        ScreenOrientationMode.LANDSCAPE -> when (displayRot) {
            Surface.ROTATION_90, Surface.ROTATION_270 -> displayRot
            else -> Surface.ROTATION_90
        }
    }
}

@SuppressLint("MissingPermission")
private fun startMediaStoreRecording(
    context: Context,
    videoCapture: VideoCapture<Recorder>,
    audioEnabled: Boolean,
    onStarted: (Recording) -> Unit,
    onFinalized: (Uri?, String?) -> Unit
) {
    val fileName = "CapLensa_${SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())}.mp4"
    val contentValues = ContentValues().apply {
        put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
        put(MediaStore.MediaColumns.MIME_TYPE, "video/mp4")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/CapLensa")
        }
    }

    val mediaStoreOptions = MediaStoreOutputOptions.Builder(
        context.contentResolver,
        MediaStore.Video.Media.EXTERNAL_CONTENT_URI
    )
        .setContentValues(contentValues)
        .build()

    val hasAudioPerm = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.RECORD_AUDIO
    ) == PackageManager.PERMISSION_GRANTED

    val pendingRecording = videoCapture.output
        .prepareRecording(context, mediaStoreOptions)
        .apply {
            if (audioEnabled && hasAudioPerm) {
                withAudioEnabled()
            }
        }

    val recording = pendingRecording.start(ContextCompat.getMainExecutor(context)) { event ->
        when (event) {
            is VideoRecordEvent.Finalize -> {
                if (event.hasError()) {
                    onFinalized(null, "Rekaman selesai dengan kendala (${event.error})")
                } else {
                    onFinalized(event.outputResults.outputUri, null)
                }
            }
            else -> Unit
        }
    }
    onStarted(recording)
}
