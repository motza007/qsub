# QSub — Sunset Coral-Violet Cinema Aurora (`docs/UI_SPEC.md`)

- **Design System (`KAIZEN-018` / `KAIZEN-019`):** True 3D Borderless Liquid Glass on Mobile-Native Creator Studio Archetype (no borders/strokes on buttons or cards; depth via ambient aurora orbs, high-opacity frosted surfaces, layered elevation shadows, gradient CTA buttons, and spring press-scale animation).
- **Reference Aesthetic:** Dribbble / Figma Glassmorphism Studio (`https://www.figma.com/design/bDcKAvA1GjLBv69VA80PnM`) + Sunset Coral-Violet Creator Palette.
- **Color Tokens:**
  - Light Canvas: `#F8F7FC` | Frosted Card: `rgba(255,255,255,0.88)` | Floating Modal: `#FCFBFD`
  - Dark Canvas: `#0B0A10` | Dark Frosted Card: `rgba(26,23,38,0.86)` | Dark Modal: `#191625`
  - Primary Gradient Accent: Sunset Coral-Rose `#FF5E7E` -> Electric Violet `#7C3AED`
  - Secondary Warm Accent: `#F59E0B` | Emerald Success: `#10B981`
- **Rules Enforced:**
  - Strictly ZERO emojis on buttons, tabs, or cards (only 24dp monochrome `VectorDrawable` icons).
  - Compact single-viewport primary layout (Hero Video+Subtitle Preview + 3 Segmented Tabs: `Cues`, `Style`, `Export` + top-right 3-line Hamburger Menu `ic_menu`).
  - Instant 1-tap EN/TH switcher + Dark/Light toggle inside Menu.
