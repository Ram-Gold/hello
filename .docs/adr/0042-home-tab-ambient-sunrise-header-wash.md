# 0042. Home Tab Time-of-Day Ambient Header Wash

**Status**: Accepted (Amends ADR-0031)

Strict Minimalist Monochrome (ADR-0031) kept Hello visually consistent across tabs, but left the Home Tab feeling stark and static when opening the app. We decided to introduce a time-of-day **Ambient Header Wash**—a soft, full-bleed atmospheric radial gradient anchored along the top edge of the Home Tab that dissolves into the neutral `#FFFFFF` light canvas (or `#121212` dark canvas)—while keeping all scrolling cards (`Upcoming Alert Card`, `Favorite Contact` rows, and `Contact Card`s) strictly on neutral monochrome `surfaceContainer` surfaces.

## Time-of-Day Phases & Theme Matrix

- **Three local-clock phases (zero location permissions, zero network calls):**
  - **Day (`06:00–16:59`):** Warm orange/peach wash (`Peach` / `Amber` / `Rose`).
  - **Dusk (`17:00–19:59`):** Blended peach-indigo golden-hour wash bridging warm daylight into evening.
  - **Night (`20:00–05:59`):** Cool twilight blue wash (`Twilight Sky` + `Slate Indigo`, harmonized with Hello's `Sky` and `Lavender` tag tokens).
- **Decoupled hue & luminance:** Time of day selects the hue (`Day` / `Dusk` / `Night`); the active Theme Mode (`Light` / `Dark`) selects the luminance (airy pastel wash on `#FFFFFF` in Light Mode vs. deep ambient glow on `#121212` in Dark Mode).
- **`ON_RESUME` evaluation (synchronised with Editorial Stacked greeting):** The active phase and the Home Tab's time-of-day greeting (`Good Morning` 05:00–11:59, `Good Afternoon` 12:00–16:59, `Good Evening` 17:00–04:59) are resolved from the device's local clock on launch and re-checked on `ON_RESUME` so keeping Hello open across morning, afternoon, or evening updates both the wash and the greeting together with zero background timers.

## Considered Options

- **Static Sunrise Wash only:** Warm during the day, but feels less natural when checking Hello late at night.
- **2-phase Day/Night snap or live continuous timer:** A hard 2-phase jump omits the natural evening bridge, while a live timer adds unnecessary background/recomposition churn for a subtle ambient detail.
- **3-phase launch-only Ambient Header Wash + neutral monochrome cards with crisp colored 40dp icon badges (chosen):** Balances organic warmth and evening calm with zero permission, battery, or visual-jitter overhead.

## Consequences

- **Amends ADR-0031 narrowly:** Hello remains a single Minimalist Monochrome design system across all tabs with no theme-style switcher; the **Ambient Header Wash** is a Home Tab atmospheric surface harmonized with existing `TagColorPalette` tones.
- **Non-pastel Reminders:** `Upcoming Alert Card`s stay on neutral `surfaceContainer` (`#F1F5F9` light / `#1E1E22` dark) with crisp colored 40dp circular icon badges per alert type (`BirthdayAlert`, `FollowUpReminder`, `SerendipityPrompt`) and neutral monochrome status pills and action buttons.
- **Layout preserved:** Existing Home Tab section order and **ADR-0025** vertical connected `Favorite Contact` rows remain unchanged.
