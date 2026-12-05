# ADR-0045: Material 3 Rounded-Square Quick-Add FAB, Speed-Dial Circle Morph, and Opacity Scrim Backdrop

**Status:** Accepted  
**Date:** 2026-12-01  
**Amends:** [ADR-0044](0044-floating-bottom-dock-spring-physics-and-g2-squircles.md), [ADR-0034](0034-in-place-floating-dock-to-profile-encounter-pill-morph.md)  
**Origin:** `RAM-138`, `RAM-139`

## Context

[ADR-0044](0044-floating-bottom-dock-spring-physics-and-g2-squircles.md) introduced a custom Apple iOS 3-cubic Bezier $G^2$ squircle (`CachedG2SquircleShape`, fixed `13.5.dp` radius) for the **Floating Bottom Dock**'s `60.dp` Quick-Add `+` button and its **Profile Encounter Pill** morph. In practice, this diverged from Material 3's crisp circular-arc FAB geometry, kept a fixed `dp` corner radius rather than scaling proportionally with live button bounds during resizes, and left the 3-tab navigation pill un-dimmed and directly tab-switching while the Speed Dial (`Met Again` / `Add Contact`) was open. We also evaluated adding real-time `RenderEffect` background and navigation-pill blur (`RAM-138`), which introduces per-frame offscreen GPU render passes and API < 31 inconsistency.

## Decision

1. **Standard Material 3 Rounded-Square FAB -> Circle Speed-Dial Morph (`RAM-139`, `RAM-138`)**:
   - Replace `CachedG2SquircleShape` on the **Floating Bottom Dock** Quick-Add `+` button with a standard circular-arc `Outline.Rounded` shape driven by a proportional corner-radius fraction of live rendered bounds (`min(width, height)`), ensuring zero distortion during any layout resize, press scale, or width morph.
   - At rest on root destinations, use Material 3's standard `16.dp` corner radius on `60.dp` (`DOCK_FAB_CORNER_RADIUS_DP = 16f`, proportional ratio `16 / 60 ≈ 0.2667f`).
   - When the Speed Dial opens (`isSpeedDialOpen && !isProfileEncounterMode`), smoothly morph the corner fraction from `16 / 60` to `0.5f` (`30.dp` true circle) in sync with the `45°` `+ -> ×` icon rotation (`200ms`, `MotionTokens.StrongEaseOut`, snapping under `LocalReducedMotion`).
   - When morphing into the **Profile Encounter Pill** (`+ Catching up?`), smoothly interpolate the proportional corner fraction from `16 / 60` to `0.5f` (`height / 2`, full stadium capsule endcaps).
2. **Opacity/Scrim Backdrop Over Real-Time GPU Blur (`RAM-138`)**:
   - Avoid real-time full-screen or dock `RenderEffect` blur during Speed Dial and **Capture Flow** prompts to guarantee smooth frame pacing and identical behavior across API 24–37.
   - Instead, dim both the screen background (scrim) and the 3-tab **Floating Bottom Dock** navigation pill (scrim/opacity recession) whenever the Speed Dial is open — keeping only the circular `×` button and the stacked Speed Dial chips (`Met Again`, `Add Contact`) sharp and full-contrast above the scrim. During **Capture Flow** (`QuickActionSheetHost`), the existing full-screen scrim continues to sit above the entire dock and background.
   - While the Speed Dial is open, tapping anywhere on the dimmed 3-tab navigation pill dismisses the Speed Dial instead of triggering an accidental tab switch (matching tapping the background scrim).
3. **Preserve ADR-0044 Dock Track & Spring Physics**:
   - Keep ADR-0044's velocity-handoff interactive spring (`dampingRatio = 0.84f`, `stiffness = 360f`), exponential deceleration projection, and `4.dp` concentric 3-tab track unchanged.

## Considered Options

- **Full-Screen & Navigation-Pill `RenderEffect` Blur (API 31+)**: Rejected after weighing per-frame GPU offscreen compositing cost and API < 31 visual divergence against Hello's flat monochrome aesthetic (`ADR-0031`).
- **Always-Circle Quick-Add FAB**: Rejected in favor of Material 3's rounded-square resting FAB that deliberately morphs into a circle to signal the active Speed Dial state.
- **Keeping 3-Tab Dock Directly Tappable Under Speed Dial**: Rejected because a visually receded/dimmed navigation pill should behave as part of the dismiss backdrop.

## Consequences

- The Quick-Add `+` button is true to Material 3 at rest (`16.dp` rounded square), gives clear tactile shape feedback by morphing into a circle when Speed Dial opens, and scales its corner radius proportionally across any resize or morph.
- Zero GPU blur overhead is added to Speed Dial or **Capture Flow** transitions, while visual focus on the Speed Dial actions is sharpened by dimming and intercepting the 3-tab navigation pill.
- `SquircleShape.kt` / `CachedG2SquircleShape` remains available as a pure utility if needed elsewhere (keeping existing geometry unit tests intact), while `HomeFloatingBottomDock` uses standard `Outline.Rounded` proportional geometry.
