# PieLab — Pizza Dough W-Strength, Pan Scaler & Cold-Ferment Workbench

**PieLab** (`com.northfield.pielab`) is an offline-first, ad-free Android dough formulation workbench crafted for Neapolitan, New York, Detroit, and Roman pizzaiolos.

## Core Capabilities
- **Interactive Pan & Dough-Ball Geometry Canvas:** Drag round pan diameters (`πr² · thickness`) or rectangular Detroit/Roman dimensions (`L × W · thickness`) with live crust cross-section profiles and tabular ball weights.
- **W-Strength Linear Flour Blender:** Solve exact two-flour blend ratios (e.g., Tipo 00 + Manitoba or high-gluten bread flour) to hit target W200–W380 strength, protein %, and hydration ceilings.
- **Exponential Yeast & Cold-Ferment Curve:** Compensates yeast dosing across ambient bulk hours (`16–30°C`), `4°C` cold retard (`0–96h`), and IDY / ADY / Fresh / Biga / Poolish conversions.
- **Native Android Superpowers:** Static App Shortcuts (*Neapolitan 24h*, *Detroit Pan*, *Same-Day NY*) and a Jetpack Glance Home Screen active cold-ferment countdown widget.
- **PieLab Pro (Google Play Billing v8):** Gemini 2.5 Flash crust & crumb photo coach, optional multi-tenant cloud sync, branded pizzeria prep-sheet PDF export, unlimited formulas, and bake analytics.

## Build From Source
```bash
./gradlew assembleDebug testDebugUnitTest
```

## Privacy & License
- Zero ads, zero invasive tracking, zero mandatory login wall.
- See [PRIVACY_POLICY.md](PRIVACY_POLICY.md) and [LICENSE](LICENSE).
