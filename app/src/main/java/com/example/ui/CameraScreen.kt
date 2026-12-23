package com.example.ui

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.FlashAuto
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.NightlightRound
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.ScreenLockLandscape
import androidx.compose.material.icons.rounded.ScreenLockPortrait
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.model.ActiveSheet
import com.example.model.AspectRatioOption
import com.example.model.CameraUiState
import com.example.model.CaptureMode
import com.example.model.ColorFilterPreset
import com.example.model.FlashMode
import com.example.model.ScreenOrientationMode
import com.example.model.TimerDuration
import com.example.model.WatermarkTemplate
import androidx.compose.material3.ripple
import com.example.ui.components.CameraActionsBridge
import com.example.ui.components.CameraPreviewContainer
import com.example.ui.components.CameraSettingsSheet
import com.example.ui.components.FilterEditorSheet
import com.example.ui.components.FrostScreenCoverOverlay
import com.example.ui.components.LiveWatermarkOverlay
import com.example.ui.components.LogoWatermarkSheet
import com.example.ui.components.SmoothTransitions
import com.example.ui.components.StampEditorSheet
import com.example.ui.components.formatScreenCoverTimeoutLabel
import com.example.ui.components.tactileButtonFeel
import com.example.ui.components.tactileSurfaceClickable
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.CinemaCrimson
import com.example.ui.theme.GunmetalElevated
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.OpticalIce
import com.example.ui.theme.OpticalMuted
import com.example.ui.theme.ShutterAmber
import com.example.ui.theme.ShutterAmberContainer
import com.example.ui.theme.SlateOutline
import com.example.ui.theme.TelemetryEmerald
import com.example.ui.theme.TelemetryEmeraldContainer
import com.example.viewmodel.CameraViewModel
import com.example.viewmodel.UserManagementViewModel
import kotlinx.coroutines.delay
import java.util.Locale

private val FloatingGlassSurface = Color(0x9E0D1016)
private val FloatingGlassSurfaceStrong = Color(0xBA121620)
private val FloatingGlassBorder = Color(0x38FFFFFF)
private val FloatingGlassActiveSurface = Color(0xCC332204)

@Composable
fun CameraScreen(
    viewModel: CameraViewModel,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val hostView = LocalView.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val haptic = LocalHapticFeedback.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val cameraBridge = remember { CameraActionsBridge() }

    val isCameraVisible = uiState.activeSheet != ActiveSheet.GALLERY_PREVIEW &&
        uiState.activeSheet != ActiveSheet.USER_MANAGEMENT
    val isCameraSensorActive = isCameraVisible && !uiState.isScreenCoverVisible

    // Track user touch activity so the configurable full-screen cover triggers cleanly after idle timeout
    var lastInteractionToken by remember { mutableLongStateOf(0L) }
    LaunchedEffect(
        uiState.screenCoverTimeoutSeconds,
        uiState.isScreenCoverVisible,
        uiState.activeSheet,
        uiState.isRecordingVideo,
        uiState.activeCountdownSeconds,
        lastInteractionToken
    ) {
        val timeoutSec = uiState.screenCoverTimeoutSeconds
        if (timeoutSec > 0 &&
            !uiState.isScreenCoverVisible &&
            uiState.activeSheet == ActiveSheet.NONE &&
            !uiState.isRecordingVideo &&
            uiState.activeCountdownSeconds == 0
        ) {
            delay(timeoutSec * 1000L)
            viewModel.showScreenCover()
        }
    }

    val needsClockTick = isCameraVisible && (!uiState.isScreenCoverVisible || uiState.screenCoverShowClock)

    // Pause 1-second clock ticker when app is backgrounded or full-screen overlay doesn't show clock (battery saving)
    DisposableEffect(lifecycleOwner, needsClockTick) {
        val syncClock: () -> Unit = {
            val isResumed = lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
            viewModel.setClockActive(isResumed && needsClockTick)
        }
        syncClock()
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START, Lifecycle.Event.ON_RESUME -> viewModel.setClockActive(needsClockTick)
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> viewModel.setClockActive(false)
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            viewModel.setClockActive(false)
        }
    }

    // Keep screen awake only while viewfinder or animated cover is visible (or recording video)
    // Using View.keepScreenOn avoids extra synchronous WindowManager relayout/SurfaceSyncGroup transactions.
    val shouldKeepAwake = isCameraVisible && (uiState.keepScreenOn || uiState.isRecordingVideo)
    DisposableEffect(shouldKeepAwake, hostView) {
        hostView.keepScreenOn = shouldKeepAwake
        onDispose {
            hostView.keepScreenOn = false
        }
    }

    // Strictly lock Activity orientation to user-chosen Portrait or Landscape (no auto-rotation)
    LaunchedEffect(uiState.orientationMode, context) {
        val targetOrientation = when (uiState.orientationMode) {
            ScreenOrientationMode.PORTRAIT -> ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            ScreenOrientationMode.LANDSCAPE -> ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        }
        context.findHostActivity()?.let { act ->
            if (act.requestedOrientation != targetOrientation) {
                act.requestedOrientation = targetOrientation
            }
        }
    }

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        hasCameraPermission = results[Manifest.permission.CAMERA] == true ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        // Proceed to record whether audio was granted or video-only
        cameraBridge.toggleVideoRecording()
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val granted = results[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            results[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            viewModel.fetchGpsLocation()
        } else {
            val deniedMsg = if (uiState.canEditTimeAndLocation) {
                "Izin lokasi ditolak — gunakan lokasi manual"
            } else {
                "Izin lokasi ditolak — aktifkan izin GPS untuk menampilkan lokasi"
            }
            viewModel.showBanner(deniedMsg, isSuccess = false)
        }
    }

    val logoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.importCustomLogoFromUri(uri)
        }
    }

    // Automatically request camera permission on first launch for instant camera readiness
    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            val perms = buildList {
                add(Manifest.permission.CAMERA)
                if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P) {
                    add(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                }
            }
            cameraPermissionLauncher.launch(perms.toTypedArray())
        } else {
            val hasLoc = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
                PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
                PackageManager.PERMISSION_GRANTED
            if (hasLoc && uiState.watermark.coordinatesText.isBlank()) {
                viewModel.fetchGpsLocation()
            }
        }
    }

    BackHandler(
        enabled = uiState.isScreenCoverVisible ||
            uiState.activeSheet != ActiveSheet.NONE ||
            uiState.activeCountdownSeconds > 0
    ) {
        when {
            uiState.isScreenCoverVisible -> {
                lastInteractionToken++
                viewModel.dismissScreenCover()
            }
            uiState.activeCountdownSeconds > 0 -> viewModel.cancelCountdown()
            else -> viewModel.closeSheet()
        }
    }

    if (!hasCameraPermission) {
        CameraPermissionGate(
            onRequestPermission = {
                val perms = buildList {
                    add(Manifest.permission.CAMERA)
                    if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P) {
                        add(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                    }
                }
                cameraPermissionLauncher.launch(perms.toTypedArray())
            }
        )
        return
    }

    val onShutterAction: () -> Unit = {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        if (uiState.captureMode == CaptureMode.PHOTO) {
            viewModel.requestPhotoCapture {
                cameraBridge.capturePhoto()
            }
        } else {
            if (uiState.isRecordingVideo) {
                cameraBridge.toggleVideoRecording()
            } else {
                val hasAudio = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.RECORD_AUDIO
                ) == PackageManager.PERMISSION_GRANTED
                if (uiState.audioEnabledForVideo && !hasAudio) {
                    audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                } else {
                    cameraBridge.toggleVideoRecording()
                }
            }
        }
    }

    // Preserve the single CameraPreviewContainer + PreviewView instance across Portrait/Landscape switches
    // so orientation changes never tear down or rebind CameraX during a SurfaceSyncGroup window sync.
    val sharedViewfinder = remember {
        movableContentOf<CameraUiState, Boolean, Boolean, Modifier> { state, landscape, cameraActive, stageModifier ->
            CameraViewfinderStage(
                uiState = state,
                isLandscape = landscape,
                isCameraActive = cameraActive,
                cameraBridge = cameraBridge,
                onZoomChanged = viewModel::setZoomRatio,
                onZoomBoundsDetected = viewModel::updateZoomBounds,
                onHardwareNightSupportDetected = viewModel::updateHardwareNightSupport,
                onPhotoCapturedBytes = viewModel::onPhotoCapturedBytes,
                onCaptureError = viewModel::onCaptureFailed,
                onVideoStarted = viewModel::onVideoRecordingStarted,
                onVideoFinished = viewModel::onVideoRecordingFinished,
                onTapStamp = { viewModel.openSheet(ActiveSheet.STAMP_EDITOR) },
                onTapLogo = { viewModel.openSheet(ActiveSheet.LOGO_EDITOR) },
                onDragStamp = viewModel::onDragStampPosition,
                onDragLogo = viewModel::onDragLogoPosition,
                onCancelCountdown = viewModel::cancelCountdown,
                modifier = stageModifier
            )
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        if (event.changes.any { it.pressed }) {
                            lastInteractionToken++
                        }
                    }
                }
            }
    ) {
        val isLandscape = maxWidth > maxHeight

        // Layer 0: Full-canvas Camera Viewfinder (edge-to-edge when Full Layar is ON, centered framed ratio when OFF)
        sharedViewfinder(
            uiState,
            isLandscape,
            isCameraSensorActive,
            Modifier.fillMaxSize()
        )

        // Layer 1 & 2: Subtle translucent edge scrims + Floating Frosted-Glass Controls
        if (isLandscape) {
            // Subtle Left & Right horizontal scrims for legibility over bright scenes
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .fillMaxHeight()
                    .width(120.dp)
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(Color(0x96000000), Color.Transparent)
                        )
                    )
            )
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .fillMaxHeight()
                    .width(128.dp)
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(Color.Transparent, Color(0x9E000000))
                        )
                    )
            )

            // Floating Left Instrument Rail
            LandscapeLeftInstrumentRail(
                uiState = uiState,
                onCycleFlash = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    viewModel.cycleFlashMode()
                },
                onToggleNight = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    viewModel.toggleNightMode()
                },
                onCycleTimer = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    viewModel.cycleTimerDuration()
                },
                onToggleOrientation = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    viewModel.toggleOrientationMode()
                },
                onOpenSettings = { viewModel.openSheet(ActiveSheet.CAMERA_SETTINGS) },
                onOpenStampEditor = { viewModel.openSheet(ActiveSheet.STAMP_EDITOR) },
                onOpenFilterEditor = { viewModel.openSheet(ActiveSheet.FILTER_EDITOR) },
                onOpenLogoEditor = { viewModel.openSheet(ActiveSheet.LOGO_EDITOR) },
                onToggleVideoAudio = { viewModel.toggleVideoAudio() },
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .safeDrawingPadding()
                    .padding(start = 6.dp, top = 4.dp, bottom = 4.dp)
                    .width(88.dp)
                    .fillMaxHeight()
            )

            // Floating Bottom-Center Zoom Pill
            ZoomControlBar(
                currentZoom = uiState.zoomRatio,
                minZoom = uiState.minZoomRatio,
                maxZoom = uiState.maxZoomRatio,
                onSelectZoom = viewModel::setZoomRatio,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 12.dp)
            )

            // Floating Right Capture Rail
            LandscapeRightCaptureRail(
                uiState = uiState,
                onSelectMode = { mode ->
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    viewModel.setCaptureMode(mode)
                },
                onShutterPressed = onShutterAction,
                onFlipCamera = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    viewModel.toggleCameraLens()
                },
                onOpenGallery = { viewModel.openSheet(ActiveSheet.GALLERY_PREVIEW) },
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .safeDrawingPadding()
                    .padding(end = 6.dp, top = 4.dp, bottom = 4.dp)
                    .width(102.dp)
                    .fillMaxHeight()
            )
        } else {
            // Subtle Top & Bottom vertical scrims so floating controls stay crisp over any lighting
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .height(126.dp)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color(0x94000000), Color.Transparent)
                        )
                    )
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(296.dp)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color(0xBA000000))
                        )
                    )
            )

            // 1. Floating Top Precision Instrument Bar
            TopInstrumentBar(
                uiState = uiState,
                onCycleFlash = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    viewModel.cycleFlashMode()
                },
                onToggleNight = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    viewModel.toggleNightMode()
                },
                onCycleTimer = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    viewModel.cycleTimerDuration()
                },
                onToggleOrientation = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    viewModel.toggleOrientationMode()
                },
                onOpenSettings = { viewModel.openSheet(ActiveSheet.CAMERA_SETTINGS) },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
                    .statusBarsPadding()
                    .displayCutoutPadding()
            )

            // 2. Floating Bottom Precision Control Dock (including Zoom Pill above Quick Tool Chips)
            BottomControlDock(
                uiState = uiState,
                onSelectZoom = viewModel::setZoomRatio,
                onSelectMode = { mode ->
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    viewModel.setCaptureMode(mode)
                },
                onOpenStampEditor = { viewModel.openSheet(ActiveSheet.STAMP_EDITOR) },
                onOpenFilterEditor = { viewModel.openSheet(ActiveSheet.FILTER_EDITOR) },
                onOpenLogoEditor = { viewModel.openSheet(ActiveSheet.LOGO_EDITOR) },
                onOpenSettings = { viewModel.openSheet(ActiveSheet.CAMERA_SETTINGS) },
                onToggleVideoAudio = { viewModel.toggleVideoAudio() },
                onShutterPressed = onShutterAction,
                onFlipCamera = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    viewModel.toggleCameraLens()
                },
                onOpenGallery = { viewModel.openSheet(ActiveSheet.GALLERY_PREVIEW) },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
                    .navigationBarsPadding()
                    .displayCutoutPadding()
            )
        }

        // Full-Screen In-App Gallery Grid Screen
        AnimatedVisibility(
            visible = uiState.activeSheet == ActiveSheet.GALLERY_PREVIEW,
            enter = SmoothTransitions.screenEnter,
            exit = SmoothTransitions.screenExit,
            modifier = Modifier.fillMaxSize()
        ) {
            GalleryGridScreen(
                items = uiState.recentMedia,
                markedMediaUris = uiState.markedMediaUris,
                isLoading = uiState.isLoadingMedia,
                onRefresh = viewModel::refreshRecentMedia,
                onToggleMarkMedia = viewModel::toggleMarkMedia,
                onSetMarkedBatch = viewModel::setMarkedForMedia,
                onDeleteItem = viewModel::deleteMediaItem,
                onDeleteItems = viewModel::deleteMediaItems,
                onSaveEditedPhoto = viewModel::saveEditedPhoto,
                onBack = viewModel::closeSheet
            )
        }

        // Full-Screen Super User Management Screen ("Pengaturan User")
        AnimatedVisibility(
            visible = uiState.isSuperUser && uiState.activeSheet == ActiveSheet.USER_MANAGEMENT,
            enter = SmoothTransitions.screenEnter,
            exit = SmoothTransitions.screenExit,
            modifier = Modifier.fillMaxSize()
        ) {
            val userMgmtViewModel: UserManagementViewModel = viewModel(
                key = "super_user_mgmt_${uiState.userEmail}"
            )
            UserManagementScreen(
                viewModel = userMgmtViewModel,
                onBack = viewModel::closeSheet
            )
        }

        // Floating Telemetry Status Toast Banner
        AnimatedVisibility(
            visible = uiState.statusBannerMessage != null,
            enter = slideInVertically { -it } + fadeIn(),
            exit = slideOutVertically { -it } + fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .displayCutoutPadding()
                .padding(top = if (isLandscape) 12.dp else 62.dp, start = 20.dp, end = 20.dp)
        ) {
            uiState.statusBannerMessage?.let { msg ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(
                            if (uiState.statusBannerIsSuccess) TelemetryEmeraldContainer.copy(alpha = 0.96f)
                            else GunmetalElevated.copy(alpha = 0.96f)
                        )
                        .border(
                            1.dp,
                            if (uiState.statusBannerIsSuccess) TelemetryEmerald else ShutterAmber,
                            CircleShape
                        )
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = if (uiState.statusBannerIsSuccess) Icons.Rounded.CheckCircle else Icons.Rounded.Info,
                        contentDescription = null,
                        tint = if (uiState.statusBannerIsSuccess) TelemetryEmerald else ShutterAmber,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.labelLarge,
                        color = OpticalIce
                    )
                }
            }
        }

        // Full-Screen Animated Screen Cover Overlay (6 Themes + Configurable Timeout, Speed & Intensity)
        FrostScreenCoverOverlay(
            visible = uiState.isScreenCoverVisible,
            theme = uiState.screenCoverTheme,
            speed = uiState.screenCoverSpeed,
            intensity = uiState.screenCoverIntensity,
            showClock = uiState.screenCoverShowClock,
            liveDateTime = uiState.liveFormattedDateTime,
            timeoutLabel = formatScreenCoverTimeoutLabel(uiState.screenCoverTimeoutSeconds),
            onDismiss = {
                lastInteractionToken++
                viewModel.dismissScreenCover()
            }
        )
    }

    // Active Studio Sheets & Gallery Dialog
    when (uiState.activeSheet) {
        ActiveSheet.STAMP_EDITOR -> {
            StampEditorSheet(
                watermark = uiState.watermark,
                liveFormattedDateTime = uiState.liveFormattedDateTime,
                isFetchingGps = uiState.isFetchingGps,
                canEditTimeAndLocation = uiState.canEditTimeAndLocation,
                onDismiss = viewModel::closeSheet,
                onSelectTemplate = viewModel::setWatermarkTemplate,
                onSelectPosition = viewModel::setStampPosition,
                onUpdateWatermark = viewModel::updateWatermark,
                onToggleAutoTime = viewModel::toggleAutoTime,
                onPickManualDateMillis = viewModel::setManualDateMillis,
                onPickManualTime = { h, m -> viewModel.setManualTime(h, m) },
                onSelectDateFormat = viewModel::setDateFormatStyle,
                onRequestGpsLocation = {
                    val hasLoc = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.ACCESS_FINE_LOCATION
                    ) == PackageManager.PERMISSION_GRANTED ||
                        ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                        ) == PackageManager.PERMISSION_GRANTED
                    if (hasLoc) {
                        viewModel.fetchGpsLocation()
                    } else {
                        locationPermissionLauncher.launch(
                            arrayOf(
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION
                            )
                        )
                    }
                },
                onSaveLocationPreset = viewModel::addSavedLocation,
                onRemoveLocationPreset = viewModel::removeSavedLocation
            )
        }

        ActiveSheet.FILTER_EDITOR -> {
            FilterEditorSheet(
                selectedPreset = uiState.filterPreset,
                adjustments = uiState.filterAdjustments,
                onDismiss = viewModel::closeSheet,
                onSelectPreset = viewModel::selectFilterPreset,
                onUpdateAdjustments = viewModel::updateFilterAdjustments,
                onReset = viewModel::resetFilters
            )
        }

        ActiveSheet.LOGO_EDITOR -> {
            LogoWatermarkSheet(
                logoConfig = uiState.logoConfig,
                onDismiss = viewModel::closeSheet,
                onUpdateLogo = viewModel::updateLogoConfig,
                onPickCustomLogoImage = {
                    logoPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                }
            )
        }

        ActiveSheet.CAMERA_SETTINGS -> {
            CameraSettingsSheet(
                userEmail = uiState.userEmail,
                userDisplayName = uiState.userDisplayName,
                isSuperUser = uiState.isSuperUser,
                orientationMode = uiState.orientationMode,
                photoResolution = uiState.photoResolution,
                photoFormat = uiState.photoFormat,
                videoQuality = uiState.videoQuality,
                videoCodec = uiState.videoCodec,
                aspectRatio = uiState.aspectRatio,
                fullScreenCamera = uiState.fullScreenCamera,
                screenCoverTimeoutSeconds = uiState.screenCoverTimeoutSeconds,
                screenCoverTheme = uiState.screenCoverTheme,
                screenCoverSpeed = uiState.screenCoverSpeed,
                screenCoverIntensity = uiState.screenCoverIntensity,
                screenCoverShowClock = uiState.screenCoverShowClock,
                showGridLines = uiState.showGridLines,
                keepScreenOn = uiState.keepScreenOn,
                audioEnabledForVideo = uiState.audioEnabledForVideo,
                onDismiss = viewModel::closeSheet,
                onSelectOrientationMode = viewModel::setOrientationMode,
                onSelectPhotoResolution = viewModel::setPhotoResolution,
                onSelectPhotoFormat = viewModel::setPhotoFormat,
                onSelectVideoQuality = viewModel::setVideoQuality,
                onSelectVideoCodec = viewModel::setVideoCodec,
                onSelectAspectRatio = viewModel::setAspectRatio,
                onToggleFullScreenCamera = viewModel::toggleFullScreenCamera,
                onSelectScreenCoverTimeout = { sec ->
                    lastInteractionToken++
                    viewModel.setScreenCoverTimeoutSeconds(sec)
                },
                onSelectScreenCoverTheme = viewModel::setScreenCoverTheme,
                onSelectScreenCoverSpeed = viewModel::setScreenCoverSpeed,
                onChangeScreenCoverIntensity = viewModel::setScreenCoverIntensity,
                onToggleScreenCoverShowClock = viewModel::toggleScreenCoverShowClock,
                onPreviewScreenCover = viewModel::previewScreenCoverNow,
                onToggleGrid = viewModel::toggleGridLines,
                onToggleKeepScreenOn = viewModel::toggleKeepScreenOn,
                onToggleVideoAudio = viewModel::toggleVideoAudio,
                onOpenUserManagement = { viewModel.openSheet(ActiveSheet.USER_MANAGEMENT) },
                onSignOut = onSignOut
            )
        }

        ActiveSheet.GALLERY_PREVIEW,
        ActiveSheet.USER_MANAGEMENT,
        ActiveSheet.NONE -> Unit
    }
}

@Composable
private fun TopInstrumentBar(
    uiState: CameraUiState,
    onCycleFlash: () -> Unit,
    onToggleNight: () -> Unit,
    onCycleTimer: () -> Unit,
    onToggleOrientation: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val flashIcon = when (uiState.flashMode) {
        FlashMode.AUTO -> Icons.Rounded.FlashAuto
        FlashMode.ON -> Icons.Rounded.FlashOn
        FlashMode.OFF -> Icons.Rounded.FlashOff
        FlashMode.TORCH -> Icons.Rounded.FlashlightOn
    }
    val flashActive = uiState.flashMode != FlashMode.OFF

    Row(
        modifier = modifier.padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        InstrumentIconButton(
            icon = flashIcon,
            label = uiState.flashMode.label,
            isActive = flashActive,
            contentDescription = "Flash ${uiState.flashMode.label}",
            onClick = onCycleFlash,
            modifier = Modifier.testTag("flash_toggle_button")
        )

        InstrumentIconButton(
            icon = Icons.Rounded.NightlightRound,
            label = "Malam",
            isActive = uiState.nightModeEnabled,
            contentDescription = "Mode malam",
            onClick = onToggleNight,
            modifier = Modifier.testTag("night_mode_button")
        )

        InstrumentIconButton(
            icon = Icons.Rounded.Timer,
            label = if (uiState.timerDuration == TimerDuration.OFF) "Timer" else uiState.timerDuration.label,
            isActive = uiState.timerDuration != TimerDuration.OFF,
            contentDescription = "Timer otomatis",
            onClick = onCycleTimer,
            modifier = Modifier.testTag("timer_toggle_button")
        )

        InstrumentIconButton(
            icon = if (uiState.orientationMode == ScreenOrientationMode.PORTRAIT) {
                Icons.Rounded.ScreenLockPortrait
            } else {
                Icons.Rounded.ScreenLockLandscape
            },
            label = if (uiState.orientationMode == ScreenOrientationMode.PORTRAIT) "Potret" else "Lanskap",
            isActive = uiState.orientationMode == ScreenOrientationMode.LANDSCAPE,
            contentDescription = "Ganti mode potret atau landscape",
            onClick = onToggleOrientation,
            modifier = Modifier.testTag("orientation_mode_toggle_button")
        )

        // Floating Resolution & Format telemetry pill
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .height(48.dp)
                .tactileSurfaceClickable(
                    shape = RoundedCornerShape(16.dp),
                    backgroundColor = FloatingGlassSurfaceStrong,
                    borderColor = FloatingGlassBorder,
                    pressScale = 0.88f,
                    pressTranslateY = 3.5.dp,
                    restElevation = 6.dp,
                    onClick = onOpenSettings
                )
                .padding(horizontal = 10.dp)
                .testTag("resolution_settings_button")
        ) {
            Icon(
                imageVector = Icons.Rounded.Tune,
                contentDescription = "Pengaturan resolusi",
                tint = ShutterAmber,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = if (uiState.captureMode == CaptureMode.PHOTO) {
                    "${uiState.photoResolution.label} • ${uiState.photoFormat.badge}"
                } else {
                    "${uiState.videoQuality.label} • ${uiState.videoCodec.badge}"
                },
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                color = OpticalIce
            )
        }
    }
}

@Composable
private fun InstrumentIconButton(
    icon: ImageVector,
    label: String,
    isActive: Boolean,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val iconTint by animateColorAsState(
        targetValue = if (isActive) ShutterAmber else OpticalIce,
        animationSpec = tween(160, easing = FastOutSlowInEasing),
        label = "instrument_icon_tint"
    )
    val labelTint by animateColorAsState(
        targetValue = if (isActive) ShutterAmber else OpticalIce.copy(alpha = 0.84f),
        animationSpec = tween(160, easing = FastOutSlowInEasing),
        label = "instrument_label_tint"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .size(width = 50.dp, height = 48.dp)
            .tactileSurfaceClickable(
                shape = RoundedCornerShape(16.dp),
                backgroundColor = if (isActive) FloatingGlassActiveSurface else FloatingGlassSurface,
                borderColor = if (isActive) ShutterAmber.copy(alpha = 0.85f) else FloatingGlassBorder,
                pressScale = 0.83f,
                pressTranslateY = 3.5.dp,
                restElevation = 6.dp,
                onClick = onClick
            )
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = iconTint,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = label,
            fontSize = 9.sp,
            fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
            color = labelTint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ZoomControlBar(
    currentZoom: Float,
    minZoom: Float,
    maxZoom: Float,
    onSelectZoom: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val stops = remember(minZoom, maxZoom) {
        buildList {
            if (minZoom < 0.85f) add(0.6f)
            add(1.0f)
            if (maxZoom >= 2.0f) add(2.0f)
            if (maxZoom >= 4.0f) add(4.0f)
        }
    }
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .shadow(
                elevation = 6.dp,
                shape = CircleShape,
                ambientColor = Color.Black.copy(alpha = 0.65f),
                spotColor = Color.Black.copy(alpha = 0.8f),
                clip = false
            )
            .clip(CircleShape)
            .background(FloatingGlassSurfaceStrong)
            .border(1.dp, FloatingGlassBorder, CircleShape)
            .padding(horizontal = 6.dp, vertical = 4.dp)
    ) {
        stops.forEach { stop ->
            val isNear = kotlin.math.abs(currentZoom - stop) < 0.25f
            val label = if (stop < 1f) String.format(Locale.US, "%.1fx", stop) else "${stop.toInt()}x"
            val textColor by animateColorAsState(
                targetValue = if (isNear) ObsidianBlack else OpticalIce,
                animationSpec = tween(150),
                label = "zoom_text_color"
            )
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(34.dp)
                    .tactileSurfaceClickable(
                        shape = CircleShape,
                        backgroundColor = if (isNear) ShutterAmber else Color.Transparent,
                        borderColor = if (isNear) ShutterAmber else Color.Transparent,
                        pressScale = 0.80f,
                        pressTranslateY = 2.5.dp,
                        restElevation = if (isNear) 4.dp else 0.dp,
                        onClick = { onSelectZoom(stop) }
                    )
                    .testTag("zoom_stop_${label.replace('.', '_')}")
            ) {
                Text(
                    text = label,
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    color = textColor
                )
            }
        }
    }
}

@Composable
private fun BottomControlDock(
    uiState: CameraUiState,
    onSelectZoom: (Float) -> Unit,
    onSelectMode: (CaptureMode) -> Unit,
    onOpenStampEditor: () -> Unit,
    onOpenFilterEditor: () -> Unit,
    onOpenLogoEditor: () -> Unit,
    onOpenSettings: () -> Unit,
    onToggleVideoAudio: () -> Unit,
    onShutterPressed: () -> Unit,
    onFlipCamera: () -> Unit,
    onOpenGallery: () -> Unit,
    modifier: Modifier = Modifier
) {
    var flipDegrees by remember { mutableFloatStateOf(0f) }
    val animatedFlip by animateFloatAsState(
        targetValue = flipDegrees,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 300f),
        label = "flip_camera_rotation"
    )

    Column(
        modifier = modifier
            .padding(top = 6.dp, bottom = 14.dp, start = 14.dp, end = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Floating Quick Zoom Pill (positioned cleanly above tool chips so it never overlaps the watermark stamp)
        ZoomControlBar(
            currentZoom = uiState.zoomRatio,
            minZoom = uiState.minZoomRatio,
            maxZoom = uiState.maxZoomRatio,
            onSelectZoom = onSelectZoom
        )

        // Quick Studio Tool Strip (Stamp, Color Filter, Custom Logo / Video Audio)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (uiState.captureMode == CaptureMode.PHOTO) {
                QuickToolChip(
                    icon = Icons.Rounded.Schedule,
                    title = "Stempel",
                    subtitle = if (uiState.watermark.template == WatermarkTemplate.NONE) "Mati" else uiState.watermark.template.label,
                    isActive = uiState.watermark.template != WatermarkTemplate.NONE,
                    onClick = onOpenStampEditor,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("open_stamp_editor_button")
                )
                QuickToolChip(
                    icon = Icons.Rounded.AutoAwesome,
                    title = "Filter",
                    subtitle = uiState.filterPreset.label,
                    isActive = uiState.filterPreset != ColorFilterPreset.NORMAL || !uiState.filterAdjustments.isDefault,
                    onClick = onOpenFilterEditor,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("open_filter_editor_button")
                )
                QuickToolChip(
                    icon = Icons.Rounded.Verified,
                    title = "Logo",
                    subtitle = if (uiState.logoConfig.enabled) "Aktif" else "Mati",
                    isActive = uiState.logoConfig.enabled,
                    onClick = onOpenLogoEditor,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("open_logo_editor_button")
                )
            } else {
                QuickToolChip(
                    icon = Icons.Rounded.AutoAwesome,
                    title = "Filter",
                    subtitle = uiState.filterPreset.label,
                    isActive = uiState.filterPreset != ColorFilterPreset.NORMAL || !uiState.filterAdjustments.isDefault,
                    onClick = onOpenFilterEditor,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("open_filter_editor_button")
                )
                QuickToolChip(
                    icon = if (uiState.audioEnabledForVideo) Icons.Rounded.Mic else Icons.Rounded.MicOff,
                    title = "Audio Mic",
                    subtitle = if (uiState.audioEnabledForVideo) "Aktif" else "Bisu",
                    isActive = uiState.audioEnabledForVideo,
                    onClick = onToggleVideoAudio,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("toggle_video_audio_button")
                )
                QuickToolChip(
                    icon = Icons.Rounded.Badge,
                    title = "Kualitas",
                    subtitle = uiState.videoQuality.label,
                    isActive = true,
                    onClick = onOpenSettings,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("video_quality_quick_chip")
                )
            }
        }

        // Floating Photo / Video Mode Switcher
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .shadow(
                    elevation = 6.dp,
                    shape = CircleShape,
                    ambientColor = Color.Black.copy(alpha = 0.65f),
                    spotColor = Color.Black.copy(alpha = 0.8f),
                    clip = false
                )
                .clip(CircleShape)
                .background(FloatingGlassSurfaceStrong)
                .border(1.dp, FloatingGlassBorder, CircleShape)
                .padding(4.dp)
        ) {
            CaptureMode.entries.forEach { mode ->
                val selected = uiState.captureMode == mode
                val textColor by animateColorAsState(
                    targetValue = if (selected) ObsidianBlack else OpticalIce.copy(alpha = 0.85f),
                    animationSpec = tween(160),
                    label = "mode_label_color"
                )
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .tactileSurfaceClickable(
                            shape = CircleShape,
                            backgroundColor = if (selected) ShutterAmber else Color.Transparent,
                            borderColor = Color.Transparent,
                            enabled = !uiState.isRecordingVideo,
                            pressScale = 0.87f,
                            pressTranslateY = 2.5.dp,
                            restElevation = if (selected) 3.dp else 0.dp,
                            onClick = { onSelectMode(mode) }
                        )
                        .padding(horizontal = 22.dp, vertical = 7.dp)
                        .testTag("mode_${mode.name.lowercase()}_button")
                ) {
                    Text(
                        text = mode.label,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = textColor
                    )
                }
            }
        }

        // Primary Floating Capture Row: Gallery Thumbnail | Tactile Shutter | Flip Camera
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Floating Gallery Preview Thumbnail
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(54.dp)
                    .tactileSurfaceClickable(
                        shape = CircleShape,
                        backgroundColor = FloatingGlassSurfaceStrong,
                        borderColor = if (uiState.latestCapturedUri != null) ShutterAmber else FloatingGlassBorder,
                        borderWidth = 1.5.dp,
                        pressScale = 0.82f,
                        pressTranslateY = 4.dp,
                        restElevation = 7.dp,
                        onClick = onOpenGallery
                    )
                    .testTag("open_gallery_button")
            ) {
                if (uiState.latestCapturedUri != null) {
                    AsyncImage(
                        model = uiState.latestCapturedUri,
                        contentDescription = "Foto terbaru di galeri",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.PhotoLibrary,
                        contentDescription = "Buka galeri",
                        tint = OpticalIce,
                        modifier = Modifier.size(24.dp)
                    )
                }
                if (uiState.pendingSaveCount > 0) {
                    CircularProgressIndicator(
                        color = ShutterAmber,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(52.dp)
                    )
                }
            }

            // Center Floating Tactile Mechanical Shutter Button
            ShutterButton(
                isVideoMode = uiState.captureMode == CaptureMode.VIDEO,
                isRecording = uiState.isRecordingVideo,
                isFlashing = uiState.isShutterFlashing,
                onClick = onShutterPressed,
                modifier = Modifier.testTag("shutter_button")
            )

            // Floating Flip Camera Lens Button
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(54.dp)
                    .tactileSurfaceClickable(
                        shape = CircleShape,
                        backgroundColor = FloatingGlassSurfaceStrong,
                        borderColor = FloatingGlassBorder,
                        borderWidth = 1.2.dp,
                        enabled = !uiState.isRecordingVideo,
                        pressScale = 0.82f,
                        pressTranslateY = 4.dp,
                        restElevation = 7.dp,
                        onClick = {
                            flipDegrees += 180f
                            onFlipCamera()
                        }
                    )
                    .testTag("flip_camera_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Cameraswitch,
                    contentDescription = "Ganti kamera depan atau belakang",
                    tint = OpticalIce,
                    modifier = Modifier
                        .size(26.dp)
                        .rotate(animatedFlip)
                )
            }
        }
    }
}

@Composable
private fun QuickToolChip(
    icon: ImageVector,
    title: String,
    subtitle: String,
    isActive: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accentColor by animateColorAsState(
        targetValue = if (isActive) ShutterAmber else OpticalIce.copy(alpha = 0.84f),
        animationSpec = tween(160),
        label = "quick_chip_accent"
    )
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .height(48.dp)
            .tactileSurfaceClickable(
                shape = RoundedCornerShape(16.dp),
                backgroundColor = if (isActive) FloatingGlassActiveSurface else FloatingGlassSurface,
                borderColor = if (isActive) ShutterAmber.copy(alpha = 0.85f) else FloatingGlassBorder,
                borderWidth = 1.dp,
                pressScale = 0.88f,
                pressTranslateY = 4.dp,
                restElevation = 6.dp,
                onClick = onClick
            )
            .padding(horizontal = 10.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = accentColor,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(7.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = OpticalIce,
                maxLines = 1
            )
            Text(
                text = subtitle,
                fontSize = 9.5.sp,
                color = accentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun CameraViewfinderStage(
    uiState: CameraUiState,
    isLandscape: Boolean,
    isCameraActive: Boolean,
    cameraBridge: CameraActionsBridge,
    onZoomChanged: (Float) -> Unit,
    onZoomBoundsDetected: (Float, Float) -> Unit,
    onHardwareNightSupportDetected: (Boolean) -> Unit,
    onPhotoCapturedBytes: (ByteArray, Int) -> Unit,
    onCaptureError: (String) -> Unit,
    onVideoStarted: () -> Unit,
    onVideoFinished: (android.net.Uri?, String?) -> Unit,
    onTapStamp: () -> Unit,
    onTapLogo: () -> Unit,
    onDragStamp: (Float, Float) -> Unit,
    onDragLogo: (Float, Float) -> Unit,
    onCancelCountdown: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isEdgeToEdge = uiState.fullScreenCamera || uiState.aspectRatio == AspectRatioOption.RATIO_FULL
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    val stageContainerModifier = if (isEdgeToEdge) {
        modifier
    } else if (isLandscape) {
        modifier
            .safeDrawingPadding()
            .padding(start = 98.dp, end = 112.dp, top = 8.dp, bottom = 58.dp)
    } else {
        modifier
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(top = 68.dp, bottom = 256.dp, start = 8.dp, end = 8.dp)
    }

    BoxWithConstraints(
        contentAlignment = Alignment.Center,
        modifier = stageContainerModifier
    ) {
        val frameModifier = if (isEdgeToEdge) {
            Modifier.fillMaxSize()
        } else {
            val aspectFloat = when (uiState.aspectRatio) {
                AspectRatioOption.RATIO_FULL -> if (maxHeight > 0.dp) maxWidth / maxHeight else 1f
                AspectRatioOption.RATIO_4_3 -> if (isLandscape) 4f / 3f else 3f / 4f
                AspectRatioOption.RATIO_16_9 -> if (isLandscape) 16f / 9f else 9f / 16f
                AspectRatioOption.RATIO_1_1 -> 1f
            }
            val containerAspect = if (maxHeight > 0.dp) maxWidth / maxHeight else aspectFloat
            val sizedModifier = if (containerAspect > aspectFloat) {
                Modifier
                    .fillMaxHeight()
                    .aspectRatio(aspectFloat)
            } else {
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(aspectFloat)
            }
            val cornerShape = RoundedCornerShape(if (isLandscape) 16.dp else 20.dp)
            sizedModifier
                .clip(cornerShape)
                .border(1.dp, SlateOutline.copy(alpha = 0.7f), cornerShape)
        }

        val overlaySafePadding = if (isEdgeToEdge) {
            if (isLandscape) {
                PaddingValues(
                    start = 104.dp,
                    end = 116.dp,
                    top = 8.dp,
                    bottom = navBottom + 58.dp
                )
            } else {
                PaddingValues(
                    top = statusTop + 72.dp,
                    bottom = navBottom + 258.dp,
                    start = 4.dp,
                    end = 4.dp
                )
            }
        } else {
            PaddingValues(0.dp)
        }

        Box(
            modifier = frameModifier.background(CarbonSurface)
        ) {
            CameraPreviewContainer(
                uiState = uiState,
                bridge = cameraBridge,
                onZoomChanged = onZoomChanged,
                onZoomBoundsDetected = onZoomBoundsDetected,
                onHardwareNightSupportDetected = onHardwareNightSupportDetected,
                onPhotoCapturedBytes = onPhotoCapturedBytes,
                onCaptureError = onCaptureError,
                onVideoStarted = onVideoStarted,
                onVideoFinished = onVideoFinished,
                isCameraActive = isCameraActive
            )

            // Optional 3x3 Rule of Thirds Grid
            if (uiState.showGridLines) {
                CompositionGridOverlay(modifier = Modifier.fillMaxSize())
            }

            // WYSIWYG Live Watermark Stamp & Custom Logo Overlay (draggable dynamically!)
            LiveWatermarkOverlay(
                watermark = uiState.watermark,
                logoConfig = uiState.logoConfig,
                resolvedDateTime = uiState.liveFormattedDateTime,
                onTapStamp = onTapStamp,
                onTapLogo = onTapLogo,
                onDragStamp = onDragStamp,
                onDragLogo = onDragLogo,
                contentPadding = overlaySafePadding,
                modifier = Modifier.fillMaxSize()
            )

            // Active Night Mode & Video Recording HUD Badges (Top-Center inside clear viewfinder zone)
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(
                        top = if (isEdgeToEdge && !isLandscape) statusTop + 66.dp else 10.dp
                    )
            ) {
                if (uiState.isRecordingVideo) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(CinemaCrimson.copy(alpha = 0.92f))
                            .padding(horizontal = 12.dp, vertical = 5.dp)
                            .testTag("video_recording_timer_badge")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(Color.White)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = formatElapsedSeconds(uiState.recordingDurationSeconds),
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = Color.White
                        )
                    }
                } else if (uiState.nightModeEnabled && uiState.captureMode == CaptureMode.PHOTO) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color(0xB81C1404))
                            .border(1.dp, ShutterAmber.copy(alpha = 0.7f), CircleShape)
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            Icons.Rounded.NightlightRound,
                            contentDescription = null,
                            tint = ShutterAmber,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = "MODE MALAM",
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            color = ShutterAmber
                        )
                    }
                }
            }

            // Crisp Shutter Flash Feedback (110ms)
            androidx.compose.animation.AnimatedVisibility(
                visible = uiState.isShutterFlashing,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.White.copy(alpha = 0.65f))
                )
            }

            // Timer Countdown Overlay
            androidx.compose.animation.AnimatedVisibility(
                visible = uiState.activeCountdownSeconds > 0,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.fillMaxSize()
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.35f))
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(if (isLandscape) 86.dp else 112.dp)
                                .clip(CircleShape)
                                .background(Color(0xBA0B0C0E))
                                .border(2.5.dp, ShutterAmber, CircleShape)
                        ) {
                            Text(
                                text = "${uiState.activeCountdownSeconds}",
                                style = if (isLandscape) MaterialTheme.typography.headlineLarge
                                else MaterialTheme.typography.displayLarge,
                                fontFamily = JetBrainsMonoFamily,
                                color = ShutterAmber
                            )
                        }
                        Spacer(Modifier.height(if (isLandscape) 10.dp else 14.dp))
                        Box(
                            modifier = Modifier
                                .tactileSurfaceClickable(
                                    shape = CircleShape,
                                    backgroundColor = Color(0xCC1C1F26),
                                    borderColor = SlateOutline,
                                    pressScale = 0.86f,
                                    pressTranslateY = 3.dp,
                                    restElevation = 4.dp,
                                    onClick = onCancelCountdown
                                )
                                .padding(horizontal = 18.dp, vertical = 8.dp)
                                .testTag("cancel_countdown_button")
                        ) {
                            Text("Batal", style = MaterialTheme.typography.labelLarge, color = OpticalIce)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LandscapeLeftInstrumentRail(
    uiState: CameraUiState,
    onCycleFlash: () -> Unit,
    onToggleNight: () -> Unit,
    onCycleTimer: () -> Unit,
    onToggleOrientation: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenStampEditor: () -> Unit,
    onOpenFilterEditor: () -> Unit,
    onOpenLogoEditor: () -> Unit,
    onToggleVideoAudio: () -> Unit,
    modifier: Modifier = Modifier
) {
    val flashIcon = when (uiState.flashMode) {
        FlashMode.AUTO -> Icons.Rounded.FlashAuto
        FlashMode.ON -> Icons.Rounded.FlashOn
        FlashMode.OFF -> Icons.Rounded.FlashOff
        FlashMode.TORCH -> Icons.Rounded.FlashlightOn
    }
    val flashActive = uiState.flashMode != FlashMode.OFF

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(vertical = 4.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Floating Settings & Resolution telemetry pill
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .tactileSurfaceClickable(
                    shape = RoundedCornerShape(16.dp),
                    backgroundColor = FloatingGlassSurfaceStrong,
                    borderColor = FloatingGlassBorder,
                    pressScale = 0.86f,
                    pressTranslateY = 3.5.dp,
                    restElevation = 6.dp,
                    onClick = onOpenSettings
                )
                .padding(horizontal = 4.dp)
                .testTag("resolution_settings_button")
        ) {
            Icon(
                imageVector = Icons.Rounded.Tune,
                contentDescription = "Pengaturan resolusi",
                tint = ShutterAmber,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = if (uiState.captureMode == CaptureMode.PHOTO) {
                    "${uiState.photoFormat.badge} ${uiState.aspectRatio.label}"
                } else {
                    "${uiState.videoCodec.badge}"
                },
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 8.5.sp,
                color = OpticalIce,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        LandscapeRailButton(
            icon = flashIcon,
            label = uiState.flashMode.label,
            isActive = flashActive,
            contentDescription = "Flash ${uiState.flashMode.label}",
            onClick = onCycleFlash,
            modifier = Modifier.testTag("flash_toggle_button")
        )

        LandscapeRailButton(
            icon = Icons.Rounded.NightlightRound,
            label = "Malam",
            isActive = uiState.nightModeEnabled,
            contentDescription = "Mode malam",
            onClick = onToggleNight,
            modifier = Modifier.testTag("night_mode_button")
        )

        LandscapeRailButton(
            icon = Icons.Rounded.Timer,
            label = if (uiState.timerDuration == TimerDuration.OFF) "Timer" else uiState.timerDuration.label,
            isActive = uiState.timerDuration != TimerDuration.OFF,
            contentDescription = "Timer otomatis",
            onClick = onCycleTimer,
            modifier = Modifier.testTag("timer_toggle_button")
        )

        LandscapeRailButton(
            icon = if (uiState.orientationMode == ScreenOrientationMode.PORTRAIT) {
                Icons.Rounded.ScreenLockPortrait
            } else {
                Icons.Rounded.ScreenLockLandscape
            },
            label = if (uiState.orientationMode == ScreenOrientationMode.PORTRAIT) "Potret" else "Lanskap",
            isActive = uiState.orientationMode == ScreenOrientationMode.LANDSCAPE,
            contentDescription = "Ganti mode potret atau landscape",
            onClick = onToggleOrientation,
            modifier = Modifier.testTag("orientation_mode_toggle_button")
        )

        Box(
            modifier = Modifier
                .fillMaxWidth(0.65f)
                .height(1.dp)
                .background(SlateOutline.copy(alpha = 0.7f))
        )

        if (uiState.captureMode == CaptureMode.PHOTO) {
            LandscapeRailButton(
                icon = Icons.Rounded.Schedule,
                label = "Stempel",
                isActive = uiState.watermark.template != WatermarkTemplate.NONE,
                contentDescription = "Editor stempel",
                onClick = onOpenStampEditor,
                modifier = Modifier.testTag("open_stamp_editor_button")
            )
            LandscapeRailButton(
                icon = Icons.Rounded.AutoAwesome,
                label = "Filter",
                isActive = uiState.filterPreset != ColorFilterPreset.NORMAL || !uiState.filterAdjustments.isDefault,
                contentDescription = "Editor filter warna",
                onClick = onOpenFilterEditor,
                modifier = Modifier.testTag("open_filter_editor_button")
            )
            LandscapeRailButton(
                icon = Icons.Rounded.Verified,
                label = "Logo",
                isActive = uiState.logoConfig.enabled,
                contentDescription = "Editor logo watermark",
                onClick = onOpenLogoEditor,
                modifier = Modifier.testTag("open_logo_editor_button")
            )
        } else {
            LandscapeRailButton(
                icon = Icons.Rounded.AutoAwesome,
                label = "Filter",
                isActive = uiState.filterPreset != ColorFilterPreset.NORMAL || !uiState.filterAdjustments.isDefault,
                contentDescription = "Editor filter warna",
                onClick = onOpenFilterEditor,
                modifier = Modifier.testTag("open_filter_editor_button")
            )
            LandscapeRailButton(
                icon = if (uiState.audioEnabledForVideo) Icons.Rounded.Mic else Icons.Rounded.MicOff,
                label = if (uiState.audioEnabledForVideo) "Mic On" else "Bisu",
                isActive = uiState.audioEnabledForVideo,
                contentDescription = "Audio mikrofon video",
                onClick = onToggleVideoAudio,
                modifier = Modifier.testTag("toggle_video_audio_button")
            )
            LandscapeRailButton(
                icon = Icons.Rounded.Badge,
                label = uiState.videoQuality.label,
                isActive = true,
                contentDescription = "Kualitas video",
                onClick = onOpenSettings,
                modifier = Modifier.testTag("video_quality_quick_chip")
            )
        }
    }
}

@Composable
private fun LandscapeRailButton(
    icon: ImageVector,
    label: String,
    isActive: Boolean,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val iconTint by animateColorAsState(
        targetValue = if (isActive) ShutterAmber else OpticalIce,
        animationSpec = tween(160),
        label = "rail_icon_tint"
    )
    val labelTint by animateColorAsState(
        targetValue = if (isActive) ShutterAmber else OpticalIce.copy(alpha = 0.84f),
        animationSpec = tween(160),
        label = "rail_label_tint"
    )
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .tactileSurfaceClickable(
                shape = RoundedCornerShape(14.dp),
                backgroundColor = if (isActive) FloatingGlassActiveSurface else FloatingGlassSurface,
                borderColor = if (isActive) ShutterAmber.copy(alpha = 0.85f) else FloatingGlassBorder,
                pressScale = 0.84f,
                pressTranslateY = 3.5.dp,
                restElevation = 6.dp,
                onClick = onClick
            )
            .padding(horizontal = 4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = iconTint,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = label,
            fontSize = 9.sp,
            fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
            color = labelTint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun LandscapeRightCaptureRail(
    uiState: CameraUiState,
    onSelectMode: (CaptureMode) -> Unit,
    onShutterPressed: () -> Unit,
    onFlipCamera: () -> Unit,
    onOpenGallery: () -> Unit,
    modifier: Modifier = Modifier
) {
    var flipDegrees by remember { mutableFloatStateOf(0f) }
    val animatedFlip by animateFloatAsState(
        targetValue = flipDegrees,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 300f),
        label = "landscape_flip_camera_rotation"
    )

    Column(
        modifier = modifier.padding(vertical = 8.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Floating Compact Photo / Video Mode Switcher
        Column(
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier
                .fillMaxWidth()
                .shadow(
                    elevation = 6.dp,
                    shape = RoundedCornerShape(16.dp),
                    ambientColor = Color.Black.copy(alpha = 0.65f),
                    spotColor = Color.Black.copy(alpha = 0.8f),
                    clip = false
                )
                .clip(RoundedCornerShape(16.dp))
                .background(FloatingGlassSurfaceStrong)
                .border(1.dp, FloatingGlassBorder, RoundedCornerShape(16.dp))
                .padding(4.dp)
        ) {
            CaptureMode.entries.forEach { mode ->
                val selected = uiState.captureMode == mode
                val textColor by animateColorAsState(
                    targetValue = if (selected) ObsidianBlack else OpticalIce.copy(alpha = 0.85f),
                    animationSpec = tween(160),
                    label = "landscape_mode_text"
                )
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .tactileSurfaceClickable(
                            shape = RoundedCornerShape(12.dp),
                            backgroundColor = if (selected) ShutterAmber else Color.Transparent,
                            borderColor = Color.Transparent,
                            enabled = !uiState.isRecordingVideo,
                            pressScale = 0.86f,
                            pressTranslateY = 2.5.dp,
                            restElevation = if (selected) 3.dp else 0.dp,
                            onClick = { onSelectMode(mode) }
                        )
                        .padding(vertical = 6.dp)
                        .testTag("mode_${mode.name.lowercase()}_button")
                ) {
                    Text(
                        text = mode.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = textColor
                    )
                }
            }
        }

        // Floating Flip Camera Lens Button
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(50.dp)
                .tactileSurfaceClickable(
                    shape = CircleShape,
                    backgroundColor = FloatingGlassSurfaceStrong,
                    borderColor = FloatingGlassBorder,
                    enabled = !uiState.isRecordingVideo,
                    pressScale = 0.82f,
                    pressTranslateY = 4.dp,
                    restElevation = 7.dp,
                    onClick = {
                        flipDegrees += 180f
                        onFlipCamera()
                    }
                )
                .testTag("flip_camera_button")
        ) {
            Icon(
                imageVector = Icons.Rounded.Cameraswitch,
                contentDescription = "Ganti kamera depan atau belakang",
                tint = OpticalIce,
                modifier = Modifier
                    .size(24.dp)
                    .rotate(animatedFlip)
            )
        }

        // Center Floating Tactile Mechanical Shutter Button
        ShutterButton(
            isVideoMode = uiState.captureMode == CaptureMode.VIDEO,
            isRecording = uiState.isRecordingVideo,
            isFlashing = uiState.isShutterFlashing,
            onClick = onShutterPressed,
            outerSize = 72.dp,
            modifier = Modifier.testTag("shutter_button")
        )

        // Floating Gallery Preview Thumbnail
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(50.dp)
                .tactileSurfaceClickable(
                    shape = CircleShape,
                    backgroundColor = FloatingGlassSurfaceStrong,
                    borderColor = if (uiState.latestCapturedUri != null) ShutterAmber else FloatingGlassBorder,
                    borderWidth = 1.5.dp,
                    pressScale = 0.82f,
                    pressTranslateY = 4.dp,
                    restElevation = 7.dp,
                    onClick = onOpenGallery
                )
                .testTag("open_gallery_button")
        ) {
            if (uiState.latestCapturedUri != null) {
                AsyncImage(
                    model = uiState.latestCapturedUri,
                    contentDescription = "Foto terbaru di galeri",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.PhotoLibrary,
                    contentDescription = "Buka galeri",
                    tint = OpticalIce,
                    modifier = Modifier.size(22.dp)
                )
            }
            if (uiState.pendingSaveCount > 0) {
                CircularProgressIndicator(
                    color = ShutterAmber,
                    strokeWidth = 2.5.dp,
                    modifier = Modifier.size(48.dp)
                )
            }
        }
    }
}

@Composable
private fun ShutterButton(
    isVideoMode: Boolean,
    isRecording: Boolean,
    isFlashing: Boolean,
    onClick: () -> Unit,
    outerSize: androidx.compose.ui.unit.Dp = 76.dp,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current

    LaunchedEffect(isPressed) {
        if (isPressed) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    val outerScale by animateFloatAsState(
        targetValue = when {
            isPressed -> 0.89f
            isFlashing -> 0.93f
            else -> 1f
        },
        animationSpec = spring(dampingRatio = 0.40f, stiffness = 700f),
        label = "shutter_outer_scale"
    )
    val outerTranslateY by animateDpAsState(
        targetValue = if (isPressed) 4.5.dp else 0.dp,
        animationSpec = spring(dampingRatio = 0.44f, stiffness = 750f),
        label = "shutter_outer_translate"
    )
    val innerSize by animateDpAsState(
        targetValue = when {
            isRecording && isPressed -> outerSize * 0.34f
            isRecording -> outerSize * 0.40f
            isPressed -> outerSize * 0.62f
            isFlashing -> outerSize * 0.68f
            else -> outerSize * 0.78f
        },
        animationSpec = spring(dampingRatio = 0.42f, stiffness = 720f),
        label = "shutter_inner_size"
    )
    val innerCorner by animateDpAsState(
        targetValue = if (isRecording) 8.dp else 32.dp,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 500f),
        label = "shutter_inner_corner"
    )
    val outerElevation by animateDpAsState(
        targetValue = if (isPressed) 0.dp else 8.dp,
        animationSpec = tween(durationMillis = 70),
        label = "shutter_elevation"
    )
    val ringColor by animateColorAsState(
        targetValue = when {
            isVideoMode -> CinemaCrimson
            isPressed || isFlashing -> ShutterAmber
            else -> OpticalIce
        },
        animationSpec = tween(durationMillis = 120),
        label = "shutter_ring_color"
    )
    val coreColor by animateColorAsState(
        targetValue = when {
            isVideoMode && isPressed -> Color(0xFFFF6B78)
            isVideoMode -> CinemaCrimson
            isPressed -> ShutterAmber
            else -> OpticalIce
        },
        animationSpec = tween(durationMillis = 110),
        label = "shutter_core_color"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(outerSize + 4.dp)
            .graphicsLayer {
                scaleX = outerScale
                scaleY = outerScale
                translationY = with(density) { outerTranslateY.toPx() }
            }
            .shadow(
                elevation = outerElevation,
                shape = CircleShape,
                ambientColor = Color.Black.copy(alpha = 0.75f),
                spotColor = Color.Black.copy(alpha = 0.9f),
                clip = false
            )
            .clip(CircleShape)
            .background(FloatingGlassSurfaceStrong)
            .border(
                width = if (isPressed) 4.dp else 3.5.dp,
                color = ringColor,
                shape = CircleShape
            )
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true, color = ShutterAmber),
                onClick = onClick
            )
    ) {
        // Mechanical inner plunger with subtle 3D highlight-to-shadow gradient
        Box(
            modifier = Modifier
                .size(innerSize)
                .clip(RoundedCornerShape(innerCorner))
                .background(
                    Brush.verticalGradient(
                        colors = if (isPressed) {
                            listOf(coreColor.copy(alpha = 0.85f), coreColor)
                        } else {
                            listOf(coreColor, coreColor.copy(alpha = 0.84f))
                        }
                    )
                )
        )
    }
}

@Composable
private fun CompositionGridOverlay(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val stroke = 1.dp.toPx()
        val lineColor = Color.White.copy(alpha = 0.22f)
        val thirdW = size.width / 3f
        val thirdH = size.height / 3f
        drawLine(lineColor, Offset(thirdW, 0f), Offset(thirdW, size.height), stroke)
        drawLine(lineColor, Offset(thirdW * 2f, 0f), Offset(thirdW * 2f, size.height), stroke)
        drawLine(lineColor, Offset(0f, thirdH), Offset(size.width, thirdH), stroke)
        drawLine(lineColor, Offset(0f, thirdH * 2f), Offset(size.width, thirdH * 2f), stroke)
    }
}

@Composable
private fun CameraPermissionGate(
    onRequestPermission: () -> Unit
) {
    BoxWithConstraints(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF141821), ObsidianBlack)
                )
            )
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(24.dp)
    ) {
        val isLandscape = maxWidth > maxHeight
        if (isLandscape) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(28.dp),
                modifier = Modifier.widthIn(max = 640.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(0.85f)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(80.dp)
                            .clip(CircleShape)
                            .background(ShutterAmberContainer)
                            .border(2.dp, ShutterAmber, CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CameraAlt,
                            contentDescription = null,
                            tint = ShutterAmber,
                            modifier = Modifier.size(38.dp)
                        )
                    }
                    Text(
                        text = "CapLensa",
                        style = MaterialTheme.typography.headlineMedium,
                        color = OpticalIce
                    )
                }
                Column(
                    horizontalAlignment = Alignment.Start,
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.weight(1.15f)
                ) {
                    Text(
                        text = "Izinkan akses kamera untuk langsung memotret cepat dengan stempel waktu & lokasi yang bisa diedit, filter kustom, mode malam, dan watermark logo.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = OpticalMuted
                    )
                    val landscapePermInteraction = remember { MutableInteractionSource() }
                    Button(
                        onClick = onRequestPermission,
                        interactionSource = landscapePermInteraction,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ShutterAmber,
                            contentColor = ObsidianBlack
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .tactileButtonFeel(
                                interactionSource = landscapePermInteraction,
                                bevelColor = Color(0xFFB37400),
                                bevelCornerRadius = 16.dp
                            )
                            .testTag("grant_camera_permission_button")
                    ) {
                        Text("Aktifkan Kamera", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                }
            }
        } else {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.widthIn(max = 420.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(88.dp)
                        .clip(CircleShape)
                        .background(ShutterAmberContainer)
                        .border(2.dp, ShutterAmber, CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CameraAlt,
                        contentDescription = null,
                        tint = ShutterAmber,
                        modifier = Modifier.size(42.dp)
                    )
                }
                Text(
                    text = "CapLensa",
                    style = MaterialTheme.typography.headlineMedium,
                    color = OpticalIce
                )
                Text(
                    text = "Izinkan akses kamera untuk langsung memotret cepat dengan stempel waktu & lokasi yang bisa diedit, filter kustom, mode malam, dan watermark logo.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = OpticalMuted,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(6.dp))
                val portraitPermInteraction = remember { MutableInteractionSource() }
                Button(
                    onClick = onRequestPermission,
                    interactionSource = portraitPermInteraction,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ShutterAmber,
                        contentColor = ObsidianBlack
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .tactileButtonFeel(
                            interactionSource = portraitPermInteraction,
                            bevelColor = Color(0xFFB37400),
                            bevelCornerRadius = 16.dp
                        )
                        .testTag("grant_camera_permission_button")
                ) {
                    Text("Aktifkan Kamera", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

private fun formatElapsedSeconds(totalSeconds: Long): String {
    val mins = totalSeconds / 60L
    val secs = totalSeconds % 60L
    return String.format(Locale.US, "%02d:%02d", mins, secs)
}

private tailrec fun Context.findHostActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findHostActivity()
    else -> null
}
