package com.example.hello.ui.quickaction

import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imeAnimationTarget
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.hello.HelloApplication
import com.example.hello.MainActivity
import com.example.hello.data.local.HelloDatabase
import com.example.hello.data.preferences.DataStoreUserPreferencesRepository
import com.example.hello.data.preferences.ThemeMode
import com.example.hello.data.preferences.ThemeStyle
import com.example.hello.data.preferences.helloDataStore
import com.example.hello.data.repository.ContactRepository
import com.example.hello.domain.model.RelationshipTerminology
import com.example.hello.platform.location.LocationService
import com.example.hello.platform.notification.FollowUpAlarmScheduler
import com.example.hello.platform.notification.FollowUpNotificationHelper
import com.example.hello.ui.components.HelloToastHost
import com.example.hello.ui.components.HelloToastMotionDefaults
import com.example.hello.ui.components.LocalReducedMotion
import com.example.hello.ui.components.TOAST_DURATION_INFORMATIONAL_MS
import com.example.hello.ui.components.TOAST_DURATION_UNDO_FOLLOWUP_MS
import com.example.hello.ui.components.ToastSemanticType
import com.example.hello.ui.components.showHelloToast
import com.example.hello.ui.haptics.LocalHelloHaptics
import com.example.hello.ui.haptics.SemanticHapticType
import com.example.hello.ui.haptics.rememberHelloHaptics
import com.example.hello.ui.navigation.ScrubbablePredictiveBackHandler
import com.example.hello.ui.navigation.predictiveSheetDismiss
import com.example.hello.ui.navigation.resolveSheetScrimAlpha
import com.example.hello.ui.quickaction.components.QuickCaptureComposerCard
import com.example.hello.ui.theme.HelloTheme

internal fun createWidgetContactProfileIntent(context: Context, contactId: String): Intent =
    Intent(context, MainActivity::class.java).apply {
        action = FollowUpNotificationHelper.ACTION_VIEW_CONTACT
        putExtra(FollowUpNotificationHelper.EXTRA_CONTACT_ID, contactId)
        putExtra(FollowUpNotificationHelper.EXTRA_CLEAR_BACK_STACK_TO_HOME, true)
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or
            Intent.FLAG_ACTIVITY_CLEAR_TOP or
            Intent.FLAG_ACTIVITY_SINGLE_TOP
    }

/**
 * Dedicated ultra-fast (<50ms cold start) Quick Add activity launched directly from home screen / Glance widget.
 * Uses pre-positioned IME placement + WindowInsets.imeAnimationTarget (ADR-0040) with
 * enableEdgeToEdge() + stateAlwaysVisible|adjustResize so the card sits immediately at the keyboard's
 * final resting height with zero per-frame relayout contention.
 */
@OptIn(ExperimentalLayoutApi::class)
class QuickCaptureActivity : ComponentActivity() {

    companion object {
        @Volatile
        private var cachedPortraitImePx: Int = 0

        @Volatile
        private var cachedLandscapeImePx: Int = 0

        private fun getCachedImePx(isLandscape: Boolean): Int =
            if (isLandscape) cachedLandscapeImePx else cachedPortraitImePx

        private fun setCachedImePx(isLandscape: Boolean, heightPx: Int) {
            if (isLandscape) {
                cachedLandscapeImePx = heightPx
            } else {
                cachedPortraitImePx = heightPx
            }
        }
    }

    private lateinit var viewModel: QuickActionViewModel
    private var reopenSignal by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val app = HelloApplication.from(applicationContext)
        val preferencesRepository = app?.userPreferencesRepository
            ?: DataStoreUserPreferencesRepository(applicationContext.helloDataStore)
        viewModel = ViewModelProvider(
            this,
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    val repo = app?.contactRepository ?: ContactRepository(
                        database = HelloDatabase.getInstance(applicationContext),
                        alarmScheduler = FollowUpAlarmScheduler(applicationContext)
                    )
                    val locationService = app?.locationService ?: LocationService(applicationContext)
                    return QuickActionViewModel(
                        repository = repo,
                        locationService = locationService,
                        captureFlowRepository = app?.captureFlowRepository,
                        preferencesRepository = preferencesRepository
                    ) as T
                }
            }
        )[QuickActionViewModel::class.java]
        if (savedInstanceState == null) {
            viewModel.onEvent(QuickActionUiEvent.OnSelectAddContact)
        }

        setContent {
            val userPreferences by preferencesRepository.userPreferencesFlow.collectAsStateWithLifecycle(initialValue = null)
            val isDark = when (userPreferences?.themeMode) {
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
                else -> isSystemInDarkTheme()
            }
            val dynamicColor = userPreferences?.dynamicColor ?: false
            val themeStyle = userPreferences?.themeStyle ?: ThemeStyle.MONOCHROME
            val isReducedMotion = userPreferences?.reduceAnimations == true

            val helloHaptics = rememberHelloHaptics(isEnabled = userPreferences?.hapticsEnabled ?: true)
            LaunchedEffect(userPreferences?.notificationHour, userPreferences?.notificationMinute) {
                val prefs = userPreferences ?: return@LaunchedEffect
                app?.contactRepository?.setDefaultNotificationTime(prefs.notificationHour, prefs.notificationMinute)
            }
            val density = LocalDensity.current
            val configuration = LocalConfiguration.current
            val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
            val screenHeightPx = resources.displayMetrics.heightPixels
            val navBarInsets = WindowInsets.navigationBars
            val initialNavBarBottomPx = navBarInsets.getBottom(density)
            val imeTargetInsets = WindowInsets.imeAnimationTarget
            val imeInsets = WindowInsets.ime
            val thresholdPx = with(density) { WidgetImePlacement.SETTLED_CORRECTION_THRESHOLD_DP.dp.roundToPx() }
            val controllerScope = rememberCoroutineScope()

            val savedPrefImeHeightPx = if (isLandscape) {
                userPreferences?.widgetImeHeightLandscapePx ?: 0
            } else {
                userPreferences?.widgetImeHeightPortraitPx ?: 0
            }

            val imeController = remember(isLandscape, screenHeightPx, thresholdPx) {
                WidgetImePlacementController(
                    scope = controllerScope,
                    screenHeightPx = screenHeightPx,
                    initialNavBarBottomPx = initialNavBarBottomPx,
                    thresholdPx = thresholdPx,
                    initialCachedImePx = if (savedPrefImeHeightPx > 0) savedPrefImeHeightPx else getCachedImePx(isLandscape),
                    onCacheImePx = { heightPx -> setCachedImePx(isLandscape, heightPx) },
                    onPersistImePx = { heightPx ->
                        preferencesRepository.setWidgetImeHeightPx(isLandscape = isLandscape, heightPx = heightPx)
                    },
                    onDismiss = { finishWithoutExitFlash() }
                )
            }
            val restingBottomPaddingPx by imeController.restingBottomPaddingPx.collectAsStateWithLifecycle()

            DisposableEffect(imeController) {
                onDispose { imeController.dispose() }
            }

            // Hydrate in-process cache & pre-positioned height when DataStore emits
            LaunchedEffect(savedPrefImeHeightPx, imeController) {
                imeController.onSavedPreferenceHeight(savedPrefImeHeightPx)
            }

            // Observe WindowInsets.imeAnimationTarget off the composition phase (zero per-frame relayout)
            LaunchedEffect(imeController) {
                val useAnimationTarget = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R
                snapshotFlow {
                    val imeBottom = if (useAnimationTarget) {
                        imeTargetInsets.getBottom(density)
                    } else {
                        imeInsets.getBottom(density)
                    }
                    imeBottom to navBarInsets.getBottom(density)
                }
                    .distinctUntilChanged()
                    .collect { (imeBottom, navBarBottom) ->
                        imeController.onInsetsChanged(imeBottomPx = imeBottom, navBarBottomPx = navBarBottom)
                    }
            }

            HelloTheme(darkTheme = isDark, dynamicColor = dynamicColor, themeStyle = themeStyle) {
                CompositionLocalProvider(
                    LocalHelloHaptics provides helloHaptics,
                    LocalReducedMotion provides isReducedMotion
                ) {
                    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
                    val keyboardController = LocalSoftwareKeyboardController.current
                    val inlineToastHostState = remember { SnackbarHostState() }
                    val inlineToastJob = remember { arrayOfNulls<Job>(1) }
                    val confirmationToastHostState = remember { SnackbarHostState() }
                    var confirmationMessage by remember { mutableStateOf<String?>(null) }
                    var confirmationTargetContactId by remember { mutableStateOf<String?>(null) }
                    val isShowingSaveConfirmation = confirmationMessage != null

                    var innerStepBackProgress by remember { mutableFloatStateOf(0f) }
                    var sheetDismissProgress by remember { mutableFloatStateOf(0f) }

                    val hasOpenSubOverlay = uiState.hasOpenSubOverlay

                    // Re-tapping QuickAddWidget during the post-save Toast Pill phase cancels exit and reopens cleanly
                    LaunchedEffect(reopenSignal) {
                        if (reopenSignal > 0) {
                            confirmationMessage = null
                            confirmationTargetContactId = null
                            confirmationToastHostState.currentSnackbarData?.dismiss()
                            imeController.setAutoDismissEnabled(true)
                        }
                    }

                    BackHandler(enabled = isShowingSaveConfirmation) {
                        confirmationMessage = null
                        confirmationTargetContactId = null
                        confirmationToastHostState.currentSnackbarData?.dismiss()
                        finishWithoutExitFlash()
                    }

                    ScrubbablePredictiveBackHandler(
                        enabled = !isShowingSaveConfirmation && hasOpenSubOverlay,
                        isReducedMotion = isReducedMotion,
                        onProgressChanged = { innerStepBackProgress = it },
                        finishOnCommit = false,
                        onCommit = {
                            viewModel.onEvent(QuickActionUiEvent.OnDismissTopOverlay)
                        }
                    )

                    ScrubbablePredictiveBackHandler(
                        enabled = !isShowingSaveConfirmation && !hasOpenSubOverlay,
                        isReducedMotion = isReducedMotion,
                        onProgressChanged = { sheetDismissProgress = it },
                        finishOnCommit = true,
                        baseFinishDurationMs = 140,
                        onCommit = {
                            finishWithoutExitFlash()
                        }
                    )

                    // Inline validation & GPS notices while Capture Flow composer is open
                    // Launched on controllerScope so consuming userMessage does not cancel the active toast
                    LaunchedEffect(uiState.isOpen, uiState.userMessage) {
                        val msg = uiState.userMessage
                        if (uiState.isOpen && !msg.isNullOrBlank()) {
                            viewModel.onEvent(QuickActionUiEvent.OnDismissUserMessage)
                            inlineToastJob[0]?.cancel()
                            inlineToastJob[0] = controllerScope.launch {
                                inlineToastHostState.showHelloToast(
                                    message = msg,
                                    durationMs = TOAST_DURATION_INFORMATIONAL_MS
                                )
                            }
                        }
                    }

                    // Handle close transition: play bottom Toast Pill on save, or finish immediately on cancel
                    LaunchedEffect(uiState.isOpen, uiState.userMessage) {
                        when (val outcome = WidgetImePlacement.resolveCloseOutcome(uiState.isOpen, uiState.userMessage)) {
                            is WidgetImePlacement.CloseOutcome.ShowConfirmation -> {
                                viewModel.onEvent(QuickActionUiEvent.OnDismissUserMessage)
                                inlineToastJob[0]?.cancel()
                                inlineToastHostState.currentSnackbarData?.dismiss()
                                imeController.setAutoDismissEnabled(false)
                                keyboardController?.hide()
                                helloHaptics.perform(SemanticHapticType.SUCCESS_CONFIRMATION)
                                confirmationTargetContactId = uiState.lastUndoRecord?.singleTargetContactId()
                                confirmationMessage = outcome.message
                            }
                            WidgetImePlacement.CloseOutcome.FinishImmediately -> {
                                if (confirmationMessage == null) {
                                    finishWithoutExitFlash()
                                }
                            }
                            null -> Unit
                        }
                    }

                    // Show unified post-save Toast Pill (Hello Mark Motion + Undo + 5s countdown), then finish
                    LaunchedEffect(confirmationMessage) {
                        val message = confirmationMessage ?: return@LaunchedEffect
                        val canUndo = uiState.lastUndoRecord != null
                        val result = confirmationToastHostState.showHelloToast(
                            message = message,
                            actionLabel = if (canUndo) "Undo" else null,
                            durationMs = WidgetImePlacement.SAVE_CONFIRMATION_TOAST_DURATION_MS,
                            targetContactId = confirmationTargetContactId
                        )
                        if (result == SnackbarResult.ActionPerformed) {
                            helloHaptics.perform(SemanticHapticType.MODE_TOGGLE)
                            val undoneMessage = viewModel.undoLastCapture()
                            if (undoneMessage != null) {
                                confirmationToastHostState.showHelloToast(
                                    message = undoneMessage,
                                    durationMs = TOAST_DURATION_UNDO_FOLLOWUP_MS,
                                    semanticType = ToastSemanticType.SUCCESS
                                )
                            }
                        }
                        val exitDelayMs = if (isReducedMotion) {
                            HelloToastMotionDefaults.REDUCED_MOTION_FADE_MS.toLong()
                        } else {
                            HelloToastMotionDefaults.EXIT_DURATION_MS.toLong()
                        }
                        delay(exitDelayMs)
                        if (confirmationMessage == message) {
                            finishWithoutExitFlash()
                        }
                    }

                    // In-App Location Explainer Dialog & Runtime Permission Launcher if triggered
                    ForegroundLocationPermissionHandler(
                        showExplainer = uiState.showLocationExplainer,
                        onPermissionResult = { granted ->
                            viewModel.onEvent(QuickActionUiEvent.OnLocationPermissionResult(granted = granted))
                        },
                        onDismissExplainer = {
                            viewModel.onEvent(QuickActionUiEvent.OnDismissLocationExplainer)
                        }
                    )

                    Box(modifier = Modifier.fillMaxSize()) {
                        // Translucent scrim backdrop (transparent during post-save Toast Pill; tap exits immediately)
                        val scrimAlpha = if (isShowingSaveConfirmation) {
                            0f
                        } else {
                            resolveSheetScrimAlpha(sheetDismissProgress, maxAlpha = 0.36f)
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = scrimAlpha))
                                .clickable(
                                    indication = null,
                                    interactionSource = remember { MutableInteractionSource() }
                                ) {
                                    if (isShowingSaveConfirmation) {
                                        confirmationMessage = null
                                        confirmationTargetContactId = null
                                        confirmationToastHostState.currentSnackbarData?.dismiss()
                                        finishWithoutExitFlash()
                                    } else if (uiState.hasOpenSubOverlay) {
                                        viewModel.onEvent(QuickActionUiEvent.OnDismissTopOverlay)
                                    } else {
                                        finishWithoutExitFlash()
                                    }
                                }
                        )

                        // Single floating Quick Capture card pre-positioned at learned IME height (ADR-0040)
                        if (!isShowingSaveConfirmation && uiState.isOpen) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .predictiveSheetDismiss { sheetDismissProgress }
                                    .padding(bottom = with(density) { restingBottomPaddingPx.toDp() })
                            ) {
                                QuickCaptureComposerCard(
                                    uiState = uiState,
                                    preferredTerminology = userPreferences?.preferredTerminology ?: RelationshipTerminology.DEFAULT,
                                    onEvent = { event ->
                                        when (event) {
                                            is QuickActionUiEvent.OnDismiss -> {
                                                finishWithoutExitFlash()
                                            }
                                            else -> {
                                                viewModel.onEvent(event)
                                            }
                                        }
                                    }
                                )
                            }
                        }

                        // Inline validation & GPS notices anchored below status bar while composer is open
                        HelloToastHost(
                            hostState = inlineToastHostState,
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .statusBarsPadding()
                                .padding(top = 12.dp)
                        )

                        // Post-save Toast Pill with Hello Mark Motion anchored above navigation bar
                        HelloToastHost(
                            hostState = confirmationToastHostState,
                            onToastBodyClick = { contactId ->
                                confirmationMessage = null
                                confirmationTargetContactId = null
                                startActivity(createWidgetContactProfileIntent(this@QuickCaptureActivity, contactId))
                                finishWithoutExitFlash()
                            },
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .navigationBarsPadding()
                                .padding(bottom = 16.dp)
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        reopenSignal++
        if (::viewModel.isInitialized) {
            viewModel.onEvent(QuickActionUiEvent.OnSelectAddContact)
        }
    }

    private fun finishWithoutExitFlash() {
        finishAndRemoveTask()
        if (Build.VERSION.SDK_INT >= 34) {
            overrideActivityTransition(OVERRIDE_TRANSITION_CLOSE, 0, 0)
        } else {
            @Suppress("DEPRECATION")
            overridePendingTransition(0, 0)
        }
    }
}
