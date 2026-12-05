# 006 — Smooth Contact Profile Exit Motion (Pure Easing Fix)

**Source Audit:** [profile-enter-vs-exit-motion-audit.md](file:///home/ram/Projects/Hello/.docs/research/profile-enter-vs-exit-motion-audit.md)  
**Interactive Motion Lab:** [profile-exit-motion-lab.html](file:///home/ram/.gemini/antigravity-cli/brain/5651d5cd-afd6-4f2d-bdab-d3843dee2823/profile-exit-motion-lab.html)

---

## Goal

Keep the **exact current appearance and UI behavior** (same `WarmRootTabsHost` `0.92x` depth parallax, same `PersonDetailScreen` slide + fade, same Enter animation, zero new shadows/scrims), and make **only the Exit** smooth by fixing the **easing & timing desyncs**.

---

## Pure Easing Fixes (3 Focused Changes)

### 1. Fix Reverse Dock Morph Easing & Dead-Zone (`DockMotionConfig.kt`)
- **File:** `app/src/main/java/com/example/hello/ui/home/components/DockMotionConfig.kt` (`calculateProfileMorphState`, `isReversing = true`)
- **Problem:** `sweepBackT = easeInOut.transform(phase(r, 0.12f, 0.94f))` waits `42ms` (`0.12f` dead-zone) and uses `StrongEaseInOut (0.77, 0.0, 0.175, 1.0)` on a `LinearEasing` timer—holding capsule travel to `3.8%` at `105ms` (while `PersonDetailScreen` is already 78% gone via `M3EmphasizedEasing`), then whipping through after landing.
- **Fix:**
  - Start the reverse sweep immediately (`phase(r, 0.00f, 0.85f)` — matching Enter's `0.00f..0.85f` window).
  - Drive `sweepBackT` with `M3EmphasizedEasing` (`CubicBezier(0.2f, 0.0f, 0.0f, 1.0f)`) so the dock capsule decelerates in lockstep with `PersonDetailScreen`'s exit curve instead of freezing and whipping.

### 2. Eliminate Double-Easing & `220ms` Cutoff on System / Predictive Back Commit
- **Files:** `app/src/main/java/com/example/hello/ui/navigation/PredictiveBackMotion.kt`, `app/src/main/java/com/example/hello/ui/MainAppShell.kt`
- **Problem:** `ScrubbablePredictiveBackHandler` (`baseFinishDurationMs = 220`) animates `deeperRouteBackProgress` with `M3EmphasizedEasing`, and `MainAppShell` snaps `profileMorphAnimatable` to `1f - deeperRouteBackProgress`—feeding `M3EmphasizedEasing` into `StrongEaseInOut` (collapsing `81.4%` of the dock morph into `27ms`).
- **Fix:**
  - Align `baseFinishDurationMs` on `DeeperRouteBackWrapper` with `MotionTokens.DETAIL_SLIDE_DURATION_MS` (`350ms`).
  - During predictive-back commit (once the finger lifts and `onCommit` / finish animation starts), let `profileMorphAnimatable` animate smoothly with `floatingDockProfileMorphSpec(remainingFraction = profileMorphAnimatable.value)` (`LinearEasing`) rather than snapping to `M3EmphasizedEasing`-warped `deeperRouteBackProgress`—eliminating the `27ms` double-easing spike while keeping 1:1 finger tracking during the active drag scrub.

### 3. Smooth the `depth >= 0.999f` Alpha Step in `WarmRootTabsHost`
- **File:** `app/src/main/java/com/example/hello/ui/navigation/AppNavigation.kt` (`calculateWarmRootDepthTransform`)
- **Problem:** For non-Settings routes (`PersonDetailRoute`), `calculateWarmRootDepthTransform` hard-snaps `alpha: 0f -> 1f` at `depth = 0.999f` on Frame 1 of exit.
- **Fix:** Keep the exact `scale = 1f - (0.08f * clampedDepth)` and `translationX = -clampedDepth * (widthPx / 3f)` appearance, and smoothly ramp `alpha` near `1.0f` (e.g. `((1f - clampedDepth) / 0.15f).coerceIn(0f, 1f)` for `clampedDepth > 0.85f`) so Frame 1 of exit fades in smoothly without a hard pop.

---

## Verification Plan
- **JVM Unit Tests:**
  - Verify `DockMotionConfig.calculateProfileMorphState(..., isReversing = true)` progresses smoothly from `r = 0.0` (no `0.12f` freeze) and reaches `>= 50%` sweep by `r = 0.25`.
  - Verify `calculateWarmRootDepthTransform` keeps `scale = 1f - 0.08f * depth` and has continuous `alpha` across `depth = 0.85f -> 1.0f` (`Δalpha` smooth, no jump at `0.999f`).
- **Build & Suite:** `./gradlew compileDebugKotlin testDebugUnitTest`.
