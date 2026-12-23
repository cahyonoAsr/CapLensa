package com.example.model

import android.net.Uri

enum class CaptureMode(val label: String) {
    PHOTO("FOTO"),
    VIDEO("VIDEO")
}

enum class ScreenOrientationMode(val label: String) {
    PORTRAIT("Potret"),
    LANDSCAPE("Landscape")
}

enum class FlashMode(val label: String) {
    AUTO("Otomatis"),
    ON("Aktif"),
    OFF("Mati"),
    TORCH("Senter")
}

enum class TimerDuration(val seconds: Int, val label: String) {
    OFF(0, "Mati"),
    SEC_3(3, "3 dtk"),
    SEC_5(5, "5 dtk"),
    SEC_10(10, "10 dtk")
}

enum class PhotoResolution(
    val label: String,
    val detail: String,
    val maxDimensionPx: Int
) {
    HD("HD", "1280p • Super Ringan", 1280),
    FHD("Full HD", "1920p • Seimbang", 1920),
    UHD("Ultra HD 4K", "3840p • Tajam", 3840),
    MAX("Maksimal", "Penuh Sensor", 0)
}

enum class VideoQualityOption(val label: String, val detail: String) {
    HD("720p HD", "Ringan & hemat ruang"),
    FHD("1080p FHD", "Jernih & halus"),
    UHD("4K UHD", "Detail maksimal")
}

enum class PhotoFormatOption(
    val label: String,
    val detail: String,
    val badge: String
) {
    JPEG("JPEG", "Format standar kompatibel di semua perangkat", "JPG"),
    HEIF("HEIF / HEIC", "Ukuran ~50% lebih kecil & warna lebih kaya", "HEIC")
}

enum class VideoCodecOption(
    val label: String,
    val detail: String,
    val badge: String
) {
    H264("H.264 (AVC)", "Standar kompatibilitas luas semua pemutar", "H.264"),
    HEVC("HEVC / H.265", "Hemat memori jauh lebih besar di 1080p & 4K", "H.265")
}

enum class PhotoCropRatio(val label: String, val aspectRatio: Float?) {
    ORIGINAL("Asli", null),
    SQUARE("1:1", 1f),
    RATIO_4_3("4:3", 4f / 3f),
    RATIO_3_4("3:4", 3f / 4f),
    RATIO_16_9("16:9", 16f / 9f)
}

data class PhotoEditParams(
    val filterPreset: ColorFilterPreset = ColorFilterPreset.NORMAL,
    val adjustments: FilterAdjustments = FilterAdjustments(),
    val rotationDegrees: Int = 0,
    val flipHorizontal: Boolean = false,
    val cropRatio: PhotoCropRatio = PhotoCropRatio.ORIGINAL
) {
    val hasChanges: Boolean
        get() = filterPreset != ColorFilterPreset.NORMAL ||
            !adjustments.isDefault ||
            rotationDegrees % 360 != 0 ||
            flipHorizontal ||
            cropRatio != PhotoCropRatio.ORIGINAL
}

enum class AspectRatioOption(val label: String, val ratioWidth: Int, val ratioHeight: Int) {
    RATIO_4_3("4:3", 3, 4),
    RATIO_16_9("16:9", 9, 16),
    RATIO_1_1("1:1", 1, 1),
    RATIO_FULL("Full", 0, 0)
}

enum class ColorFilterPreset(val label: String, val shortTag: String) {
    NORMAL("Normal", "ORI"),
    VIVID("Cerah", "VVD"),
    WARM("Hangat", "WRM"),
    COOL("Sejuk", "COL"),
    BW("Monokrom", "B&W"),
    VINTAGE("Vintage", "VTG"),
    CINEMATIC("Sinematik", "CIN"),
    DRAMATIC("Dramatis", "DRM")
}

data class FilterAdjustments(
    val brightness: Float = 0f,     // -0.35f .. +0.35f
    val contrast: Float = 1f,       // 0.7f .. 1.45f
    val saturation: Float = 1f,     // 0f .. 1.6f
    val warmth: Float = 0f          // -0.35f .. +0.35f
) {
    val isDefault: Boolean
        get() = brightness == 0f && contrast == 1f && saturation == 1f && warmth == 0f
}

enum class WatermarkTemplate(
    val label: String,
    val description: String,
    val usesFrameBorder: Boolean = false
) {
    NONE("Tanpa Stempel", "Foto bersih tanpa teks"),
    CLASSIC_MINIMAL("Minimalis Klasik", "Tanggal amber & lokasi ringkas"),
    GPS_FIELD_LOG("Laporan GPS", "Kartu kaca gelap + koordinat"),
    CAMERA_FRAME("Bingkai Kamera", "Frame putih ala kamera pro", usesFrameBorder = true),
    POLAROID_CARD("Polaroid Klasik", "Bingkai retro + tulisan elegan", usesFrameBorder = true),
    TACTICAL_GRID("Taktis & Koordinat", "HUD teknis + nama petugas"),
    EDITORIAL_MAG("Editorial Majalah", "Serif mewah + garis tipis"),
    RETRO_DATE("Tanggal Retro 90s", "Stempel kuarsa oranye klasik"),
    GLASS_BADGE("Lencana Kaca", "Pil modern beraksen amber")
}

enum class StampPosition(val label: String) {
    BOTTOM_LEFT("Kiri Bawah"),
    BOTTOM_RIGHT("Kanan Bawah"),
    TOP_LEFT("Kiri Atas"),
    TOP_RIGHT("Kanan Atas")
}

enum class DateFormatStyle(val label: String, val pattern: String) {
    STANDARD("28 Nov 2026 • 14:30:05", "dd MMM yyyy • HH:mm:ss"),
    DETAILED("28/11/2026 14:30:05", "dd/MM/yyyy HH:mm:ss"),
    FULL_DAY("Sabtu, 28 Nov 2026 • 14:30:05", "EEEE, dd MMM yyyy • HH:mm:ss"),
    ISO_DOT("2026.11.28  14:30:05", "yyyy.MM.dd  HH:mm:ss"),
    QUARTZ("'26 11 28  14:30:05", "''yy MM dd  HH:mm:ss")
}

enum class BuiltInLogoStyle(val label: String) {
    CUSTOM_IMAGE("Gambar Galeri"),
    APERTURE_RING("Lensa Pro"),
    MONOGRAM_BADGE("Monogram Inisial"),
    STAMP_SEAL("Stempel Studio")
}

enum class StampFontStyle(val label: String) {
    DEFAULT("Bawaan"),
    MODERN("Modern"),
    MONO("Mono"),
    SERIF("Klasik"),
    POSTER("Poster"),
    DIGITAL("Digital"),
    SCRIPT("Kaligrafi")
}

data class StampColorOption(
    val label: String,
    val argb: Long
)

val StampColorPresets: List<StampColorOption> = listOf(
    StampColorOption("Bawaan", 0L),
    StampColorOption("Putih", 0xFFFFFFFFL),
    StampColorOption("Amber", 0xFFFBBF24L),
    StampColorOption("Oranye", 0xFFFF6B1AL),
    StampColorOption("Hijau", 0xFF10B981L),
    StampColorOption("Biru", 0xFF38BDF8L),
    StampColorOption("Merah", 0xFFF43F5EL),
    StampColorOption("Ungu", 0xFFC084FCL),
    StampColorOption("Hitam", 0xFF111318L)
)

data class WatermarkConfig(
    val template: WatermarkTemplate = WatermarkTemplate.CLASSIC_MINIMAL,
    val position: StampPosition = StampPosition.BOTTOM_LEFT,
    val useCustomPosition: Boolean = false,
    val offsetXFraction: Float = 0.05f,
    val offsetYFraction: Float = 0.80f,
    val photographerName: String = "CapLensa Studio",
    val customNote: String = "",
    val useAutoTime: Boolean = true,
    val manualDateText: String = "",
    val manualTimeText: String = "",
    val manualTimeOffsetMs: Long = 0L,
    val dateFormatStyle: DateFormatStyle = DateFormatStyle.STANDARD,
    val locationText: String = "Jakarta, Indonesia",
    val coordinatesText: String = "",
    val showDateTime: Boolean = true,
    val showName: Boolean = true,
    val showLocation: Boolean = true,
    val showCoordinates: Boolean = false,
    val dateTimeScale: Float = 1.0f,
    val fontScale: Float = 1.0f,
    val dateTimeColorArgb: Long = 0L,
    val textColorArgb: Long = 0L,
    val fontStyle: StampFontStyle = StampFontStyle.DEFAULT,
    val savedLocations: List<String> = listOf(
        "Jakarta, Indonesia",
        "Bandung, Jawa Barat",
        "Surabaya, Jawa Timur",
        "Bali, Indonesia"
    )
)

data class LogoWatermarkConfig(
    val enabled: Boolean = false,
    val style: BuiltInLogoStyle = BuiltInLogoStyle.APERTURE_RING,
    val customLogoPath: String? = null,
    val brandText: String = "CAPLENSA",
    val position: StampPosition = StampPosition.TOP_RIGHT,
    val useCustomPosition: Boolean = false,
    val offsetXFraction: Float = 0.78f,
    val offsetYFraction: Float = 0.05f,
    val sizeScale: Float = 1.0f,    // 0.6f .. 1.6f
    val opacity: Float = 0.85f      // 0.25f .. 1.0f
)

data class CapturedMediaItem(
    val uri: Uri,
    val displayName: String,
    val isVideo: Boolean,
    val dateAddedSeconds: Long,
    val durationMs: Long = 0L
)

enum class ScreenCoverTheme(
    val label: String,
    val badgeTitle: String,
    val subtitle: String,
    val accentArgb: Long
) {
    FROST_ICE(
        label = "Es Beku",
        badgeTitle = "MODE BEKU",
        subtitle = "Layar Beku • Hemat Baterai",
        accentArgb = 0xFF9CD8FFL
    ),
    DARK_CLOCK(
        label = "Jam Gelap",
        badgeTitle = "JAM GELAP",
        subtitle = "Jam OLED • Hemat Baterai",
        accentArgb = 0xFFF59E0BL
    ),
    AURORA_NEBULA(
        label = "Aurora Malam",
        badgeTitle = "AURORA MALAM",
        subtitle = "Aurora Langit • Hemat Baterai",
        accentArgb = 0xFF34D399L
    ),
    NEON_RAIN(
        label = "Hujan Neon",
        badgeTitle = "HUJAN NEON",
        subtitle = "Kaca Hujan • Hemat Baterai",
        accentArgb = 0xFF38BDF8L
    ),
    GOLDEN_EMBERS(
        label = "Bara Emas",
        badgeTitle = "BARA EMAS",
        subtitle = "Kunang Bara • Hemat Baterai",
        accentArgb = 0xFFFBBF24L
    ),
    SAKURA_BREEZE(
        label = "Kelopak Sakura",
        badgeTitle = "ANGIN SAKURA",
        subtitle = "Senja Sakura • Hemat Baterai",
        accentArgb = 0xFFF472B6L
    )
}

enum class ScreenCoverSpeed(val label: String, val multiplier: Float) {
    SLOW("Lambat", 0.58f),
    NORMAL("Normal", 1.0f),
    FAST("Cepat", 1.65f)
}

enum class ActiveSheet {
    NONE,
    STAMP_EDITOR,
    FILTER_EDITOR,
    LOGO_EDITOR,
    CAMERA_SETTINGS,
    GALLERY_PREVIEW,
    USER_MANAGEMENT
}

data class CameraUiState(
    val isSettingsLoaded: Boolean = false,
    val captureMode: CaptureMode = CaptureMode.PHOTO,
    val orientationMode: ScreenOrientationMode = ScreenOrientationMode.PORTRAIT,
    val isFrontCamera: Boolean = false,
    val flashMode: FlashMode = FlashMode.AUTO,
    val nightModeEnabled: Boolean = false,
    val hardwareNightSupported: Boolean = false,
    val timerDuration: TimerDuration = TimerDuration.OFF,
    val activeCountdownSeconds: Int = 0,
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
    val isScreenCoverVisible: Boolean = false,
    val showGridLines: Boolean = true,
    val keepScreenOn: Boolean = true,
    val zoomRatio: Float = 1.0f,
    val minZoomRatio: Float = 1.0f,
    val maxZoomRatio: Float = 6.0f,
    val audioEnabledForVideo: Boolean = true,
    val isRecordingVideo: Boolean = false,
    val recordingDurationSeconds: Long = 0L,
    val isShutterFlashing: Boolean = false,
    val pendingSaveCount: Int = 0,
    val filterPreset: ColorFilterPreset = ColorFilterPreset.NORMAL,
    val filterAdjustments: FilterAdjustments = FilterAdjustments(),
    val watermark: WatermarkConfig = WatermarkConfig(),
    val logoConfig: LogoWatermarkConfig = LogoWatermarkConfig(),
    val liveFormattedDateTime: String = "",
    val activeSheet: ActiveSheet = ActiveSheet.NONE,
    val recentMedia: List<CapturedMediaItem> = emptyList(),
    val markedMediaUris: Set<String> = emptySet(),
    val isLoadingMedia: Boolean = false,
    val latestCapturedUri: Uri? = null,
    val statusBannerMessage: String? = null,
    val statusBannerIsSuccess: Boolean = true,
    val isFetchingGps: Boolean = false,
    val userEmail: String = "",
    val userDisplayName: String = "",
    val isSuperUser: Boolean = false,
    val canEditTimeAndLocation: Boolean = false
)
