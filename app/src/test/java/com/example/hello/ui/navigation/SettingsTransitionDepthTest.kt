package com.example.hello.ui.navigation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsTransitionDepthTest {

    @Test
    fun isSettingsRoute_matchesHubAndNestedSettingsRoutesOnly() {
        assertTrue(isSettingsRoute(SettingsRoute.ROUTE_NAME))
        assertTrue(isSettingsRoute(SettingsAppearanceRoute.ROUTE_NAME))
        assertTrue(isSettingsRoute(SettingsPreferencesRoute.ROUTE_NAME))
        assertTrue(isSettingsRoute(SettingsLicensesRoute.ROUTE_NAME))

        assertFalse(isSettingsRoute(null))
        assertFalse(isSettingsRoute(HomeRoute.ROUTE_NAME))
        assertFalse(isSettingsRoute(PeopleRoute.ROUTE_NAME))
        assertFalse(isSettingsRoute(TimelineRoute.ROUTE_NAME))
        assertFalse(isSettingsRoute(PersonDetailRoute.createRoute("c-1")))
        assertFalse(isSettingsRoute(ArchivedContactsRoute.ROUTE_NAME))
    }

    @Test
    fun calculateWarmRootDepthTransform_forSettings_keepsFullScaleAndFrontLoadsFade() {
        val width = 1080f

        val start = calculateWarmRootDepthTransform(depth = 0f, widthPx = width, isSettingsTransition = true)
        assertEquals(0f, start.translationX, 0.001f)
        assertEquals(1f, start.scale, 0.001f)
        assertEquals(1f, start.alpha, 0.001f)

        val mid = calculateWarmRootDepthTransform(depth = 0.35f, widthPx = width, isSettingsTransition = true)
        assertEquals(-0.35f * (width / 3f), mid.translationX, 0.01f)
        assertEquals("Home must not shrink during Settings transition (prevents top gradient seam)", 1f, mid.scale, 0.001f)
        assertEquals(0.51f, mid.alpha, 0.01f)

        // Around ~72% of slide, Home and its Ambient Header Wash are already fully dissolved
        val dissolved = calculateWarmRootDepthTransform(depth = 0.72f, widthPx = width, isSettingsTransition = true)
        assertEquals(1f, dissolved.scale, 0.001f)
        assertEquals(0f, dissolved.alpha, 0.001f)

        // At depth >= 0.999f, parked offscreen with alpha already 0 (no abrupt pop)
        val settled = calculateWarmRootDepthTransform(depth = 1f, widthPx = width, isSettingsTransition = true)
        assertEquals(-width * 2f, settled.translationX, 0.01f)
        assertEquals(1f, settled.scale, 0.001f)
        assertEquals(0f, settled.alpha, 0.001f)
    }

    @Test
    fun calculateWarmRootDepthTransform_forSettingsPredictiveBack_fadesHomeSmoothlyBackIn() {
        val width = 1080f
        val depthAtStart = resolveDepthFractionWithPredictiveBack(
            isDeeperRoute = true,
            animatedDepthFraction = 1f,
            deeperBackProgress = 0f
        )
        val depthMidScrub = resolveDepthFractionWithPredictiveBack(
            isDeeperRoute = true,
            animatedDepthFraction = 1f,
            deeperBackProgress = 0.6f
        )
        val depthCommitted = resolveDepthFractionWithPredictiveBack(
            isDeeperRoute = true,
            animatedDepthFraction = 1f,
            deeperBackProgress = 1f
        )

        val atStart = calculateWarmRootDepthTransform(depthAtStart, width, isSettingsTransition = true)
        val midScrub = calculateWarmRootDepthTransform(depthMidScrub, width, isSettingsTransition = true)
        val committed = calculateWarmRootDepthTransform(depthCommitted, width, isSettingsTransition = true)

        assertEquals(0f, atStart.alpha, 0.001f)
        assertTrue("Home should be smoothly fading back in during predictive back scrub", midScrub.alpha in 0.3f..0.6f)
        assertEquals(1f, midScrub.scale, 0.001f)
        assertEquals(1f, committed.alpha, 0.001f)
        assertEquals(0f, committed.translationX, 0.001f)
    }

    @Test
    fun calculateWarmRootDepthTransform_forNonSettings_preservesExistingScaleAndAlpha() {
        val width = 1080f
        val mid = calculateWarmRootDepthTransform(depth = 0.5f, widthPx = width, isSettingsTransition = false)
        assertEquals(-0.5f * (width / 3f), mid.translationX, 0.01f)
        assertEquals(0.96f, mid.scale, 0.001f)
        assertEquals(1f, mid.alpha, 0.001f)

        // Smooth alpha ramp across 0.85..1.0 eliminates Frame-1 hard pop on exit while keeping 0.92x scale
        val nearEnd = calculateWarmRootDepthTransform(depth = 0.925f, widthPx = width, isSettingsTransition = false)
        assertEquals(0.926f, nearEnd.scale, 0.001f)
        assertEquals(0.5f, nearEnd.alpha, 0.01f)

        val almostEnd = calculateWarmRootDepthTransform(depth = 0.998f, widthPx = width, isSettingsTransition = false)
        assertTrue("Alpha must approach 0 smoothly before 0.999f", almostEnd.alpha < 0.05f)
    }
}
