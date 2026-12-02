package com.example.hello.ui.navigation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.lifecycle.Lifecycle
import androidx.navigation.NavController
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavOptionsBuilder
import com.example.hello.domain.model.HomeNavTab
import com.example.hello.ui.theme.MotionTokens

data object HomeRoute {
    const val ROUTE_NAME = "home"
}

data object TimelineRoute {
    const val ROUTE_NAME = "timeline"
}

data object PeopleRoute {
    const val ROUTE_NAME = "people"
}

data object SettingsRoute {
    const val ROUTE_NAME = "settings"
}

data object SettingsFlowsRoute {
    const val ROUTE_NAME = "settings/flows"
}

data object SettingsTagsRoute {
    const val ROUTE_NAME = "settings/directory"
}

data object SettingsDataRoute {
    const val ROUTE_NAME = "settings/data"
}

data object SettingsAppearanceRoute {
    const val ROUTE_NAME = "settings/appearance"
}

data object SettingsPreferencesRoute {
    const val ROUTE_NAME = "settings/notifications"
}

data object SettingsAboutRoute {
    const val ROUTE_NAME = "settings/about"
}

data object SettingsLicensesRoute {
    const val ROUTE_NAME = "settings/licenses"
}

data object ArchivedContactsRoute {
    const val ROUTE_NAME = "contacts/archived"
}

data object OnboardingRoute {
    const val ROUTE_NAME = "onboarding"
    const val REPLAY_ROUTE_NAME = "onboarding/replay"
}

data object PersonDetailRoute {
    const val ROUTE_PATTERN = "detail/{contactId}"
    const val ARG_CONTACT_ID = "contactId"
    fun createRoute(contactId: String) = "detail/$contactId"
}

data object PersonEditRoute {
    const val ROUTE_PATTERN = "edit/{contactId}"
    const val ARG_CONTACT_ID = "contactId"
    fun createRoute(contactId: String) = "edit/$contactId"
}

data object AvatarPlaygroundRoute {
    const val ROUTE_PATTERN = "avatar-playground/{contactId}"
    const val ARG_CONTACT_ID = "contactId"
    fun createRoute(contactId: String) = "avatar-playground/$contactId"
}

/**
 * Returns true if [route] is one of the top-level bottom dock root tabs ([HomeRoute], [PeopleRoute], or [TimelineRoute]).
 * Matches PixelPlayer's `MainRootRoutes.kt`.
 */
fun isMainRootRoute(route: String?): Boolean = when (route) {
    HomeRoute.ROUTE_NAME,
    TimelineRoute.ROUTE_NAME,
    PeopleRoute.ROUTE_NAME -> true
    else -> false
}

/**
 * Returns the 0-based horizontal index of a main root route, or null if [route] is not a root tab.
 * Matches PixelPlayer's `MainRootRoutes.kt`.
 */
fun mainRootRouteIndex(route: String?): Int? = when (route) {
    HomeRoute.ROUTE_NAME -> 0
    PeopleRoute.ROUTE_NAME -> 1
    TimelineRoute.ROUTE_NAME -> 2
    else -> null
}

/**
 * Returns true if [route] represents the Settings hub or any nested Settings sub-screen.
 */
fun isSettingsRoute(route: String?): Boolean {
    if (route == null) return false
    return route == SettingsRoute.ROUTE_NAME || route.startsWith("${SettingsRoute.ROUTE_NAME}/")
}

/**
 * GPU-layer transform applied to `WarmRootTabsHost` while a deeper route animates above it.
 */
data class WarmRootDepthTransform(
    val translationX: Float,
    val scale: Float,
    val alpha: Float
)

/**
 * Computes the `WarmRootTabsHost` recede transform for [depth] in `0f..1f`.
 * For Home <-> Settings transitions, keeps full `1f` scale (avoiding a horizontal gradient seam at
 * the top edge) and front-loads alpha fade across the first ~70% of the slide so Home's Ambient
 * Header Wash dissolves cleanly before Settings settles and returns 1:1 on Predictive Back.
 */
fun calculateWarmRootDepthTransform(
    depth: Float,
    widthPx: Float,
    isSettingsTransition: Boolean
): WarmRootDepthTransform {
    val clampedDepth = depth.coerceIn(0f, 1f)
    if (clampedDepth >= 0.999f) {
        return WarmRootDepthTransform(
            translationX = -widthPx * 2f,
            scale = 1f,
            alpha = 0f
        )
    }
    return if (isSettingsTransition) {
        WarmRootDepthTransform(
            translationX = -clampedDepth * (widthPx / 3f),
            scale = 1f,
            alpha = (1f - clampedDepth * 1.4f).coerceIn(0f, 1f)
        )
    } else {
        val smoothAlpha = if (clampedDepth <= 0.85f) {
            1f
        } else {
            ((1f - clampedDepth) / 0.15f).coerceIn(0f, 1f)
        }
        WarmRootDepthTransform(
            translationX = -clampedDepth * (widthPx / 3f),
            scale = 1f - (0.08f * clampedDepth),
            alpha = smoothAlpha
        )
    }
}

/**
 * Returns true if [route] represents the Contact Profile Screen (`PersonDetailRoute`).
 */
fun isPersonDetailRoute(route: String?): Boolean {
    if (route == null) return false
    return route == PersonDetailRoute.ROUTE_PATTERN || route.startsWith("detail/")
}

/**
 * Returns true if [route] represents the Contact Edit Screen (`PersonEditRoute`).
 */
fun isPersonEditRoute(route: String?): Boolean {
    if (route == null) return false
    return route == PersonEditRoute.ROUTE_PATTERN || route.startsWith("edit/")
}

/**
 * Returns true if [route] represents the Avatar Playground (`AvatarPlaygroundRoute`).
 */
fun isAvatarPlaygroundRoute(route: String?): Boolean {
    if (route == null) return false
    return route == AvatarPlaygroundRoute.ROUTE_PATTERN || route.startsWith("avatar-playground/")
}

/**
 * Returns true when the Floating Bottom Dock should be in its morphed Profile Encounter Pill
 * shape (`"+ Catching up?"`) per ADR-0034. Preserves the pill shape across deeper edit routes
 * (`PersonEditRoute`, `AvatarPlaygroundRoute`) so transitions slide cleanly without flickering
 * back to the 3-tab dock.
 */
fun shouldMorphDockToProfilePill(currentRoute: String?): Boolean =
    isPersonDetailRoute(currentRoute) || isPersonEditRoute(currentRoute) || isAvatarPlaygroundRoute(currentRoute)

/**
 * Determines whether the floating bottom navigation dock should be hidden vertically for [currentRoute]
 * and the active selection state.
 *
 * Selection mode on one surface does not suppress the dock on a different surface.
 * Vertically visible on [HomeRoute], [PeopleRoute], [TimelineRoute], and [PersonDetailRoute]
 * (where it morphs in place into the Profile Encounter Pill per ADR-0034); hidden on deeper or
 * supporting screens ([SettingsRoute], [PersonEditRoute], [ArchivedContactsRoute], [OnboardingRoute]),
 * or when the active surface is in selection mode.
 */
fun shouldHideFloatingDock(
    currentRoute: String?,
    isContactsSelectionMode: Boolean = false,
    isTimelineSelectionMode: Boolean = false,
    activeTab: HomeNavTab? = null,
    isDetailSelectionMode: Boolean = false
): Boolean {
    if (currentRoute == null) return false
    if (isPersonDetailRoute(currentRoute)) return isDetailSelectionMode
    if (!isMainRootRoute(currentRoute)) return true

    val isScopedSelectionMode = when (currentRoute) {
        PeopleRoute.ROUTE_NAME -> isContactsSelectionMode
        TimelineRoute.ROUTE_NAME -> isTimelineSelectionMode
        else -> false
    }
    return isScopedSelectionMode
}

/**
 * Returns the animation specification for Floating Bottom Dock visibility transitions.
 * When [isReducedMotion] is true, snaps immediately (duration = 0ms) without lag or dropped frames.
 * When [isReducedMotion] is false, animates smoothly via [MotionTokens.NAV_BAR_HIDE_DURATION_MS].
 */
fun floatingDockVisibilitySpec(isReducedMotion: Boolean = false): FiniteAnimationSpec<Float> {
    return if (isReducedMotion) {
        snap()
    } else {
        tween(
            durationMillis = MotionTokens.NAV_BAR_HIDE_DURATION_MS,
            easing = MotionTokens.NavBarHideEasing
        )
    }
}

/**
 * Returns the animation specification for the 3-phase in-place Floating Bottom Dock to Profile
 * Encounter Pill morph (ADR-0034). Uses linear timeline progression across [MotionTokens.DETAIL_SLIDE_DURATION_MS]
 * so per-phase easing inside `DockMotionConfig.calculateProfileMorphState` distributes time evenly
 * across all three morph phases and mirrors 1:1 predictive back scrubbing.
 */
fun floatingDockProfileMorphSpec(
    isReducedMotion: Boolean = false,
    remainingFraction: Float = 1f
): FiniteAnimationSpec<Float> {
    if (isReducedMotion) return snap()
    val clampedFraction = remainingFraction.coerceIn(0f, 1f)
    val durationMs = (MotionTokens.DETAIL_SLIDE_DURATION_MS * clampedFraction)
        .toInt()
        .coerceAtLeast(1)
    return tween(
        durationMillis = durationMs,
        easing = LinearEasing
    )
}

/**
 * Evaluates whether BackHandler should intercept system back to scroll from People (page 1) to Home (page 0).
 * Retained for backward compatibility with pager tests; with direct NavHost routes, NavController handles
 * back from PeopleRoute -> HomeRoute natively.
 */
fun shouldInterceptPeopleBack(currentRoute: String?, currentPage: Int, targetPage: Int): Boolean {
    val isAtRoot = currentRoute == "root" || isMainRootRoute(currentRoute)
    return isAtRoot && (currentPage == 1 || targetPage == 1)
}

object PersonDetailMotionConfig {
    const val DETAIL_Z_INDEX = 1f

    fun detailEnterTransition(reducedMotion: Boolean = false): EnterTransition = if (reducedMotion) EnterTransition.None else slideInHorizontally(
        animationSpec = MotionTokens.detailSlideSpec(),
        initialOffsetX = { it }
    ) + fadeIn(
        animationSpec = MotionTokens.detailFadeSpec()
    )

    fun detailPopExitTransition(reducedMotion: Boolean = false): ExitTransition = if (reducedMotion) ExitTransition.None else slideOutHorizontally(
        animationSpec = MotionTokens.detailSlideSpec(),
        targetOffsetX = { it }
    ) + fadeOut(
        animationSpec = MotionTokens.detailFadeSpec()
    )

    fun detailExitTransition(reducedMotion: Boolean = false): ExitTransition = if (reducedMotion) ExitTransition.None else slideOutHorizontally(
        animationSpec = MotionTokens.detailSlideSpec(),
        targetOffsetX = { -(it * 0.33f).toInt() }
    ) + fadeOut(
        animationSpec = MotionTokens.detailFadeSpec()
    )

    fun detailPopEnterTransition(reducedMotion: Boolean = false): EnterTransition = if (reducedMotion) EnterTransition.None else slideInHorizontally(
        animationSpec = MotionTokens.detailSlideSpec(),
        initialOffsetX = { -(it * 0.33f).toInt() }
    ) + fadeIn(
        animationSpec = MotionTokens.detailFadeSpec()
    )

    fun rootPopEnterTransition(): EnterTransition = EnterTransition.None

    fun rootExitTransition(): ExitTransition = ExitTransition.None
}

object SettingsMotionConfig {
    fun settingsEnterTransition(reducedMotion: Boolean = false): EnterTransition =
        if (reducedMotion) EnterTransition.None
        else slideInHorizontally(
            animationSpec = tween(MotionTokens.AOSP_TRANSITION_DURATION, easing = MotionTokens.M3EmphasizedEasing),
            initialOffsetX = { it / 3 }
        ) + fadeIn(
            animationSpec = tween(MotionTokens.AOSP_TRANSITION_DURATION, easing = MotionTokens.M3EmphasizedEasing)
        )

    fun settingsExitTransition(reducedMotion: Boolean = false): ExitTransition =
        if (reducedMotion) ExitTransition.None
        else slideOutHorizontally(
            animationSpec = tween(MotionTokens.AOSP_TRANSITION_DURATION, easing = MotionTokens.M3EmphasizedEasing),
            targetOffsetX = { -it / 3 }
        ) + fadeOut(
            animationSpec = tween(MotionTokens.AOSP_TRANSITION_DURATION, easing = MotionTokens.M3EmphasizedEasing)
        )

    fun settingsPopEnterTransition(reducedMotion: Boolean = false): EnterTransition =
        if (reducedMotion) EnterTransition.None
        else slideInHorizontally(
            animationSpec = tween(MotionTokens.AOSP_TRANSITION_DURATION, easing = MotionTokens.M3EmphasizedEasing),
            initialOffsetX = { -it / 3 }
        ) + fadeIn(
            animationSpec = tween(MotionTokens.AOSP_TRANSITION_DURATION, easing = MotionTokens.M3EmphasizedEasing)
        )

    fun settingsPopExitTransition(reducedMotion: Boolean = false): ExitTransition =
        if (reducedMotion) ExitTransition.None
        else slideOutHorizontally(
            animationSpec = tween(MotionTokens.AOSP_TRANSITION_DURATION, easing = MotionTokens.M3EmphasizedEasing),
            targetOffsetX = { it }
        ) + fadeOut(
            animationSpec = tween(MotionTokens.AOSP_TRANSITION_DURATION, easing = MotionTokens.M3EmphasizedEasing)
        )
}

object SharedAxisMotionConfig {
    const val SLIDE_DURATION_MS = MotionTokens.SCREEN_SLIDE_DURATION_MS
    const val SLIDE_OFFSET_DIVISOR = MotionTokens.SCREEN_SLIDE_OFFSET_DIVISOR
    const val SLIDE_SPRING_STIFFNESS = MotionTokens.SCREEN_SLIDE_SPRING_STIFFNESS
    const val SLIDE_SPRING_DAMPING = MotionTokens.SCREEN_SLIDE_SPRING_DAMPING
    const val ENABLE_HARDWARE_LAYER_CLIP = true
}

class NavigationDebouncer(
    private val thresholdMillis: Long = 300L,
    private val onNavigate: () -> Unit
) {
    private var lastNavigateTimestamp: Long = 0L

    fun tryNavigate(currentTimestamp: Long = System.currentTimeMillis()): Boolean {
        if (currentTimestamp - lastNavigateTimestamp >= thresholdMillis) {
            lastNavigateTimestamp = currentTimestamp
            onNavigate()
            return true
        }
        return false
    }
}

fun resolveRouteSlideDirection(fromRoute: String?, toRoute: String?): NavigationTabDirection {
    val fromIndex = mainRootRouteIndex(fromRoute) ?: return NavigationTabDirection.NONE
    val toIndex = mainRootRouteIndex(toRoute) ?: return NavigationTabDirection.NONE
    if (fromIndex == toIndex) return NavigationTabDirection.NONE
    return if (toIndex > fromIndex) NavigationTabDirection.FORWARD else NavigationTabDirection.BACKWARD
}

fun sharedAxisEnterTransition(direction: NavigationTabDirection): EnterTransition {
    val slideSpec = MotionTokens.MAIN_ROOT_TRANSITION_SPEC
    val fadeSpec = MotionTokens.MAIN_ROOT_FADE_SPEC
    val divisor = SharedAxisMotionConfig.SLIDE_OFFSET_DIVISOR

    return when (direction) {
        NavigationTabDirection.FORWARD -> {
            slideInHorizontally(animationSpec = slideSpec, initialOffsetX = { it / divisor }) +
                fadeIn(animationSpec = fadeSpec, initialAlpha = 0f)
        }
        NavigationTabDirection.BACKWARD -> {
            slideInHorizontally(animationSpec = slideSpec, initialOffsetX = { -it / divisor }) +
                fadeIn(animationSpec = fadeSpec, initialAlpha = 0f)
        }
        NavigationTabDirection.NONE -> EnterTransition.None
    }
}

fun sharedAxisExitTransition(direction: NavigationTabDirection): ExitTransition {
    val slideSpec = MotionTokens.MAIN_ROOT_TRANSITION_SPEC
    val fadeSpec = MotionTokens.MAIN_ROOT_FADE_SPEC
    val divisor = SharedAxisMotionConfig.SLIDE_OFFSET_DIVISOR

    return when (direction) {
        NavigationTabDirection.FORWARD -> {
            slideOutHorizontally(animationSpec = slideSpec, targetOffsetX = { -it / divisor }) +
                fadeOut(animationSpec = fadeSpec, targetAlpha = 0f)
        }
        NavigationTabDirection.BACKWARD -> {
            slideOutHorizontally(animationSpec = slideSpec, targetOffsetX = { it / divisor }) +
                fadeOut(animationSpec = fadeSpec, targetAlpha = 0f)
        }
        NavigationTabDirection.NONE -> ExitTransition.None
    }
}

private fun NavController.isReadyForNavigation(): Boolean {
    return runCatching {
        currentBackStackEntry?.lifecycle?.currentState?.isAtLeast(Lifecycle.State.STARTED) == true
    }.getOrDefault(false)
}

/**
 * Lifecycle-gated singleTop navigation helper matching PixelPlayer's `NavControllerExtensions.kt`.
 */
fun NavController.navigateSafely(route: String): Boolean {
    if (!isReadyForNavigation()) return false
    navigate(route) {
        launchSingleTop = true
    }
    return true
}

fun NavController.navigateSafely(
    route: String,
    builder: NavOptionsBuilder.() -> Unit
): Boolean {
    if (!isReadyForNavigation()) return false
    navigate(route) {
        launchSingleTop = true
        builder()
    }
    return true
}

/**
 * Top-level tab navigation extension matching PixelPlayer's `navigateToTopLevelSafely`.
 * Deduplicates redundant taps and preserves state across HomeRoute <-> PeopleRoute switches.
 */
fun NavController.navigateToTopLevelSafely(route: String): Boolean {
    if (currentDestination?.route == route) return false
    val startDestinationId = runCatching { graph.findStartDestination().id }.getOrNull() ?: return false
    navigate(route) {
        popUpTo(startDestinationId) {
            saveState = true
        }
        launchSingleTop = true
        restoreState = true
    }
    return true
}

/**
 * High-leverage navigation extension delegating to [navigateToTopLevelSafely].
 */
fun NavController.navigateToRootTab(targetRoute: String) {
    navigateToTopLevelSafely(targetRoute)
}
