package com.example.hello.ui.components

import com.example.hello.SplashHandoffGate
import com.example.hello.computeSplashExitFadeDelayMs
import com.example.hello.ui.theme.MotionTokens
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AnimatedHelloLogoTest {

    @Test
    fun totalDurations_matchWritingItDownSpecAndReducedMotion() {
        assertEquals(480, helloMarkTotalDurationMs(HelloMarkAnimationMode.LAUNCH, isReducedMotion = false))
        assertEquals(1670, helloMarkTotalDurationMs(HelloMarkAnimationMode.WELCOME, isReducedMotion = false))
        assertEquals(400, helloMarkTotalDurationMs(HelloMarkAnimationMode.SAVED, isReducedMotion = false))

        assertEquals(180, helloMarkTotalDurationMs(HelloMarkAnimationMode.LAUNCH, isReducedMotion = true))
        assertEquals(120, helloMarkTotalDurationMs(HelloMarkAnimationMode.WELCOME, isReducedMotion = true))
        assertEquals(120, helloMarkTotalDurationMs(HelloMarkAnimationMode.SAVED, isReducedMotion = true))
    }

    @Test
    fun launchTimeline_keepsBadgeStaticFromFrameZeroAndWritesSquiggleIn480ms() {
        // Frame 0: band + outline match the Android system splash badge identically; squiggle hasn't started
        val start = computeHelloMarkTimelineFrame(HelloMarkAnimationMode.LAUNCH, elapsedMs = 0f, isReducedMotion = false)
        assertEquals(1f, start.bandAlpha, 0.001f)
        assertEquals(0f, start.bandOffsetYUnits, 0.001f)
        assertEquals(1f, start.outlineProgress, 0.001f)
        assertEquals(1f, start.outlineAlpha, 0.001f)
        assertEquals(0f, start.squiggleProgress, 0.001f)
        assertEquals(0f, start.squiggleAlpha, 0.001f)

        // At 240ms: badge stays rock-solid; squiggle is mid-stroke
        val mid = computeHelloMarkTimelineFrame(HelloMarkAnimationMode.LAUNCH, elapsedMs = 240f, isReducedMotion = false)
        assertEquals(1f, mid.bandAlpha, 0.001f)
        assertEquals(1f, mid.outlineProgress, 0.001f)
        assertTrue(mid.squiggleProgress > 0.5f && mid.squiggleProgress < 1f)
        assertEquals(1f, mid.squiggleAlpha, 0.001f)

        // At 480ms: all launch elements complete, no wordmark letters active
        val end = computeHelloMarkTimelineFrame(HelloMarkAnimationMode.LAUNCH, elapsedMs = 480f, isReducedMotion = false)
        assertEquals(1f, end.bandAlpha, 0.001f)
        assertEquals(0f, end.bandOffsetYUnits, 0.001f)
        assertEquals(1f, end.outlineProgress, 0.001f)
        assertEquals(1f, end.squiggleProgress, 0.001f)
        assertTrue(end.letterProgress.all { it == 0f })
        assertTrue(end.letterAlpha.all { it == 0f })
    }

    @Test
    fun welcomeTimeline_staggersFiveLettersBy90msStartingAt1050ms() {
        // Before 1050ms: squiggle still finishing, no letters started
        val at1000 = computeHelloMarkTimelineFrame(HelloMarkAnimationMode.WELCOME, elapsedMs = 1000f, isReducedMotion = false)
        assertEquals(1f, at1000.bandAlpha, 0.001f)
        assertEquals(1f, at1000.outlineProgress, 0.001f)
        assertTrue(at1000.squiggleProgress > 0.8f && at1000.squiggleProgress < 1f)
        assertTrue(at1000.letterProgress.all { it == 0f })

        // At 1200ms: letters 0 (1050ms) and 1 (1140ms) are drawing; letters 2 (1230ms), 3, 4 haven't started
        val at1200 = computeHelloMarkTimelineFrame(HelloMarkAnimationMode.WELCOME, elapsedMs = 1200f, isReducedMotion = false)
        assertTrue(at1200.letterProgress[0] > at1200.letterProgress[1])
        assertTrue(at1200.letterProgress[1] > 0f)
        assertEquals(0f, at1200.letterProgress[2], 0.001f)
        assertEquals(0f, at1200.letterProgress[3], 0.001f)
        assertEquals(0f, at1200.letterProgress[4], 0.001f)

        // At 1670ms: all 5 letters fully drawn
        val end = computeHelloMarkTimelineFrame(HelloMarkAnimationMode.WELCOME, elapsedMs = 1670f, isReducedMotion = false)
        assertEquals(1f, end.squiggleProgress, 0.001f)
        assertTrue(end.letterProgress.all { it == 1f })
        assertTrue(end.letterAlpha.all { it == 1f })
    }

    @Test
    fun savedTimeline_keepsBandAndOutlineStaticAndRedrawsSquiggleIn400ms() {
        val start = computeHelloMarkTimelineFrame(HelloMarkAnimationMode.SAVED, elapsedMs = 0f, isReducedMotion = false)
        assertEquals(1f, start.bandAlpha, 0.001f)
        assertEquals(0f, start.bandOffsetYUnits, 0.001f)
        assertEquals(1f, start.outlineProgress, 0.001f)
        assertEquals(1f, start.outlineAlpha, 0.001f)
        assertEquals(0f, start.squiggleProgress, 0.001f)
        assertEquals(0f, start.squiggleAlpha, 0.001f)

        val mid = computeHelloMarkTimelineFrame(HelloMarkAnimationMode.SAVED, elapsedMs = 200f, isReducedMotion = false)
        assertTrue(mid.squiggleProgress > 0.5f && mid.squiggleProgress < 1f)
        assertEquals(1f, mid.squiggleAlpha, 0.001f)

        val end = computeHelloMarkTimelineFrame(HelloMarkAnimationMode.SAVED, elapsedMs = 400f, isReducedMotion = false)
        assertEquals(1f, end.squiggleProgress, 0.001f)
        assertEquals(1f, end.squiggleAlpha, 0.001f)
    }

    @Test
    fun reducedMotion_rendersStaticLaunchMarkAnd120msFadeForWelcomeAndSaved() {
        val launchStart = computeHelloMarkTimelineFrame(HelloMarkAnimationMode.LAUNCH, elapsedMs = 0f, isReducedMotion = true)
        assertEquals(1f, launchStart.bandAlpha, 0.001f)
        assertEquals(0f, launchStart.bandOffsetYUnits, 0.001f)
        assertEquals(1f, launchStart.outlineProgress, 0.001f)
        assertEquals(1f, launchStart.outlineAlpha, 0.001f)
        assertEquals(1f, launchStart.squiggleProgress, 0.001f)
        assertEquals(1f, launchStart.squiggleAlpha, 0.001f)
        assertTrue(launchStart.letterProgress.all { it == 0f })

        val midWelcome = computeHelloMarkTimelineFrame(HelloMarkAnimationMode.WELCOME, elapsedMs = 60f, isReducedMotion = true)
        assertEquals(0.5f, midWelcome.bandAlpha, 0.001f)
        assertEquals(0f, midWelcome.bandOffsetYUnits, 0.001f)
        assertEquals(1f, midWelcome.outlineProgress, 0.001f)
        assertEquals(0.5f, midWelcome.outlineAlpha, 0.001f)
        assertEquals(1f, midWelcome.squiggleProgress, 0.001f)
        assertEquals(0.5f, midWelcome.squiggleAlpha, 0.001f)
        assertTrue(midWelcome.letterProgress.all { it == 1f })
        assertTrue(midWelcome.letterAlpha.all { kotlin.math.abs(it - 0.5f) < 0.001f })

        val endSaved = computeHelloMarkTimelineFrame(HelloMarkAnimationMode.SAVED, elapsedMs = 120f, isReducedMotion = true)
        assertEquals(1f, endSaved.bandAlpha, 0.001f)
        assertEquals(1f, endSaved.squiggleProgress, 0.001f)
        assertEquals(1f, endSaved.squiggleAlpha, 0.001f)
        assertTrue(endSaved.letterProgress.all { it == 0f })
    }

    @Test
    fun shouldPlayLaunchMarkAnimation_respectsAllGatingRules() {
        assertTrue(
            shouldPlayLaunchMarkAnimation(
                hasPlayedForLaunch = false,
                hasCompletedOnboarding = true,
                hasInitialDeepLink = false
            )
        )
        assertFalse(
            shouldPlayLaunchMarkAnimation(
                hasPlayedForLaunch = true,
                hasCompletedOnboarding = true,
                hasInitialDeepLink = false
            )
        )
        assertFalse(
            shouldPlayLaunchMarkAnimation(
                hasPlayedForLaunch = false,
                hasCompletedOnboarding = false,
                hasInitialDeepLink = false
            )
        )
        assertFalse(
            shouldPlayLaunchMarkAnimation(
                hasPlayedForLaunch = false,
                hasCompletedOnboarding = true,
                hasInitialDeepLink = true
            )
        )
        assertFalse(
            shouldPlayLaunchMarkAnimation(
                hasPlayedForLaunch = false,
                hasCompletedOnboarding = true,
                hasInitialDeepLink = false,
                usesNativeAnimatedSplash = true
            )
        )
    }

    @Test
    fun splashHandoffGate_releasesOnlyWhenAllThreeSignalsArriveOrTimeoutFires() {
        val gate = SplashHandoffGate()
        assertFalse(gate.isReady)
        gate.markActivityPreferencesReady()
        assertFalse(gate.isReady)
        gate.markShellContentReady()
        assertFalse(gate.isReady)
        gate.markRepositoryInitialLoadReady()
        assertTrue(gate.isReady)

        val repoFirst = SplashHandoffGate()
        repoFirst.markRepositoryInitialLoadReady()
        repoFirst.markShellContentReady()
        assertFalse(repoFirst.isReady)
        repoFirst.markActivityPreferencesReady()
        assertTrue(repoFirst.isReady)

        val timedOut = SplashHandoffGate()
        assertFalse(timedOut.isReady)
        timedOut.markTimedOut()
        assertTrue(timedOut.isReady)
    }

    @Test
    fun computeSplashExitFadeDelayMs_respectsAvdRemainingTimeAndGuards() {
        // Fast startup: 300ms elapsed of 550ms AVD + 140ms hold -> 390ms remaining
        assertEquals(
            390L,
            computeSplashExitFadeDelayMs(
                sdkInt = 31,
                isReducedMotion = false,
                iconAnimationStartMillis = 1_000L,
                iconAnimationDurationMillis = 550L,
                holdAfterAnimationMs = 140L,
                nowMillis = 1_300L
            )
        )
        // Slower startup: AVD + hold already finished -> fade out immediately
        assertEquals(
            0L,
            computeSplashExitFadeDelayMs(
                sdkInt = 36,
                isReducedMotion = false,
                iconAnimationStartMillis = 1_000L,
                iconAnimationDurationMillis = 550L,
                holdAfterAnimationMs = 140L,
                nowMillis = 2_000L
            )
        )
        // Reduced motion skips waiting for the AVD timer
        assertEquals(
            0L,
            computeSplashExitFadeDelayMs(
                sdkInt = 34,
                isReducedMotion = true,
                iconAnimationStartMillis = 1_000L,
                iconAnimationDurationMillis = 550L,
                holdAfterAnimationMs = 140L,
                nowMillis = 1_100L
            )
        )
        // API < 31 delegates to Compose fallback immediately
        assertEquals(
            0L,
            computeSplashExitFadeDelayMs(
                sdkInt = 30,
                isReducedMotion = false,
                iconAnimationStartMillis = 1_000L,
                iconAnimationDurationMillis = 550L,
                holdAfterAnimationMs = 140L,
                nowMillis = 1_100L
            )
        )
        // Clock jump backward clamps cleanly to duration + hold
        assertEquals(
            690L,
            computeSplashExitFadeDelayMs(
                sdkInt = 31,
                isReducedMotion = false,
                iconAnimationStartMillis = 1_000L,
                iconAnimationDurationMillis = 550L,
                holdAfterAnimationMs = 140L,
                nowMillis = 500L
            )
        )
    }
}
