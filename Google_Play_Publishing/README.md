# HydraPulse — Google Play Store Publishing Graphics Kit

**Application:** HydraPulse (`com.chetanbisariya.hydrapulse`)  
**Target Market:** Google Play Store India & Global (13 localizations)  
**Policy Compliance:** 100% offline-first, generated strictly with local tools (Python, Pillow, headless Chromium SVG/HTML rendering, Android SDK ADB & UI Automator). Zero cloud AI image APIs or external subscriptions used.

---

## 1. Application Brand & Design Analysis
- **Purpose:** Deterministic scientific water-intake calculator, beverage hydration tracker, adaptive local reminder scheduler, and on-device AI hydration coach (`HydraAI`).
- **Color Palette:** Ocean Cyan-Teal (`#006783` / `#66D3FF`), Deep Teal (`#006A6A` / `#7FD4D4`), Lagoon Accent (`#7DD3FC`), Light Canvas (`#F6FAFD`), Dark Slate (`#0E1418`).
- **Key Screens Highlighted:** Today Fluid Wave Dashboard, HydraAI Coach Sheet, Scientific Target Calculator, Reminders & AI Cadence Advisor, 7/30-Day Analytics & 28-Day Goal Heatmap, and Settings (13 languages, Dark Mode, custom containers, local backup).

---

## 2. Generated Assets Inventory

### App Icons (`01_App_Icon/`)
- `icon_512x512.png` — Selected **Premium Gradient** icon (`512×512`, 32-bit RGBA PNG, full-bleed square, no outer rounded corners or outer shadows).
- `icon_source.svg` — Editable SVG vector master.
- `icon_variants/` — Five distinct icon concepts:
  - `minimalistic.png`
  - `premium_gradient.png` *(Selected)*
  - `flat_design.png`
  - `three_dimensional.png`
  - `futuristic.png`
- `android_res/` — Adaptive launcher icon XMLs (`mipmap-anydpi-v26/ic_launcher.xml`, `ic_launcher_round.xml`, `drawable/ic_launcher_foreground.xml`, `ic_launcher_background.xml`, `ic_launcher_monochrome.xml`) and density PNGs (`mdpi` through `xxxhdpi`).

### Feature Graphic (`02_Feature_Graphic/`)
- `feature_graphic.png` — Selected `variant_01.png` (`1024×500`, 24-bit RGB PNG, no alpha).
- `variants/variant_01.png`, `variant_02.png`, `variant_03.png` — Three distinct marketing banner compositions.

### Screenshots (`03_Screenshots/`)
- `Raw_Screenshots/` — 8 genuine ADB/UI-Automator screenshots captured on `ARSP25MTA14A1` (`1080×2460`), plus `capture_manifest.json`.
- `Phone/screenshot_01.png` … `screenshot_08.png` — 8 Google Play marketing screenshots (`1080×1920`, 24-bit RGB PNG, no alpha).
- `Tablet_7_Inch/`, `Tablet_10_Inch/`, `Foldable/` — Ready for genuine captures when emulator system images/AVDs are installed (no fake or stretched phone screenshots generated).

### Dashboard, Accessibility & Validation
- `asset_preview.html` — Offline interactive visual review dashboard (Light & Dark mode toggle, adaptive mask previews, individual download links).
- `image_alt_text.csv` — Accessibility alt-text descriptions (<= 140 chars each).
- `validation_report.json` — Automated pixel, format, alpha, size, sharpness, and duplicate-hash validation results (`18/18` generated assets passed).

---

## 3. Blockers for Tablet & Foldable Captures
- **Exact Local Blocker:** No Android Emulator AVDs or `system-images` (`tablet_7`, `tablet_10`, `foldable`) are installed in `C:\Users\cheta\AppData\Local\Android\Sdk`.
- **How to Complete Tablet & Foldable Captures:**
  1. Download a Tablet 7", Tablet 10", and Foldable AVD system image in Android Studio Device Manager.
  2. Start each emulator (or attach physical tablet/foldable devices).
  3. Re-run:
     ```bash
     python Google_Play_Publishing/04_Automation/capture_screenshots.py
     python Google_Play_Publishing/04_Automation/generate_marketing_images.py
     python Google_Play_Publishing/04_Automation/validate_assets.py
     ```

---

## 4. Automation Scripts (`04_Automation/`)
- `generate_icons.py` — Renders 5 SVG/PNG icon variations, `icon_source.svg`, `icon_512x512.png`, and `android_res/`.
- `generate_feature_graphic.py` — Renders 3 `1024×500` feature graphic variants and selects `feature_graphic.png`.
- `capture_screenshots.py` — Drives the app via ADB + UI Automator and captures clean raw screenshots.
- `generate_marketing_images.py` — Composites real captures into `1080×1920` (and tablet/foldable) marketing slides.
- `validate_assets.py` — Validates Google Play specs and generates `validation_report.json`, `image_alt_text.csv`, and `asset_preview.html`.
