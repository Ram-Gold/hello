package com.example.hello.ui.quickaction

import com.example.hello.ui.components.TOAST_DURATION_SAVE_UNDO_MS
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Pure placement & lifecycle calculations for QuickCaptureActivity (widget entry only, ADR-0040).
 * Pre-positions the floating Capture Flow card at the learned per-orientation IME height on frame 0
 * so the keyboard opens without per-frame Compose relayout contention.
 */
object WidgetImePlacement {
    const val DEFAULT_IME_HEIGHT_FRACTION: Float = 0.40f
    const val MAX_IME_HEIGHT_FRACTION: Float = 0.65f
    const val SETTLED_CORRECTION_THRESHOLD_DP: Int = 4
    const val IME_DISMISS_GRACE_MS: Long = 150L
    const val SAVE_CONFIRMATION_TOAST_DURATION_MS: Long = TOAST_DURATION_SAVE_UNDO_MS

    sealed interface CloseOutcome {
        data class ShowConfirmation(val message: String) : CloseOutcome
        data object FinishImmediately : CloseOutcome
    }

    fun resolveCloseOutcome(
        isOpen: Boolean,
        userMessage: String?
    ): CloseOutcome? {
        if (isOpen) return null
        val trimmed = userMessage?.trim().orEmpty()
        return if (trimmed.isNotEmpty()) {
            CloseOutcome.ShowConfirmation(trimmed)
        } else {
            CloseOutcome.FinishImmediately
        }
    }

    fun resolveInitialBottomPaddingPx(
        savedImeHeightPx: Int,
        screenHeightPx: Int,
        navBarBottomPx: Int
    ): Int {
        val safeNav = navBarBottomPx.coerceAtLeast(0)
        val safeScreen = screenHeightPx.coerceAtLeast(safeNav)
        val fallback = (safeScreen * DEFAULT_IME_HEIGHT_FRACTION).roundToInt().coerceAtLeast(safeNav)
        val maxAllowed = (safeScreen * MAX_IME_HEIGHT_FRACTION).roundToInt().coerceAtLeast(safeNav)
        return if (savedImeHeightPx > safeNav) {
            savedImeHeightPx.coerceIn(safeNav, maxAllowed)
        } else {
            fallback.coerceIn(safeNav, maxAllowed)
        }
    }

    fun resolveTargetBottomPaddingPx(
        currentBottomPx: Int,
        imeAnimationTargetBottomPx: Int,
        navBarBottomPx: Int
    ): Int {
        val safeNav = navBarBottomPx.coerceAtLeast(0)
        return if (imeAnimationTargetBottomPx > safeNav) {
            imeAnimationTargetBottomPx
        } else {
            currentBottomPx.coerceAtLeast(safeNav)
        }
    }

    fun shouldApplySettledCorrection(
        currentBottomPx: Int,
        settledImeBottomPx: Int,
        thresholdPx: Int
    ): Boolean {
        if (settledImeBottomPx <= 0) return false
        return abs(settledImeBottomPx - currentBottomPx) > thresholdPx.coerceAtLeast(0)
    }

    fun shouldDismissOnImeChange(
        hasSeenImeVisible: Boolean,
        isImeVisibleNow: Boolean
    ): Boolean = hasSeenImeVisible && !isImeVisibleNow
}

/**
 * Stateful widget IME placement & lifecycle controller (widget entry only, ADR-0040).
 * Owns pre-positioned bottom padding, cold-start DataStore hydration, orientation-scoped
 * caching, nav-bar inset updates (without resetting IME observation state), and the
 * transient IME-drop dismiss grace timer.
 */
class WidgetImePlacementController(
    private val scope: CoroutineScope,
    private val screenHeightPx: Int,
    initialNavBarBottomPx: Int,
    private val thresholdPx: Int,
    initialCachedImePx: Int,
    private val onCacheImePx: (heightPx: Int) -> Unit,
    private val onPersistImePx: suspend (heightPx: Int) -> Unit,
    private val onDismiss: () -> Unit,
    private val dismissGraceMs: Long = WidgetImePlacement.IME_DISMISS_GRACE_MS
) {
    private var currentNavBarBottomPx: Int = initialNavBarBottomPx.coerceAtLeast(0)
    private var cachedImePx: Int = initialCachedImePx.coerceAtLeast(0)
    private var hasSeenImeVisible: Boolean = false
    private var autoDismissEnabled: Boolean = true
    private var dismissJob: Job? = null

    private val _restingBottomPaddingPx = MutableStateFlow(
        WidgetImePlacement.resolveInitialBottomPaddingPx(
            savedImeHeightPx = cachedImePx,
            screenHeightPx = screenHeightPx,
            navBarBottomPx = currentNavBarBottomPx
        )
    )
    val restingBottomPaddingPx: StateFlow<Int> = _restingBottomPaddingPx.asStateFlow()

    /**
     * Suspends or re-arms IME-drop auto-dismissal (e.g. disabled while showing a post-save
     * Toast Pill after hiding the keyboard, and re-enabled if the widget is reopened via onNewIntent).
     */
    fun setAutoDismissEnabled(enabled: Boolean) {
        autoDismissEnabled = enabled
        if (!enabled) {
            dismissJob?.cancel()
            dismissJob = null
        } else {
            hasSeenImeVisible = false
        }
    }

    fun onSavedPreferenceHeight(savedPrefImeHeightPx: Int) {
        if (savedPrefImeHeightPx <= 0) return
        cachedImePx = savedPrefImeHeightPx
        onCacheImePx(savedPrefImeHeightPx)
        if (!hasSeenImeVisible) {
            _restingBottomPaddingPx.value = WidgetImePlacement.resolveInitialBottomPaddingPx(
                savedImeHeightPx = savedPrefImeHeightPx,
                screenHeightPx = screenHeightPx,
                navBarBottomPx = currentNavBarBottomPx
            )
        }
    }

    fun onInsetsChanged(imeBottomPx: Int, navBarBottomPx: Int) {
        val safeNav = navBarBottomPx.coerceAtLeast(0)
        currentNavBarBottomPx = safeNav
        if (imeBottomPx > safeNav) {
            dismissJob?.cancel()
            dismissJob = null
            hasSeenImeVisible = true
            val currentBottom = _restingBottomPaddingPx.value
            val nextBottom = WidgetImePlacement.resolveTargetBottomPaddingPx(
                currentBottomPx = currentBottom,
                imeAnimationTargetBottomPx = imeBottomPx,
                navBarBottomPx = safeNav
            )
            if (nextBottom > currentBottom ||
                WidgetImePlacement.shouldApplySettledCorrection(currentBottom, nextBottom, thresholdPx)
            ) {
                _restingBottomPaddingPx.value = nextBottom
            }
            if (WidgetImePlacement.shouldApplySettledCorrection(cachedImePx, nextBottom, thresholdPx)) {
                cachedImePx = nextBottom
                onCacheImePx(nextBottom)
                scope.launch {
                    onPersistImePx(nextBottom)
                }
            }
        } else if (autoDismissEnabled && WidgetImePlacement.shouldDismissOnImeChange(hasSeenImeVisible, isImeVisibleNow = false)) {
            if (dismissJob == null) {
                dismissJob = scope.launch {
                    delay(dismissGraceMs)
                    onDismiss()
                }
            }
        }
    }

    fun dispose() {
        dismissJob?.cancel()
        dismissJob = null
    }
}
