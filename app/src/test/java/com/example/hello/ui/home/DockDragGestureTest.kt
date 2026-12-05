package com.example.hello.ui.home

import com.example.hello.domain.model.HomeNavTab
import com.example.hello.ui.home.components.DockMotionConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DockDragGestureTest {

    @Test
    fun selectionPillShadowAndGripTokens_areSubtleAndDistinct() {
        assertEquals(2f, DockMotionConfig.PILL_REST_SHADOW_ELEVATION_DP, 0.001f)
        assertEquals(4f, DockMotionConfig.PILL_DRAG_SHADOW_ELEVATION_DP, 0.001f)
        assertTrue(
            "Dragged shadow must lift slightly higher than resting shadow",
            DockMotionConfig.PILL_DRAG_SHADOW_ELEVATION_DP > DockMotionConfig.PILL_REST_SHADOW_ELEVATION_DP
        )
        assertEquals(0.97f, DockMotionConfig.PILL_DRAG_SCALE, 0.001f)
        assertTrue(
            "Subtle light ambient shadow must stay very soft (alpha <= 0.20f)",
            DockMotionConfig.PILL_SUBTLE_SHADOW_AMBIENT.alpha in 0.05f..0.20f
        )
        assertTrue(
            "Subtle light spot shadow must stay very soft (alpha <= 0.25f)",
            DockMotionConfig.PILL_SUBTLE_SHADOW_SPOT.alpha in 0.10f..0.25f
        )
        assertTrue(
            "Subtle dark shadows must remain soft",
            DockMotionConfig.PILL_SUBTLE_SHADOW_AMBIENT_DARK.alpha in 0.10f..0.30f &&
                DockMotionConfig.PILL_SUBTLE_SHADOW_SPOT_DARK.alpha in 0.15f..0.40f
        )
    }

    @Test
    fun tabProgressConversions_roundTripAndClampCleanly() {
        assertEquals(0f, DockMotionConfig.tabToProgress(HomeNavTab.HOME), 0.001f)
        assertEquals(1f, DockMotionConfig.tabToProgress(HomeNavTab.PEOPLE), 0.001f)
        assertEquals(2f, DockMotionConfig.tabToProgress(HomeNavTab.TIMELINE), 0.001f)

        assertEquals(HomeNavTab.HOME, DockMotionConfig.progressToNearestTab(-0.5f))
        assertEquals(HomeNavTab.HOME, DockMotionConfig.progressToNearestTab(0.49f))
        assertEquals(HomeNavTab.PEOPLE, DockMotionConfig.progressToNearestTab(0.51f))
        assertEquals(HomeNavTab.PEOPLE, DockMotionConfig.progressToNearestTab(1.49f))
        assertEquals(HomeNavTab.TIMELINE, DockMotionConfig.progressToNearestTab(1.51f))
        assertEquals(HomeNavTab.TIMELINE, DockMotionConfig.progressToNearestTab(3.2f))
    }

    @Test
    fun calculateDragProgressFromCenter_mapsAllTerminologiesAndClampsFirmlyAtEdges() {
        val terminologies = listOf("People", "Friends", "Contacts", "Connections")
        for (term in terminologies) {
            val dims = DockMotionConfig.resolveThreeTabDockDimensions(term)
            val active = dims.activePillWidthDp.toFloat()
            val inactive = dims.inactiveSlotWidthDp.toFloat()

            val homeCenter = active / 2f
            val peopleCenter = homeCenter + inactive
            val timelineCenter = homeCenter + inactive * 2f

            assertEquals(0f, DockMotionConfig.calculateDragProgressFromCenter(homeCenter, active, inactive), 0.001f)
            assertEquals(1f, DockMotionConfig.calculateDragProgressFromCenter(peopleCenter, active, inactive), 0.001f)
            assertEquals(2f, DockMotionConfig.calculateDragProgressFromCenter(timelineCenter, active, inactive), 0.001f)

            // Firm inner-edge clamping (no negative or > 2f overflow)
            assertEquals(0f, DockMotionConfig.calculateDragProgressFromCenter(-40f, active, inactive), 0.001f)
            assertEquals(2f, DockMotionConfig.calculateDragProgressFromCenter(timelineCenter + 120f, active, inactive), 0.001f)
        }
    }

    @Test
    fun grabOffset_preventsJumpWhenStartingInsideActivePillAndIsZeroOnInactiveTab() {
        val dims = DockMotionConfig.resolveThreeTabDockDimensions("People")
        val active = dims.activePillWidthDp.toFloat() // 124f
        val inactive = dims.inactiveSlotWidthDp.toFloat() // 52f

        // Home active: pill covers [0f, 124f], center = 62f
        assertTrue(DockMotionConfig.isPointInsidePill(24f, active, inactive, 0f))
        assertFalse(DockMotionConfig.isPointInsidePill(150f, active, inactive, 0f))

        val offset = DockMotionConfig.calculateDragGrabOffset(24f, active, inactive, 0f)
        assertEquals(-38f, offset, 0.001f)

        // Applying offset at initial downX yields exact starting progress 0f (zero jump)
        val initialProgress = DockMotionConfig.calculateDragProgressFromCenter(
            centerX = 24f - offset,
            activePillWidth = active,
            inactiveSlotWidth = inactive
        )
        assertEquals(0f, initialProgress, 0.001f)

        // Dragging right by exactly 1 inactiveSlotWidth (52f) lands cleanly at progress 1f (People)
        val afterOneSlot = DockMotionConfig.calculateDragProgressFromCenter(
            centerX = (24f + inactive) - offset,
            activePillWidth = active,
            inactiveSlotWidth = inactive
        )
        assertEquals(1f, afterOneSlot, 0.001f)

        // Starting outside active pill returns 0f offset (direct thumb target for smooth pull)
        assertEquals(0f, DockMotionConfig.calculateDragGrabOffset(185f, active, inactive, 0f), 0.001f)
    }

    @Test
    fun hitTestThreeTabSlot_matchesRestingSlotBoundsForEachActiveTab() {
        val dims = DockMotionConfig.resolveThreeTabDockDimensions("People")
        val active = dims.activePillWidthDp.toFloat() // 112f
        val inactive = dims.inactiveSlotWidthDp.toFloat() // 52f

        // Home active: [0..112], [112..164], [164..216]
        assertEquals(HomeNavTab.HOME, DockMotionConfig.hitTestThreeTabSlot(100f, active, inactive, HomeNavTab.HOME))
        assertEquals(HomeNavTab.PEOPLE, DockMotionConfig.hitTestThreeTabSlot(130f, active, inactive, HomeNavTab.HOME))
        assertEquals(HomeNavTab.TIMELINE, DockMotionConfig.hitTestThreeTabSlot(190f, active, inactive, HomeNavTab.HOME))

        // People active: [0..52], [52..164], [164..216]
        assertEquals(HomeNavTab.HOME, DockMotionConfig.hitTestThreeTabSlot(40f, active, inactive, HomeNavTab.PEOPLE))
        assertEquals(HomeNavTab.PEOPLE, DockMotionConfig.hitTestThreeTabSlot(100f, active, inactive, HomeNavTab.PEOPLE))
        assertEquals(HomeNavTab.TIMELINE, DockMotionConfig.hitTestThreeTabSlot(190f, active, inactive, HomeNavTab.PEOPLE))

        // Timeline active: [0..52], [52..104], [104..216]
        assertEquals(HomeNavTab.HOME, DockMotionConfig.hitTestThreeTabSlot(30f, active, inactive, HomeNavTab.TIMELINE))
        assertEquals(HomeNavTab.PEOPLE, DockMotionConfig.hitTestThreeTabSlot(80f, active, inactive, HomeNavTab.TIMELINE))
        assertEquals(HomeNavTab.TIMELINE, DockMotionConfig.hitTestThreeTabSlot(150f, active, inactive, HomeNavTab.TIMELINE))
    }

    @Test
    fun resolveDragReleaseTab_supportsNearestSnapAndFlickVelocityBias() {
        val threshold = 380f

        // Slow release at 0.30 snaps back to Home
        assertEquals(
            HomeNavTab.HOME,
            DockMotionConfig.resolveDragReleaseTab(
                progress = 0.30f,
                startTab = HomeNavTab.HOME,
                velocityPxPerSec = 50f,
                flickThresholdPxPerSec = threshold
            )
        )

        // Quick right flick at 0.30 advances to People
        assertEquals(
            HomeNavTab.PEOPLE,
            DockMotionConfig.resolveDragReleaseTab(
                progress = 0.30f,
                startTab = HomeNavTab.HOME,
                velocityPxPerSec = 520f,
                flickThresholdPxPerSec = threshold
            )
        )

        // Quick left flick at 1.70 advances back to People
        assertEquals(
            HomeNavTab.PEOPLE,
            DockMotionConfig.resolveDragReleaseTab(
                progress = 1.70f,
                startTab = HomeNavTab.TIMELINE,
                velocityPxPerSec = -480f,
                flickThresholdPxPerSec = threshold
            )
        )

        // Flick past boundaries clamps cleanly to HOME / TIMELINE
        assertEquals(
            HomeNavTab.TIMELINE,
            DockMotionConfig.resolveDragReleaseTab(
                progress = 1.98f,
                startTab = HomeNavTab.TIMELINE,
                velocityPxPerSec = 900f,
                flickThresholdPxPerSec = threshold
            )
        )
        assertEquals(
            HomeNavTab.HOME,
            DockMotionConfig.resolveDragReleaseTab(
                progress = 0.02f,
                startTab = HomeNavTab.HOME,
                velocityPxPerSec = -900f,
                flickThresholdPxPerSec = threshold
            )
        )
    }

    @Test
    fun resolveThreeTabLabelWeights_expandsMiddleTabDuringDragWhilePreservingTapSuppression() {
        // Direct tap Home -> Timeline keeps People collapsed at midpoint 1.0f
        val (hTap, pTap, tTap) = DockMotionConfig.resolveThreeTabLabelWeights(
            progress = 1.0f,
            fromTab = HomeNavTab.HOME,
            toTab = HomeNavTab.TIMELINE,
            includeMiddleTab = false
        )
        assertEquals(0f, hTap, 0.001f)
        assertEquals(0f, pTap, 0.001f)
        assertEquals(0f, tTap, 0.001f)

        // Active drag scrubbing through 1.0f expands People naturally to 1.0f
        val (hDrag, pDrag, tDrag) = DockMotionConfig.resolveThreeTabLabelWeights(
            progress = 1.0f,
            fromTab = HomeNavTab.HOME,
            toTab = HomeNavTab.TIMELINE,
            includeMiddleTab = true
        )
        assertEquals(0f, hDrag, 0.001f)
        assertEquals(1f, pDrag, 0.001f)
        assertEquals(0f, tDrag, 0.001f)
    }

    @Test
    fun concentricThreeTabDock_matchesVerticalAndHorizontalInsetAt4dp() {
        assertEquals(DockMotionConfig.PILL_VERTICAL_PADDING_DP, DockMotionConfig.PILL_HORIZONTAL_INSET_DP)
        assertEquals(4, DockMotionConfig.PILL_HORIZONTAL_INSET_DP)

        val people = DockMotionConfig.resolveThreeTabDockDimensions("People")
        assertEquals(124 + 52 * 2 + 8, people.dockWidthDp)

        val connections = DockMotionConfig.resolveThreeTabDockDimensions("Connections")
        assertEquals(150 + 52 * 2 + 8, connections.dockWidthDp)
    }

    @Test
    fun momentumProjectionAndVelocityNormalization_matchAdr0044Physics() {
        val slotPx = 156f // 52dp at 3x density

        assertEquals(0f, DockMotionConfig.normalizeDockVelocity(300f, 0f), 0.001f)
        assertEquals(12f, DockMotionConfig.normalizeDockVelocity(9000f, slotPx), 0.001f)
        assertEquals(-12f, DockMotionConfig.normalizeDockVelocity(-9000f, slotPx), 0.001f)

        // Gentle release at 0.25 stays on Home
        assertEquals(
            HomeNavTab.HOME,
            DockMotionConfig.resolveDragReleaseTabWithMomentum(
                progress = 0.25f,
                startTab = HomeNavTab.HOME,
                velocityPxPerSec = 40f,
                inactiveSlotWidthPx = slotPx
            )
        )

        // Brisk right flick at 0.25 projects forward to People
        assertEquals(
            HomeNavTab.PEOPLE,
            DockMotionConfig.resolveDragReleaseTabWithMomentum(
                progress = 0.25f,
                startTab = HomeNavTab.HOME,
                velocityPxPerSec = 900f,
                inactiveSlotWidthPx = slotPx
            )
        )

        // Brisk left flick at 1.75 projects back to People
        assertEquals(
            HomeNavTab.PEOPLE,
            DockMotionConfig.resolveDragReleaseTabWithMomentum(
                progress = 1.75f,
                startTab = HomeNavTab.TIMELINE,
                velocityPxPerSec = -900f,
                inactiveSlotWidthPx = slotPx
            )
        )

        // Hard right flick at Timeline clamps cleanly to Timeline
        assertEquals(
            HomeNavTab.TIMELINE,
            DockMotionConfig.resolveDragReleaseTabWithMomentum(
                progress = 1.9f,
                startTab = HomeNavTab.TIMELINE,
                velocityPxPerSec = 2500f,
                inactiveSlotWidthPx = slotPx
            )
        )
    }

    @Test
    fun interactiveSpringToken_matchesAdr0044Spec() {
        val spring = com.example.hello.ui.theme.MotionTokens.dockInteractiveSpring()
        assertEquals(0.84f, spring.dampingRatio, 0.001f)
        assertEquals(360f, spring.stiffness, 0.001f)
        assertEquals(0.001f, spring.visibilityThreshold ?: -1f, 0.0001f)
    }

    @Test
    fun constantOpticalPill_keepsDockAndFabFixedWhileHuggingAllTabs() {
        val peopleDims = DockMotionConfig.resolveThreeTabDockDimensions("People")
        assertEquals(124, peopleDims.homePillWidthDp)
        assertEquals(124, peopleDims.relationshipPillWidthDp)
        assertEquals(124, peopleDims.timelinePillWidthDp)
        assertEquals(124, peopleDims.activePillWidthDp)
        assertEquals(236, peopleDims.dockWidthDp)

        val friendsDims = DockMotionConfig.resolveThreeTabDockDimensions("Friends")
        assertEquals(124, friendsDims.activePillWidthDp)
        assertEquals(236, friendsDims.dockWidthDp)

        val contactsDims = DockMotionConfig.resolveThreeTabDockDimensions("Contacts")
        assertEquals(124, contactsDims.activePillWidthDp)
        assertEquals(236, contactsDims.dockWidthDp)

        val connectionsDims = DockMotionConfig.resolveThreeTabDockDimensions("Connections")
        assertEquals(150, connectionsDims.activePillWidthDp)
        assertEquals(262, connectionsDims.dockWidthDp)

        // Direct Home <-> Timeline tap (includeMiddleTab = false) keeps pill constant width and middle slot locked at 52dp
        val (skipLeft, skipRight) = DockMotionConfig.calculateThreeTabOpticalPillBounds(
            dimensions = connectionsDims,
            progress = 1f,
            includeMiddleTab = false
        )
        assertEquals(150f, skipRight - skipLeft, 0.001f)
        val (skipS0, skipS1, skipS2) = DockMotionConfig.calculateThreeTabOpticalSlotWidths(
            dimensions = connectionsDims,
            progress = 1f,
            includeMiddleTab = false
        )
        assertEquals(connectionsDims.innerTrackWidthDp.toFloat(), skipS0 + skipS1 + skipS2, 0.001f)
        assertEquals(52f, skipS1, 0.001f)

        // Verify constant pill width, fixed inner track sum, locked 52dp inactive slots, hit-test, and drag inversion
        listOf("People", "Friends", "Contacts", "Connections").forEach { term ->
            val dims = DockMotionConfig.resolveThreeTabDockDimensions(term)
            val trackW = dims.innerTrackWidthDp.toFloat()
            val pillW = dims.activePillWidthDp.toFloat()

            // At Home (0f): pill matches [0, pillW], inactive slots strictly 52dp
            val (hLeft, hRight) = DockMotionConfig.calculateThreeTabOpticalPillBounds(dims, 0f)
            assertEquals(0f, hLeft, 0.001f)
            assertEquals(pillW, hRight - hLeft, 0.001f)
            val (hs0, hs1, hs2) = DockMotionConfig.calculateThreeTabOpticalSlotWidths(dims, 0f)
            assertEquals(trackW, hs0 + hs1 + hs2, 0.001f)
            assertEquals(52f, hs1, 0.001f)
            assertEquals(52f, hs2, 0.001f)

            // At People (1f): pill is centered with 52dp on both sides
            val (pLeft, pRight) = DockMotionConfig.calculateThreeTabOpticalPillBounds(dims, 1f)
            assertEquals(52f, pLeft, 0.001f)
            assertEquals(pillW, pRight - pLeft, 0.001f)
            val (ms0, ms1, ms2) = DockMotionConfig.calculateThreeTabOpticalSlotWidths(dims, 1f)
            assertEquals(52f, ms0, 0.001f)
            assertEquals(pillW, ms1, 0.001f)
            assertEquals(52f, ms2, 0.001f)

            // At Timeline (2f): pill sits flush right against static track edge with 52dp inactive Home & People
            val (tLeft, tRight) = DockMotionConfig.calculateThreeTabOpticalPillBounds(dims, 2f)
            assertEquals(trackW, tRight, 0.001f)
            assertEquals(pillW, tRight - tLeft, 0.001f)
            val (ts0, ts1, ts2) = DockMotionConfig.calculateThreeTabOpticalSlotWidths(dims, 2f)
            assertEquals(52f, ts0, 0.001f)
            assertEquals(52f, ts1, 0.001f)
            assertEquals(pillW, ts2, 0.001f)

            // Midpoint (0.5f and 1.5f): slot sum strictly invariant == static trackW
            listOf(0.5f, 1.5f).forEach { p ->
                val (s0, s1, s2) = DockMotionConfig.calculateThreeTabOpticalSlotWidths(dims, p)
                assertEquals(trackW, s0 + s1 + s2, 0.001f)
            }

            // Drag center inversion round-trips 0f, 1f, 2f exactly and clamps firmly
            assertEquals(0f, DockMotionConfig.calculateDragProgressFromCenter((hLeft + hRight) / 2f, dims), 0.001f)
            assertEquals(1f, DockMotionConfig.calculateDragProgressFromCenter((pLeft + pRight) / 2f, dims), 0.001f)
            assertEquals(2f, DockMotionConfig.calculateDragProgressFromCenter((tLeft + tRight) / 2f, dims), 0.001f)
            assertEquals(0f, DockMotionConfig.calculateDragProgressFromCenter(-30f, dims), 0.001f)
            assertEquals(2f, DockMotionConfig.calculateDragProgressFromCenter(trackW + 30f, dims), 0.001f)

            // Resting hit-test matches exact slot bounds
            assertEquals(HomeNavTab.HOME, DockMotionConfig.hitTestThreeTabSlot(hRight - 2f, dims, HomeNavTab.HOME))
            assertEquals(HomeNavTab.PEOPLE, DockMotionConfig.hitTestThreeTabSlot(hRight + 26f, dims, HomeNavTab.HOME))
            assertEquals(HomeNavTab.TIMELINE, DockMotionConfig.hitTestThreeTabSlot(hRight + 52f + 26f, dims, HomeNavTab.HOME))
            assertEquals(HomeNavTab.HOME, DockMotionConfig.hitTestThreeTabSlot(26f, dims, HomeNavTab.TIMELINE))
            assertEquals(HomeNavTab.PEOPLE, DockMotionConfig.hitTestThreeTabSlot(78f, dims, HomeNavTab.TIMELINE))
            assertEquals(HomeNavTab.TIMELINE, DockMotionConfig.hitTestThreeTabSlot(tLeft + 26f, dims, HomeNavTab.TIMELINE))
        }
    }

    @Test
    fun tabLabelAndIconRevealEasing_isSmoothMonotonicAndReducedMotionSafe() {
        // Label stays invisible until w > 0.25f so outgoing glyphs never clip visibly
        assertEquals(0f, DockMotionConfig.calculateTabLabelRevealAlpha(0f), 0.001f)
        assertEquals(0f, DockMotionConfig.calculateTabLabelRevealAlpha(0.25f), 0.001f)
        assertEquals(1f, DockMotionConfig.calculateTabLabelRevealAlpha(1f), 0.001f)
        var prevAlpha = -1f
        for (i in 0..20) {
            val w = i / 20f
            val alpha = DockMotionConfig.calculateTabLabelRevealAlpha(w)
            assertTrue("Label alpha must be monotonically non-decreasing at w=$w", alpha >= prevAlpha)
            prevAlpha = alpha
        }

        // Label glides 6dp -> 0dp with StrongEaseOut across visible window; 0dp under reduced motion
        assertEquals(6f, DockMotionConfig.calculateTabLabelSlideOffsetDp(0.25f, isReducedMotion = false), 0.001f)
        assertEquals(0f, DockMotionConfig.calculateTabLabelSlideOffsetDp(1f, isReducedMotion = false), 0.001f)
        assertTrue(DockMotionConfig.calculateTabLabelSlideOffsetDp(0.5f, isReducedMotion = false) in 0f..6f)
        assertEquals(0f, DockMotionConfig.calculateTabLabelSlideOffsetDp(0.5f, isReducedMotion = true), 0.001f)

        // Icon crossfade is balanced 0.5/0.5 at midpoint with smoothstep endpoints
        assertEquals(0f, DockMotionConfig.calculateTabIconCrossfadeAlpha(0f), 0.001f)
        assertEquals(0.5f, DockMotionConfig.calculateTabIconCrossfadeAlpha(0.5f), 0.001f)
        assertEquals(1f, DockMotionConfig.calculateTabIconCrossfadeAlpha(1f), 0.001f)

        // Filled icon blooms 0.92 -> 1.0, outlined recedes 1.0 -> 0.96, both 1.0 under reduced motion
        assertEquals(0.92f, DockMotionConfig.calculateTabFilledIconScale(0f, isReducedMotion = false), 0.001f)
        assertEquals(1f, DockMotionConfig.calculateTabFilledIconScale(1f, isReducedMotion = false), 0.001f)
        assertEquals(1f, DockMotionConfig.calculateTabOutlinedIconScale(0f, isReducedMotion = false), 0.001f)
        assertEquals(0.96f, DockMotionConfig.calculateTabOutlinedIconScale(1f, isReducedMotion = false), 0.001f)
        assertEquals(1f, DockMotionConfig.calculateTabFilledIconScale(0.3f, isReducedMotion = true), 0.001f)
        assertEquals(1f, DockMotionConfig.calculateTabOutlinedIconScale(0.3f, isReducedMotion = true), 0.001f)
    }

    @Test
    fun tabPressTargetScale_matchesInactiveActiveAndReducedMotionSpec() {
        assertEquals(
            0.95f,
            DockMotionConfig.resolveTabPressTargetScale(isPressed = true, isSelected = false, isReducedMotion = false),
            0.001f
        )
        assertEquals(
            DockMotionConfig.PILL_DRAG_SCALE,
            DockMotionConfig.resolveTabPressTargetScale(isPressed = true, isSelected = true, isReducedMotion = false),
            0.001f
        )
        assertEquals(
            1f,
            DockMotionConfig.resolveTabPressTargetScale(isPressed = false, isSelected = false, isReducedMotion = false),
            0.001f
        )
        assertEquals(
            1f,
            DockMotionConfig.resolveTabPressTargetScale(isPressed = true, isSelected = false, isReducedMotion = true),
            0.001f
        )
        assertEquals(
            1f,
            DockMotionConfig.resolveTabPressTargetScale(isPressed = true, isSelected = true, isReducedMotion = true),
            0.001f
        )
    }

    @Test
    fun contentHuggingThreeTabDock_hugsActivePillAndInactiveIconsWithoutVoidGaps() {
        val halfIcon = 11f
        listOf("People", "Friends", "Contacts", "Connections").forEach { term ->
            val dims = DockMotionConfig.resolveThreeTabDockDimensions(term)

            // Every resting state must tightly hug: activePill + 2 * 52dp inactive slots (max gap <= 30dp, asymmetry <= 16dp)
            listOf(0f to "Home", 1f to term, 2f to "Timeline").forEach { (progress, label) ->
                val (s0, s1, s2) = DockMotionConfig.calculateThreeTabOpticalSlotWidths(dims, progress)
                val (pLeft, pRight) = DockMotionConfig.calculateThreeTabOpticalPillBounds(dims, progress)

                val item0 = if (progress == 0f) pLeft to pRight else (s0 / 2f - halfIcon) to (s0 / 2f + halfIcon)
                val item1 = if (progress == 1f) pLeft to pRight else (s0 + s1 / 2f - halfIcon) to (s0 + s1 / 2f + halfIcon)
                val item2 = if (progress == 2f) pLeft to pRight else (s0 + s1 + s2 / 2f - halfIcon) to (s0 + s1 + s2 / 2f + halfIcon)

                val gap01 = item1.first - item0.second
                val gap12 = item2.first - item1.second
                val asymmetry = kotlin.math.abs(gap01 - gap12)

                assertTrue(
                    "$term/$label: visual gap must hug <= 30dp (got gap01=$gap01, gap12=$gap12)",
                    gap01 <= 30.01f && gap12 <= 30.01f
                )
                assertTrue(
                    "$term/$label: gap asymmetry must be <= 16dp (got $asymmetry: gap01=$gap01, gap12=$gap12)",
                    asymmetry <= 16.01f
                )
            }
        }
    }
}
