# Animation & Motion Improvement Plans

| ID | Title | Category | Severity | Dependencies | Status |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **001** | [Material 3 Expressive Depth Navigation Pipeline](./001-m3-expressive-depth-navigation.md) | Easing, Depth & Cohesion | HIGH | None | ACTIVE |
| **002** | [Dock Tab Entrance & Exit Smoothing and Clip Alignment](./002-dock-tab-exit-entrance-smoothing.md) | Physicality, Performance & Layout Thrashing | HIGH | None | DONE |
| **003** | [Tune Floating Bottom Dock Spring Easing and Settle Tail](./003-dock-spring-easing-and-settle-tail.md) | Easing & Duration | HIGH | None | DONE |
| **004** | [Ease Floating Bottom Dock Tab Label Reveal and Icon Activation](./004-dock-tab-label-and-icon-reveal-easing.md) | Easing & Duration / Cohesion | HIGH | Recommended after 003 | DONE |
| **005** | [Add Immediate Tap Press Feedback on Floating Bottom Dock Tabs](./005-dock-tab-tap-press-feedback.md) | Physicality & Origin | HIGH | Independent (shares `NavTabItemContent` with 004) | DONE |

## Recommended Execution Order

1. **Plan 003** (`DONE`): Tune `MotionTokens.dockInteractiveSpring()` (`stiffness = 360f`, `dampingRatio = 0.84f`, `visibilityThreshold = 0.001f`) first — this establishes the ~240–260ms eased glide across both the Floating Bottom Dock pill and `WarmRootTabsHost` screen slide so subsequent dock motion can be evaluated against the real spring timing.
2. **Plan 004** (`DONE`): Add draw-phase easing (`StrongEaseOut` label settle + smoothstep clip-free exit fade + icon activation micro-scale) inside `NavTabItemContent` so tab text and icons match the tuned spring feel.
3. **Plan 005** (`DONE`): Add immediate touch-down press scale feedback (`0.95f` inactive tabs / `0.97f` active pill, asymmetric `110ms / 160ms` `StrongEaseOut`) so every tap feels physically grounded before finger lift.
4. **Plan 001** (`ACTIVE`): Material 3 Expressive depth navigation polish across secondary routes.
