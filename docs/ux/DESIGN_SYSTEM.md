# FOUND Design System — Porcelain, Carbon, Signal & Safe

Synthesized from **UI/UX Pro Max** design intelligence and **Apple Design (`emilkowalski/skills`)** fluid interface engineering.

---

## 1. Visual Identity & Color Tokens

FOUND rejects generic neon-radar trackers. It uses warm, physical, tactile materials with semantic restraint:

| Token | Hex | Role | Usage |
| :--- | :--- | :--- | :--- |
| `porcelain` | `#F4F0E8` | Primary Light Canvas | Warm ceramic background for the editorial web experience and Android Light Mode |
| `porcelain.elevated` | `#FAF8F3` | Light Surface / Cards | Tactile elevated cards on Porcelain |
| `porcelain.border` | `#E3DDD0` | Subtle Structural Rule | Hairline separation without visual noise |
| `carbon` | `#191817` | Primary Dark Surface / Ink | Deep charcoal ink on Porcelain; primary dark surface in Android Dark Mode |
| `carbon.elevated` | `#23211F` | Dark Cards | Elevated cards in Carbon dark surfaces |
| `carbon.muted` | `#5E5A55` | Secondary Text (Light) | Subtitles, timestamps, context clues (`>= 4.5:1` contrast on Porcelain) |
| `signal` | `#C65D32` | Burnt-Orange Action Accent | Primary CTAs, `AT RISK` / active recovery emphasis, signal accents |
| `signal.soft` | `rgba(198, 93, 50, 0.12)` | Signal Tint | Badges and gentle warning surfaces |
| `safe` | `#1D8A56` (Light) / `#34D38B` (Dark) | Semantic Reassurance | `Protection Active` / `Accounted for` status only — never decorative |
| `hunt` | `#1E6FA8` (Light) / `#4FA8E8` (Dark) | Proximity Search | Hunt Mode active scan state |
| `lost` | `#C23B3B` (Light) / `#FF6467` (Dark) | Missing / Unavailable | High-confidence separation / missing recovery focus |

---

## 2. Typography & Optical Hierarchy

Following **Apple Design (WWDC Typography)** & **UI/UX Pro Max**:
- **Web Display & Editorial Headings:** `Instrument Serif` (select italic accents) + `Plus Jakarta Sans` (600–800) with **size-specific negative tracking** (`-0.03em` on hero display, `-0.02em` on H2, `0` on body) and `font-optical-sizing: auto`.
- **Android UI & Body:** `Plus Jakarta Sans` / System Sans (`16sp` base, `1.5` line-height on body, `1.08` on display).
- **Tabular Monospace (`JetBrains Mono`):** Strictly for timestamps (`2:14 PM`), relative elapsed times (`3m ago`), SHA-256 checksums, and Hardware Lab telemetry — always `font-variant-numeric: tabular-nums`.

---

## 3. Motion & Interaction Rules (`emilkowalski/skills`)

1. **Purpose Gate:** Motion only ships for *Feedback*, *Spatial Consistency*, *State Indication*, *Preventing Jarring Changes*, or *Explanation*. When everything is `SAFE`, the Protect screen is calm and static.
2. **Interruptible Springs:** Use critically damped UI springs (`damping: 1.0`, `response: 0.3–0.4`) and gentle momentum springs (`bounce: 0.15–0.2`) for interactive sheets/simulators so gestures can reverse mid-flight.
3. **Instant Pointer-Down Feedback:** Pressable controls scale down (`scale(0.97)`, `100–160ms`) on press rather than waiting for release.
4. **No Forbidden Patterns:**
   - Never use `transition: all` (explicitly animate `transform` and `opacity`).
   - Never animate `width`, `height`, `top`, `left`, or `margin`.
   - Never enter with `scale(0)` (use `scale(0.96)` + `opacity: 0`).
   - Never use `ease-in` on UI entrances; use `cubic-bezier(0.23, 1, 0.32, 1)`.
   - Always ship `@media (prefers-reduced-motion: reduce)` with cross-fade fallbacks and `@media (hover: hover) and (pointer: fine)` for hover states.

---

## 4. Accessibility & Panic-Proof Ergonomics

- Minimum `4.5:1` contrast for all body/metadata text (`#191817` on `#F4F0E8` is `14.6:1`; `#5E5A55` on `#F4F0E8` is `5.8:1`).
- Minimum `48dp` / `52px` tap targets for primary recovery actions (`Go back`, `Find it`, `I'm leaving it here`).
- Never rely on color alone: every status pairs color + clear icon + exact physical label.
