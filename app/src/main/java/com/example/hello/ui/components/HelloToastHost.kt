package com.example.hello.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SnackbarVisuals
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.hello.ui.haptics.LocalHelloHaptics
import com.example.hello.ui.haptics.SemanticHapticType
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Standard display duration constants for Toast Pills (ADR-0027 & countdown timer spec).
 */
const val TOAST_DURATION_ACTIONABLE_MS: Long = 7000L
const val TOAST_DURATION_SAVE_UNDO_MS: Long = 5000L
const val TOAST_DURATION_INFORMATIONAL_MS: Long = 3500L
const val TOAST_DURATION_UNDO_FOLLOWUP_MS: Long = 1800L

/**
 * Resolves the toast display duration based on user intent and action recoverability.
 * Actionable messages (or those with non-blank action labels) receive 7000ms to allow
 * ample time to register and tap "Undo". Informational notices receive standard 3500ms.
 */
fun resolveToastDurationMs(message: String, actionLabel: String? = null): Long {
    if (!actionLabel.isNullOrBlank()) {
        return TOAST_DURATION_ACTIONABLE_MS
    }
    // Informational notices (including restoration confirmations without an action label)
    // dismiss quickly (3500ms) without an extended countdown window.
    val isRecoverableDeletionOrArchive = (message.contains("deleted", ignoreCase = true) ||
        message.contains("archived", ignoreCase = true)) &&
        !message.contains("restored", ignoreCase = true)

    return if (isRecoverableDeletionOrArchive) {
        TOAST_DURATION_ACTIONABLE_MS
    } else {
        TOAST_DURATION_INFORMATIONAL_MS
    }
}

/**
 * Determines whether the slim animated countdown progress bar should be displayed.
 * Only actionable toasts (with a non-blank [actionLabel] or [durationMs] > [TOAST_DURATION_INFORMATIONAL_MS])
 * display the bottom countdown progress line; non-actionable toasts remain clean without any countdown line.
 * Restoration confirmations without an action button never display a countdown progress bar.
 */
fun shouldShowToastCountdown(
    message: String,
    actionLabel: String? = null,
    durationMs: Long = resolveToastDurationMs(message, actionLabel)
): Boolean {
    if (actionLabel.isNullOrBlank() && message.contains("restored", ignoreCase = true)) {
        return false
    }
    return !actionLabel.isNullOrBlank() || durationMs > TOAST_DURATION_INFORMATIONAL_MS
}

/**
 * Linearly computes the remaining fraction of the countdown progress bar.
 * Starts at 1.0f when elapsedMs = 0, and linearly drops to 0.0f when elapsedMs >= totalDurationMs.
 * Clamped strictly between 0.0f and 1.0f.
 */
fun calculateCountdownProgress(elapsedMs: Long, totalDurationMs: Long): Float {
    if (totalDurationMs <= 0L) return 0.0f
    val remainingMs = totalDurationMs - elapsedMs
    return (remainingMs.toFloat() / totalDurationMs.toFloat()).coerceIn(0.0f, 1.0f)
}

/**
 * Semantic tone classification for countdown progress tracks.
 */
enum class ToastProgressTone {
    PRIMARY,
    SECONDARY,
    ERROR
}

/**
 * Resolves the progress track semantic tone based on the toast semantic classification:
 * - DELETE / ALERT -> ERROR
 * - ARCHIVE -> SECONDARY
 * - FAVORITE / SUCCESS -> PRIMARY
 */
fun resolveProgressTone(semanticType: ToastSemanticType): ToastProgressTone = when (semanticType) {
    ToastSemanticType.DELETE, ToastSemanticType.ALERT -> ToastProgressTone.ERROR
    ToastSemanticType.ARCHIVE -> ToastProgressTone.SECONDARY
    ToastSemanticType.FAVORITE, ToastSemanticType.SAVED, ToastSemanticType.SUCCESS -> ToastProgressTone.PRIMARY
}

/**
 * Maps semantic type to concrete theme color given a [ColorScheme].
 */
fun resolveProgressColor(semanticType: ToastSemanticType, colorScheme: ColorScheme): Color =
    when (resolveProgressTone(semanticType)) {
        ToastProgressTone.ERROR -> colorScheme.error
        ToastProgressTone.SECONDARY -> colorScheme.secondary
        ToastProgressTone.PRIMARY -> colorScheme.primary
    }

/**
 * Resolves a high-contrast countdown bar color against the inverted Toast Pill surface
 * (`colorScheme.inverseSurface`). In monochrome themes where `primary` equals `inverseSurface`,
 * falls back to `inverseOnSurface` so the countdown track stays crisp in both Light and Dark modes.
 */
fun resolveToastCountdownBarColor(semanticType: ToastSemanticType, colorScheme: ColorScheme): Color {
    val base = resolveProgressColor(semanticType, colorScheme)
    val luminanceDelta = kotlin.math.abs(base.luminance() - colorScheme.inverseSurface.luminance())
    return if (base == colorScheme.inverseSurface || luminanceDelta < 0.05f) {
        colorScheme.inverseOnSurface
    } else {
        base
    }
}

/**
 * Composable helper resolving progress color from current [MaterialTheme].
 */
@Composable
fun resolveProgressColor(semanticType: ToastSemanticType): Color =
    resolveProgressColor(semanticType, MaterialTheme.colorScheme)

/**
 * Semantic type classification for Toast Pill leading status icons (ADR-0027, ADR-0041).
 */
enum class ToastSemanticType {
    ARCHIVE,
    DELETE,
    FAVORITE,
    ALERT,
    SAVED,
    SUCCESS
}

fun resolveToastSemanticType(message: String): ToastSemanticType = when {
    message.contains("archive", ignoreCase = true) -> ToastSemanticType.ARCHIVE
    message.contains("favorit", ignoreCase = true) || message.contains("star", ignoreCase = true) -> ToastSemanticType.FAVORITE
    message.contains("delete", ignoreCase = true) || message.contains("remove", ignoreCase = true) -> ToastSemanticType.DELETE
    message.contains("error", ignoreCase = true) ||
        message.contains("fail", ignoreCase = true) ||
        message.contains("no ", ignoreCase = true) ||
        message.contains("unable", ignoreCase = true) ||
        message.contains("could not", ignoreCase = true) ||
        message.contains("please enter", ignoreCase = true) ||
        message.contains("unavailable", ignoreCase = true) ||
        message.contains("denied", ignoreCase = true) -> ToastSemanticType.ALERT
    message.contains("saved", ignoreCase = true) ||
        message.contains("added memory", ignoreCase = true) ||
        message.contains("logged encounter", ignoreCase = true) ||
        (message.contains("added ", ignoreCase = true) && message.contains("to contacts", ignoreCase = true)) ||
        message.contains("contact updated", ignoreCase = true) -> ToastSemanticType.SAVED
    else -> ToastSemanticType.SUCCESS
}

const val TOAST_PILL_TEST_TAG = "HelloToastPill"
const val TOAST_COUNTDOWN_BAR_TEST_TAG = "HelloToastCountdownBar"

object HelloToastDefaults {
    val BOTTOM_MARGIN_DP: Dp = 8.dp
}

val LocalReducedMotion = staticCompositionLocalOf { false }

object HelloToastMotionDefaults {
    // Emil Kowalski strong ease-out curve: cubic-bezier(0.23, 1, 0.32, 1)
    val EASE_OUT = CubicBezierEasing(0.23f, 1f, 0.32f, 1f)
    const val ENTER_DURATION_MS = 220
    const val EXIT_DURATION_MS = 150
    const val EXIT_FADE_DURATION_MS = 130
    const val SWIPE_EXIT_DURATION_MS = 140
    const val REDUCED_MOTION_FADE_MS = 150
    const val ACTION_PRESS_DURATION_MS = 160
    const val SCALE_SUBTLE = 0.97f
    const val SWIPE_MIN_SCALE = 0.96f
    const val EXIT_SCALE = 0.95f
    const val SWIPE_DISMISS_WIDTH_FRACTION = 0.35f
    val SWIPE_MIN_DISTANCE_DP: Dp = 72.dp
    val SWIPE_MIN_VELOCITY_DP_PER_SEC: Dp = 800.dp
    val BOTTOM_ORIGIN = TransformOrigin(0.5f, 1f)

    fun enterTransition(isReducedMotion: Boolean = false): EnterTransition {
        if (isReducedMotion) {
            return fadeIn(animationSpec = tween(durationMillis = REDUCED_MOTION_FADE_MS, easing = EASE_OUT))
        }
        val slideSpec = tween<IntOffset>(durationMillis = ENTER_DURATION_MS, easing = EASE_OUT)
        val floatSpec = tween<Float>(durationMillis = ENTER_DURATION_MS, easing = EASE_OUT)
        return slideInVertically(
            animationSpec = slideSpec,
            initialOffsetY = { it / 4 }
        ) + fadeIn(
            animationSpec = floatSpec
        ) + scaleIn(
            animationSpec = floatSpec,
            initialScale = SCALE_SUBTLE,
            transformOrigin = BOTTOM_ORIGIN
        )
    }

    fun exitTransition(isReducedMotion: Boolean = false): ExitTransition {
        if (isReducedMotion) {
            return fadeOut(animationSpec = tween(durationMillis = REDUCED_MOTION_FADE_MS, easing = EASE_OUT))
        }
        val scaleSpec = tween<Float>(durationMillis = EXIT_DURATION_MS, easing = EASE_OUT)
        val fadeSpec = tween<Float>(durationMillis = EXIT_FADE_DURATION_MS, easing = EASE_OUT)
        return fadeOut(
            animationSpec = fadeSpec
        ) + scaleOut(
            animationSpec = scaleSpec,
            targetScale = EXIT_SCALE,
            transformOrigin = TransformOrigin.Center
        )
    }
}

enum class ToastSwipeDirection {
    LEFT,
    RIGHT
}

/**
 * Resolves whether a completed horizontal drag/flick on a Toast Pill commits a dismissal.
 * Dismisses when drag distance passes max(35% of pill width, [minDistancePx]) OR when release
 * velocity meets [minVelocityPxPerSec] in the same direction as the drag.
 */
fun resolveToastSwipeDismissDirection(
    offsetPx: Float,
    velocityPxPerSec: Float,
    pillWidthPx: Float,
    minDistancePx: Float,
    minVelocityPxPerSec: Float
): ToastSwipeDirection? {
    val distanceThreshold = maxOf(pillWidthPx * HelloToastMotionDefaults.SWIPE_DISMISS_WIDTH_FRACTION, minDistancePx)
    if (offsetPx >= distanceThreshold || (offsetPx > 0f && velocityPxPerSec >= minVelocityPxPerSec)) {
        return ToastSwipeDirection.RIGHT
    }
    if (offsetPx <= -distanceThreshold || (offsetPx < 0f && velocityPxPerSec <= -minVelocityPxPerSec)) {
        return ToastSwipeDirection.LEFT
    }
    return null
}

/**
 * Computes progressive Toast Pill opacity (1f -> 0f) as it is dragged horizontally across its width.
 */
fun calculateToastSwipeAlpha(offsetPx: Float, pillWidthPx: Float): Float {
    if (pillWidthPx <= 0f) return 1f
    val fraction = (kotlin.math.abs(offsetPx) / pillWidthPx).coerceIn(0f, 1f)
    return (1f - fraction).coerceIn(0f, 1f)
}

/**
 * Computes subtle Sonner-style Toast Pill scale recession (1f -> 0.96f) during horizontal swipe.
 */
fun calculateToastSwipeScale(offsetPx: Float, pillWidthPx: Float): Float {
    if (pillWidthPx <= 0f) return 1f
    val fraction = (kotlin.math.abs(offsetPx) / pillWidthPx).coerceIn(0f, 1f)
    return 1f - (1f - HelloToastMotionDefaults.SWIPE_MIN_SCALE) * fraction
}

/**
 * Resolves whether a Toast Pill body can navigate to a Contact Profile Screen.
 * Returns the target Contact ID only when present and different from the currently viewed profile.
 */
fun resolveToastTapTargetContactId(
    targetContactId: String?,
    activeContactId: String? = null
): String? {
    val trimmed = targetContactId?.trim().orEmpty()
    if (trimmed.isEmpty() || trimmed == activeContactId) {
        return null
    }
    return trimmed
}

/**
 * Custom [SnackbarVisuals] carrying the explicit countdown display duration and optional
 * single-Contact target ID for tapping the pill body to open the Contact Profile Screen.
 */
class HelloToastVisuals(
    override val message: String,
    override val actionLabel: String? = null,
    override val withDismissAction: Boolean = false,
    val durationMs: Long = resolveToastDurationMs(message, actionLabel),
    override val duration: SnackbarDuration = SnackbarDuration.Indefinite,
    val semanticTypeOverride: ToastSemanticType? = null,
    val targetContactId: String? = null
) : SnackbarVisuals

/**
 * Displays a Toast Pill with an intentional display duration matching the countdown progress bar.
 * Uses [withTimeoutOrNull] around [SnackbarHostState.showSnackbar] so that actionable messages
 * stay visible for the full [durationMs] (e.g. 7000ms), and cancels cleanly when timeout elapses
 * if no user action was performed.
 */
suspend fun SnackbarHostState.showHelloToast(
    message: String,
    actionLabel: String? = null,
    durationMs: Long = resolveToastDurationMs(message, actionLabel),
    semanticType: ToastSemanticType? = null,
    targetContactId: String? = null
): SnackbarResult {
    currentSnackbarData?.dismiss()
    val visuals = HelloToastVisuals(
        message = message,
        actionLabel = actionLabel,
        durationMs = durationMs,
        duration = SnackbarDuration.Indefinite,
        semanticTypeOverride = semanticType,
        targetContactId = targetContactId
    )
    val result = withTimeoutOrNull(durationMs) {
        showSnackbar(visuals)
    }
    return result ?: run {
        currentSnackbarData?.dismiss()
        SnackbarResult.Dismissed
    }
}

/**
 * Reusable HelloToastHost component implementing the Toast Pill canonical design (ADR-0026):
 * - Elevated tactile pill capsule (RoundedCornerShape(24.dp))
 * - Warm earthy border and subtle shadow for physical depth
 * - Subtle leading status icon paired with concise message text
 * - Dynamic adaptive clearance preventing overlap with FloatingBottomDock or system navigation bars
 */
@Composable
fun HelloToastHost(
    hostState: SnackbarHostState,
    modifier: Modifier = Modifier,
    isReducedMotion: Boolean = LocalReducedMotion.current,
    activeContactId: String? = null,
    onToastBodyClick: ((String) -> Unit)? = null
) {
    val currentData = hostState.currentSnackbarData
    val haptics = LocalHelloHaptics.current
    LaunchedEffect(currentData) {
        if (currentData != null) {
            val durationMs = when (currentData.visuals.duration) {
                SnackbarDuration.Short -> 4000L
                SnackbarDuration.Long -> 10000L
                SnackbarDuration.Indefinite -> Long.MAX_VALUE
            }
            if (durationMs != Long.MAX_VALUE) {
                delay(durationMs)
                currentData.dismiss()
            }
        }
    }

    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.BottomCenter
    ) {
        AnimatedContent(
            targetState = currentData,
            transitionSpec = {
                HelloToastMotionDefaults.enterTransition(isReducedMotion) togetherWith
                    HelloToastMotionDefaults.exitTransition(isReducedMotion) using
                    SizeTransform(clip = false)
            },
            contentAlignment = Alignment.BottomCenter,
            label = "HelloToastHostTransition"
        ) { snackbarData ->
            if (snackbarData != null) {
                val message = snackbarData.visuals.message
                val actionLabel = snackbarData.visuals.actionLabel
                val helloVisuals = snackbarData.visuals as? HelloToastVisuals
                val durationMs = helloVisuals?.durationMs
                    ?: resolveToastDurationMs(message, actionLabel)
                val tappableContactId = if (onToastBodyClick != null) {
                    resolveToastTapTargetContactId(
                        targetContactId = helloVisuals?.targetContactId,
                        activeContactId = activeContactId
                    )
                } else {
                    null
                }
                SwipeToDismissToastContainer(
                    dismissKey = snackbarData,
                    isReducedMotion = isReducedMotion,
                    onDismiss = { snackbarData.dismiss() }
                ) { isDismissing ->
                    HelloToastPill(
                        message = message,
                        actionLabel = actionLabel,
                        durationMs = durationMs,
                        semanticTypeOverride = helloVisuals?.semanticTypeOverride,
                        onAction = { if (!isDismissing) snackbarData.performAction() },
                        onBodyClick = if (tappableContactId != null && onToastBodyClick != null) {
                            {
                                if (!isDismissing) {
                                    haptics.perform(SemanticHapticType.EDIT_ENTRY)
                                    snackbarData.dismiss()
                                    onToastBodyClick(tappableContactId)
                                }
                            }
                        } else {
                            null
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun SwipeToDismissToastContainer(
    dismissKey: Any,
    isReducedMotion: Boolean,
    onDismiss: () -> Unit,
    content: @Composable (isDismissing: Boolean) -> Unit
) {
    val density = LocalDensity.current
    val haptics = LocalHelloHaptics.current
    val scope = rememberCoroutineScope()
    val offsetX = remember(dismissKey) { Animatable(0f) }
    var accumulatedDragPx by remember(dismissKey) { mutableFloatStateOf(0f) }
    var pillWidthPx by remember(dismissKey) { mutableFloatStateOf(0f) }
    var isDismissing by remember(dismissKey) { mutableStateOf(false) }

    val minDistancePx = with(density) { HelloToastMotionDefaults.SWIPE_MIN_DISTANCE_DP.toPx() }
    val minVelocityPxPerSec = with(density) { HelloToastMotionDefaults.SWIPE_MIN_VELOCITY_DP_PER_SEC.toPx() }

    val draggableState = rememberDraggableState { delta ->
        if (!isDismissing) {
            accumulatedDragPx += delta
            val nextOffset = accumulatedDragPx
            scope.launch {
                offsetX.snapTo(nextOffset)
            }
        }
    }

    Box(
        modifier = Modifier
            .onSizeChanged { size ->
                if (size.width > 0) {
                    pillWidthPx = size.width.toFloat()
                }
            }
            .draggable(
                state = draggableState,
                orientation = Orientation.Horizontal,
                enabled = !isDismissing,
                onDragStarted = {
                    accumulatedDragPx = offsetX.value
                },
                onDragStopped = { velocity ->
                    if (isDismissing) return@draggable
                    val effectiveWidth = pillWidthPx.coerceAtLeast(minDistancePx * 2f)
                    val direction = resolveToastSwipeDismissDirection(
                        offsetPx = accumulatedDragPx,
                        velocityPxPerSec = velocity,
                        pillWidthPx = effectiveWidth,
                        minDistancePx = minDistancePx,
                        minVelocityPxPerSec = minVelocityPxPerSec
                    )
                    if (direction != null) {
                        isDismissing = true
                        haptics.perform(SemanticHapticType.THRESHOLD_ACTIVATION)
                        val targetX = if (direction == ToastSwipeDirection.RIGHT) {
                            effectiveWidth * 1.05f
                        } else {
                            -effectiveWidth * 1.05f
                        }
                        scope.launch {
                            offsetX.animateTo(
                                targetValue = targetX,
                                initialVelocity = if (isReducedMotion) 0f else velocity,
                                animationSpec = tween(
                                    durationMillis = if (isReducedMotion) {
                                        HelloToastMotionDefaults.REDUCED_MOTION_FADE_MS
                                    } else {
                                        HelloToastMotionDefaults.SWIPE_EXIT_DURATION_MS
                                    },
                                    easing = HelloToastMotionDefaults.EASE_OUT
                                )
                            )
                            onDismiss()
                        }
                    } else {
                        accumulatedDragPx = 0f
                        scope.launch {
                            offsetX.animateTo(
                                targetValue = 0f,
                                animationSpec = if (isReducedMotion) {
                                    tween(
                                        durationMillis = HelloToastMotionDefaults.REDUCED_MOTION_FADE_MS,
                                        easing = HelloToastMotionDefaults.EASE_OUT
                                    )
                                } else {
                                    spring(
                                        dampingRatio = 0.85f,
                                        stiffness = 500f
                                    )
                                }
                            )
                        }
                    }
                }
            )
            .graphicsLayer {
                val currentOffset = offsetX.value
                val effectiveWidth = pillWidthPx.coerceAtLeast(1f)
                translationX = if (isReducedMotion) 0f else currentOffset
                alpha = calculateToastSwipeAlpha(currentOffset, effectiveWidth)
                val scale = if (isReducedMotion) 1f else calculateToastSwipeScale(currentOffset, effectiveWidth)
                scaleX = scale
                scaleY = scale
            }
    ) {
        content(isDismissing)
    }
}

/**
 * Slim animated countdown progress track rendered along the bottom edge of the Toast Pill capsule.
 * Height defaults to 2.5dp and is cleanly clipped to the pill capsule shape.
 */
@Composable
fun HelloToastCountdownBar(
    progress: Float,
    color: Color,
    modifier: Modifier = Modifier,
    trackColor: Color = color.copy(alpha = 0.15f),
    height: Dp = 2.5.dp
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .testTag(TOAST_COUNTDOWN_BAR_TEST_TAG)
    ) {
        val clampedProgress = progress.coerceIn(0f, 1f)
        // Background track
        drawRect(
            color = trackColor,
            topLeft = Offset.Zero,
            size = size
        )
        // Active countdown line shrinking from full width down to 0
        if (clampedProgress > 0f) {
            drawRect(
                color = color,
                topLeft = Offset.Zero,
                size = Size(width = size.width * clampedProgress, height = size.height)
            )
        }
    }
}

const val TOAST_BODY_OPEN_PROFILE_LABEL = "Open profile"

@Composable
fun HelloToastPill(
    message: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    durationMs: Long = resolveToastDurationMs(message, actionLabel),
    progressOverride: Float? = null,
    semanticTypeOverride: ToastSemanticType? = null,
    onAction: () -> Unit = {},
    onBodyClick: (() -> Unit)? = null
) {
    val semanticType = semanticTypeOverride ?: resolveToastSemanticType(message)
    val leadingIcon = when (semanticType) {
        ToastSemanticType.ARCHIVE -> HelloIcons.Archive
        ToastSemanticType.DELETE -> HelloIcons.Trash2
        ToastSemanticType.FAVORITE -> HelloIcons.StarFilled
        ToastSemanticType.ALERT -> HelloIcons.Info
        ToastSemanticType.SAVED, ToastSemanticType.SUCCESS -> HelloIcons.CheckCircle
    }
    val progressColor = resolveProgressColor(semanticType)
    val countdownBarColor = resolveToastCountdownBarColor(semanticType, MaterialTheme.colorScheme)
    val showCountdown = shouldShowToastCountdown(message, actionLabel, durationMs)

    val progressAnimatable = remember(message) { Animatable(1.0f) }

    LaunchedEffect(message, durationMs, showCountdown) {
        if (showCountdown && progressOverride == null) {
            progressAnimatable.snapTo(1.0f)
            progressAnimatable.animateTo(
                targetValue = 0.0f,
                animationSpec = tween(
                    durationMillis = durationMs.toInt().coerceAtLeast(0),
                    easing = LinearEasing
                )
            )
        }
    }

    val currentProgress = progressOverride ?: progressAnimatable.value
    val pillShape = androidx.compose.foundation.shape.RoundedCornerShape(24.dp)

    val toastBackground = MaterialTheme.colorScheme.inverseSurface
    val toastTextColor = MaterialTheme.colorScheme.inverseOnSurface
    val toastBorderColor = MaterialTheme.colorScheme.outlineVariant
    val toastActionColor = MaterialTheme.colorScheme.inverseOnSurface

    val hasAction = !actionLabel.isNullOrBlank()
    val isBodyTappable = onBodyClick != null
    val isReducedMotion = LocalReducedMotion.current
    val bodyInteractionSource = remember { MutableInteractionSource() }
    val isBodyPressed by bodyInteractionSource.collectIsPressedAsState()
    val bodyScale by animateFloatAsState(
        targetValue = if (isBodyTappable && isBodyPressed && !isReducedMotion) {
            HelloToastMotionDefaults.SCALE_SUBTLE
        } else {
            1f
        },
        animationSpec = tween(
            durationMillis = HelloToastMotionDefaults.ACTION_PRESS_DURATION_MS,
            easing = HelloToastMotionDefaults.EASE_OUT
        ),
        label = "ToastBodyPressScale"
    )
    val messageStyle = MaterialTheme.typography.bodyMedium.copy(
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp
    )
    val leadingVisualHeight = if (semanticType == ToastSemanticType.SAVED) 22.dp else 18.dp
    val firstLineHeightDp = with(LocalDensity.current) { messageStyle.lineHeight.toDp() }
    val (iconTopOffset, textTopOffset) = OpticalGeometry.firstLineAlignmentOffsets(
        firstLineHeight = firstLineHeightDp,
        iconSize = leadingVisualHeight
    )
    val toastContentPadding = if (hasAction) {
        // Actionable toast houses a 48dp min-height button; keep total pill compact (~52dp)
        androidx.compose.foundation.layout.PaddingValues(
            start = 0.dp,
            top = 2.dp,
            end = 6.dp,
            bottom = 2.dp
        )
    } else {
        OpticalGeometry.iconLabelPillPadding(
            verticalPadding = 11.dp,
            horizontalPadding = 16.dp,
            pillHeight = 42.dp,
            iconSize = leadingVisualHeight,
            cornerRadius = 21.dp,
            contentHeight = firstLineHeightDp
        )
    }

    val surfaceTapModifier = if (isBodyTappable && !hasAction) {
        Modifier.clickable(
            interactionSource = bodyInteractionSource,
            indication = null,
            onClickLabel = TOAST_BODY_OPEN_PROFILE_LABEL,
            onClick = { onBodyClick?.invoke() }
        )
    } else {
        Modifier.pointerInput(Unit) {
            detectTapGestures { /* absorb taps on the pill body without TalkBack click semantics */ }
        }
    }

    Surface(
        shape = pillShape,
        color = toastBackground,
        contentColor = toastTextColor,
        border = BorderStroke(
            width = 1.dp,
            color = toastBorderColor
        ),
        modifier = modifier
            .padding(horizontal = 24.dp)
            .graphicsLayer {
                scaleX = bodyScale
                scaleY = bodyScale
            }
            .shadow(
                elevation = 4.dp,
                shape = pillShape,
                ambientColor = Color.Black.copy(alpha = 0.08f),
                spotColor = Color.Black.copy(alpha = 0.12f)
            )
            .clip(pillShape)
            .widthIn(max = 380.dp)
            .then(surfaceTapModifier)
            .testTag(TOAST_PILL_TEST_TAG)
    ) {
        Box(
            modifier = Modifier.clip(pillShape)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = if (hasAction) {
                    Modifier
                        .fillMaxWidth()
                        .padding(toastContentPadding)
                } else {
                    Modifier.padding(toastContentPadding)
                }
            ) {
                // Inner Row locks leading icon onto line 1 when message wraps to 2 lines,
                // while remaining vertically centered against any trailing action button.
                val bodyTapModifier = if (isBodyTappable && hasAction) {
                    Modifier
                        .heightIn(min = 48.dp)
                        .clickable(
                            interactionSource = bodyInteractionSource,
                            indication = null,
                            onClickLabel = TOAST_BODY_OPEN_PROFILE_LABEL,
                            onClick = { onBodyClick?.invoke() }
                        )
                } else {
                    Modifier
                }
                Box(
                    contentAlignment = Alignment.CenterStart,
                    modifier = Modifier
                        .weight(1f, fill = hasAction)
                        .then(bodyTapModifier)
                        .then(
                            if (hasAction) {
                                Modifier.padding(start = 14.dp, top = 9.dp, bottom = 9.dp)
                            } else {
                                Modifier
                            }
                        )
                ) {
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (semanticType == ToastSemanticType.SAVED) {
                            AnimatedHelloMark(
                                mode = HelloMarkAnimationMode.SAVED,
                                width = 22.dp,
                                color = toastTextColor,
                                contentDescription = null,
                                playKey = message,
                                modifier = Modifier.padding(top = iconTopOffset)
                            )
                        } else {
                            val resolvedIconTint = when (semanticType) {
                                ToastSemanticType.DELETE, ToastSemanticType.ALERT -> progressColor
                                ToastSemanticType.ARCHIVE, ToastSemanticType.FAVORITE, ToastSemanticType.SUCCESS, ToastSemanticType.SAVED -> toastTextColor
                            }
                            Icon(
                                imageVector = leadingIcon,
                                contentDescription = null,
                                tint = resolvedIconTint,
                                modifier = Modifier
                                    .padding(top = iconTopOffset)
                                    .size(leadingVisualHeight)
                            )
                        }

                        Text(
                            text = message,
                            style = messageStyle,
                            color = toastTextColor,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .padding(top = textTopOffset)
                                .weight(1f, fill = hasAction)
                        )
                    }
                }

                if (hasAction) {
                    val actionInteractionSource = remember { MutableInteractionSource() }
                    val isActionPressed by actionInteractionSource.collectIsPressedAsState()
                    val actionScale by animateFloatAsState(
                        targetValue = if (isActionPressed && !isReducedMotion) HelloToastMotionDefaults.SCALE_SUBTLE else 1f,
                        animationSpec = tween(
                            durationMillis = HelloToastMotionDefaults.ACTION_PRESS_DURATION_MS,
                            easing = HelloToastMotionDefaults.EASE_OUT
                        ),
                        label = "ToastActionPressScale"
                    )
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .graphicsLayer {
                                scaleX = actionScale
                                scaleY = actionScale
                            }
                            .heightIn(min = 48.dp)
                            .clip(CircleShape)
                            .clickable(
                                interactionSource = actionInteractionSource,
                                indication = null,
                                onClick = onAction
                            )
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = actionLabel,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp
                            ),
                            color = toastActionColor
                        )
                    }
                }
            }

            if (showCountdown) {
                HelloToastCountdownBar(
                    progress = currentProgress,
                    color = countdownBarColor,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                )
            }
        }
    }
}

