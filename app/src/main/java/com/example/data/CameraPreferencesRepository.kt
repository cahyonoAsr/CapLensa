package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AspectRatioOption
import com.example.model.BuiltInLogoStyle
import com.example.model.ColorFilterPreset
import com.example.model.DateFormatStyle
import com.example.model.FilterAdjustments
import com.example.model.FlashMode
import com.example.model.LogoWatermarkConfig
import com.example.model.PhotoFormatOption
import com.example.model.PhotoResolution
import com.example.model.ScreenCoverSpeed
import com.example.model.ScreenCoverTheme
import com.example.model.ScreenOrientationMode
import com.example.model.StampFontStyle
import com.example.model.StampPosition
import com.example.model.TimerDuration
import com.example.model.VideoCodecOption
import com.example.model.VideoQualityOption
import com.example.model.WatermarkConfig
import com.example.model.WatermarkTemplate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.cameraDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "caplensa_camera_prefs"
)

data class PersistedCameraSettings(
    val orientationMode: ScreenOrientationMode = ScreenOrientationMode.PORTRAIT,
    val flashMode: FlashMode = FlashMode.AUTO,
    val timerDuration: TimerDuration = TimerDuration.OFF,
    val photoResolution: PhotoResolution = PhotoResolution.FHD,
    val photoFormat: PhotoFormatOption = PhotoFormatOption.JPEG,
    val videoQuality: VideoQualityOption = VideoQualityOption.FHD,
    val videoCodec: VideoCodecOption = VideoCodecOption.H264,
    val aspectRatio: AspectRatioOption = AspectRatioOption.RATIO_4_3,
    val fullScreenCamera: Boolean = true,
    val screenCoverTimeoutSeconds: Int = 30,
    val screenCoverTheme: ScreenCoverTheme = ScreenCoverTheme.FROST_ICE,
    val screenCoverSpeed: ScreenCoverSpeed = ScreenCoverSpeed.NORMAL,
    val screenCoverIntensity: Float = 0.85f,
    val screenCoverShowClock: Boolean = true,
    val showGridLines: Boolean = true,
    val audioEnabledForVideo: Boolean = true,
    val keepScreenOn: Boolean = true,
    val filterPreset: ColorFilterPreset = ColorFilterPreset.NORMAL,
    val filterAdjustments: FilterAdjustments = FilterAdjustments(),
    val watermark: WatermarkConfig = WatermarkConfig(),
    val logoConfig: LogoWatermarkConfig = LogoWatermarkConfig(),
    val markedMediaUris: Set<String> = emptySet()
)

class CameraPreferencesRepository(private val context: Context) {

    private object Keys {
        val ORIENTATION_MODE = stringPreferencesKey("orientation_mode")
        val FLASH_MODE = stringPreferencesKey("flash_mode")
        val TIMER_DURATION = stringPreferencesKey("timer_duration")
        val PHOTO_RESOLUTION = stringPreferencesKey("photo_resolution")
        val PHOTO_FORMAT = stringPreferencesKey("photo_format")
        val VIDEO_QUALITY = stringPreferencesKey("video_quality")
        val VIDEO_CODEC = stringPreferencesKey("video_codec")
        val ASPECT_RATIO = stringPreferencesKey("aspect_ratio")
        val FULL_SCREEN_CAMERA = booleanPreferencesKey("full_screen_camera")
        val SCREEN_COVER_TIMEOUT_SEC = intPreferencesKey("screen_cover_timeout_sec")
        val SCREEN_COVER_THEME = stringPreferencesKey("screen_cover_theme")
        val SCREEN_COVER_SPEED = stringPreferencesKey("screen_cover_speed")
        val SCREEN_COVER_INTENSITY = floatPreferencesKey("screen_cover_intensity")
        val SCREEN_COVER_SHOW_CLOCK = booleanPreferencesKey("screen_cover_show_clock")
        val SHOW_GRID = booleanPreferencesKey("show_grid")
        val VIDEO_AUDIO = booleanPreferencesKey("video_audio")
        val KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")
        val MARKED_MEDIA_URIS = stringSetPreferencesKey("marked_media_uris")

        val FILTER_PRESET = stringPreferencesKey("filter_preset")
        val FILTER_BRIGHTNESS = floatPreferencesKey("filter_brightness")
        val FILTER_CONTRAST = floatPreferencesKey("filter_contrast")
        val FILTER_SATURATION = floatPreferencesKey("filter_saturation")
        val FILTER_WARMTH = floatPreferencesKey("filter_warmth")

        val WM_TEMPLATE = stringPreferencesKey("wm_template")
        val WM_POSITION = stringPreferencesKey("wm_position")
        val WM_USE_CUSTOM_POS = booleanPreferencesKey("wm_use_custom_pos")
        val WM_OFFSET_X = floatPreferencesKey("wm_offset_x")
        val WM_OFFSET_Y = floatPreferencesKey("wm_offset_y")
        val WM_NAME = stringPreferencesKey("wm_name")
        val WM_NOTE = stringPreferencesKey("wm_note")
        val WM_AUTO_TIME = booleanPreferencesKey("wm_auto_time")
        val WM_MANUAL_DATE = stringPreferencesKey("wm_manual_date")
        val WM_MANUAL_TIME = stringPreferencesKey("wm_manual_time")
        val WM_MANUAL_TIME_OFFSET_MS = longPreferencesKey("wm_manual_time_offset_ms")
        val WM_DATE_FORMAT = stringPreferencesKey("wm_date_format")
        val WM_LOCATION = stringPreferencesKey("wm_location")
        val WM_COORDINATES = stringPreferencesKey("wm_coordinates")
        val WM_SHOW_DATETIME = booleanPreferencesKey("wm_show_datetime")
        val WM_SHOW_NAME = booleanPreferencesKey("wm_show_name")
        val WM_SHOW_LOCATION = booleanPreferencesKey("wm_show_location")
        val WM_SHOW_COORDS = booleanPreferencesKey("wm_show_coords")
        val WM_DATETIME_SCALE = floatPreferencesKey("wm_datetime_scale")
        val WM_FONT_SCALE = floatPreferencesKey("wm_font_scale")
        val WM_DATETIME_COLOR = longPreferencesKey("wm_datetime_color")
        val WM_TEXT_COLOR = longPreferencesKey("wm_text_color")
        val WM_FONT_STYLE = stringPreferencesKey("wm_font_style")
        val WM_SAVED_LOCATIONS = stringPreferencesKey("wm_saved_locations")

        val LOGO_ENABLED = booleanPreferencesKey("logo_enabled")
        val LOGO_STYLE = stringPreferencesKey("logo_style")
        val LOGO_CUSTOM_PATH = stringPreferencesKey("logo_custom_path")
        val LOGO_BRAND_TEXT = stringPreferencesKey("logo_brand_text")
        val LOGO_POSITION = stringPreferencesKey("logo_position")
        val LOGO_USE_CUSTOM_POS = booleanPreferencesKey("logo_use_custom_pos")
        val LOGO_OFFSET_X = floatPreferencesKey("logo_offset_x")
        val LOGO_OFFSET_Y = floatPreferencesKey("logo_offset_y")
        val LOGO_SIZE_SCALE = floatPreferencesKey("logo_size_scale")
        val LOGO_OPACITY = floatPreferencesKey("logo_opacity")
    }

    val settingsFlow: Flow<PersistedCameraSettings> = context.cameraDataStore.data.map { prefs ->
        val defaultSaved = listOf(
            "Jakarta, Indonesia",
            "Bandung, Jawa Barat",
            "Surabaya, Jawa Timur",
            "Bali, Indonesia"
        )
        val savedLocations = prefs[Keys.WM_SAVED_LOCATIONS]
            ?.split("||")
            ?.map { it.trim() }
            ?.filter { it.isNotEmpty() }
            ?.takeIf { it.isNotEmpty() }
            ?: defaultSaved

        PersistedCameraSettings(
            orientationMode = enumOrDefault(prefs[Keys.ORIENTATION_MODE], ScreenOrientationMode.PORTRAIT),
            flashMode = enumOrDefault(prefs[Keys.FLASH_MODE], FlashMode.AUTO),
            timerDuration = enumOrDefault(prefs[Keys.TIMER_DURATION], TimerDuration.OFF),
            photoResolution = enumOrDefault(prefs[Keys.PHOTO_RESOLUTION], PhotoResolution.FHD),
            photoFormat = enumOrDefault(prefs[Keys.PHOTO_FORMAT], PhotoFormatOption.JPEG),
            videoQuality = enumOrDefault(prefs[Keys.VIDEO_QUALITY], VideoQualityOption.FHD),
            videoCodec = enumOrDefault(prefs[Keys.VIDEO_CODEC], VideoCodecOption.H264),
            aspectRatio = enumOrDefault(prefs[Keys.ASPECT_RATIO], AspectRatioOption.RATIO_4_3),
            fullScreenCamera = prefs[Keys.FULL_SCREEN_CAMERA] ?: true,
            screenCoverTimeoutSeconds = (prefs[Keys.SCREEN_COVER_TIMEOUT_SEC] ?: 30).coerceIn(0, 300),
            screenCoverTheme = enumOrDefault(prefs[Keys.SCREEN_COVER_THEME], ScreenCoverTheme.FROST_ICE),
            screenCoverSpeed = enumOrDefault(prefs[Keys.SCREEN_COVER_SPEED], ScreenCoverSpeed.NORMAL),
            screenCoverIntensity = (prefs[Keys.SCREEN_COVER_INTENSITY] ?: 0.85f).coerceIn(0.35f, 1.0f),
            screenCoverShowClock = prefs[Keys.SCREEN_COVER_SHOW_CLOCK] ?: true,
            showGridLines = prefs[Keys.SHOW_GRID] ?: true,
            audioEnabledForVideo = prefs[Keys.VIDEO_AUDIO] ?: true,
            keepScreenOn = prefs[Keys.KEEP_SCREEN_ON] ?: true,
            filterPreset = enumOrDefault(prefs[Keys.FILTER_PRESET], ColorFilterPreset.NORMAL),
            filterAdjustments = FilterAdjustments(
                brightness = prefs[Keys.FILTER_BRIGHTNESS] ?: 0f,
                contrast = prefs[Keys.FILTER_CONTRAST] ?: 1f,
                saturation = prefs[Keys.FILTER_SATURATION] ?: 1f,
                warmth = prefs[Keys.FILTER_WARMTH] ?: 0f
            ),
            watermark = WatermarkConfig(
                template = enumOrDefault(prefs[Keys.WM_TEMPLATE], WatermarkTemplate.CLASSIC_MINIMAL),
                position = enumOrDefault(prefs[Keys.WM_POSITION], StampPosition.BOTTOM_LEFT),
                useCustomPosition = prefs[Keys.WM_USE_CUSTOM_POS] ?: false,
                offsetXFraction = prefs[Keys.WM_OFFSET_X] ?: 0.05f,
                offsetYFraction = prefs[Keys.WM_OFFSET_Y] ?: 0.80f,
                photographerName = prefs[Keys.WM_NAME] ?: "CapLensa Studio",
                customNote = prefs[Keys.WM_NOTE] ?: "",
                useAutoTime = prefs[Keys.WM_AUTO_TIME] ?: true,
                manualDateText = prefs[Keys.WM_MANUAL_DATE] ?: "",
                manualTimeText = prefs[Keys.WM_MANUAL_TIME] ?: "",
                manualTimeOffsetMs = prefs[Keys.WM_MANUAL_TIME_OFFSET_MS] ?: 0L,
                dateFormatStyle = enumOrDefault(prefs[Keys.WM_DATE_FORMAT], DateFormatStyle.STANDARD),
                locationText = prefs[Keys.WM_LOCATION] ?: "Jakarta, Indonesia",
                coordinatesText = prefs[Keys.WM_COORDINATES] ?: "",
                showDateTime = prefs[Keys.WM_SHOW_DATETIME] ?: true,
                showName = prefs[Keys.WM_SHOW_NAME] ?: true,
                showLocation = prefs[Keys.WM_SHOW_LOCATION] ?: true,
                showCoordinates = prefs[Keys.WM_SHOW_COORDS] ?: false,
                dateTimeScale = (prefs[Keys.WM_DATETIME_SCALE] ?: 1.0f).coerceIn(0.7f, 1.8f),
                fontScale = (prefs[Keys.WM_FONT_SCALE] ?: 1.0f).coerceIn(0.7f, 1.8f),
                dateTimeColorArgb = prefs[Keys.WM_DATETIME_COLOR] ?: 0L,
                textColorArgb = prefs[Keys.WM_TEXT_COLOR] ?: 0L,
                fontStyle = enumOrDefault(prefs[Keys.WM_FONT_STYLE], StampFontStyle.DEFAULT),
                savedLocations = savedLocations
            ),
            logoConfig = LogoWatermarkConfig(
                enabled = prefs[Keys.LOGO_ENABLED] ?: false,
                style = enumOrDefault(prefs[Keys.LOGO_STYLE], BuiltInLogoStyle.APERTURE_RING),
                customLogoPath = prefs[Keys.LOGO_CUSTOM_PATH]?.takeIf { it.isNotBlank() },
                brandText = prefs[Keys.LOGO_BRAND_TEXT] ?: "CAPLENSA",
                position = enumOrDefault(prefs[Keys.LOGO_POSITION], StampPosition.TOP_RIGHT),
                useCustomPosition = prefs[Keys.LOGO_USE_CUSTOM_POS] ?: false,
                offsetXFraction = prefs[Keys.LOGO_OFFSET_X] ?: 0.78f,
                offsetYFraction = prefs[Keys.LOGO_OFFSET_Y] ?: 0.05f,
                sizeScale = prefs[Keys.LOGO_SIZE_SCALE] ?: 1.0f,
                opacity = prefs[Keys.LOGO_OPACITY] ?: 0.85f
            ),
            markedMediaUris = prefs[Keys.MARKED_MEDIA_URIS] ?: emptySet()
        )
    }

    suspend fun saveSettings(settings: PersistedCameraSettings) {
        context.cameraDataStore.edit { prefs ->
            prefs[Keys.ORIENTATION_MODE] = settings.orientationMode.name
            prefs[Keys.FLASH_MODE] = settings.flashMode.name
            prefs[Keys.TIMER_DURATION] = settings.timerDuration.name
            prefs[Keys.PHOTO_RESOLUTION] = settings.photoResolution.name
            prefs[Keys.PHOTO_FORMAT] = settings.photoFormat.name
            prefs[Keys.VIDEO_QUALITY] = settings.videoQuality.name
            prefs[Keys.VIDEO_CODEC] = settings.videoCodec.name
            prefs[Keys.ASPECT_RATIO] = settings.aspectRatio.name
            prefs[Keys.FULL_SCREEN_CAMERA] = settings.fullScreenCamera
            prefs[Keys.SCREEN_COVER_TIMEOUT_SEC] = settings.screenCoverTimeoutSeconds
            prefs[Keys.SCREEN_COVER_THEME] = settings.screenCoverTheme.name
            prefs[Keys.SCREEN_COVER_SPEED] = settings.screenCoverSpeed.name
            prefs[Keys.SCREEN_COVER_INTENSITY] = settings.screenCoverIntensity
            prefs[Keys.SCREEN_COVER_SHOW_CLOCK] = settings.screenCoverShowClock
            prefs[Keys.SHOW_GRID] = settings.showGridLines
            prefs[Keys.VIDEO_AUDIO] = settings.audioEnabledForVideo
            prefs[Keys.KEEP_SCREEN_ON] = settings.keepScreenOn
            prefs[Keys.MARKED_MEDIA_URIS] = settings.markedMediaUris

            prefs[Keys.FILTER_PRESET] = settings.filterPreset.name
            prefs[Keys.FILTER_BRIGHTNESS] = settings.filterAdjustments.brightness
            prefs[Keys.FILTER_CONTRAST] = settings.filterAdjustments.contrast
            prefs[Keys.FILTER_SATURATION] = settings.filterAdjustments.saturation
            prefs[Keys.FILTER_WARMTH] = settings.filterAdjustments.warmth

            prefs[Keys.WM_TEMPLATE] = settings.watermark.template.name
            prefs[Keys.WM_POSITION] = settings.watermark.position.name
            prefs[Keys.WM_USE_CUSTOM_POS] = settings.watermark.useCustomPosition
            prefs[Keys.WM_OFFSET_X] = settings.watermark.offsetXFraction
            prefs[Keys.WM_OFFSET_Y] = settings.watermark.offsetYFraction
            prefs[Keys.WM_NAME] = settings.watermark.photographerName
            prefs[Keys.WM_NOTE] = settings.watermark.customNote
            prefs[Keys.WM_AUTO_TIME] = settings.watermark.useAutoTime
            prefs[Keys.WM_MANUAL_DATE] = settings.watermark.manualDateText
            prefs[Keys.WM_MANUAL_TIME] = settings.watermark.manualTimeText
            prefs[Keys.WM_MANUAL_TIME_OFFSET_MS] = settings.watermark.manualTimeOffsetMs
            prefs[Keys.WM_DATE_FORMAT] = settings.watermark.dateFormatStyle.name
            prefs[Keys.WM_LOCATION] = settings.watermark.locationText
            prefs[Keys.WM_COORDINATES] = settings.watermark.coordinatesText
            prefs[Keys.WM_SHOW_DATETIME] = settings.watermark.showDateTime
            prefs[Keys.WM_SHOW_NAME] = settings.watermark.showName
            prefs[Keys.WM_SHOW_LOCATION] = settings.watermark.showLocation
            prefs[Keys.WM_SHOW_COORDS] = settings.watermark.showCoordinates
            prefs[Keys.WM_DATETIME_SCALE] = settings.watermark.dateTimeScale
            prefs[Keys.WM_FONT_SCALE] = settings.watermark.fontScale
            prefs[Keys.WM_DATETIME_COLOR] = settings.watermark.dateTimeColorArgb
            prefs[Keys.WM_TEXT_COLOR] = settings.watermark.textColorArgb
            prefs[Keys.WM_FONT_STYLE] = settings.watermark.fontStyle.name
            prefs[Keys.WM_SAVED_LOCATIONS] = settings.watermark.savedLocations.joinToString("||")

            prefs[Keys.LOGO_ENABLED] = settings.logoConfig.enabled
            prefs[Keys.LOGO_STYLE] = settings.logoConfig.style.name
            prefs[Keys.LOGO_CUSTOM_PATH] = settings.logoConfig.customLogoPath.orEmpty()
            prefs[Keys.LOGO_BRAND_TEXT] = settings.logoConfig.brandText
            prefs[Keys.LOGO_POSITION] = settings.logoConfig.position.name
            prefs[Keys.LOGO_USE_CUSTOM_POS] = settings.logoConfig.useCustomPosition
            prefs[Keys.LOGO_OFFSET_X] = settings.logoConfig.offsetXFraction
            prefs[Keys.LOGO_OFFSET_Y] = settings.logoConfig.offsetYFraction
            prefs[Keys.LOGO_SIZE_SCALE] = settings.logoConfig.sizeScale
            prefs[Keys.LOGO_OPACITY] = settings.logoConfig.opacity
        }
    }

    private inline fun <reified T : Enum<T>> enumOrDefault(value: String?, default: T): T {
        if (value == null) return default
        return runCatching { enumValueOf<T>(value) }.getOrDefault(default)
    }
}
