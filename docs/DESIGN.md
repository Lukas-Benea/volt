# Volt³ design system

Source of truth in code: `frontend/src/styles/_tokens.scss` and `frontend/src/app/shared/ui/`.
Live reference: `/styleguide`.

## Idea

Volt³ is an instrument for long drives. The visual language borrows from the two things a driver already reads without thinking: **road signage** (condensed type, flat colour fields, clear hierarchy, rounded-rect plates) and the **instrument cluster** (big figures, small units, one accent colour).

No glass, no glow, no gradients as decoration. Depth comes from surfaces and offset shadows only.

## Colour

| Name | Light | Dark | Role |
|---|---|---|---|
| Forest | `#0F1F1C` (ink) | `#061A17` (canvas) | Text, dark surfaces, map route casing |
| Mint white | `#F2F6F4` | `#E8F2EE` (ink in dark) | Page canvas |
| Surface | `#FFFFFF` | `#0C2420` | Cards, panels, inputs |
| Emerald | `#0E7A57` | `#3DCB95` | The one accent: primary actions, route line, charging stops, SoC fill |
| Motorway blue | `#245FB8` | `#7FA9E8` | Focus ring and informational states only |
| Signal red / amber | `#B8322A` / `#8F5F00` | `#F07A70` / `#FFD466` | Danger / warnings, never decorative |

Emerald fills carry white ink in light mode and forest ink in dark mode; accent text uses `--color-accent-text`, which passes AA on every surface.

Why green: Lukas asked to keep the elegant green of the original Volt³ site (dark forest `#021D1C`, emerald `#03634D`). Its neon `#00E083` is dropped; the brief rules out neon green, and the deep emerald reads as calm and precise rather than "eco sticker". The first version of this system used charge amber; it was replaced in Phase 5 (D-043).

## Type

One family in two widths, both self-hosted from `@fontsource`:

- **Barlow** (400, 500, 600) for text and UI. Its shapes come from highway signage, which ties it to the subject.
- **Barlow Condensed** (500, 600, 700) for headings and **every figure** that matters: SoC %, km, minutes, kWh. Always with tabular numerals so values do not jump.

Scale: major third (1.25) on a 16 px base. Sentence case everywhere. No all-caps labels, no monospace labels.

| Token | Size | Use |
|---|---|---|
| `--text-xs` | 12 | units next to figures, legal |
| `--text-sm` | 14 | secondary text, hints |
| `--text-md` | 16 | body, inputs |
| `--text-lg` | 20 | card titles |
| `--text-xl` | 25 | section titles |
| `--text-2xl` | 31 | page titles (mobile) |
| `--text-3xl` | 39 | page titles (desktop), large figures |
| `--text-4xl` | 49 | hero figures |
| `--text-5xl` | 61 | landing only |

## Space, radius, shadow

- Spacing on a 4 px grid: `--space-1` (4) to `--space-24` (96).
- Radius follows hierarchy, not one value for all: `xs` 4 (badges), `sm` 8 (controls), `md` 12 (cards), `lg` 20 (sheet, dialogs), `pill`.
- Three shadows with real offset: `--shadow-1` resting cards, `--shadow-2` popovers, `--shadow-3` sheet and toasts.
- Controls are at least 44 px high. Focus is a 3 px Motorway-blue outline with 2 px offset, on every interactive element.

## Components

`vButton`, `vIconButton`, `v-field` + `vInput`, `v-toggle`, `v-segmented`, `v-slider`, `v-card`, `v-badge`, `v-toast-host` + `ToastService`, `v-sheet`, `v-skeleton`, `v-spinner`, `v-empty-state`, `v-soc-meter`.

**Signature component: `v-soc-meter`.** The state of charge drawn like a fuel gauge on a cluster: a segmented bar, the reserve zone hatched, the charge target as a tick, the value in large condensed figures. It shows up in the planner, on every charging stop and in the garage, so it becomes the recognisable element of the product.

## Review against generic defaults

| First idea | Problem | Changed to |
|---|---|---|
| Neon green (#00E083, legacy) | The EV cliché the brief rules out | Deep emerald from the legacy palette, neon dropped |
| Inter for UI + a serif for headings | Default pairing, no link to the subject | Barlow + Barlow Condensed, one signage family |
| Monospace for numbers | Common AI-template tell | Condensed figures with tabular numerals |
| One radius and one soft shadow on every card | "SaaS card kit" look | Radius by hierarchy, offset shadows, many surfaces without cards at all |
| All-caps eyebrow labels | Template chrome | Sentence case, units in small type next to the figure |

## Motion

Only in response to an action: sheet snapping, toast entering, button pressed. Durations 120 / 200 / 320 ms with one easing curve. `prefers-reduced-motion` sets all durations to 0.
