package com.example.hello.ui.onboarding

import android.content.res.Configuration
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.SeekableTransitionState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.rememberTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.hello.R
import com.example.hello.data.preferences.ThemeMode
import com.example.hello.data.preferences.WeekStartDay
import com.example.hello.domain.model.RelationshipTerminology
import com.example.hello.ui.components.AnimatedHelloHorizontalLogo
import com.example.hello.ui.components.EmptyStateIllustration
import com.example.hello.ui.components.HelloIcons
import com.example.hello.ui.components.LocalReducedMotion
import com.example.hello.ui.components.TagPillDefaults
import com.example.hello.ui.components.tactilePressScale
import com.example.hello.ui.haptics.LocalHelloHaptics
import com.example.hello.ui.haptics.SemanticHapticType
import com.example.hello.ui.home.components.HomeGreetingFormatter
import com.example.hello.ui.navigation.normalizePredictiveBackProgress
import com.example.hello.ui.quickaction.ForegroundLocationPermissionHandler
import com.example.hello.ui.quickaction.QuickActionMode
import com.example.hello.ui.quickaction.QuickActionUiEvent
import com.example.hello.ui.quickaction.QuickActionUiState
import com.example.hello.ui.quickaction.QuickCaptureUndoRecord
import com.example.hello.ui.quickaction.components.QuickCaptureComposerCard
import com.example.hello.ui.theme.AmbientHeaderPhase
import com.example.hello.ui.theme.AmbientHeaderWashTokens
import com.example.hello.ui.theme.HelloTheme
import com.example.hello.ui.theme.LocalIsDarkTheme
import com.example.hello.ui.theme.MonochromeDarkColorScheme
import com.example.hello.ui.theme.MonochromeLightColorScheme
import com.example.hello.ui.theme.MotionTokens
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

private val KeepsakeTagShape = RoundedCornerShape(24.dp)
private val SwatchCardShape = RoundedCornerShape(22.dp)
private val WeekStripShape = RoundedCornerShape(20.dp)

/**
 * Emil Kowalski GPU-only staggered entrance modifier (opacity + translationY + optional >= 0.94 scale).
 * Never animates from scale(0), never blocks interaction while playing, and falls back to a gentle
 * opacity-only fade under [LocalReducedMotion].
 */
private fun Modifier.onboardingEntrance(
    delayMillis: Int = 0,
    durationMillis: Int = 240,
    offsetY: Dp = 10.dp,
    initialScale: Float = 1f,
    useSpring: Boolean = false
): Modifier = composed {
    val isReducedMotion = LocalReducedMotion.current
    val density = LocalDensity.current
    val progress = remember { Animatable(0f) }

    LaunchedEffect(isReducedMotion) {
        if (isReducedMotion) {
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 120, easing = MotionTokens.StrongEaseOut)
            )
        } else {
            if (delayMillis > 0) delay(delayMillis.toLong())
            if (useSpring) {
                progress.animateTo(
                    targetValue = 1f,
                    animationSpec = MotionTokens.dockInteractiveSpring()
                )
            } else {
                progress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(
                        durationMillis = durationMillis,
                        easing = MotionTokens.StrongEaseOut
                    )
                )
            }
        }
    }

    val offsetPx = with(density) { offsetY.toPx() }
    graphicsLayer {
        val p = progress.value.coerceIn(0f, 1.08f)
        alpha = progress.value.coerceIn(0f, 1f)
        if (!isReducedMotion) {
            translationY = offsetPx * (1f - p)
            if (initialScale != 1f) {
                val s = initialScale + (1f - initialScale) * p
                scaleX = s
                scaleY = s
            }
        }
    }
}

@Composable
fun OnboardingScreen(
    uiState: OnboardingUiState,
    onEvent: (OnboardingUiEvent) -> Unit,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier,
    quickActionUiState: QuickActionUiState? = null,
    onQuickActionEvent: ((QuickActionUiEvent) -> Unit)? = null
) {
    val isReducedMotion = LocalReducedMotion.current
    val haptics = LocalHelloHaptics.current
    val scope = rememberCoroutineScope()
    val stepTransitionState = remember { SeekableTransitionState(uiState.currentStep) }

    val resolvedQuickActionState = quickActionUiState ?: remember {
        QuickActionUiState(
            isOpen = true,
            currentMode = QuickActionMode.FLOW_A_ADD_CONTACT
        )
    }
    val resolvedQuickActionEvent: (QuickActionUiEvent) -> Unit = onQuickActionEvent ?: {}

    // Initialize Quick Add in Add Contact mode when entering Step 6 (index 5)
    LaunchedEffect(uiState.currentStep) {
        if (uiState.isLastStep && onQuickActionEvent != null) {
            onQuickActionEvent(QuickActionUiEvent.OnSelectAddContact)
        }
    }

    // Complete onboarding automatically as soon as the user saves their first person
    LaunchedEffect(resolvedQuickActionState.lastUndoRecord) {
        if (uiState.isLastStep && resolvedQuickActionState.lastUndoRecord is QuickCaptureUndoRecord.AddedContact) {
            onEvent(OnboardingUiEvent.OnFinishOnboarding(onFinished = onFinish))
        }
    }

    LaunchedEffect(uiState.currentStep, isReducedMotion) {
        if (stepTransitionState.currentState != uiState.currentStep) {
            if (isReducedMotion) {
                stepTransitionState.snapTo(uiState.currentStep)
            } else {
                stepTransitionState.animateTo(
                    targetState = uiState.currentStep,
                    animationSpec = tween(durationMillis = 240, easing = MotionTokens.StrongEaseOut)
                )
            }
        }
    }

    val stepTransition = rememberTransition(stepTransitionState, label = "OnboardingStepTransition")

    // On Step 6, dismiss open Quick Add sub-overlays first before stepping back
    val hasQuickAddSubOverlay = uiState.isLastStep && resolvedQuickActionState.hasOpenSubOverlay
    PredictiveBackHandler(enabled = hasQuickAddSubOverlay) { progressFlow ->
        progressFlow.collect {}
        resolvedQuickActionEvent(QuickActionUiEvent.OnDismissTopOverlay)
    }

    PredictiveBackHandler(enabled = uiState.currentStep > 0 && !hasQuickAddSubOverlay) { progressFlow ->
        val prevStep = (uiState.currentStep - 1).coerceAtLeast(0)
        try {
            progressFlow.collect { backEvent ->
                val p = normalizePredictiveBackProgress(backEvent.progress, isReducedMotion)
                if (p > 0f) {
                    stepTransitionState.seekTo(fraction = p, targetState = prevStep)
                }
            }
            onEvent(OnboardingUiEvent.OnPreviousStep)
        } catch (e: CancellationException) {
            scope.launch {
                if (isReducedMotion) {
                    stepTransitionState.snapTo(uiState.currentStep)
                } else {
                    stepTransitionState.animateTo(
                        targetState = uiState.currentStep,
                        animationSpec = tween(durationMillis = 200, easing = MotionTokens.StrongEaseOut)
                    )
                }
            }
            throw e
        }
    }

    if (uiState.isLastStep) {
        ForegroundLocationPermissionHandler(
            showExplainer = resolvedQuickActionState.showLocationExplainer,
            onPermissionResult = { granted ->
                resolvedQuickActionEvent(QuickActionUiEvent.OnLocationPermissionResult(granted = granted))
            },
            onDismissExplainer = {
                resolvedQuickActionEvent(QuickActionUiEvent.OnDismissLocationExplainer)
            }
        )
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .imePadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                OnboardingProgressDots(
                    currentStep = uiState.currentStep,
                    totalSteps = uiState.totalSteps,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 18.dp, bottom = 8.dp)
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    stepTransition.AnimatedContent(
                        transitionSpec = {
                            if (isReducedMotion) {
                                fadeIn(tween(120)) togetherWith fadeOut(tween(100))
                            } else if (targetState > initialState) {
                                // Directional spatial continuity + gentle >= 0.96 scale, asymmetric fast exit
                                slideInHorizontally(
                                    animationSpec = tween(240, easing = MotionTokens.StrongEaseOut),
                                    initialOffsetX = { it / 5 }
                                ) + scaleIn(
                                    animationSpec = tween(240, easing = MotionTokens.StrongEaseOut),
                                    initialScale = 0.96f
                                ) + fadeIn(tween(210, easing = MotionTokens.StrongEaseOut)) togetherWith
                                    slideOutHorizontally(
                                        animationSpec = tween(150, easing = MotionTokens.StrongEaseOut),
                                        targetOffsetX = { -it / 5 }
                                    ) + scaleOut(
                                        animationSpec = tween(150, easing = MotionTokens.StrongEaseOut),
                                        targetScale = 0.97f
                                    ) + fadeOut(tween(130, easing = MotionTokens.StrongEaseOut))
                            } else {
                                slideInHorizontally(
                                    animationSpec = tween(240, easing = MotionTokens.StrongEaseOut),
                                    initialOffsetX = { -it / 5 }
                                ) + scaleIn(
                                    animationSpec = tween(240, easing = MotionTokens.StrongEaseOut),
                                    initialScale = 0.96f
                                ) + fadeIn(tween(210, easing = MotionTokens.StrongEaseOut)) togetherWith
                                    slideOutHorizontally(
                                        animationSpec = tween(150, easing = MotionTokens.StrongEaseOut),
                                        targetOffsetX = { it / 5 }
                                    ) + scaleOut(
                                        animationSpec = tween(150, easing = MotionTokens.StrongEaseOut),
                                        targetScale = 0.97f
                                    ) + fadeOut(tween(130, easing = MotionTokens.StrongEaseOut))
                            }
                        }
                    ) { step ->
                        when (step) {
                            0 -> KeepsakeWelcomeStep(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 24.dp)
                            )

                            1 -> KeepsakeNameStep(
                                userNameInput = uiState.userNameInput,
                                onNameChange = { onEvent(OnboardingUiEvent.OnUserNameChange(it)) },
                                onNext = {
                                    haptics.perform(SemanticHapticType.MODE_TOGGLE)
                                    onEvent(OnboardingUiEvent.OnNextStep)
                                },
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 24.dp)
                            )

                            2 -> KeepsakeAppearanceStep(
                                selectedMode = uiState.selectedThemeMode,
                                onSelectMode = {
                                    haptics.perform(SemanticHapticType.MODE_TOGGLE)
                                    onEvent(OnboardingUiEvent.OnSelectThemeMode(it))
                                },
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 24.dp)
                            )

                            3 -> KeepsakeWeekStartStep(
                                selectedWeekStart = uiState.selectedFirstDayOfWeek,
                                onSelectWeekStart = {
                                    haptics.perform(SemanticHapticType.MODE_TOGGLE)
                                    onEvent(OnboardingUiEvent.OnSelectFirstDayOfWeek(it))
                                },
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 24.dp)
                            )

                            4 -> KeepsakeTabNameStep(
                                selected = uiState.selectedTerminology,
                                onSelect = {
                                    haptics.perform(SemanticHapticType.MODE_TOGGLE)
                                    onEvent(OnboardingUiEvent.OnSelectTerminology(it))
                                },
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 24.dp)
                            )

                            else -> KeepsakeFirstPersonStep(
                                terminology = uiState.selectedTerminology,
                                quickActionUiState = resolvedQuickActionState,
                                onQuickActionEvent = resolvedQuickActionEvent,
                                onSkip = {
                                    onEvent(OnboardingUiEvent.OnFinishOnboarding(onFinished = onFinish))
                                },
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }

                AnimatedVisibility(
                    visible = !uiState.isLastStep,
                    enter = if (isReducedMotion) {
                        fadeIn(tween(120))
                    } else {
                        fadeIn(tween(180, easing = MotionTokens.StrongEaseOut)) +
                            slideInVertically(
                                animationSpec = tween(200, easing = MotionTokens.StrongEaseOut),
                                initialOffsetY = { it / 3 }
                            )
                    },
                    exit = if (isReducedMotion) {
                        fadeOut(tween(100))
                    } else {
                        fadeOut(tween(120, easing = MotionTokens.StrongEaseOut)) +
                            slideOutVertically(
                                animationSpec = tween(140, easing = MotionTokens.StrongEaseOut),
                                targetOffsetY = { it / 3 }
                            )
                    }
                ) {
                    OnboardingNavBar(
                        showBack = uiState.currentStep > 0,
                        onPrevious = {
                            haptics.perform(SemanticHapticType.MODE_TOGGLE)
                            onEvent(OnboardingUiEvent.OnPreviousStep)
                        },
                        onNext = {
                            haptics.perform(SemanticHapticType.MODE_TOGGLE)
                            onEvent(OnboardingUiEvent.OnNextStep)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun OnboardingProgressDots(
    currentStep: Int,
    totalSteps: Int,
    modifier: Modifier = Modifier
) {
    val isReducedMotion = LocalReducedMotion.current
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(totalSteps) { index ->
            val isCurrent = index == currentStep
            val isVisited = index <= currentStep
            val width by animateDpAsState(
                targetValue = if (isCurrent) 22.dp else 6.dp,
                animationSpec = if (isReducedMotion) {
                    snap()
                } else {
                    tween(durationMillis = 220, easing = MotionTokens.StrongEaseInOut)
                },
                label = "onboardingDotWidth"
            )
            val color by animateColorAsState(
                targetValue = if (isVisited) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHighest
                },
                animationSpec = if (isReducedMotion) {
                    snap()
                } else {
                    tween(durationMillis = 180, easing = MotionTokens.StrongEaseOut)
                },
                label = "onboardingDotColor"
            )
            Box(
                modifier = Modifier
                    .width(width)
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(color)
            )
        }
    }
}

/**
 * Uniform RAM-77 onboarding navigation controls with Emil Kowalski press & entrance polish:
 * - Back: circular 48dp icon-only Feather arrow (scales smoothly from 0.92f on Step 1+)
 * - Continue: consistent "Continue" + Feather right arrow pill with subtle 2.dp arrow nudge on press
 */
@Composable
private fun OnboardingNavBar(
    showBack: Boolean,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isReducedMotion = LocalReducedMotion.current
    val backInteraction = remember { MutableInteractionSource() }
    val nextInteraction = remember { MutableInteractionSource() }
    val isNextPressed by nextInteraction.collectIsPressedAsState()
    val density = LocalDensity.current

    val arrowNudgePx by animateFloatAsState(
        targetValue = if (isNextPressed && !isReducedMotion) with(density) { 2.5.dp.toPx() } else 0f,
        animationSpec = if (isReducedMotion) {
            snap()
        } else {
            tween(durationMillis = 140, easing = MotionTokens.StrongEaseOut)
        },
        label = "continueArrowNudge"
    )

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.size(48.dp),
            contentAlignment = Alignment.Center
        ) {
            androidx.compose.animation.AnimatedVisibility(
                visible = showBack,
                enter = if (isReducedMotion) {
                    fadeIn(tween(120))
                } else {
                    scaleIn(
                        animationSpec = tween(200, easing = MotionTokens.StrongEaseOut),
                        initialScale = 0.92f
                    ) + fadeIn(tween(180, easing = MotionTokens.StrongEaseOut))
                },
                exit = if (isReducedMotion) {
                    fadeOut(tween(100))
                } else {
                    scaleOut(
                        animationSpec = tween(130, easing = MotionTokens.StrongEaseOut),
                        targetScale = 0.92f
                    ) + fadeOut(tween(110, easing = MotionTokens.StrongEaseOut))
                }
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .tactilePressScale(backInteraction, pressedScale = 0.96f)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainer)
                        .clickable(
                            interactionSource = backInteraction,
                            indication = null,
                            onClick = onPrevious
                        )
                        .semantics {
                            role = Role.Button
                            contentDescription = "Back"
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = HelloIcons.ArrowLeft,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .height(48.dp)
                .tactilePressScale(nextInteraction, pressedScale = 0.97f)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary)
                .clickable(
                    interactionSource = nextInteraction,
                    indication = null,
                    onClick = onNext
                )
                .padding(horizontal = 24.dp)
                .semantics { role = Role.Button },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Continue",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onPrimary
            )
            Icon(
                imageVector = HelloIcons.ArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier
                    .size(20.dp)
                    .graphicsLayer { translationX = arrowNudgePx }
            )
        }
    }
}

/**
 * Shared tactile Keepsake Name-Tag sticker frame used across Step 1 (Welcome) and Step 2 (Your Name).
 */
@Composable
private fun KeepsakeNameTagCard(
    headerLabel: String? = null,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Surface(
        shape = KeepsakeTagShape,
        color = MaterialTheme.colorScheme.background,
        shadowElevation = 6.dp,
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 312.dp)
            .border(
                width = 2.dp,
                color = MaterialTheme.colorScheme.onSurface,
                shape = KeepsakeTagShape
            )
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.primary)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .width(38.dp)
                        .height(6.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.background.copy(alpha = 0.9f))
                )
                if (headerLabel != null) {
                    Text(
                        text = headerLabel.uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            letterSpacing = 1.4.sp
                        ),
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.82f)
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 28.dp),
                contentAlignment = Alignment.Center
            ) {
                content()
            }
        }
    }
}

/**
 * Step 1 (Welcome): Tactile Keepsake Name-Tag sticker lands on a calm spring
 * while `AnimatedHelloHorizontalLogo` writes "Hello" inside it (ADR-0041 + RAM-77).
 */
@Composable
private fun KeepsakeWelcomeStep(modifier: Modifier = Modifier) {
    val stickerInteraction = remember { MutableInteractionSource() }

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        KeepsakeNameTagCard(
            headerLabel = null,
            modifier = Modifier
                .onboardingEntrance(
                    delayMillis = 0,
                    offsetY = 14.dp,
                    initialScale = 0.94f,
                    useSpring = true
                )
                .tactilePressScale(stickerInteraction, pressedScale = 0.97f)
                .clickable(
                    interactionSource = stickerInteraction,
                    indication = null,
                    onClick = {}
                )
        ) {
            AnimatedHelloHorizontalLogo(width = 192.dp)
        }
    }
}

/**
 * Step 2 (What should we call you?):
 * Staggered 55ms entrance for Home greeting preview + Keepsake Name-Tag input.
 * Typing updates instantaneously (zero animation delay on keyboard input).
 */
@Composable
private fun KeepsakeNameStep(
    userNameInput: String,
    onNameChange: (String) -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()
    val isReducedMotion = LocalReducedMotion.current
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    val previewHour = remember { HomeGreetingFormatter.currentLocalHour() }
    val previewPhase = remember(previewHour) { AmbientHeaderPhase.fromHour(previewHour) }
    val stackedGreeting = HomeGreetingFormatter.resolveStackedGreeting(
        hour = previewHour,
        userName = userNameInput
    )
    val hasTypedName = stackedGreeting.nameLine != null
    val isDarkTheme = LocalIsDarkTheme.current
    val washPalette = remember(previewPhase, isDarkTheme) {
        AmbientHeaderWashTokens.forPhaseAndTheme(previewPhase, isDarkTheme)
    }

    LaunchedEffect(Unit) {
        withFrameNanos { }
        try {
            focusRequester.requestFocus()
            keyboardController?.show()
        } catch (_: Exception) {
        }
    }

    Column(
        modifier = modifier
            .verticalScroll(scrollState)
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        // Beat 1 (0ms): Live Home Greeting Preview Card (authentic ADR-0042 Ambient Header Wash)
        val previewShape = RoundedCornerShape(22.dp)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .onboardingEntrance(delayMillis = 0, durationMillis = 220, offsetY = 8.dp)
                .clip(previewShape)
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                .drawBehind {
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(washPalette.baseTopTint, Color.Transparent),
                            startY = 0f,
                            endY = size.height
                        )
                    )
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(washPalette.primaryBloom, Color.Transparent),
                            center = Offset(size.width * 0.14f, 0f),
                            radius = size.width * 0.9f
                        )
                    )
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(washPalette.secondaryBloom, Color.Transparent),
                            center = Offset(size.width * 0.88f, size.height * 0.12f),
                            radius = size.width * 0.78f
                        )
                    )
                }
                .padding(horizontal = 20.dp, vertical = 18.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Home",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                // Crossfade only the empty <-> stacked layout transition; typed characters stay instant
                AnimatedContent(
                    targetState = hasTypedName,
                    transitionSpec = {
                        if (isReducedMotion) {
                            fadeIn(tween(100)) togetherWith fadeOut(tween(80))
                        } else {
                            fadeIn(tween(180, easing = MotionTokens.StrongEaseOut)) togetherWith
                                fadeOut(tween(110, easing = MotionTokens.StrongEaseOut))
                        }
                    },
                    label = "greetingStackedMode"
                ) { stacked ->
                    if (stacked) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = stackedGreeting.greetingLine,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Medium
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = stackedGreeting.nameLine.orEmpty(),
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    } else {
                        Text(
                            text = stackedGreeting.greetingLine,
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        // Beat 2 (55ms): Keepsake Name-Tag receiving the user's name live
        KeepsakeNameTagCard(
            headerLabel = "Hello, my name is",
            modifier = Modifier.onboardingEntrance(
                delayMillis = 55,
                durationMillis = 240,
                offsetY = 10.dp,
                initialScale = 0.96f
            )
        ) {
            BasicTextField(
                value = userNameInput,
                onValueChange = onNameChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.headlineSmall.copy(
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Next
                ),
                keyboardActions = KeyboardActions(
                    onNext = { onNext() },
                    onDone = { onNext() }
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester),
                decorationBox = { innerTextField ->
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        if (userNameInput.isEmpty()) {
                            Text(
                                text = "Your name...",
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontSize = 26.sp,
                                    fontWeight = FontWeight.Medium,
                                    textAlign = TextAlign.Center
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                            )
                        }
                        innerTextField()
                    }
                }
            )
        }
    }
}

/**
 * Step 3 (Appearance):
 * Staggered 50ms entrance for heading, Light & Dark paper swatches, and "Match device" pill.
 * Each swatch acknowledges selection with a subtle GPU-only spring lift and sky sketch float.
 */
@Composable
private fun KeepsakeAppearanceStep(
    selectedMode: ThemeMode,
    onSelectMode: (ThemeMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()

    Column(
        modifier = modifier
            .verticalScroll(scrollState)
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(22.dp, Alignment.CenterVertically)
    ) {
        Spacer(modifier = Modifier.weight(1f, fill = false))

        Column(
            modifier = Modifier.onboardingEntrance(delayMillis = 0, durationMillis = 220, offsetY = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "Pick your paper",
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Text(
                text = "Light paper by day, quiet ink by night.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            PaperThemeSwatchCard(
                label = "Light",
                drawableRes = R.drawable.ic_onboarding_sky_light,
                paperColor = MonochromeLightColorScheme.background,
                inkColor = MonochromeLightColorScheme.onSurface,
                selected = selectedMode == ThemeMode.LIGHT,
                onClick = { onSelectMode(ThemeMode.LIGHT) },
                modifier = Modifier
                    .weight(1f)
                    .onboardingEntrance(delayMillis = 50, durationMillis = 240, offsetY = 10.dp, initialScale = 0.96f)
            )
            PaperThemeSwatchCard(
                label = "Dark",
                drawableRes = R.drawable.ic_onboarding_sky_dark,
                paperColor = MonochromeDarkColorScheme.surface,
                inkColor = MonochromeDarkColorScheme.onSurface,
                selected = selectedMode == ThemeMode.DARK,
                onClick = { onSelectMode(ThemeMode.DARK) },
                modifier = Modifier
                    .weight(1f)
                    .onboardingEntrance(delayMillis = 100, durationMillis = 240, offsetY = 10.dp, initialScale = 0.96f)
            )
        }

        OnboardingChoicePill(
            label = "Match device",
            selected = selectedMode == ThemeMode.SYSTEM,
            onClick = { onSelectMode(ThemeMode.SYSTEM) },
            leadingIcon = HelloIcons.Smartphone,
            modifier = Modifier.onboardingEntrance(delayMillis = 145, durationMillis = 220, offsetY = 8.dp)
        )

        Spacer(modifier = Modifier.weight(1f, fill = false))
    }
}

@Composable
private fun PaperThemeSwatchCard(
    label: String,
    drawableRes: Int,
    paperColor: Color,
    inkColor: Color,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isReducedMotion = LocalReducedMotion.current
    val density = LocalDensity.current
    val interactionSource = remember { MutableInteractionSource() }

    val borderColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.outlineVariant
        },
        animationSpec = if (isReducedMotion) snap() else tween(180, easing = MotionTokens.StrongEaseOut),
        label = "swatchBorderColor"
    )
    val selectionScale by animateFloatAsState(
        targetValue = if (selected && !isReducedMotion) 1.015f else 1f,
        animationSpec = if (isReducedMotion) snap() else MotionTokens.dockInteractiveSpring(),
        label = "swatchSelectionScale"
    )
    val artLiftPx by animateFloatAsState(
        targetValue = if (selected && !isReducedMotion) with(density) { (-3).dp.toPx() } else 0f,
        animationSpec = if (isReducedMotion) snap() else tween(200, easing = MotionTokens.StrongEaseOut),
        label = "swatchArtLift"
    )
    val borderWidth = if (selected) 2.dp else 1.dp

    Surface(
        shape = SwatchCardShape,
        color = paperColor,
        shadowElevation = if (selected) 6.dp else 2.dp,
        modifier = modifier
            .graphicsLayer {
                scaleX = selectionScale
                scaleY = selectionScale
            }
            .tactilePressScale(interactionSource, pressedScale = 0.96f)
            .border(width = borderWidth, color = borderColor, shape = SwatchCardShape)
            .clip(SwatchCardShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .semantics {
                role = Role.RadioButton
                this.selected = selected
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Image(
                painter = painterResource(drawableRes),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                colorFilter = ColorFilter.tint(inkColor),
                modifier = Modifier
                    .height(78.dp)
                    .graphicsLayer { translationY = artLiftPx }
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = inkColor
                )
                AnimatedVisibility(
                    visible = selected,
                    enter = if (isReducedMotion) {
                        fadeIn(tween(100))
                    } else {
                        scaleIn(
                            animationSpec = tween(170, easing = MotionTokens.StrongEaseOut),
                            initialScale = 0.85f
                        ) + fadeIn(tween(150, easing = MotionTokens.StrongEaseOut))
                    },
                    exit = if (isReducedMotion) {
                        fadeOut(tween(80))
                    } else {
                        scaleOut(
                            animationSpec = tween(110, easing = MotionTokens.StrongEaseOut),
                            targetScale = 0.85f
                        ) + fadeOut(tween(100, easing = MotionTokens.StrongEaseOut))
                    }
                ) {
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(inkColor),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = HelloIcons.Check,
                            contentDescription = null,
                            tint = paperColor,
                            modifier = Modifier.size(11.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Step 4 (Week Start):
 * Staggered entrance + directional 7-day week ribbon shift when toggling Monday <-> Sunday,
 * with a crisp spring settle on the highlighted first-day circle.
 */
@Composable
private fun KeepsakeWeekStartStep(
    selectedWeekStart: WeekStartDay,
    onSelectWeekStart: (WeekStartDay) -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()
    val isReducedMotion = LocalReducedMotion.current
    val today = remember { LocalDate.now() }

    Column(
        modifier = modifier
            .verticalScroll(scrollState)
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterVertically)
    ) {
        Spacer(modifier = Modifier.weight(1f, fill = false))

        EmptyStateIllustration(
            drawableRes = R.drawable.ic_due_date_reminder,
            height = 104.dp,
            modifier = Modifier.onboardingEntrance(
                delayMillis = 0,
                durationMillis = 240,
                offsetY = 10.dp,
                initialScale = 0.95f
            )
        )

        Column(
            modifier = Modifier.onboardingEntrance(delayMillis = 50, durationMillis = 220, offsetY = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "Your week starts on",
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Text(
                text = "Sets the first day on your timeline strip.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }

        // Lightweight 7-day illustrated week ribbon with directional shift on toggle
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .onboardingEntrance(delayMillis = 95, durationMillis = 240, offsetY = 10.dp)
                .clip(WeekStripShape)
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .padding(horizontal = 10.dp, vertical = 14.dp)
        ) {
            AnimatedContent(
                targetState = selectedWeekStart,
                transitionSpec = {
                    if (isReducedMotion) {
                        fadeIn(tween(120)) togetherWith fadeOut(tween(100))
                    } else {
                        val dir = if (targetState == WeekStartDay.SUNDAY) 1 else -1
                        slideInHorizontally(
                            animationSpec = tween(200, easing = MotionTokens.StrongEaseOut),
                            initialOffsetX = { dir * (it / 8) }
                        ) + fadeIn(tween(180, easing = MotionTokens.StrongEaseOut)) togetherWith
                            slideOutHorizontally(
                                animationSpec = tween(140, easing = MotionTokens.StrongEaseOut),
                                targetOffsetX = { -dir * (it / 8) }
                            ) + fadeOut(tween(120, easing = MotionTokens.StrongEaseOut))
                    }
                },
                label = "weekRibbonShift"
            ) { weekStart ->
                val weekDates = remember(today, weekStart) {
                    val start = today.with(TemporalAdjusters.previousOrSame(weekStart.dayOfWeek))
                    (0L..6L).map { start.plusDays(it) }
                }
                val firstDayScale = remember { Animatable(if (isReducedMotion) 1f else 0.90f) }
                LaunchedEffect(weekStart, isReducedMotion) {
                    if (!isReducedMotion) {
                        firstDayScale.animateTo(1f, animationSpec = MotionTokens.dockInteractiveSpring())
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    weekDates.forEachIndexed { index, date ->
                        val isFirstDay = index == 0
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = weekdaySingleLetter(date.dayOfWeek),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (isFirstDay) FontWeight.SemiBold else FontWeight.Medium
                                ),
                                color = if (isFirstDay) {
                                    MaterialTheme.colorScheme.onSurface
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .graphicsLayer {
                                        if (isFirstDay) {
                                            scaleX = firstDayScale.value
                                            scaleY = firstDayScale.value
                                        }
                                    }
                                    .clip(CircleShape)
                                    .background(
                                        if (isFirstDay) MaterialTheme.colorScheme.primary else Color.Transparent
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = date.dayOfMonth.toString(),
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (isFirstDay) FontWeight.SemiBold else FontWeight.Medium
                                    ),
                                    color = if (isFirstDay) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.onboardingEntrance(delayMillis = 140, durationMillis = 220, offsetY = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(TagPillDefaults.PillSpacing),
            verticalAlignment = Alignment.CenterVertically
        ) {
            WeekStartDay.entries.forEach { option ->
                OnboardingChoicePill(
                    label = option.title,
                    selected = selectedWeekStart == option,
                    onClick = { onSelectWeekStart(option) }
                )
            }
        }

        Spacer(modifier = Modifier.weight(1f, fill = false))
    }
}

private fun weekdaySingleLetter(dayOfWeek: DayOfWeek): String = when (dayOfWeek) {
    DayOfWeek.MONDAY -> "M"
    DayOfWeek.TUESDAY -> "T"
    DayOfWeek.WEDNESDAY -> "W"
    DayOfWeek.THURSDAY -> "T"
    DayOfWeek.FRIDAY -> "F"
    DayOfWeek.SATURDAY -> "S"
    DayOfWeek.SUNDAY -> "S"
}

/**
 * Step 5 (Tab Name):
 * Centered lanyard keepsake card with subtle spring stamp acknowledgement when switching
 * People / Friends / Contacts / Connections + borderless ADR-0038 choice pills.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun KeepsakeTabNameStep(
    selected: RelationshipTerminology,
    onSelect: (RelationshipTerminology) -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()
    val isReducedMotion = LocalReducedMotion.current
    val stampScale = remember { Animatable(1f) }
    val options = remember {
        listOf(
            RelationshipTerminology.PEOPLE,
            RelationshipTerminology.FRIENDS,
            RelationshipTerminology.CONTACTS,
            RelationshipTerminology.CONNECTIONS
        )
    }

    // Subtle tactile stamp acknowledgement when the user switches tab names
    LaunchedEffect(selected, isReducedMotion) {
        if (!isReducedMotion) {
            stampScale.snapTo(0.965f)
            stampScale.animateTo(
                targetValue = 1f,
                animationSpec = MotionTokens.dockInteractiveSpring()
            )
        }
    }

    Column(
        modifier = modifier
            .verticalScroll(scrollState)
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterVertically)
    ) {
        Spacer(modifier = Modifier.weight(1f, fill = false))

        // Beat 1 (0ms): Keepsake stamp card with lanyard illustration + live selected tab name
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .onboardingEntrance(delayMillis = 0, durationMillis = 240, offsetY = 10.dp, initialScale = 0.96f)
                .clip(KeepsakeTagShape)
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .padding(horizontal = 24.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            EmptyStateIllustration(
                drawableRes = R.drawable.ic_empty_directory,
                height = 96.dp,
                modifier = Modifier.graphicsLayer {
                    scaleX = stampScale.value
                    scaleY = stampScale.value
                }
            )
            AnimatedContent(
                targetState = selected.pluralTitle,
                transitionSpec = {
                    if (isReducedMotion) {
                        fadeIn(tween(110)) togetherWith fadeOut(tween(90))
                    } else {
                        (fadeIn(tween(180, easing = MotionTokens.StrongEaseOut)) +
                            slideInVertically(
                                animationSpec = tween(180, easing = MotionTokens.StrongEaseOut),
                                initialOffsetY = { it / 4 }
                            )) togetherWith
                            (fadeOut(tween(110, easing = MotionTokens.StrongEaseOut)) +
                                slideOutVertically(
                                    animationSpec = tween(110, easing = MotionTokens.StrongEaseOut),
                                    targetOffsetY = { -it / 4 }
                                ))
                    }
                },
                label = "keepsakeTabName"
            ) { label ->
                Text(
                    text = label,
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Text(
                text = "Your main tab name",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Beat 2 (55ms): Question prompt
        Text(
            text = "What feels most like you?",
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            modifier = Modifier.onboardingEntrance(delayMillis = 55, durationMillis = 220, offsetY = 8.dp)
        )

        // Beat 3 (105ms): Borderless ADR-0038 choice pills
        FlowRow(
            modifier = Modifier
                .fillMaxWidth()
                .onboardingEntrance(delayMillis = 105, durationMillis = 220, offsetY = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(TagPillDefaults.PillSpacing, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(TagPillDefaults.PillSpacing)
        ) {
            options.forEach { option ->
                OnboardingChoicePill(
                    label = option.pluralTitle,
                    selected = selected == option,
                    onClick = { onSelect(option) }
                )
            }
        }

        Spacer(modifier = Modifier.weight(1f, fill = false))
    }
}

/**
 * Step 6 (First Person):
 * Synchronized Emil Kowalski modal entrance: quiet illustrated backdrop settles first,
 * then scrim opacity and the real in-app `QuickCaptureComposerCard` rise together.
 */
@Composable
private fun KeepsakeFirstPersonStep(
    terminology: RelationshipTerminology,
    quickActionUiState: QuickActionUiState,
    onQuickActionEvent: (QuickActionUiEvent) -> Unit,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDarkTheme = LocalIsDarkTheme.current
    val isReducedMotion = LocalReducedMotion.current
    val targetScrimAlpha = if (isDarkTheme) 0.44f else 0.24f
    val scrimProgress = remember { Animatable(0f) }

    LaunchedEffect(isReducedMotion) {
        if (isReducedMotion) {
            scrimProgress.animateTo(1f, tween(120))
        } else {
            delay(50)
            scrimProgress.animateTo(1f, tween(240, easing = MotionTokens.StrongEaseOut))
        }
    }

    Box(modifier = modifier) {
        // Beat 1 (0ms): Quiet illustrated backdrop above the modal scrim
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .onboardingEntrance(delayMillis = 0, durationMillis = 220, offsetY = 10.dp, initialScale = 0.96f)
                .padding(horizontal = 24.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            EmptyStateIllustration(
                drawableRes = R.drawable.ic_empty_recent_encounters,
                height = 112.dp
            )
            Text(
                text = "Start with one ${terminology.singularTitle.lowercase()}",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
        }

        // Beat 2 (50ms): Scrim fades smoothly in lockstep with the rising composer card
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = targetScrimAlpha * scrimProgress.value))
                .clickable(
                    enabled = quickActionUiState.hasOpenSubOverlay,
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() }
                ) {
                    onQuickActionEvent(QuickActionUiEvent.OnDismissTopOverlay)
                }
        )

        // Real in-app QuickCaptureComposerCard rising from below (scale >= 0.97 + translateY)
        QuickCaptureComposerCard(
            uiState = quickActionUiState,
            onEvent = onQuickActionEvent,
            titleOverride = terminology.addActionTitle(),
            allowModeSwitch = false,
            onOnboardingSkip = onSkip,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .onboardingEntrance(
                    delayMillis = 55,
                    durationMillis = 260,
                    offsetY = 28.dp,
                    initialScale = 0.97f
                )
        )
    }
}

/**
 * Borderless ADR-0038 choice pill: stadium CircleShape unselected -> 8.dp squircle selected
 * on Emil Kowalski's StrongEaseInOut curve (on-screen shape morph) with 0.96f press confirmation.
 */
@Composable
private fun OnboardingChoicePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null
) {
    val isReducedMotion = LocalReducedMotion.current
    val interactionSource = remember { MutableInteractionSource() }
    val cornerRadius by animateDpAsState(
        targetValue = if (selected) TagPillDefaults.SelectedSquircleRadius else 22.dp,
        animationSpec = if (isReducedMotion) {
            snap()
        } else {
            tween(durationMillis = 200, easing = MotionTokens.StrongEaseInOut)
        },
        label = "choicePillCorner"
    )
    val containerColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        },
        animationSpec = if (isReducedMotion) snap() else tween(160, easing = MotionTokens.StrongEaseOut),
        label = "choicePillContainer"
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.onPrimary
        } else {
            MaterialTheme.colorScheme.onSurface
        },
        animationSpec = if (isReducedMotion) snap() else tween(160, easing = MotionTokens.StrongEaseOut),
        label = "choicePillContent"
    )
    val pillShape = RoundedCornerShape(cornerRadius)

    Row(
        modifier = modifier
            .height(44.dp)
            .tactilePressScale(interactionSource, pressedScale = 0.96f)
            .clip(pillShape)
            .background(containerColor)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 18.dp)
            .semantics {
                role = Role.RadioButton
                this.selected = selected
            },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(16.dp)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
            color = contentColor
        )
    }
}

@Preview(name = "Onboarding Step 1 Welcome Light", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun OnboardingWelcomeLightPreview() {
    HelloTheme(darkTheme = false) {
        OnboardingScreen(
            uiState = OnboardingUiState(currentStep = 0),
            onEvent = {},
            onFinish = {}
        )
    }
}

@Preview(name = "Onboarding Step 2 Name Light", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun OnboardingNameLightPreview() {
    HelloTheme(darkTheme = false) {
        OnboardingScreen(
            uiState = OnboardingUiState(currentStep = 1, userNameInput = "Ram"),
            onEvent = {},
            onFinish = {}
        )
    }
}

@Preview(
    name = "Onboarding Step 3 Appearance Dark",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
    widthDp = 390,
    heightDp = 844
)
@Composable
fun OnboardingAppearanceDarkPreview() {
    HelloTheme(darkTheme = true) {
        OnboardingScreen(
            uiState = OnboardingUiState(currentStep = 2, selectedThemeMode = ThemeMode.DARK),
            onEvent = {},
            onFinish = {}
        )
    }
}

@Preview(name = "Onboarding Step 4 Week Start Light", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun OnboardingWeekStartLightPreview() {
    HelloTheme(darkTheme = false) {
        OnboardingScreen(
            uiState = OnboardingUiState(currentStep = 3, selectedFirstDayOfWeek = WeekStartDay.SUNDAY),
            onEvent = {},
            onFinish = {}
        )
    }
}

@Preview(name = "Onboarding Step 5 Tab Name Light", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun OnboardingTabNameLightPreview() {
    HelloTheme(darkTheme = false) {
        OnboardingScreen(
            uiState = OnboardingUiState(currentStep = 4, selectedTerminology = RelationshipTerminology.FRIENDS),
            onEvent = {},
            onFinish = {}
        )
    }
}

@Preview(name = "Onboarding Step 6 First Person Light", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun OnboardingFirstPersonLightPreview() {
    HelloTheme(darkTheme = false) {
        OnboardingScreen(
            uiState = OnboardingUiState(
                currentStep = ONBOARDING_LAST_STEP,
                selectedTerminology = RelationshipTerminology.PEOPLE
            ),
            onEvent = {},
            onFinish = {},
            quickActionUiState = QuickActionUiState(
                isOpen = true,
                currentMode = QuickActionMode.FLOW_A_ADD_CONTACT,
                newContactName = "Maya Lin"
            )
        )
    }
}
