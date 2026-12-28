# PieLab — Design Identity (`Editorial Ink`)

## 1. Archetype & Spatial Paradigm
- **Design Archetype:** **Editorial Ink** — warm stone-parchment culinary bench surfaces, crisp hairline ink dividers, high-contrast serif editorial headers, and precision tabular monospace batch weights.
- **Navigation Paradigm:** **Spatial Pan/Deck Visual Scaler** — a zero-login, instant-bench studio organized around four clean spatial decks:
  1. **Bench** (Interactive Pan & Dough-Ball Geometry Canvas + Baker's % Ledger + Instant Style Switcher)
  2. **Flour & Curve** (W-Strength Linear Flour Blender + Cold/Room-Temp Yeast Decay Curve Chart + Ferment Countdown Trigger)
  3. **Bake Lab** (Bake Outcome Log + Pro Bake Analytics + Firebase AI `gemini-2.5-flash` Crust & Crumb Photo Coach)
  4. **Pantry & Sync** (Saved Formulas, Custom Flour Pantry, Optional Multi-Tenant Cloud Sync, Play Billing v8 Pro, & Settings)

## 2. Verified Color System (`>= 4.5:1` WCAG AA Contrast)
- **Light Mode (Warm Flour Parchment):**
  - `background` / `surface`: `#FFF9F2`
  - `surfaceContainerLow`: `#FAF2E8` · `surfaceContainer`: `#F4E9DC` · `surfaceContainerHigh`: `#EDE0CF`
  - `onSurface`: `#1E1713` · `onSurfaceVariant`: `#574B43`
  - `primary`: `#C23B22` (San Marzano Tomato Ink) · `onPrimary`: `#FFFFFF` · `primaryContainer`: `#FDE4DF` · `onPrimaryContainer`: `#5E1609`
  - `secondary`: `#2D6A4F` (Basil Leaf Ink) · `onSecondary`: `#FFFFFF` · `secondaryContainer`: `#D8F0E3` · `onSecondaryContainer`: `#0D3824`
  - `tertiary`: `#9C5700` (Golden Cornicione Crust) · `onTertiary`: `#FFFFFF` · `tertiaryContainer`: `#FFE8CC` · `onTertiaryContainer`: `#422100`
  - `outline`: `#85756B` · `outlineVariant`: `#DED1C3`
- **Dark Mode (Hearth Obsidian):**
  - `background` / `surface`: `#161210`
  - `surfaceContainerLow`: `#1F1A17` · `surfaceContainer`: `#27201D` · `surfaceContainerHigh`: `#322925`
  - `onSurface`: `#F5ECE4` · `onSurfaceVariant`: `#D1C3B7`
  - `primary`: `#FF8A72` (Brick-Oven Ember) · `onPrimary`: `#4A0D04` · `primaryContainer`: `#8F2310` · `onPrimaryContainer`: `#FFDAD3`
  - `secondary`: `#74C69D` (Fresh Basil Sage) · `onSecondary`: `#092D1D` · `secondaryContainer`: `#1B4332` · `onSecondaryContainer`: `#B7E4C7`
  - `tertiary`: `#F3B366` (Toasted Crust Amber) · `onTertiary`: `#422100` · `tertiaryContainer`: `#6E3B00` · `onTertiaryContainer`: `#FFE8CC`
  - `outline`: `#9E8E83` · `outlineVariant`: `#463B34`
- **Material You Dynamic Color:** Optional toggle in Settings, defaulting to **OFF** so PieLab's Editorial Ink identity is preserved on first launch.

## 3. Typography
- **Display & Editorial Headers:** `Playfair Display` (`res/font/playfair_display_bold.ttf`)
- **UI Body & Labels:** `Plus Jakarta Sans` (`res/font/plus_jakarta_sans.ttf`)
- **Tabular Weights, Percentages & Clocks:** `JetBrains Mono` (`res/font/jetbrains_mono.ttf`) with `fontFeatureSettings = "tnum"` on all dough weights, hydration percentages, W-strength targets, and countdown timers.
- **Scale Resilience:** Tested up to `150%` system `fontScale` with wrapping labels and minimum `48.dp` touch targets.

## 4. Signature Interactive Control & Haptics
- **Interactive Pan & Dough-Ball Geometry Canvas:** Direct pointer-drag canvas supporting Round (`πr² · thickness`) and Rectangular Detroit/Roman (`L × W · thickness`) pans with live crust cross-section rim profile, dough ball weight badge, and tactile `HapticFeedbackType.TextHandleMove` detents.
- **Cold/Room-Temp Yeast Decay Curve Chart:** Interactive dual-regime fermentation curve (`Canvas`) showing yeast dosing decay across `0–96h` cold retard (`4°C`) and room-temp bulk hours.

## 5. Native Android Superpowers
1. **Static App Shortcuts (`res/xml/shortcuts.xml`):** Instant one-tap presets for *Neapolitan 24h*, *Detroit Pan*, and *Same-Day NY*.
2. **Jetpack Glance Home Screen Widget (`FermentCountdownWidget`):** Live cold-fermentation countdown and target bake-ready time right on the home screen.
