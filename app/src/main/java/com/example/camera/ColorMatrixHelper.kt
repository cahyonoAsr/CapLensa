package com.example.camera

import android.graphics.ColorMatrix
import androidx.compose.ui.graphics.Color
import com.example.model.ColorFilterPreset
import com.example.model.FilterAdjustments

object ColorMatrixHelper {

    fun isIdentity(
        preset: ColorFilterPreset,
        adjustments: FilterAdjustments,
        nightBoost: Boolean = false
    ): Boolean {
        return preset == ColorFilterPreset.NORMAL && adjustments.isDefault && !nightBoost
    }

    fun buildColorMatrix(
        preset: ColorFilterPreset,
        adjustments: FilterAdjustments,
        softwareNightBoost: Boolean = false
    ): ColorMatrix {
        val result = ColorMatrix()

        // 1. Base preset grading
        when (preset) {
            ColorFilterPreset.NORMAL -> Unit
            ColorFilterPreset.VIVID -> {
                val sat = ColorMatrix().apply { setSaturation(1.38f) }
                result.postConcat(sat)
                result.postConcat(contrastMatrix(1.10f))
            }
            ColorFilterPreset.WARM -> {
                val warm = ColorMatrix(
                    floatArrayOf(
                        1.14f, 0f, 0f, 0f, 8f,
                        0f, 1.04f, 0f, 0f, 2f,
                        0f, 0f, 0.88f, 0f, -6f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
                result.postConcat(warm)
            }
            ColorFilterPreset.COOL -> {
                val cool = ColorMatrix(
                    floatArrayOf(
                        0.90f, 0f, 0f, 0f, -4f,
                        0f, 1.02f, 0f, 0f, 2f,
                        0f, 0f, 1.16f, 0f, 10f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
                result.postConcat(cool)
            }
            ColorFilterPreset.BW -> {
                val bw = ColorMatrix().apply { setSaturation(0f) }
                result.postConcat(bw)
                result.postConcat(contrastMatrix(1.16f))
            }
            ColorFilterPreset.VINTAGE -> {
                val sepia = ColorMatrix(
                    floatArrayOf(
                        0.92f, 0.24f, 0.08f, 0f, 10f,
                        0.12f, 0.86f, 0.06f, 0f, 6f,
                        0.08f, 0.16f, 0.72f, 0f, 12f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
                result.postConcat(sepia)
                result.postConcat(contrastMatrix(0.95f))
            }
            ColorFilterPreset.CINEMATIC -> {
                val tealOrange = ColorMatrix(
                    floatArrayOf(
                        1.12f, 0.04f, -0.06f, 0f, 6f,
                        -0.02f, 1.02f, 0.04f, 0f, 0f,
                        -0.06f, 0.06f, 1.08f, 0f, 8f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
                result.postConcat(tealOrange)
                result.postConcat(contrastMatrix(1.12f))
            }
            ColorFilterPreset.DRAMATIC -> {
                val desat = ColorMatrix().apply { setSaturation(0.68f) }
                result.postConcat(desat)
                result.postConcat(contrastMatrix(1.26f))
            }
        }

        // 2. User custom adjustments
        if (adjustments.saturation != 1f) {
            val sat = ColorMatrix().apply { setSaturation(adjustments.saturation.coerceIn(0f, 2f)) }
            result.postConcat(sat)
        }

        if (adjustments.contrast != 1f) {
            result.postConcat(contrastMatrix(adjustments.contrast.coerceIn(0.5f, 1.8f)))
        }

        if (adjustments.brightness != 0f) {
            val shift = adjustments.brightness.coerceIn(-0.4f, 0.4f) * 255f
            result.postConcat(
                ColorMatrix(
                    floatArrayOf(
                        1f, 0f, 0f, 0f, shift,
                        0f, 1f, 0f, 0f, shift,
                        0f, 0f, 1f, 0f, shift,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
        }

        if (adjustments.warmth != 0f) {
            val w = adjustments.warmth.coerceIn(-0.4f, 0.4f)
            val rScale = 1f + (w * 0.42f)
            val bScale = 1f - (w * 0.42f)
            result.postConcat(
                ColorMatrix(
                    floatArrayOf(
                        rScale, 0f, 0f, 0f, w * 14f,
                        0f, 1f + (w * 0.06f), 0f, 0f, 0f,
                        0f, 0f, bScale, 0f, -w * 14f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
        }

        // 3. Software low-light shadow lift when Night Mode is active without hardware extension
        if (softwareNightBoost) {
            val nightLift = ColorMatrix(
                floatArrayOf(
                    1.14f, 0f, 0f, 0f, 22f,
                    0f, 1.14f, 0f, 0f, 22f,
                    0f, 0f, 1.16f, 0f, 24f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            result.postConcat(nightLift)
        }

        return result
    }

    private fun contrastMatrix(contrast: Float): ColorMatrix {
        val translate = (-0.5f * contrast + 0.5f) * 255f
        return ColorMatrix(
            floatArrayOf(
                contrast, 0f, 0f, 0f, translate,
                0f, contrast, 0f, 0f, translate,
                0f, 0f, contrast, 0f, translate,
                0f, 0f, 0f, 1f, 0f
            )
        )
    }

    /** Subtle swatch accent color representing each preset chip in the UI. */
    fun presetPreviewAccent(preset: ColorFilterPreset): Color = when (preset) {
        ColorFilterPreset.NORMAL -> Color(0xFF9CA3AF)
        ColorFilterPreset.VIVID -> Color(0xFFEC4899)
        ColorFilterPreset.WARM -> Color(0xFFF59E0B)
        ColorFilterPreset.COOL -> Color(0xFF38BDF8)
        ColorFilterPreset.BW -> Color(0xFFE5E7EB)
        ColorFilterPreset.VINTAGE -> Color(0xFFD97706)
        ColorFilterPreset.CINEMATIC -> Color(0xFF14B8A6)
        ColorFilterPreset.DRAMATIC -> Color(0xFF818CF8)
    }

    /** Fallback translucent scrim color for live preview on Android API < 31 without RenderEffect. */
    fun fallbackPreviewOverlayColor(
        preset: ColorFilterPreset,
        adjustments: FilterAdjustments
    ): Color {
        val base = when (preset) {
            ColorFilterPreset.NORMAL -> Color.Transparent
            ColorFilterPreset.VIVID -> Color(0x14FF4081)
            ColorFilterPreset.WARM -> Color(0x26FF9800)
            ColorFilterPreset.COOL -> Color(0x2603A9F4)
            ColorFilterPreset.BW -> Color(0x40111111)
            ColorFilterPreset.VINTAGE -> Color(0x2E8D6E63)
            ColorFilterPreset.CINEMATIC -> Color(0x2200897B)
            ColorFilterPreset.DRAMATIC -> Color(0x280D1B2A)
        }
        return if (adjustments.warmth > 0.1f) {
            Color(0x20FFA726)
        } else if (adjustments.warmth < -0.1f) {
            Color(0x2029B6F6)
        } else {
            base
        }
    }
}
