package com.example.ui.components

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.material3.ripple
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ShutterAmber

/**
 * Full physical hardware-button modifier that wraps the ENTIRE surface (shadow, clip, background,
 * border, ripple, and content) so the whole button visibly presses downward like a real mechanical key:
 * - Subtle 3D bottom elevation / press depth at rest that collapses flush on touch-down
 * - Pronounced downward travel (translationY) + unmistakable spring compression (scale)
 * - Tactile highlight border flash on press + crisp haptic click + bounded Material ripple
 * - Mechanical bouncy rebound on release
 */
fun Modifier.tactileSurfaceClickable(
    shape: Shape,
    backgroundColor: Color,
    borderColor: Color = Color.Transparent,
    borderWidth: Dp = 1.dp,
    enabled: Boolean = true,
    pressScale: Float = 0.87f,
    pressTranslateY: Dp = 4.dp,
    restElevation: Dp = 5.dp,
    pressGlowColor: Color = ShutterAmber.copy(alpha = 0.65f),
    hapticOnPress: Boolean = true,
    onClick: () -> Unit
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current

    LaunchedEffect(isPressed) {
        if (isPressed && enabled && hapticOnPress) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) pressScale else 1f,
        animationSpec = spring(
            dampingRatio = 0.42f,
            stiffness = 680f
        ),
        label = "tactile_surface_scale"
    )
    val offsetY by animateDpAsState(
        targetValue = if (isPressed && enabled) pressTranslateY else 0.dp,
        animationSpec = spring(
            dampingRatio = 0.46f,
            stiffness = 720f
        ),
        label = "tactile_surface_offset_y"
    )
    val elevation by animateDpAsState(
        targetValue = if (isPressed && enabled) 0.dp else restElevation,
        animationSpec = tween(durationMillis = 70),
        label = "tactile_surface_elevation"
    )
    val animatedBg by animateColorAsState(
        targetValue = backgroundColor,
        animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing),
        label = "tactile_surface_bg"
    )
    val animatedBorder by animateColorAsState(
        targetValue = if (isPressed && enabled) pressGlowColor else borderColor,
        animationSpec = tween(durationMillis = 90),
        label = "tactile_surface_border"
    )
    val effectiveBorderWidth by animateDpAsState(
        targetValue = if (isPressed && enabled) (borderWidth + 0.8.dp) else borderWidth,
        animationSpec = tween(durationMillis = 80),
        label = "tactile_surface_border_width"
    )

    val hasBorder = borderColor != Color.Transparent || (isPressed && enabled)

    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
            translationY = with(density) { offsetY.toPx() }
        }
        .then(
            if (restElevation > 0.dp && backgroundColor != Color.Transparent) {
                Modifier.shadow(
                    elevation = elevation,
                    shape = shape,
                    ambientColor = Color.Black.copy(alpha = 0.65f),
                    spotColor = Color.Black.copy(alpha = 0.8f),
                    clip = false
                )
            } else {
                Modifier
            }
        )
        .clip(shape)
        .background(animatedBg)
        .then(
            if (hasBorder && effectiveBorderWidth > 0.dp) {
                Modifier.border(effectiveBorderWidth, animatedBorder, shape)
            } else {
                Modifier
            }
        )
        .clickable(
            interactionSource = interactionSource,
            indication = ripple(bounded = true, color = ShutterAmber),
            enabled = enabled,
            onClick = onClick
        )
}

/**
 * Lightweight tactile clickable for overlays/chips that manage their own inner background.
 */
fun Modifier.tactileClickable(
    enabled: Boolean = true,
    pressScale: Float = 0.87f,
    pressTranslateY: Dp = 3.5.dp,
    hapticOnPress: Boolean = true,
    onClick: () -> Unit
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current

    LaunchedEffect(isPressed) {
        if (isPressed && enabled && hapticOnPress) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) pressScale else 1f,
        animationSpec = spring(
            dampingRatio = 0.42f,
            stiffness = 680f
        ),
        label = "tactile_scale"
    )
    val offsetY by animateDpAsState(
        targetValue = if (isPressed && enabled) pressTranslateY else 0.dp,
        animationSpec = spring(
            dampingRatio = 0.46f,
            stiffness = 720f
        ),
        label = "tactile_offset_y"
    )
    val pressAlpha by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.88f else 1f,
        animationSpec = tween(durationMillis = 65),
        label = "tactile_alpha"
    )

    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
            translationY = with(density) { offsetY.toPx() }
            alpha = pressAlpha
        }
        .clickable(
            interactionSource = interactionSource,
            indication = ripple(bounded = true),
            enabled = enabled,
            onClick = onClick
        )
}

/**
 * Physical 3D push-down feel for Material Buttons / OutlinedButtons / IconButtons
 * that accept an explicit MutableInteractionSource.
 * Draws a subtle tactile bottom bevel that compresses flat when pressed.
 */
fun Modifier.tactileButtonFeel(
    interactionSource: MutableInteractionSource,
    enabled: Boolean = true,
    pressScale: Float = 0.90f,
    pressTranslateY: Dp = 4.dp,
    bevelColor: Color = Color.Transparent,
    bevelCornerRadius: Dp = 16.dp,
    hapticOnPress: Boolean = true
): Modifier = composed {
    val isPressed by interactionSource.collectIsPressedAsState()
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current

    LaunchedEffect(isPressed) {
        if (isPressed && enabled && hapticOnPress) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) pressScale else 1f,
        animationSpec = spring(
            dampingRatio = 0.42f,
            stiffness = 680f
        ),
        label = "button_tactile_scale"
    )
    val offsetY by animateDpAsState(
        targetValue = if (isPressed && enabled) pressTranslateY else 0.dp,
        animationSpec = spring(
            dampingRatio = 0.46f,
            stiffness = 720f
        ),
        label = "button_tactile_offset_y"
    )
    val bevelDrop by animateDpAsState(
        targetValue = if (isPressed && enabled) 0.dp else 3.5.dp,
        animationSpec = tween(durationMillis = 70),
        label = "button_bevel_drop"
    )

    this
        .then(
            if (bevelColor != Color.Transparent) {
                Modifier.drawBehind {
                    val dropPx = bevelDrop.toPx()
                    if (dropPx > 0.5f) {
                        val r = bevelCornerRadius.toPx()
                        drawRoundRect(
                            color = bevelColor,
                            topLeft = Offset(0f, dropPx),
                            size = size,
                            cornerRadius = CornerRadius(r, r)
                        )
                    }
                }
            } else {
                Modifier
            }
        )
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
            translationY = with(density) { offsetY.toPx() }
        }
}

object SmoothTransitions {
    val screenEnter: EnterTransition =
        fadeIn(tween(200, easing = FastOutSlowInEasing)) +
            slideInVertically(tween(240, easing = FastOutSlowInEasing)) { it / 16 } +
            scaleIn(tween(240, easing = FastOutSlowInEasing), initialScale = 0.965f)

    val screenExit: ExitTransition =
        fadeOut(tween(150, easing = FastOutSlowInEasing)) +
            slideOutVertically(tween(175, easing = FastOutSlowInEasing)) { it / 18 } +
            scaleOut(tween(175, easing = FastOutSlowInEasing), targetScale = 0.965f)

    val viewerEnter: EnterTransition =
        fadeIn(tween(180, easing = FastOutSlowInEasing)) +
            scaleIn(tween(220, easing = FastOutSlowInEasing), initialScale = 0.93f)

    val viewerExit: ExitTransition =
        fadeOut(tween(140, easing = FastOutSlowInEasing)) +
            scaleOut(tween(170, easing = FastOutSlowInEasing), targetScale = 0.94f)
}
