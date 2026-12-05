# 003 — Tune Floating Bottom Dock Spring Easing and Settle Tail

- **Status**: DONE
- **Commit**: `74f1e9a`
- **Severity**: HIGH
- **Category**: Easing & duration
- **Estimated scope**: 3 files (1 motion token file, 1 unit test, 1 ADR doc), ~20 lines changed

## Problem

Tapping between tabs in the **Floating Bottom Dock** feels abrupt and nearly static ("missing an easing"). `MotionTokens.dockInteractiveSpring()` uses a very stiff spring (`stiffness = 520f`, `dampingRatio = 0.88f`) and omits `visibilityThreshold`, falling back to Compose's default `0.01f` threshold on a `0f..2f` normalized progress axis:

- At `stiffness = 520f`, the natural angular frequency is $\omega_n = \sqrt{520} \approx 22.8\text{ rad/s}$. A 1-tab tap (`0f -> 1f`) covers ~90% of its travel in `~105ms` (~6 frames on a 60Hz panel), which reads visually as an instantaneous jump rather than an eased glide.
- Because `visibilityThreshold` defaults to `0.01f` on the normalized tab axis (`1%` of a tab slot ≈ `1.5–2.5px`), Compose snaps the final ~1% of travel to the resting value early, clipping off the deceleration tail that makes ease-out motion legible to the eye.

Both the dock selection pill (`HomeFloatingBottomDock.kt:137, 1091-1118`) and the lockstep `WarmRootTabsHost` screen slide (`MainAppShell.kt:898-908`) read `MotionTokens.dockInteractiveSpring()`, so tuning this single token fixes the abruptness across both surfaces simultaneously.

Current code:

```kotlin
// app/src/main/java/com/example/hello/ui/theme/MotionTokens.kt:22-26 — current
    // 1. Floating Dock Sliding Indicator Pill spring tokens (ADR-0044: subtle underdamped interactive spring)
    const val PILL_SPRING_DAMPING = Spring.DampingRatioNoBouncy
    const val PILL_SPRING_STIFFNESS = 500f
    const val DOCK_INTERACTIVE_SPRING_DAMPING = 0.88f
    const val DOCK_INTERACTIVE_SPRING_STIFFNESS = 520f
```

```kotlin
// app/src/main/java/com/example/hello/ui/theme/MotionTokens.kt:186-193 — current
    /**
     * Unified interruptible spring for Floating Bottom Dock tab transitions, drag velocity handoff,
     * and lockstep WarmRootTabsHost screen slides (ADR-0044).
     */
    fun dockInteractiveSpring(): SpringSpec<Float> = spring(
        dampingRatio = DOCK_INTERACTIVE_SPRING_DAMPING,
        stiffness = DOCK_INTERACTIVE_SPRING_STIFFNESS
    )
```

```kotlin
// app/src/test/java/com/example/hello/ui/home/DockDragGestureTest.kt:275-280 — current
    @Test
    fun interactiveSpringToken_matchesAdr0044Spec() {
        val spring = com.example.hello.ui.theme.MotionTokens.dockInteractiveSpring()
        assertEquals(0.88f, spring.dampingRatio, 0.001f)
        assertEquals(520f, spring.stiffness, 0.001f)
    }
```

## Target

Lower the spring stiffness to `360f` ($\omega_n \approx 18.97\text{ rad/s}$), soften damping slightly to `0.84f` (calm, barely-perceptible organic settle with < 0.8% overshoot — never bouncy/squishy), and tighten `visibilityThreshold` by 10× to `0.001f` so the pill and screen slide complete their full sub-pixel deceleration tail in `~240–260ms` (within the 300ms UI interaction budget):

```kotlin
// app/src/main/java/com/example/hello/ui/theme/MotionTokens.kt:22-27 — target
    // 1. Floating Dock Sliding Indicator Pill spring tokens (ADR-0044: calm underdamped interactive spring)
    const val PILL_SPRING_DAMPING = Spring.DampingRatioNoBouncy
    const val PILL_SPRING_STIFFNESS = 500f
    const val DOCK_INTERACTIVE_SPRING_DAMPING = 0.84f
    const val DOCK_INTERACTIVE_SPRING_STIFFNESS = 360f
    const val DOCK_INTERACTIVE_SPRING_VISIBILITY_THRESHOLD = 0.001f
```

```kotlin
// app/src/main/java/com/example/hello/ui/theme/MotionTokens.kt:187-196 — target
    /**
     * Unified interruptible spring for Floating Bottom Dock tab transitions, drag velocity handoff,
     * and lockstep WarmRootTabsHost screen slides (ADR-0044).
     */
    fun dockInteractiveSpring(): SpringSpec<Float> = spring(
        dampingRatio = DOCK_INTERACTIVE_SPRING_DAMPING,
        stiffness = DOCK_INTERACTIVE_SPRING_STIFFNESS,
        visibilityThreshold = DOCK_INTERACTIVE_SPRING_VISIBILITY_THRESHOLD
    )
```

```kotlin
// app/src/test/java/com/example/hello/ui/home/DockDragGestureTest.kt:275-282 — target
    @Test
    fun interactiveSpringToken_matchesAdr0044Spec() {
        val spring = com.example.hello.ui.theme.MotionTokens.dockInteractiveSpring()
        assertEquals(0.84f, spring.dampingRatio, 0.001f)
        assertEquals(360f, spring.stiffness, 0.001f)
        assertEquals(0.001f, spring.visibilityThreshold ?: -1f, 0.0001f)
    }
```

## Repo conventions to follow

- All shared spring/easing constants live in `app/src/main/java/com/example/hello/ui/theme/MotionTokens.kt` and are exposed via factory functions (see `MotionTokens.dockPillSpring()` at `MotionTokens.kt:195-199` and `MotionTokens.screenSlideSpring()` at `MotionTokens.kt:205-209`, which already set explicit `visibilityThreshold` values).
- Consumers (`HomeFloatingBottomDock.kt:137` and `MainAppShell.kt:900, 907`) call `MotionTokens.dockInteractiveSpring()` directly and branch on `LocalReducedMotion.current` using `snapTo(targetProgress)` — do not duplicate spring numbers at call sites.
- ADR-0044 (`.docs/adr/0044-floating-bottom-dock-spring-physics-and-g2-squircles.md:8`) documents the canonical spring parameters and must stay synchronized with `MotionTokens.kt` and `DockDragGestureTest.kt`.

## Steps

1. Edit `app/src/main/java/com/example/hello/ui/theme/MotionTokens.kt`:
   - Change `DOCK_INTERACTIVE_SPRING_DAMPING` from `0.88f` to `0.84f`.
   - Change `DOCK_INTERACTIVE_SPRING_STIFFNESS` from `520f` to `360f`.
   - Add `const val DOCK_INTERACTIVE_SPRING_VISIBILITY_THRESHOLD = 0.001f` directly below `DOCK_INTERACTIVE_SPRING_STIFFNESS`.
   - Pass `visibilityThreshold = DOCK_INTERACTIVE_SPRING_VISIBILITY_THRESHOLD` inside `dockInteractiveSpring()`.
2. Edit `app/src/test/java/com/example/hello/ui/home/DockDragGestureTest.kt`:
   - Update `interactiveSpringToken_matchesAdr0044Spec()` (lines 275-280) to assert `dampingRatio = 0.84f`, `stiffness = 360f`, and `visibilityThreshold = 0.001f`.
3. Edit `.docs/adr/0044-floating-bottom-dock-spring-physics-and-g2-squircles.md`:
   - Update line 8 from `(`dampingRatio = 0.88f`, `stiffness = 520f`)` to `(`dampingRatio = 0.84f`, `stiffness = 360f`, `visibilityThreshold = 0.001f`)`.

## Boundaries

- Do NOT modify `HomeFloatingBottomDock.kt` or `MainAppShell.kt` in this plan — both already consume `MotionTokens.dockInteractiveSpring()` and preserve live `Animatable.velocity` on tap interruptions by omitting `initialVelocity` (`HomeFloatingBottomDock.kt:1108-1112`, `MainAppShell.kt:904-908`).
- Do NOT change `PILL_SPRING_DAMPING` (`Spring.DampingRatioNoBouncy`) or `PILL_SPRING_STIFFNESS` (`500f`) — those are separate legacy/fallback constants.
- Do NOT introduce glass/lens shaders, specular rim lighting, or velocity squash-and-stretch (explicitly rejected in ADR-0044).
- Do NOT add new dependencies.
- If lines in `MotionTokens.kt` or `DockDragGestureTest.kt` do not match the verbatim excerpts above (drift since commit `74f1e9a`), STOP and report instead of improvising.

## Verification

- **Mechanical**:
  - Run `./gradlew testDebugUnitTest --tests "com.example.hello.ui.home.DockDragGestureTest"` — expected: `BUILD SUCCESSFUL`, all tests green including `interactiveSpringToken_matchesAdr0044Spec`.
  - Run `./gradlew compileDebugKotlin` — expected: `BUILD SUCCESSFUL` with zero errors.
  - Run `./gradlew installDebug` (when a device such as `25057RN09G` is attached) — expected: `BUILD SUCCESSFUL`.
- **Feel check**: launch Hello on device (`25057RN09G` or emulator), tap between **Home**, **People** (Relationship Tab), and **Timeline**, and confirm:
  - A single tap between adjacent tabs (`Home <-> People`) shows a clear, smooth acceleration-then-deceleration glide (~240–260ms) rather than an abrupt jump, with no noticeable bounce or squishiness.
  - A direct skip (`Home <-> Timeline`) slides cleanly in one smooth arc without expanding the middle tab (`includeMiddleTab = false` stays intact).
  - Rapidly tapping `Home -> Timeline -> Home` mid-flight smoothly reverses direction without velocity snapping or resetting to zero.
  - Dragging and flicking the pill across the dock hands off thumb momentum cleanly into the spring settle without a hard end snap.
  - Set Android Developer Options **Animator duration scale** to `5x` (or `10x`) and confirm the pill decelerates smoothly all the way to sub-pixel rest with no sudden 1% end jump.
  - Toggle Android **Remove animations** (`LocalReducedMotion = true`) and confirm tab switches snap immediately with zero sliding travel.
- **Done when**: `DockDragGestureTest` passes with the updated spring tokens, ADR-0044 matches `MotionTokens.kt`, and both normal-speed and 5x slow-motion checks confirm a calm, clearly eased deceleration tail.
