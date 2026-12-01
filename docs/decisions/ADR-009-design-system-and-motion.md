# ADR-009 — Design system, reusable components and motion

**Status:** Accepted · 2026-12-01

## Decision
All UI is built from reusable components in `core:ui`, on top of design tokens and a shared motion system. Screens assemble components; they don't style things themselves.

## 1. Tokens (`core:ui/theme`)
- **Colour:** indigo #4F46E5, violet #7C3AED, coral #F43F5E, ink #0E0E16, muted #5B5B6E, background #F7F7FB; full light and dark schemes from day one.
- **Gradients:** brand, indigo, one per tool category, mesh hero palette.
- **Type:** Inter (body), Space Grotesk (display), bundled in `res/font`.
- **Spacing:** 4 / 8 / 12 / 16 / 24 / 32. **Radii:** 8 / 12 / 16 / 28. **Elevation** levels.
- **Motion:** durations short 120 ms, medium 240 ms, long 400 ms; standard / emphasized easings; default spring (damping ≈ 0.8, medium-low stiffness).
- Exposed through `PaperloomTheme` (e.g. `PaperloomTheme.colors`, `.spacing`, `.motion`, `.gradients`).

## 2. Interaction primitives (built first, used by every component)
| Primitive | Behaviour |
|-----------|-----------|
| `Modifier.debouncedClickable(debounceMs = 500, …)` and `rememberDebouncedOnClick` | Ignores repeat taps inside the window, so double taps never navigate twice or start two jobs. **Every clickable component uses it.** |
| `Modifier.pressScale(pressedScale = 0.96f)` | Scales down on press, springs back on release. Buttons, tiles, cards, chips. |
| `Modifier.shake(trigger)` | Horizontal shake for errors (wrong password, invalid field). |
| `Modifier.shimmer()` | Skeleton loading effect. |
| `AnimatedMeshGradient` | Animated multi-point mesh gradient for hero headers, paywall and success screens. Slow drift, pauses when not visible, static when animations are off or on low-RAM devices. |
| Transitions | NavHost enter/exit/pop transitions, sheet and dialog transitions, list item appear animation, `AnimatedCounter` for numbers, crossfade between loading/content/error. |

## 3. Components (P3.2–P3.4)
`AppTopBar`, `PrimaryButton` (gradient, debounced, press-scale, loading + disabled states), `SecondaryButton`, `AppTextButton`, `AppIconButton`, `AppSwitch`, `ChipRow`, `SegmentedControl`, `SliderWithValue`, `PasswordField`, `PageRangeField`, `AppBottomSheet`, `AppDialog`, `AppSnackbarHost`, `StickyBottomCta`, `ProgressRing`, `SkeletonLoader`, `ToolTile`, `FileRow`, `FileCard`, `OptionCard`, `EmptyView`, `ErrorView`.

## 4. Rules
1. **Anything used on two or more screens becomes a `core:ui` component.** Before writing UI, check the gallery for an existing component.
2. No hard-coded colours, sizes, durations or strings in screens: use tokens and resources.
3. Every component: stateless API (state in, events out), a `Modifier` parameter, `@Preview` in light and dark, a gallery entry, a screenshot test.
4. Accessibility: content descriptions, 48 dp touch targets, readable at font scale 200 %.
5. **Respect "Remove animations"** (`Settings.Global.ANIMATOR_DURATION_SCALE == 0`): all motion primitives fall back to instant/static.
6. Animations must not cost frames: mesh gradient draws in a single `drawBehind`/shader pass, no recomposition per frame.

## Consequences
Phase 3 takes about a day longer, but every later screen is mostly assembly and looks consistent.
