# Research: Optical Geometry & Math-Driven Pills, Navbars, and Toasts in Hello

**Date:** 2026-11-28  
**Project Baseline:** `minSdk = 24`, `compileSdk = 37`, `targetSdk = 37` ([app/build.gradle.kts](file:///home/ram/Projects/Hello/app/build.gradle.kts#L11-L18)), Compose BOM `2026.02.01` ([libs.versions.toml](file:///home/ram/Projects/Hello/gradle/libs.versions.toml#L10)), zero third-party graphics/physics dependencies, connected test device `25057RN09G` running **Android 16 (API 36)**.

---

## Part 1 — Exact Optical Math From Your 7 Reference Images (100% Ready for Hello Today)

Your 7 reference screenshots are **not** about heavy GPU shaders — they are about **optical geometry and typographic alignment math** for pills, icon buttons, and multi-line toast/card rows. Every single formula works on **API 24–37 with zero dependencies, zero GPU overhead, and 100% alignment with Hello's Minimalist Monochrome & Seamlessness philosophy** ([.agents/DESIGN.md](file:///home/ram/Projects/Hello/.agents/DESIGN.md)).

### 1.1 Pill Optical Padding & Concentric Icon Math (Images 1–4)

Standard symmetrical pill padding (`padding(horizontal = px, vertical = py)` on `CircleShape`) produces two subtle optical flaws:

1. **Off-Center Leading Icon:** A stadium pill's semicircular endcap has radius $R_{\text{pill}} = p_y + \frac{\text{lh}}{2}$ (half the pill height). When $p_x > p_y$ (e.g., `16dp` horizontal vs. `8dp` vertical), a circular leading icon sits $p_x - p_y$ to the right of the semicircle's geometric center — visibly breaking concentricity.
   - **Fix (Concentric Start):** Size or inset the leading icon so its start padding equals its vertical margin (`(pillHeight - iconSize) / 2`, or `startPadding = py` when `iconSize == lh`). Now top, bottom, and left clearance around the circular icon are identical (`8dp` all around).
2. **Optical Space Loss on the Curved Trailing Edge (The $\pi$ Formula):** Against a semicircular cap of radius $R_{\text{pill}}$, the horizontal distance from a rectangular text box to the pill's outer curve shrinks near the top and bottom corners. Integrating the missing corner area across the pill's height $2 R_{\text{pill}}$:
   - Missing corner area for two rounded corners of radius $r \le R_{\text{pill}}$:
     $$A_{\text{missing}} = 2 r^2 \left(1 - \frac{\pi}{4}\right)$$
   - Average horizontal space lost across the full pill height $2 R_{\text{pill}}$:
     $$\Delta_{\text{edge}} = \frac{2 r^2 \left(1 - \frac{\pi}{4}\right)}{2 R_{\text{pill}}} = r \cdot \left(1 - \frac{\pi}{4}\right) \cdot \frac{r}{R_{\text{pill}}} \approx 0.2146 \cdot \frac{r^2}{R_{\text{pill}}}$$
   - **Full stadium pill ($r = R_{\text{pill}}$):** $\Delta_{\text{edge}} \approx 0.2146 \cdot R_{\text{pill}}$. Adding $\Delta_{\text{edge}}$ to the trailing padding (`endPadding = px + edge`) restores the true average optical breathing room (e.g. `16dp + 4.3dp ≈ 20dp` so average optical width equals `16dp`, not `12dp`).
   - **Dynamic pill-to-squircle morph (e.g., `TonalFilterPill`, `r = 14dp → 8dp`):** Because $\Delta_{\text{edge}}$ scales with $r^2 / R_{\text{pill}}$, it naturally reduces from `3.0dp` (stadium pill) to `0.98dp` (`8dp` squircle) and `0dp` (sharp rectangle).
3. **Cap-Height-Aware Gap:**
   $$\text{gap} = \max\!\left(p_y,\; p_x - \frac{\text{lineHeight} - \text{capHeight}}{2}\right)$$
   Compensates for font half-leading so the horizontal gap between the leading icon and uppercase letters feels optically balanced with the vertical padding.

### 1.2 First-Line Icon Alignment in Multi-Line Containers (Images 5–7)

Using `Row(verticalAlignment = Alignment.CenterVertically)` next to wrapping text causes the leading icon to float down into the middle of lines 2–3 (`Not on the first line ✗`).

- **Fix (First-Line Lock):** Use `Row(verticalAlignment = Alignment.Top)` and offset the leading icon vertically by half the difference between the first line's exact `lineHeight` (`1lh`) and the icon's size:
  $$\text{iconTopOffset} = \frac{\text{lineHeight} - \text{iconSize}}{2}$$
  - `16dp` icon next to `24sp` line-height → `(24 - 16) / 2 = 4dp` top padding (dead-center on line 1).
  - `24dp` icon next to `24sp` line-height → `0dp` top padding (dead-center on line 1).
  - If `iconSize > lineHeight` (e.g. `22dp` icon next to `20sp` line-height), apply `(iconSize - lineHeight) / 2` top padding to the `Text` instead so line 1 and the icon stay centered on each other!
  - In Jetpack Compose, `with(LocalDensity.current) { style.lineHeight.toDp() }` automatically respects user **Font Scale** accessibility settings (unlike hardcoded `4.dp`!).

### 1.3 Direct Audit of Hello's Existing Pills & Toasts

Every flaw demonstrated in your 7 screenshots currently exists in Hello and can be upgraded cleanly:

| Hello Component | Current Implementation | Exact Optical Math Finding |
| :--- | :--- | :--- |
| **[HelloToastPill](file:///home/ram/Projects/Hello/app/src/main/java/com/example/hello/ui/components/HelloToastHost.kt#L639-L682)** | `CircleShape` pill, `verticalAlignment = Alignment.CenterVertically`, `padding(horizontal = 16.dp, vertical = 11.dp)`, `18.dp` icon, `maxLines = 2` (`20.sp` lineHeight). | **Both rules apply!** (1) When a toast wraps to 2 lines, the icon drifts off line 1 — fix via `Alignment.Top` + `(lineHeight - iconSize) / 2` (`1.dp` at 1× font scale, scales dynamically!). (2) Symmetric `16.dp` padding makes the leading circular icon off-center (`11.dp` vertical vs `16.dp` left) and leaves trailing text ~`4.7.dp` optically cramped on non-action toasts (`R ≈ 22dp`, `22 × 0.2146 ≈ 4.7dp`). |
| **[SpeedDialChip](file:///home/ram/Projects/Hello/app/src/main/java/com/example/hello/ui/home/components/HomeFloatingBottomDock.kt#L1614-L1655)** | `60.dp` stadium pill (`R = 30.dp`), `padding(horizontal = 20.dp)`, `22.dp` icon + `8.dp` spacer + label (`"Met Again"` / `"Add Contact"`). | Leading `22.dp` icon vertical margin is `(60 - 22) / 2 = 19.dp` (nearly concentric at `20.dp`), **but** the `30.dp` semicircular right cap eats `30 × 0.2146 ≈ 6.4.dp` of optical width! Changing padding to `start = 19.dp, end = 26.dp` makes the trailing text visually match the left icon's breathing room. |
| **[Floating Bottom Dock Pill](file:///home/ram/Projects/Hello/app/src/main/java/com/example/hello/ui/home/components/HomeFloatingBottomDock.kt#L1526-L1610)** (`NavTabItemContent`, `MorphActionPillContent`, `ProfileReminderPillContent`) | `52–60.dp` stadium pills (`R = 26–30.dp`), geometrically centered `Row(Icon + Spacer + Text)`. | Because the left side is a compact icon (`20–22.dp`) and the right side is text facing a `26–30.dp` semicircle (`Δ ≈ 5.6–6.4.dp`), mathematically centering `[Icon + Text]` makes the cluster feel ~`2.5–3.dp` right-heavy. A subtle optical start-bias (`padding(end = 3.dp)` inside the active pill / `Profile Encounter Pill` / `Profile Reminder Pill`) centers the content *perceptually*. |
| **[TonalFilterPill & TonalTagPill](file:///home/ram/Projects/Hello/app/src/main/java/com/example/hello/ui/components/TonalTagPill.kt#L49-L67)** | `28.dp` height (`R = 14.dp`), `12.dp × 6.dp` symmetric padding, morphs `14.dp → 8.dp` squircle (`ADR-0038`), optional `leadingIcon`. | On icon-bearing `TonalFilterPill`s, concentric start (`~7–8.dp`) + $\pi$-compensated end (`12.dp + 3.dp = 15.dp` when pill) fixes off-center icons cleanly. *(Note: text-only `TonalTagPill` tokens are codified in `ADR-0038` / `DESIGN.md` as uniform `12.dp × 6.dp`, so check before changing text-only tags.)* |

### 1.4 Reusable Zero-Dependency Kotlin Helper Blueprint (`OpticalGeometry.kt`)

```kotlin
package com.example.hello.ui.components

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI

object OpticalGeometry {
    /** Exact area-ratio constant: 1 - pi/4 ≈ 0.21460184f */
    const val CORNER_OPTICAL_LOSS_FACTOR: Float = (1.0 - PI / 4.0).toFloat()

    /**
     * Optical trailing padding compensation for rounded containers:
     * edge = r * (1 - pi/4) * (r / pillRadius)
     */
    fun cornerOpticalCompensation(
        cornerRadius: Dp,
        pillHeight: Dp
    ): Dp {
        val pillRadius = (pillHeight.value / 2f).coerceAtLeast(0.001f)
        val r = cornerRadius.value.coerceIn(0f, pillRadius)
        return (r * CORNER_OPTICAL_LOSS_FACTOR * (r / pillRadius)).dp
    }

    /**
     * Computes concentric start padding (for a leading circular icon) and
     * pi-compensated end padding (for trailing text) inside a pill.
     */
    fun iconLabelPillPadding(
        verticalPadding: Dp,
        horizontalPadding: Dp,
        pillHeight: Dp,
        iconSize: Dp,
        cornerRadius: Dp = pillHeight / 2f
    ): PaddingValues {
        val concentricStart = ((pillHeight - iconSize) / 2f).coerceAtLeast(verticalPadding)
        val opticalEnd = horizontalPadding + cornerOpticalCompensation(cornerRadius, pillHeight)
        return PaddingValues(
            start = concentricStart,
            top = verticalPadding,
            end = opticalEnd,
            bottom = verticalPadding
        )
    }

    /**
     * First-line icon vertical alignment for multi-line Row(Alignment.Top):
     * returns Pair(iconTopPadding, textTopPadding) so icon center locks onto line 1's center.
     */
    fun firstLineAlignmentOffsets(
        firstLineHeight: Dp,
        iconSize: Dp
    ): Pair<Dp, Dp> {
        val delta = (firstLineHeight - iconSize) / 2f
        return if (delta >= 0.dp) {
            delta to 0.dp
        } else {
            0.dp to (-delta)
        }
    }
}
```

---

## Part 2 — Companion Motion & GPU Math Techniques (Physics, Squircles & AGSL Shaders)

## 1. Short Answer: Can You Implement Motion/Shader Math in Hello Too?

**Yes — almost all of it, with zero new dependencies.**

Hello's **Floating Bottom Dock** ([HomeFloatingBottomDock.kt](file:///home/ram/Projects/Hello/app/src/main/java/com/example/hello/ui/home/components/HomeFloatingBottomDock.kt)) already has the exact architectural seams needed:
- A continuous `0f..2f` `Animatable` + `VelocityTracker` drag engine ([HomeFloatingBottomDock.kt](file:///home/ram/Projects/Hello/app/src/main/java/com/example/hello/ui/home/components/HomeFloatingBottomDock.kt#L1098-L1327)).
- A GPU-only `graphicsLayer` selection pill with zero per-frame recompositions ([HomeFloatingBottomDock.kt](file:///home/ram/Projects/Hello/app/src/main/java/com/example/hello/ui/home/components/HomeFloatingBottomDock.kt#L1330-L1353)).
- Pre-wired `MotionTokens.dockPillProgressSpring()` (`damping = 1.0f`, `stiffness = 500f`, currently unused) ([MotionTokens.kt](file:///home/ram/Projects/Hello/app/src/main/java/com/example/hello/ui/theme/MotionTokens.kt#L182-L185)).
- Your connected device (`API 36`) supports **Android 13+ AGSL `RuntimeShader`**, **`RenderEffect.createRuntimeShaderEffect`**, and **Android 14+ fine-grained haptic ticks**, while `minSdk = 24` requires clean fallbacks for older devices.

The real filter isn't technical capability — it's **Hello's design invariants** ([.agents/DESIGN.md](file:///home/ram/Projects/Hello/.agents/DESIGN.md#L165-L173), [CODING_STANDARDS.md](file:///home/ram/Projects/Hello/CODING_STANDARDS.md#L15)): strict Minimalist Monochrome (no rainbow chromatic aberration), purposeful `<300ms` motion on high-frequency tab switches (no sluggish jelly wobble), zero per-frame shader/path allocations, and full `LocalReducedMotion` fallbacks.

---

## 2. Technique-by-Technique Breakdown (Math, Primary Sources & Feasibility)

### Tier 1 — High-Impact Physics & Geometry (API 24+, Zero Dependencies, Fits Hello Best)

#### 1.1 Velocity-Preserving Spring Handoff & Momentum Projection
- **Primary Source:** Apple WWDC 2018 *"Designing Fluid Interfaces"* (second-order spring differential equation $m\ddot{x} + c\dot{x} + kx = 0$ + exponential decay velocity projection); Android Compose [`Animatable.animateTo(initialVelocity)`](https://developer.android.com/develop/ui/compose/animation/value-based#animatable) & `SpringSpec`.
- **The Math:**
  - **Momentum Projection** (predicting where a flicked pill wants to land using deceleration rate $r \approx 0.998$):
    $$d_{\text{projected}} = \frac{(v / 1000) \cdot r}{1 - r}, \qquad x_{\text{target}} = \text{nearestTab}(x + d_{\text{projected}})$$
  - **Velocity Handoff:** Instead of switching from a finger drag into a fixed `380ms` duration tween ([HomeFloatingBottomDock.kt](file:///home/ram/Projects/Hello/app/src/main/java/com/example/hello/ui/home/components/HomeFloatingBottomDock.kt#L141)), pass the live pointer release velocity (normalized to tab units/sec: `velocityPxPerSec / inactiveSlotWidthPx`) straight into `pillAnimatable.animateTo(targetProgress, animationSpec = spring(dampingRatio = 0.88f, stiffness = 520f), initialVelocity = normalizedVelocity)`.
- **Feasibility in Hello:** **Trivial & huge feel upgrade.** `VelocityTracker` is already wired in `DockTabsLayer` (`line 1199`), and `Animatable` natively preserves momentum when interrupted mid-flight.

#### 1.2 Area-Preserving Velocity Squash-and-Stretch
- **Primary Source:** Classic Disney animation volume preservation ($s_x \cdot s_y = 1$) applied to Compose draw-phase `Modifier.graphicsLayer`.
- **The Math:**
  - From instantaneous pill velocity $v = \text{pillAnimatable.velocity}$ (or drag $\Delta x / \Delta t$), compute a smooth bounded horizontal stretch using $\tanh$ so extreme flicks saturate smoothly without exploding:
    $$s_x = 1 + \alpha \cdot \tanh\!\left(\frac{|v|}{v_0}\right), \qquad s_y = \frac{1}{s_x}$$
  - Keeping $\alpha \in [0.04, 0.07]$ (max `1.06×` wide / `0.94×` tall during fast flicks, `1.00×` at rest or slow drags) makes the selection pill feel physically tangible and weighted without violating `.agents/DESIGN.md`'s rule against decorative bounce.
- **Feasibility in Hello:** **Very high (API 24+).** Plugs straight into the selection pill's existing `graphicsLayer` (`lines 1335–1351`) — zero layout invalidations, zero allocations, snaps to `1f` under `LocalReducedMotion`.

#### 1.3 Parametric $G^2$-Continuous Squircles (Corner Smoothing)
- **Primary Source:** Figma Engineering — Daniel Furse, *"Desperately Seeking Squircles"* (Bézier–Arc–Bézier hybrid with smoothing parameter $s \in [0, 1]$ eliminating the curvature discontinuity $G_1 \to G_0$ where straight segments meet circular arcs); Android [`androidx.graphics.shapes.RoundedPolygon`](https://developer.android.com/develop/ui/compose/graphics/draw/shapes) (`CornerRounding(radius, smoothing)` — already transitively bundled with Compose Material 3).
- **The Math:**
  - A pure Lamé superellipse $\left|\frac{x}{a}\right|^n + \left|\frac{y}{b}\right|^n = 1$ lacks an independent corner-radius parameter.
  - Figma's parametric corner (and `androidx.graphics.shapes`'s `CornerRounding(radius, smoothing = 0.6f)`) wraps each circular arc with symmetric cubic Bézier transition ramps so curvature eases smoothly from $0 \to 1/r \to 0$.
- **Where it actually helps in Hello:**
  - **Does NOT visibly change full stadium pills** (a `30.dp` radius on a `60.dp`-tall dock or selection pill is already a pure semicircle with no straight vertical edge).
  - **Shines on the `20.dp` Quick-Add `+` FAB** ([HomeFloatingBottomDock.kt](file:///home/ram/Projects/Hello/app/src/main/java/com/example/hello/ui/home/components/HomeFloatingBottomDock.kt#L689)) and its `20dp -> 30dp` Profile Morph (and even eliminates the current per-frame `RoundedCornerShape(radiusDp.dp)` allocation at `line 689` by caching the outline/path!), plus selected `8.dp` **Tonal Tag Pill** squircles (`ADR-0038`).

#### 1.4 Asymptotic Rubber-Band Overscroll (Opt-In)
- **Primary Source:** Apple WWDC 2018 *"Designing Fluid Interfaces"* rubber-band resistance curve.
- **The Math:**
  $$\text{offset}(x) = \frac{x \cdot D \cdot c}{x + D \cdot c} \qquad (c \approx 0.55,\; D = \text{dock width})$$
  - Gives soft diminishing return when pushing past Home (`0f`) or Timeline (`2f`), springing cleanly back to `0` on release.
- **Constraint in Hello:** Keep logical `progress` strictly clamped to `0f..2f` (so `DockDragGestureTest.kt` and `WarmRootTabsHost` stay untouched) and apply rubber-band strictly as a bounded visual `overscrollPx` (`±4–6dp`) on the pill or outer capsule. *(Note: during RAM-121 grilling you opted for firm inner-edge clamping, so treat this as optional if you want to revisit edge feel.)*

---

### Tier 2 — GPU Math & Shaders on Android 13+ / API 33+ (Zero Dependencies, Graceful API 24–32 Fallback)

#### 2.1 AGSL `RuntimeShader` — Achromatic Specular Edge Lighting & Interior Lens Magnification
- **Primary Source:** Android Graphics Shading Language ([AGSL `RuntimeShader` & `RenderEffect.createRuntimeShaderEffect`](https://developer.android.com/develop/ui/views/graphics/agsl)), API 33+ (`Build.VERSION_CODES.TIRAMISU`); Inigo Quilez — [*2D Distance Functions*](https://iquilezles.org/articles/distfunctions2d/).
- **The Math:**
  - **Rounded Box SDF** (exact distance from any pixel $p$ to the sliding pill of half-size $b$ and radius $r$):
    $$d(p) = \|\max(|p| - b + r,\, 0)\| + \min(\max(q_x, q_y),\, 0) - r$$
  - **Surface Normal** from the analytical/finite-difference gradient $\vec{n} = \nabla d(p)$ near the rim ($|d| < w_{\text{rim}}$).
  - **Two Monochrome-Safe Effects:**
    1. **Touch/Velocity-Reactive Specular Sheen (`ShaderBrush`):** Subtle directional Fresnel/rim highlight along the top/leading edge of the selection pill that shifts gently with thumb X / velocity — stays 100% achromatic (no rainbow dispersion, honoring `ADR-0031` and `HAS_DOCK_BORDER = false`).
    2. **Subtle Icon/Label Lens Magnification (`RenderEffect.createRuntimeShaderEffect` on `TabsRow`):** Displaces pixel lookups (`composable.eval(fragCoord - normal * k)`) slightly inside the sliding pill's SDF so icons & text gently magnify (`~1.03×–1.05×`) as the pill glides over them — single GPU pass, zero backdrop capture overhead!
- **Feasibility in Hello:** **High on API 33+ (including your API 36 phone).** Instantiate `RuntimeShader` once via `remember`, mutate only uniforms in `graphicsLayer` / `drawWithContent`, gate with `Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !isReducedMotion`, and fall back to the existing clean pill on API 24–32.

#### 2.2 AGSL Signed Distance Field Metaball (`smin`) Liquid Merging
- **Primary Source:** Inigo Quilez — [*Smooth Minimum (`smin`)*](https://iquilezles.org/articles/smin/).
- **The Math:**
  - Polynomial smooth minimum blending two capsule SDFs $d_1, d_2$ with organic meniscus radius $k$:
    $$h = \text{clamp}\!\left(0.5 + 0.5 \cdot \frac{d_2 - d_1}{k},\; 0,\; 1\right), \qquad \text{smin}(d_1, d_2, k) = \text{mix}(d_2, d_1, h) - k \cdot h \cdot (1 - h)$$
- **Feasibility & Trade-offs in Hello:**
  - **Single-pass AGSL SDF** renders razor-sharp merged silhouettes without the blurry/muddy halo or broken `shadowElevation` of the older blur+alpha-threshold `ColorMatrix` trick.
  - **ADR Caveat:** Bridging the left navigation capsule and right `+` FAB across the `14.dp` gap during Profile Morph would require amending [ADR-0034](file:///home/ram/Projects/Hello/.docs/adr/0034-in-place-floating-dock-to-profile-encounter-pill-morph.md) (which currently specifies two crisp, separated capsules with a locked `14.dp` gap). Inside the 3-tab track, a subtle `smin` trail/droplet behind the moving selection pill avoids conflicting with `ADR-0034`.

#### 2.3 Progressive Micro-Detent Haptics (API 31+ / 34+)
- **Primary Source:** Android `HapticFeedbackConstants.SEGMENT_FREQUENT_TICK` (API 34+) & `VibrationEffect.Composition.PRIMITIVE_LOW_TICK` (API 31+); Hello's centralized [HelloHaptics.kt](file:///home/ram/Projects/Hello/app/src/main/java/com/example/hello/ui/haptics/HelloHaptics.kt#L24-L183).
- **Feasibility in Hello:** **High.** Adding a finer detent haptic type (`SEGMENT_FREQUENT_TICK` on API 34+ → `CLOCK_TICK` fallback on older APIs) pairs cleanly with velocity-coupled spring settles or rubber-band edge resistance.

---

### Tier 3 — True "Liquid Glass" Backdrop Refraction (Possible, Highest Architectural Cost)

- **Primary Source:** Apple WWDC25 Liquid Glass optical refraction; open-source Android Compose reference [`Kyant0/AndroidLiquidGlass` (`Backdrop`)](https://github.com/Kyant0/AndroidLiquidGlass) using `RenderNode` / `rememberGraphicsLayer()` + chained `RenderEffect.createBlurEffect` + AGSL refraction shader.
- **Why It's Expensive in Hello:**
  - In [MainAppShell.kt](file:///home/ram/Projects/Hello/app/src/main/java/com/example/hello/ui/MainAppShell.kt#L631-L756), `FloatingDockOverlay` is a **sibling overlay above `WarmRootTabsHost`**. A `RenderEffect` on the dock only sees the dock's own pixels — it cannot sample scrolling cards behind it automatically.
  - True backdrop refraction requires recording `WarmRootTabsHost` (or its bottom strip) into a Compose `GraphicsLayer` (`rememberGraphicsLayer()`) on every scroll frame and feeding that buffer into an AGSL shader behind the dock.
  - **Verdict:** Achievable on API 33+ (your API 36 phone handles it well), **but** adds continuous offscreen-pass GPU overhead on scrolling screens, adds complexity to `MainAppShell.kt`, and risks clashing with Hello's calm, opaque minimalist aesthetic (`ADR-0031`, `DESIGN.md`) unless kept strictly monochrome and lightly frosted.

---

## 3. Summary Feasibility Matrix for Hello

| Effect | API Gate | Deps | Frame Cost | Fits Hello's Design Invariants? | Recommendation |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **Velocity-handoff spring + projection** | API 24+ | None | Negligible | **100% Yes** (feels natural & interruptible) | **Build first** |
| **Subtle area-preserving squash & stretch** | API 24+ | None | Negligible (GPU `graphicsLayer`) | **Yes** if tightly capped (`≤ 1.06×`) | **Build first** |
| **$G^2$ Squircle on `+` FAB & tags** | API 24+ | None (`graphics-shapes` in M3) | Negligible (cached `Path`) | **100% Yes** (also removes alloc at `L689`) | **Build first** |
| **AGSL achromatic specular sheen + subtle icon lens** | API 33+ (24–32 fallback) | None | Very low (single GPU pass) | **Yes** if monochrome (zero RGB dispersion) | **Great Phase 2** |
| **Damped edge rubber-banding** | API 24+ | None | Negligible | **Optional** (revisits firm-clamp choice) | **Opt-in** |
| **AGSL SDF `smin` metaball liquid bridge** | API 33+ | None | Low | **Partial** (amends ADR-0034 if bridging FAB gap) | **Opt-in / prototype first** |
| **True scrolling-backdrop Liquid Glass** | API 33+ | None or `Backdrop` lib | Moderate–High (per-frame offscreen capture) | **Low** (heavy for monochrome minimal CRM) | **Skip unless specifically desired** |

---

## 4. Guardrails If We Implement Any of These

1. **Zero per-frame allocations (`CODING_STANDARDS.md:15`):** `remember` every `RuntimeShader`, cache any custom squircle `Path` by `(size, radius)`, and only update floats/uniforms inside `graphicsLayer` or `drawWithContent`.
2. **Never pre-compile shaders in `HelloApplication` (`AGENTS.md:18`):** Keeps `QuickCaptureActivity` startup well under `50ms`.
3. **Strict `LocalReducedMotion` compliance (`DESIGN.md:407`):** Disable squash-and-stretch, rubber-banding, metaball distortion, and AGSL lens/refraction shaders whenever `reduceAnimations == true`.
4. **Verify with the existing profiler (`app/build.gradle.kts:124-128`):** Measure real frame timings (`dumpsys gfxinfo` / `./gradlew measureTabSwitchingPerformance`) on device after any shader or spring change.
