# 004 — Ease Floating Bottom Dock Tab Label Reveal and Icon Activation

- **Status**: DONE
- **Commit**: `74f1e9a`
- **Severity**: HIGH
- **Category**: Easing & duration / Cohesion
- **Estimated scope**: 3 files (`DockMotionConfig.kt`, `HomeFloatingBottomDock.kt`, `DockDragGestureTest.kt`), ~85 lines changed

## Problem

Inside `NavTabItemContent` (`HomeFloatingBottomDock.kt:1555-1641`), every tab's icon crossfade and label reveal are computed as raw linear functions of `selectionWeightProvider()` (`w`), with zero easing curves, zero directional label settle, and zero icon activation scale:

- **Hard linear label clip (`HomeFloatingBottomDock.kt:1609-1638`)**: `alpha = ((w - 0.12f) / 0.88f).coerceIn(0f, 1f)` and `placeable.place(0, 0)` inside `.clipToBounds()` make the tab label feel like a flat scissor crop. Because `alpha` stays high (`~0.43`) even when half the label is cropped on exit (`w = 0.5`), outgoing glyphs visibly clip against the right edge while incoming glyphs appear with no horizontal ease-out settle.
- **Flat linear icon swap (`HomeFloatingBottomDock.kt:1589-1602`)**: Outlined and filled icons crossfade linearly (`1f - w` and `w`) at a static `1.0x` scale, giving no visual activation cue when a tab gains focus — unlike the Profile Morph label (`FeatheredRevealLabel` at `HomeFloatingBottomDock.kt:795-800`) and Reminder pill (`ProfileReminderPillContent` at `HomeFloatingBottomDock.kt:864-870`) in the same file, which already use `MotionTokens.StrongEaseOut` and GPU `translationX` / `scale`.

Current code:

```kotlin
// app/src/main/java/com/example/hello/ui/home/components/HomeFloatingBottomDock.kt:1555-1641 — current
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
            // Draw-phase crossfade between Outlined & Filled icons (zero per-frame recompositions)
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .aspectRatio(1f),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = outlinedIcon,
                    contentDescription = displayLabel,
                    tint = inactiveColor,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            alpha = (1f - selectionWeightProvider().coerceIn(0f, 1f))
                        }
                )
                Icon(
                    imageVector = filledIcon,
                    contentDescription = null,
                    tint = activeColor,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            alpha = selectionWeightProvider().coerceIn(0f, 1f)
                        }
                )
            }

            Layout(
                content = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.graphicsLayer {
                            val w = selectionWeightProvider().coerceIn(0f, 1f)
                            alpha = ((w - 0.12f) / 0.88f).coerceIn(0f, 1f)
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
```

## Target

Keep all reveal math **draw-phase only (zero per-frame recompositions, zero per-frame object allocations)** and **continuous across `[0f, 1f]`** (so mid-flight reversals and continuous thumb drag scrubbing never flicker):

1. **Constants & allocation-free helpers in `DockMotionConfig.kt`**:
   - `const val TAB_LABEL_ALPHA_START_WEIGHT = 0.25f` — label alpha stays `0f` for `w <= 0.25f` so outgoing labels fade cleanly to invisible before the slot clips letters.
   - `const val TAB_LABEL_REVEAL_SLIDE_DP = 6f` — subtle `6.dp -> 0.dp` GPU `translationX` settle shaped by `MotionTokens.StrongEaseOut` (`CubicBezierEasing(0.23f, 1.0f, 0.32f, 1.0f)`) across the visible `[0.25f, 1.0f]` label window.
   - `const val TAB_ICON_FILLED_ENTER_SCALE = 0.92f` — activating filled icon blooms `0.92f -> 1.0f` via `MotionTokens.StrongEaseOut` (never `scale(0)`).
   - `const val TAB_ICON_OUTLINE_EXIT_SCALE = 0.96f` — outgoing outlined icon recedes `1.0f -> 0.96f` via `MotionTokens.StrongEaseOut`.
   - Smoothstep (`t * t * (3f - 2f * t)`) for icon crossfade alpha (`0.5 / 0.5` at `w = 0.5`, smooth C1 endpoints) and label alpha (`0.0` at `w <= 0.25`, `0.26` at `w = 0.5`, `1.0` at `w = 1.0`).
   - Under `isReducedMotion == true`, `translationX` is `0f` and icon `scaleX`/`scaleY` remain `1f` while opacity crossfade is preserved.

```kotlin
// app/src/main/java/com/example/hello/ui/home/components/DockMotionConfig.kt — target constants & helpers
    // Tab label reveal & icon activation draw-phase easing tokens (Plan 004)
    const val TAB_LABEL_ALPHA_START_WEIGHT = 0.25f
    const val TAB_LABEL_REVEAL_SLIDE_DP = 6f
    const val TAB_ICON_FILLED_ENTER_SCALE = 0.92f
    const val TAB_ICON_OUTLINE_EXIT_SCALE = 0.96f

    private fun smoothStep(t: Float): Float {
        val clamped = t.coerceIn(0f, 1f)
        return clamped * clamped * (3f - 2f * clamped)
    }

    fun calculateTabIconCrossfadeAlpha(weight: Float): Float = smoothStep(weight)

    fun calculateTabFilledIconScale(weight: Float, isReducedMotion: Boolean): Float {
        if (isReducedMotion) return 1f
        val eased = MotionTokens.StrongEaseOut.transform(weight.coerceIn(0f, 1f))
        return TAB_ICON_FILLED_ENTER_SCALE + (1f - TAB_ICON_FILLED_ENTER_SCALE) * eased
    }

    fun calculateTabOutlinedIconScale(weight: Float, isReducedMotion: Boolean): Float {
        if (isReducedMotion) return 1f
        val eased = MotionTokens.StrongEaseOut.transform(weight.coerceIn(0f, 1f))
        return 1f - (1f - TAB_ICON_OUTLINE_EXIT_SCALE) * eased
    }

    fun calculateTabLabelRevealAlpha(weight: Float): Float {
        val normalized = ((weight.coerceIn(0f, 1f) - TAB_LABEL_ALPHA_START_WEIGHT) /
            (1f - TAB_LABEL_ALPHA_START_WEIGHT)).coerceIn(0f, 1f)
        return smoothStep(normalized)
    }

    fun calculateTabLabelSlideOffsetDp(weight: Float, isReducedMotion: Boolean): Float {
        if (isReducedMotion) return 0f
        val normalized = ((weight.coerceIn(0f, 1f) - TAB_LABEL_ALPHA_START_WEIGHT) /
            (1f - TAB_LABEL_ALPHA_START_WEIGHT)).coerceIn(0f, 1f)
        val eased = MotionTokens.StrongEaseOut.transform(normalized)
        return (1f - eased) * TAB_LABEL_REVEAL_SLIDE_DP
    }
```

```kotlin
// app/src/main/java/com/example/hello/ui/home/components/HomeFloatingBottomDock.kt — target NavTabItemContent body
@Composable
private fun NavTabItemContent(
    tab: HomeNavTab,
    customLabel: String?,
    selectionWeightProvider: () -> Float,
    modifier: Modifier = Modifier
) {
    val isReducedMotion = LocalReducedMotion.current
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
            // Draw-phase crossfade + micro-scale between Outlined & Filled icons (zero per-frame recompositions)
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .aspectRatio(1f),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = outlinedIcon,
                    contentDescription = displayLabel,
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
```

## Repo conventions to follow

- All Floating Bottom Dock motion math and constants live in `app/src/main/java/com/example/hello/ui/home/components/DockMotionConfig.kt` as pure, unit-tested functions (see `calculateProfileMorphState` and `calculateThreeTabOpticalSlotWidths` in the same file).
- GPU-only draw-phase label reveals with `translationX` + `alpha` follow the exemplar in `FeatheredRevealLabel` at `HomeFloatingBottomDock.kt:795-799`.
- Reduced motion is read via `val isReducedMotion = LocalReducedMotion.current` (already imported in `HomeFloatingBottomDock.kt`, used at line 153): movement (`translationX`, `scale`) is disabled while opacity crossfade remains.

## Steps

1. Edit `app/src/main/java/com/example/hello/ui/home/components/DockMotionConfig.kt`:
   - Add `TAB_LABEL_ALPHA_START_WEIGHT = 0.25f`, `TAB_LABEL_REVEAL_SLIDE_DP = 6f`, `TAB_ICON_FILLED_ENTER_SCALE = 0.92f`, and `TAB_ICON_OUTLINE_EXIT_SCALE = 0.96f` near the other dock motion constants (below line 78).
   - Add `smoothStep`, `calculateTabIconCrossfadeAlpha`, `calculateTabFilledIconScale`, `calculateTabOutlinedIconScale`, `calculateTabLabelRevealAlpha`, and `calculateTabLabelSlideOffsetDp` as shown in the Target section.
2. Edit `app/src/main/java/com/example/hello/ui/home/components/HomeFloatingBottomDock.kt`:
   - Inside `NavTabItemContent` (lines 1555-1641), read `val isReducedMotion = LocalReducedMotion.current` and replace the three `graphicsLayer` blocks (outlined icon, filled icon, label `Row`) with the exact Target code above.
   - Keep `revealedWidth = (placeable.width * w).roundToInt()` unchanged so the measured label width stays synchronized with `calculateThreeTabOpticalSlotWidths`.
3. Edit `app/src/test/java/com/example/hello/ui/home/DockDragGestureTest.kt`:
   - Add unit tests verifying:
     - `calculateTabLabelRevealAlpha(0f) == 0f`, `calculateTabLabelRevealAlpha(0.25f) == 0f`, `calculateTabLabelRevealAlpha(1f) == 1f`, and monotonic increase across `0.25f..1.0f`.
     - `calculateTabLabelSlideOffsetDp(0.25f, false) == 6f`, `calculateTabLabelSlideOffsetDp(1f, false) == 0f`, and `calculateTabLabelSlideOffsetDp(0.5f, true) == 0f` under reduced motion.
     - `calculateTabFilledIconScale(0f, false) == 0.92f`, `calculateTabFilledIconScale(1f, false) == 1f`, `calculateTabOutlinedIconScale(0f, false) == 1f`, `calculateTabOutlinedIconScale(1f, false) == 0.96f`, and both return `1f` when `isReducedMotion == true`.
     - `calculateTabIconCrossfadeAlpha(0.5f) == 0.5f`, `0f` at `0f`, `1f` at `1f`.

## Boundaries

- Do NOT change `revealedWidth = (placeable.width * w).roundToInt()` or `DockMotionConfig.calculateThreeTabOpticalSlotWidths(...)` — optical per-tab pill widths (`Home 104dp`, `People 110dp`, `Timeline 124dp`) and `includeMiddleTab = false` direct skips must remain untouched.
- Do NOT introduce `CompositingStrategy.Offscreen` or `BlurEffect` inside `NavTabItemContent` — keep tab items lightweight with pure transform/opacity `graphicsLayer` ops only.
- Do NOT allocate objects (such as data classes or `Pair`/`Triple`) inside the `graphicsLayer { ... }` lambdas.
- Do NOT add new dependencies.
- If `NavTabItemContent` (lines 1555-1641) does not match the verbatim excerpt above (drift since commit `74f1e9a`), STOP and report instead of improvising.

## Verification

- **Mechanical**:
  - Run `./gradlew testDebugUnitTest --tests "com.example.hello.ui.home.DockDragGestureTest"` — expected: `BUILD SUCCESSFUL`, all existing and new tab-reveal tests pass.
  - Run `./gradlew compileDebugKotlin` — expected: `BUILD SUCCESSFUL`.
  - Run `./gradlew installDebug` (when a device such as `25057RN09G` is attached) — expected: `BUILD SUCCESSFUL`.
- **Feel check**: launch Hello on device (`25057RN09G` or emulator), switch across **Home**, **People** (Relationship Tab), and **Timeline**, and also scrub slowly with a horizontal drag, and confirm:
  - Set Android Developer Options **Animator duration scale** to `5x` (or `10x`):
    - The incoming tab label fades in softly and settles `6.dp -> 0.dp` horizontally into place instead of appearing as a hard vertical wipe.
    - The outgoing tab label fades completely to `0` alpha before the narrowing slot can slice through its letters.
    - The incoming filled icon subtly blooms (`0.92x -> 1.0x`) while the outgoing outlined icon softly recedes (`1.0x -> 0.96x`) with a balanced 50/50 midpoint crossfade.
  - Slowly drag back and forth across `Home <-> People <-> Timeline` and confirm zero opacity flicker or horizontal jump when reversing direction mid-drag.
  - Toggle Android **Remove animations** (`LocalReducedMotion = true`) and confirm there is zero icon scale or label slide while icons and labels still switch cleanly.
- **Done when**: all unit tests pass, zero allocations occur inside `graphicsLayer`, and slow-motion inspection confirms smooth label settle, clean clip-free exit fade, and subtle icon activation scale.
