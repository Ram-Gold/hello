package com.example.hello.ui.home.components

import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.hello.domain.model.HomeNavTab
import com.example.hello.domain.model.SpeedDialAction
import com.example.hello.ui.components.LocalReducedMotion
import com.example.hello.ui.components.OpticalGeometry
import com.example.hello.ui.haptics.LocalHelloHaptics
import com.example.hello.ui.haptics.SemanticHapticType
import com.example.hello.ui.theme.HelloTheme
import com.example.hello.ui.theme.MotionTokens
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin
import com.example.hello.ui.components.HelloIcons

private const val BLUR_QUANTIZATION_STEP_PX = 0.25f
private const val BLUR_CACHE_MAX_ENTRIES = 128
private val DOCK_CAPSULE_SHAPE = RoundedCornerShape(30.dp)
private val DOCK_TAB_SLOT_SHAPE = RoundedCornerShape(25.dp)

/**
 * Enables offscreen GPU compositing only while a feathered label reveal is mid-transition,
 * keeping resting states (0f and 1f) on automatic compositing with zero permanent RenderTarget overhead (RAM-149).
 */
internal fun shouldUseOffscreenFeatherLayer(revealWeight: Float): Boolean =
    revealWeight in 0.001f..0.999f

/**
 * Resolves the accessible tab name for each Floating Bottom Dock destination (RAM-149).
 */
internal fun resolveDockTabAccessibilityLabel(tab: HomeNavTab, peopleTabLabel: String): String =
    when (tab) {
        HomeNavTab.HOME -> HomeNavTab.HOME.label
        HomeNavTab.PEOPLE -> peopleTabLabel.ifBlank { HomeNavTab.PEOPLE.label }
        HomeNavTab.TIMELINE -> HomeNavTab.TIMELINE.label
    }

private val decalBlurEffectCache = object : LinkedHashMap<Int, BlurEffect>(32, 0.75f, true) {
    override fun removeEldestEntry(eldest: MutableMap.MutableEntry<Int, BlurEffect>?): Boolean {
        return size > BLUR_CACHE_MAX_ENTRIES
    }
}

private fun cachedDecalBlurEffect(blurPx: Float): BlurEffect {
    val bucket = (blurPx / BLUR_QUANTIZATION_STEP_PX).roundToInt().coerceAtLeast(1)
    synchronized(decalBlurEffectCache) {
        return decalBlurEffectCache.getOrPut(bucket) {
            val quantizedPx = bucket * BLUR_QUANTIZATION_STEP_PX
            BlurEffect(quantizedPx, quantizedPx, TileMode.Decal)
        }
    }
}

@Composable
fun HomeFloatingBottomDock(
    selectedTab: HomeNavTab,
    onTabSelect: (HomeNavTab) -> Unit,
    isSpeedDialOpen: Boolean,
    onToggleSpeedDial: () -> Unit,
    onSpeedDialAction: (SpeedDialAction) -> Unit,
    modifier: Modifier = Modifier,
    peopleTabLabel: String = "People",
    addContactLabel: String = "Add Contact",
    pillAnimationSpec: AnimationSpec<Float> = MotionTokens.dockInteractiveSpring(),
    overridePillProgress: Float? = null,
    onTabDragProgressChanged: (Float?) -> Unit = {},
    onTabDragEnd: (HomeNavTab?) -> Unit = {},
    onTabDragReleaseVelocity: (Float) -> Unit = {},
    profileMorphProgressProvider: () -> Float = { 0f },
    isProfileMorphReversing: () -> Boolean = { false },
    isProfileEncounterMode: Boolean = false,
    onProfileEncounterClick: () -> Unit = {},
    onProfileReminderClick: () -> Unit = {},
    pendingReminderCount: Int = 0,
    reminderSavedEventId: Long = 0L,
    profileContextKey: String? = null
) {
    // 1. Organic Floating Pill Navigation Dock with Draw-Phase Clip-Path Reveal & In-Place Profile Morph (ADR-0034)
    val haptics = LocalHelloHaptics.current
    val isReducedMotion = LocalReducedMotion.current
    val isDark = com.example.hello.ui.theme.LocalIsDarkTheme.current
    val warmShadowAmbient = if (isDark) Color(0x80000000) else DockMotionConfig.WARM_SHADOW_AMBIENT
    val warmShadowSpot = if (isDark) Color(0xB3000000) else DockMotionConfig.WARM_SHADOW_SPOT

    val dockBorderModifier = if (DockMotionConfig.HAS_DOCK_BORDER) {
        Modifier.border(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant,
            shape = DOCK_CAPSULE_SHAPE
        )
    } else {
        Modifier
    }

    // Pre-configured deterministic 3-tab dock and selection pill dimensions per relationship terminology
    val dimensions = remember(peopleTabLabel) {
        DockMotionConfig.resolveThreeTabDockDimensions(peopleTabLabel)
    }
    val totalFootprintWidthDp = remember(dimensions.dockWidthDp) {
        DockMotionConfig.calculateTotalDockFootprintWidthDp(dimensions.dockWidthDp)
    }

    // Share one cached ProfileMorphState calculation across sibling layout/draw/graphicsLayer readers per frame (RAM-149)
    val morphStateProvider: () -> ProfileMorphState = remember(
        dimensions.dockWidthDp,
        profileMorphProgressProvider,
        isProfileMorphReversing
    ) {
        var lastProgress = Float.NaN
        var lastReversing = false
        var cachedState: ProfileMorphState? = null
        val dockWidthFloat = dimensions.dockWidthDp.toFloat()
        val provider: () -> ProfileMorphState = {
            val progress = profileMorphProgressProvider()
            val reversing = isProfileMorphReversing()
            val existing = cachedState
            if (existing != null && progress == lastProgress && reversing == lastReversing) {
                existing
            } else {
                val computed = DockMotionConfig.calculateProfileMorphState(
                    progress = progress,
                    dockWidthDp = dockWidthFloat,
                    isReversing = reversing
                )
                lastProgress = progress
                lastReversing = reversing
                cachedState = computed
                computed
            }
        }
        provider
    }

    // Material 3 rounded-square Quick-Add FAB morphing smoothly to a full circle when Speed Dial opens (ADR-0045)
    val isSpeedDialVisualOpen = isSpeedDialOpen && !isProfileEncounterMode
    val speedDialMorphProgressState = animateFloatAsState(
        targetValue = if (isSpeedDialVisualOpen) 1f else 0f,
        animationSpec = if (isReducedMotion) {
            snap()
        } else {
            tween(
                durationMillis = DockMotionConfig.SPEED_DIAL_FAB_MORPH_DURATION_MS,
                easing = MotionTokens.StrongEaseOut
            )
        },
        label = "speedDialFabMorph"
    )

    val morphPillShape = remember(
        morphStateProvider,
        speedDialMorphProgressState
    ) {
        object : Shape {
            override fun createOutline(
                size: Size,
                layoutDirection: LayoutDirection,
                density: Density
            ): Outline {
                val state = morphStateProvider()
                val cornerFraction = DockMotionConfig.calculateFabCornerFraction(
                    speedDialProgress = speedDialMorphProgressState.value,
                    profileMorphCornerRadiusDp = state.pillCornerRadiusDp,
                    pillHeightDp = state.pillHeightDp
                )
                val radiusPx = DockMotionConfig.calculateFabCornerRadiusPx(
                    widthPx = size.width,
                    heightPx = size.height,
                    cornerFraction = cornerFraction
                )
                return Outline.Rounded(
                    RoundRect(
                        left = 0f,
                        top = 0f,
                        right = size.width,
                        bottom = size.height,
                        cornerRadius = CornerRadius(radiusPx, radiusPx)
                    )
                )
            }
        }
    }

    val fabBorderModifier = if (DockMotionConfig.HAS_DOCK_BORDER) {
        Modifier.border(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
            shape = morphPillShape
        )
    } else {
        Modifier
    }

    val actionInteractionSource = remember { MutableInteractionSource() }
    val isActionPressed by actionInteractionSource.collectIsPressedAsState()
    val actionPressScale by animateFloatAsState(
        targetValue = if (isActionPressed && !isReducedMotion) 0.96f else 1f,
        animationSpec = if (isReducedMotion) snap() else tween(durationMillis = 140, easing = MotionTokens.StrongEaseOut),
        label = "actionPillPressScale"
    )
    val reminderInteractionSource = remember { MutableInteractionSource() }
    val isReminderPressed by reminderInteractionSource.collectIsPressedAsState()
    val reminderPressScale by animateFloatAsState(
        targetValue = if (isReminderPressed && !isReducedMotion) DockMotionConfig.PROFILE_REMINDER_PRESS_SCALE else 1f,
        animationSpec = if (isReducedMotion) {
            snap()
        } else if (isReminderPressed) {
            tween(durationMillis = 120, easing = MotionTokens.StrongEaseOut)
        } else {
            tween(durationMillis = 140, easing = MotionTokens.StrongEaseOut)
        },
        label = "reminderPillPressScale"
    )
    val reminderScope = rememberCoroutineScope()
    val bellRotation = remember { Animatable(0f) }
    var bellAnimJob by remember { mutableStateOf<Job?>(null) }
    var isBellSwingActive by remember { mutableStateOf(false) }

    var isShowingSavedConfirmation by remember { mutableStateOf(false) }
    val savedTransition = remember { Animatable(0f) }
    var lastHandledSavedEventId by remember { mutableLongStateOf(reminderSavedEventId) }
    var savedConfirmJob by remember { mutableStateOf<Job?>(null) }

    LaunchedEffect(isReminderPressed, isReducedMotion) {
        if (isReducedMotion) {
            bellAnimJob?.cancel()
            isBellSwingActive = false
            bellRotation.snapTo(0f)
            return@LaunchedEffect
        }
        if (isReminderPressed) {
            isBellSwingActive = false
            bellAnimJob?.cancel()
            bellAnimJob = reminderScope.launch {
                bellRotation.animateTo(
                    targetValue = DockMotionConfig.PROFILE_REMINDER_PRESS_BELL_TILT_DEG,
                    animationSpec = tween(durationMillis = 120, easing = MotionTokens.StrongEaseOut)
                )
            }
        } else {
            delay(24L)
            if (!isBellSwingActive && bellRotation.value != 0f) {
                bellAnimJob?.cancel()
                bellAnimJob = reminderScope.launch {
                    bellRotation.animateTo(
                        targetValue = 0f,
                        animationSpec = tween(durationMillis = 140, easing = MotionTokens.StrongEaseOut)
                    )
                }
            }
        }
    }

    LaunchedEffect(isProfileEncounterMode, profileContextKey) {
        if (!isProfileEncounterMode) {
            savedConfirmJob?.cancel()
            savedConfirmJob = null
            isShowingSavedConfirmation = false
            savedTransition.snapTo(0f)
            lastHandledSavedEventId = reminderSavedEventId
            bellAnimJob?.cancel()
            isBellSwingActive = false
            bellRotation.snapTo(0f)
        } else {
            savedConfirmJob?.cancel()
            savedConfirmJob = null
            isShowingSavedConfirmation = false
            savedTransition.snapTo(0f)
            lastHandledSavedEventId = reminderSavedEventId
        }
    }

    LaunchedEffect(reminderSavedEventId, isProfileEncounterMode, isReducedMotion) {
        if (isProfileEncounterMode && reminderSavedEventId > lastHandledSavedEventId) {
            lastHandledSavedEventId = reminderSavedEventId
            savedConfirmJob?.cancel()
            savedConfirmJob = reminderScope.launch {
                delay(DockMotionConfig.PROFILE_REMINDER_POST_SHEET_DELAY_MS)
                isShowingSavedConfirmation = true
                haptics.perform(SemanticHapticType.SUCCESS_CONFIRMATION)
                savedTransition.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(
                        durationMillis = if (isReducedMotion) 120 else 180,
                        easing = MotionTokens.StrongEaseOut
                    )
                )
                delay(DockMotionConfig.PROFILE_REMINDER_SAVED_HOLD_MS)
                isShowingSavedConfirmation = false
                savedTransition.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(
                        durationMillis = if (isReducedMotion) 120 else 220,
                        easing = MotionTokens.StrongEaseOut
                    )
                )
                if (!isReducedMotion) {
                    isBellSwingActive = true
                    bellAnimJob?.cancel()
                    bellAnimJob = reminderScope.launch {
                        bellRotation.animateTo(
                            targetValue = DockMotionConfig.PROFILE_REMINDER_SETTLE_BELL_NOD_DEG,
                            animationSpec = tween(durationMillis = 80, easing = MotionTokens.StrongEaseOut)
                        )
                        bellRotation.animateTo(
                            targetValue = 0f,
                            animationSpec = spring(dampingRatio = 0.6f, stiffness = 420f)
                        )
                        isBellSwingActive = false
                    }
                }
            }
        }
    }

    val showSpeedDialChips = isSpeedDialOpen && !isProfileEncounterMode

    // Bottom Row: [ Floating Navigation Dock ] + [ 1:1 Squircle Quick-Add FAB ]
    // morphing in place into the centered "+ Catching up?" Profile Encounter Pill on Contact Profile
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.Bottom
    ) {
        Column(
            horizontalAlignment = Alignment.End
        ) {
            // Upper Chip: Met Again (Log Encounter Action)
            AnimatedVisibility(
                visible = showSpeedDialChips,
                enter = if (isReducedMotion) {
                    fadeIn(animationSpec = tween(durationMillis = 120, easing = MotionTokens.StrongEaseOut))
                } else {
                    slideInVertically(
                        initialOffsetY = { it },
                        animationSpec = tween(durationMillis = 220, easing = MotionTokens.StrongEaseOut)
                    ) + fadeIn(animationSpec = tween(durationMillis = 180, easing = MotionTokens.StrongEaseOut))
                },
                exit = if (isReducedMotion) {
                    fadeOut(animationSpec = tween(durationMillis = 100, easing = MotionTokens.StrongEaseOut))
                } else {
                    slideOutVertically(
                        targetOffsetY = { it / 2 },
                        animationSpec = tween(durationMillis = 160, easing = MotionTokens.StrongEaseOut)
                    ) + fadeOut(animationSpec = tween(durationMillis = 140, easing = MotionTokens.StrongEaseOut))
                }
            ) {
                Column(horizontalAlignment = Alignment.End) {
                    SpeedDialChip(
                        label = "Add Memory",
                        icon = HelloIcons.Edit,
                        onClick = {
                            haptics.perform(SemanticHapticType.MODE_TOGGLE)
                            onSpeedDialAction(SpeedDialAction.LOG_ENCOUNTER)
                        }
                    )
                    Spacer(modifier = Modifier.height(DockMotionConfig.SPEED_DIAL_STACK_GAP_DP.dp))
                }
            }

            // Lower Chip: Add Contact / Friend / Connection (New Contact Action)
            AnimatedVisibility(
                visible = showSpeedDialChips,
                enter = if (isReducedMotion) {
                    fadeIn(animationSpec = tween(durationMillis = 120, easing = MotionTokens.StrongEaseOut))
                } else {
                    slideInVertically(
                        initialOffsetY = { it / 2 },
                        animationSpec = tween(durationMillis = 190, easing = MotionTokens.StrongEaseOut)
                    ) + fadeIn(animationSpec = tween(durationMillis = 150, easing = MotionTokens.StrongEaseOut))
                },
                exit = if (isReducedMotion) {
                    fadeOut(animationSpec = tween(durationMillis = 100, easing = MotionTokens.StrongEaseOut))
                } else {
                    slideOutVertically(
                        targetOffsetY = { it / 3 },
                        animationSpec = tween(durationMillis = 150, easing = MotionTokens.StrongEaseOut)
                    ) + fadeOut(animationSpec = tween(durationMillis = 130, easing = MotionTokens.StrongEaseOut))
                }
            ) {
                Column(horizontalAlignment = Alignment.End) {
                    SpeedDialChip(
                        label = addContactLabel,
                        icon = HelloIcons.UserPlus,
                        onClick = {
                            haptics.perform(SemanticHapticType.MODE_TOGGLE)
                            onSpeedDialAction(SpeedDialAction.NEW_CONTACT)
                        }
                    )
                    Spacer(modifier = Modifier.height(DockMotionConfig.SPEED_DIAL_FAB_GAP_DP.dp))
                }
            }

            // Bottom Unit: Invariant total footprint (dockWidth + 14dp + 60dp) x 60dp
            // Dual-capsule in-place morph: continuous left capsule contracts 1:1 with interior blur
            // cross-morph while the solid opaque '+' -> '+ Catching up?' right pill sweeps left (ADR-0034, RAM-63)
            val resolvedNavSurfaceColor = DockMotionConfig.resolveDockSurfaceColor(MaterialTheme.colorScheme)
            val primaryPillColor = MaterialTheme.colorScheme.primary
            val reminderSurfaceColor by animateColorAsState(
                targetValue = if (isShowingSavedConfirmation && isProfileEncounterMode) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    resolvedNavSurfaceColor
                },
                animationSpec = tween(
                    durationMillis = if (isReducedMotion) 120 else if (isShowingSavedConfirmation) 200 else 220,
                    easing = MotionTokens.StrongEaseOut
                ),
                label = "reminderPillSurfaceColor"
            )
            val reminderContentColor by animateColorAsState(
                targetValue = if (isShowingSavedConfirmation && isProfileEncounterMode) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                animationSpec = tween(
                    durationMillis = if (isReducedMotion) 120 else if (isShowingSavedConfirmation) 200 else 220,
                    easing = MotionTokens.StrongEaseOut
                ),
                label = "reminderPillContentColor"
            )
            val reminderAccessibilityDescription = when {
                isShowingSavedConfirmation -> "Reminder saved"
                pendingReminderCount == 1 -> "${DockMotionConfig.PROFILE_REMINDER_PILL_LABEL}, 1 active reminder. Set reminder"
                pendingReminderCount > 1 -> "${DockMotionConfig.PROFILE_REMINDER_PILL_LABEL}, $pendingReminderCount active reminders. Set reminder"
                else -> "${DockMotionConfig.PROFILE_REMINDER_PILL_LABEL}. Set reminder"
            }

            Layout(
                content = {
                    // Child 0: Single Continuous Left Capsule (3-Tab Navigation Pill <-> Profile Reminder Pill)
                    // Stays 100% solid & sharp while contracting 1:1 with the right pill (locked 14dp gap),
                    // and dims cleanly behind a scrim overlay when the Speed Dial opens (ADR-0045)
                    val speedDialScrimColor = MaterialTheme.colorScheme.scrim
                    Box(
                        modifier = Modifier
                            .graphicsLayer {
                                val pressScale = if (isProfileEncounterMode || profileMorphProgressProvider() >= 0.5f) {
                                    reminderPressScale
                                } else {
                                    1f
                                }
                                val speedDialDimProgress = if (isProfileEncounterMode) 0f else speedDialMorphProgressState.value
                                scaleX = pressScale
                                scaleY = pressScale
                                shadowElevation = (DockMotionConfig.DOCK_SHADOW_ELEVATION_DP * (1f - 0.5f * speedDialDimProgress)).dp.toPx()
                                ambientShadowColor = warmShadowAmbient
                                spotShadowColor = warmShadowSpot
                                shape = DOCK_CAPSULE_SHAPE
                                clip = true
                            }
                            .background(reminderSurfaceColor)
                            .then(dockBorderModifier),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        // Layer A: Outgoing/Returning 3-Tab Navigation Interior (blurs, slides, and feathers directionally)
                        Box(
                            modifier = Modifier
                                .wrapContentWidth(align = Alignment.Start, unbounded = true)
                                .width(dimensions.dockWidthDp.dp)
                                .fillMaxHeight()
                                .graphicsLayer {
                                    val morphState = morphStateProvider()
                                    alpha = morphState.navPillAlpha
                                    translationX = if (isReducedMotion) 0f else morphState.navPillSlideOffsetDp.dp.toPx()
                                    compositingStrategy = if (morphState.navPillAlpha in 0.001f..0.999f) {
                                        CompositingStrategy.Offscreen
                                    } else {
                                        CompositingStrategy.Auto
                                    }
                                    clip = false
                                    if (!isReducedMotion && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                        val blurPx = morphState.navPillBlurDp.dp.toPx()
                                        renderEffect = if (blurPx > 0.25f) {
                                            cachedDecalBlurEffect(blurPx)
                                        } else {
                                            null
                                        }
                                    }
                                }
                                .drawWithCache {
                                    val featherPx = DockMotionConfig.PROFILE_MORPH_LABEL_FEATHER_DP.dp.toPx()
                                        .coerceAtMost(size.width * 0.45f)
                                    val forwardBrush = if (size.width > 1f) {
                                        val fadeStart = ((size.width - featherPx) / size.width).coerceIn(0f, 1f)
                                        Brush.horizontalGradient(
                                            colorStops = arrayOf(
                                                0.0f to Color.Black,
                                                fadeStart to Color.Black,
                                                1.0f to Color.Transparent
                                            ),
                                            startX = 0f,
                                            endX = size.width
                                        )
                                    } else null
                                    val reverseBrush = if (size.width > 1f) {
                                        val fadeEnd = (featherPx / size.width).coerceIn(0f, 1f)
                                        Brush.horizontalGradient(
                                            colorStops = arrayOf(
                                                0.0f to Color.Transparent,
                                                fadeEnd to Color.Black,
                                                1.0f to Color.Black
                                            ),
                                            startX = 0f,
                                            endX = size.width
                                        )
                                    } else null
                                    onDrawWithContent {
                                        drawContent()
                                        val morphState = morphStateProvider()
                                        if (morphState.navPillAlpha in 0.001f..0.999f) {
                                            val maskBrush = if (isProfileMorphReversing()) reverseBrush else forwardBrush
                                            if (maskBrush != null) {
                                                drawRect(brush = maskBrush, blendMode = BlendMode.DstIn)
                                            }
                                        }
                                    }
                                }
                        ) {
                            DockTabsLayer(
                                selectedTab = selectedTab,
                                peopleTabLabel = peopleTabLabel,
                                dimensions = dimensions,
                                pillAnimationSpec = if (isReducedMotion) snap() else pillAnimationSpec,
                                overridePillProgress = overridePillProgress,
                                isSpeedDialOpen = isSpeedDialOpen,
                                onToggleSpeedDial = onToggleSpeedDial,
                                onTabSelect = onTabSelect,
                                onTabDragProgressChanged = onTabDragProgressChanged,
                                onTabDragEnd = onTabDragEnd,
                                onTabDragReleaseVelocity = onTabDragReleaseVelocity,
                                profileMorphProgressProvider = profileMorphProgressProvider,
                                isDark = isDark,
                                isReducedMotion = isReducedMotion,
                                isInteractive = !isProfileEncounterMode && !isSpeedDialOpen
                            )
                        }

                        // Layer B: Incoming Profile Reminder Interior (center-aligned inside contracting capsule, blurs into focus)
                        val reminderClickModifier = if (isProfileEncounterMode) {
                            Modifier
                                .semantics {
                                    role = Role.Button
                                    contentDescription = reminderAccessibilityDescription
                                }
                                .clickable(
                                    interactionSource = reminderInteractionSource,
                                    indication = LocalIndication.current,
                                    onClick = {
                                        haptics.perform(SemanticHapticType.MODE_TOGGLE)
                                        if (isShowingSavedConfirmation || savedTransition.value > 0.01f) {
                                            savedConfirmJob?.cancel()
                                            savedConfirmJob = null
                                            isShowingSavedConfirmation = false
                                            reminderScope.launch {
                                                savedTransition.animateTo(
                                                    targetValue = 0f,
                                                    animationSpec = tween(
                                                        durationMillis = 120,
                                                        easing = MotionTokens.StrongEaseOut
                                                    )
                                                )
                                            }
                                        }
                                        if (!isReducedMotion) {
                                            isBellSwingActive = true
                                            bellAnimJob?.cancel()
                                            bellAnimJob = reminderScope.launch {
                                                bellRotation.animateTo(
                                                    targetValue = DockMotionConfig.PROFILE_REMINDER_RELEASE_BELL_SWING_DEG,
                                                    animationSpec = tween(
                                                        durationMillis = 90,
                                                        easing = MotionTokens.StrongEaseOut
                                                    )
                                                )
                                                bellRotation.animateTo(
                                                    targetValue = 0f,
                                                    animationSpec = spring(
                                                        dampingRatio = 0.55f,
                                                        stiffness = 480f
                                                    )
                                                )
                                                isBellSwingActive = false
                                            }
                                        }
                                        onProfileReminderClick()
                                    }
                                )
                        } else {
                            Modifier
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .then(reminderClickModifier),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier.graphicsLayer {
                                    val morphState = morphStateProvider()
                                    val contentScale = if (isReducedMotion) 1f else morphState.reminderPillScale
                                    alpha = morphState.reminderPillAlpha
                                    translationX = if (isReducedMotion) 0f else morphState.reminderPillSlideOffsetDp.dp.toPx()
                                    scaleX = contentScale
                                    scaleY = contentScale
                                    clip = false
                                    if (!isReducedMotion && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                        val blurPx = morphState.reminderPillBlurDp.dp.toPx()
                                        renderEffect = if (blurPx > 0.25f) {
                                            cachedDecalBlurEffect(blurPx)
                                        } else {
                                            null
                                        }
                                    }
                                },
                                contentAlignment = Alignment.Center
                            ) {
                                ProfileReminderPillContent(
                                    hasActiveReminders = pendingReminderCount > 0,
                                    savedTransitionProvider = { savedTransition.value },
                                    bellRotationProvider = { bellRotation.value },
                                    contentColor = reminderContentColor,
                                    surfaceCutoutColor = reminderSurfaceColor,
                                    activeDotColor = MaterialTheme.colorScheme.primary,
                                    isReducedMotion = isReducedMotion,
                                    labelStateProvider = {
                                        val s = morphStateProvider()
                                        Triple(s.reminderLabelRevealWeight, s.reminderLabelAlpha, s.reminderLabelSlideOffsetDp)
                                    }
                                )
                            }
                        }

                        // Speed Dial dimming scrim & tap-to-dismiss interceptor over the 3-tab navigation pill (ADR-0045)
                        if (!isProfileEncounterMode) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .drawBehind {
                                        val scrimAlpha = DockMotionConfig.calculateSpeedDialNavDimScrimAlpha(
                                            speedDialMorphProgressState.value
                                        )
                                        if (scrimAlpha > 0.001f) {
                                            drawRect(color = speedDialScrimColor.copy(alpha = scrimAlpha))
                                        }
                                    }
                                    .then(
                                        if (isSpeedDialVisualOpen) {
                                            Modifier
                                                .semantics {
                                                    role = Role.Button
                                                    contentDescription = "Close speed dial"
                                                }
                                                .clickable(
                                                    interactionSource = remember { MutableInteractionSource() },
                                                    indication = null,
                                                    onClick = onToggleSpeedDial
                                                )
                                        } else {
                                            Modifier
                                        }
                                    )
                            )
                        }
                    }

                    // Child 1: 100% Solid Opaque Right-Anchored '+' Pill (M3 rounded square -> circle on Speed Dial, ADR-0045)
                    Box(
                        modifier = Modifier
                            .graphicsLayer {
                                scaleX = actionPressScale
                                scaleY = actionPressScale
                                shadowElevation = DockMotionConfig.DOCK_SHADOW_ELEVATION_DP.dp.toPx()
                                ambientShadowColor = warmShadowAmbient
                                spotShadowColor = warmShadowSpot
                                shape = morphPillShape
                                clip = true
                            }
                            .background(primaryPillColor)
                            .then(fabBorderModifier)
                            .semantics {
                                role = Role.Button
                                contentDescription = when {
                                    isProfileEncounterMode -> DockMotionConfig.PROFILE_ENCOUNTER_PILL_LABEL
                                    isSpeedDialOpen -> "Close add menu"
                                    else -> "Add"
                                }
                            }
                            .clickable(
                                interactionSource = actionInteractionSource,
                                indication = LocalIndication.current,
                                onClick = {
                                    if (isProfileEncounterMode || profileMorphProgressProvider() >= 0.5f) {
                                        haptics.perform(SemanticHapticType.MODE_TOGGLE)
                                        onProfileEncounterClick()
                                    } else {
                                        onToggleSpeedDial()
                                    }
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        MorphActionPillContent(
                            speedDialMorphProgressProvider = { speedDialMorphProgressState.value },
                            profileMorphProgressProvider = profileMorphProgressProvider,
                            isProfileMorphReversing = isProfileMorphReversing,
                            dockWidthDp = dimensions.dockWidthDp.toFloat(),
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                },
                modifier = Modifier
                    .width(totalFootprintWidthDp.dp)
                    .height(DockMotionConfig.DOCK_HEIGHT_DP.dp)
            ) { measurables, constraints ->
                val morphState = morphStateProvider()
                val gapPx = DockMotionConfig.DOCK_FAB_GAP_DP.dp.roundToPx()
                val pillWidthPx = morphState.pillWidthDp.dp.roundToPx().coerceIn(1, constraints.maxWidth)
                val pillHeightPx = morphState.pillHeightDp.dp.roundToPx().coerceIn(1, constraints.maxHeight)
                val pillLeftPx = (constraints.maxWidth - pillWidthPx).coerceAtLeast(0)
                val leftCapsuleWidthPx = (pillLeftPx - gapPx).coerceIn(1, constraints.maxWidth)

                val leftCapsulePlaceable = measurables[0].measure(
                    Constraints.fixed(width = leftCapsuleWidthPx, height = pillHeightPx)
                )
                val actionPillPlaceable = measurables[1].measure(
                    Constraints.fixed(width = pillWidthPx, height = pillHeightPx)
                )
                val pillTopPx = ((constraints.maxHeight - pillHeightPx) / 2f).roundToInt()

                layout(constraints.maxWidth, constraints.maxHeight) {
                    leftCapsulePlaceable.placeRelative(0, pillTopPx)
                    actionPillPlaceable.placeRelative(pillLeftPx, pillTopPx)
                }
            }
        }
    }
}

@Composable
private fun MorphActionPillContent(
    speedDialMorphProgressProvider: () -> Float,
    profileMorphProgressProvider: () -> Float,
    isProfileMorphReversing: () -> Boolean,
    dockWidthDp: Float,
    contentColor: Color
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = HelloIcons.Plus,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier
                .size(24.dp)
                .graphicsLayer {
                    val progress = profileMorphProgressProvider().coerceIn(0f, 1f)
                    val state = DockMotionConfig.calculateProfileMorphState(
                        progress = progress,
                        dockWidthDp = dockWidthDp,
                        isReversing = isProfileMorphReversing()
                    )
                    val scale = state.plusIconSizeDp / 24f
                    scaleX = scale
                    scaleY = scale
                    rotationZ = (45f * speedDialMorphProgressProvider().coerceIn(0f, 1f)) * (1f - progress)
                }
        )

        FeatheredRevealLabel(
            text = DockMotionConfig.PROFILE_ENCOUNTER_PILL_LABEL,
            spacerWidthDp = 8f,
            contentColor = contentColor,
            stateProvider = {
                val state = DockMotionConfig.calculateProfileMorphState(
                    progress = profileMorphProgressProvider(),
                    dockWidthDp = dockWidthDp,
                    isReversing = isProfileMorphReversing()
                )
                Triple(state.labelRevealWeight, state.labelAlpha, state.labelSlideOffsetDp)
            }
        )
    }
}

@Composable
private fun FeatheredRevealLabel(
    text: String,
    spacerWidthDp: Float,
    contentColor: Color,
    stateProvider: () -> Triple<Float, Float, Float>
) {
    Layout(
        content = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.graphicsLayer {
                    val (_, labelAlpha, slideOffsetDp) = stateProvider()
                    alpha = labelAlpha
                    translationX = slideOffsetDp.dp.toPx()
                }
            ) {
                Spacer(modifier = Modifier.width(spacerWidthDp.dp))
                Text(
                    text = text,
                    maxLines = 1,
                    softWrap = false,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = contentColor
                )
            }
        },
        modifier = Modifier
            .graphicsLayer {
                compositingStrategy = if (shouldUseOffscreenFeatherLayer(stateProvider().first)) {
                    CompositingStrategy.Offscreen
                } else {
                    CompositingStrategy.Auto
                }
                clip = true
            }
            .drawWithCache {
                val featherBrush = if (size.width > 1f) {
                    val featherPx = DockMotionConfig.PROFILE_MORPH_LABEL_FEATHER_DP.dp.toPx()
                        .coerceAtMost(size.width * 0.6f)
                    val fadeStart = ((size.width - featherPx) / size.width).coerceIn(0f, 1f)
                    Brush.horizontalGradient(
                        colorStops = arrayOf(
                            0.0f to Color.Black,
                            fadeStart to Color.Black,
                            1.0f to Color.Transparent
                        ),
                        startX = 0f,
                        endX = size.width
                    )
                } else null
                onDrawWithContent {
                    drawContent()
                    val revealWeight = stateProvider().first
                    if (shouldUseOffscreenFeatherLayer(revealWeight) && featherBrush != null) {
                        drawRect(brush = featherBrush, blendMode = BlendMode.DstIn)
                    }
                }
            }
    ) { measurables, constraints ->
        val placeable = measurables[0].measure(
            constraints.copy(minWidth = 0, maxWidth = Constraints.Infinity)
        )
        val revealWeight = stateProvider().first
        val revealedWidth = (placeable.width * revealWeight).roundToInt()
        layout(revealedWidth, placeable.height) {
            if (revealedWidth > 0) {
                placeable.place(0, 0)
            }
        }
    }
}

@Composable
private fun ProfileReminderPillContent(
    hasActiveReminders: Boolean,
    savedTransitionProvider: () -> Float,
    bellRotationProvider: () -> Float,
    contentColor: Color,
    surfaceCutoutColor: Color,
    activeDotColor: Color,
    isReducedMotion: Boolean,
    labelStateProvider: () -> Triple<Float, Float, Float> = { Triple(1f, 1f, 0f) }
) {
    val activeProgressState = animateFloatAsState(
        targetValue = if (hasActiveReminders) 1f else 0f,
        animationSpec = tween(
            durationMillis = if (isReducedMotion) 120 else 180,
            easing = MotionTokens.StrongEaseOut
        ),
        label = "profileReminderActiveProgress"
    )
    val showRemind by remember(savedTransitionProvider) {
        derivedStateOf {
            val t = savedTransitionProvider().coerceIn(0f, 1f)
            (1f - (t * 1.25f)).coerceIn(0f, 1f) > 0.001f
        }
    }
    val showSaved by remember(savedTransitionProvider) {
        derivedStateOf {
            val t = savedTransitionProvider().coerceIn(0f, 1f)
            ((t - 0.15f) / 0.85f).coerceIn(0f, 1f) > 0.001f
        }
    }
    val showOutlineBell by remember {
        derivedStateOf { activeProgressState.value < 0.999f }
    }
    val showFilledBell by remember {
        derivedStateOf { activeProgressState.value > 0.001f }
    }

    Box(contentAlignment = Alignment.Center) {
        if (showRemind) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.graphicsLayer {
                    val t = savedTransitionProvider().coerceIn(0f, 1f)
                    val remindAlpha = (1f - (t * 1.25f)).coerceIn(0f, 1f)
                    val remindScale = if (isReducedMotion) 1f else (1f - 0.06f * t)
                    alpha = remindAlpha
                    scaleX = remindScale
                    scaleY = remindScale
                    clip = false
                    if (!isReducedMotion && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        val swapBlurDp = DockMotionConfig.PROFILE_REMINDER_CONTENT_SWAP_BLUR_DP * sin(t * PI).toFloat()
                        val blurPx = swapBlurDp.dp.toPx()
                        renderEffect = if (blurPx > 0.2f) {
                            cachedDecalBlurEffect(blurPx)
                        } else {
                            null
                        }
                    }
                }
            ) {
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .graphicsLayer {
                            transformOrigin = TransformOrigin(0.5f, 0.15f)
                            rotationZ = if (isReducedMotion) 0f else bellRotationProvider()
                            clip = false
                        },
                    contentAlignment = Alignment.Center
                ) {
                    if (showOutlineBell) {
                        Icon(
                            imageVector = HelloIcons.Bell,
                            contentDescription = null,
                            tint = contentColor,
                            modifier = Modifier
                                .size(20.dp)
                                .graphicsLayer {
                                    val activeProgress = activeProgressState.value
                                    val outlineScale = if (isReducedMotion) 1f else (1f - 0.06f * activeProgress)
                                    alpha = (1f - activeProgress).coerceIn(0f, 1f)
                                    scaleX = outlineScale
                                    scaleY = outlineScale
                                    clip = false
                                    if (!isReducedMotion && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                        val bellSwapBlurDp = DockMotionConfig.PROFILE_REMINDER_CONTENT_SWAP_BLUR_DP * sin(activeProgress * PI).toFloat()
                                        val blurPx = bellSwapBlurDp.dp.toPx()
                                        renderEffect = if (blurPx > 0.2f) {
                                            cachedDecalBlurEffect(blurPx)
                                        } else {
                                            null
                                        }
                                    }
                                }
                        )
                    }
                    if (showFilledBell) {
                        Icon(
                            imageVector = HelloIcons.BellRing,
                            contentDescription = null,
                            tint = contentColor,
                            modifier = Modifier
                                .size(20.dp)
                                .graphicsLayer {
                                    val activeProgress = activeProgressState.value
                                    val filledScale = if (isReducedMotion) 1f else (0.94f + 0.06f * activeProgress)
                                    alpha = activeProgress.coerceIn(0f, 1f)
                                    scaleX = filledScale
                                    scaleY = filledScale
                                    clip = false
                                    if (!isReducedMotion && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                        val bellSwapBlurDp = DockMotionConfig.PROFILE_REMINDER_CONTENT_SWAP_BLUR_DP * sin(activeProgress * PI).toFloat()
                                        val blurPx = bellSwapBlurDp.dp.toPx()
                                        renderEffect = if (blurPx > 0.2f) {
                                            cachedDecalBlurEffect(blurPx)
                                        } else {
                                            null
                                        }
                                    }
                                }
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .offset(x = 1.dp, y = (-1).dp)
                                .size(9.dp)
                                .graphicsLayer {
                                    val activeProgress = activeProgressState.value
                                    val dotScale = if (isReducedMotion) 1f else (0.85f + 0.15f * activeProgress)
                                    alpha = activeProgress.coerceIn(0f, 1f)
                                    scaleX = dotScale
                                    scaleY = dotScale
                                }
                                .background(surfaceCutoutColor, CircleShape)
                                .padding(1.5.dp)
                                .background(activeDotColor, CircleShape)
                        )
                    }
                }
                FeatheredRevealLabel(
                    text = DockMotionConfig.PROFILE_REMINDER_PILL_LABEL,
                    spacerWidthDp = 6f,
                    contentColor = contentColor,
                    stateProvider = labelStateProvider
                )
            }
        }

        if (showSaved) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.graphicsLayer {
                    val t = savedTransitionProvider().coerceIn(0f, 1f)
                    val savedAlpha = ((t - 0.15f) / 0.85f).coerceIn(0f, 1f)
                    val savedScale = if (isReducedMotion) 1f else (0.94f + 0.06f * t)
                    alpha = savedAlpha
                    scaleX = savedScale
                    scaleY = savedScale
                    clip = false
                    if (!isReducedMotion && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        val swapBlurDp = DockMotionConfig.PROFILE_REMINDER_CONTENT_SWAP_BLUR_DP * sin(t * PI).toFloat()
                        val blurPx = swapBlurDp.dp.toPx()
                        renderEffect = if (blurPx > 0.2f) {
                            cachedDecalBlurEffect(blurPx)
                        } else {
                            null
                        }
                    }
                }
            ) {
                Icon(
                    imageVector = HelloIcons.Check,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = DockMotionConfig.PROFILE_REMINDER_SAVED_LABEL,
                    maxLines = 1,
                    softWrap = false,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = contentColor
                )
            }
        }
    }
}

@Composable
private fun DockTabsLayer(
    selectedTab: HomeNavTab,
    peopleTabLabel: String,
    dimensions: ThreeTabDockDimensions,
    pillAnimationSpec: AnimationSpec<Float>,
    overridePillProgress: Float?,
    isSpeedDialOpen: Boolean,
    onToggleSpeedDial: () -> Unit,
    onTabSelect: (HomeNavTab) -> Unit,
    onTabDragProgressChanged: (Float?) -> Unit = {},
    onTabDragEnd: (HomeNavTab?) -> Unit = {},
    onTabDragReleaseVelocity: (Float) -> Unit = {},
    profileMorphProgressProvider: () -> Float = { 0f },
    isDark: Boolean = com.example.hello.ui.theme.LocalIsDarkTheme.current,
    isReducedMotion: Boolean = LocalReducedMotion.current,
    isInteractive: Boolean = true
) {
    val haptics = LocalHelloHaptics.current
    val coroutineScope = rememberCoroutineScope()
    val targetProgress = DockMotionConfig.tabToProgress(selectedTab)
    var lastStableTab by remember { mutableStateOf(selectedTab) }
    var previousTab by remember { mutableStateOf(selectedTab) }
    if (lastStableTab != selectedTab) {
        previousTab = lastStableTab
        lastStableTab = selectedTab
    }

    var isDragging by remember { mutableStateOf(false) }
    var pressedTab by remember { mutableStateOf<HomeNavTab?>(null) }
    var wasDragTransition by remember { mutableStateOf(false) }
    var pendingReleaseVelocity by remember { mutableStateOf<Float?>(null) }

    val pillAnimatable = remember { Animatable(targetProgress) }
    LaunchedEffect(overridePillProgress) {
        if (overridePillProgress != null) {
            pressedTab = null
            if (isDragging) {
                isDragging = false
                onTabDragEnd(null)
            }
            pendingReleaseVelocity = null
            wasDragTransition = false
            pillAnimatable.snapTo(overridePillProgress.coerceIn(0f, 2f))
        }
    }
    LaunchedEffect(isInteractive) {
        if (!isInteractive) {
            pressedTab = null
        }
    }
    LaunchedEffect(targetProgress, overridePillProgress, isDragging, pillAnimationSpec, isReducedMotion) {
        if (overridePillProgress == null && !isDragging) {
            val handoffVelocity = pendingReleaseVelocity
            pendingReleaseVelocity = null
            if (pillAnimatable.value != targetProgress ||
                pillAnimatable.targetValue != targetProgress ||
                (handoffVelocity != null && kotlin.math.abs(handoffVelocity) > 0.001f)
            ) {
                if (isReducedMotion) {
                    pillAnimatable.snapTo(targetProgress)
                } else if (handoffVelocity != null) {
                    pillAnimatable.animateTo(
                        targetValue = targetProgress,
                        animationSpec = pillAnimationSpec,
                        initialVelocity = handoffVelocity
                    )
                } else {
                    // Omit initialVelocity on tap so mid-flight interruptions preserve live Animatable.velocity
                    pillAnimatable.animateTo(
                        targetValue = targetProgress,
                        animationSpec = pillAnimationSpec
                    )
                }
            }
            previousTab = selectedTab
            wasDragTransition = false
        }
    }
    val pillProgressState = pillAnimatable.asState()
    val transitionFromTab = if (overridePillProgress != null) selectedTab else previousTab
    val transitionToTab = if (overridePillProgress != null) HomeNavTab.HOME else selectedTab

    val isActivePillPressedOrDragged = isDragging || (pressedTab != null && pressedTab == selectedTab)
    val pillDragScaleState = animateFloatAsState(
        targetValue = if (isActivePillPressedOrDragged && !isReducedMotion) DockMotionConfig.PILL_DRAG_SCALE else 1f,
        animationSpec = if (isReducedMotion) {
            snap()
        } else if (isActivePillPressedOrDragged) {
            tween(durationMillis = DockMotionConfig.TAB_PRESS_IN_DURATION_MS, easing = MotionTokens.StrongEaseOut)
        } else {
            tween(durationMillis = DockMotionConfig.TAB_PRESS_RELEASE_DURATION_MS, easing = MotionTokens.StrongEaseOut)
        },
        label = "dockPillDragScale"
    )
    val pillShadowElevationState = animateFloatAsState(
        targetValue = if (isDragging && !isReducedMotion) {
            DockMotionConfig.PILL_DRAG_SHADOW_ELEVATION_DP
        } else {
            DockMotionConfig.PILL_REST_SHADOW_ELEVATION_DP
        },
        animationSpec = if (isReducedMotion) snap() else tween(durationMillis = 140, easing = MotionTokens.StrongEaseOut),
        label = "dockPillShadowElevation"
    )

    val latestSelectedTab by rememberUpdatedState(selectedTab)
    val latestOverridePillProgress by rememberUpdatedState(overridePillProgress)
    val latestIsSpeedDialOpen by rememberUpdatedState(isSpeedDialOpen)
    val latestOnToggleSpeedDial by rememberUpdatedState(onToggleSpeedDial)
    val latestOnTabSelect by rememberUpdatedState(onTabSelect)
    val latestOnTabDragProgress by rememberUpdatedState(onTabDragProgressChanged)
    val latestOnTabDragEnd by rememberUpdatedState(onTabDragEnd)
    val latestOnTabDragReleaseVelocity by rememberUpdatedState(onTabDragReleaseVelocity)
    val latestHaptics by rememberUpdatedState(haptics)
    val latestIsInteractive by rememberUpdatedState(isInteractive)
    val latestProfileMorphProvider by rememberUpdatedState(profileMorphProgressProvider)

    val (touchSlot0WidthDp, touchSlot1WidthDp, touchSlot2WidthDp) = remember(dimensions, selectedTab) {
        DockMotionConfig.calculateThreeTabOpticalSlotWidths(
            dimensions = dimensions,
            progress = DockMotionConfig.tabToProgress(selectedTab)
        )
    }
    val pillColor = MaterialTheme.colorScheme.secondaryContainer
    val pillShadowAmbient = if (isDark) DockMotionConfig.PILL_SUBTLE_SHADOW_AMBIENT_DARK else DockMotionConfig.PILL_SUBTLE_SHADOW_AMBIENT
    val pillShadowSpot = if (isDark) DockMotionConfig.PILL_SUBTLE_SHADOW_SPOT_DARK else DockMotionConfig.PILL_SUBTLE_SHADOW_SPOT
    val pillHeightDp = (DockMotionConfig.DOCK_HEIGHT_DP - DockMotionConfig.PILL_VERTICAL_PADDING_DP * 2).dp

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = DockMotionConfig.PILL_HORIZONTAL_INSET_DP.dp)
            .pointerInput(isInteractive, isReducedMotion, dimensions) {
                if (!isInteractive) return@pointerInput
                val densityScale = 1.dp.toPx()
                val avgTabTravelPx = DockMotionConfig.calculateAverageTabTravelDistance(dimensions, densityScale)
                val flickThresholdPxPerSec = DockMotionConfig.PILL_DRAG_FLICK_VELOCITY_DP_PER_SEC.dp.toPx()
                val touchSlop = viewConfiguration.touchSlop

                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    if (latestOverridePillProgress != null || latestProfileMorphProvider() > 0.01f) {
                        return@awaitEachGesture
                    }

                    val startTab = latestSelectedTab
                    val startProgress = pillAnimatable.value.coerceIn(0f, 2f)
                    val downX = down.position.x
                    val startedInsidePill = DockMotionConfig.isPointInsidePill(
                        trackX = downX,
                        dimensions = dimensions,
                        progress = startProgress,
                        scale = densityScale
                    )
                    val grabOffset = DockMotionConfig.calculateDragGrabOffset(
                        downX = downX,
                        dimensions = dimensions,
                        currentProgress = startProgress,
                        scale = densityScale
                    )
                    val tappedTab = DockMotionConfig.hitTestThreeTabSlot(
                        trackX = downX,
                        dimensions = dimensions,
                        selectedTab = startTab,
                        scale = densityScale
                    )
                    pressedTab = tappedTab

                    var isDraggingGesture = false
                    var hasCaughtUpToThumb = startedInsidePill
                    var lastHoveredTab = startTab
                    var lastTargetProgress = startProgress
                    val velocityTracker = VelocityTracker()
                    velocityTracker.addPosition(down.uptimeMillis, down.position)
                    var pullJob: Job? = null

                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break

                            if (latestOverridePillProgress != null ||
                                !latestIsInteractive ||
                                latestProfileMorphProvider() > 0.01f
                            ) {
                                break
                            }

                            if (!change.pressed) {
                                pressedTab = null
                                if (isDraggingGesture) {
                                    change.consume()
                                    pullJob?.cancel()
                                    val velocityX = velocityTracker.calculateVelocity().x
                                    val normalizedVel = DockMotionConfig.normalizeDockVelocity(
                                        velocityPxPerSec = velocityX,
                                        inactiveSlotWidthPx = avgTabTravelPx
                                    )
                                    val targetTab = DockMotionConfig.resolveDragReleaseTabWithMomentum(
                                        progress = lastTargetProgress,
                                        startTab = startTab,
                                        velocityPxPerSec = velocityX,
                                        inactiveSlotWidthPx = avgTabTravelPx,
                                        flickThresholdPxPerSec = flickThresholdPxPerSec
                                    )
                                    pendingReleaseVelocity = if (isReducedMotion) null else normalizedVel
                                    isDragging = false
                                    latestOnTabDragReleaseVelocity(if (isReducedMotion) 0f else normalizedVel)
                                    latestOnTabDragEnd(targetTab)
                                    if (targetTab != latestSelectedTab) {
                                        latestOnTabSelect(targetTab)
                                    }
                                } else if (!change.isConsumed) {
                                    change.consume()
                                    wasDragTransition = false
                                    pendingReleaseVelocity = null
                                    if (latestIsSpeedDialOpen) {
                                        latestOnToggleSpeedDial()
                                    }
                                    latestOnTabSelect(tappedTab)
                                }
                                break
                            }

                            velocityTracker.addPosition(change.uptimeMillis, change.position)
                            val totalDx = change.position.x - downX

                            if (!isDraggingGesture && kotlin.math.abs(totalDx) >= touchSlop) {
                                pressedTab = null
                                isDraggingGesture = true
                                isDragging = true
                                wasDragTransition = true
                                pendingReleaseVelocity = null
                                if (latestIsSpeedDialOpen) {
                                    latestOnToggleSpeedDial()
                                }
                                lastHoveredTab = DockMotionConfig.progressToNearestTab(pillAnimatable.value)
                            }

                            if (isDraggingGesture) {
                                change.consume()
                                val desiredCenter = if (startedInsidePill) {
                                    change.position.x - grabOffset
                                } else {
                                    change.position.x
                                }
                                val rawProgress = DockMotionConfig.calculateDragProgressFromCenter(
                                    centerX = desiredCenter,
                                    dimensions = dimensions,
                                    scale = densityScale
                                )
                                lastTargetProgress = rawProgress

                                if (isReducedMotion) {
                                    val snappedTab = DockMotionConfig.progressToNearestTab(rawProgress)
                                    val snappedProgress = DockMotionConfig.tabToProgress(snappedTab)
                                    if (snappedTab != lastHoveredTab) {
                                        lastHoveredTab = snappedTab
                                        latestHaptics.perform(SemanticHapticType.MODE_TOGGLE)
                                    }
                                    latestOnTabDragProgress(snappedProgress)
                                    coroutineScope.launch {
                                        pillAnimatable.snapTo(snappedProgress)
                                    }
                                } else if (!hasCaughtUpToThumb &&
                                    kotlin.math.abs(pillAnimatable.value - rawProgress) > DockMotionConfig.PILL_DRAG_CATCH_UP_THRESHOLD
                                ) {
                                    pullJob?.cancel()
                                    pullJob = coroutineScope.launch {
                                        pillAnimatable.animateTo(
                                            targetValue = rawProgress,
                                            animationSpec = tween(
                                                durationMillis = DockMotionConfig.PILL_DRAG_INACTIVE_PULL_DURATION_MS,
                                                easing = MotionTokens.StrongEaseOut
                                            )
                                        ) {
                                            val currentP = value.coerceIn(0f, 2f)
                                            latestOnTabDragProgress(currentP)
                                            val hovered = DockMotionConfig.progressToNearestTab(currentP)
                                            if (hovered != lastHoveredTab) {
                                                lastHoveredTab = hovered
                                                latestHaptics.perform(SemanticHapticType.MODE_TOGGLE)
                                            }
                                        }
                                        if (kotlin.math.abs(pillAnimatable.value - lastTargetProgress) <= DockMotionConfig.PILL_DRAG_CATCH_UP_THRESHOLD) {
                                            hasCaughtUpToThumb = true
                                        }
                                    }
                                } else {
                                    hasCaughtUpToThumb = true
                                    pullJob?.cancel()
                                    val hovered = DockMotionConfig.progressToNearestTab(rawProgress)
                                    if (hovered != lastHoveredTab) {
                                        lastHoveredTab = hovered
                                        latestHaptics.perform(SemanticHapticType.MODE_TOGGLE)
                                    }
                                    latestOnTabDragProgress(rawProgress)
                                    coroutineScope.launch {
                                        pillAnimatable.snapTo(rawProgress)
                                    }
                                }
                            }
                        }
                    } finally {
                        pullJob?.cancel()
                        pressedTab = null
                        if (isDragging) {
                            isDragging = false
                            latestOnTabDragEnd(null)
                        }
                    }
                }
            }
    ) {
        val expandMiddleTab = isDragging || wasDragTransition ||
            transitionFromTab == HomeNavTab.PEOPLE ||
            transitionToTab == HomeNavTab.PEOPLE

        // Sliding Optical Selection Pill: morphs smoothly across per-tab optical widths (Home/People/Timeline)
        // inside a 1-child Layout so CircleShape caps stay crisp with zero recomposition and hardware shadow.
        Layout(
            content = {
                Box(
                    modifier = Modifier
                        .graphicsLayer {
                            val gripScale = pillDragScaleState.value
                            scaleX = gripScale
                            scaleY = gripScale
                            shadowElevation = pillShadowElevationState.value.dp.toPx()
                            ambientShadowColor = pillShadowAmbient
                            spotShadowColor = pillShadowSpot
                            shape = CircleShape
                            clip = true
                        }
                        .background(pillColor)
                )
            },
            modifier = Modifier.fillMaxSize()
        ) { measurables, constraints ->
            val progress = pillProgressState.value.coerceIn(0f, 2f)
            val densityScale = 1.dp.toPx()
            val (left, right) = DockMotionConfig.calculateThreeTabOpticalPillBounds(
                dimensions = dimensions,
                progress = progress,
                scale = densityScale,
                includeMiddleTab = expandMiddleTab
            )
            val pillWidthPx = (right - left).roundToInt().coerceIn(1, constraints.maxWidth)
            val pillHeightPx = pillHeightDp.roundToPx().coerceIn(1, constraints.maxHeight)
            val placeable = measurables[0].measure(Constraints.fixed(pillWidthPx, pillHeightPx))
            val topPx = ((constraints.maxHeight - pillHeightPx) / 2f).roundToInt()
            layout(constraints.maxWidth, constraints.maxHeight) {
                placeable.place(left.roundToInt(), topPx)
            }
        }

        // Foreground Single TabsRow (per-tab optical active pill + icon-only inactive slots)
        TabsRow(
            peopleLabel = peopleTabLabel,
            dimensions = dimensions,
            pillProgressProvider = { pillProgressState.value },
            fromTab = transitionFromTab,
            toTab = transitionToTab,
            selectedTab = selectedTab,
            pressedTab = pressedTab,
            includeMiddleTab = isDragging || wasDragTransition
        )

        // Accessibility & Semantic Tab Layer (48dp+ accessible touch target; pointer input handled by dock track)
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(touchSlot0WidthDp.dp)
                    .fillMaxHeight()
                    .clip(DOCK_TAB_SLOT_SHAPE)
                    .semantics {
                        role = Role.Tab
                        contentDescription = resolveDockTabAccessibilityLabel(HomeNavTab.HOME, peopleTabLabel)
                        selected = selectedTab == HomeNavTab.HOME
                        if (isInteractive) {
                            onClick {
                                wasDragTransition = false
                                if (isSpeedDialOpen) {
                                    onToggleSpeedDial()
                                }
                                onTabSelect(HomeNavTab.HOME)
                                true
                            }
                        }
                    }
            )
            Box(
                modifier = Modifier
                    .width(touchSlot1WidthDp.dp)
                    .fillMaxHeight()
                    .clip(DOCK_TAB_SLOT_SHAPE)
                    .semantics {
                        role = Role.Tab
                        contentDescription = resolveDockTabAccessibilityLabel(HomeNavTab.PEOPLE, peopleTabLabel)
                        selected = selectedTab == HomeNavTab.PEOPLE
                        if (isInteractive) {
                            onClick {
                                wasDragTransition = false
                                if (isSpeedDialOpen) {
                                    onToggleSpeedDial()
                                }
                                onTabSelect(HomeNavTab.PEOPLE)
                                true
                            }
                        }
                    }
            )
            Box(
                modifier = Modifier
                    .width(touchSlot2WidthDp.dp)
                    .fillMaxHeight()
                    .clip(DOCK_TAB_SLOT_SHAPE)
                    .semantics {
                        role = Role.Tab
                        contentDescription = resolveDockTabAccessibilityLabel(HomeNavTab.TIMELINE, peopleTabLabel)
                        selected = selectedTab == HomeNavTab.TIMELINE
                        if (isInteractive) {
                            onClick {
                                wasDragTransition = false
                                if (isSpeedDialOpen) {
                                    onToggleSpeedDial()
                                }
                                onTabSelect(HomeNavTab.TIMELINE)
                                true
                            }
                        }
                    }
            )
        }
    }
}

@Composable
private fun TabsRow(
    peopleLabel: String = "People",
    dimensions: ThreeTabDockDimensions,
    pillProgressProvider: () -> Float,
    fromTab: HomeNavTab,
    toTab: HomeNavTab,
    selectedTab: HomeNavTab,
    pressedTab: HomeNavTab? = null,
    includeMiddleTab: Boolean = false,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val densityScale = with(density) { 1.dp.toPx() }
    val weightsProvider: () -> Triple<Float, Float, Float> = {
        DockMotionConfig.resolveThreeTabLabelWeights(
            progress = pillProgressProvider(),
            fromTab = fromTab,
            toTab = toTab,
            includeMiddleTab = includeMiddleTab
        )
    }

    Layout(
        content = {
            // Slot 0 (Home)
            Box(
                modifier = Modifier.fillMaxHeight(),
                contentAlignment = Alignment.Center
            ) {
                NavTabItemContent(
                    tab = HomeNavTab.HOME,
                    customLabel = null,
                    selectionWeightProvider = { weightsProvider().first },
                    isPressed = pressedTab == HomeNavTab.HOME,
                    isSelected = selectedTab == HomeNavTab.HOME
                )
            }

            // Slot 1 (Relationship / People Tab)
            Box(
                modifier = Modifier.fillMaxHeight(),
                contentAlignment = Alignment.Center
            ) {
                NavTabItemContent(
                    tab = HomeNavTab.PEOPLE,
                    customLabel = peopleLabel,
                    selectionWeightProvider = { weightsProvider().second },
                    isPressed = pressedTab == HomeNavTab.PEOPLE,
                    isSelected = selectedTab == HomeNavTab.PEOPLE
                )
            }

            // Slot 2 (Timeline)
            Box(
                modifier = Modifier.fillMaxHeight(),
                contentAlignment = Alignment.Center
            ) {
                NavTabItemContent(
                    tab = HomeNavTab.TIMELINE,
                    customLabel = null,
                    selectionWeightProvider = { weightsProvider().third },
                    isPressed = pressedTab == HomeNavTab.TIMELINE,
                    isSelected = selectedTab == HomeNavTab.TIMELINE
                )
            }
        },
        modifier = modifier.fillMaxSize()
    ) { measurables, constraints ->
        val progress = pillProgressProvider().coerceIn(0f, 2f)
        val expandMiddle = includeMiddleTab || fromTab == HomeNavTab.PEOPLE || toTab == HomeNavTab.PEOPLE
        val (slot0Px, slot1Px, _) = DockMotionConfig.calculateThreeTabOpticalSlotWidths(
            dimensions = dimensions,
            progress = progress,
            scale = densityScale,
            includeMiddleTab = expandMiddle
        )
        val width0 = slot0Px.roundToInt().coerceIn(0, constraints.maxWidth)
        val width1 = slot1Px.roundToInt().coerceIn(0, (constraints.maxWidth - width0).coerceAtLeast(0))
        val width2 = (constraints.maxWidth - width0 - width1).coerceAtLeast(0)

        val placeable0 = measurables[0].measure(
            Constraints.fixed(width0, constraints.maxHeight)
        )
        val placeable1 = measurables[1].measure(
            Constraints.fixed(width1, constraints.maxHeight)
        )
        val placeable2 = measurables[2].measure(
            Constraints.fixed(width2, constraints.maxHeight)
        )

        layout(constraints.maxWidth, constraints.maxHeight) {
            placeable0.place(0, 0)
            placeable1.place(width0, 0)
            placeable2.place(width0 + width1, 0)
        }
    }
}

@Composable
private fun NavTabItemContent(
    tab: HomeNavTab,
    customLabel: String?,
    selectionWeightProvider: () -> Float,
    isPressed: Boolean = false,
    isSelected: Boolean = false,
    modifier: Modifier = Modifier
) {
    val isReducedMotion = LocalReducedMotion.current
    val pressScaleState = animateFloatAsState(
        targetValue = DockMotionConfig.resolveTabPressTargetScale(
            isPressed = isPressed,
            isSelected = isSelected,
            isReducedMotion = isReducedMotion
        ),
        animationSpec = if (isReducedMotion) {
            snap()
        } else if (isPressed) {
            tween(durationMillis = DockMotionConfig.TAB_PRESS_IN_DURATION_MS, easing = MotionTokens.StrongEaseOut)
        } else {
            tween(durationMillis = DockMotionConfig.TAB_PRESS_RELEASE_DURATION_MS, easing = MotionTokens.StrongEaseOut)
        },
        label = "dockTabPressScale_${tab.name}"
    )
    val displayLabel = customLabel ?: tab.label
    val inactiveColor = MaterialTheme.colorScheme.onSurfaceVariant
    val activeColor = MaterialTheme.colorScheme.onSecondaryContainer
    val outlinedIcon = remember(tab) { DockMotionConfig.tabOutlinedIcon(tab) }
    val filledIcon = remember(tab) { DockMotionConfig.tabFilledIcon(tab) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.graphicsLayer {
                val s = pressScaleState.value
                scaleX = s
                scaleY = s
            }
        ) {
            // Draw-phase crossfade + micro-scale between Outlined & Filled icons (zero per-frame recompositions)
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .aspectRatio(1f),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = outlinedIcon,
                    contentDescription = null,
                    tint = inactiveColor,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val w = selectionWeightProvider().coerceIn(0f, 1f)
                            alpha = 1f - DockMotionConfig.calculateTabIconCrossfadeAlpha(w)
                            val s = DockMotionConfig.calculateTabOutlinedIconScale(w, isReducedMotion)
                            scaleX = s
                            scaleY = s
                        }
                )
                Icon(
                    imageVector = filledIcon,
                    contentDescription = null,
                    tint = activeColor,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val w = selectionWeightProvider().coerceIn(0f, 1f)
                            alpha = DockMotionConfig.calculateTabIconCrossfadeAlpha(w)
                            val s = DockMotionConfig.calculateTabFilledIconScale(w, isReducedMotion)
                            scaleX = s
                            scaleY = s
                        }
                )
            }

            Layout(
                content = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.graphicsLayer {
                            val w = selectionWeightProvider().coerceIn(0f, 1f)
                            alpha = DockMotionConfig.calculateTabLabelRevealAlpha(w)
                            translationX = DockMotionConfig.calculateTabLabelSlideOffsetDp(w, isReducedMotion).dp.toPx()
                        }
                    ) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = displayLabel,
                            maxLines = 1,
                            softWrap = false,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = activeColor
                        )
                    }
                },
                modifier = Modifier.clipToBounds()
            ) { measurables, constraints ->
                val placeable = measurables[0].measure(
                    constraints.copy(minWidth = 0, maxWidth = Constraints.Infinity)
                )
                val w = selectionWeightProvider().coerceIn(0f, 1f)
                val revealedWidth = (placeable.width * w).roundToInt()
                layout(revealedWidth, placeable.height) {
                    if (revealedWidth > 0) {
                        placeable.place(0, 0)
                    }
                }
            }
        }
    }
}

@Composable
private fun SpeedDialChip(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val chipPadding = OpticalGeometry.iconLabelPillPadding(
        verticalPadding = 0.dp,
        horizontalPadding = DockMotionConfig.SPEED_DIAL_CHIP_HORIZONTAL_PADDING_DP.dp,
        pillHeight = DockMotionConfig.SPEED_DIAL_CHIP_HEIGHT_DP.dp,
        iconSize = 22.dp,
        cornerRadius = DockMotionConfig.SPEED_DIAL_CHIP_CORNER_RADIUS_DP.dp,
        contentHeight = 20.dp
    )
    Surface(
        onClick = onClick,
        modifier = modifier
            .wrapContentWidth(Alignment.End)
            .height(DockMotionConfig.SPEED_DIAL_CHIP_HEIGHT_DP.dp),
        shape = RoundedCornerShape(DockMotionConfig.SPEED_DIAL_CHIP_CORNER_RADIUS_DP.dp),
        color = DockMotionConfig.resolveDockSurfaceColor(MaterialTheme.colorScheme),
        tonalElevation = 0.dp
    ) {
        Row(
            modifier = Modifier
                .padding(chipPadding)
                .fillMaxHeight(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.End
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                    .size(22.dp)
                    .aspectRatio(1f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.SemiBold
                ),
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Preview(name = "Speed Dial Chip Preview", showBackground = true)
@Composable
private fun SpeedDialChipPreview() {
    HelloTheme {
        SpeedDialChip(
            label = "Add Contact",
            icon = HelloIcons.UserPlus,
            onClick = {}
        )
    }
}

@Preview(name = "Profile Morph: 0.0 Root Dock", showBackground = true, widthDp = 390)
@Composable
private fun ProfileMorphRootDockPreview() {
    HelloTheme {
        HomeFloatingBottomDock(
            selectedTab = HomeNavTab.PEOPLE,
            onTabSelect = {},
            isSpeedDialOpen = false,
            onToggleSpeedDial = {},
            onSpeedDialAction = {},
            profileMorphProgressProvider = { 0f },
            isProfileEncounterMode = false
        )
    }
}

@Preview(name = "Profile Morph: 0.16 Liquid Bridge", showBackground = true, widthDp = 390)
@Composable
private fun ProfileMorphLiquidBridgePreview() {
    HelloTheme {
        HomeFloatingBottomDock(
            selectedTab = HomeNavTab.PEOPLE,
            onTabSelect = {},
            isSpeedDialOpen = false,
            onToggleSpeedDial = {},
            onSpeedDialAction = {},
            profileMorphProgressProvider = { 0.16f },
            isProfileEncounterMode = true
        )
    }
}

@Preview(name = "Profile Morph: 0.52 Right-to-Left Swallow", showBackground = true, widthDp = 390)
@Composable
private fun ProfileMorphSwallowPreview() {
    HelloTheme {
        HomeFloatingBottomDock(
            selectedTab = HomeNavTab.PEOPLE,
            onTabSelect = {},
            isSpeedDialOpen = false,
            onToggleSpeedDial = {},
            onSpeedDialAction = {},
            profileMorphProgressProvider = { 0.52f },
            isProfileEncounterMode = true
        )
    }
}

@Preview(name = "Profile Morph: 1.0 Catching Up Pill", showBackground = true, widthDp = 390)
@Composable
private fun ProfileMorphPillPreview() {
    HelloTheme {
        HomeFloatingBottomDock(
            selectedTab = HomeNavTab.PEOPLE,
            onTabSelect = {},
            isSpeedDialOpen = false,
            onToggleSpeedDial = {},
            onSpeedDialAction = {},
            profileMorphProgressProvider = { 1f },
            isProfileEncounterMode = true
        )
    }
}
