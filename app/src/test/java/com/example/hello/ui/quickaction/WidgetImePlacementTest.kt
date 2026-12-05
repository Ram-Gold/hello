package com.example.hello.ui.quickaction

import com.example.hello.data.preferences.FakeUserPreferencesRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class WidgetImePlacementTest {

    @Test
    fun resolveInitialBottomPaddingPx_usesLearnedHeightWhenValid_elseFallsBackTo40Percent() {
        // First launch (saved == 0) -> 40% of 2400px = 960px
        assertEquals(
            960,
            WidgetImePlacement.resolveInitialBottomPaddingPx(
                savedImeHeightPx = 0,
                screenHeightPx = 2400,
                navBarBottomPx = 120
            )
        )

        // Learned height valid (> navBarBottomPx) -> returns exact learned height
        assertEquals(
            912,
            WidgetImePlacement.resolveInitialBottomPaddingPx(
                savedImeHeightPx = 912,
                screenHeightPx = 2400,
                navBarBottomPx = 120
            )
        )

        // Implausibly small saved height (<= navBarBottomPx) -> falls back to 40%
        assertEquals(
            960,
            WidgetImePlacement.resolveInitialBottomPaddingPx(
                savedImeHeightPx = 80,
                screenHeightPx = 2400,
                navBarBottomPx = 120
            )
        )

        // Implausibly large saved height (> 65% screen height) -> clamped cleanly
        val clamped = WidgetImePlacement.resolveInitialBottomPaddingPx(
            savedImeHeightPx = 2000,
            screenHeightPx = 2400,
            navBarBottomPx = 120
        )
        assertTrue("Saved height must be clamped below 65% of screen height", clamped <= (2400 * 0.65f).toInt())
    }

    @Test
    fun resolveTargetBottomPaddingPx_locksImmediatelyToImeAnimationTargetSoCardIsNeverBehindKeyboard() {
        // Keyboard taller than initial guess -> immediately snaps to exact target height
        assertEquals(
            1040,
            WidgetImePlacement.resolveTargetBottomPaddingPx(
                currentBottomPx = 960,
                imeAnimationTargetBottomPx = 1040,
                navBarBottomPx = 120
            )
        )
        // Before IME target is available (<= navBarBottomPx) -> keeps pre-positioned height
        assertEquals(
            960,
            WidgetImePlacement.resolveTargetBottomPaddingPx(
                currentBottomPx = 960,
                imeAnimationTargetBottomPx = 0,
                navBarBottomPx = 120
            )
        )
    }

    @Test
    fun shouldApplySettledCorrection_onlyTriggersWhenDeltaExceedsThreshold() {
        val thresholdPx = 12 // ~4dp at 3x density

        assertFalse(
            "Delta within 4dp threshold should not trigger relayout",
            WidgetImePlacement.shouldApplySettledCorrection(
                currentBottomPx = 840,
                settledImeBottomPx = 848,
                thresholdPx = thresholdPx
            )
        )
        assertFalse(
            "Zero settled height must not trigger correction",
            WidgetImePlacement.shouldApplySettledCorrection(
                currentBottomPx = 840,
                settledImeBottomPx = 0,
                thresholdPx = thresholdPx
            )
        )
        assertTrue(
            "Delta exceeding 4dp threshold must trigger single correction",
            WidgetImePlacement.shouldApplySettledCorrection(
                currentBottomPx = 840,
                settledImeBottomPx = 900,
                thresholdPx = thresholdPx
            )
        )
    }

    @Test
    fun shouldDismissOnImeChange_dismissesOnlyAfterImeWasObservedVisibleAndThenCloses() {
        // Before keyboard finishes rising, IME is not visible yet -> never dismiss
        assertFalse(WidgetImePlacement.shouldDismissOnImeChange(hasSeenImeVisible = false, isImeVisibleNow = false))
        assertFalse(WidgetImePlacement.shouldDismissOnImeChange(hasSeenImeVisible = false, isImeVisibleNow = true))
        // Still visible -> keep open
        assertFalse(WidgetImePlacement.shouldDismissOnImeChange(hasSeenImeVisible = true, isImeVisibleNow = true))
        // Was visible and now closed -> always cancel & dismiss
        assertTrue(WidgetImePlacement.shouldDismissOnImeChange(hasSeenImeVisible = true, isImeVisibleNow = false))
        assertEquals(150L, WidgetImePlacement.IME_DISMISS_GRACE_MS)
    }

    @Test
    fun preferencesRepository_persistsPortraitAndLandscapeWidgetImeHeightsIndependently() = runTest {
        val repo = FakeUserPreferencesRepository()

        assertEquals(0, repo.userPreferencesFlow.first().widgetImeHeightPortraitPx)
        assertEquals(0, repo.userPreferencesFlow.first().widgetImeHeightLandscapePx)

        repo.setWidgetImeHeightPx(isLandscape = false, heightPx = 880)
        repo.setWidgetImeHeightPx(isLandscape = true, heightPx = 540)

        val prefs = repo.userPreferencesFlow.first()
        assertEquals(880, prefs.widgetImeHeightPortraitPx)
        assertEquals(540, prefs.widgetImeHeightLandscapePx)
    }

    @Test
    fun controller_hydratesFromDataStoreBeforeImeRises_andPersistsSettledHeight() = runTest {
        val repo = FakeUserPreferencesRepository()
        var cachedPx = 0
        var dismissed = false

        val controller = WidgetImePlacementController(
            scope = this,
            screenHeightPx = 2400,
            initialNavBarBottomPx = 120,
            thresholdPx = 12,
            initialCachedImePx = 0,
            onCacheImePx = { cachedPx = it },
            onPersistImePx = { repo.setWidgetImeHeightPx(isLandscape = false, heightPx = it) },
            onDismiss = { dismissed = true }
        )

        // Frame 0 falls back to 40% (960px)
        assertEquals(960, controller.restingBottomPaddingPx.value)

        // Cold-start DataStore emits saved height before IME appears -> updates immediately
        controller.onSavedPreferenceHeight(912)
        assertEquals(912, controller.restingBottomPaddingPx.value)
        assertEquals(912, cachedPx)

        // IME opens to 980px -> snaps and persists
        controller.onInsetsChanged(imeBottomPx = 980, navBarBottomPx = 120)
        runCurrent()
        assertEquals(980, controller.restingBottomPaddingPx.value)
        assertEquals(980, cachedPx)
        assertEquals(980, repo.userPreferencesFlow.first().widgetImeHeightPortraitPx)
        assertFalse(dismissed)

        controller.dispose()
    }

    @Test
    fun controller_ignoresTransientImeDropWithinGraceWindow_andDismissesAfterGraceExpires() = runTest {
        var dismissed = false
        val controller = WidgetImePlacementController(
            scope = this,
            screenHeightPx = 2400,
            initialNavBarBottomPx = 0,
            thresholdPx = 12,
            initialCachedImePx = 900,
            onCacheImePx = {},
            onPersistImePx = {},
            onDismiss = { dismissed = true }
        )

        // IME becomes visible, then navBar transitions from 0 -> 120 without losing hasSeenImeVisible
        controller.onInsetsChanged(imeBottomPx = 920, navBarBottomPx = 0)
        controller.onInsetsChanged(imeBottomPx = 920, navBarBottomPx = 120)

        // Transient IME flicker to 0 for 100ms (< 150ms grace window), then recovers
        controller.onInsetsChanged(imeBottomPx = 0, navBarBottomPx = 120)
        advanceTimeBy(100L)
        runCurrent()
        assertFalse("Transient IME drop under 150ms must not dismiss widget", dismissed)

        controller.onInsetsChanged(imeBottomPx = 920, navBarBottomPx = 120)
        advanceTimeBy(200L)
        runCurrent()
        assertFalse("Recovered IME must cancel pending dismiss timer", dismissed)

        // Real keyboard hide persists past 150ms grace window -> dismisses
        controller.onInsetsChanged(imeBottomPx = 0, navBarBottomPx = 120)
        advanceTimeBy(WidgetImePlacement.IME_DISMISS_GRACE_MS)
        runCurrent()
        assertTrue("Sustained IME hide past 150ms must dismiss widget", dismissed)
    }

    @Test
    fun resolveCloseOutcome_distinguishesSaveConfirmationFromCancel() {
        assertEquals(
            null,
            WidgetImePlacement.resolveCloseOutcome(isOpen = true, userMessage = "Please enter a name first")
        )
        assertEquals(
            WidgetImePlacement.CloseOutcome.ShowConfirmation("Saved Maya & logged encounter!"),
            WidgetImePlacement.resolveCloseOutcome(isOpen = false, userMessage = "Saved Maya & logged encounter!")
        )
        assertEquals(
            WidgetImePlacement.CloseOutcome.ShowConfirmation("Logged encounter with Maya!"),
            WidgetImePlacement.resolveCloseOutcome(isOpen = false, userMessage = "Logged encounter with Maya!")
        )
        assertEquals(
            WidgetImePlacement.CloseOutcome.FinishImmediately,
            WidgetImePlacement.resolveCloseOutcome(isOpen = false, userMessage = null)
        )
        assertEquals(
            WidgetImePlacement.CloseOutcome.FinishImmediately,
            WidgetImePlacement.resolveCloseOutcome(isOpen = false, userMessage = "   ")
        )
        assertEquals(5000L, WidgetImePlacement.SAVE_CONFIRMATION_TOAST_DURATION_MS)
    }

    @Test
    fun controller_suppressingAutoDismiss_preventsImeHideFromKillingSaveConfirmationToast() = runTest {
        var dismissed = false
        val controller = WidgetImePlacementController(
            scope = this,
            screenHeightPx = 2400,
            initialNavBarBottomPx = 120,
            thresholdPx = 12,
            initialCachedImePx = 900,
            onCacheImePx = {},
            onPersistImePx = {},
            onDismiss = { dismissed = true }
        )

        controller.onInsetsChanged(imeBottomPx = 920, navBarBottomPx = 120)
        // Keyboard begins hiding right as save completes
        controller.onInsetsChanged(imeBottomPx = 0, navBarBottomPx = 120)
        advanceTimeBy(100L)
        runCurrent()

        // Enter post-save Toast Pill confirmation phase
        controller.setAutoDismissEnabled(false)
        advanceTimeBy(500L)
        runCurrent()
        assertFalse("Disabled auto-dismiss must cancel pending IME dismiss timer", dismissed)

        // Subsequent inset callbacks while keyboard stays hidden must not dismiss
        controller.onInsetsChanged(imeBottomPx = 0, navBarBottomPx = 120)
        advanceTimeBy(500L)
        runCurrent()
        assertFalse("Disabled auto-dismiss must keep confirmation Toast Pill alive", dismissed)
    }

    @Test
    fun controller_reEnablingAutoDismissOnReopen_waitsForKeyboardBeforeRearmingDismiss() = runTest {
        var dismissed = false
        val controller = WidgetImePlacementController(
            scope = this,
            screenHeightPx = 2400,
            initialNavBarBottomPx = 120,
            thresholdPx = 12,
            initialCachedImePx = 900,
            onCacheImePx = {},
            onPersistImePx = {},
            onDismiss = { dismissed = true }
        )

        // First capture session saved -> confirmation phase disables auto-dismiss and hides IME
        controller.onInsetsChanged(imeBottomPx = 920, navBarBottomPx = 120)
        controller.setAutoDismissEnabled(false)
        controller.onInsetsChanged(imeBottomPx = 0, navBarBottomPx = 120)

        // User re-taps QuickAddWidget during confirmation -> re-enables auto-dismiss before IME rises
        controller.setAutoDismissEnabled(true)
        controller.onInsetsChanged(imeBottomPx = 0, navBarBottomPx = 120)
        advanceTimeBy(500L)
        runCurrent()
        assertFalse("Re-armed controller must wait for keyboard to appear before dismissing", dismissed)

        // Once keyboard rises and then closes, auto-dismiss triggers normally
        controller.onInsetsChanged(imeBottomPx = 920, navBarBottomPx = 120)
        controller.onInsetsChanged(imeBottomPx = 0, navBarBottomPx = 120)
        advanceTimeBy(WidgetImePlacement.IME_DISMISS_GRACE_MS)
        runCurrent()
        assertTrue("Re-armed controller must dismiss once keyboard opens and closes again", dismissed)
    }
}
