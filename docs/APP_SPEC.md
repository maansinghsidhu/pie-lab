# PieLab (`pie-lab`) — Bespoke Commercial Google Play Specification

- **Global Portfolio Number:** App #55 of 150 (Wave 2 · Position #25/30)
- **Package ID:** `com.northfield.pielab`
- **Google Play Title (`<= 30` chars):** `PieLab: Pizza Dough Calculator`
- **Cluster & Pillar:** `C3` — Specialty Beverage, Fermentation, Pizza, BBQ & Precision Culinary Labs (Pillar C — High-Habit Prosumer, Study, Mastery & Creator Workbenches)
- **Research Rubric Score:** **95/100**
- **Firebase Blaze Project:** `fleet-03-maani`
- **Identity Platform Auth Tenant ID (`FIREBASE_TENANT_ID`):** `pie-lab-11yh5`
- **Named Cloud Firestore Database ID (`FIRESTORE_DATABASE_ID`):** `pie-lab`
- **Privacy Policy URL:** `https://maansinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#pie-lab`

---

## 1. Market Research & Competitor Gap Evidence
- **Value Proposition:** Pizza dough W-strength, pan geometry scaler & cold-ferment yeast curve
- **Competitor Gap Verified:** PizzApp receives Android complaints for intrusive ads and requiring internet permissions just to serve ad banners, alongside multi-flour rounding quirks, while the Ooni app lacks clear fermentation troubleshooting and pan-area thickness scaling for Detroit/NY/Roman styles. Unlike general bread/sourdough baker's % apps, pizzaiolos need dedicated W-strength blending, pan geometry, and cold-ferment yeast decay modeling.
- **Primary ASO Keyword:** `pizza dough calculator`
- **Secondary ASO Keywords:** `neapolitan dough yeast calculator`, `detroit pizza pan calculator`, `flour w strength blender`

## 2. Strictly Bespoke UX & Visual Identity (ZERO Starter Templates Allowed)
- **UX Navigation Paradigm (Build Ground-Up):** **Spatial Pan/Deck Visual Scaler**
- **Design Archetype:** Editorial Ink
- **Verified Light/Dark Brand Palette (`>= 4.5:1` WCAG Contrast):**
  - Light Surface: `#FFF9F2` · Dark Surface: `#161210`
  - Primary Accent: `#C23B22` · Secondary Accent: `#2D6A4F`
- **Typography Pairing:** Playfair Display (Editorial Headers) + Plus Jakarta Sans / JetBrains Mono (Tabular Weights) (use `fontFeatureSettings = "tnum"` on all numeric metrics/calculators).
- **Signature Custom Compose `Canvas` / Interactive Control:** Interactive Pan & Dough-Ball Geometry Canvas (drag pan diameter/LxW and thickness factor to see live weight & crust profile) paired with a cold/room-temp yeast decay curve chart
- **Native Android Superpower:** App Shortcuts for instant dough presets (Neapolitan 24h, Detroit Pan, Same-Day NY) and Jetpack Glance active cold-ferment countdown widget
- **Permissions Policy:** None (zero sensitive runtime permissions; use zero-permission Android Photo Picker where image import is needed)

## 3. Core Pure-Kotlin Domain Engine
W-strength linear flour-blend solver (e.g., Tipo 00 + high-gluten AP to hit target W260-W320); pan-area dough ball scaler for round (pi*r^2 * thickness_factor) and rectangular Detroit/Sicilian/Teglia pans (L*W*thickness_factor); exponential yeast-dosing model compensating for room-temp hours, cold-ferment refrigerator hours (4C), IDY/ADY/fresh/biga/poolish conversions, and hydration/salt adjustments for Neapolitan, NY, Detroit, and Roman styles.

## 4. Two-Tier Commercial Value & Monetization (Google Play Billing Library v8)

### Generous Free Tier (100% Offline-Capable, Zero Forced Login, Zero Ads)
- 100% offline ad-free pizza dough calculator for Neapolitan, NY, Detroit & Roman styles with instant pan-size ball scaling
- W-strength dual-flour blender and IDY/ADY/fresh yeast temperature-compensated ferment curve
- Interactive visual pan/dough-ball geometry canvas with edge-thickness presets
- One-tap text/CSV bake schedule and shopping ingredient summary share

### High-Converting Paid Pro Tier (`com.android.billingclient:billing-ktx:8.0.0`)
- **Play Billing Product IDs & Pricing:**
  - Monthly Subscription (`pielab_pro_monthly`): `$3.99/mo`
  - Annual Subscription (`pielab_pro_yearly`): `$24.99/yr` *(highlighted best-value plan)*
  - Lifetime One-Time Unlock (`pielab_pro_lifetime`): `$49.99`
- **Pro Features:**
- AI crust & crumb diagnostic photo coach via Firebase AI Logic (gemini-2.5-flash)
- Multi-device custom flour pantry & dough formula sync via Firebase Auth and Cloud Firestore
- Branded pizzeria prep-sheet PDF export with scaled batch weights and hourly ball/proof timetable
- Unlimited saved dough formulas, multi-style hydration/W-strength comparison matrix, and bake-outcome analytics
- **Firebase AI Logic (`com.google.firebase:firebase-ai` -> `gemini-2.5-flash`):**
  Pizza crust/crumb & bottom-leoparding photo analyzer via gemini-2.5-flash that diagnoses fermentation state (under/over-proofed), oven deck vs dome heat imbalance, and suggests exact hydration/yeast/ferment adjustments.
  *(Must support deterministic offline/CI preview fallback when `google-services.json` is absent in untrusted PR CI or device is offline, and live `Firebase.ai.generativeModel("gemini-2.5-flash")` when `google-services.json` is present!)*
- **Multi-Device Cloud Sync (Identity Platform Tenant + Named Firestore DB):**
  - Tenant-scoped `FirebaseAuth`: `FirebaseAuth.getInstance().apply { tenantId = BuildConfig.FIREBASE_TENANT_ID }` + Google Credential Manager sign-in (strictly optional in Settings/Sync — never block cold start!).
  - Named `FirebaseFirestore`: `FirebaseFirestore.getInstance(FirebaseApp.getInstance(), BuildConfig.FIRESTORE_DATABASE_ID)` syncing owner-scoped collections (`dough_formulas`, `flour_blends`, `bake_logs`) under `/users/{uid}/records/<collection>/items/{docId}`, `/users/{uid}/backups/{docId}`, `/users/{uid}/preferences/{docId}`, and `/users/{uid}/ai_history/{docId}`.

## 5. Required Skills for This App's Dedicated Builder Chat
- `android-design-craft`
- `ui-ux-craft`
- `firebase-ai-logic-basics`
- `firebase-auth-basics`
- `firestore-rules-author`
- `android-qa-testing`
- `android-release-aso`
- `release-readiness-gate`

## 6. Mandatory Maestro KVM E2E Flows
- `.maestro/01-detroit-pan-scaler-and-w-strength.yaml`
- `.maestro/02-cold-ferment-yeast-curve-schedule.yaml`
- `.maestro/03-pro-crust-ai-diagnostic-and-sync.yaml`
