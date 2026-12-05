package com.example.hello.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize

/**
 * Centralized Animation Vocabulary & Motion Tokens for "Hello", aligned with PixelPlayer's
 * Material 3 Expressive motion specs and optimized with pre-allocated static TweenSpecs
 * for zero-allocation execution on low-end devices.
 */
object MotionTokens {
    // 1. Floating Dock Sliding Indicator Pill spring tokens (ADR-0044: calm underdamped interactive spring)
    const val PILL_SPRING_DAMPING = Spring.DampingRatioNoBouncy
    const val PILL_SPRING_STIFFNESS = 500f
    const val DOCK_INTERACTIVE_SPRING_DAMPING = 0.84f
    const val DOCK_INTERACTIVE_SPRING_STIFFNESS = 360f
    const val DOCK_INTERACTIVE_SPRING_VISIBILITY_THRESHOLD = 0.001f

    // 2. PixelPlayer Bottom-Nav Root Transition (Home <-> Relationship Terminology tab)
    // Base duration for bottom-nav switches at 1x (at 0.5x system scale = ~190ms).
    const val BOTTOM_NAV_TRANSITION_DURATION = 380
    const val BOTTOM_NAV_FADE_DURATION = BOTTOM_NAV_TRANSITION_DURATION / 2 // 190ms
    const val SCREEN_SLIDE_DURATION_MS = BOTTOM_NAV_TRANSITION_DURATION
    const val SCREEN_SLIDE_OFFSET_DIVISOR = 2 // 50% horizontal offset (it * 0.5f)

    // Fallback spring constants for screen slide if spring physics are chosen
    const val SCREEN_SLIDE_SPRING_DAMPING = Spring.DampingRatioNoBouncy
    const val SCREEN_SLIDE_SPRING_STIFFNESS = 500f
    const val SCREEN_FADE_SPRING_DAMPING = Spring.DampingRatioNoBouncy
    const val SCREEN_FADE_SPRING_STIFFNESS = 500f
    const val SCREEN_FADE_MIN_ALPHA = 0.0f

    // 3. Tab Label / Icon Color Crossfade, Bar Hide & Speed Dial Scrim
    const val TAB_COLOR_TWEEN_DURATION_MS = 160
    const val NAV_BAR_HIDE_DURATION_MS = 220
    const val SCRIM_FADE_IN_DURATION_MS = 180
    const val SCRIM_FADE_OUT_DURATION_MS = 140

    // 4. Interactive Shortcut Badge Press Feedback (.agents/DESIGN.md: 0.96f press confirmation)
    const val BADGE_PRESS_SPRING_DAMPING = Spring.DampingRatioNoBouncy
    const val BADGE_PRESS_SPRING_STIFFNESS = Spring.StiffnessMedium
    const val BADGE_PRESSED_SCALE = 0.96f

    // 5. Synchronized Tab & Root Screen Transition Duration (380ms MD3 Expressive)
    const val TAB_TRANSITION_DURATION_MS = BOTTOM_NAV_TRANSITION_DURATION
    const val TRANSITION_MS = BOTTOM_NAV_TRANSITION_DURATION

    // 6. Hierarchical Push/Pop Durations (matching PixelPlayer Transitions.kt)
    const val AOSP_TRANSITION_DURATION = 350
    const val TRANSITION_DURATION = 450
    const val DETAIL_SLIDE_DURATION_MS = AOSP_TRANSITION_DURATION

    // 7. Avatar Selection Badge Transition (Ease-Out entry & exit)
    const val AVATAR_SELECTION_ENTER_DURATION_MS = 180
    const val AVATAR_SELECTION_EXIT_DURATION_MS = 140
    const val AVATAR_SELECTION_FADE_IN_DURATION_MS = 140
    const val AVATAR_SELECTION_FADE_OUT_DURATION_MS = 100
    const val AVATAR_SELECTION_INITIAL_SCALE = 0.45f
    const val AVATAR_SELECTION_EXIT_SCALE = 0.45f
    val AvatarSelectionEasing = FastOutSlowInEasing

    // Material 3 Expressive: Emphasized easing (matches Material Motion spec & PixelPlayer)
    // cubic-bezier(0.2, 0.0, 0.0, 1.0): fast responsive start, long smooth ease-out settle
    val M3EmphasizedEasing = CubicBezierEasing(0.2f, 0.0f, 0.0f, 1.0f)
    val BottomNavEasing = M3EmphasizedEasing
    val M3Easing = M3EmphasizedEasing
    val EaseInOut = M3EmphasizedEasing

    // /animate canonical curves (Emil Kowalski design engineering tokens):
    // Strong ease-out for entering/exiting UI and immediate tactile responsiveness
    val StrongEaseOut = CubicBezierEasing(0.23f, 1.0f, 0.32f, 1.0f)
    // Strong ease-in-out for on-screen movement and shape morphing
    val StrongEaseInOut = CubicBezierEasing(0.77f, 0.0f, 0.175f, 1.0f)
    val NavBarHideEasing = StrongEaseOut

    // Decelerate for elements entering the screen (mirror of EmphasizedAccelerateEasing)
    val EmphasizedDecelerateEasing = CubicBezierEasing(0.2f, 0.85f, 0.7f, 1f)

    // Accelerate for elements leaving the screen
    val EmphasizedAccelerateEasing = CubicBezierEasing(0.3f, 0f, 0.8f, 0.15f)

    // Emil Kowalski Smooth Deceleration curve
    val EaseOutDecelerate = CubicBezierEasing(0.16f, 1.0f, 0.3f, 1.0f)

    // Brand-mark handwriting easing (ADR-0041): calm, zero-bounce ease-in-out
    // matching cubic-bezier(0.4, 0.0, 0.2, 1.0) for Hello Mark Motion strokes
    val BrandMarkEasing = FastOutSlowInEasing

    /**
     * Timing and choreography tokens for Hello Mark Motion ("Writing it down", ADR-0041).
     */
    object HelloMarkMotion {
        // App launch (badge already present from system splash; squiggle writes across + hold + fade out)
        const val LAUNCH_SQUIGGLE_DELAY_MS = 0
        const val LAUNCH_SQUIGGLE_DURATION_MS = 480
        const val LAUNCH_TOTAL_DURATION_MS = LAUNCH_SQUIGGLE_DELAY_MS + LAUNCH_SQUIGGLE_DURATION_MS
        const val LAUNCH_HOLD_MS = 140
        const val LAUNCH_REDUCED_MOTION_HOLD_MS = 180
        const val LAUNCH_EXIT_FADE_MS = 220

        // Welcome / About Hello (1.9 s horizontal mark + "hello" wordmark)
        const val WELCOME_BAND_DELAY_MS = 0
        const val WELCOME_BAND_DURATION_MS = 220
        const val WELCOME_OUTLINE_DELAY_MS = 140
        const val WELCOME_OUTLINE_DURATION_MS = 420
        const val WELCOME_SQUIGGLE_DELAY_MS = 380
        const val WELCOME_SQUIGGLE_DURATION_MS = 700
        const val WELCOME_LETTER_BASE_DELAY_MS = 1050
        const val WELCOME_LETTER_STAGGER_MS = 90
        const val WELCOME_LETTER_DURATION_MS = 260
        const val WELCOME_LETTER_COUNT = 5
        const val WELCOME_TOTAL_DURATION_MS =
            WELCOME_LETTER_BASE_DELAY_MS + (WELCOME_LETTER_COUNT - 1) * WELCOME_LETTER_STAGGER_MS + WELCOME_LETTER_DURATION_MS

        // Save confirmation inside Toast Pill (0.4 s squiggle re-write)
        const val SAVED_SQUIGGLE_DELAY_MS = 0
        const val SAVED_SQUIGGLE_DURATION_MS = 400
        const val SAVED_TOTAL_DURATION_MS = SAVED_SQUIGGLE_DELAY_MS + SAVED_SQUIGGLE_DURATION_MS

        // Shared stroke & reduced-motion parameters
        const val BAND_DROP_OFFSET_Y_UNITS = 10f
        const val STROKE_ALPHA_RAMP_FRACTION = 0.03f
        const val REDUCED_MOTION_FADE_MS = 120
    }

    // Pre-allocated static TweenSpec instances to prevent per-navigation allocations on low-end hardware
    val MAIN_ROOT_TRANSITION_SPEC: TweenSpec<IntOffset> = tween(
        durationMillis = BOTTOM_NAV_TRANSITION_DURATION,
        easing = BottomNavEasing
    )

    val MAIN_ROOT_FADE_SPEC: TweenSpec<Float> = tween(
        durationMillis = BOTTOM_NAV_FADE_DURATION,
        easing = BottomNavEasing
    )

    val TAB_TRANSITION_TWEEN: TweenSpec<Float> = tween(
        durationMillis = TAB_TRANSITION_DURATION_MS,
        easing = M3EmphasizedEasing
    )

    val TAB_TRANSITION_SIZE_TWEEN: TweenSpec<IntSize> = tween(
        durationMillis = TAB_TRANSITION_DURATION_MS,
        easing = M3EmphasizedEasing
    )

    val TAB_TRANSITION_OFFSET_TWEEN: TweenSpec<IntOffset> = tween(
        durationMillis = TAB_TRANSITION_DURATION_MS,
        easing = M3EmphasizedEasing
    )

    val DETAIL_SLIDE_SPEC: TweenSpec<IntOffset> = tween(
        durationMillis = DETAIL_SLIDE_DURATION_MS,
        easing = M3EmphasizedEasing
    )

    val DETAIL_FADE_SPEC: TweenSpec<Float> = tween(
        durationMillis = DETAIL_SLIDE_DURATION_MS,
        easing = M3EmphasizedEasing
    )

    fun tabTransitionTween(): TweenSpec<Float> = TAB_TRANSITION_TWEEN

    fun tabTransitionSizeTween(): TweenSpec<IntSize> = TAB_TRANSITION_SIZE_TWEEN

    fun tabTransitionOffsetTween(): TweenSpec<IntOffset> = TAB_TRANSITION_OFFSET_TWEEN

    fun detailSlideSpec(): TweenSpec<IntOffset> = DETAIL_SLIDE_SPEC

    fun detailFadeSpec(): TweenSpec<Float> = DETAIL_FADE_SPEC

    fun dockPillProgressSpring(): SpringSpec<Float> = spring(
        dampingRatio = PILL_SPRING_DAMPING,
        stiffness = PILL_SPRING_STIFFNESS
    )

    /**
     * Interruptible spring scoped to the Floating Bottom Dock selection pill (tap transitions and
     * drag velocity handoff; full-screen WarmRootTabsHost slides remain on M3 Emphasized tween).
     */
    fun dockInteractiveSpring(): SpringSpec<Float> = spring(
        dampingRatio = DOCK_INTERACTIVE_SPRING_DAMPING,
        stiffness = DOCK_INTERACTIVE_SPRING_STIFFNESS,
        visibilityThreshold = DOCK_INTERACTIVE_SPRING_VISIBILITY_THRESHOLD
    )

    fun dockPillSpring(): SpringSpec<Dp> = spring(
        dampingRatio = PILL_SPRING_DAMPING,
        stiffness = PILL_SPRING_STIFFNESS,
        visibilityThreshold = Dp.VisibilityThreshold
    )

    fun screenSlideSpec(): TweenSpec<IntOffset> = MAIN_ROOT_TRANSITION_SPEC

    fun screenFadeSpec(): TweenSpec<Float> = MAIN_ROOT_FADE_SPEC

    fun screenSlideSpring(): SpringSpec<IntOffset> = spring(
        dampingRatio = SCREEN_SLIDE_SPRING_DAMPING,
        stiffness = SCREEN_SLIDE_SPRING_STIFFNESS,
        visibilityThreshold = IntOffset.VisibilityThreshold
    )

    fun screenFadeSpring(): SpringSpec<Float> = spring(
        dampingRatio = SCREEN_FADE_SPRING_DAMPING,
        stiffness = SCREEN_FADE_SPRING_STIFFNESS
    )

    fun badgePressSpring(): SpringSpec<Float> = spring(
        dampingRatio = BADGE_PRESS_SPRING_DAMPING,
        stiffness = BADGE_PRESS_SPRING_STIFFNESS
    )
}
