# 005 — Add Immediate Tap Press Feedback on Floating Bottom Dock Tabs

- **Status**: DONE
- **Commit**: `74f1e9a`
- **Severity**: HIGH
- **Category**: Physicality & origin
- **Estimated scope**: 3 files (`DockMotionConfig.kt`, `HomeFloatingBottomDock.kt`, `DockDragGestureTest.kt`), ~90 lines changed

## Problem

Because `DockMotionConfig.HAS_TAB_CLICK_INDICATION = false` disables Material ripples ("only the pill") and `DockTabsLayer` handles gestures manually via `pointerInput` (`HomeFloatingBottomDock.kt:1165-1341`), tapping a tab produces **zero visual feedback between touch-down (`awaitFirstDown`) and touch-up (`!change.pressed`)**:

- `pillDragScaleState` (`HomeFloatingBottomDock.kt:1123-1127`) only responds to `isDragging`, which does not become `true` until the pointer travels past `touchSlop` (`HomeFloatingBottomDock.kt:1258-1260`). A tap never sets `isDragging = true`, so neither the pressed inactive tab nor a tapped active pill compresses on finger contact.
- Furthermore, `pillDragScaleState` uses a symmetric `140ms` tween for both press and release, whereas tactile button feedback in the same file (`reminderPressScale` at `HomeFloatingBottomDock.kt:217-227`) uses asymmetric faster press-in / gentler release timing.

The result is a dead touch-down window (~60–120ms while the finger is resting on a tab) that makes the Floating Bottom Dock feel unresponsive until after the finger lifts.

Current code:

```kotlin
// app/src/main/java/com/example/hello/ui/home/components/HomeFloatingBottomDock.kt:1075-1077 — current
    var isDragging by remember { mutableStateOf(false) }
    var wasDragTransition by remember { mutableStateOf(false) }
    var pendingReleaseVelocity by remember { mutableStateOf<Float?>(null) }
```

```kotlin
// app/src/main/java/com/example/hello/ui/home/components/HomeFloatingBottomDock.kt:1123-1127 — current
    val pillDragScaleState = animateFloatAsState(
        targetValue = if (isDragging && !isReducedMotion) DockMotionConfig.PILL_DRAG_SCALE else 1f,
        animationSpec = if (isReducedMotion) snap() else tween(durationMillis = 140, easing = MotionTokens.StrongEaseOut),
        label = "dockPillDragScale"
    )
```

```kotlin
// app/src/main/java/com/example/hello/ui/home/components/HomeFloatingBottomDock.kt:1193-1267 — current
                    val tappedTab = DockMotionConfig.hitTestThreeTabSlot(
                        trackX = downX,
                        dimensions = dimensions,
                        selectedTab = startTab,
                        scale = densityScale
                    )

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
                                if (isDraggingGesture) {
                                    ...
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
                                isDraggingGesture = true
                                isDragging = true
                                wasDragTransition = true
                                pendingReleaseVelocity = null
                                if (latestIsSpeedDialOpen) {
                                    latestOnToggleSpeedDial()
                                }
                                lastHoveredTab = DockMotionConfig.progressToNearestTab(pillAnimatable.value)
                            }
```

```kotlin
// app/src/main/java/com/example/hello/ui/home/components/HomeFloatingBottomDock.kt:1333-1339 — current
                    } finally {
                        pullJob?.cancel()
                        if (isDragging) {
                            isDragging = false
                            latestOnTabDragEnd(null)
                        }
                    }
```

```kotlin
// app/src/main/java/com/example/hello/ui/home/components/HomeFloatingBottomDock.kt:1385-1393 — current
        // Foreground Single TabsRow (per-tab optical active pill + icon-only inactive slots)
        TabsRow(
            peopleLabel = peopleTabLabel,
            dimensions = dimensions,
            pillProgressProvider = { pillProgressState.value },
            fromTab = transitionFromTab,
            toTab = transitionToTab,
            includeMiddleTab = isDragging || wasDragTransition
        )
```

```kotlin
// app/src/main/java/com/example/hello/ui/home/components/HomeFloatingBottomDock.kt:1555-1576 — current
@Composable
private fun NavTabItemContent(
    tab: HomeNavTab,
    customLabel: String?,
    selectionWeightProvider: () -> Float,
    modifier: Modifier = Modifier
) {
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
            horizontalArrangement = Arrangement.Center
        ) {
```

## Target

Provide immediate, GPU-only tactile press feedback on `awaitFirstDown` with asymmetric press/release easing (`110ms` press-in / `160ms` release, `MotionTokens.StrongEaseOut`), keeping per-frame recompositions at zero by reading `animateFloatAsState` inside `graphicsLayer`:

1. **Constants in `DockMotionConfig.kt`**:
   - `const val TAB_PRESS_SCALE = 0.95f` — pressed inactive tab icon cluster scale.
   - `const val TAB_PRESS_IN_DURATION_MS = 110` — fast press-down response.
   - `const val TAB_PRESS_RELEASE_DURATION_MS = 160` — slightly gentler release recovery.
   - Pure helper `resolveTabPressTargetScale(isPressed: Boolean, isSelected: Boolean, isReducedMotion: Boolean): Float`:
     - Returns `1f` if `isReducedMotion || !isPressed`.
     - Returns `PILL_DRAG_SCALE` (`0.97f`) when pressing the already-selected tab (stays in exact lockstep with the active selection pill behind it).
     - Returns `TAB_PRESS_SCALE` (`0.95f`) when pressing an inactive tab.

```kotlin
// app/src/main/java/com/example/hello/ui/home/components/DockMotionConfig.kt — target constants & helper
    const val TAB_PRESS_SCALE = 0.95f
    const val TAB_PRESS_IN_DURATION_MS = 110
    const val TAB_PRESS_RELEASE_DURATION_MS = 160

    fun resolveTabPressTargetScale(
        isPressed: Boolean,
        isSelected: Boolean,
        isReducedMotion: Boolean
    ): Float {
        if (isReducedMotion || !isPressed) return 1f
        return if (isSelected) PILL_DRAG_SCALE else TAB_PRESS_SCALE
    }
```

2. **Pressed state tracking & active pill compression in `DockTabsLayer` (`HomeFloatingBottomDock.kt`)**:
   - Add `var pressedTab by remember { mutableStateOf<HomeNavTab?>(null) }` alongside `isDragging`.
   - Clear `pressedTab = null` in `LaunchedEffect(overridePillProgress)` when `overridePillProgress != null` and in `LaunchedEffect(isInteractive)` when `!isInteractive`.
   - In `awaitEachGesture`:
     - Immediately after `val tappedTab = DockMotionConfig.hitTestThreeTabSlot(...)`, set `pressedTab = tappedTab`.
     - On `!change.pressed`, clear `pressedTab = null` before releasing drag or firing `latestOnTabSelect(tappedTab)`.
     - When `isDraggingGesture` transitions to `true` (pointer crosses `touchSlop`), clear `pressedTab = null` so `isDragging` cleanly owns the `0.97f` pill grip.
     - In `finally`, always set `pressedTab = null` so gesture cancellation can never leave a tab stuck pressed.
   - Update `pillDragScaleState` to respond to `val isActivePillPressedOrDragged = isDragging || (pressedTab != null && pressedTab == selectedTab)` with asymmetric timing:

```kotlin
// app/src/main/java/com/example/hello/ui/home/components/HomeFloatingBottomDock.kt — target pillDragScaleState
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
```

3. **Per-tab GPU press scale in `TabsRow` and `NavTabItemContent` (`HomeFloatingBottomDock.kt`)**:
   - Add `selectedTab: HomeNavTab` and `pressedTab: HomeNavTab? = null` parameters to `TabsRow`, forwarding `isPressed = pressedTab == tab` and `isSelected = selectedTab == tab` into each of the three `NavTabItemContent` slots.
   - Inside `NavTabItemContent`, animate `pressScaleState` using `animateFloatAsState` (NOT delegated `by`, so reading `.value` inside `graphicsLayer` causes zero per-frame recompositions) and apply it to the outer `Row`:

```kotlin
// app/src/main/java/com/example/hello/ui/home/components/HomeFloatingBottomDock.kt — target NavTabItemContent outer Row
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
    ...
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
```

## Repo conventions to follow

- Asymmetric press-in / release scale animation on dock pills follows the exemplar `reminderPressScale` at `HomeFloatingBottomDock.kt:217-227` (`120ms` press-in / `140ms` release with `MotionTokens.StrongEaseOut` and `snap()` under `isReducedMotion`).
- Reading `State<Float>.value` inside `Modifier.graphicsLayer { ... }` to avoid per-frame recomposition follows the exemplar `pillDragScaleState` at `HomeFloatingBottomDock.kt:1123-1127, 1353-1356`.
- `DockMotionConfig.HAS_TAB_CLICK_INDICATION = false` (`DockMotionConfig.kt:20`) stays unchanged — tactile press feedback is pure scale compression, never a Material ripple or tint flash.

## Steps

1. Edit `app/src/main/java/com/example/hello/ui/home/components/DockMotionConfig.kt`:
   - Add `TAB_PRESS_SCALE = 0.95f`, `TAB_PRESS_IN_DURATION_MS = 110`, `TAB_PRESS_RELEASE_DURATION_MS = 160` below `PILL_DRAG_SCALE` (around line 71).
   - Add `resolveTabPressTargetScale(isPressed: Boolean, isSelected: Boolean, isReducedMotion: Boolean): Float` as shown in the Target section.
2. Edit `app/src/main/java/com/example/hello/ui/home/components/HomeFloatingBottomDock.kt`:
   - In `DockTabsLayer` (line 1075), declare `var pressedTab by remember { mutableStateOf<HomeNavTab?>(null) }`.
   - In `LaunchedEffect(overridePillProgress)` (line 1080), set `pressedTab = null` when `overridePillProgress != null`. Add `LaunchedEffect(isInteractive) { if (!isInteractive) pressedTab = null }` right below it.
   - Update `pillDragScaleState` (lines 1123-1127) to use `isActivePillPressedOrDragged` and asymmetric `TAB_PRESS_IN_DURATION_MS` / `TAB_PRESS_RELEASE_DURATION_MS` durations.
   - In `pointerInput` (`awaitEachGesture`):
     - Set `pressedTab = tappedTab` immediately after `tappedTab` is resolved (line 1198).
     - Set `pressedTab = null` inside `if (!change.pressed)` (line 1220).
     - Set `pressedTab = null` inside `if (!isDraggingGesture && kotlin.math.abs(totalDx) >= touchSlop)` (line 1258).
     - Set `pressedTab = null` unconditionally inside `finally` (line 1333).
   - Pass `selectedTab = selectedTab` and `pressedTab = pressedTab` to `TabsRow(...)` (line 1386).
   - Update `TabsRow` signature (line 1465) to accept `selectedTab: HomeNavTab` and `pressedTab: HomeNavTab? = null`, and pass `isPressed = pressedTab == HomeNavTab.<TAB>`, `isSelected = selectedTab == HomeNavTab.<TAB>` to all three `NavTabItemContent` calls.
   - Update `NavTabItemContent` (line 1556) to accept `isPressed: Boolean = false` and `isSelected: Boolean = false`, reuse `val isReducedMotion = LocalReducedMotion.current` (if Plan 004 already added it, do not duplicate the declaration), add `pressScaleState`, and attach the `Modifier.graphicsLayer` block to the outer `Row` (line 1572).
3. Edit `app/src/test/java/com/example/hello/ui/home/DockDragGestureTest.kt`:
   - Add a unit test verifying `DockMotionConfig.resolveTabPressTargetScale(...)`:
     - Inactive pressed tab (`isPressed = true, isSelected = false, isReducedMotion = false`) returns `0.95f`.
     - Active pressed tab (`isPressed = true, isSelected = true, isReducedMotion = false`) returns `0.97f` (`PILL_DRAG_SCALE`).
     - Released tab (`isPressed = false`) returns `1f`.
     - Reduced motion (`isReducedMotion = true`) always returns `1f`.

## Boundaries

- Do NOT alter `touchSlop` detection, tap vs. drag branching, `hitTestThreeTabSlot`, or pointer event consumption (`change.consume()`) inside `awaitEachGesture`.
- Do NOT re-enable Material ripples (`HAS_TAB_CLICK_INDICATION` must stay `false`).
- Do NOT animate `pillShadowElevationState` on tap press of an inactive tab — keep elevation lift exclusive to active drag (`isDragging`).
- Do NOT introduce velocity squash-and-stretch (`scaleX != scaleY`); press scale must remain uniform (`scaleX == scaleY`).
- Do NOT add new dependencies.
- If `DockTabsLayer` or `NavTabItemContent` does not match the verbatim excerpts above (beyond Plan 004's inner `graphicsLayer` edits inside `NavTabItemContent`), STOP and report instead of improvising.

## Verification

- **Mechanical**:
  - Run `./gradlew testDebugUnitTest --tests "com.example.hello.ui.home.DockDragGestureTest"` — expected: `BUILD SUCCESSFUL`, all tests pass including the new `resolveTabPressTargetScale` test.
  - Run `./gradlew compileDebugKotlin` — expected: `BUILD SUCCESSFUL`.
  - Run `./gradlew installDebug` (when a device such as `25057RN09G` is attached) — expected: `BUILD SUCCESSFUL`.
- **Feel check**: launch Hello on device (`25057RN09G` or emulator) and test each touch pattern:
  - Press and hold on an **inactive** tab (e.g., `Timeline` while on `Home`): confirm the `Timeline` icon immediately compresses cleanly to `0.95x` on finger contact without moving or shrinking the active `Home` pill. Release and confirm the icon smoothly springs back to `1.0x` as the pill glides over.
  - Press and hold on the **active** tab (e.g., `Home` while on `Home`): confirm the active pill and its `Home` icon+label compress together as one unified surface to `0.97x`, then release gently to `1.0x`.
  - Press an inactive tab and transition smoothly into a horizontal **drag**: confirm there is zero scale glitch when handing off from `pressedTab` to `isDragging`.
  - Press down on a tab, then trigger Android's system back edge gesture (or interrupt the touch): confirm the tab immediately resets to `1.0x` and never gets stuck scaled down.
  - Set Android Developer Options **Animator duration scale** to `5x` and confirm press-in (`110ms`) feels crisper than release (`160ms`) with smooth `StrongEaseOut` deceleration.
  - Toggle Android **Remove animations** (`LocalReducedMotion = true`) and confirm scale stays `1.0x` on press while taps still switch tabs normally.
- **Done when**: unit tests pass, zero stuck-press states occur under drag/cancel/morph interruptions, and real-device testing confirms immediate tactile touch-down response on both active and inactive dock tabs.
