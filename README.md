# Sideline IQ — Pixel 10 Pro XL (Android 18 / API 38) Virtual Head Coach

Native Kotlin + Jetpack Compose Material 3 OLED coaching & front-office companion tailored for the **Google Pixel 10 Pro XL** (`1344 × 2992`, 6.8" 20:9, `1–120Hz` LTPO OLED, Tensor G5, 16 GB RAM, 48 MP 5× Optical Telephoto) running **Android 18 (`compileSdkPreview = "Dev"` / API 38 Beta)** across:

- **EA Sports College Football 27 (Dynasty Mode)**
- **Madden NFL 27 (Franchise Mode)**

---

## Key Architecture & Android 18 Guardrails

1. **Pixel 10 Pro XL 40/60 Thumb-Zone UI (`ThumbZoneScaffold`):**
   - **Top 40% (`0–1196 px`):** 100% read-only, zero-tap OLED `#000000` situational HUD (score/clock/kneel math, 4th-down WP, opponent shell counters, NIL floor & cap alerts).
   - **Bottom 60% (`1197–2992 px`):** Haptic `56–64 dp` one-thumb steppers, `CFB 27 ↔ MADDEN 27` toggle pill, and `5× TV` Telephoto OCR trigger operable while holding a controller.
2. **Android 18 (`Dev` / API 38) Compliance:**
   - Default `sideline.sdkChannel=preview` (`compileSdkPreview = "Dev"`, `targetSdkPreview = "Dev"`), ready to flip via `-Psideline.sdkChannel=stable38` at February 2027 Platform Stability.
   - Pins `buildToolsVersion = "37.0.2"` by default against `38.0.0-rc1` sync regressions (`-Psideline.buildTools=...`).
   - Zero `Camera1` (`CameraX 1.5+` exclusively), zero `synchronized` locks on value-based classes, explicit `FileProvider` URI permission grants (`MissingExplicitUriGrant` lint gate + debug `StrictMode.detectImplicitUriPermissionGrant`), and immediate `Bitmap.recycle()` + `ImageProxy.close()` inside `BitmapLifecycleGuard` for Android 18 background soft memory limits.
3. **4 Core Coaching Modules + Webhook Backend:**
   - **Module A (`feature/gameday`):** 4th-Down WP/EV Engine, 2-Point Conversion Chart (`-8` analytic edge), End-of-Game Clock & Victory Kneel Solver, Coverage Shell & Custom Playbook Counter Tracker, and Halftime / CFB 27 Wear & Tear Checklist.
   - **Module B (`feature/cfb27`):** Dynasty Blueprint Points Planner, Smart NIL Floor Inflation Guardrail (`> +12%` permanent positional floor warning), and 5-Stage Recruiting Funnel (`Open → Top 5 → Top 3 → Verbal Commit → Hard Commit`) with Soft/Hard Sell deduction & Flip-Risk alerts.
   - **Module C (`feature/madden27` + `backend/madden-webhook`):** NFL Cap Move Simulator (`Extend`, `Restructure`, `Trade`, `Pre/Post-June 1 Cut`), Draft Board with graduating **CFB 27 → Madden 27 Storyline Bridge**, and Firebase Cloud Function 2nd-Gen Madden Companion App JSON Webhook.
   - **Module D (`feature/tvocr`):** CameraX `1× / 2× / 5×` Optical Telephoto Couch-to-TV viewfinder, Android 18 Photo Picker inline camera tile compatibility, Tensor G5 ML Kit Text v2 offline parser + `gemini-helium` (`v1` Interactions API) structured JSON extraction, and fast 1-thumb override sheet.
4. **100-Wave Update Manual (`docs/SIDELINE_IQ_100_WAVE_UPDATE_MANUAL.md`):**
   - Complete 100-wave evolution roadmap containing **700 unique improvements (7 per wave)** and **20 Major Architectural Upgrades (every 5th wave)**.

---

## Building & Installing on Your Pixel 10 Pro XL

### Option 1 — Direct Download on Phone via GitHub Actions Release
Push this repository to GitHub: [`.github/workflows/android18-apk-release.yml`](.github/workflows/android18-apk-release.yml) automatically installs JDK 21 + the Android 18 SDK, runs `testDebugUnitTest assembleDebug`, and publishes **`sideline-iq-pixel10proxl-debug.apk`** directly to **GitHub Releases** so you can tap and install it from Chrome on your Pixel 10 Pro XL.

### Option 2 — Local Android CLI / Android Studio (`2026.2.3 RC 2+`)
```bash
android sdk install "platforms;android-Dev" "build-tools;37.0.2"
./gradlew testDebugUnitTest assembleDebug
android run --debug
```
To flip to finalized API 38 at February 2027 Platform Stability:
```bash
./gradlew assembleRelease -Psideline.sdkChannel=stable38
```
