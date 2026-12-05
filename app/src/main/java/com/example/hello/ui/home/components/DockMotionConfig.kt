package com.example.hello.ui.home.components

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.surfaceColorAtElevation
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.example.hello.domain.model.HomeNavTab
import com.example.hello.ui.theme.MotionTokens
import com.example.hello.ui.components.HelloIcons

object DockMotionConfig {
    // Snappy critically-damped spring stiffness (500f) produces a visibly smooth, tactile spring glide across tabs
    const val PILL_SPRING_STIFFNESS = MotionTokens.PILL_SPRING_STIFFNESS
    // Critically-damped (1.0f) for velocity-preserving interruptible translation with zero overshoot
    const val PILL_SPRING_DAMPING = MotionTokens.PILL_SPRING_DAMPING
    // Smooth tab label/icon crossfade aligned with the pill travel
    const val SCREEN_FADE_DURATION_MS = MotionTokens.TAB_COLOR_TWEEN_DURATION_MS
    // Disable default click indication / ripple background on tabs ("only the pill")
    const val HAS_TAB_CLICK_INDICATION = false
    // Clip-path reveal technique enabled for pixel-perfect typography and edge reveal
    const val USE_CLIP_PATH_REVEAL = true

    // Visual geometry and drop shadow elevation
    const val DOCK_HEIGHT_DP = 60
    const val DOCK_FAB_SIZE_DP = 60
    const val DOCK_FAB_GAP_DP = 14
    // Material 3 standard rounded-square FAB corner radius: 16dp on 60dp (~26.7% proportional ratio, ADR-0045)
    const val DOCK_FAB_CORNER_RADIUS_DP = 16f
    const val DOCK_FAB_REST_CORNER_FRACTION = DOCK_FAB_CORNER_RADIUS_DP / DOCK_FAB_SIZE_DP
    const val DOCK_FAB_CIRCLE_CORNER_FRACTION = 0.5f
    const val SPEED_DIAL_FAB_MORPH_DURATION_MS = 200
    const val SPEED_DIAL_SCRIM_ALPHA = 0.56f
    const val PROFILE_MORPH_MAX_BLUR_DP = 12
    const val PROFILE_MORPH_BLUR_MARGIN_DP = 18
    const val PROFILE_MORPH_LABEL_FEATHER_DP = 18f
    const val PROFILE_MORPH_FAB_ICON_SIZE_DP = 28f
    const val PROFILE_MORPH_PILL_ICON_SIZE_DP = 22f
    const val PROFILE_MORPH_LABEL_SLIDE_DP = 20f
    const val PROFILE_ENCOUNTER_PILL_LABEL = "Add Memory"
    const val PROFILE_REMINDER_PILL_LABEL = "Remind"
    const val PROFILE_REMINDER_SAVED_LABEL = "Saved"
    const val PROFILE_REMINDER_PILL_WIDTH_DP = 114f
    const val PROFILE_REMINDER_PILL_INITIAL_SCALE = 0.94f
    const val PROFILE_LEFT_MORPH_CONTENT_BLUR_DP = 8f
    const val PROFILE_REMINDER_PILL_MAX_BLUR_DP = PROFILE_LEFT_MORPH_CONTENT_BLUR_DP
    const val PROFILE_REMINDER_CONTENT_SWAP_BLUR_DP = 2f
    const val PROFILE_REMINDER_PRESS_SCALE = 0.96f
    const val PROFILE_REMINDER_PRESS_BELL_TILT_DEG = -8f
    const val PROFILE_REMINDER_RELEASE_BELL_SWING_DEG = 7f
    const val PROFILE_REMINDER_SETTLE_BELL_NOD_DEG = 6f
    const val PROFILE_REMINDER_POST_SHEET_DELAY_MS = 140L
    const val PROFILE_REMINDER_SAVED_HOLD_MS = 1100L
    const val PROFILE_MORPH_DURATION_MS = MotionTokens.DETAIL_SLIDE_DURATION_MS

    const val SPEED_DIAL_CHIP_HEIGHT_DP = DOCK_HEIGHT_DP
    const val SPEED_DIAL_CHIP_CORNER_RADIUS_DP = SPEED_DIAL_CHIP_HEIGHT_DP / 2
    const val SPEED_DIAL_CHIP_HORIZONTAL_PADDING_DP = 20
    const val SPEED_DIAL_FAB_GAP_DP = 12
    const val SPEED_DIAL_STACK_GAP_DP = 10
    const val DOCK_CONTAINER_WIDTH_DP = 220
    const val DOCK_SURFACE_TONAL_ELEVATION_DP = 3
    const val DOCK_SHADOW_ELEVATION_DP = 12
    const val DOCK_PRESSED_SHADOW_ELEVATION_DP = 16
    const val PILL_VERTICAL_PADDING_DP = 4
    // Concentric horizontal track inset matches vertical clearance around the 52dp inner pill (ADR-0044)
    const val PILL_HORIZONTAL_INSET_DP = PILL_VERTICAL_PADDING_DP
    const val PILL_CONTENT_HORIZONTAL_PADDING_DP = 16
    const val TAB_ITEM_HORIZONTAL_PADDING_DP = 14
    const val DOCK_ITEMS_GAP_DP = 8
    const val HAS_DOCK_BORDER = false

    // Selection pill subtle shadow and drag-to-switch spring physics tokens (RAM-121, ADR-0044)
    const val PILL_REST_SHADOW_ELEVATION_DP = 2f
    const val PILL_DRAG_SHADOW_ELEVATION_DP = 4f
    const val PILL_DRAG_SCALE = 0.97f
    const val TAB_PRESS_SCALE = 0.95f
    const val TAB_PRESS_IN_DURATION_MS = 110
    const val TAB_PRESS_RELEASE_DURATION_MS = 160
    const val PILL_DRAG_FLICK_VELOCITY_DP_PER_SEC = 380f
    const val PILL_DRAG_INACTIVE_PULL_DURATION_MS = 110
    const val PILL_DRAG_CATCH_UP_THRESHOLD = 0.04f
    const val DOCK_MOMENTUM_DECELERATION_RATE = 0.998f
    const val DOCK_MOMENTUM_PROJECTION_SCALE = 0.28f
    const val DOCK_VELOCITY_MAX_TABS_PER_SEC = 12f
    const val DOCK_FAB_SQUIRCLE_SMOOTHING = 1.0f

    // Tab label reveal & icon activation draw-phase easing tokens (Plan 004)
    const val TAB_LABEL_ALPHA_START_WEIGHT = 0.25f
    const val TAB_LABEL_REVEAL_SLIDE_DP = 6f
    const val TAB_ICON_FILLED_ENTER_SCALE = 0.92f
    const val TAB_ICON_OUTLINE_EXIT_SCALE = 0.96f

    // Warm tactile shadow tokens for light theme (natural diffuse single shadow, darker contrast)
    val WARM_SHADOW_AMBIENT = Color(0x802B1F14)
    val WARM_SHADOW_SPOT = Color(0xA6140D07)

    // Very subtle neutral achromatic inner selection pill shadow colors (light & dark themes)
    val PILL_SUBTLE_SHADOW_AMBIENT = Color(0x14000000)
    val PILL_SUBTLE_SHADOW_SPOT = Color(0x24000000)
    val PILL_SUBTLE_SHADOW_AMBIENT_DARK = Color(0x2E000000)
    val PILL_SUBTLE_SHADOW_SPOT_DARK = Color(0x47000000)

    // Invariant 1:1 icon expansion footprint: 24dp square icon slot + 8dp spacer
    const val ICON_EXPANSION_WIDTH_DP = 32

    // Bounded micro-translation constants for GPU motion (zero layout re-measurements)
    const val ICON_SLIDE_DISTANCE_DP = 16
    const val TEXT_CENTER_SHIFT_DP = 16

    // Directional icon horizontal slide fractions (positive enters from right to left)
    const val ICON_ENTER_OFFSET_FRACTION = 0.5f
    const val ICON_EXIT_OFFSET_FRACTION = -0.5f

    // Backward-compatible aliases
    const val TEXT_ENTER_OFFSET_FRACTION = ICON_ENTER_OFFSET_FRACTION
    const val TEXT_EXIT_OFFSET_FRACTION = 0.5f

    /**
     * Resolves the shared elevated surface color for the floating navbar dock and its
     * speed-dial action chips ("Met Again" and "Add Person") so their backgrounds match
     * identically across light and dark themes.
     */
    fun resolveDockSurfaceColor(colorScheme: ColorScheme): Color =
        colorScheme.surfaceColorAtElevation(DOCK_SURFACE_TONAL_ELEVATION_DP.dp)

    /**
     * Resolves the directional multiplier for tab icon translation during transitions.
     * When navigating towards People (moving right): multiplier is +1.0f (enters from right, exits to right).
     * When navigating towards Home (moving left): multiplier is -1.0f (enters from left, exits to left).
     */
    fun resolveDirectionMultiplier(selectedTab: HomeNavTab): Float = when (selectedTab) {
        HomeNavTab.TIMELINE -> 1.0f
        HomeNavTab.PEOPLE -> 1.0f
        HomeNavTab.HOME -> -1.0f
    }

    /**
     * Calculates the stationary slot centers for Home (Slot 0) and Relationship (Slot 1)
     * within the dock container. These centers match where the selection pill lands at progress 0.0
     * and 1.0, ensuring zero layout jumping or clipping.
     */
    fun calculateSlotCenters(
        containerWidth: Float,
        homePillWidth: Float,
        relationshipPillWidth: Float,
        slotPadding: Float = PILL_VERTICAL_PADDING_DP.toFloat()
    ): Pair<Float, Float> {
        val homeCenter = slotPadding + (homePillWidth / 2f)
        val relCenter = containerWidth - slotPadding - (relationshipPillWidth / 2f)
        return Pair(homeCenter, relCenter)
    }

    /**
     * Resolves the navigation tab icon based on destination and active selection state.
     * Uses Outlined icons when inactive and Filled icons when active (ADR-0014).
     */
    fun resolveTabIcon(tab: HomeNavTab, isSelected: Boolean): ImageVector = if (isSelected) {
        when (tab) {
            HomeNavTab.HOME -> HelloIcons.HomeFilled
            HomeNavTab.PEOPLE -> HelloIcons.UsersFilled
            HomeNavTab.TIMELINE -> HelloIcons.CalendarFilled
        }
    } else {
        when (tab) {
            HomeNavTab.HOME -> HelloIcons.Home
            HomeNavTab.PEOPLE -> HelloIcons.Users
            HomeNavTab.TIMELINE -> HelloIcons.Calendar
        }
    }

    /**
     * Resolves the Outlined navigation tab icon for unselected states.
     */
    fun tabOutlinedIcon(tab: HomeNavTab): ImageVector = resolveTabIcon(tab, isSelected = false)

    /**
     * Resolves the Filled navigation tab icon for the active state.
     */
    fun tabFilledIcon(tab: HomeNavTab): ImageVector = resolveTabIcon(tab, isSelected = true)

    /**
     * Resolves directional horizontal slide offset fraction for tab icons during transitions.
     * When entering People or exiting Home (moving right): enters right-to-left (+0.5f) and exits left-to-right (+0.5f).
     * When entering Home or exiting People (moving left): enters left-to-right (-0.5f) and exits right-to-left (-0.5f).
     */
    fun resolveIconOffsetFraction(tab: HomeNavTab, isSelected: Boolean): Float = when (tab) {
        HomeNavTab.TIMELINE -> if (isSelected) 0.5f else -0.5f
        HomeNavTab.PEOPLE -> if (isSelected) 0.5f else -0.5f
        HomeNavTab.HOME -> if (isSelected) -0.5f else 0.5f
    }

    /**
     * Calculates tight content-hugging pill bounds (left and right coordinates) centered within
     * the tab slot, preserving uniform vertical and outer margin constraints.
     */
    fun calculatePillBounds(
        slotCenterX: Float,
        contentWidth: Float,
        horizontalPadding: Float,
        slotWidth: Float,
        slotPadding: Float = DockMotionConfig.PILL_VERTICAL_PADDING_DP.toFloat()
    ): Pair<Float, Float> {
        val maxPillWidth = (slotWidth - (slotPadding * 2f)).coerceAtLeast(0f)
        val tightWidth = (contentWidth + (horizontalPadding * 2f)).coerceIn(0f, maxPillWidth)
        val left = slotCenterX - (tightWidth / 2f)
        val right = slotCenterX + (tightWidth / 2f)
        return Pair(left, right)
    }

    /**
     * Estimates the content width in DP for a tab item with an icon (24dp) + gap (8dp) + label text.
     */
    fun estimateContentWidthDp(label: String): Int = 32 + (label.length * 8)

    /**
     * Calculates the dynamic hugging dock container width in DP based on the active tab content width.
     * Hugs the active pill (content + 2 * horizontalPadding) + gap (8dp) + unselected 1:1 icon slot (42dp)
     * + outer slot padding (2 * 4dp) + surface inner padding (10dp).
     */
    fun calculateHuggingDockWidthDp(
        contentWidthDp: Float,
        horizontalPaddingDp: Float = PILL_CONTENT_HORIZONTAL_PADDING_DP.toFloat(),
        slotPaddingDp: Float = PILL_VERTICAL_PADDING_DP.toFloat(),
        gapDp: Float = DOCK_ITEMS_GAP_DP.toFloat(),
        unselectedSlotWidthDp: Float = 42f,
        surfacePaddingDp: Float = 10f
    ): Float {
        val pillWidth = contentWidthDp + (horizontalPaddingDp * 2f)
        return pillWidth + gapDp + unselectedSlotWidthDp + (slotPaddingDp * 2f) + surfacePaddingDp
    }

    /**
     * Calculates a stable, non-animating dock container width in DP based on the configured terminology.
     * Uses the maximum of Home content and the relationship tab content so the dock remains completely
     * static during tab switching, eliminating jitter and resizing bugs while snugly fitting both states.
     */
    fun calculateStableDockWidthDp(
        relationshipContentWidthDp: Float,
        homeContentWidthDp: Float = 68f,
        horizontalPaddingDp: Float = PILL_CONTENT_HORIZONTAL_PADDING_DP.toFloat(),
        slotPaddingDp: Float = PILL_VERTICAL_PADDING_DP.toFloat(),
        gapDp: Float = 10f,
        unselectedSlotWidthDp: Float = 42f,
        surfacePaddingDp: Float = 10f
    ): Float {
        val homePillWidth = homeContentWidthDp + (horizontalPaddingDp * 2f)
        val relationshipPillWidth = relationshipContentWidthDp + (horizontalPaddingDp * 2f)
        val maxPillWidth = maxOf(homePillWidth, relationshipPillWidth)
        return maxPillWidth + gapDp + unselectedSlotWidthDp + (slotPaddingDp * 2f) + surfacePaddingDp
    }

    /**
     * Calculates dynamically sized pill coordinates anchored to the container edge:
     * - Home (isRightAnchored = false): left = slotPadding, right = left + pillWidth
     * - People/Friends/Connections (isRightAnchored = true): right = containerWidth - slotPadding, left = right - pillWidth
     *
     * Ensures consistent padding across all edges (left/right, top, bottom = slotPadding).
     */
    fun calculateAnchoredPillBounds(
        contentWidth: Float,
        horizontalPadding: Float,
        containerWidth: Float,
        isRightAnchored: Boolean,
        slotPadding: Float = DockMotionConfig.PILL_VERTICAL_PADDING_DP.toFloat()
    ): Pair<Float, Float> {
        val maxAvailableWidth = (containerWidth - (slotPadding * 2f)).coerceAtLeast(0f)
        val pillWidth = (contentWidth + (horizontalPadding * 2f)).coerceIn(0f, maxAvailableWidth)
        return if (isRightAnchored) {
            val right = containerWidth - slotPadding
            val left = right - pillWidth
            Pair(left, right)
        } else {
            val left = slotPadding
            val right = left + pillWidth
            Pair(left, right)
        }
    }

    // Default home selection pill width providing comfortable ~15dp balanced inline padding with 1:1 icon
    const val HOME_PILL_WIDTH_DP = 96
    const val HOME_INACTIVE_SLOT_WIDTH_DP = 96
    const val TIMELINE_PILL_WIDTH_DP = 104

    /**
     * Resolves pre-configured, deterministic 3-tab dock dimensions (`Home` | `People` | `Timeline`)
     * using a single constant optical active pill width per terminology and locked `52dp` inactive slots
     * (ADR-0015, ADR-0044). Outer dock width (`236dp` for People/Friends/Contacts; `262dp` for Connections),
     * active pill width (`124dp` / `150dp`), and the companion `+` FAB position stay 100% fixed across
     * every transition with >= 16.95dp per-side concentric padding and zero dead voids.
     */
    fun resolveThreeTabDockDimensions(label: String?): ThreeTabDockDimensions {
        val activePill = if (label?.equals("connections", ignoreCase = true) == true) 150 else 124
        val inactiveSlot = 52
        val dockWidth = activePill + (inactiveSlot * 2) + (PILL_HORIZONTAL_INSET_DP * 2)
        return ThreeTabDockDimensions(
            dockWidthDp = dockWidth,
            activePillWidthDp = activePill,
            inactiveSlotWidthDp = inactiveSlot,
            homePillWidthDp = activePill,
            timelinePillWidthDp = activePill,
            relationshipPillWidthDp = activePill
        )
    }

    /**
     * Calculates constant-width selection pill bounds `(left, right)` across the static 3-tab dock
     * track (`progress` in `0f..2f`). Because active pill width is constant (`124dp` / `150dp`) and
     * inactive slots stay locked at `52dp`, `left = progress * 52dp` with zero pill width morphing.
     */
    fun calculateThreeTabOpticalPillBounds(
        dimensions: ThreeTabDockDimensions,
        progress: Float,
        scale: Float = 1f,
        @Suppress("UNUSED_PARAMETER") includeMiddleTab: Boolean = true
    ): Pair<Float, Float> {
        val p = progress.coerceIn(0f, 2f)
        val inactivePx = dimensions.inactiveSlotWidthDp * scale
        val widthPx = dimensions.activePillWidthDp * scale
        val left = p * inactivePx
        return left to (left + widthPx)
    }

    /**
     * Calculates the 3 tightly hugged tab slot widths `(slot0Width, slot1Width, slot2Width)` at any
     * continuous [progress] in `0f..2f`. The sum equals `dimensions.innerTrackWidthDp * scale`
     * identically at every frame, inactive slots stay `52dp`, and when [includeMiddleTab] is false
     * (direct `Home <-> Timeline` tap) the middle slot stays locked at `52dp` without pulsing wide.
     */
    fun calculateThreeTabOpticalSlotWidths(
        dimensions: ThreeTabDockDimensions,
        progress: Float,
        scale: Float = 1f,
        includeMiddleTab: Boolean = true
    ): Triple<Float, Float, Float> {
        val p = progress.coerceIn(0f, 2f)
        val inactive = dimensions.inactiveSlotWidthDp * scale
        val delta = (dimensions.activePillWidthDp - dimensions.inactiveSlotWidthDp) * scale

        if (!includeMiddleTab) {
            val t = p / 2f
            return Triple(
                inactive + delta * (1f - t),
                inactive,
                inactive + delta * t
            )
        }

        val w0 = if (p <= 1f) 1f - p else 0f
        val w1 = if (p <= 1f) p else 2f - p
        val w2 = if (p <= 1f) 0f else p - 1f
        return Triple(
            inactive + delta * w0,
            inactive + delta * w1,
            inactive + delta * w2
        )
    }

    /**
     * Average horizontal center-to-center distance between adjacent tabs for velocity normalization.
     * In the constant-pill dock (`left = progress * inactiveSlot`), one tab hop equals `inactiveSlotWidth`.
     */
    fun calculateAverageTabTravelDistance(
        dimensions: ThreeTabDockDimensions,
        scale: Float = 1f
    ): Float = (dimensions.inactiveSlotWidthDp * scale).coerceAtLeast(1f)

    /**
     * Converts a desired selection pill center X coordinate inside the static track into
     * clamped progress `0f..2f`.
     */
    fun calculateDragProgressFromCenter(
        centerX: Float,
        dimensions: ThreeTabDockDimensions,
        scale: Float = 1f
    ): Float {
        val c0 = (dimensions.activePillWidthDp * scale) / 2f
        val step = (dimensions.inactiveSlotWidthDp * scale).coerceAtLeast(1f)
        return ((centerX - c0) / step).coerceIn(0f, 2f)
    }

    /**
     * Returns whether [trackX] lies within the optically sized selection pill at [progress].
     */
    fun isPointInsidePill(
        trackX: Float,
        dimensions: ThreeTabDockDimensions,
        progress: Float,
        scale: Float = 1f
    ): Boolean {
        val (left, right) = calculateThreeTabOpticalPillBounds(dimensions, progress, scale)
        return trackX in left..right
    }

    /**
     * Computes zero-jump horizontal grab offset (`downX - pillCenter`) for optically sized pills.
     */
    fun calculateDragGrabOffset(
        downX: Float,
        dimensions: ThreeTabDockDimensions,
        currentProgress: Float,
        scale: Float = 1f
    ): Float {
        val (left, right) = calculateThreeTabOpticalPillBounds(dimensions, currentProgress, scale)
        if (downX !in left..right) return 0f
        return downX - (left + right) / 2f
    }

    /**
     * Hit-tests which resting optical tab slot contains [trackX] when [selectedTab] is active.
     */
    fun hitTestThreeTabSlot(
        trackX: Float,
        dimensions: ThreeTabDockDimensions,
        selectedTab: HomeNavTab,
        scale: Float = 1f
    ): HomeNavTab {
        val (w0, w1, _) = calculateThreeTabOpticalSlotWidths(dimensions, tabToProgress(selectedTab), scale)
        return when {
            trackX < w0 -> HomeNavTab.HOME
            trackX < w0 + w1 -> HomeNavTab.PEOPLE
            else -> HomeNavTab.TIMELINE
        }
    }

    /**
     * Calculates constant-width selection pill bounds `(left, right)` across the 3-slot dock
     * where `progress` is in `0f..2f` (`0f` = Home, `1f` = People, `2f` = Timeline).
     * Because the active slot has width `activePillWidth` and each inactive slot has width `inactiveSlotWidth`,
     * the pill's left edge translates cleanly by `progress * inactiveSlotWidth` while maintaining a strictly
     * constant width of `activePillWidth`.
     */
    fun calculateConstantWidthThreeTabPillBounds(
        activePillWidth: Float,
        inactiveSlotWidth: Float,
        progress: Float
    ): Pair<Float, Float> {
        val p = progress.coerceIn(0f, 2f)
        val left = p * inactiveSlotWidth
        val right = left + activePillWidth
        return Pair(left, right)
    }

    /**
     * Calculates the 3 tab slot widths `(slot0Width, slot1Width, slot2Width)` at any transition `progress` in `0f..2f`.
     * The sum of the three slot widths is invariant (`activePillWidth + 2 * inactiveSlotWidth`), and the active slot's
     * bounds match `calculateConstantWidthThreeTabPillBounds` at every frame.
     */
    fun calculateThreeTabSlotWidths(
        activePillWidth: Float,
        inactiveSlotWidth: Float,
        progress: Float
    ): Triple<Float, Float, Float> {
        val p = progress.coerceIn(0f, 2f)
        val (w0, w1, w2) = if (p <= 1f) {
            Triple(1f - p, p, 0f)
        } else {
            Triple(0f, 2f - p, p - 1f)
        }
        val delta = activePillWidth - inactiveSlotWidth
        return Triple(
            inactiveSlotWidth + delta * w0,
            inactiveSlotWidth + delta * w1,
            inactiveSlotWidth + delta * w2
        )
    }

    /**
     * Converts a [HomeNavTab] to its canonical continuous progress coordinate in `0f..2f`.
     */
    fun tabToProgress(tab: HomeNavTab): Float = when (tab) {
        HomeNavTab.HOME -> 0f
        HomeNavTab.PEOPLE -> 1f
        HomeNavTab.TIMELINE -> 2f
    }

    /**
     * Maps a continuous progress coordinate in `0f..2f` to its nearest [HomeNavTab].
     */
    fun progressToNearestTab(progress: Float): HomeNavTab {
        return when (kotlin.math.round(progress.coerceIn(0f, 2f)).toInt().coerceIn(0, 2)) {
            0 -> HomeNavTab.HOME
            1 -> HomeNavTab.PEOPLE
            else -> HomeNavTab.TIMELINE
        }
    }

    /**
     * Converts a desired selection pill center X coordinate (relative to the inner dock track)
     * into a strictly clamped progress value in `0f..2f` (`0f = Home`, `1f = Relationship`, `2f = Timeline`).
     */
    fun calculateDragProgressFromCenter(
        centerX: Float,
        activePillWidth: Float,
        inactiveSlotWidth: Float
    ): Float {
        if (inactiveSlotWidth <= 0f) return 0f
        val minCenter = activePillWidth / 2f
        return ((centerX - minCenter) / inactiveSlotWidth).coerceIn(0f, 2f)
    }

    /**
     * Returns whether [trackX] lies within the selection pill's horizontal bounds at [progress].
     */
    fun isPointInsidePill(
        trackX: Float,
        activePillWidth: Float,
        inactiveSlotWidth: Float,
        progress: Float
    ): Boolean {
        val (left, right) = calculateConstantWidthThreeTabPillBounds(
            activePillWidth = activePillWidth,
            inactiveSlotWidth = inactiveSlotWidth,
            progress = progress
        )
        return trackX in left..right
    }

    /**
     * Computes the horizontal grab offset (`downX - pillCenter`) when touch-down starts inside
     * the active selection pill so dragging tracks 1:1 with zero jump. Returns `0f` when
     * touch-down starts on an inactive tab.
     */
    fun calculateDragGrabOffset(
        downX: Float,
        activePillWidth: Float,
        inactiveSlotWidth: Float,
        currentProgress: Float
    ): Float {
        val (left, right) = calculateConstantWidthThreeTabPillBounds(
            activePillWidth = activePillWidth,
            inactiveSlotWidth = inactiveSlotWidth,
            progress = currentProgress
        )
        if (downX !in left..right) return 0f
        val center = (left + right) / 2f
        return downX - center
    }

    /**
     * Hit-tests which resting tab slot contains [trackX] when [selectedTab] is active.
     */
    fun hitTestThreeTabSlot(
        trackX: Float,
        activePillWidth: Float,
        inactiveSlotWidth: Float,
        selectedTab: HomeNavTab
    ): HomeNavTab {
        val (w0, w1, _) = calculateThreeTabSlotWidths(
            activePillWidth = activePillWidth,
            inactiveSlotWidth = inactiveSlotWidth,
            progress = tabToProgress(selectedTab)
        )
        return when {
            trackX < w0 -> HomeNavTab.HOME
            trackX < w0 + w1 -> HomeNavTab.PEOPLE
            else -> HomeNavTab.TIMELINE
        }
    }

    /**
     * Resolves the destination tab on drag release using nearest-tab snapping plus flick velocity bias:
     * a quick horizontal flick (`|velocityPxPerSec| >= flickThresholdPxPerSec`) advances one slot
     * in the flick direction even before crossing the 50% midpoint, clamped to `[HOME, TIMELINE]`.
     */
    fun resolveDragReleaseTab(
        progress: Float,
        startTab: HomeNavTab,
        velocityPxPerSec: Float,
        flickThresholdPxPerSec: Float
    ): HomeNavTab {
        val p = progress.coerceIn(0f, 2f)
        if (flickThresholdPxPerSec > 0f && kotlin.math.abs(velocityPxPerSec) >= flickThresholdPxPerSec) {
            val dir = if (velocityPxPerSec > 0f) 1 else -1
            val base = if (dir > 0) {
                kotlin.math.floor(p + 0.05f).toInt()
            } else {
                kotlin.math.ceil(p - 0.05f).toInt()
            }
            val targetIndex = (base + dir).coerceIn(0, 2)
            return when (targetIndex) {
                0 -> HomeNavTab.HOME
                1 -> HomeNavTab.PEOPLE
                else -> HomeNavTab.TIMELINE
            }
        }
        return progressToNearestTab(p)
    }

    /**
     * Converts raw horizontal pointer velocity (`px/sec`) into normalized tab-units per second
     * for spring velocity handoff, clamped to `[-12f, 12f]`.
     */
    fun normalizeDockVelocity(
        velocityPxPerSec: Float,
        inactiveSlotWidthPx: Float
    ): Float {
        if (inactiveSlotWidthPx <= 0f || !velocityPxPerSec.isFinite()) return 0f
        return (velocityPxPerSec / inactiveSlotWidthPx)
            .coerceIn(-DOCK_VELOCITY_MAX_TABS_PER_SEC, DOCK_VELOCITY_MAX_TABS_PER_SEC)
    }

    /**
     * Predicts the destination tab on drag release using WWDC 2018 exponential deceleration
     * projection (`r = 0.998`), clamped to at most +/-1.05 tab hops from the release point (ADR-0044).
     */
    fun resolveDragReleaseTabWithMomentum(
        progress: Float,
        startTab: HomeNavTab,
        velocityPxPerSec: Float,
        inactiveSlotWidthPx: Float,
        flickThresholdPxPerSec: Float = 0f
    ): HomeNavTab {
        val p = progress.coerceIn(0f, 2f)
        if (inactiveSlotWidthPx <= 0f) {
            return resolveDragReleaseTab(p, startTab, velocityPxPerSec, flickThresholdPxPerSec)
        }
        val velocityTabsPerSec = normalizeDockVelocity(velocityPxPerSec, inactiveSlotWidthPx)
        val r = DOCK_MOMENTUM_DECELERATION_RATE
        val projectedDelta = (((velocityTabsPerSec / 1000f) * r) / (1f - r) * DOCK_MOMENTUM_PROJECTION_SCALE)
            .coerceIn(-1.05f, 1.05f)
        return progressToNearestTab((p + projectedDelta).coerceIn(0f, 2f))
    }

    /**
     * Resolves continuous `(homeWeight, peopleWeight, timelineWeight)` in `0f..1f` for tab labels
     * from a continuous pill [progress] in `0f..2f`, suppressing intermediate-tab label expansion
     * when skipping directly across non-adjacent tabs (e.g., `Timeline <-> Home`) unless
     * [includeMiddleTab] is true (active drag scrubbing across the dock).
     */
    fun resolveThreeTabLabelWeights(
        progress: Float,
        fromTab: HomeNavTab,
        toTab: HomeNavTab,
        includeMiddleTab: Boolean = false
    ): Triple<Float, Float, Float> {
        val p = progress.coerceIn(0f, 2f)
        val wHome = if (p <= 1f) 1f - p else 0f
        val wTimeline = if (p > 1f) p - 1f else 0f
        val includePeople = includeMiddleTab || fromTab == HomeNavTab.PEOPLE || toTab == HomeNavTab.PEOPLE
        val wPeople = if (includePeople) {
            if (p <= 1f) p else 2f - p
        } else {
            0f
        }
        return Triple(
            wHome.coerceIn(0f, 1f),
            wPeople.coerceIn(0f, 1f),
            wTimeline.coerceIn(0f, 1f)
        )
    }

    /**
     * Calculates deterministic position (left) and width for the 3-slot sliding pill
     * where `progress` is in `0f..2f` (`0f` = Home, `1f` = Timeline, `2f` = People).
     */
    fun calculateThreeTabPillBounds(
        homeWidth: Float,
        timelineWidth: Float,
        relationshipWidth: Float,
        progress: Float
    ): Pair<Float, Float> {
        val p = progress.coerceIn(0f, 2f)
        return if (p <= 1f) {
            val t = p
            val left = homeWidth * t
            val width = homeWidth + (timelineWidth - homeWidth) * t
            Pair(left, left + width)
        } else {
            val t = p - 1f
            val left = homeWidth + (timelineWidth * t)
            val width = timelineWidth + (relationshipWidth - timelineWidth) * t
            Pair(left, left + width)
        }
    }

    /**
     * Resolves pre-configured, deterministic dock and tab-specific selection pill dimensions per relationship terminology.
     * Guarantees 100% static container geometry during tab switching (zero jitter) while providing comfortable
     * breathing room for both active and unselected tabs.
     */
    fun resolveDockDimensions(label: String?): DockDimensions {
        val (dockWidth, relPill, relInactive) = when (label?.lowercase()) {
            "connections" -> Triple(238, 132, 132)
            "contacts" -> Triple(220, 114, 114)
            "friends" -> Triple(210, 104, 104)
            "people" -> Triple(206, 100, 100)
            else -> Triple(206, 100, 100)
        }
        return DockDimensions(
            dockWidthDp = dockWidth,
            homePillWidthDp = HOME_PILL_WIDTH_DP,
            relationshipPillWidthDp = relPill,
            homeInactiveSlotWidthDp = HOME_INACTIVE_SLOT_WIDTH_DP,
            relationshipInactiveSlotWidthDp = relInactive
        )
    }

    /**
     * Calculates deterministic position and width coordinates for the sliding selection pill
     * over static asymmetric slots.
     * At progress = 0f (Home): left = slotPadding, width = homePillWidth
     * At progress = 1f (Relationship): left = slotPadding + homePillWidth, width = relationshipPillWidth
     */
    fun calculateStaticPillBounds(
        homePillWidth: Float,
        relationshipPillWidth: Float,
        progress: Float,
        slotPadding: Float = 0f
    ): Pair<Float, Float> {
        val clampedProgress = progress.coerceIn(0f, 1f)
        val left = slotPadding + (homePillWidth * clampedProgress)
        val width = homePillWidth + (relationshipPillWidth - homePillWidth) * clampedProgress
        val right = left + width
        return Pair(left, right)
    }

    /**
     * Calculates deterministic position and width coordinates for the selection pill:
     * - At progress = 0f (Home): pill center = homeCenter, width = homePillWidth
     * - At progress = 1f (Relationship): pill center = relCenter, width = relationshipPillWidth
     * Guarantees exact 4dp outer margins and ~15dp balanced inline padding on both tabs.
     */
    fun calculateBalancedPillBounds(
        containerWidth: Float,
        homePillWidth: Float,
        relationshipPillWidth: Float,
        progress: Float,
        slotPadding: Float = PILL_VERTICAL_PADDING_DP.toFloat()
    ): Pair<Float, Float> {
        val homeCenter = slotPadding + (homePillWidth / 2f)
        val relCenter = containerWidth - slotPadding - (relationshipPillWidth / 2f)
        val currentCenter = homeCenter + (relCenter - homeCenter) * progress
        val currentWidth = homePillWidth + (relationshipPillWidth - homePillWidth) * progress
        val left = currentCenter - (currentWidth / 2f)
        val right = currentCenter + (currentWidth / 2f)
        return Pair(left, right)
    }

    /**
     * Calculates the exact bounds of the selection pill centered over the dynamically-weighted
     * slots of the Row. Supports any container width (including wide screens and tablets) with zero overlap.
     */
    fun calculateRowWeightedPillBounds(
        containerWidth: Float,
        homeWeight: Float,
        relationshipWeight: Float,
        homePillWidth: Float,
        relationshipPillWidth: Float,
        progress: Float
    ): Pair<Float, Float> {
        val clampedProgress = progress.coerceIn(0f, 1f)
        val totalWeight = (homeWeight + relationshipWeight).coerceAtLeast(1f)
        val slot0Width = containerWidth * (homeWeight / totalWeight)
        val slot1Width = containerWidth * (relationshipWeight / totalWeight)
        val slot0Center = slot0Width / 2f
        val slot1Center = slot0Width + (slot1Width / 2f)
        val currentCenter = (1f - clampedProgress) * slot0Center + clampedProgress * slot1Center
        val currentWidth = (1f - clampedProgress) * homePillWidth + clampedProgress * relationshipPillWidth
        val left = currentCenter - (currentWidth / 2f)
        val right = currentCenter + (currentWidth / 2f)
        return Pair(left, right)
    }

    /**
     * Backward-compatible overload for symmetrical pill widths.
     */
    fun calculateCenteredPillBounds(
        containerWidth: Float,
        pillWidth: Float,
        progress: Float
    ): Pair<Float, Float> = calculateBalancedPillBounds(
        containerWidth = containerWidth,
        homePillWidth = pillWidth,
        relationshipPillWidth = pillWidth,
        progress = progress
    )

    /**
     * Resolves the proportional corner-radius fraction (`0f..0.5f` of `min(width, height)`) for the
     * Quick-Add `+` FAB across rest (`16/60`), Speed Dial circle morph (`0.5f`), and Profile
     * Encounter Pill morph (`0.5f`) so border radius scales accurately under any resize (ADR-0045).
     */
    fun calculateFabCornerFraction(
        speedDialProgress: Float,
        profileMorphCornerRadiusDp: Float = DOCK_FAB_CORNER_RADIUS_DP,
        pillHeightDp: Float = DOCK_HEIGHT_DP.toFloat()
    ): Float {
        val profileFraction = if (pillHeightDp > 0f) {
            (profileMorphCornerRadiusDp / pillHeightDp)
                .coerceIn(DOCK_FAB_REST_CORNER_FRACTION, DOCK_FAB_CIRCLE_CORNER_FRACTION)
        } else {
            DOCK_FAB_REST_CORNER_FRACTION
        }
        val speedDialFraction = DOCK_FAB_REST_CORNER_FRACTION +
            (DOCK_FAB_CIRCLE_CORNER_FRACTION - DOCK_FAB_REST_CORNER_FRACTION) *
            speedDialProgress.coerceIn(0f, 1f)
        return maxOf(profileFraction, speedDialFraction)
            .coerceIn(0f, DOCK_FAB_CIRCLE_CORNER_FRACTION)
    }

    /**
     * Computes exact corner radius in pixels from live rendered button bounds and a proportional
     * [cornerFraction] (`0f..0.5f`), preventing flat edges or distortion when the button resizes.
     */
    fun calculateFabCornerRadiusPx(
        widthPx: Float,
        heightPx: Float,
        cornerFraction: Float
    ): Float {
        val minSide = minOf(widthPx, heightPx).coerceAtLeast(0f)
        return (minSide * cornerFraction.coerceIn(0f, DOCK_FAB_CIRCLE_CORNER_FRACTION))
            .coerceAtMost(minSide / 2f)
    }

    /**
     * Resolves the dimming scrim alpha overlaid onto the 3-tab navigation pill while the Speed Dial
     * is open, matching the background scrim without real-time GPU blur overhead (ADR-0045).
     */
    fun calculateSpeedDialNavDimScrimAlpha(speedDialProgress: Float): Float =
        SPEED_DIAL_SCRIM_ALPHA * speedDialProgress.coerceIn(0f, 1f)

    /**
     * Returns the total horizontal footprint of the root Floating Bottom Dock unit:
     * `[3-tab navigation pill] + [14dp gap] + [60dp Quick-Add FAB]`.
     * The Profile Encounter Pill stretches to this exact footprint on Contact Profile Screen (ADR-0034).
     */
    fun calculateTotalDockFootprintWidthDp(dockWidthDp: Int): Int =
        dockWidthDp + DOCK_FAB_GAP_DP + DOCK_FAB_SIZE_DP

    /**
     * Computes deterministic frame geometry for the dual-capsule Floating Bottom Dock to Split Profile
     * Action Bar morph (`progress = 0f` root dock -> `progress = 1f` `[Remind] + [+ Catching up?]`)
     * per ADR-0034 & RAM-63:
     *
     * - **Locked 60dp Height & 14dp Gap**: Both capsules stay vertically stationary at `60.dp`. The
     *   continuous left capsule contracts 1:1 with the right pill (`leftCapsuleWidthDp = pillLeftDp - 14dp`)
     *   while keeping its outer shell and shadow 100% solid and sharp.
     * - **Interior Blur Cross-Morph (`MotionTokens.StrongEaseOut`)**: Inside the contracting left capsule,
     *   3-tab navigation content blurs out (`0dp -> 8dp`) while `Remind` content blurs into focus
     *   (`8dp -> 0dp`, `scale 0.94 -> 1.0`) with subtle midpoint overlap.
     * - **Right Capsule (`MotionTokens.StrongEaseInOut` + `StrongEaseOut`)**: The `+` FAB to
     *   `"+ Catching up?"` right-to-left width sweep and corner rounding (`16dp <-> 30dp`) move in
     *   exact 1:1 lockstep in both forward and reverse directions, paired with icon refinement and
     *   label glide-in.
     */
    fun calculateProfileMorphState(
        progress: Float,
        dockWidthDp: Float,
        isReversing: Boolean = false
    ): ProfileMorphState {
        val p = progress.coerceIn(0f, 1f)
        val totalWidth = dockWidthDp + DOCK_FAB_GAP_DP + DOCK_FAB_SIZE_DP
        val dockHeight = DOCK_HEIGHT_DP.toFloat()
        val startCornerRadius = DOCK_FAB_CORNER_RADIUS_DP.toFloat()
        val pillRadius = dockHeight / 2f
        val startPillLeft = dockWidthDp + DOCK_FAB_GAP_DP
        val targetPillLeft = PROFILE_REMINDER_PILL_WIDTH_DP + DOCK_FAB_GAP_DP
        val easeOut = MotionTokens.StrongEaseOut
        val easeInOut = MotionTokens.StrongEaseInOut

        fun phase(value: Float, start: Float, end: Float): Float =
            ((value - start) / (end - start)).coerceIn(0f, 1f)

        return if (!isReversing) {
            val sweepT = easeInOut.transform(phase(p, 0.00f, 0.85f))
            val pillCornerRadiusDp = startCornerRadius + (pillRadius - startCornerRadius) * sweepT
            val pillLeftDp = (startPillLeft + (targetPillLeft - startPillLeft) * sweepT)
                .coerceIn(targetPillLeft, startPillLeft)
            val pillWidthDp = totalWidth - pillLeftDp
            val pillCenterXDp = pillLeftDp + (pillWidthDp / 2f)
            val leftCapsuleWidthDp = (pillLeftDp - DOCK_FAB_GAP_DP)
                .coerceIn(PROFILE_REMINDER_PILL_WIDTH_DP, dockWidthDp)

            val navExitT = easeOut.transform(phase(p, 0.00f, 0.52f))
            val navPillBlurDp = PROFILE_LEFT_MORPH_CONTENT_BLUR_DP * navExitT
            val navPillAlpha = (1f - navExitT).coerceIn(0f, 1f)
            val navPillSlideOffsetDp = -PROFILE_MORPH_LABEL_SLIDE_DP * navExitT
            val navShadowAlpha = 1f

            val iconScaleT = easeInOut.transform(phase(p, 0.12f, 0.48f))
            val plusIconSizeDp = PROFILE_MORPH_FAB_ICON_SIZE_DP +
                (PROFILE_MORPH_PILL_ICON_SIZE_DP - PROFILE_MORPH_FAB_ICON_SIZE_DP) * iconScaleT
            val labelRevealWeight = easeOut.transform(phase(p, 0.45f, 0.96f))
            val labelAlpha = easeOut.transform(phase(p, 0.50f, 0.92f))
            val labelSlideOffsetDp = PROFILE_MORPH_LABEL_SLIDE_DP *
                (1f - easeOut.transform(phase(p, 0.45f, 0.98f)))

            val reminderEnterT = easeOut.transform(phase(p, 0.20f, 0.84f))
            val reminderAlpha = reminderEnterT
            val reminderScaleT = easeOut.transform(phase(p, 0.20f, 0.88f))
            val reminderScale = PROFILE_REMINDER_PILL_INITIAL_SCALE +
                (1f - PROFILE_REMINDER_PILL_INITIAL_SCALE) * reminderScaleT
            val reminderPillSlideOffsetDp = PROFILE_MORPH_LABEL_SLIDE_DP * (1f - reminderEnterT)
            val reminderLabelRevealWeight = easeOut.transform(phase(p, 0.40f, 0.94f))
            val reminderLabelAlpha = easeOut.transform(phase(p, 0.45f, 0.90f))
            val reminderLabelSlideOffsetDp = PROFILE_MORPH_LABEL_SLIDE_DP *
                (1f - easeOut.transform(phase(p, 0.40f, 0.96f)))

            ProfileMorphState(
                navPillAlpha = navPillAlpha,
                navShadowAlpha = navShadowAlpha,
                navPillBlurDp = navPillBlurDp,
                navPillSlideOffsetDp = navPillSlideOffsetDp,
                pillLeftDp = pillLeftDp,
                pillWidthDp = pillWidthDp,
                pillHeightDp = dockHeight,
                pillCornerRadiusDp = pillCornerRadiusDp,
                pillCenterXDp = pillCenterXDp,
                plusIconSizeDp = plusIconSizeDp,
                labelRevealWeight = labelRevealWeight,
                labelAlpha = labelAlpha,
                labelSlideOffsetDp = labelSlideOffsetDp,
                reminderPillWidthDp = PROFILE_REMINDER_PILL_WIDTH_DP,
                reminderPillAlpha = reminderAlpha,
                reminderPillSlideOffsetDp = reminderPillSlideOffsetDp,
                reminderPillScale = reminderScale,
                reminderPillBlurDp = 0f,
                reminderLabelRevealWeight = reminderLabelRevealWeight,
                reminderLabelAlpha = reminderLabelAlpha,
                reminderLabelSlideOffsetDp = reminderLabelSlideOffsetDp,
                leftCapsuleWidthDp = leftCapsuleWidthDp
            )
        } else {
            val r = (1f - p).coerceIn(0f, 1f)
            val labelExitT = easeOut.transform(phase(r, 0.00f, 0.38f))
            val labelRevealWeight = (1f - labelExitT).coerceIn(0f, 1f)
            val labelAlpha = (1f - easeOut.transform(phase(r, 0.00f, 0.34f))).coerceIn(0f, 1f)
            val labelSlideOffsetDp = PROFILE_MORPH_LABEL_SLIDE_DP * labelExitT

            val reminderExitT = easeOut.transform(phase(r, 0.00f, 0.36f))
            val reminderAlpha = (1f - reminderExitT).coerceIn(0f, 1f)
            val reminderScaleExitT = easeOut.transform(phase(r, 0.00f, 0.38f))
            val reminderScale = 1f - (1f - PROFILE_REMINDER_PILL_INITIAL_SCALE) * reminderScaleExitT
            val reminderBlurDp = PROFILE_LEFT_MORPH_CONTENT_BLUR_DP * reminderExitT
            val reminderPillSlideOffsetDp = PROFILE_MORPH_LABEL_SLIDE_DP * reminderExitT
            val reminderLabelRevealWeight = (1f - reminderExitT).coerceIn(0f, 1f)
            val reminderLabelAlpha = (1f - easeOut.transform(phase(r, 0.00f, 0.32f))).coerceIn(0f, 1f)
            val reminderLabelSlideOffsetDp = PROFILE_MORPH_LABEL_SLIDE_DP * reminderExitT

            val sweepBackT = MotionTokens.M3EmphasizedEasing.transform(phase(r, 0.00f, 0.85f))
            val pillLeftDp = (targetPillLeft + (startPillLeft - targetPillLeft) * sweepBackT)
                .coerceIn(targetPillLeft, startPillLeft)
            val pillWidthDp = totalWidth - pillLeftDp
            val pillCenterXDp = pillLeftDp + (pillWidthDp / 2f)
            val leftCapsuleWidthDp = (pillLeftDp - DOCK_FAB_GAP_DP)
                .coerceIn(PROFILE_REMINDER_PILL_WIDTH_DP, dockWidthDp)

            val pillCornerRadiusDp = pillRadius + (startCornerRadius - pillRadius) * sweepBackT

            val iconBackT = easeInOut.transform(phase(r, 0.45f, 0.85f))
            val plusIconSizeDp = PROFILE_MORPH_PILL_ICON_SIZE_DP +
                (PROFILE_MORPH_FAB_ICON_SIZE_DP - PROFILE_MORPH_PILL_ICON_SIZE_DP) * iconBackT

            val navEnterT = easeOut.transform(phase(r, 0.28f, 0.82f))
            val navPillAlpha = navEnterT
            val navPillBlurDp = PROFILE_LEFT_MORPH_CONTENT_BLUR_DP *
                (1f - easeOut.transform(phase(r, 0.28f, 0.85f)))
            val navPillSlideOffsetDp = -PROFILE_MORPH_LABEL_SLIDE_DP * (1f - navEnterT)
            val navShadowAlpha = 1f

            ProfileMorphState(
                navPillAlpha = navPillAlpha,
                navShadowAlpha = navShadowAlpha,
                navPillBlurDp = navPillBlurDp,
                navPillSlideOffsetDp = navPillSlideOffsetDp,
                pillLeftDp = pillLeftDp,
                pillWidthDp = pillWidthDp,
                pillHeightDp = dockHeight,
                pillCornerRadiusDp = pillCornerRadiusDp,
                pillCenterXDp = pillCenterXDp,
                plusIconSizeDp = plusIconSizeDp,
                labelRevealWeight = labelRevealWeight,
                labelAlpha = labelAlpha,
                labelSlideOffsetDp = labelSlideOffsetDp,
                reminderPillWidthDp = PROFILE_REMINDER_PILL_WIDTH_DP,
                reminderPillAlpha = reminderAlpha,
                reminderPillSlideOffsetDp = reminderPillSlideOffsetDp,
                reminderPillScale = reminderScale,
                reminderPillBlurDp = reminderBlurDp,
                reminderLabelRevealWeight = reminderLabelRevealWeight,
                reminderLabelAlpha = reminderLabelAlpha,
                reminderLabelSlideOffsetDp = reminderLabelSlideOffsetDp,
                leftCapsuleWidthDp = leftCapsuleWidthDp
            )
        }
    }

    private fun smoothStep(t: Float): Float {
        val clamped = t.coerceIn(0f, 1f)
        return clamped * clamped * (3f - 2f * clamped)
    }

    fun calculateTabIconCrossfadeAlpha(weight: Float): Float = smoothStep(weight)

    fun calculateTabFilledIconScale(weight: Float, isReducedMotion: Boolean): Float {
        if (isReducedMotion) return 1f
        val eased = MotionTokens.StrongEaseOut.transform(weight.coerceIn(0f, 1f))
        return TAB_ICON_FILLED_ENTER_SCALE + (1f - TAB_ICON_FILLED_ENTER_SCALE) * eased
    }

    fun calculateTabOutlinedIconScale(weight: Float, isReducedMotion: Boolean): Float {
        if (isReducedMotion) return 1f
        val eased = MotionTokens.StrongEaseOut.transform(weight.coerceIn(0f, 1f))
        return 1f - (1f - TAB_ICON_OUTLINE_EXIT_SCALE) * eased
    }

    fun calculateTabLabelRevealAlpha(weight: Float): Float {
        val normalized = ((weight.coerceIn(0f, 1f) - TAB_LABEL_ALPHA_START_WEIGHT) /
            (1f - TAB_LABEL_ALPHA_START_WEIGHT)).coerceIn(0f, 1f)
        return smoothStep(normalized)
    }

    fun calculateTabLabelSlideOffsetDp(weight: Float, isReducedMotion: Boolean): Float {
        if (isReducedMotion) return 0f
        val normalized = ((weight.coerceIn(0f, 1f) - TAB_LABEL_ALPHA_START_WEIGHT) /
            (1f - TAB_LABEL_ALPHA_START_WEIGHT)).coerceIn(0f, 1f)
        val eased = MotionTokens.StrongEaseOut.transform(normalized)
        return (1f - eased) * TAB_LABEL_REVEAL_SLIDE_DP
    }

    fun resolveTabPressTargetScale(
        isPressed: Boolean,
        isSelected: Boolean,
        isReducedMotion: Boolean
    ): Float {
        if (isReducedMotion || !isPressed) return 1f
        return if (isSelected) PILL_DRAG_SCALE else TAB_PRESS_SCALE
    }
}

/**
 * Snapshot of all continuous geometry and visual properties for the dual-capsule Floating Bottom Dock
 * to Split Profile Action Bar morph (ADR-0034, RAM-60, RAM-63).
 */
data class ProfileMorphState(
    val navPillAlpha: Float,
    val navShadowAlpha: Float,
    val navPillBlurDp: Float,
    val navPillSlideOffsetDp: Float = 0f,
    val pillLeftDp: Float,
    val pillWidthDp: Float,
    val pillHeightDp: Float,
    val pillCornerRadiusDp: Float,
    val pillCenterXDp: Float,
    val plusIconSizeDp: Float,
    val labelRevealWeight: Float,
    val labelAlpha: Float,
    val labelSlideOffsetDp: Float,
    val reminderPillWidthDp: Float = DockMotionConfig.PROFILE_REMINDER_PILL_WIDTH_DP,
    val reminderPillAlpha: Float = 0f,
    val reminderPillSlideOffsetDp: Float = 0f,
    val reminderPillScale: Float = 1f,
    val reminderPillBlurDp: Float = 0f,
    val reminderLabelRevealWeight: Float = 1f,
    val reminderLabelAlpha: Float = 1f,
    val reminderLabelSlideOffsetDp: Float = 0f,
    val leftCapsuleWidthDp: Float = DockMotionConfig.PROFILE_REMINDER_PILL_WIDTH_DP
)

/**
 * Pre-configured dimensions for a dock with balanced, tab-specific pill widths.
 */
data class DockDimensions(
    val dockWidthDp: Int,
    val homePillWidthDp: Int,
    val relationshipPillWidthDp: Int,
    val homeInactiveSlotWidthDp: Int = 64,
    val relationshipInactiveSlotWidthDp: Int = 72
) {
    // Backward-compatibility property
    val pillWidthDp: Int get() = relationshipPillWidthDp
}

data class ThreeTabDockDimensions(
    val dockWidthDp: Int,
    val activePillWidthDp: Int,
    val inactiveSlotWidthDp: Int = 52,
    val homePillWidthDp: Int = activePillWidthDp,
    val timelinePillWidthDp: Int = activePillWidthDp,
    val relationshipPillWidthDp: Int = activePillWidthDp
) {
    val innerTrackWidthDp: Int
        get() = dockWidthDp - (DockMotionConfig.PILL_HORIZONTAL_INSET_DP * 2)
}
