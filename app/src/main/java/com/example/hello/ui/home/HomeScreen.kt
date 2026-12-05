package com.example.hello.ui.home

import android.app.ActivityManager
import android.content.Context
import android.content.res.Configuration
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.hello.domain.model.HomeNavTab
import com.example.hello.domain.model.RelationshipTerminology
import com.example.hello.ui.components.HelloToastDefaults
import com.example.hello.ui.components.HelloToastHost
import com.example.hello.ui.components.LocalReducedMotion
import com.example.hello.ui.home.components.DockMotionConfig
import com.example.hello.ui.home.components.HomeFavoritesSection
import com.example.hello.ui.home.components.HomeFloatingBottomDock
import com.example.hello.ui.home.components.HomeTopBar
import com.example.hello.ui.home.components.RecentEncountersSection
import com.example.hello.ui.home.components.UpcomingFeedSection
import com.example.hello.ui.theme.AmbientHeaderPhase
import com.example.hello.ui.theme.AmbientHeaderWashTokens
import com.example.hello.ui.theme.HelloTheme
import com.example.hello.ui.theme.LocalIsDarkTheme

internal fun resolveAmbientHeaderWashHeightPx(
    maxWashHeightPx: Float,
    viewportHeightPx: Float
): Float {
    if (maxWashHeightPx <= 0f || viewportHeightPx <= 0f) return 0f
    return maxWashHeightPx.coerceAtMost(viewportHeightPx * 0.56f)
}

internal fun shouldUseSimplifiedAmbientWash(
    isReducedMotion: Boolean,
    isLowRamDevice: Boolean
): Boolean = isReducedMotion || isLowRamDevice

internal fun computeHomeHeaderScrollOffsetPx(
    firstVisibleItemIndex: Int,
    firstVisibleItemScrollOffset: Int,
    washHeightPx: Float
): Float = if (firstVisibleItemIndex == 0) {
    -firstVisibleItemScrollOffset.toFloat()
} else {
    -(washHeightPx + 1f)
}

internal fun computeHomeTopScrimAlpha(
    firstVisibleItemIndex: Int,
    firstVisibleItemScrollOffset: Int,
    fadeDistancePx: Float
): Float {
    if (firstVisibleItemIndex > 0) return 1f
    if (fadeDistancePx <= 0f) return 0f
    return (firstVisibleItemScrollOffset / fadeDistancePx).coerceIn(0f, 1f)
}

@Composable
fun HomeScreen(
    uiState: HomeUiState,
    onEvent: (HomeUiEvent) -> Unit,
    modifier: Modifier = Modifier,
    showBottomDock: Boolean = true,
    onNavigateToPeople: () -> Unit = { onEvent(HomeUiEvent.OnNavTabSelect(HomeNavTab.PEOPLE)) },
    onContactClick: (String) -> Unit = { onEvent(HomeUiEvent.OnContactClick(it)) },
    onSettingsClick: () -> Unit = { onEvent(HomeUiEvent.OnSettingsClick) },
    onLogEncounterClick: () -> Unit = {},
    onLogEncounterForContact: (String, String?) -> Unit = { _, _ -> },
    onAddContactClick: () -> Unit = {},
    terminology: RelationshipTerminology = RelationshipTerminology.DEFAULT
) {
    val listState = rememberLazyListState()
    val snackbarHostState = remember { SnackbarHostState() }
    val lifecycleOwner = LocalLifecycleOwner.current
    val context = LocalContext.current
    val isReducedMotion = LocalReducedMotion.current
    val isLowRamDevice = remember(context) {
        runCatching {
            (context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager)?.isLowRamDevice == true
        }.getOrDefault(false)
    }
    val useSimplifiedWash = shouldUseSimplifiedAmbientWash(
        isReducedMotion = isReducedMotion,
        isLowRamDevice = isLowRamDevice
    )

    // Re-evaluate time-of-day greeting and Ambient Header Wash on app resume (amends ADR-0042)
    DisposableEffect(lifecycleOwner, onEvent) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                onEvent(HomeUiEvent.OnRefreshTimeOfDay())
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Display feedback messages via Snackbar only when standalone (MainAppShell handles it otherwise)
    if (showBottomDock) {
        LaunchedEffect(uiState.userMessage) {
            uiState.userMessage?.let { message ->
                snackbarHostState.showSnackbar(message)
                onEvent(HomeUiEvent.OnDismissUserMessage)
            }
        }
    }

    val isDarkTheme = LocalIsDarkTheme.current
    val washPalette = remember(uiState.ambientHeaderPhase, isDarkTheme) {
        AmbientHeaderWashTokens.forPhaseAndTheme(uiState.ambientHeaderPhase, isDarkTheme)
    }
    val safeTopInset = WindowInsets.statusBars
        .union(WindowInsets.displayCutout)
        .asPaddingValues()
        .calculateTopPadding()
    val navBarBottomInset = WindowInsets.navigationBars
        .asPaddingValues()
        .calculateBottomPadding()
    val backgroundColor = MaterialTheme.colorScheme.background
    val topDepthScrimBrush = remember(backgroundColor) {
        Brush.verticalGradient(
            colorStops = arrayOf(
                0f to backgroundColor,
                0.62f to backgroundColor.copy(alpha = 0.88f),
                1f to Color.Transparent
            )
        )
    }
    val onReminderDone = remember(onEvent) { { id: String -> onEvent(HomeUiEvent.OnReminderDone(id)) } }
    val onReminderSnooze = remember(onEvent) { { id: String -> onEvent(HomeUiEvent.OnReminderSnooze(id)) } }

    val mainContent: @Composable (Modifier) -> Unit = { contentModifier ->
        Box(
            modifier = contentModifier
                .fillMaxSize()
                .background(backgroundColor)
                .drawWithCache {
                    // Time-of-Day Ambient Header Wash bleeding edge-to-edge across the notch (ADR-0042).
                    // Shaders are cached by palette & viewport size and bounded strictly to washSize (RAM-143).
                    val washHeight = resolveAmbientHeaderWashHeightPx(360.dp.toPx(), size.height)
                    val washSize = Size(size.width, washHeight)
                    val canDrawWash = washHeight > 0f && size.width > 0f
                    val baseBrush = if (canDrawWash) {
                        Brush.verticalGradient(
                            colors = listOf(washPalette.baseTopTint, Color.Transparent),
                            startY = 0f,
                            endY = washHeight
                        )
                    } else null
                    val primaryBrush = if (canDrawWash && !useSimplifiedWash) {
                        Brush.radialGradient(
                            colors = listOf(washPalette.primaryBloom, Color.Transparent),
                            center = Offset(size.width * 0.14f, -washHeight * 0.06f),
                            radius = size.width * 0.96f
                        )
                    } else null
                    val secondaryBrush = if (canDrawWash && !useSimplifiedWash) {
                        Brush.radialGradient(
                            colors = listOf(washPalette.secondaryBloom, Color.Transparent),
                            center = Offset(size.width * 0.88f, washHeight * 0.06f),
                            radius = size.width * 0.84f
                        )
                    } else null
                    val accentBrush = if (canDrawWash && !useSimplifiedWash) {
                        Brush.radialGradient(
                            colors = listOf(washPalette.accentBloom, Color.Transparent),
                            center = Offset(size.width * 0.52f, washHeight * 0.25f),
                            radius = size.width * 0.74f
                        )
                    } else null

                    onDrawBehind {
                        if (!canDrawWash || baseBrush == null) return@onDrawBehind
                        val scrollOffsetY = computeHomeHeaderScrollOffsetPx(
                            firstVisibleItemIndex = listState.firstVisibleItemIndex,
                            firstVisibleItemScrollOffset = listState.firstVisibleItemScrollOffset,
                            washHeightPx = washHeight
                        )
                        if (scrollOffsetY + washHeight <= 0f) return@onDrawBehind

                        translate(top = scrollOffsetY) {
                            drawRect(brush = baseBrush, size = washSize)
                            if (primaryBrush != null) drawRect(brush = primaryBrush, size = washSize)
                            if (secondaryBrush != null) drawRect(brush = secondaryBrush, size = washSize)
                            if (accentBrush != null) drawRect(brush = accentBrush, size = washSize)
                        }
                    }
                }
        ) {
            // Main Vertically Scrollable Content (adaptive 680dp cap on foldables/tablets, lazy items per RAM-143)
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .widthIn(max = 680.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(
                    top = safeTopInset + 12.dp,
                    bottom = 136.dp + navBarBottomInset
                ),
                verticalArrangement = Arrangement.spacedBy(22.dp)
            ) {
                // 1. Editorial Stacked time-of-day greeting & settings button
                item(key = "home_top_bar", contentType = "top_bar") {
                    HomeTopBar(
                        userName = uiState.userName,
                        onSettingsClick = onSettingsClick,
                        ambientHeaderPhase = uiState.ambientHeaderPhase,
                        greetingHour = uiState.greetingHour
                    )
                }

                // 2. "Upcoming" Feed (Horizontal Alert Carousel)
                item(key = "home_upcoming_feed", contentType = "upcoming_feed") {
                    UpcomingFeedSection(
                        alerts = uiState.upcomingAlerts,
                        onReminderDone = onReminderDone,
                        onReminderSnooze = onReminderSnooze,
                        onOpenContact = onContactClick
                    )
                }

                // 2.5 Favorites Area
                if (uiState.favoriteContacts.isNotEmpty()) {
                    item(key = "home_favorites", contentType = "favorites") {
                        HomeFavoritesSection(
                            favorites = uiState.favoriteContacts,
                            onContactClick = onContactClick
                        )
                    }
                }

                // 3. Recent Encounters List
                item(key = "home_recent_encounters", contentType = "recent_encounters") {
                    RecentEncountersSection(
                        contacts = uiState.recentContacts,
                        onContactClick = onContactClick,
                        onNavigateToPeople = onNavigateToPeople,
                        hasContacts = uiState.recentContacts.isNotEmpty(),
                        onLogEncounterClick = onLogEncounterClick,
                        onAddContactClick = onAddContactClick,
                        todayBirthdays = uiState.todayBirthdays,
                        onLogBirthdayEncounter = { contactId, contactName ->
                            onLogEncounterForContact(contactId, "Celebrated $contactName's Birthday")
                        },
                        terminology = terminology
                    )
                }
            }

            // Ambient Depth Scrim under status bar / notch once scrolled so cards tuck smoothly beneath
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .height(safeTopInset + 16.dp)
                    .graphicsLayer {
                        alpha = computeHomeTopScrimAlpha(
                            firstVisibleItemIndex = listState.firstVisibleItemIndex,
                            firstVisibleItemScrollOffset = listState.firstVisibleItemScrollOffset,
                            fadeDistancePx = 32.dp.toPx()
                        )
                    }
                    .background(topDepthScrimBrush)
            )

            if (showBottomDock) {
                // Scrim to dismiss Speed Dial when tapping outside
                AnimatedVisibility(
                    visible = uiState.isSpeedDialOpen,
                    enter = fadeIn(
                        animationSpec = tween(
                            durationMillis = com.example.hello.ui.theme.MotionTokens.SCRIM_FADE_IN_DURATION_MS,
                            easing = com.example.hello.ui.theme.MotionTokens.StrongEaseOut
                        )
                    ),
                    exit = fadeOut(
                        animationSpec = tween(
                            durationMillis = com.example.hello.ui.theme.MotionTokens.SCRIM_FADE_OUT_DURATION_MS,
                            easing = com.example.hello.ui.theme.MotionTokens.StrongEaseOut
                        )
                    )
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.scrim.copy(alpha = DockMotionConfig.SPEED_DIAL_SCRIM_ALPHA))
                            .clickable(
                                indication = null,
                                interactionSource = remember { MutableInteractionSource() }
                            ) {
                                onEvent(HomeUiEvent.OnCloseSpeedDial)
                            }
                    )
                }

                // Floating Bottom Navigation Dock & Companion Quick-Add FAB
                HomeFloatingBottomDock(
                    selectedTab = uiState.selectedNavTab,
                    onTabSelect = { tab ->
                        if (uiState.isSpeedDialOpen) {
                            onEvent(HomeUiEvent.OnCloseSpeedDial)
                        }
                        onEvent(HomeUiEvent.OnNavTabSelect(tab))
                    },
                    isSpeedDialOpen = uiState.isSpeedDialOpen,
                    onToggleSpeedDial = { onEvent(HomeUiEvent.OnToggleSpeedDial) },
                    onSpeedDialAction = { onEvent(HomeUiEvent.OnSpeedDialAction(it)) },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(
                            bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                        )
                )
            }
        }
    }

    if (showBottomDock) {
        val navBarBottomPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        Scaffold(
            modifier = modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = {
                HelloToastHost(
                    hostState = snackbarHostState,
                    modifier = Modifier.padding(bottom = 84.dp + navBarBottomPadding + HelloToastDefaults.BOTTOM_MARGIN_DP)
                )
            }
        ) { innerPadding ->
            mainContent(Modifier.padding(innerPadding))
        }
    } else {
        mainContent(modifier)
    }
}

// -------------------------------------------------------------
// Previews
// -------------------------------------------------------------

@Preview(name = "Day · Light Mode", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun HomeScreenLightPreview() {
    val sampleState = HomeViewModel.createInitialState(
        ambientHeaderPhase = AmbientHeaderPhase.DAY,
        greetingHour = 14
    )
    HelloTheme(darkTheme = false) {
        HomeScreen(
            uiState = sampleState,
            onEvent = {}
        )
    }
}

@Preview(name = "Dusk · Light Mode", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun HomeScreenDuskLightPreview() {
    val sampleState = HomeViewModel.createInitialState(
        ambientHeaderPhase = AmbientHeaderPhase.DUSK,
        greetingHour = 18
    )
    HelloTheme(darkTheme = false) {
        HomeScreen(
            uiState = sampleState,
            onEvent = {}
        )
    }
}

@Preview(name = "Night · Dark Mode", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES, widthDp = 390, heightDp = 844)
@Composable
fun HomeScreenDarkPreview() {
    val sampleState = HomeViewModel.createInitialState(
        ambientHeaderPhase = AmbientHeaderPhase.NIGHT,
        greetingHour = 21
    )
    HelloTheme(darkTheme = true) {
        HomeScreen(
            uiState = sampleState,
            onEvent = {}
        )
    }
}

@Preview(name = "Night · Light Mode", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun HomeScreenNightLightPreview() {
    val sampleState = HomeViewModel.createInitialState(
        ambientHeaderPhase = AmbientHeaderPhase.NIGHT,
        greetingHour = 21
    )
    HelloTheme(darkTheme = false) {
        HomeScreen(
            uiState = sampleState,
            onEvent = {}
        )
    }
}

@Preview(name = "Empty Upcoming State", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun HomeScreenEmptyUpcomingPreview() {
    val sampleState = HomeViewModel.createInitialState(
        ambientHeaderPhase = AmbientHeaderPhase.DAY,
        greetingHour = 9
    ).copy(
        upcomingAlerts = emptyList()
    )
    HelloTheme(darkTheme = false) {
        HomeScreen(
            uiState = sampleState,
            onEvent = {}
        )
    }
}
