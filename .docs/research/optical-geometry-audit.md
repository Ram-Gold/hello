# Research Audit: Why the Pills Looked Awkward After Applying `OpticalGeometry`

**Date:** 2026-11-28  
**Method:** Live device screenshot inspection (`25057RN09G` / API 36, Timeline tab + Speed Dial open) + exact analytical curve integration + binary TTF metric inspection (`vellum_*.ttf`, `mallow_*.ttf`) + callsite audit across [OpticalGeometry.kt](file:///home/ram/Projects/Hello/app/src/main/java/com/example/hello/ui/components/OpticalGeometry.kt), [HomeFloatingBottomDock.kt](file:///home/ram/Projects/Hello/app/src/main/java/com/example/hello/ui/home/components/HomeFloatingBottomDock.kt), [HelloToastHost.kt](file:///home/ram/Projects/Hello/app/src/main/java/com/example/hello/ui/components/HelloToastHost.kt), [TonalTagPill.kt](file:///home/ram/Projects/Hello/app/src/main/java/com/example/hello/ui/components/TonalTagPill.kt), and [UpcomingFeedSection.kt](file:///home/ram/Projects/Hello/app/src/main/java/com/example/hello/ui/home/components/UpcomingFeedSection.kt).

---

## Executive Verdict

Your eyes were right — **it was NOT optically aligned**. The algebraic formula from the reference screenshots (`edge = r * (1 - π/4) * (r / R)`) was copied verbatim without checking its geometric assumption, causing an **~11× overcorrection on Hello's tall pills**, **crushing leading icons past concentricity inside fixed-width dock tabs**, and introducing layout/centering regressions across 4 callsites.

---

## Root Causes (Exact Math & Visual Proof)

### 1. The $\pi$ Formula Overcorrects Tall Pills by ~11× (`SpeedDialChip`, Dock Pills)
- **What the reference CSS assumed:** In the reference screenshots (`py = 8px`, `lh = 24px`, `height = 40px`, `R = 20px`), the text line-height fills **60% of the pill height**, so the top/bottom corners of the label sit deep inside the curving semicircular cap, and the formula integrates the semicircle across the **entire pill height `2R`**:
  $$\Delta_{\text{full}} = R \cdot \left(1 - \frac{\pi}{4}\right) \approx 0.2146 \cdot R$$
- **What actually happens in Hello's `60.dp` `SpeedDialChip` (`R = 30.dp`):** `14.sp` text (`lineHeight = 20.dp`, `capHeight = 10.dp`) sits strictly in the **middle 33% band around the pill's equator** ($y \in [-10, +10]$), where the semicircular edge is nearly vertical!
- **Exact integral over the text's real vertical band $h$ inside radius $R$:**
  $$\Delta_{\text{band}}(R, h) = R - \frac{1}{h}\int_{-h/2}^{h/2}\sqrt{R^2 - y^2}\,dy = R - \frac{R^2}{h}\left(\theta + \frac{1}{2}\sin 2\theta\right), \quad \theta = \arcsin\!\left(\frac{h}{2R}\right)$$
  - For `SpeedDialChip` ($R = 30\text{dp}$, $h = 20\text{dp}$): **$\Delta_{\text{band}} = 0.57\text{dp}$** (and across `10dp` cap-height, only **`0.14dp`**!).
  - We added **`6.44.dp`** (`start = 19.dp` vs `end = 26.44.dp`) — an **11× overcorrection** that created the giant awkward blank gap to the right of `"Met Again"` and `"Add Person"`!

### 2. Fixed-Width `translationX = -opticalEndBias` Crushed Icons Past Concentricity (`HomeFloatingBottomDock.kt`)
- In [NavTabItemContent](file:///home/ram/Projects/Hello/app/src/main/java/com/example/hello/ui/home/components/HomeFloatingBottomDock.kt#L1558-L1570), [ProfileReminderPillContent](file:///home/ram/Projects/Hello/app/src/main/java/com/example/hello/ui/home/components/HomeFloatingBottomDock.kt#L925-L945), and [MorphActionPillContent](file:///home/ram/Projects/Hello/app/src/main/java/com/example/hello/ui/home/components/HomeFloatingBottomDock.kt#L758-L775), we blindly shifted the centered `[Icon + Label]` row left by `-2.79.dp` / `-3.22.dp` without checking the pill's fixed width or RTL direction:
  - **`Timeline` (`112 × 52.dp`, concentric left = `15.dp`):** Centered left was `~12.dp`; shifting `-2.79.dp` crushed the square Calendar icon to **`9.2.dp`** from the left curve (`~6.8.dp` at its sharp corners!) while opening a **`14.8.dp`** gap on the right.
  - **`Connections` (`132 × 52.dp`):** Crushed left margin down to **`~6.2.dp`**.
  - **`Remind` (`114 × 60.dp`, concentric left = `20.dp`):** Shifted to **`~15.3.dp`** left vs `~21.7.dp` right (visibly lopsided left).
  - **`+ Catching up?` (`172 × 60.dp`):** Created `~5.4.dp` excess right whitespace.

### 3. Vellum Font Metrics Push Text `0.7–1.1.dp` Low Inside Pills (`Type.kt`)
- Binary TTF metrics from `app/src/main/res/font/vellum_regular.ttf` (`UPM = 2048`): `ascent = +2189 (1.069em)`, `descent = -600 (-0.293em)`, `capHeight = 1462 (0.714em)`.
- Because [Type.kt](file:///home/ram/Projects/Hello/app/src/main/java/com/example/hello/ui/theme/Type.kt) does not set `lineHeightStyle`, Compose uses `LineHeightStyle.Alignment.Proportional`, putting **78.5% of extra leading on top** and **21.5% on bottom** (unlike CSS's 50/50 split). Cap centers sit **`0.70.dp` below geometric center** on `14.sp/20.sp` labels (`1.13.dp` low on `16.sp/24.sp`).
- **Fix:** Add `lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None)` to `DesignTypography` in [Type.kt](file:///home/ram/Projects/Hello/app/src/main/java/com/example/hello/ui/theme/Type.kt).

### 4. `TonalFilterPill` Jumps `2.02.dp` Horizontally on Tap (`TonalTagPill.kt`)
- [TonalTagPill.kt](file:///home/ram/Projects/Hello/app/src/main/java/com/example/hello/ui/components/TonalTagPill.kt#L261-L275) smoothly animates corner radius in `drawBehind`, but `contentPadding` switched abruptly on `isSelected` (`15.00.dp → 12.98.dp`), causing a `2.02.dp` width jump on tap that shifts adjacent pills.
- Keep `TonalFilterPill` padding constant across selection states so the pill-to-squircle morph stays strictly zero-layout-churn.

### 5. `HelloToastPill` Actionable Vertical Alignment & `SAVED` Icon Size (`HelloToastHost.kt`)
- `AnimatedHelloMark(width = 22.dp)` is **`22.dp` tall**, not `18.dp`, so `firstLineAlignmentOffsets(20.dp, 18.dp)` shifted it `+1.dp` down instead of centering line 1 (`2.dp` error).
- Putting `Alignment.Top` on the *outer* `Row` next to a `32.dp`-min-height centered `"Undo"` button pins single-line toast messages toward the top instead of centering the `[Icon + Text]` block against `"Undo"`.
- **Fix:** Wrap `[Icon + Text]` in an inner `Row(Alignment.Top)` that is `Alignment.CenterVertically` inside the outer `Row`, resolve `leadingVisualHeight = if (SAVED) 22.dp else 18.dp`, and use the band-integrated trailing compensation (capped radius `RoundedCornerShape(22.dp)` so 2-line toasts don't balloon `CircleShape` into the icon).

### 6. `UpcomingAlertCard` Buttons Sit Inside the Flat Wall (`UpcomingFeedSection.kt`)
- On a `40.dp`-tall button with `RoundedCornerShape(12.dp)`, the middle `16.dp` (`y = 12..28.dp`) is a **completely flat straight vertical edge**. Both the `13.dp` icon and `13.sp` text sit 100% inside that flat section (zero curve overlap), so adding `+1.55.dp` end padding only pushed `"Snooze"` and `"Done"` off-center.

---

## Clean Fix Plan

1. **Fix `OpticalGeometry.kt`:** Replace the full-height approximation with the exact **band-integrated circular curve inset** $\Delta_{\text{band}}(r, R, h)$ (which equals `r * (1 - π/4) * (r / R)` when `h = 2R` and naturally drops to `0.57dp` for `20dp` text inside a `60dp` pill and `0dp` when text sits inside a flat vertical edge!), and remove the flawed `centeredIconLabelOpticalEndBias`.
2. **Fix `HomeFloatingBottomDock.kt`:**
   - Remove the `-2.79.dp` / `-3.22.dp` `translationX` shifts from `NavTabItemContent`, `MorphActionPillContent`, and `ProfileReminderPillContent` so fixed-width dock pills stay balanced without crushing icons.
   - Re-balance `SpeedDialChip` using the true band-integrated compensation (`start = 19.dp`, `end ≈ 20.6.dp` — crisp and optically centered!).
   - Swap the inner selection pill's warm-brown shadow colors to neutral subtle achromatic shadow so it looks clean on monochrome light/dark docks.
3. **Fix `HelloToastHost.kt`:** Inner `Row(Alignment.Top)` centered vertically against `"Undo"`, exact `22.dp` height for `SAVED` mark, `RoundedCornerShape(22.dp)` cap, and band-integrated padding.
4. **Fix `TonalTagPill.kt` & `UpcomingFeedSection.kt`:** Constant zero-jump padding on `TonalFilterPill`, and restore clean symmetric padding on the `12.dp`-corner `"Snooze"` / `"Done"` buttons.
5. **Fix `Type.kt`:** Add `LineHeightStyle(Alignment.Center, Trim.None)` to `DesignTypography` so Vellum text sits dead-center vertically next to icons everywhere in Hello.
