package com.example.hello.ui.components

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import com.example.hello.ui.theme.MotionTokens

/**
 * Shared GPU-only tactile press scale modifier (.agents/DESIGN.md: 0.96f press confirmation).
 * Respects [LocalReducedMotion] by omitting positional/scale movement while preserving crisp taps.
 */
fun Modifier.tactilePressScale(
    interactionSource: MutableInteractionSource,
    enabled: Boolean = true,
    pressedScale: Float = 0.96f
): Modifier = composed {
    val isReducedMotion = LocalReducedMotion.current
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled && !isReducedMotion) pressedScale else 1f,
        animationSpec = if (isReducedMotion) {
            snap()
        } else {
            tween(durationMillis = 120, easing = MotionTokens.StrongEaseOut)
        },
        label = "tactilePressScale"
    )
    graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * Asymmetric Emil Kowalski enter transition for floating selection action trays
 * (180ms StrongEaseOut slide + fade; opacity-only under reduced motion).
 */
@Composable
fun selectionTrayEnterTransition(isReducedMotion: Boolean = LocalReducedMotion.current): EnterTransition =
    if (isReducedMotion) {
        fadeIn(tween(durationMillis = 100))
    } else {
        slideInHorizontally(
            animationSpec = tween(durationMillis = 180, easing = MotionTokens.StrongEaseOut),
            initialOffsetX = { it }
        ) + fadeIn(tween(durationMillis = 180, easing = MotionTokens.StrongEaseOut))
    }

/**
 * Asymmetric Emil Kowalski exit transition for floating selection action trays
 * (130ms faster StrongEaseOut slide + fade; opacity-only under reduced motion).
 */
@Composable
fun selectionTrayExitTransition(isReducedMotion: Boolean = LocalReducedMotion.current): ExitTransition =
    if (isReducedMotion) {
        fadeOut(tween(durationMillis = 90))
    } else {
        slideOutHorizontally(
            animationSpec = tween(durationMillis = 130, easing = MotionTokens.StrongEaseOut),
            targetOffsetX = { it }
        ) + fadeOut(tween(durationMillis = 130, easing = MotionTokens.StrongEaseOut))
    }
