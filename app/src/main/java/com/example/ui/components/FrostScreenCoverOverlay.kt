package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.LocalFlorist
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ScreenCoverSpeed
import com.example.model.ScreenCoverTheme
import com.example.ui.theme.JetBrainsMonoFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

private data class CoverParticleSeed(
    val xFrac: Float,
    val yFrac: Float,
    val sizeDp: Float,
    val speed: Float,
    val driftAmp: Float,
    val phase: Float,
    val variant: Int
)

/**
 * Full-screen animated screen cover with 5 selectable visual themes, configurable speed,
 * particle intensity, optional frosted clock card, and instant tap/X dismiss.
 */
@Composable
fun FrostScreenCoverOverlay(
    visible: Boolean,
    theme: ScreenCoverTheme,
    speed: ScreenCoverSpeed,
    intensity: Float,
    showClock: Boolean,
    liveDateTime: String,
    timeoutLabel: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing)),
        exit = fadeOut(animationSpec = tween(durationMillis = 340, easing = FastOutSlowInEasing)),
        modifier = modifier.fillMaxSize()
    ) {
        ScreenCoverContent(
            theme = theme,
            speed = speed,
            intensity = intensity.coerceIn(0.35f, 1.0f),
            showClock = showClock,
            liveDateTime = liveDateTime,
            timeoutLabel = timeoutLabel,
            onDismiss = onDismiss
        )
    }
}

@Composable
private fun ScreenCoverContent(
    theme: ScreenCoverTheme,
    speed: ScreenCoverSpeed,
    intensity: Float,
    showClock: Boolean,
    liveDateTime: String,
    timeoutLabel: String,
    onDismiss: () -> Unit
) {
    val speedMul = speed.multiplier.coerceAtLeast(0.35f)
    val enterDurationMs = (1300f / speedMul).roundToInt().coerceIn(550, 2400)
    val loopDurationMs = (11000f / speedMul).roundToInt().coerceIn(4800, 22000)
    val breathDurationMs = (3400f / speedMul).roundToInt().coerceIn(1800, 6200)

    // Progressive entrance animation (0f -> 1f) so frost webs / aurora / rain / embers sweep across screen
    val revealProgress = remember(theme) { Animatable(0f) }
    LaunchedEffect(theme, enterDurationMs) {
        revealProgress.snapTo(0f)
        revealProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = enterDurationMs, easing = FastOutSlowInEasing)
        )
    }

    val infiniteTransition = rememberInfiniteTransition(label = "screen_cover_loop")
    val motionPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = loopDurationMs, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "cover_motion_phase"
    )
    val pulseBreath by infiniteTransition.animateFloat(
        initialValue = 0.76f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = breathDurationMs, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "cover_pulse_breath"
    )

    val allSeeds = remember {
        List(52) { idx ->
            val h1 = ((idx * 37 + 13) % 97) / 97f
            val h2 = ((idx * 53 + 29) % 89) / 89f
            val h3 = ((idx * 19 + 7) % 41) / 41f
            CoverParticleSeed(
                xFrac = h1,
                yFrac = h2,
                sizeDp = 1.7f + h3 * 3.8f,
                speed = 0.45f + (idx % 5) * 0.22f,
                driftAmp = 0.016f + (idx % 4) * 0.013f,
                phase = idx * 0.63f,
                variant = idx % 5
            )
        }
    }
    val activeParticleCount = (allSeeds.size * intensity).roundToInt().coerceIn(14, allSeeds.size)

    val accentColor = Color(theme.accentArgb)
    val themeIcon = themeIconFor(theme)
    val chipBg = themeChipBackground(theme)
    val actionLabel = when (theme) {
        ScreenCoverTheme.FROST_ICE -> "Cairkan & Lanjutkan"
        ScreenCoverTheme.DARK_CLOCK -> "Sentuh untuk Membuka"
        ScreenCoverTheme.AURORA_NEBULA -> "Buka Kamera"
        ScreenCoverTheme.NEON_RAIN -> "Usap & Lanjutkan"
        ScreenCoverTheme.GOLDEN_EMBERS -> "Sentuh untuk Membuka"
        ScreenCoverTheme.SAKURA_BREEZE -> "Buka Kamera"
    }

    var nowEpochMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(theme) {
        if (theme == ScreenCoverTheme.DARK_CLOCK) {
            while (isActive) {
                nowEpochMs = System.currentTimeMillis()
                val msToNext = (1000L - (nowEpochMs % 1000L)).coerceIn(80L, 1000L) + 15L
                delay(msToNext)
            }
        }
    }
    val localeId = remember { Locale("id", "ID") }
    val darkClockTimeText = remember(nowEpochMs) {
        SimpleDateFormat("HH:mm", localeId).format(Date(nowEpochMs))
    }
    val darkClockSecondsText = remember(nowEpochMs) {
        SimpleDateFormat(":ss", localeId).format(Date(nowEpochMs))
    }
    val darkClockDateText = remember(nowEpochMs / 60_000L) {
        SimpleDateFormat("EEEE, dd MMMM yyyy", localeId).format(Date(nowEpochMs))
    }

    val dismissInteraction = remember { MutableInteractionSource() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clickable(
                interactionSource = dismissInteraction,
                indication = null,
                onClick = onDismiss
            )
            .testTag("frost_screen_cover_overlay")
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val p = revealProgress.value
            when (theme) {
                ScreenCoverTheme.FROST_ICE -> drawFrostIceTheme(
                    seeds = allSeeds,
                    particleCount = activeParticleCount,
                    reveal = p,
                    phase = motionPhase,
                    breath = pulseBreath,
                    intensity = intensity
                )
                ScreenCoverTheme.DARK_CLOCK -> drawDarkClockTheme(
                    seeds = allSeeds,
                    particleCount = activeParticleCount,
                    reveal = p,
                    phase = motionPhase,
                    breath = pulseBreath,
                    intensity = intensity
                )
                ScreenCoverTheme.AURORA_NEBULA -> drawAuroraNebulaTheme(
                    seeds = allSeeds,
                    particleCount = activeParticleCount,
                    reveal = p,
                    phase = motionPhase,
                    breath = pulseBreath,
                    intensity = intensity
                )
                ScreenCoverTheme.NEON_RAIN -> drawNeonRainTheme(
                    seeds = allSeeds,
                    particleCount = activeParticleCount,
                    reveal = p,
                    phase = motionPhase,
                    breath = pulseBreath,
                    intensity = intensity
                )
                ScreenCoverTheme.GOLDEN_EMBERS -> drawGoldenEmbersTheme(
                    seeds = allSeeds,
                    particleCount = activeParticleCount,
                    reveal = p,
                    phase = motionPhase,
                    breath = pulseBreath,
                    intensity = intensity
                )
                ScreenCoverTheme.SAKURA_BREEZE -> drawSakuraBreezeTheme(
                    seeds = allSeeds,
                    particleCount = activeParticleCount,
                    reveal = p,
                    phase = motionPhase,
                    breath = pulseBreath,
                    intensity = intensity
                )
            }
        }

        // Top-Right Floating Dismiss ('X') Button (48.dp touch target)
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .displayCutoutPadding()
                .padding(top = 14.dp, end = 14.dp)
                .size(48.dp)
                .shadow(
                    elevation = 8.dp,
                    shape = CircleShape,
                    ambientColor = Color.Black.copy(alpha = 0.6f),
                    spotColor = Color.Black.copy(alpha = 0.8f),
                    clip = false
                )
                .clip(CircleShape)
                .background(chipBg)
                .border(1.2.dp, accentColor.copy(alpha = 0.62f), CircleShape)
                .clickable(onClick = onDismiss)
                .testTag("dismiss_frost_cover_button")
        ) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Tutup penutup layar",
                tint = Color.White,
                modifier = Modifier.size(22.dp)
            )
        }

        // Top-Left Theme Badge Pill (matching the droplet accent pill from the photo)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .align(Alignment.TopStart)
                .statusBarsPadding()
                .displayCutoutPadding()
                .padding(top = 16.dp, start = 14.dp)
                .clip(CircleShape)
                .background(chipBg)
                .border(1.dp, accentColor.copy(alpha = 0.50f), CircleShape)
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Icon(
                imageVector = if (theme == ScreenCoverTheme.FROST_ICE) Icons.Rounded.WaterDrop else themeIcon,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = "${theme.badgeTitle} • $timeoutLabel",
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                color = Color.White.copy(alpha = 0.94f)
            )
        }

        // Centerpiece: Dark OLED Horology Clock (for DARK_CLOCK) or Optional Frosted Clock Card (other themes)
        if (theme == ScreenCoverTheme.DARK_CLOCK) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 24.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = darkClockTimeText,
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 54.sp,
                        letterSpacing = (-1.5).sp,
                        color = Color(0xFFF8FAFC)
                    )
                    Text(
                        text = darkClockSecondsText,
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 24.sp,
                        color = accentColor,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                }
                if (showClock) {
                    Text(
                        text = darkClockDateText,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xCCCBD5E1),
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Ketuk di mana saja untuk membuka kamera",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0x8894A3B8),
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else if (showClock) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 28.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .background(chipBg.copy(alpha = 0.72f))
                    .border(1.2.dp, accentColor.copy(alpha = 0.48f), RoundedCornerShape(26.dp))
                    .padding(horizontal = 28.dp, vertical = 22.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = 0.22f))
                        .border(1.2.dp, accentColor.copy(alpha = 0.65f), CircleShape)
                ) {
                    Icon(
                        imageVector = themeIcon,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(28.dp)
                    )
                }
                if (liveDateTime.isNotBlank()) {
                    Text(
                        text = liveDateTime,
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = Color.White,
                        textAlign = TextAlign.Center
                    )
                }
                Text(
                    text = theme.subtitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = accentColor,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Ketuk di mana saja untuk melanjutkan kamera",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.78f),
                    textAlign = TextAlign.Center
                )
            }
        }

        // Bottom Floating Wake Pill
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 26.dp)
                .height(48.dp)
                .shadow(
                    elevation = 6.dp,
                    shape = CircleShape,
                    ambientColor = Color.Black.copy(alpha = 0.55f),
                    spotColor = Color.Black.copy(alpha = 0.75f),
                    clip = false
                )
                .clip(CircleShape)
                .background(chipBg)
                .border(1.dp, accentColor.copy(alpha = 0.60f), CircleShape)
                .clickable(onClick = onDismiss)
                .padding(horizontal = 22.dp)
                .testTag("thaw_frost_cover_button")
        ) {
            Icon(
                imageVector = if (theme == ScreenCoverTheme.FROST_ICE) Icons.Rounded.WaterDrop else themeIcon,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(17.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = actionLabel,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        }
    }
}

private fun themeIconFor(theme: ScreenCoverTheme): ImageVector = when (theme) {
    ScreenCoverTheme.FROST_ICE -> Icons.Rounded.AcUnit
    ScreenCoverTheme.DARK_CLOCK -> Icons.Rounded.Schedule
    ScreenCoverTheme.AURORA_NEBULA -> Icons.Rounded.AutoAwesome
    ScreenCoverTheme.NEON_RAIN -> Icons.Rounded.WaterDrop
    ScreenCoverTheme.GOLDEN_EMBERS -> Icons.Rounded.LocalFireDepartment
    ScreenCoverTheme.SAKURA_BREEZE -> Icons.Rounded.LocalFlorist
}

private fun themeChipBackground(theme: ScreenCoverTheme): Color = when (theme) {
    ScreenCoverTheme.FROST_ICE -> Color(0xAD0E2036)
    ScreenCoverTheme.DARK_CLOCK -> Color(0xCC0C0E13)
    ScreenCoverTheme.AURORA_NEBULA -> Color(0xAD071F22)
    ScreenCoverTheme.NEON_RAIN -> Color(0xAD0D1530)
    ScreenCoverTheme.GOLDEN_EMBERS -> Color(0xAD241407)
    ScreenCoverTheme.SAKURA_BREEZE -> Color(0xAD261026)
}

// =========================================================================
// THEME: JAM GELAP (Pitch-Dark OLED Horology Orbital Dial + Sweeping Arc)
// =========================================================================
private fun DrawScope.drawDarkClockTheme(
    seeds: List<CoverParticleSeed>,
    particleCount: Int,
    reveal: Float,
    phase: Float,
    breath: Float,
    intensity: Float
) {
    val w = size.width
    val h = size.height
    val cx = w * 0.5f
    val cy = h * 0.5f
    val center = Offset(cx, cy)

    // Deep pitch-black OLED background
    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xF60F1218), Color(0xFB050608), Color(0xFF020304)),
            center = center,
            radius = maxOf(w, h) * 0.72f
        ),
        alpha = 0.99f * reveal.coerceIn(0.35f, 1f)
    )

    // Subtle floating dark-sky micro dust motes
    val moteCount = (particleCount * 0.6f).roundToInt()
    for (i in 0 until moteCount) {
        val m = seeds[i]
        val twinkle = 0.15f + 0.45f * ((sin(phase * 4f * PI.toFloat() + m.phase * 2.5f) + 1f) * 0.5f)
        val pos = Offset(m.xFrac * w, m.yFrac * h)
        val r = m.sizeDp.dp.toPx() * 0.65f
        val col = if (m.variant == 0) Color(0xFFF59E0B) else Color(0xFF94A3B8)
        drawCircle(col.copy(alpha = twinkle * intensity * reveal), r, pos)
    }

    val dialRadius = (min(w, h) * 0.40f).coerceAtMost(192.dp.toPx()) * reveal
    if (dialRadius <= 8f) return

    // Soft ambient amber halo behind dial
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0x2CF59E0B), Color(0x0E38BDF8), Color.Transparent),
            center = center,
            radius = dialRadius * 1.42f
        ),
        radius = dialRadius * 1.42f,
        center = center,
        alpha = breath * intensity
    )

    // Outer subtle track ring
    drawCircle(
        color = Color(0x28FFFFFF),
        radius = dialRadius,
        center = center,
        style = Stroke(width = 1.4.dp.toPx())
    )
    drawCircle(
        color = Color(0x18FFFFFF),
        radius = dialRadius * 0.86f,
        center = center,
        style = Stroke(width = 1.dp.toPx())
    )

    // 60 Precision horological bezel tick marks
    for (tick in 0 until 60) {
        val angleRad = Math.toRadians((tick * 6.0) - 90.0).toFloat()
        val isMajor = tick % 5 == 0
        val outerR = dialRadius
        val innerR = dialRadius - (if (isMajor) 12.dp.toPx() else 5.5.dp.toPx())
        val tickColor = if (isMajor) Color(0xB8F59E0B) else Color(0x45CBD5E1)
        drawLine(
            color = tickColor.copy(alpha = tickColor.alpha * reveal),
            start = Offset(cx + cos(angleRad) * innerR, cy + sin(angleRad) * innerR),
            end = Offset(cx + cos(angleRad) * outerR, cy + sin(angleRad) * outerR),
            strokeWidth = if (isMajor) 2.dp.toPx() else 1.dp.toPx(),
            cap = StrokeCap.Round
        )
    }

    // Sweeping glowing orbital progress arc + comet dot
    val sweepStartDeg = (phase * 360f) - 90f
    val arcSize = Size(dialRadius * 2f, dialRadius * 2f)
    val arcTopLeft = Offset(cx - dialRadius, cy - dialRadius)
    drawArc(
        color = Color(0xFFF59E0B).copy(alpha = 0.25f * breath),
        startAngle = sweepStartDeg - 85f,
        sweepAngle = 85f,
        useCenter = false,
        topLeft = arcTopLeft,
        size = arcSize,
        style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round)
    )
    drawArc(
        color = Color(0xFFFBBF24).copy(alpha = 0.92f),
        startAngle = sweepStartDeg - 48f,
        sweepAngle = 48f,
        useCenter = false,
        topLeft = arcTopLeft,
        size = arcSize,
        style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
    )
    val dotRad = Math.toRadians(sweepStartDeg.toDouble()).toFloat()
    val dotCenter = Offset(cx + cos(dotRad) * dialRadius, cy + sin(dotRad) * dialRadius)
    drawCircle(Color(0x66FBBF24), 9.dp.toPx() * breath, dotCenter)
    drawCircle(Color(0xFFFFFBEB), 3.5.dp.toPx(), dotCenter)
}

// =========================================================================
// THEME 1: ES BEKU (Frosted Glacial Glass + Corner Frost Webs + Snow Stars)
// =========================================================================
private fun DrawScope.drawFrostIceTheme(
    seeds: List<CoverParticleSeed>,
    particleCount: Int,
    reveal: Float,
    phase: Float,
    breath: Float,
    intensity: Float
) {
    val w = size.width
    val h = size.height

    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xE80A192B), Color(0xDA0E233A), Color(0xE4091829))
        ),
        alpha = 0.96f * reveal.coerceIn(0.25f, 1f)
    )
    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(Color(0x14A4D8FF), Color(0x40548EBD), Color(0x9A89C4EC)),
            center = Offset(w * 0.5f, h * 0.5f),
            radius = maxOf(w, h) * 0.75f
        ),
        alpha = (0.52f + 0.34f * intensity * breath) * reveal
    )

    val sheenAlpha = 0.15f * reveal * breath * intensity
    drawLine(
        color = Color(0xFFD8F0FF).copy(alpha = sheenAlpha),
        start = Offset(w * 0.08f, h * 0.18f),
        end = Offset(w * 0.92f, h * 0.56f),
        strokeWidth = 2.dp.toPx()
    )
    drawLine(
        color = Color(0xFFC4E8FF).copy(alpha = sheenAlpha * 0.85f),
        start = Offset(w * 0.02f, h * 0.72f),
        end = Offset(w * 0.86f, h * 0.24f),
        strokeWidth = 1.4.dp.toPx()
    )

    val webSpan = min(w, h) * (0.40f + 0.18f * intensity) * reveal
    val webAlpha = (0.42f + 0.30f * intensity) * breath
    drawCornerFrostWeb(Offset(0f, 0f), 8f, 82f, webSpan, webAlpha)
    drawCornerFrostWeb(Offset(w, 0f), 98f, 172f, webSpan * 1.06f, webAlpha * 1.08f)
    drawCornerFrostWeb(Offset(0f, h), 278f, 352f, webSpan * 0.96f, webAlpha * 0.96f)
    drawCornerFrostWeb(Offset(w, h), 188f, 262f, webSpan * 1.04f, webAlpha * 1.05f)

    val branchCount = (3 + (intensity * 3f).roundToInt()).coerceAtMost(6)
    for (i in 1..branchCount) {
        val x = w * (i / (branchCount + 1f))
        val len = (32.dp.toPx() + (i % 3) * 18.dp.toPx()) * reveal * intensity
        drawFrostBranch(Offset(x, 0f), (PI / 2.0 + ((i % 2) * 0.24 - 0.12)).toFloat(), len, 0.44f * breath)
        drawFrostBranch(Offset(x, h), (-PI / 2.0 + ((i % 2) * 0.22 - 0.11)).toFloat(), len, 0.44f * breath)
    }

    for (i in 0 until particleCount) {
        val flake = seeds[i]
        val yNorm = (flake.yFrac + phase * flake.speed) % 1f
        val xNorm = (flake.xFrac + sin(phase * 2f * PI.toFloat() + flake.phase) * flake.driftAmp).coerceIn(0f, 1f)
        val center = Offset(xNorm * w, yNorm * h)
        val radiusPx = flake.sizeDp.dp.toPx()
        val alpha = (0.35f + 0.48f * sin(yNorm * PI.toFloat()).coerceAtLeast(0f)) * reveal

        if (flake.variant == 0) {
            drawSnowCrystalStar(center, radiusPx * 2.1f, alpha)
        } else {
            drawCircle(Color(0xFFE0F4FF).copy(alpha = alpha * 0.42f), radiusPx * 2.1f, center)
            drawCircle(Color.White.copy(alpha = alpha), radiusPx, center)
        }
    }
}

// =========================================================================
// THEME 2: AURORA MALAM (Flowing Emerald/Cyan/Violet Ribbons + Starfield)
// =========================================================================
private fun DrawScope.drawAuroraNebulaTheme(
    seeds: List<CoverParticleSeed>,
    particleCount: Int,
    reveal: Float,
    phase: Float,
    breath: Float,
    intensity: Float
) {
    val w = size.width
    val h = size.height
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xEE040C18), Color(0xE8071A24), Color(0xEE050B16))
        ),
        alpha = 0.97f * reveal.coerceIn(0.25f, 1f)
    )

    val ribbonColors = listOf(
        Color(0xFF10B981),
        Color(0xFF22D3EE),
        Color(0xFF8B5CF6)
    )
    ribbonColors.forEachIndexed { idx, color ->
        val path = Path()
        val baseY = h * (0.24f + idx * 0.21f)
        val waveAmp = h * (0.06f + 0.04f * intensity)
        val phaseShift = phase * 2f * PI.toFloat() + idx * 1.9f
        val steps = 20
        for (s in 0..steps) {
            val t = s / steps.toFloat()
            val x = t * w
            val y = baseY + sin(t * 2.5f * PI.toFloat() + phaseShift) * waveAmp
            if (s == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        val strokeW = (58.dp.toPx() + idx * 14.dp.toPx()) * intensity
        drawPath(
            path = path,
            color = color.copy(alpha = (0.14f + 0.14f * intensity) * breath * reveal),
            style = Stroke(width = strokeW, cap = StrokeCap.Round)
        )
        drawPath(
            path = path,
            color = color.copy(alpha = (0.28f + 0.18f * intensity) * breath * reveal),
            style = Stroke(width = strokeW * 0.28f, cap = StrokeCap.Round)
        )
    }

    // Twinkling stars
    for (i in 0 until particleCount) {
        val star = seeds[i]
        val twinkle = 0.30f + 0.70f * ((sin(phase * 4f * PI.toFloat() + star.phase * 3f) + 1f) * 0.5f)
        val center = Offset(star.xFrac * w, star.yFrac * h)
        val r = star.sizeDp.dp.toPx() * 0.85f
        val col = if (star.variant == 0) Color(0xFF6EE7B7) else Color(0xFFE0F2FE)
        drawCircle(col.copy(alpha = twinkle * 0.35f * reveal), r * 2.4f, center)
        drawCircle(Color.White.copy(alpha = twinkle * 0.9f * reveal), r * 0.8f, center)
    }
}

// =========================================================================
// THEME 3: HUJAN NEON (Cyan & Magenta Neon Rain Streaks + Glass Ripples)
// =========================================================================
private fun DrawScope.drawNeonRainTheme(
    seeds: List<CoverParticleSeed>,
    particleCount: Int,
    reveal: Float,
    phase: Float,
    breath: Float,
    intensity: Float
) {
    val w = size.width
    val h = size.height
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xEE080D1E), Color(0xE80F1630), Color(0xEE070C1A))
        ),
        alpha = 0.97f * reveal.coerceIn(0.25f, 1f)
    )
    // Ambient neon glow pools
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0x5522D3EE), Color.Transparent),
            center = Offset(w * 0.18f, h * 0.22f),
            radius = min(w, h) * 0.65f
        ),
        radius = min(w, h) * 0.65f,
        center = Offset(w * 0.18f, h * 0.22f),
        alpha = breath * reveal * intensity
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0x4CE879F9), Color.Transparent),
            center = Offset(w * 0.84f, h * 0.78f),
            radius = min(w, h) * 0.68f
        ),
        radius = min(w, h) * 0.68f,
        center = Offset(w * 0.84f, h * 0.78f),
        alpha = breath * reveal * intensity
    )

    // Falling slanted neon rain streaks & occasional expanding glass droplets
    for (i in 0 until particleCount) {
        val drop = seeds[i]
        val yNorm = (drop.yFrac + phase * (1.25f + drop.speed * 1.4f)) % 1f
        val x = ((drop.xFrac + yNorm * 0.10f) % 1f) * w
        val y = yNorm * h
        val streakLen = (20.dp.toPx() + drop.sizeDp.dp.toPx() * 7.5f) * (0.65f + 0.35f * intensity)
        val color = when (drop.variant) {
            0, 1 -> Color(0xFF38BDF8)
            2 -> Color(0xFFE879F9)
            else -> Color(0xFF818CF8)
        }
        val alpha = (0.35f + 0.50f * sin(yNorm * PI.toFloat()).coerceAtLeast(0f)) * reveal
        drawLine(
            brush = Brush.linearGradient(
                colors = listOf(Color.Transparent, color.copy(alpha = alpha)),
                start = Offset(x - streakLen * 0.14f, y - streakLen),
                end = Offset(x, y)
            ),
            start = Offset(x - streakLen * 0.14f, y - streakLen),
            end = Offset(x, y),
            strokeWidth = (1.3.dp.toPx() + (drop.variant % 2) * 0.7.dp.toPx()),
            cap = StrokeCap.Round
        )
        if (drop.variant == 0) {
            val rippleProgress = (phase * 2.2f + drop.phase) % 1f
            val rippleR = (6.dp.toPx() + rippleProgress * 22.dp.toPx()) * intensity
            drawCircle(
                color = color.copy(alpha = (1f - rippleProgress) * 0.45f * reveal),
                radius = rippleR,
                center = Offset(drop.xFrac * w, (0.25f + drop.yFrac * 0.6f) * h),
                style = Stroke(width = 1.dp.toPx())
            )
        }
    }
}

// =========================================================================
// THEME 4: BARA EMAS (Warm Rising Golden Embers & Firefly Bokeh)
// =========================================================================
private fun DrawScope.drawGoldenEmbersTheme(
    seeds: List<CoverParticleSeed>,
    particleCount: Int,
    reveal: Float,
    phase: Float,
    breath: Float,
    intensity: Float
) {
    val w = size.width
    val h = size.height
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xEE120A05), Color(0xE81C0E06), Color(0xEE261206))
        ),
        alpha = 0.97f * reveal.coerceIn(0.25f, 1f)
    )
    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(Color(0x70F59E0B), Color(0x28EA580C), Color.Transparent),
            center = Offset(w * 0.5f, h * 0.95f),
            radius = maxOf(w, h) * 0.78f
        ),
        alpha = (0.55f + 0.35f * breath) * reveal * intensity
    )

    // Rising embers drifting upward
    for (i in 0 until particleCount) {
        val ember = seeds[i]
        val yNorm = 1f - ((ember.yFrac + phase * (0.65f + ember.speed * 0.85f)) % 1f)
        val xNorm = (ember.xFrac + sin(phase * 3f * PI.toFloat() + ember.phase) * ember.driftAmp * 1.5f)
            .coerceIn(0f, 1f)
        val center = Offset(xNorm * w, yNorm * h)
        val r = ember.sizeDp.dp.toPx()
        val alpha = (0.25f + 0.70f * sin(yNorm * PI.toFloat()).coerceAtLeast(0f)) * reveal
        val col = if (ember.variant % 2 == 0) Color(0xFFFBBF24) else Color(0xFFFB923C)
        drawCircle(col.copy(alpha = alpha * 0.34f), r * 3.0f, center)
        drawCircle(Color(0xFFFFFBEB).copy(alpha = alpha * 0.92f), r * 0.85f, center)
    }
}

// =========================================================================
// THEME 5: KELOPAK SAKURA (Twilight Blossom Mist + Swirling Pink Petals)
// =========================================================================
private fun DrawScope.drawSakuraBreezeTheme(
    seeds: List<CoverParticleSeed>,
    particleCount: Int,
    reveal: Float,
    phase: Float,
    breath: Float,
    intensity: Float
) {
    val w = size.width
    val h = size.height
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xEE180D22), Color(0xE824122B), Color(0xEE170C1F))
        ),
        alpha = 0.97f * reveal.coerceIn(0.25f, 1f)
    )
    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(Color(0x52F472B6), Color(0x22C084FC), Color.Transparent),
            center = Offset(w * 0.82f, h * 0.16f),
            radius = maxOf(w, h) * 0.72f
        ),
        alpha = (0.55f + 0.30f * breath) * reveal * intensity
    )

    for (i in 0 until particleCount) {
        val petal = seeds[i]
        val yNorm = (petal.yFrac + phase * (0.45f + petal.speed * 0.55f)) % 1f
        val xNorm = (petal.xFrac + phase * 0.35f + sin(phase * 2f * PI.toFloat() + petal.phase) * 0.05f) % 1f
        val center = Offset(xNorm * w, yNorm * h)
        val alpha = (0.35f + 0.58f * sin(yNorm * PI.toFloat()).coerceAtLeast(0f)) * reveal
        val petalW = petal.sizeDp.dp.toPx() * 2.8f
        val petalH = petalW * 0.56f
        val spinDeg = (phase * 360f * (if (petal.variant % 2 == 0) 1f else -1f) + petal.phase * 57f)
        val col = if (petal.variant == 0) Color(0xFFFBCFE8) else Color(0xFFF472B6)

        rotate(degrees = spinDeg, pivot = center) {
            drawOval(
                color = col.copy(alpha = alpha * 0.85f),
                topLeft = Offset(center.x - petalW * 0.5f, center.y - petalH * 0.5f),
                size = Size(petalW, petalH)
            )
        }
    }
}

private fun DrawScope.drawCornerFrostWeb(
    origin: Offset,
    startAngleDeg: Float,
    endAngleDeg: Float,
    radius: Float,
    alpha: Float
) {
    if (radius <= 2f) return
    val spokeCount = 6
    val ringCount = 5
    val frostLineColor = Color(0xFFD6F0FF).copy(alpha = alpha)
    val spokeStroke = 1.25.dp.toPx()
    val ringStroke = 0.95.dp.toPx()

    val anglesRad = List(spokeCount) { idx ->
        val t = idx / (spokeCount - 1f)
        Math.toRadians((startAngleDeg + (endAngleDeg - startAngleDeg) * t).toDouble()).toFloat()
    }

    anglesRad.forEachIndexed { idx, angle ->
        val spokeLen = radius * (0.86f + (idx % 2) * 0.14f)
        val end = Offset(origin.x + cos(angle) * spokeLen, origin.y + sin(angle) * spokeLen)
        drawLine(frostLineColor, origin, end, spokeStroke, cap = StrokeCap.Round)

        val mid = Offset(origin.x + cos(angle) * spokeLen * 0.68f, origin.y + sin(angle) * spokeLen * 0.68f)
        val barbLen = spokeLen * 0.16f
        drawLine(
            frostLineColor.copy(alpha = alpha * 0.72f),
            mid,
            Offset(mid.x + cos(angle + 0.55f) * barbLen, mid.y + sin(angle + 0.55f) * barbLen),
            ringStroke,
            cap = StrokeCap.Round
        )
        drawLine(
            frostLineColor.copy(alpha = alpha * 0.72f),
            mid,
            Offset(mid.x + cos(angle - 0.55f) * barbLen, mid.y + sin(angle - 0.55f) * barbLen),
            ringStroke,
            cap = StrokeCap.Round
        )
    }

    for (ring in 1..ringCount) {
        val ringFraction = ring / ringCount.toFloat()
        val ringAlpha = alpha * (1.0f - ringFraction * 0.35f)
        val path = Path()
        anglesRad.forEachIndexed { idx, angle ->
            val r = radius * ringFraction * (0.88f + (idx % 2) * 0.08f)
            val pt = Offset(origin.x + cos(angle) * r, origin.y + sin(angle) * r)
            if (idx == 0) {
                path.moveTo(pt.x, pt.y)
            } else {
                val prevAngle = anglesRad[idx - 1]
                val midAngle = (prevAngle + angle) * 0.5f
                val sagR = r * 0.87f
                val ctrl = Offset(origin.x + cos(midAngle) * sagR, origin.y + sin(midAngle) * sagR)
                path.quadraticTo(ctrl.x, ctrl.y, pt.x, pt.y)
            }
        }
        drawPath(path, Color(0xFFC8ECFF).copy(alpha = ringAlpha), style = Stroke(width = ringStroke, cap = StrokeCap.Round))
    }
}

private fun DrawScope.drawFrostBranch(
    start: Offset,
    angleRad: Float,
    length: Float,
    alpha: Float
) {
    if (length <= 2f) return
    val color = Color(0xFFD6F1FF).copy(alpha = alpha)
    val end = Offset(start.x + cos(angleRad) * length, start.y + sin(angleRad) * length)
    drawLine(color, start, end, 1.1.dp.toPx(), cap = StrokeCap.Round)

    val twig1 = Offset(start.x + cos(angleRad) * length * 0.45f, start.y + sin(angleRad) * length * 0.45f)
    val twig2 = Offset(start.x + cos(angleRad) * length * 0.72f, start.y + sin(angleRad) * length * 0.72f)
    val twigLen = length * 0.34f
    listOf(twig1, twig2).forEach { origin ->
        drawLine(
            color.copy(alpha = alpha * 0.8f),
            origin,
            Offset(origin.x + cos(angleRad + 0.65f) * twigLen, origin.y + sin(angleRad + 0.65f) * twigLen),
            0.85.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawLine(
            color.copy(alpha = alpha * 0.8f),
            origin,
            Offset(origin.x + cos(angleRad - 0.65f) * twigLen, origin.y + sin(angleRad - 0.65f) * twigLen),
            0.85.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.drawSnowCrystalStar(
    center: Offset,
    radius: Float,
    alpha: Float
) {
    val color = Color(0xFFEAF7FF).copy(alpha = alpha)
    val stroke = 1.dp.toPx()
    for (i in 0 until 3) {
        val angle = (i * PI / 3.0).toFloat()
        val dx = cos(angle) * radius
        val dy = sin(angle) * radius
        drawLine(color, Offset(center.x - dx, center.y - dy), Offset(center.x + dx, center.y + dy), stroke, cap = StrokeCap.Round)
    }
    drawCircle(Color.White.copy(alpha = alpha), radius * 0.24f, center)
}

fun formatScreenCoverTimeoutLabel(seconds: Int): String = when {
    seconds <= 0 -> "Mati"
    seconds < 60 -> "$seconds dtk"
    seconds % 60 == 0 -> "${seconds / 60} mnt"
    else -> "${seconds / 60}m ${seconds % 60}d"
}
