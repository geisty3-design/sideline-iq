# Sideline IQ — 100-Wave Update Manual (700 Improvements • 20 Major Upgrades)

**Platform:** Google Pixel 10 Pro XL (`1344 × 2992`, 6.8" 20:9 LTPO OLED, Tensor G5, 16 GB RAM, 48 MP 5× Telephoto) & Pixel Watch 4  
**OS Target:** Android 18 (`Dev` Preview → API 38 Platform Stability & QPR Lifecycle)  
**Cadence Specification:** **100 Sequential Waves** × **7 Concrete Improvements per Wave** = **700 Total Improvements**, with **Every 5th Wave (Waves 5, 10, 15, …, 100 = 20 Major Upgrades)** delivering a major architectural expansion.  
**Visual Design Language (Wave 014b28+ → Wave 100):** **Apple Sports / ESPN / Sleeper Editorial Sports Hub** — authentic school & NFL franchise primary/secondary team colors across all **138 FBS (+ 4 FCS)** & **32 NFL** teams, 1-tap **Clean Light** & **Midnight Dark** themes, spacious rounded floating cards with zero neon borders or `--` placeholder clutter, **clean editorial photography** (stadium hero banners, player portrait & action cards, swipeable game highlight photos, cover-art gaming shelves, and shareable trophy posters), a unified **Roster + Season Stats** card architecture, and optional **Live Sideline Coach** & **5× TV Photo Auto-Fill** tucked cleanly into top-bar actions.

> [!IMPORTANT]
> **Clean Editorial Photo & Sports-App Guardrails (Waves 015–100):**
> 1. **Clean First, Always:** Never reintroduce the legacy 40/60 split-screen (Waves `001–014` HUD layout is superseded on main tabs and scoped strictly to the optional pull-up Live Coach sheet), glowing neon boxes, `--` placeholder grids, or exposed hardware/debug labels. Keep every card spacious, legible, and styled dynamically in the user's real College or NFL team colors across both **Clean Light** and **Midnight Dark** modes.
> 2. **Tasteful Editorial Photography:** Integrate photos cleanly like Apple Sports, ESPN, and Sleeper — `16:9` stadium/cover banners with smooth team-color gradient scrims, crisp rounded athlete portraits & action shots on Roster/Leader/Award cards, and 1–3 photo game-recap carousels, always compressed (`WebP`) and recycled immediately (`Bitmap.recycle()`, zero manual `System.gc()`) to keep memory ultra-light.
> 3. **Dynasty & Career Hub at the Center:** Prioritize multi-save switching (e.g., Delaware Blue Hens `CFB 27` Dynasty & Philadelphia Eagles `Madden 27` Franchise), full schedules, standings, unified Roster + Player Stats, Recruiting/Visits/Draft storytelling, Trophy Rooms, overall PS5/Gaming Library shelves, and 1-tap Google Sheets / `.CSV` sync — keeping in-game play-calling tools tucked neatly out of the way until needed.

---

## Major Upgrade Milestone Index (Every 5th Wave)

| Major Upgrade | Wave | Architectural Theme | Primary Subsystem |
| :--- | :--- | :--- | :--- |
| **Major Upgrade #01** ✅ | **Wave 005** | Android 18 Platform Stability (`compileSdk = 38` / `targetSdk = 38`) & LTPO Frame Pacing | Core OS / Gradle / Compose |
| **Major Upgrade #02** ✅ | **Wave 010** | Tensor G5 On-Device Structured Extraction & Initial Sports Card Architecture | On-Device AI + Cards |
| **Major Upgrade #03** | **Wave 015** | Editorial Photo Studio, Stadium Hero Banners & Full 138-FBS (+4 FCS) / 32-NFL Team Identity Suite | Photography + Team Design |
| **Major Upgrade #04** | **Wave 020** | Shareable Broadcast Graphic Cards, Box-Score Photo Recaps & Visual Season Storyboards | Media Export + Schedule |
| **Major Upgrade #05** | **Wave 025** | CFB 27 Signing Day Photo Showcase, Official Visits, Transfer Portal & Offseason Progression | CFB 27 Recruiting & Portal |
| **Major Upgrade #06** | **Wave 030** | CFB 27 Program Legacy Museum, All-Time School Record Book, AD Goals & Coaching Tree Hub | CFB 27 Heritage & Records |
| **Major Upgrade #07** | **Wave 035** | Interactive 12-Team College Football Playoff Bracket, Polls & Conference Realignment | CFB 27 Postseason & Polls |
| **Major Upgrade #08** | **Wave 040** | Madden 27 Clean Front Office Cap Timeline, Free Agency & Multi-Year Contract Hub | Madden 27 Front Office |
| **Major Upgrade #09** | **Wave 045** | Madden 27 Draft Night Tracker, Prospect Portrait Cards & Rookie Class Gallery | Madden 27 Draft War Room |
| **Major Upgrade #10** | **Wave 050** | "Saturday-to-Sunday" College-to-NFL Alumni Universe & Connected Career Timeline | CFB 27 ↔ Madden 27 Bridge |
| **Major Upgrade #11** | **Wave 055** | Smart Screenshot & `5×` TV Auto-Sync Studio (Scores, Stats & Auto-Cropped Portraits) | CameraX & Photo Picker AI |
| **Major Upgrade #12** | **Wave 060** | Clean Visual Playbook Diagram Studio & Optional Voice/Touch Sideline Coach | Optional Game-Day Tools |
| **Major Upgrade #13** | **Wave 065** | Android 18 Home-Screen Team/Photo Widgets & Pixel Watch 4 Companion Glance Suite | Widgets & Wearables |
| **Major Upgrade #14** | **Wave 070** | 32-User Online Dynasty & Madden League Hub with Discord / Chat Recap Cards | Online Leagues & Social |
| **Major Upgrade #15** | **Wave 075** | Head-to-Head Rivalry Preview, Photo Matchup Spotlights & Opponent Scouting Dossiers | Rivalries & Matchup Prep |
| **Major Upgrade #16** | **Wave 080** | Clean Roster Health, CFB 27 Wear & Tear, Mass Backup Subs & 4-Game Redshirt Suite | Roster Health & Eligibility |
| **Major Upgrade #17** | **Wave 085** | Cover-Art Gaming Library Shelf, Screenshot Journal & Live Google Sheets Studio | Gaming Shelf & Spreadsheets |
| **Major Upgrade #18** | **Wave 090** | Adaptive Big-Screen Split Layout, Android 18 Global Search & 120Hz Photo Transitions | Adaptive UI & AppSearch |
| **Major Upgrade #19** | **Wave 095** | Interactive Visual Season Yearbook, Ring of Honor Plaques & Printable Dynasty Posters | Yearbooks & Hall of Fame |
| **Major Upgrade #20** | **Wave 100** | Sideline IQ v2.0 Flagship Sports Companion & Next-Gen (`CFB 28` / `Madden 28`) Bridge | v2.0 Golden Master |

---

## Epoch 1: Android 18 Hardening & Thumb-Zone Ergonomics (Waves 001–005 · ✅ Shipped Foundation)
*(Note: Waves `001–014` shipped as the pre-`014b28` engine foundation; all legacy 40/60 split-screen HUD constraints below apply strictly to the optional pull-up Live Sideline Coach sheet, never the main 5-tab Apple Sports UI.)*

### ✅ Wave 001 — Pixel 10 Pro XL One-Handed Grip & Haptic Calibration
1. **[W001.1]** Add left-handed vs. right-handed controller-grip mirroring inside `ThumbZoneScaffold` (Live Coach sheet) to bias primary steppers toward the active thumb arc.
2. **[W001.2]** Map Android 18 `VibrationEffect.Composition` primitives (`PRIMITIVE_CLICK`, `PRIMITIVE_TICK`, `PRIMITIVE_THUD`) to distinct `WORKED` vs. `BURNED` play outcomes.
3. **[W001.3]** Enforce dynamic `64dp` minimum touch-target padding on bottom-row action buttons when Rapid-Snap No-Huddle mode is active.
4. **[W001.4]** Introduce edge-swipe gesture exclusion zones (`setSystemGestureExclusionRects`) solely along the bottom `120dp` horizontal stage-pill strip to prevent accidental back-swipes mid-drive.
5. **[W001.5]** Add ambient living-room luminance sensing to dim pure-white `#FFFFFF` live coach numerals to `#E2E8F0` in dark home-theater rooms without losing OLED contrast.
6. **[W001.6]** Persist last-selected sub-deck tab per game mode (`GameDayThumbDeckTab`, `CfbDynastyDeckTab`, `MaddenOfficeDeckTab`) in Jetpack DataStore.
7. **[W001.7]** Add automated Compose UI test scoped strictly to the optional pull-up `LiveSidelineCoachSheet` asserting primary live-snap controls remain inside the lower `60%` thumb reach at `1344 × 2992` resolution (while main 5-tab screens retain full top-bar Save Switcher and action ergonomics).

### ✅ Wave 002 — 4th-Down & 2-Point Situational Precision Refinements
1. **[W002.1]** Incorporate kicker Kick Power (`KPW`) rating slider (`70..99`) into `FourthDownEngine` to calibrate exact CFB 27 vs. Madden 27 max FG range.
2. **[W002.2]** Add stadium wind speed and direction vector (`-20..+20 mph` headwind/tailwind/crosswind) modifier to outdoor FG probability curves.
3. **[W002.3]** Model CFB 27 overtime escalation rules — enforcing **mandatory 2-point tries after touchdowns starting in `2OT`** and alternating `3-yard-line` 2-point shootout probabilities starting in **`3OT+`** — separately from regulation 2-point conversion equity.
4. **[W002.4]** Model Madden 27 regular-season vs. postseason NFL overtime possession rules in 4th-quarter tie/deficit 2-point decisions.
5. **[W002.5]** Add punter Coffin-Corner net punt expected yardage curves inside `OPP 45` to `OWN 40` gray-zone decisions.
6. **[W002.6]** Highlight break-even conversion threshold (`Need >= 47%`) directly on the Live Coach 4th-down readout card.
7. **[W002.7]** Add 1-tap undo toast (4-second non-blocking bottom snackbar) for accidental score or yard-line stepper taps.

### ✅ Wave 003 — End-of-Half Clock & Timeout Theory Upgrades
1. **[W003.1]** Separate CFB 27 first-down clock-stop rules inside the final `2:00` of Q2/Q4 from Madden 27 in-bounds continuous runoff mechanics.
2. **[W003.2]** Add Accelerated Clock runoff setting (`10s / 15s / 20s / Off`) to match the coach's exact Dynasty or Franchise league sliders.
3. **[W003.3]** Compute defensive timeout call timing ("Call TO immediately before 2:00 stop vs. hold for 3rd down") when opponent has possession.
4. **[W003.4]** Add intentional-safety / long-run-out clock drain calculator for 4th-down leads inside `0:12` remaining.
5. **[W003.5]** Model spike-ball (`-3s`) vs. hurry-up warp runoff (`-8s..14s` by field distance) for late 2-minute offensive comeback drives.
6. **[W003.6]** Surface clean victory-lock accent pill on the Live Coach clock card whenever Victory Formation kneel-out becomes mathematically guaranteed.
7. **[W003.7]** Add parameterized JUnit boundary tests across all `0..3` timeout combinations spanning the `2:05` to `1:55` clock transition.

### ✅ Wave 004 — Room SQLite Query Indexing & Startup Latency Optimization
1. **[W004.1]** Add composite Room index `(sessionId, down, fieldZone)` on `play_call_logs` for sub-2ms situational tendency filtering.
2. **[W004.2]** Enable SQLite Write-Ahead Logging (`JournalMode.WRITE_AHEAD_LOGGING`) explicitly on `SidelineIqDatabase` for lock-free concurrent OCR writes and UI reads.
3. **[W004.3]** Export and commit canonical `schemas/com.sidelineiq.app.data.local.SidelineIqDatabase/1.json` Room migration baseline test fixture.
4. **[W004.4]** Add `distinctUntilChanged()` guards across all combined `StateFlow` pipelines to prevent redundant card recompositions.
5. **[W004.5]** Annotate all UI state and domain output data classes with `@Immutable` so Jetpack Compose skips unchanged subtrees.
6. **[W004.6]** Move initial database seed check onto background `Dispatchers.IO` pre-warm coroutine tied to `ReportFullyDrawn` startup tracing.
7. **[W004.7]** Add exported JSON backup/restore of the entire Room database via Android 18 `ACTION_CREATE_DOCUMENT` with explicit URI permission flags.

### ✅ Wave 005 — [MAJOR UPGRADE #01] Android 18 Platform Stability (`API 38`) & LTPO 1–120Hz Engine
1. **[W005.1]** Flip default `sideline.sdkChannel` from `compileSdkPreview = "Dev"` / `targetSdkPreview = "Dev"` to finalized `compileSdk = 38` / `targetSdk = 38` upon Platform Stability.
2. **[W005.2]** Upgrade `buildToolsVersion` from `37.0.2` fallback to stable `38.0.0` while retaining automated Gradle property rollback protection.
3. **[W005.3]** Implement Jetpack Macrobenchmark & Baseline Profile generator (`:baselineprofile` module) targeting Pixel 10 Pro XL Tensor G5 ART ahead-of-time compilation.
4. **[W005.4]** Wire `Window.setFrameRate` / Compose adaptive frame-rate hints so idle screens drop to `10Hz` LTPO between interactions and ramp to `120Hz` on touch contact.
5. **[W005.5]** Enable AGP 9.5+ `MissingExplicitUriGrant` as a hard build-failing `error` lint gate across all document, share, and camera capture intents.
6. **[W005.6]** Integrate bytecode & ART verification task scanning project and transitive third-party AARs for `Camera1`, `MessageQueue` private field reflection, value-class `monitor-enter` instructions, Android 18 ART runtime `sealed class` hierarchy violations, and forbidden `System.gc()` calls.
7. **[W005.7]** Certify Android 18 per-process background soft memory budget under simulated 4-app multitasking (`< 14 MB` background PSS with zero cold activity recreation).

---

## Epoch 2: Tensor G5 On-Device Intelligence & OCR Speed (Waves 006–010 · ✅ Shipped Foundation)

### ✅ Wave 006 — TV Screen De-Skew/Glare Optics & Modern Picture-Based Visual Cards
1. **[W006.1]** Add 4-corner perspective homography de-skewing and Gaussian anti-moiré pre-filtering (`TvImagePreProcessor`) on `5.0×` Telephoto TV captures to suppress OLED/QLED pixel-grid interference.
2. **[W006.2]** Detect specular living-room glare hotspots (`>245` luma histogram peak) with a `5°` tilt alert and lock CameraX center `16:9` TV ROI auto-exposure metering.
3. **[W006.3]** Add hardware Volume-Down shutter capture, pinch-to-fine-tune optical zoom (`1.0×..6.5×` alongside `1× / 2× / 5×` pills), and `Camera2CameraInfo` physical `110mm eq. 5× Periscope` lens badge.
4. **[W006.4]** Replace text-heavy Game-Day readouts with a live 100-yard **Turf Field Visualizer (`SidelineFieldCanvas`)** drawing end-zones, L/Mid/R hash ball spot, 1st-down laser, FG target arc, and wind vector arrow.
5. **[W006.5]** Render miniature **X's & O's Defensive Coverage Shell Diagrams (`CoverageShellDiagramCanvas`)** on shell tiles and **Radial Ring Gauges (`VisualGaugeRing`)** for 4th-Down WP, FG Make %, and Career Win %.
6. **[W006.6]** Upgrade the **Overall Gaming & Dynasty List** and **Player Stats** into picture-based hero cover cards and circular player avatars via Android 18 Photo Picker (`SidelineMediaStore`) paired with visual stat bars.
7. **[W006.7]** Route `5.0×` TV Box-Score & Stat captures straight into the **Player/Game Stats Tracker**, **Overall Gaming & Dynasty Ledger**, and **5-Workbook `.CSV`/`TSV`/Google Sheets Spreadsheet Studio**.

### ✅ Wave 007 — Spatial Column Alignment for EA Sports TV Menus
1. **[W007.1]** Build bounding-box X/Y row clusterer in `TvScreenStructuredExtractor` so multi-column TV tables stay aligned even if the phone is tilted `±4°`.
2. **[W007.2]** Add fuzzy Levenshtein dictionary matching against all **138 FBS school names (+ 4 generic FCS opponent slots: `FCS East`, `FCS West`, `FCS Midwest`, `FCS Southeast`)** for CFB 27 schedules and Recruiting Top-5 influence bars.
3. **[W007.3]** Add fuzzy position & dev-trait token normalizer (`SSXF` -> `X_FACTOR`, `S-STAR` -> `SUPERSTAR`) for Madden 27 Roster/Cap tables.
4. **[W007.4]** Parse CFB 27 letter-grade badges (`A+`, `A-`, `B+`, `C-`) from red/green pill boxes on Recruiting Pitch grids.
5. **[W007.5]** Parse quarter-by-quarter box-score lines (`Q1 Q2 Q3 Q4 OT TOTAL`) directly into drive efficiency summaries.
6. **[W007.6]** Highlight low-confidence OCR cells (`confidence < 0.78`) in amber inside the override review sheet with cropped visual TV row thumbnails rather than raw OCR text dumps.
7. **[W007.7]** Add batch multi-snap queue (`Snap Page 1 -> Scroll TV -> Snap Page 2 -> Commit All`) freeing each bitmap immediately before capturing the next frame and syncing rows to `Player_Game_Stats`.

### ✅ Wave 008 — Android 18 Photo Picker & Scoped Media Workflow Enhancements
1. **[W008.1]** Embed `EmbeddedPhotoPickerView` cleanly inside the import bottom sheet on API 38 devices using `EmbeddedPhotoPickerSession`.
2. **[W008.2]** Configure `setAllowedNavigationTabs` to restrict embedded tabs to `NAV_TAB_PHOTOS` and `NAV_TAB_COLLECTIONS` for faster screenshot access.
3. **[W008.3]** Wire `EmbeddedPhotoPickerClient.onCameraButtonClicked()` from the Android 18 inline camera tile straight to the `5.0×` CameraX viewfinder (enforcing explicit URI grants on external camera capture fallbacks).
4. **[W008.4]** Hide expanded search chrome via `setSearchBarVisibleInExpandedMode(false)` to preserve one-handed thumb ergonomics.
5. **[W008.5]** Support importing PS5 / Xbox Series X capture-app screenshots synced to Google Photos via Photo Picker without broad storage permissions.
6. **[W008.6]** Handle Ultra HDR (`JPEG_R`) and 10-bit HEIC screenshots cleanly in `ImageDecoder` by forcing SDR software tone-mapping for crisp OCR contrast.
7. **[W008.7]** Auto-purge temporary cache files under `cacheDir/tv_ocr/` older than 60 seconds via `BitmapLifecycleGuard` sweep.

### ✅ Wave 009 — `gemini-helium` Structured Schema & Token Optimization
1. **[W009.1]** Crop inactive black TV bezel margins prior to JPEG Base64 encoding, cutting `gemini-helium` image input tokens and latency by ~38%.
2. **[W009.2]** Store optional `gemini-helium` API key exclusively in hardware-backed Android Keystore via **Jetpack DataStore + Google Tink (`AndroidKeysetManager` AES-256-GCM)** — zero deprecated `EncryptedSharedPreferences`.
3. **[W009.3]** Add strict JSON Schema validation and automatic local ML Kit fallback if network RTT exceeds `3,500 ms` mid-game.
4. **[W009.4]** Support streaming `step.delta` partial row previews from `gemini-helium` (`stream = true`) so row #1 appears while row #8 decodes.
5. **[W009.5]** Record internal diagnostic token & latency metrics inside `OcrCaptureAuditEntity` without exposing debug jargon on consumer UI cards.
6. **[W009.6]** Implement offline queue flag allowing TV photos metadata-hashed on airplane mode to re-parse when Wi-Fi reconnects if requested.
7. **[W009.7]** Enforce `store = false` on all `gemini-helium` Interactions API calls so user TV captures are never retained server-side.

### ✅ Wave 010 — [MAJOR UPGRADE #02] Initial Sports Card Architecture & Tensor G5 On-Device Coaching Brain
1. **[W010.1]** Integrate Android AICore / Tensor G5 TPU runtime for 100% offline structured JSON table parsing when no cloud API key is configured.
2. **[W010.2]** Ship domain-tuned football prompt grammar mapping raw OCR tokens into typed `CfbRecruitEntity` and `MaddenPlayerContractEntity` schemas on-device.
3. **[W010.3]** Generate on-device vector embeddings for custom playbook notes so natural-language counter queries ("beater for cover 3 mable") match instantaneously.
4. **[W010.4]** Coordinate NPU model unload callbacks with Android 18 centralized AI/ML memory budgets when Sideline IQ moves to background.
5. **[W010.5]** Add local confidence calibration scoring each extracted recruit/contract field before surfacing in the review card.
6. **[W010.6]** Enable zero-latency tactical explanation summaries ("Why Go For It beats 54-yd R-Hash FG here") rendered locally on Tensor G5 alongside Team Crest, OVR/OFF/DEF pills, and 3-player comparisons.
7. **[W010.7]** Benchmark end-to-end `5.0× Snap -> Structured Room Preview` under `450 ms` P95 on Pixel 10 Pro XL with `< 16 MB` peak transient heap.

---

## Epoch 3: Live Drive Analytics, Playbook Audibles & Editorial Photo Studio (Waves 011–015)

### ✅ Wave 011 — Drive Tracker & Down-Series Momentum Analytics
1. **[W011.1]** Group `PlayCallLogEntity` snaps into numbered offensive drives (`Drive #1 .. #12`) with start yard line, plays, yards, and points-per-drive (`PPD`).
2. **[W011.2]** Compute live Explosive Play Rate (`Runs >= 12 yds`, `Passes >= 18 yds`) and Stuff Rate (`<= 0 yds`) inside the Live Coach summary strip.
3. **[W011.3]** Track 1st-down efficiency ("On-Schedule `>= 4 yds`") to warn when predictable 1st-down inside zone calls set up 3rd-and-long blitzes.
4. **[W011.4]** Add Red-Zone TD Conversion % vs. FG settle rate across High Red Zone (`20–11`) and Low Red Zone (`10–4`).
5. **[W011.5]** Auto-advance ball spot and down/distance when logging a play with explicit yardage gain via optional quick-yardage wheel (`-5..+25+`).
6. **[W011.6]** Add "New Game / Reset Drive" confirmation bottom sheet archiving completed game sessions into seasonal schedule history.
7. **[W011.7]** Surface post-game 3-bullet "Keys to Victory / What Burned Us" recap card upon Q4 `0:00` and sync drive logs to `Player_Game_Stats`.

### ✅ Wave 012 — Defensive Call-Sheet & Opponent Offense Tracker
1. **[W012.1]** Add `OFFENSE / DEFENSE` possession flip button in the Live Coach sheet so Sideline IQ supports both sides of the ball (e.g., Delaware Spread offense & `3-3-5 Tite` defense).
2. **[W012.2]** Track opponent offensive personnel groupings (`11 Pers`, `12 Pers`, `21 Pers`, `Empty`, `5-Wide Spread`) by down and hash.
3. **[W012.3]** Flag opponent RPO / QB Scramble / Corner-Route tendencies and suggest defensive shell + contain adjustments (`3-3-5 Tite Cover 4 Palms + QB Spy`).
4. **[W012.4]** Log defensive pressure win rate across 3-man rush, 4-man rush, Sim Creeper, Nickel Blitz, and Cover 0 Fire.
5. **[W012.5]** Add CFB 27 Pre-Snap Shell Disguise reminder ("Show Cover 2 -> Rotate Cover 3 Buzz") to bait user/CPU RPO reads.
6. **[W012.6]** Add Madden 27 Coaching Adjustments checklist (Zone Drops `Flats 5 / Curl-Flats 20 / Hooks 10`, Ball-in-Air `Play Ball`, Option `Conservative`).
7. **[W012.7]** Store per-opponent defensive gameplan presets in Room so recurring conference/division opponents load historical tendencies automatically.

### ✅ Wave 013 — Special Teams, Field Position & Hidden-Yards Engine
1. **[W013.1]** Add kickoff strategy advisor (Touchback vs. Sky Kick to 5-yd coffin corner vs. Onside Kick probability by clock/timeouts).
2. **[W013.2]** Add Onside Kick vs. Deep Kick + 3-Timeouts Defensive Stop win-probability comparator inside final `2:30` of Q4.
3. **[W013.3]** Track Punt Return Block vs. Safe Man alignment alerts on 4th-and-short midfield fake-punt danger zones.
4. **[W013.4]** Model college wide-hash FG centering runs ("Run left sweep on 3rd & 14 to center 46-yd FG onto middle hash").
5. **[W013.5]** Add "Ice the Kicker / Save Timeout for Comeback Drive" decision prompt before opponent late-game FG snaps.
6. **[W013.6]** Compute hidden-yardage net field-position differential (`Avg Start Own 34 vs Opp Own 23 = +11 yds`) on the halftime break card.
7. **[W013.7]** Add two-minute hail-mary / lateral-drill defensive prevent alignment reminder under `0:08` remaining.

### ✅ Wave 014 — Custom Playbook Formation & Audible Bag Manager (` through 014b28 Editorial Reset`)
1. **[W014.1]** Group `PlaybookCounterNoteEntity` entries into 4-play Audible Sets matching EA's in-game formation audible slots (`Square/X`, `Triangle/Y`, `L1/LB`, `R1/RB`).
2. **[W014.2]** Ensure every saved formation audible set checks green across all 4 core defensive families (`Man Blitz`, `1-High Zone`, `2-High Zone`, `Match`).
3. **[W014.3]** Flag "Audible Blindspots" when a formation in your custom playbook lacks a dedicated Man-Blitz hot-beater or light-box run audible.
4. **[W014.4]** Add custom Hot-Route shorthand tags (`X->Drag`, `Y->Seam`, `RB->Texas`, `Z->Smart-Out`) rendered cleanly on counter cards.
5. **[W014.5]** Support importing and exporting custom playbook counter JSON packs to share between Dynasty and Franchise profiles.
6. **[W014.6]** Rank formation plays dynamically by live logged success rate (`historicalWinRatePct` blended via Bayesian prior with in-game logs).
7. **[W014.7]** Add 1-thumb "Star / Bread-and-Butter" pin filter surfacing your top 6 money plays + complete the `014b28` transition to the clean 5-tab Apple Sports / Sleeper Editorial Sports Hub.

### Wave 015 — [MAJOR UPGRADE #03] Editorial Photo Studio, Stadium Hero Banners & Full 138-FBS (+4 FCS) / 32-NFL Team Identity Suite
1. **[W015.1]** Expand `TeamCatalog` to all **138 FBS college football programs** (plus **4 generic FCS opponent slots: `FCS East`, `FCS West`, `FCS Midwest`, `FCS Southeast`**) and **all 32 NFL franchises** with authentic primary, secondary, and alternate accent hex palettes, mascots, and conference affiliations (`CUSA`, `SEC`, `Big Ten`, `NFC East`, etc.).
2. **[W015.2]** Add optional **16:9 Stadium & Gameday Hero Photo Banners** on the `Hub` team card (e.g., Delaware Stadium or Lincoln Financial Field) with a smooth team-color gradient scrim so white headlines stay razor-sharp in both Clean Light and Midnight Dark modes.
3. **[W015.3]** Upgrade unified `Roster` and `Team Leaders` cards with crisp rounded **Athlete Portrait & Action-Shot Avatars** picked via Android 18 Photo Picker (`PickVisualMedia`), falling back cleanly to team-colored position badges when no photo is set.
4. **[W015.4]** Add a **Custom TeamBuilder Brand Studio** supporting custom uploaded school/franchise crests, secondary wordmark photos, and hex/swatch color pickers for user-created teams.
5. **[W015.5]** Allow attaching **1–3 Game Highlight Photos** (PS5 screenshots or TV snaps) directly to any completed game on `Schedule`, displayed as a clean rounded horizontal photo strip inside the game recap.
6. **[W015.6]** Build an automatic downsampling & `WebP` compression pipeline (`<= 160 KB` per saved photo, immediate `Bitmap.recycle()` on full-res decode) so hundreds of dynasty photos run at 120Hz with near-zero RAM impact.
7. **[W015.7]** Add photo-inclusive `.sidelinebackup` archive export/import options so custom team logos, stadium banners, game highlights, and player portraits back up alongside your Room database.

---

## Epoch 4: Apple Sports Schedule, Standings, Athlete Profiles & Shareable Graphics (Waves 016–020)

### Wave 016 — Full-Season Pre-Built Schedule Grid (`vs` / `@` / Bye / Rivalry & Postseason)
1. **[W016.1]** Upgrade `Schedule` to support pre-building your entire **12-to-17 week season slate** ahead of time (`Week 0..18`, `Bye Weeks`, `Conference Title`, `Bowl / CFP`, `NFL Wild Card..Super Bowl`).
2. **[W016.2]** Add clean **Home (`vs`), Away (`@`), and Neutral Site (`N`)** location toggles on every scheduled matchup row with automatic home/road record splits (`Home 3-0 • Away 3-0`).
3. **[W016.3]** Support pre-game **AP / CFP `#1..#25` Ranking Badges** on both your team and your opponent (`Delaware @ #1 Notre Dame`, `vs #19 Vanderbilt`) rendered cleanly beside each team crest.
4. **[W016.4]** Tag marquee rivalry matchups (`Battle of the Blue`, `White Out`, `NFC East Showdown`) with a subtle gold rivalry trophy pill on the schedule card.
5. **[W016.5]** Turn unplayed future weeks into 1-tap **`Enter Final Score`** rows so logging game day takes two number taps without re-typing the opponent's name.
6. **[W016.6]** Display clean **Win/Loss Streak, Points Per Game, and Home/Road Split** pills at the top of the `Schedule` tab with zero empty `--` boxes.
7. **[W016.7]** Sync full pre-season and completed schedules automatically into the `Season_Ledger` spreadsheet workbook for Google Sheets and `.CSV` export.

### Wave 017 — Conference Standings, Top 25 Poll Votes & Playoff Picture Cards
1. **[W017.1]** Add a clean **`Standings`** segment inside `Schedule` tracking your Conference or NFL Division table (`Conf W-L`, `Overall W-L`, `PF`, `PA`, `Streak`) styled in every team's real colors.
2. **[W017.2]** Auto-populate conference and division teams directly from `TeamCatalog` based on your active school's conference (`Conference USA`, `Big Ten`, `SEC`, `ACC`, `Big 12`, etc.) or NFL division (`NFC East`, `AFC West`, etc.).
3. **[W017.3]** Add a clean **Top 25 Poll & "Others Receiving Votes / #25 Cutoff" Tracker** pill letting you log your weekly poll votes, `#25` cutoff distance, and national ranking (`RV -> #22 -> #11 -> #1`) across the season.
4. **[W017.4]** Render a minimalist **Rank Movement Sparkline** (`↑4`, `↓2`, `—`) right inside your `Hub` team banner whenever your team is ranked or receiving votes.
5. **[W017.5]** Highlight clinched division titles, conference championship berths (`CUSA Title Berth`), and first-round playoff byes with subtle team-colored status badges.
6. **[W017.6]** Support quick screenshot/TV scan import of the in-game Conference Standings table straight into your clean Standings view.
7. **[W017.7]** Export weekly standings snapshots cleanly to `.CSV` / Google Sheets for multi-season archive tracking.

### Wave 018 — ESPN / Sleeper Athlete Profile Pages & Multi-Season Career Stat Tables
1. **[W018.1]** Create a full-screen **Athlete Profile View** when tapping any player on `Roster`, featuring an editorial **action-photo or portrait header** tinted with your team's primary color.
2. **[W018.2]** Add optional clean bio chips on Athlete Profiles (`Jersey #`, `Height / Weight`, `Hometown or Alma Mater`, `Archetype`) without cluttering the quick-add player form.
3. **[W018.3]** Build a **Multi-Season Career Stat Table** inside every Athlete Profile (`2027 FR`, `2028 SO`, `2029 JR`, `2030 SR`, plus `Career Totals`) so a player's entire 4-year college or 10-year NFL arc lives on one card.
4. **[W018.4]** Render a clean **OVR Progression Pill Strip** (`76 FR → 83 SO → 89 JR → 94 SR`) showing offseason training jumps over the player's career.
5. **[W018.5]** Add **Player Honor & Award Chips** (`Captain`, `Conference POTW`, `National POTW`, `All-Conference`, `All-American`, `Heisman`, `Pro Bowl`, `Super Bowl MVP`) displayed cleanly beneath the player's portrait.
6. **[W018.6]** Allow attaching a secondary **Career Highlight Photo** (e.g., game-winning TD screenshot or award ceremony shot) to a star player's profile gallery.
7. **[W018.7]** Roll up per-season player stat lines automatically into Career Totals in both the Athlete Profile and the `Player_Game_Stats` spreadsheet tab.

### Wave 019 — Expanded Box Scores, Team Stat Matchup Bars & Highlight Photo Carousels
1. **[W019.1]** Allow tapping any completed game on `Schedule` to open a clean **Apple Sports Game Recap & Box Score Sheet**.
2. **[W019.2]** Add **Quarter-by-Quarter Linescore Tables** (`Q1 | Q2 | Q3 | Q4 | OT | FINAL`) with both teams' real crests and colors.
3. **[W019.3]** Add optional **Team Comparison Bars** (`Total Yards`, `Pass Yards`, `Rush Yards`, `Turnovers`, `3rd Down %`) rendered as clean, proportional dual-team color bars.
4. **[W019.4]** Link **Players of the Game** (`Top Passer`, `Top Rusher/Receiver`, `Defensive Star`) with circular player portraits directly to that week's game recap.
5. **[W019.5]** Display attached **Game Highlight Photos** in a smooth, rounded edge-to-edge swipeable photo carousel at the top of the Game Recap view.
6. **[W019.6]** Add a clean 2-sentence **Game Story Note** field for jotting down memorable moments (`68-35 road win at Missouri State; starters rested all Q4 and Jo Silver won National Offensive POTW`).
7. **[W019.7]** Auto-link single-game stat performances logged inside a Box Score straight to each player's season stat totals if desired.

### Wave 020 — [MAJOR UPGRADE #04] Shareable Broadcast Graphic Cards & Visual Season Storyboards
1. **[W020.1]** Build an off-screen Compose-to-PNG **Sports Graphic Card Renderer** styled like modern ESPN / Apple Sports / Sleeper social share cards.
2. **[W020.2]** Generate 1-tap **Final Score Recap Cards** combining your team's real colors, both team crests, final score, game highlight photo, and 3 key player stat lines.
3. **[W020.3]** Generate **Star Player Spotlight & Weekly Honor Cards** showcasing the athlete's action photo, OVR badge, team crest, and stat totals.
4. **[W020.4]** Generate **Verbal Commitment & Draft Pick Graphic Edits** pairing a prospect's portrait photo with their new school or NFL franchise colors.
5. **[W020.5]** Generate a single-image **Full Season Schedule Poster** listing every `W/L` result, opponent crest, final record, and bowl/playoff trophy badge.
6. **[W020.6]** Share all generated PNG graphics via Android 18 `FileProvider` + `Intent.ACTION_SEND` with explicit `FLAG_GRANT_READ_URI_PERMISSION` and immediate `Bitmap.recycle()` cleanup.
7. **[W020.7]** Add a clean **Saved Graphics Gallery** inside `Career` so your favorite season posters and commitment cards can be viewed anytime.

---

## Epoch 5: CFB 27 Recruiting Class Showcase, Official Visits, Transfer Portal & Offseason Progression (Waves 021–025)

### Wave 021 — Visual Recruiting Class Board, Official Visits & Stage Cutdowns
1. **[W021.1]** Upgrade CFB 27 `Recruiting` cards to support optional **Prospect Portrait Photos** (from in-game screenshots or custom portraits) alongside crisp gold star ratings (`★★★` to `★★★★★`).
2. **[W021.2]** Add clean **Gem (`💎`) and Bust (`⚠️`) Scouting Tags** on recruit cards with zero form bloat (1-tap toggle chip).
3. **[W021.3]** Add a clean **Recruiting Class Summary Header** displaying `Total Signees`, `5★ / 4★ / 3★ Breakdown`, `Average Star Rating`, and `National Class Rank (#1..#138)`.
4. **[W021.4]** Support logging a prospect's **Hometown / State** (`DE`, `PA`, `MD`, `NJ`, `VA`, `TX`, `FL`) and **Archetype / Build** (`6'4" 215 lbs`) as clean subtitle metadata.
5. **[W021.5]** Group targets and signed recruits cleanly by **Positional Needs Met** (`QB 1/1`, `OL 4/4`, `DB 3/4`) so scholarship balance is effortless to read at a glance.
6. **[W021.6]** Track **Stage Cutdowns (`Open → Top 8 → Top 5 → Top 3 → Verbal Commit`)** plus **Official Home Visit Weeks** (pairing recruits with scheduled home games like `Week 7 vs New Mexico State` and highlighting complementary position visit boosts), with a team-colored **`COMMITTED`** pill and 1-tap **`Promote to Next Year's Roster`** in the offseason.
7. **[W021.7]** Sync your full Recruiting Class & Visit Schedule table (`Name, Pos, Stars, Gem, State, Stage, Visit Week`) directly to the `Recruiting_Cap_Sheet` spreadsheet tab.

### Wave 022 — Offseason Position Changes, Training Jumps (`+OVR`) & Redshirt Planner
1. **[W022.1]** Build a clean **Offseason Progression Flow** for advancing your CFB 27 Dynasty (`Year 1 → Year 2+`) without losing previous season stats or graduates.
2. **[W022.2]** Advance returning player class years automatically (`FR → SO`, `RS FR → RS SO`, `JR → SR`) while archiving graduating seniors/drafted juniors into your Alumni Vault.
3. **[W022.3]** Add a fast **Offseason Training Results (`+OVR`) Updater** showing each player's rating jump (`81 → 87 (+6)`) with clean green progression pills on `Roster`.
4. **[W022.4]** Support 1-tap **Offseason Position Changes** (`ATH → QB/WR/S`, `OT → OG`, `CB → FS`) preserving the athlete's career stat history across positions.
5. **[W022.5]** Add a clean **Redshirt (`RS`) Toggle Pill** and games-played counter (`0/4 Games`) directly on freshman/underclassman player cards so you never burn a redshirt by mistake.
6. **[W022.6]** Highlight your offseason **Top 5 Breakout Risers** (biggest `+OVR` jumps) in a clean preseason spotlight card on `Hub`.
7. **[W022.7]** Record annual roster OVR snapshots so you can compare your team's talent growth year over year.

### Wave 023 — Transfer Portal Arrivals & Departures Ledger (With Former/New School Crests)
1. **[W023.1]** Add a dedicated **`Transfer Portal`** pill inside CFB 27 `Recruiting` separating High School Recruits from Portal Transfers cleanly.
2. **[W023.2]** Display **Incoming Transfers** with a visual **`Former School Crest → Your School Crest`** badge (`Penn State → Delaware`) in both schools' real colors!
3. **[W023.3]** Log **Outgoing Transfers** (`Your School Crest → New School Crest`) so you remember where former backups landed when you face them on future schedules.
4. **[W023.4]** Show **Immediate Starter Impact (`+OVR vs Current Starter`)** on incoming Portal targets to spot plug-and-play upgrades instantly.
5. **[W023.5]** Support 1-tap **`Add Incoming Transfer to Roster`** carrying over their photo, position, class year, OVR, and dev trait.
6. **[W023.6]** Track annual **Net Portal Gain/Loss** (`+4 Incoming (85 Avg OVR) • -2 Outgoing`) inside your Season History summary.
7. **[W023.7]** Export Transfer Portal transactions cleanly into your `Recruiting_Cap_Sheet` workbook.

### Wave 024 — Clean Pipeline States, School Grades & Dealbreaker Watch Pills
1. **[W024.1]** Add an optional, clutter-free **School Grades & Pipelines Card** (`Championship Contender`, `Pro Potential`, `Playing Time`, `Academic Prestige`, Top 5 Pipeline Tiers like `Tidewater / Big Apple / PA`) inside `Recruiting`.
2. **[W024.2]** Surface a subtle **Dealbreaker Watch Pill** on `Roster` or `Recruiting` cards ONLY when a player or target is genuinely at risk of transferring or locking you out.
3. **[W024.3]** Provide an instant **3-Checkmark Hard-Sell / Sway Pitch Solver** rendering a single clean **1-Line Pitch Recommendation** (`Hard Sell: Playing Time + Proximity to Home + Academic Prestige`) as soon as 2–3 green checks are uncovered.
4. **[W024.4]** Add a visual **Recruiting Footprint Breakdown** showing which states/pipelines produce your best signees (`PA 5`, `MD 4`, `NJ 3`, `DE 3`).
5. **[W024.5]** Keep all advanced pitch/grade inputs 100% optional inside a collapsed `'Pitch & Dealbreaker Details'` drawer so quick recruiting entry takes under 5 seconds.
6. **[W024.6]** Support importing school grades and prospect Top-5 bars from a `5×` TV photo without manual typing.
7. **[W024.7]** Maintain 100% Clean Light and Midnight Dark contrast across all star, gem, pipeline, and grade badges.

### Wave 025 — [MAJOR UPGRADE #05] CFB 27 Signing Day Photo Showcase, Official Visits, Transfer Portal & Offseason Progression
1. **[W025.1]** Unify **National Signing Day**, **Official Visit Outcomes**, **Transfer Portal Arrivals**, **Offseason Training `+OVR` Jumps**, and **New Season Rollover** into one guided **CFB Offseason Wizard**.
2. **[W025.2]** Render a clean **Signing Day Class Showcase Grid** featuring top signees' portraits, star ratings, gem badges, and hometowns styled in your school's primary colors.
3. **[W025.3]** Promote all signed HS recruits and Portal commits onto your active `Roster` as incoming `FR` / `TR` players in a single confirmation tap!
4. **[W025.4]** Auto-archive graduating Seniors and early NFL Draft declarations into your **Program Alumni & Trophy History** before Week 0 kickoff.
5. **[W025.5]** Generate a shareable **Offseason Recap Graphic Card** (`Class Rank`, `Top Signee Portrait`, `Top Portal Addition`, `New Team OVR`) for friends and online dynasties.
6. **[W025.6]** Keep optional **NIL Budget & Dynasty Points** tracking available as a clean, non-intrusive budget pill on `Recruiting`.
7. **[W025.7]** Verify seamless multi-season progression across 10+ consecutive seasons with zero duplicate rows and instant `.CSV` / Google Sheets sync.

---

## Epoch 6: CFB 27 Coaching Career, AD Goals, Record Books & Trophy Heritage (Waves 026–030)

### Wave 026 — Coach Career Resume, AD Contract Goals & Multi-Stop Timeline
1. **[W026.1]** Build a clean **Head Coach Bio & Career Timeline Card** inside `Career` (`2027–Present HC at Delaware`) showing each stop's real school crest and colors!
2. **[W026.2]** Track your **Record, Win %, Conference Titles, Bowl/CFP Appearances, and National Championships** broken down by every school or NFL team you've coached.
3. **[W026.3]** Support **Taking a New Job (Coaching Carousel)** within the same Dynasty save — archiving your previous school's era cleanly while re-theming the app to your new school's colors!
4. **[W026.4]** Add optional **Coach Portrait / Headset Photo** on your Career Bio Card alongside your coaching Alma Mater and scheme tags (`Delaware Spread` / `3-3-5 Tite`).
5. **[W026.5]** Track **Coach Prestige, Level Progression (`Level 1 → 50+`), Dynasty Points, and AD Contract Goals** (e.g., `Win a Road Game ✓`, `Win 75% of CUSA Games`, `Reach Top 25 Within 3 Seasons`) as clean milestone check-pills.
6. **[W026.6]** Highlight career milestone wins (`First FBS Road Win`, `First Ranked Win`, `50th Win`, `First CFP Berth`) automatically on your Career timeline.
7. **[W026.7]** Export your complete multi-stop Coaching Resume & AD Goal History to `.CSV` / Google Sheets or a shareable Coach Bio Graphic.

### Wave 027 — Coordinator & Support Staff Ledger + Coaching Tree Lineage
1. **[W027.1]** Add a clean **Coaching & Support Staff Card** (`Offensive Coordinator`, `Defensive Coordinator`, and `CFB 27 Support Staff Slots`) showing names, schemes, archetype/boost badges, and tenure years.
2. **[W027.2]** Log when a former OC or DC leaves to take a Head Coaching job elsewhere, building a visual **Coaching Tree** with their new school's real crest!
3. **[W027.3]** Alert on `Schedule` whenever you match up against a former coordinator from your Coaching Tree (`Coaching Tree Matchup vs Former OC`).
4. **[W027.4]** Track team offensive PPG and defensive PPG trends under each coordinator's tenure.
5. **[W027.5]** Keep coordinator and support-staff tracking lightweight and optional with zero complex skill-tree clutter required.
6. **[W027.6]** Support optional coordinator portrait avatars matching the clean Athlete Profile visual style.
7. **[W027.7]** Include Coaching Staff & Tree milestones inside end-of-season Career archives.

### Wave 028 — All-Time School & Franchise Record Book (With Record-Holder Portraits)
1. **[W028.1]** Add a dedicated **Record Book** view inside `Career` tracking **Single-Game, Single-Season, and Career** records set during your saves (`Passing Yds/TDs`, `Rushing Yds/TDs`, `Receiving Yds/TDs`, `Sacks`, `INTs`).
2. **[W028.2]** Auto-detect and update Single-Season and Career records directly from your unified `Roster` player stat lines — zero duplicate data entry!
3. **[W028.3]** Display each record holder's **Portrait Photo, Position, Season Year, and Team Crest** on crisp Apple Sports leaderboard rows.
4. **[W028.4]** Highlight newly broken records with a subtle gold **`NEW RECORD`** badge whenever a player surpasses the previous mark.
5. **[W028.5]** Support entering pre-existing real-life school or NFL franchise benchmarks so you can chase real history (`Joe Flacco / Rich Gannon Delaware marks` or `Philadelphia Eagles franchise records`).
6. **[W028.6]** Filter records cleanly between **Active Save Records** and **All-Time Across All Saves**.
7. **[W028.7]** Export the full Program Record Book cleanly as a formatted `.CSV` / Google Sheet tab.

### Wave 029 — Visual Trophy Gallery, Bowl Plaques, Rivalry Hardware & Retired Jerseys
1. **[W029.1]** Upgrade the `Career` Trophy Cabinet into a **Visual Trophy & Banner Gallery** supporting uploaded trophy photos/screenshots alongside clean vector championship banners.
2. **[W029.2]** Catalog **National Championships, Super Bowls, Conference/Division Titles, Bowl Wins, Rivalry Trophies, and Individual Player Awards** (`Heisman`, `MVP`, `OPOY`, `DPOY`, `Thorpe`, `Biletnikoff`, `National POTW`).
3. **[W029.3]** Allow tapping any trophy plaque to jump straight back to that championship season's **Final Record, Schedule Results, and Star Players**!
4. **[W029.4]** Build a **Retired Jerseys & Ring of Honor Wall** rendering mini jersey banners in your team's real primary/secondary colors.
5. **[W029.5]** Show a friendly heads-up if you assign a retired Ring-of-Honor jersey number to a new freshman or rookie.
6. **[W029.6]** Support attaching a **Championship Celebration Screenshot** to every title banner in your Trophy Gallery.
7. **[W029.7]** Keep every gallery view spacious, fast-scrolling, and crystal-clear in both Clean Light and Midnight Dark themes.

### Wave 030 — [MAJOR UPGRADE #06] CFB 27 Program Legacy Museum, All-Time Record Book, AD Goals & Coaching Tree Hub
1. **[W030.1]** Unify **Coach Career Bio & AD Goals**, **Visual Trophy Gallery**, **Retired Jerseys / Ring of Honor**, **Program Record Book**, and **Coaching Tree** into a cohesive Apple Sports-style **Legacy Museum**.
2. **[W030.2]** Compute a clean **Dynasty Era Snapshot** (`Years Coached`, `Overall Record`, `Bowl/Playoff Record`, `Top 5 Signees`, `Drafted Alumni Count`, `Titles Won`).
3. **[W030.3]** Render a clean **Win-Total Bar Timeline** across every season of your Dynasty (`Yr 1: 10W`, `Yr 2: 12W`, `Yr 3: 15W 🏆`) colored in each stop's authentic school palette.
4. **[W030.4]** Link every Player Award trophy directly to that athlete's full Career Profile & Portrait.
5. **[W030.5]** Support 1-tap **Legacy Museum Poster Export** creating a clean multi-card graphic summary of your entire coaching career.
6. **[W030.6]** Ensure 100% instant SQLite query speed (`< 10 ms`) even across 30-season dynasties using indexed Room summary views.
7. **[W030.7]** Sync all Legacy Museum tables seamlessly with your master Google Sheets & `.CSV` backup.

---

## Epoch 7: Conference Realignment, Award Races & 12-Team CFP Brackets (Waves 031–035)

### Wave 031 — Custom Conference Realignment Studio (CUSA → American / ACC Promotions & Pac-12 Rebuilds)
1. **[W031.1]** Build a clean **Conference Realignment Editor** letting you move any of the **138 FBS schools** across conferences (e.g., moving Delaware from `CUSA` into the `American`, `ACC`, or `Big Ten`, or rebuilding the `Pac-12`) per Dynasty save!
2. **[W031.2]** Support creating custom conference names, divisions (`East / West`, `North / South`, or `Divisionless`), and conference title game rules.
3. **[W031.3]** Automatically update conference opponent quick-chips on `Schedule` and `Standings` whenever you realign conferences in that Dynasty save.
4. **[W031.4]** Preserve default conference mappings untouched on your other saves so each Dynasty has its own independent conference landscape.
5. **[W031.5]** Display each conference's member schools as a clean visual grid of real team-colored `TeamCrestBadge` tiles.
6. **[W031.6]** Track conference prestige / strength shifts across multi-year promotion-relegation dynasties.
7. **[W031.7]** Include conference alignment metadata inside `.sidelinebackup` save exports.

### Wave 032 — Heisman, MVP & Weekly/National Award Watchlist Cards (With Candidate Portraits)
1. **[W032.1]** Add a clean **Awards Watch** card inside `Hub` / `Career` for tracking your players in **Conference/National Player of the Week**, **Heisman Trophy**, **NFL MVP**, **OROY/DROY**, and **Position Award** races.
2. **[W032.2]** Display your candidate's **Portrait Photo, Team Crest, Position, and Key Season Stat Line** alongside top national competitors.
3. **[W032.3]** Support logging weekly award race movement (`Unlisted → #5 → #1 Heisman Frontrunner`) with clean rank pills.
4. **[W032.4]** One-tap **`Crown Award Winner 🏆`** at season's end automatically adds the award badge to the player's Athlete Profile AND your Trophy Gallery!
5. **[W032.5]** Compare up to 3 award finalists side by side (`Your RB/QB vs Rival Candidate`) using clean Apple Sports comparison bars.
6. **[W032.6]** Allow attaching an in-game Heisman ceremony or NFL Honors screenshot directly to the won award card.
7. **[W032.7]** Log all weekly and season awards into the `Season_Ledger` and `Player_Game_Stats` workbooks.

### Wave 033 — Rivalry Series Tracker & All-Time Head-to-Head Ledger
1. **[W033.1]** Automatically group recurring opponents from your `Schedule` history into clean **Head-to-Head Rivalry Cards** (`vs Liberty: 2-0` or `Eagles vs Cowboys: 5-1`).
2. **[W033.2]** Display both schools' or NFL rivals' real team-colored crests face-to-face with **Series Record, Current Streak, Average Score, and Largest Margin of Victory**.
3. **[W033.3]** List every historical meeting with 1-tap access to each game's Box Score & Highlight Photos.
4. **[W033.4]** Pre-load famous CFB trophy names (`Paul Bunyan's Axe`, `Golden Hat`, `Floyd of Rosedale`, `Territorial Cup`) automatically when matching rival schools meet.
5. **[W033.5]** Surface a clean **`Rivalry Week`** banner on `Hub` whenever your upcoming opponent is a tracked conference or division rival.
6. **[W033.6]** Support custom user-defined rivalries (for regional rivals, Group-of-6 title foes, or online dynasty friends).
7. **[W033.7]** Export Head-to-Head Rivalry histories cleanly to `.CSV` / Google Sheets.

### Wave 034 — Season Resume, Quality Wins & Postseason Outlook Card
1. **[W034.1]** Add a clean **Postseason Resume Card** summarizing your `Record vs Top 25`, `Conference Record`, `Point Differential`, and `Strength of Schedule`.
2. **[W034.2]** Highlight your **Top 3 Signature Wins** of the season (`45-38 vs #19 Vanderbilt`) with opponent ranking badges and real opponent team crests.
3. **[W034.3]** Show clean **Playoff / Bowl Projection Pills** (`G5 CFP Auto-Bid Track`, `Projected First-Round Bye`, `At-Large CFP Bubble`, `NFC #1 Seed Track`) based on your current record and poll rank.
4. **[W034.4]** Keep resume metrics 100% derived from your already-logged `Schedule` games — zero extra data entry required!
5. **[W034.5]** Add clinch/elimination notes for tight late-season conference title and NFL division tiebreakers.
6. **[W034.6]** Render clean win-margin visual bars across your 12-to-17 game slate so dominant stretches jump off the page.
7. **[W034.7]** Include Signature Wins and final national rank on every archived season card in `Career`.

### Wave 035 — [MAJOR UPGRADE #07] Interactive 12-Team College Football Playoff & NFL 14-Team Playoff Bracket Hub
1. **[W035.1]** Build a gorgeous, touch-interactive **12-Team College Football Playoff Bracket** and **14-Team NFL Playoff Bracket** view inside `Schedule`!
2. **[W035.2]** Render every bracket slot with **real school/NFL `TeamCrestBadge` icons, `#1..#12` / `#1..#7` seeds, team colors, and final scores** in Clean Light and Midnight Dark modes.
3. **[W035.3]** Auto-advance winning teams to the Quarterfinals, Semifinals, and National Championship / Super Bowl as you enter playoff game scores!
4. **[W035.4]** Allow attaching **Playoff / Championship Game Highlight Photos** right inside the Championship matchup node.
5. **[W035.5]** Automatically crown the National Champion or Super Bowl Champion into your `Career` Trophy Gallery upon logging the title game result.
6. **[W035.6]** Support historic 4-Team CFP or custom 8/16-team playoff formats for custom dynasty house rules.
7. **[W035.7]** Export a crisp, full-bracket **Playoff Bracket Graphic PNG** to share your championship run with friends or league chats.

---

## Epoch 8: Madden 27 Clean Front Office, Contracts & Roster Building (Waves 036–040)

### Wave 036 — Sleeper-Style NFL Contract Pills, Expiring Deals & Cap Clarity
1. **[W036.1]** Display Madden 27 contract status as clean, unobtrusive **Sleeper-style subtitle pills** (`3 yrs • $18.5M/yr` or `Contract Year`) on unified `Roster` cards when contract info is present.
2. **[W036.2]** Add an **`Expiring / Free Agents`** filter pill on `Roster` surfacing players in the final year of their deal so you never lose a cornerstone starter by surprise.
3. **[W036.3]** Show clean **Cap Savings vs. Penalty** previews inside a player's optional Contract drawer in plain English (`Cut/Trade Saves +$11.2M` or `Restructure / Extend Lowering Cap Hit`).
4. **[W036.4]** Highlight aging veterans (`29+ yrs` at RB/WR/CB) cleanly with a subtle regression watch note inside their profile.
5. **[W036.5]** Keep salary cap tracking 100% optional — players added with just `Name, Pos, OVR, Stats` look completely complete with zero blank `$0.0M` clutter!
6. **[W036.6]** Add a clean **Top 5 Cap Hits** summary bar inside the optional `Cap` sheet for GMs managing tight Super Bowl windows.
7. **[W036.7]** Sync NFL contract years and cap figures cleanly into the `Recruiting_Cap_Sheet` spreadsheet tab.

### Wave 037 — NFL Free Agency Signings, Trades & Offseason Transaction Feed
1. **[W037.1]** Add a clean **Transactions Feed** for Madden 27 tracking key **Free Agent Signings, Extensions, Trades, and Releases** by season.
2. **[W037.2]** Render trade and signing cards with **`Former NFL Team Crest → Your NFL Team Crest`** badges in authentic NFL franchise colors (`BAL → PHI`).
3. **[W037.3]** Support 1-tap **`Sign Free Agent to Roster`** adding the player directly onto your active `Roster` & `Depth Chart` with their portrait photo and OVR.
4. **[W037.4]** Log multi-pick / player trades directly from the **2-Team Trade Machine** into your seasonal Transaction Feed with 1 tap (`Commit Trade to Franchise Log`).
5. **[W037.5]** Track **Offseason Roster Turnover** (`+5 Additions • -4 Departures • Cap Room Remaining`) on a clean offseason summary card.
6. **[W037.6]** Allow attaching an in-game blockbuster trade screenshot to any major transaction card.
7. **[W037.7]** Advance Madden Franchise seasons (`2027 → 2028`) cleanly, decrementing contract years left by `1` and bumping player ages automatically.

### Wave 038 — 53-Man Active Roster, Practice Squad & Injured Reserve Visual Slots
1. **[W038.1]** Add optional clean roster status tags (**`Active`**, **`Practice Squad`**, **`Injured Reserve`**, **`Trade Block`**) on Madden `Roster` player profiles.
2. **[W038.2]** Display a clean **`IR`** or **`PS`** pill beside the player's position badge without crowding the main `Roster` list.
3. **[W038.3]** Group Practice Squad developmental rookies neatly at the bottom of `Depth Chart` so stash targets are easy to track.
4. **[W038.4]** Filter `Roster` by **`Trade Block`** to review players you are shopping ahead of the Week 9 NFL trade deadline.
5. **[W038.5]** Support 1-tap promotion from `Practice Squad → Active Roster` when injuries strike mid-season.
6. **[W038.6]** Track rookie development jumps (`Normal → Star → Superstar`) earned via weekly focus training.
7. **[W038.7]** Include roster status tags cleanly in exported `.CSV` / Google Sheets roster snapshots.

### Wave 039 — Superstar & X-Factor Ability Badges on Athlete Profiles
1. **[W039.1]** Add a clean **Superstar & X-Factor Abilities Pill Row** on Athlete Profiles (`Gunslinger`, `Escape Artist`, `Route Tech`, `Edge Threat Elite`, or CFB 27 Platinum Physical/Mental abilities!).
2. **[W039.2]** Provide quick-tap ability chips organized by position (`QB`, `RB`, `WR/TE`, `OL`, `DL/EDGE`, `LB`, `DB`) so tagging abilities takes 2 taps with zero typing.
3. **[W039.3]** Render `X-Factor` / `Platinum` abilities with a sleek gold accent pill and `Superstar` abilities with a team-colored pill — zero gaudy arcade flames or clutter.
4. **[W039.4]** Filter or search `Roster` by ability name to see all your impact playmakers at a glance.
5. **[W039.5]** Highlight breakout trait upgrades (`Star → Superstar!`) on your seasonal timeline and player career arc.
6. **[W039.6]** Include top abilities on exported **Star Player Spotlight Graphic Cards**.
7. **[W039.7]** Keep abilities completely hidden on players who don't have them so standard cards remain ultra-clean.

### Wave 040 — [MAJOR UPGRADE #08] Madden 27 Clean Front Office Cap Timeline, Free Agency & Multi-Year Contract Hub
1. **[W040.1]** Deliver a unified **Madden Offseason & Front Office Wizard** guiding you through `Re-Signings → Free Agency → NFL Draft → 53-Man Season Kickoff`.
2. **[W040.2]** Add a clean **3-Year Cap Outlook Card** (`2027`, `2028`, `2029` projected cap room and core free agents due) presented as simple horizontal bars.
3. **[W040.3]** Connect the **2-Team Trade Machine** directly to your live `Roster` and **Draft Pick Inventory** so executing an accepted trade updates your roster and picks automatically!
4. **[W040.4]** Support **Franchise Tag & 5th-Year Option** 1-tap pills on expiring rookie/star profiles.
5. **[W040.5]** Generate a shareable **Offseason Grade & Depth Chart Graphic** showcasing your new free-agent additions, draft class, and projected starters.
6. **[W040.6]** Ensure all Front Office tools remain snappy, optional, and visually identical in polish to Apple Sports & Sleeper.
7. **[W040.7]** Verify full backup/restore and Google Sheets parity across all transaction and contract history records.

---

## Epoch 9: Madden 27 NFL Draft Big Board, Combine Cards & Draft Night (Waves 041–045)

### Wave 041 — Visual Prospect Scouting Cards with College Crests & Portraits
1. **[W041.1]** Upgrade Madden `Draft` prospect cards with optional **Prospect Portrait Photos** alongside their authentic **College `TeamCrestBadge`** (`Delaware`, `Penn State`, `Georgia`, `Ohio State`, etc.).
2. **[W041.2]** Add clean **Positional Filter Chips** and **Projected Round Pills** (`Rd 1`, `Rd 2–3`, `Day 3`, `UDFA Gem`) across the Draft Big Board.
3. **[W041.3]** Support 1-tap drag or up/down **Big Board Re-Ranking** so arranging your Top 32 draft targets feels effortless.
4. **[W041.4]** Add clean **Scouting Tier Tags** (`Blue-Chip`, `1st-Round Target`, `Sleeper`, `Do Not Draft`) with subtle semantic colors.
5. **[W041.5]** Keep adding a new prospect fast (4 core fields: `Name`, `Position`, `College`, `Proj Round`, with Combine/Notes optional).
6. **[W041.6]** Display your current **Top 3 Team Roster Needs** (`CB, OT, EDGE` derived from lowest starter OVR on `Depth Chart`) at the top of the `Draft` tab!
7. **[W041.7]** Sync your ranked Draft Big Board straight to the `Recruiting_Cap_Sheet` spreadsheet tab.

### Wave 042 — Clean Combine & Pro-Day Athletic Percentile Bars
1. **[W042.1]** Add optional **Combine Metrics** (`40-Yard Dash`, `Vertical`, `Broad Jump`, `Bench Reps`, `3-Cone`) inside a prospect's scouting detail sheet.
2. **[W042.2]** Render athletic scores as clean **Apple Sports Percentile Bars** (`4.34s 40 • 98th Percentile Speed`) rather than dense spreadsheets of raw numbers.
3. **[W042.3]** Compute a single clean **Athletic Composite Score (`0.00–10.00` RAS-style badge)** when 2+ combine drills are entered.
4. **[W042.4]** Flag elite athletic outliers (`6'5" 255 lb EDGE running 4.44s`) with a subtle **`Freak Athlete`** pill on their Draft card.
5. **[W042.5]** Support scanning the Madden Combine Scouting TV screen via `Scan TV` directly into prospect cards.
6. **[W042.6]** Compare up to 3 draft prospects at the same position side-by-side (`Combine + College + Grade`) before you're on the clock.
7. **[W042.7]** Keep prospects without combine numbers completely clean with zero empty metric bars.

### Wave 043 — Draft Class Storylines, Hidden Dev Clues & Medical Notes
1. **[W043.1]** Add quick-tap **Draft Storyline Chips** (`Heisman Finalist`, `Team Captain`, `Breakout Senior`, `Injury Red Flag`, `All-Star MVP`) matching Madden's in-season draft news clues.
2. **[W043.2]** Highlight prospects with strong **Hidden Development (`Star+ / Superstar`)** indicators based on tagged draft news storylines.
3. **[W043.3]** Allow attaching a screenshot of a prospect's Madden attribute grade card (`A Throw Power`, `A- Deep Accuracy`) right inside their scouting profile.
4. **[W043.4]** Add a clean 1-line **Scout's Verdict** note (`Day-1 slot corner with elite man press`).
5. **[W043.5]** Filter your Big Board by **`Hidden Dev Clues`** during late-round sleeper hunting.
6. **[W043.6]** Preserve a prospect's scouting notes on their permanent `Roster` Athlete Profile once you draft them!
7. **[W043.7]** Include storyline tags and scout grades in `.CSV` draft board exports.

### Wave 044 — Multi-Year Draft Pick Inventory (`Your Picks` & `Traded Picks`)
1. **[W044.1]** Add a clean **Draft Pick Inventory Strip** at the top of `Draft` showing every pick you own in the upcoming draft (`Rd 1 #24`, `Rd 1 #31 via KC`, `Rd 2 #56`, `Rd 3 #88`).
2. **[W044.2]** Render acquired picks with the **original NFL team's `TeamCrestBadge`** so traded picks look like a real NFL Draft broadcast!
3. **[W044.3]** Connect owned draft picks directly into the **2-Team Trade Machine** for 1-tap trade-up / trade-back package building.
4. **[W044.4]** Show which prospects on your Big Board realistically align with each of your owned pick slots (`Targets for Pick #24`, `Targets for Pick #56`).
5. **[W044.5]** Support multi-year future pick tracking (`Next Year's 1st from NYG`) for multi-season roster builds.
6. **[W044.6]** Keep pick management 100% optional — defaults cleanly to `Rounds 1–7` if you don't customize pick numbers.
7. **[W044.7]** Log traded draft picks automatically into your Franchise Transaction Feed.

### Wave 045 — [MAJOR UPGRADE #09] Madden 27 Draft Night Tracker, Prospect Portrait Cards & Rookie Class Gallery
1. **[W045.1]** Add a **`Draft Player!`** action on any prospect card that records their exact **Round & Pick #**, moves them onto your active **`Roster`** as a Rookie, and unlocks their revealed `OVR` & `Dev Trait`!
2. **[W045.2]** Build a clean **Draft Class Gallery** archiving every rookie class you've drafted by year (`2027 Draft Class`, `2028 Draft Class`) with portraits, college crests, and current OVR!
3. **[W045.3]** Auto-grade each historical draft class 2–3 seasons later based on how many Pro Bowlers, Superstars, and starters it produced (`2027 Draft Re-Grade: A+`).
4. **[W045.4]** Generate a crisp, shareable **NFL Draft Class Graphic Card** showing all 7+ picks with their portraits, college badges, and rounds styled in your NFL franchise colors.
5. **[W045.5]** Support logging CPU/rival 1st-round picks if you want to track where top college legends landed around the league.
6. **[W045.6]** Link drafted rookies seamlessly to their multi-season NFL Career Stat Table on `Roster`.
7. **[W045.7]** Sync complete Draft Class histories into your master Career & Google Sheets archives.

---

## Epoch 10: "Saturday-to-Sunday" CFB 27 ↔ Madden 27 Connected Universe (Waves 046–050)

### Wave 046 — Madden Companion App Clean Roster, Score & Stat Importer
1. **[W046.1]** Streamline `EA Sync` to ingest **Roster Ratings, Contracts, Weekly Game Scores, and Season Player Stats** from Madden 27 Companion JSON exports in one clean flow.
2. **[W046.2]** Show a clean **Import Preview Summary** (`53 Players Updated • Week 6 Score Added • 0 Duplicates`) before committing to Room.
3. **[W046.3]** Match imported Madden stats onto existing `Roster` player cards automatically so custom player portraits and notes are never overwritten!
4. **[W046.4]** Map all 32 NFL team IDs from Companion exports directly onto `TeamCatalog` real team crests and schedules.
5. **[W046.5]** Support importing local `.json` export files picked from Google Drive / Downloads via Android 18 `ACTION_OPEN_DOCUMENT` (with explicit read URI grants) — no cloud webhook server required!
6. **[W046.6]** Retain optional Firebase/HTTPS webhook pull for automated online CFM leagues.
7. **[W046.7]** Keep error messages plain-English and friendly with 1-tap retry.

### Wave 047 — 1-Tap Graduating CFB Seniors → Madden Draft Class Importer (With Photos & Stats!)
1. **[W047.1]** Upgrade **`Import CFB Alumni`** so graduating seniors and early-entry juniors from ANY of your CFB 27 Dynasties carry over their **Portrait Photo, School Crest, College Career Stats, and Awards** into Madden `Draft`!
2. **[W047.2]** Translate college star/OVR & awards (`93 OVR All-American at Delaware`) into realistic projected NFL Draft rounds and scouting grades automatically.
3. **[W047.3]** Display a **`College Legend`** badge on their Madden Draft card showing their college summary (`3,640 Yds • 38 TD at DEL`).
4. **[W047.4]** Let you pick which specific CFB 27 Dynasty save and graduating year (`2028 Class`) to import when you manage multiple college saves.
5. **[W047.5]** Prevent duplicate alumni imports via deterministic `linkedCfbRecruitId` / athlete lineage IDs.
6. **[W047.6]** Allow editing projected round and combine numbers right after import to match your custom in-game Madden draft class.
7. **[W047.7]** Preserve the college-to-pro link permanently when the prospect is drafted onto an NFL roster.

### Wave 048 — "Where Are They Now?" College Alumni in the NFL Tracker
1. **[W048.1]** Add a clean **`Pro Alumni`** view inside your CFB 27 `Career` tab showing every former college player from your school who made it to Madden NFL 27!
2. **[W048.2]** Render each alumnus with a dual **`College Crest → NFL Team Crest`** badge (`Delaware → Philadelphia Eagles`), portrait photo, Draft Round, and current NFL OVR!
3. **[W048.3]** Log alumni NFL milestones (`Pro Bowl`, `All-Pro`, `Super Bowl Champion`) even for former recruits drafted by CPU NFL teams (`Drafted Rd 1 #18 by Baltimore`).
4. **[W048.4]** Roll up your school's **NFL Draft Pipeline Count** (`14 Drafted Alumni • 4 First-Rounders`) right inside your CFB Legacy Museum!
5. **[W048.5]** Tap any Pro Alumnus card to view their **Combined College + NFL Career Stat Table** on a single unified profile!
6. **[W048.6]** Support attaching both a College Action Photo and an NFL Action Photo side-by-side on Saturday-to-Sunday legends.
7. **[W048.7]** Export your school's All-Time NFL Draft Picks ledger to `.CSV` / Google Sheets.

### Wave 049 — Unified Dual-Universe Coach Timeline (College HC → NFL HC)
1. **[W049.1]** Allow linking a CFB 27 Dynasty save and a Madden 27 Franchise save under **One Master Coach Identity** (e.g., building Delaware into a CFP champion, then coaching the Philadelphia Eagles!).
2. **[W049.2]** Render a single **Combined Coaching Career Timeline** across Saturdays and Sundays with every college and NFL stop's real team colors!
3. **[W049.3]** Highlight reunions when you draft or sign one of your **own former college recruits** onto your NFL Franchise roster (`Reunited With Former Blue Hens Coach!`)!
4. **[W049.4]** Aggregate combined **Career Wins, College National Titles + Super Bowls** into a clean dual-universe trophy shelf.
5. **[W049.5]** Keep college and NFL saves 100% independent by default unless you choose to link them under the same Coach Bio.
6. **[W049.6]** Switch between your linked College Dynasty and NFL Franchise in 1 tap from the top-left Save Switcher.
7. **[W049.7]** Generate a shareable **Saturday-to-Sunday Coach Career Graphic** showing both your college and pro championships.

### Wave 050 — [MAJOR UPGRADE #10] "Saturday-to-Sunday" College-to-NFL Alumni Universe & Connected Career Timeline
1. **[W050.1]** Deliver the complete **Connected Football Universe Graph** linking Recruit → College Starter → Award Winner → NFL Draft Prospect → NFL Franchise Star → Hall of Fame!
2. **[W050.2]** Build a visual **Saturday-to-Sunday Athlete Lineage Card** displaying College Crest + Photo + Stats alongside NFL Crest + Photo + Stats on one editorial spread.
3. **[W050.3]** Auto-surface **Draft Day Reunion Alerts** in Madden whenever one of your former college recruits is available near your draft pick.
4. **[W050.4]** Add a **`Hall of Fame`** induction toggle crowning retired legends who starred across your college and/or pro saves.
5. **[W050.5]** Provide a 1-tap **Universe Timeline Filter** inside `Career` (`Active Save Only` vs `All Connected Saves`).
6. **[W050.6]** Generate shareable **Saturday-to-Sunday Dual-Jersey Graphic Posters** for your greatest two-league legends.
7. **[W050.7]** Ensure all cross-save relational links survive JSON backups, restores, and future app updates cleanly.

---

## Epoch 11: Effortless `5×` TV Photo & Console Screenshot Auto-Fill (Waves 051–055)

### Wave 051 — Clean Consumer Redesign of the `Scan TV` & Screenshot Import Sheet
1. **[W051.1]** Redesign `TvOcrBottomSheet` in the crisp **Clean Light & Midnight Dark `SportsPalette`** — removing raw OCR confidence jargon, token counts, and dense technical toggles!
2. **[W051.2]** Present 4 crystal-clear scan targets: **`Final Score`**, **`Roster Ratings`**, **`Player Stats`**, and **`Recruits / Draft`**.
3. **[W051.3]** Make **Pick Console Screenshot / Photo** and **`5×` Snap TV Screen** two clean, equal side-by-side primary buttons at the top of the sheet.
4. **[W051.4]** Auto-match scanned team names on TV scoreboards directly against `TeamCatalog` (all 138 FBS + 4 FCS + 32 NFL) so both teams' real crests and colors appear immediately in the scan preview!
5. **[W051.5]** Provide a clean, readable **Review & Confirm Card** with simple tap-to-edit fields before saving to your Schedule or Roster.
6. **[W051.6]** Keep optional Gemini API key configuration tucked inside a subtle gear/advanced link so offline on-device scanning works out of the box with zero setup.
7. **[W051.7]** Guarantee immediate `Bitmap.recycle()` after every TV or screenshot parse to keep memory feather-light.

### Wave 052 — Instant Roster & Overall Rating Table Scanner
1. **[W052.1]** Upgrade the **`Roster Ratings`** scanner to extract `Player Name`, `Position`, `Class / Age`, `OVR`, and `Dev Trait` directly into unified `Roster` cards.
2. **[W052.2]** Deduplicate scanned players intelligently against your existing `Roster` (updating a returning player's `OVR` from `83 → 88` instead of creating a duplicate card!).
3. **[W052.3]** Support multi-photo batch scanning (`Snap Offense → Snap Defense → Save All 22 Starters`) in one smooth flow.
4. **[W052.4]** Show small cropped row previews beside any uncertain player name so fixing a typo takes 2 seconds.
5. **[W052.5]** Auto-normalize position aliases (`HB → RB`, `LEDG/REDG → EDGE`, `MIKE/WILL/SAM → LB`) to keep your Depth Chart tidy.
6. **[W052.6]** Preserve all existing player photos and career stats when updating ratings via TV scan.
7. **[W052.7]** Log updated roster ratings straight into your `Roster` and spreadsheet workbooks.

### Wave 053 — Season & Single-Game Player Stat Table Scanner
1. **[W053.1]** Upgrade the **`Player Stats`** scanner to read EA Passing, Rushing, Receiving, and Defensive stat tables from TV snaps or PS5/Xbox screenshots.
2. **[W053.2]** Auto-link scanned stats (`3,410 YDS, 33 TD, 5 INT`) straight onto matching players on your unified `Roster` cards!
3. **[W053.3]** Support choosing whether a stat scan represents **`Full Season Totals`** (replaces current season total) or **`Single Game Box Score`** (adds onto season totals & attaches to Week X game recap!).
4. **[W053.4]** Preview matched players with their `PlayerAvatarCircle` and OVR badge before confirming the stat update.
5. **[W053.5]** Create a new `Roster` player card automatically if a scanned breakout stat leader isn't on your roster yet.
6. **[W053.6]** Support batch scanning Passing + Rushing + Receiving + Defense tabs in a single post-season session.
7. **[W053.7]** Sync scanned stat tables directly into `Player_Game_Stats` for 1-tap Google Sheets export.

### Wave 054 — Auto-Cropped Player Portrait Extractor from TV & Console Screenshots
1. **[W054.1]** Add a **1-Tap Portrait Cropper** inside Athlete Profiles and `Scan TV` that detects and crops a player's face/headshot directly from an EA Player Card screenshot!
2. **[W054.2]** Apply clean circular/rounded framing and automatic brightness/contrast balancing so TV-captured player portraits look crisp and natural.
3. **[W054.3]** Support cropping **Stadium & Game Highlight Banners** to clean `16:9` aspect ratios with 1-finger pan/zoom framing.
4. **[W054.4]** Allow re-cropping or replacing any player portrait, team crest, or game highlight photo in 2 taps.
5. **[W054.5]** Store cropped portraits as lightweight `256×256` WebP files (`~18 KB` each) under internal `filesDir/media/`.
6. **[W054.6]** Never retain the uncropped 12 MP / 48 MP source photo in app cache after saving the portrait.
7. **[W054.7]** Include all cropped portraits automatically in Athlete Profiles, Leaderboards, and Shareable Graphic Cards.

### Wave 055 — [MAJOR UPGRADE #11] Smart Screenshot & `5×` TV Auto-Sync Studio (Scores, Stats & Auto-Cropped Portraits)
1. **[W055.1]** Deliver **Auto-Detect Screenshot Mode**: pick 1 to 10 console/TV photos from Android 18 Photo Picker and Sideline IQ automatically classifies each photo (`Final Scoreboard`, `Passing Stats`, `Roster`, `Recruiting`, or `Highlight Photo`)!
2. **[W055.2]** Stage all detected updates in one clean **Post-Game / End-of-Season Inbox Sheet** (`Week 7 W 31-24 + 4 Player Stat Updates + 2 Highlight Photos — Tap to Apply All`)!
3. **[W055.3]** Auto-crop player portraits when scanning individual EA Player Profile screens!
4. **[W055.4]** Run 100% offline via on-device ML Kit + Tensor G5 heuristics by default, with optional `gemini-helium` cloud precision boost when configured.
5. **[W055.5]** Provide 1-tap **Undo Last Scan Batch** so importing multiple screenshots is completely stress-free.
6. **[W055.6]** Attach non-table action screenshots automatically as **Game Highlight Photos** on your latest game recap!
7. **[W055.7]** Benchmark 5-photo batch import under `< 2.5s` on Pixel 10 Pro XL with flat background memory usage.

---

## Epoch 12: Clean Visual Playbook Studio & Optional Sideline Coach Polish (Waves 056–060)

### Wave 056 — Clean Visual Playbook Cards with Route Diagrams & Screenshot Attachments
1. **[W056.1]** Upgrade `Schedule → Playbook` cards with clean, minimalist **Route & Concept Mini-Diagrams** styled in your team's colors on crisp light/dark cards.
2. **[W056.2]** Allow attaching an **In-Game Play-Art Screenshot** to any saved money play so you can see the exact EA formation and route art at a glance!
3. **[W056.3]** Group playbook cards cleanly by **Formation** (`Delaware Spread Gun Trips TE`, `Gun Bunch Offset`, `3-3-5 Tite Penny/Mint`) with collapsible headers.
4. **[W056.4]** Add clean situation tags (`3rd & Short`, `Red Zone`, `2-Pt Money`, `Cover 3 Beater`, `Man Blitz Beater`) as simple filter pills.
5. **[W056.5]** Keep adding a play super fast (`Formation`, `Play Name`, `Beats Coverage`, optional screenshot or hot-route note).
6. **[W056.6]** Highlight your `★` Starred Money Plays at the top of the Playbook list.
7. **[W056.7]** Support sharing a custom playbook pack (`.json`) cleanly between saves.

### Wave 057 — Minimalist Apple Sports Live Scoreboard & 4th-Down Assistant
1. **[W057.1]** Refine the optional **Pull-Up Sideline Coach Sheet** (`🏈` top-bar icon) to match Apple Sports' live game tracker aesthetic.
2. **[W057.2]** Show both teams' **real `TeamCrestBadge` icons and team-colored score boxes** on the live scoreboard.
3. **[W057.3]** Present the **4th-Down / 2-Point / Clock Recommendation** as one ultra-clean, plain-English card (`Go For It • +6.4% Win Edge`) without dense walls of sub-metrics.
4. **[W057.4]** Put secondary details (`Kicker Range`, `Wind`, `Timeout Math`) behind a clean expandable `'Details'` row so the live sheet never feels crowded.
5. **[W057.5]** Surface your **Top 2 Starred Playbook Beaters** for the selected coverage right below the field diagram.
6. **[W057.6]** Support 1-tap **`Finish & Save Final Score`** archiving the live score straight to your `Schedule` and advancing the week.
7. **[W057.7]** Keep the Live Coach completely optional — coaches who just log final scores never have to open it.

### Wave 058 — Optional 1-Tap Voice Score, Stat & Player Quick-Entry
1. **[W058.1]** Add a subtle **Microphone Quick-Entry Icon** inside the `Log Game Score` and `Add Player / Stats` sheets for hands-free couch entry!
2. **[W058.2]** Speak natural phrases like *"Beat Missouri State 68 to 35, Jo Silver 18 carries 194 yards 3 touchdowns"* to pre-fill the clean score and stat fields automatically!
3. **[W058.3]** Use on-device Android speech recognition by default (zero setup, zero API key required), with optional Gemini voice parsing when connected.
4. **[W058.4]** Always display the pre-filled fields in the clean confirmation modal before saving so you stay in 100% control.
5. **[W058.5]** Auto-stop the microphone the instant dictation finishes — zero background mic usage.
6. **[W058.6]** Match spoken school and NFL team names fuzzily against `TeamCatalog` (`"Hens" → Delaware`, `"Philly / Birds" → Philadelphia Eagles`).
7. **[W058.7]** Make logging a full 12-game season backlog take less than 60 seconds by voice or touch.

### Wave 059 — Clean Post-Game Takeaways & Season Trend Insights
1. **[W059.1]** Generate clean, 1-line **Season Trend Pills** on `Hub` and `Schedule` from your logged scores (`6-Game Win Streak`, `Averaging 59.7 PPG`, `+38.2 Avg Margin`).
2. **[W059.2]** Highlight **Clutch Record in One-Score Games** (`1-0 in games decided by <= 8 pts`) cleanly on your Season Summary card.
3. **[W059.3]** Surface **Home vs. Away Scoring Splits** (`61.0 PPG Home • 58.3 PPG Road`) inside `Schedule`.
4. **[W059.4]** Show **Scoring Offense & Scoring Defense Trend Arrows** comparing the last 3 weeks against your season average.
5. **[W059.5]** Keep all insights concise, editorial, and free of raw statistical formulas or clutter.
6. **[W059.6]** Auto-populate a 1-line takeaway suggestion when logging a blowout win, shutout, or comeback victory.
7. **[W059.7]** Include season trend metrics in exported Season Summary Graphic Cards.

### Wave 060 — [MAJOR UPGRADE #12] Clean Visual Playbook Diagram Studio & Optional Voice/Touch Sideline Coach
1. **[W060.1]** Add a simple, finger-friendly **Custom Route Sketcher** inside `Playbook` letting you tap a receiver and pick their route (`Streak`, `Post`, `Corner`, `Cross`, `Drag`, `Wheel`) to generate a clean vector play card!
2. **[W060.2]** Pair sketched or screenshot-backed playbook cards seamlessly with the optional pull-up **Sideline Coach**.
3. **[W060.3]** Unify **Voice Quick-Entry**, **1-Tap Score Logging**, and **Live Coach** so whether you log games in 3 seconds post-game or track drives live, the UI stays effortless.
4. **[W060.4]** Add a **2-Point Conversion Money Play Drawer** surfacing your 3 favorite goal-line plays whenever a `2OT` or late-game 2-point try comes up.
5. **[W060.5]** Render all field and route diagrams with clean, modern Apple Sports vector styling adapting to Clean Light and Midnight Dark themes.
6. **[W060.6]** Zero bitmap leaks and 120Hz touch responsiveness across all diagram interactions.
7. **[W060.7]** Include custom playbook packs inside full JSON save backups.

---

## Epoch 13: Android 18 Home-Screen Widgets & Pixel Watch 4 Glance Ecosystem (Waves 061–065)

### Wave 061 — Pixel Home-Screen Team Hub Widget (Real Team Colors & Record)
1. **[W061.1]** Build a Jetpack Glance **Home-Screen Team Hub Widget** styled in your active school or NFL franchise's real primary colors!
2. **[W061.2]** Display your **Team Crest, School/Franchise Name, Season Year, Record (`6-0`), and Next Week's Matchup** right on your Pixel 10 Pro XL home screen.
3. **[W061.3]** Support both **Clean Light** and **Midnight Dark** widget themes matching your app preference or Android system day/night schedule.
4. **[W061.4]** Include a 1-tap **`+ Log Score`** pill right on the widget jumping straight into Sideline IQ's Quick Score modal!
5. **[W061.5]** Auto-refresh widget state immediately whenever you log a game, switch active dynasties, or advance seasons.
6. **[W061.6]** Support resizable `2×2` compact crest/record badge and `4×2` full matchup banner layouts.
7. **[W061.7]** Consume zero background battery using reactive Room/DataStore Glance triggers (zero polling services).

### Wave 062 — Home-Screen Star Player & Trophy Showcase Photo Widget
1. **[W062.1]** Add a second Jetpack Glance **Player Spotlight & Photo Widget** showcasing your top Heisman/MVP leader or latest **Game Highlight Photo** on your home screen!
2. **[W062.2]** Display the player's **Portrait/Action Photo, Name, Position, OVR Badge, and Season Stat Line** in a clean rounded Apple Sports widget frame.
3. **[W062.3]** Allow pinning a specific favorite Dynasty save or star player to the widget even when you switch saves inside the app.
4. **[W062.4]** Support cycling automatically through your **Trophy Gallery / Championship Banners** in a clean `4×2` photo frame mode.
5. **[W062.5]** Downsample widget bitmaps safely within Android `RemoteViews` binder memory limits.
6. **[W062.6]** Tap the widget to open that exact Athlete Profile or Championship Season inside Sideline IQ.
7. **[W062.7]** Maintain crisp rounded corners matching Android 18 Pixel Launcher widget radius tokens.

### Wave 063 — Android Long-Press App Shortcuts & Quick-Action Tiles
1. **[W063.1]** Register Android **Dynamic Launcher Shortcuts** when long-pressing the Sideline IQ app icon: **`Log Game Score`**, **`Add Player`**, **`Scan TV / Screenshot`**, and **`Switch Save`**.
2. **[W063.2]** Pin your **2 Most Recent Dynasty/Franchise Saves** (`Delaware Yr 1`, `Eagles 2027`) as direct 1-tap launcher shortcuts with team-colored crest icons!
3. **[W063.3]** Add an optional Android Quick Settings tile for launching `Scan TV / Screenshot` straight over your console session.
4. **[W063.4]** Deep-link every shortcut cleanly into `MainActivity` opening the target modal immediately on launch.
5. **[W063.5]** Update dynamic shortcut icons and team labels automatically whenever you create or switch saves.
6. **[W063.6]** Keep cold-launch shortcut open time under `300 ms` on Pixel 10 Pro XL.
7. **[W063.7]** Zero extra permissions required across all launcher shortcut integrations.

### Wave 064 — Second-Screen Cast & Draft-Night Living Room Showcase Mode
1. **[W064.1]** Add a clean **Living Room Showcase View** optimized for casting or mirroring onto a tablet/monitor during **Online League Draft Nights** or **Recruiting Signing Days**.
2. **[W064.2]** Display a clean broadcast ticker of your **Season Schedule, Team Leaders with Portraits, and Draft/Recruiting Class** without edit buttons or form chrome.
3. **[W064.3]** Auto-adapt typography and photo card grids cleanly to `16:9` widescreen external displays.
4. **[W064.4]** Support live updates as you log draft picks or game scores on your phone.
5. **[W064.5]** Respect Clean Light and Midnight Dark palettes + real team colors on external displays.
6. **[W064.6]** Keep Showcase Mode tucked neatly inside the `Career` / `Draft` share menu so phone screens stay uncluttered.
7. **[W064.7]** Release external presentation surfaces cleanly the instant casting disconnects.

### Wave 065 — [MAJOR UPGRADE #13] Android 18 Glance Widgets & Pixel Watch 4 Companion Glance Suite
1. **[W065.1]** Ship the complete **Pixel Home-Screen Widget Pack** (`Team Hub Widget`, `Schedule & Next Game Widget`, `Star Player & Trophy Photo Widget`) + optional **Pixel Watch 4 Wear OS Wrist Glance Tile**.
2. **[W065.2]** Allow logging a quick `+7 TD / +3 FG` live score, checking `2-Minute Kneel-Out` math, or viewing your active save's record & next opponent from a paired **Pixel Watch 4**.
3. **[W065.3]** Ensure all widgets adapt dynamically to all **138 FBS (+4 FCS) and 32 NFL team color palettes**.
4. **[W065.4]** Provide an in-app **Widget Preview & Pin Sheet** inside `Settings` using `AppWidgetManager.requestPinAppWidget` for 1-tap home-screen placement!
5. **[W065.5]** Guarantee zero background battery drain and zero `RemoteViews` bitmap crashes via strict thumbnail sizing.
6. **[W065.6]** Sync widget state seamlessly across app updates (`Wave → Wave` OTA installs).
7. **[W065.7]** Test widget rendering across both Clean Light and Midnight Dark Pixel Launcher themes.

---

## Epoch 14: Online Dynasty & 32-User Madden League Hub (Waves 066–070)

### Wave 066 — Online League Member Directory (User vs. CPU Opponents)
1. **[W066.1]** Allow tagging any Dynasty or Franchise save as an **`Online League`** and marking which teams are controlled by real friends/family (`@Danny — Clemson`, `@Chase — Penn State`).
2. **[W066.2]** Display a clean **`USER`** pill + friend's handle right beside their school/NFL crest whenever they appear on your `Schedule` or `Standings`!
3. **[W066.3]** Track your **All-Time Record vs. Human Users** separately from CPU games (`vs Users: 8-2 • vs CPU: 24-1`).
4. **[W066.4]** Store optional Discord/PSN/Xbox handles cleanly on league member cards.
5. **[W066.5]** Keep solo offline dynasties 100% free of multiplayer UI unless a save is marked `Online League`.
6. **[W066.6]** Highlight upcoming **User-vs-User Game of the Week** matchups on `Hub`.
7. **[W066.7]** Export Online League member standings cleanly to `.CSV` / Google Sheets.

### Wave 067 — Online Recruiting & Transfer Battles vs. League Friends
1. **[W067.1]** Allow tagging rival human users on contested 5-star recruits or Transfer Portal targets (`Head-to-Head vs @Danny`).
2. **[W067.2]** Track your **Recruiting Battle Win-Loss Record** against each friend in your Online Dynasty (`Won 4 / Lost 1`)!
3. **[W067.3]** Celebrate head-to-head recruiting flips with a clean shareable **Commitment Flip Graphic Card**.
4. **[W067.4]** Show which positions rival user teams are targeting most heavily when logged.
5. **[W067.5]** Keep user-battle tagging a simple optional 1-tap chip inside `Add/Edit Recruit`.
6. **[W067.6]** Archive famous recruiting battle wins into each athlete's permanent Profile story notes.
7. **[W067.7]** Sync user recruiting battle tallies into your Online Dynasty summary sheet.

### Wave 068 — Clean League Trade Block & Trade Proposal Share Cards
1. **[W068.1]** Build a clean **Trade Proposal Card Generator** inside the Madden **2-Team Trade Machine** showing both NFL teams' real crests, player portraits/OVRs, draft picks, and cap impact!
2. **[W068.2]** Share a crisp PNG **Trade Offer Card** straight to Discord, RCS/SMS, or WhatsApp in 1 tap when negotiating with another user GM!
3. **[W068.3]** Track pending or completed league trades in a clean **League Trade Log**.
4. **[W068.4]** Add optional **League Trade Poll / Approval Notes** (`Approved 8-1`) for commissioner-run 32-user leagues.
5. **[W068.5]** Flag cap-illegal trades early when salary cap tracking is enabled.
6. **[W068.6]** One-tap **`Execute Accepted Trade`** moves traded players and picks cleanly onto your `Roster` and `Draft` boards.
7. **[W068.7]** Keep the Trade Machine fast, visual, and fun for both solo and online franchises.

### Wave 069 — League Advance Checklist & Weekly Commissioner Notes
1. **[W069.1]** Add a lightweight, clean **Week Advance Checklist** for Online Leagues (`Game Played ✓`, `Recruiting Hours & Visits Set ✓`, `Upgrade Points Spent ✓`).
2. **[W069.2]** Support optional **League Rules & House Rules Card** (`4th-Down Rules`, `Play-Call Cooldown`, `Advance Schedule`) pinned inside `Hub` for online saves.
3. **[W069.3]** Generate a clean text + graphic **Weekly League Recap Post** summarizing user game scores, upsets, and next week's marquee matchups for Discord!
4. **[W069.4]** Track league **Force-Win / Sim / Fair-Sim** annotations on schedule games so records stay accurate.
5. **[W069.5]** Hide commissioner/checklist cards completely on standard solo offline saves.
6. **[W069.6]** Support copying formatted Discord Markdown recaps to clipboard in 1 tap.
7. **[W069.7]** Archive league rules and weekly recaps per season.

### Wave 070 — [MAJOR UPGRADE #14] 32-User Online Dynasty & Madden League Hub with Discord / Chat Recap Cards
1. **[W070.1]** Unify **User-vs-User Schedule Badges**, **Recruiting Battles**, **Visual Trade Offer Cards**, and **1-Tap Discord Webhook / Chat Publishers** into a polished **Online League Suite**.
2. **[W070.2]** Allow pasting an optional **Discord Channel Webhook URL** so tapping **`Post Recap to Discord`** publishes your clean Final Score Graphic, Commitment Edit, or Trade Card directly to your league server!
3. **[W070.3]** Build a **Commissioner Multi-Team Scoreboard** for quickly logging all user-vs-user scores of the week.
4. **[W070.4]** Render clean **League Power Rankings Graphic Cards** featuring top user teams' real crests, records, and movement arrows.
5. **[W070.5]** Keep every online feature 100% opt-in so solo Dynasty/Franchise players continue enjoying a pure, uncluttered personal tracker.
6. **[W070.6]** Store Discord webhook URLs securely via **Jetpack DataStore + Google Tink (`AndroidKeysetManager` AES-256-GCM)** hardware-backed encryption.
7. **[W070.7]** Sync full Online League standings and user H2H records with Google Sheets.

---

## Epoch 15: Head-to-Head Rivalries, Photo Matchup Spotlights & Opponent Notes (Waves 071–075)

### Wave 071 — Clean Opponent Scouting Notebook (With Attached Scheme Screenshots)
1. **[W071.1]** Allow tapping any opponent on your `Schedule` to open a clean **Opponent Dossier Card** (`Historical H2H Record`, `Offensive/Defensive Notes`, `Star Players to Watch`).
2. **[W071.2]** Support attaching **1–3 Screenshots/Photos** to an opponent dossier (e.g., an opponent's favorite formation or star X-Factor defender).
3. **[W071.3]** Auto-surface saved opponent notes cleanly on `Hub` whenever that team is your upcoming weekly matchup!
4. **[W071.4]** Carry opponent dossiers forward season to season so conference/division rivals and online friends never require re-scouting from scratch.
5. **[W071.5]** Display the opponent's authentic `TeamCrestBadge` and real team colors at the top of their dossier.
6. **[W071.6]** Keep opponent notes concise and clean — zero mandatory forms or complex tendency grids.
7. **[W071.7]** Include opponent scouting notes in full JSON database backups.

### Wave 072 — Head-to-Head Rivalry Trophy Case & Streak Timeline
1. **[W072.1]** Enhance Rivalry Cards with **Visual Rivalry Streak Bars** showing who held bragging rights across every year of your dynasty (`2027 DEL • 2028 DEL` or `2027 PHI • 2028 DAL • 2029 PHI`).
2. **[W072.2]** Track **Home vs. Road Rivalry Splits** (`3-0 Home • 2-1 Away`).
3. **[W072.3]** Highlight **Biggest Rivalry Blowout**, **Closest Instant Classic**, and **All-Time Rivalry Top Performers** from your logged box scores!
4. **[W072.4]** Allow attaching a **Rivalry Trophy Photo** to the rivalry header.
5. **[W072.5]** Surface a subtle trophy icon beside rivalry games across all `Schedule` and `Career` season views.
6. **[W072.6]** Support NFL twice-a-year division rivalry tracking (`Season Sweep 2-0!` badge).
7. **[W072.7]** Generate a shareable **Rivalry Tale-of-the-Tape Graphic** before kickoff.

### Wave 073 — Photo-to-Photo Star Matchup Spotlight (`Your Star vs Opponent Star`)
1. **[W073.1]** Add a clean **Key Matchup Spotlight Card** for marquee games pairing **Your Star Player's Portrait & Stats** face-to-face against **Opponent's Star Player**!
2. **[W073.2]** Style the left half of the split card in **your team's primary color** and the right half in **your opponent's primary color** — pure ESPN College GameDay / Sunday Night Football broadcast polish!
3. **[W073.3]** Pull your player's portrait, OVR, and season stats automatically from your unified `Roster` in 1 tap.
4. **[W073.4]** Allow saving the matchup outcome afterward (`8 REC, 154 YDS, 2 TD — Won Matchup`) onto the game's permanent recap.
5. **[W073.5]** Export the **Head-to-Head Player Spotlight Card** as a crisp PNG for league chats.
6. **[W073.6]** Keep Key Matchup creation 100% optional for big rivalry, visit, playoff, and user-vs-user weeks.
7. **[W073.7]** Render cleanly in both Clean Light and Midnight Dark themes.

### Wave 074 — Big-Game Prep & Championship Week Storyline Cards
1. **[W074.1]** Automatically elevate **Conference Championship, CFP Playoff, Bowl, and NFL Playoff** weeks on `Hub` with a clean championship-week header badge!
2. **[W074.2]** Show **Both Teams' Season Records, Scoring Averages, and Current Win Streaks** side by side on big-game matchup cards.
3. **[W074.3]** Allow jotting down **3 Simple Game Keys** (`1. Contain QB scramble`, `2. Split RB committee carries early`, `3. Protect football in red zone`) right on the matchup card.
4. **[W074.4]** Carry completed championship week cards with attached highlight photos directly into your `Career` Trophy Gallery.
5. **[W074.5]** Zero arcade clutter — clean editorial typography, real team crests, and balanced whitespace.
6. **[W074.6]** Link your custom `Playbook` money plays in 1 tap if you want to review beaters before kickoff.
7. **[W074.7]** Archive big-game storyline cards permanently by season.

### Wave 075 — [MAJOR UPGRADE #15] Head-to-Head Rivalry Preview, Photo Matchup Spotlights & Opponent Scouting Dossiers
1. **[W075.1]** Combine **Opponent Dossiers**, **Rivalry Trophy Timelines**, **Photo-to-Photo Star Matchup Cards**, and **Championship Week Previews** into a unified **Apple Sports Matchup Preview Page**!
2. **[W075.2]** Tap any upcoming or past game on `Schedule` to view its full **Pre-Game Preview** (before playing) and **Box Score + Photo Recap** (after logging the score) in one seamless view!
3. **[W075.3]** Auto-populate historical H2H stats, streaks, and previous meeting photos whenever two teams have met before in your save.
4. **[W075.4]** Generate a 1-tap **Gameday Preview Poster** (`Delaware @ #1 Notre Dame • Kickoff Tale of the Tape`) styled in both schools' real colors.
5. **[W075.5]** Ensure zero extra clicks are ever required if you just want to tap `Log Game Score` and keep moving fast!
6. **[W075.6]** Verify smooth 120Hz scrolling across photo-heavy rivalry timelines.
7. **[W075.7]** Sync all H2H rivalry records into your master Google Sheets / `.CSV` workbooks.

---

## Epoch 16: Clean Roster Health, Mass Backup Subs & 4-Game Redshirt Management (Waves 076–080)

### Wave 076 — Clean Player Health, Injury & Wear-and-Tear Status Pills
1. **[W076.1]** Add optional, unobtrusive **Health Status Pills** on Athlete Profiles (`Healthy`, `Questionable`, `Out 3 Weeks`, or CFB 27 `Wear & Tear Watch`) — hidden completely when everyone is `Healthy`!
2. **[W076.2]** Show a subtle red/amber medical cross badge on `Roster` and `Depth Chart` ONLY for currently injured or resting players.
3. **[W076.3]** Log multi-week injuries (`Broken Collarbone • Ret. Week 11`) with automatic weekly countdown as you log games on `Schedule`!
4. **[W076.4]** Notify cleanly on `Hub` when a star player returns from injury (`QB1 Cleared to Return Week 11!`).
5. **[W076.5]** Keep health tracking 100% optional with a 1-tap status chip inside the Player Profile sheet.
6. **[W076.6]** Record games missed cleanly on the player's season stat line (`GP: 9`).
7. **[W076.7]** Maintain high-contrast color-blind-safe icons (`+` badge + text label) in both Light and Dark themes.

### Wave 077 — Depth Chart Rotation, Blowout Mass-Sub Guard & Freshman 4-Game Redshirt Shield
1. **[W077.1]** Add a clean **Games Played (`0/4 RS` .. `2/4 RS` .. `4/4 RS MAX`) Pill** on `Depth Chart` and `Roster` for redshirt-targeted players in CFB 27 so you can rotate young talent for up to 4 games without burning eligibility!
2. **[W077.2]** Support tagging **RB Committee Splits**, **DL Wave Subs**, and a **4th-Quarter Blowout `Mass Backup Sub` Safe List** (highlighting which backups are safe to play vs. parked at `3/4` or `4/4` redshirt games before you sub starters out!).
3. **[W077.3]** Highlight positions with thin depth (`Only 1 healthy TE on Roster`) with a gentle recruiting/portal need note rather than loud red alarms.
4. **[W077.4]** Allow 1-tap **Swap Starter / Backup** directly inside `Depth Chart` position groups.
5. **[W077.5]** Auto-reflect Depth Chart #1 starters on `Hub` and Pre-Game Matchup Spotlight cards.
6. **[W077.6]** Support specialized Depth Chart slots (`Slot WR / SLWR`, `Sub LB / SUBLB`, `Rush EDGE / RLE`, `3rd Down RB / 3DRB`, `Gadget / Slot CB`) as an optional toggle.
7. **[W077.7]** Export your full Depth Chart & Redshirt Tracker (`18 Redshirts Parked`) cleanly to `.CSV` / Google Sheets.

### Wave 078 — Next-Man-Up Injury Replacement & Breakout Backup Tracker
1. **[W078.1]** When marking a starter `Out`, automatically preview the **#2 Backup on `Depth Chart`** (`Next Man Up: RS FR • 79 OVR`) right inside the confirmation card!
2. **[W078.2]** Track backup performance during relief starts or 4th-quarter blowout reps to inform offseason position battles.
3. **[W078.3]** Allow tagging mid-season **Breakout Dev Upgrades** (`Normal → Star`, `Star → Superstar`) directly from a player's profile with 1 tap.
4. **[W078.4]** Surface a clean **Position Battle Compare** shortcut (`Compare Starter vs Backup`) whenever a backup closes within `2 OVR` of a starter.
5. **[W078.5]** Log major season-altering injuries cleanly on your Season History storyline notes if desired.
6. **[W078.6]** Auto-clear temporary injury tags upon advancing to a new offseason.
7. **[W078.7]** Keep every interaction fast, visual, and completely free of medical/biomechanical clutter.

### Wave 079 — Senior Day / Graduating Class & Roster Retention Forecast
1. **[W079.1]** Add a clean **`Departing Seniors & Draft Risks`** filter on CFB 27 `Roster` showing who leaves after this season (`SR`, `RS SR`, and `90+ OVR JR/RS SO` pro prospects)!
2. **[W079.2]** Show a clean **Next Year Projected Depth View** (`Who's Back Next Season`) so you know exactly which positions to target in `Recruiting` and the `Transfer Portal`!
3. **[W079.3]** Connect positional graduation holes directly to your `Recruiting` board needs header (`Need 2 OT, 1 CB for Next Season`).
4. **[W079.4]** Celebrate departing 4-year starters on a clean **Senior Class Tribute Card** displaying their portraits, career stats, and championships won!
5. **[W079.5]** In Madden 27, mirror this exact view as **`Next Year Projected Roster & Free Agents`**.
6. **[W079.6]** Zero manual recalculation — 100% derived from your existing unified `Roster` class years, ages, and OVRs.
7. **[W079.7]** Export multi-year roster projection grids to Google Sheets / `.CSV`.

### Wave 080 — [MAJOR UPGRADE #16] Clean Roster Health, CFB 27 Wear & Tear, Mass Backup Subs & 4-Game Redshirt Suite
1. **[W080.1]** Unify **Injury Countdown Pills**, **4-Game Redshirt & Mass-Sub Protection**, **Specialist Depth Slots (`SLWR / SUBLB / 3DRB`)**, and **Next-Year Roster Projections** into your clean `Roster` & `Depth Chart` workflow.
2. **[W080.2]** Add a 1-tap **Pre-Offseason Roster Audit Card** summarizing `Returning Starters`, `Redshirts Preserved`, `Graduating Legends`, and `Top Position Needs`.
3. **[W080.3]** Ensure healthy players show **zero** extra badges so standard Roster cards remain just as sleek and minimal as Sleeper and Apple Sports.
4. **[W080.4]** Support scanning the in-game CFB 27 / Madden 27 Injury Report or Redshirt screen via `Scan TV`.
5. **[W080.5]** Generate a shareable **Preseason Depth Chart Graphic** showing your 11 Offensive and 11 Defensive starters with portraits and OVR pills in your team's colors!
6. **[W080.6]** Maintain instant `< 5 ms` filter switching across 85-man college and 53-man NFL rosters.
7. **[W080.7]** Verify 100% backup/restore compatibility across all health, redshirt, and specialist slot fields.

---

## Epoch 17: Cover-Art Gaming Library Shelf, Screenshot Journal & Google Sheets Studio (Waves 081–085)

### Wave 081 — Apple TV / PlayStation-Style Cover-Art Gaming Shelf (`Career → My Games`)
1. **[W081.1]** Add a toggle in `Career → My Games` between **Clean Detail List** and a gorgeous **2- or 3-Column Cover-Art Poster Grid** for your entire gaming library!
2. **[W081.2]** Support crisp `2:3` vertical box-art covers AND `16:9` widescreen hero banners picked from your photo library for every game on your PS5 shelf (`CFB 27`, `Madden 27`, `MLB The Show 26`, `Spider-Man 1 / MM / 2`, `Hogwarts Legacy`, `Star Wars Jedi: Fallen Order & Survivor`, `Jurassic World Evolution 1–3`, `Watch Dogs 2 & Legion`, `NBA 2K`, `EA NHL`, etc.).
3. **[W081.3]** Add clean status shelves: **`Currently Playing`**, **`Active Dynasties`**, **`Online Leagues`**, **`Backlog`**, **`Completed / Platinum`**, and **`Hall of Fame Favorites`**.
4. **[W081.4]** Support logging **Platform Pills** (`PS5`, `Xbox`, `PC`, `Mobile`), **Hours Played**, **Platinum Trophy Toggle**, and a clean **`1–10` Personal Rating Badge** on any game!
5. **[W081.5]** Tap any CFB 27 or Madden 27 save cover on the shelf to switch your entire Sideline IQ active team hub to that save immediately!
6. **[W081.6]** Tap any non-football game cover to open its dedicated **Game Journal & Screenshot Gallery**!
7. **[W081.7]** Compress all box-art covers to crisp WebP thumbnails so scrolling a 200-game library runs at locked 120Hz.

### Wave 082 — Per-Game Photo Screenshot Gallery & Playthrough Journal
1. **[W082.1]** Give every entry in `My Games` its own clean **Photo & Screenshot Gallery** (attach favorite PS5 Photo-Mode screenshots, platinum trophy pops, park layouts, or final scoreboards!).
2. **[W082.2]** Add a clean **Playthrough Milestones & Notes Log** (`Started Date`, `Finished Date`, `Difficulty`, `Favorite Moments`, `Completion %`).
3. **[W082.3]** Display a swipeable **Recent Gaming Highlights** photo strip inside `My Games` celebrating moments across all the games you play.
4. **[W082.4]** Support filtering and sorting your gaming library by **`Rating`**, **`Hours Played`**, **`Recently Updated`**, **`Platform`**, or **`Title`**.
5. **[W082.5]** Generate a shareable **Top 9 Favorite Games Grid Graphic** (`3×3` cover-art mosaic) in 1 tap!
6. **[W082.6]** Keep non-football gaming entries completely separate from football team leaderboards while sharing the same clean Apple aesthetic.
7. **[W082.7]** Sync your full Gaming Library (`Title, Platform, Status, Hours, Rating, Notes`) into the `Gaming_Dynasty_List` spreadsheet tab.

### Wave 083 — Interactive In-App Spreadsheet Studio Upgrades (Sort, Filter, Pin & Totals)
1. **[W083.1]** Upgrade `Career → Spreadsheets` with **1-Tap Column Sorting** (tap any column header like `Pass Yds`, `Wins`, or `Rating` to sort ascending/descending!).
2. **[W083.2]** Freeze/pin the **First Column (`Player / Team / Game Name`)** while scrolling horizontally across wide stat tables so you never lose track of which row you're reading!
3. **[W083.3]** Add an automatic **Totals / Averages Summary Footer Row** (`SUM` & `AVG`) at the bottom of numeric stat and season columns!
4. **[W083.4]** Support inline **Tap-Cell-to-Edit** on custom freeform spreadsheets (`Custom_Spreadsheet`) plus custom column header renaming!
5. **[W083.5]** Allow creating **Multiple Named Custom Sheets** (`All-Time Recruits`, `PS5 Backlog`, `Online League Rules`, `Armor & Sword Slider Tests`) with clean pill switching.
6. **[W083.6]** Style alternating rows, sticky headers, and cell borders cleanly in both Clean Light and Midnight Dark palettes.
7. **[W083.7]** Export any sorted or custom sheet cleanly to `.CSV` or clipboard `TSV`.

### Wave 084 — Effortless Google Sheets Sync & Multi-Tab Workbook Export
1. **[W084.1]** Add a **`Copy All 5 Tabs` / `Export Full Workbook (.CSV Bundle)`** option alongside single-sheet export in `Spreadsheets`.
2. **[W084.2]** Format exported `TSV` / `.CSV` headers cleanly so pasting into your linked **Sideline IQ Master Google Sheet** looks publication-ready with zero broken columns.
3. **[W084.3]** Support importing `.CSV` rows back into `My Games`, `Season History`, `Player Stats`, or `Custom Sheets` with a clean column-mapping preview!
4. **[W084.4]** Show a clean **`Last Synced / Exported`** timestamp subtitle inside the `Spreadsheets` card.
5. **[W084.5]** Ensure Android 18 `ACTION_CREATE_DOCUMENT` and `ACTION_OPEN_DOCUMENT` flows carry explicit read/write URI permission grants.
6. **[W084.6]** Handle commas, quotes, and multi-line notes safely per strict RFC 4180 CSV escaping.
7. **[W084.7]** Verify round-trip export → Google Sheets edit → CSV import with zero data corruption.

### Wave 085 — [MAJOR UPGRADE #17] Cover-Art Gaming Library Shelf, Screenshot Journal & Live Google Sheets Studio
1. **[W085.1]** Deliver the complete **Personal Gaming & Dynasty Media Shelf** combining cover-art poster grids, screenshot galleries, `1–10` ratings, and multi-save Dynasty switching in one sleek home!
2. **[W085.2]** Ship the upgraded **Sticky-Column Spreadsheet Studio** with column sorting, `SUM/AVG` footers, inline cell editing, and multiple named custom workbooks.
3. **[W085.3]** Add a **Year-in-Gaming Recap Card** summarizing `Games Played`, `Games Completed`, `Dynasty Seasons Finished`, `Total Championships`, and `Top-Rated Game` with cover art!
4. **[W085.4]** Allow linking custom spreadsheets to specific games in your library (e.g., a `CFB 27` practice/redshirt tracker or `MLB 26` franchise sheet attached right to that game's card!).
5. **[W085.5]** Keep navigation effortless: football saves power the 5-tab Dynasty Hub, while every game you own shines inside `Career → My Games`.
6. **[W085.6]** Zero memory bloat across large screenshot galleries via lazy thumbnail paging.
7. **[W085.7]** Full backup/restore support for all custom sheets, cover art, and game journals.

---

## Epoch 18: Adaptive Big-Screen Layouts, Global Search & 120Hz Motion Polish (Waves 086–090)

### Wave 086 — Instant Global Search Across Teams, Players, Games, Seasons & Sheets
1. **[W086.1]** Add a clean **`Search` icon / pull-down Spotlight bar** finding any **Player, Opponent, Season, Recruit, Draft Prospect, Game Save, or Custom Sheet Row** in `< 10 ms`!
2. **[W086.2]** Index your local Room entities with **Android 18 On-Device `AppSearch`** so results rank intelligently with prefix & typo tolerance.
3. **[W086.3]** Render search results with **Team Crests, Player Portraits, and OVR/Score pills** — tapping any result jumps straight to that Player Profile, Box Score, or Save!
4. **[W086.4]** Keep `100%` of AppSearch indexing local and private to your app (zero system contacts/external sharing unless explicitly toggled).
5. **[W086.5]** Support quick search filters (`Players`, `Games`, `Seasons`, `Library`).
6. **[W086.6]** Update the search index reactively whenever you add a player, log a score, or import a screenshot.
7. **[W086.7]** Keep search completely out of the way until tapped so screen headers stay minimal.

### Wave 087 — Silky 120Hz Shared-Element Photo & Team-Crest Transitions
1. **[W087.1]** Add Jetpack Compose **Shared-Element Transitions (`SharedTransitionLayout`)** so tapping a Player Card smoothly expands their **Portrait Photo and OVR Badge** into the full Athlete Profile at 120Hz!
2. **[W087.2]** Animate **Game Cover Art** and **Team Crests** smoothly when opening Game Journals, Rivalry Previews, and Box Score Recaps.
3. **[W087.3]** Wire Android 18 **Predictive Back Gestures** across all detail sheets and profiles so swiping back previews the underlying card cleanly.
4. **[W087.4]** Crossfade app-wide **Team Primary Colors** smoothly (`300 ms` spring tween) whenever you switch from one school or NFL franchise to another!
5. **[W087.5]** Crossfade **Clean Light ↔ Midnight Dark** theme toggles smoothly without harsh screen flashes.
6. **[W087.6]** Subtle, refined haptic ticks on score saves, championship toggles, and draft selections (never buzz-spammy).
7. **[W087.7]** Zero dropped frames on Pixel 10 Pro XL LTPO 120Hz display.

### Wave 088 — Adaptive Landscape, Tablet & Desktop Windowing Split-Pane Layout
1. **[W088.1]** Adopt Material 3 `WindowSizeClass` adaptive layouts so rotating your Pixel 10 Pro XL horizontal or opening Android 18 Desktop Windowing renders a clean **2-Pane Master-Detail Sports Desk**!
2. **[W088.2]** Show **`Schedule` on the left + `Expanded Box Score & Highlight Photos` on the right**, and **`Roster List` on the left + `Full Athlete Profile` on the right** on wide viewports!
3. **[W088.3]** Replace the bottom nav bar with a sleek **Navigation Rail** automatically on wide/landscape windows.
4. **[W088.4]** Preserve your exact scroll position and open modal state seamlessly across rotation or window resizing.
5. **[W088.5]** Keep portrait phone mode 100% focused on clean single-column Apple Sports readability.
6. **[W088.6]** Support keyboard `Tab` / `Enter` field navigation when editing spreadsheets in desktop/tablet mode.
7. **[W088.7]** Test adaptive bounds across compact phone, landscape phone, foldable, and desktop window sizes.

### Wave 089 — Clean Apple Sports Sparklines, OVR Growth Curves & Scoring Charts
1. **[W089.1]** Add clean, minimalist **Vector Sparklines & Charts** where visual trends beat text: **Team PPG / Margin Trend** on `Schedule`, **Career OVR & Yardage Arc** on Athlete Profiles, and **Season-by-Season Win Bars** in `Career`!
2. **[W089.2]** Style every chart in your **real Team Primary Color** with soft gradient fills, rounded caps, and crisp data-point labels — zero cluttered gridlines or scientific chart noise!
3. **[W089.3]** Hide charts automatically when fewer than 2 data points exist so brand-new saves never show empty axes or `--` placeholders!
4. **[W089.4]** Allow tapping any point on a Career Win Bar or Player Stat Curve to highlight that exact year's numbers.
5. **[W089.5]** Adapt chart stroke and label contrast automatically between Clean Light and Midnight Dark modes.
6. **[W089.6]** Render 100% on hardware-accelerated Compose `Canvas` with zero chart-library bloat.
7. **[W089.7]** Include clean sparklines on exported End-of-Season Yearbook and Athlete Spotlight graphics.

### Wave 090 — [MAJOR UPGRADE #18] Adaptive Big-Screen Split Layout, Android 18 Global Search & 120Hz Photo Transitions
1. **[W090.1]** Ship the unified **120Hz Motion, Global Spotlight Search, Clean Team-Color Sparklines, and Adaptive Split-Pane UX Upgrade** across all 5 tabs.
2. **[W090.2]** Deliver instant `< 10 ms` global search across decades of dynasties, hundreds of players, and your entire gaming library.
3. **[W090.3]** Ensure every photo transition, team-color switch, and predictive-back swipe feels as fluid as a first-party Google Pixel / Apple Sports app.
4. **[W090.4]** Certify full desktop-windowing & landscape split-pane productivity for offseason roster/spreadsheet sessions.
5. **[W090.5]** Maintain crisp accessibility font-scaling (`85%..150%`) and Android 18 non-Roboto OEM system font metrics resilience (zero fixed-height clipped text containers).
6. **[W090.6]** Verify zero recomposition jank via Compose stability metrics across all 5 primary destinations.
7. **[W090.7]** Keep APK size lean with zero heavy third-party UI or charting frameworks.

---

## Epoch 19: Visual Season Yearbooks, Storyline Feed & Hall of Fame (Waves 091–095)

### Wave 091 — Clean ESPN-Style Season Headline & Photo Storyline Feed
1. **[W091.1]** Add an optional **Season Storylines Feed** inside `Hub` / `Career` turning your logged scores, broken records, 5-star commits, and big trades into clean **ESPN / Sleeper News Cards**!
2. **[W091.2]** Automatically pair storyline cards with your attached **Game Highlight Photos or Player Portraits** (`Delaware Blows Past Missouri State 68-35 to Move to 6-0 — Jo Silver Named National Offensive POTW`)!
3. **[W091.3]** Generate clean offline headlines deterministically with zero latency (and optional `gemini-helium` prose polish only if requested).
4. **[W091.4]** Filter storylines by season (`2027`, `2028`, `2029`) to relive a classic championship run week by week.
5. **[W091.5]** Allow pinning favorite custom headlines (`Hasheem Darkwa Locks In as First Verbal Commit of Year 1`).
6. **[W091.6]** Zero clutter — shows only real events from games and players you actually logged.
7. **[W091.7]** Support 1-tap sharing of any photo storyline card to friends or Discord.

### Wave 092 — Hall of Fame & Ring of Honor Inductee Plaques
1. **[W092.1]** Build dedicated **Hall of Fame Inductee Plaques** inside `Career` featuring the legend's **Action/Portrait Photo, Team Crest, Jersey #, Years Played, Career Stats, and Award Badges**!
2. **[W092.2]** Support inducting **College Legends**, **NFL Franchise Icons**, and **Two-League Saturday-to-Sunday Greats**.
3. **[W092.3]** Filter your Hall of Fame by **Position Group**, **Save / Team**, or **Induction Era**.
4. **[W092.4]** Auto-suggest Hall of Fame candidates when a graduating senior or retiring NFL veteran finishes with multiple awards or school/franchise records.
5. **[W092.5]** Render plaques with timeless editorial gold-and-team-color trim in both Clean Light and Midnight Dark modes.
6. **[W092.6]** Tap any plaque to view every game box score and season in which that legend appeared.
7. **[W092.7]** Export individual Hall of Fame Plaque Graphics (`PNG`) in 1 tap.

### Wave 093 — Era-by-Era Dynasty Comparison (`Year 1 Rebuild` vs `Year 5 Powerhouse`)
1. **[W093.1]** Add a clean **Compare Seasons / Eras** view inside `Career` placing any two seasons side-by-side (`Year 1 CUSA Debut` vs `Year 5 CFP Champion 🏆`)!
2. **[W093.2]** Compare **Team Record, PPG, Point Differential, Avg Roster OVR, Top Passer/Rusher/Defender Portraits, and Recruiting/Draft Rank** in one clean visual spread.
3. **[W093.3]** Support comparing **Two Different Saves** (`My Delaware Dynasty` vs `My Eagles Franchise`) for fun cross-save milestones.
4. **[W093.4]** Highlight growth deltas (`+5 Wins`, `+12.4 PPG`, `+11 Team OVR`) with clean green pills.
5. **[W093.5]** Pair both seasons' **Stadium / Championship Highlight Photos** at the top of the comparison card.
6. **[W093.6]** Export a **Rebuild Transformation Graphic** (`How It Started → How It's Going`) in 1 tap!
7. **[W093.7]** Compute all season comparisons instantaneously from existing Room history tables.

### Wave 094 — Portable Dynasty & Roster Share Packs (`.sidelinepack`)
1. **[W094.1]** Allow exporting a single Dynasty/Franchise save (including its **Team Branding, Schedule, Roster, History, and Compressed Photos**) as a self-contained `.sidelinepack` file!
2. **[W094.2]** Share a custom roster template (e.g., an updated real-life college or NFL roster with portraits!) between devices or friends via Android 18 `ACTION_OPEN_DOCUMENT` / `ACTION_CREATE_DOCUMENT`.
3. **[W094.3]** Preview incoming `.sidelinepack` contents (`Team, Year, Players, Photos`) in a clean confirmation sheet before importing as a new save.
4. **[W094.4]** Never overwrite your existing saves when importing a friend's or community `.sidelinepack` — imports cleanly alongside your current saves in the Top Save Switcher!
5. **[W094.5]** Enforce strict schema validation, image sanitization, and explicit URI permission flags on all pack transfers.
6. **[W094.6]** Support lightweight roster-only `.json` export when photos aren't needed.
7. **[W094.7]** Keep file sizes compact via bundled `WebP` media compression.

### Wave 095 — [MAJOR UPGRADE #19] Interactive Visual Season Yearbook, Ring of Honor Plaques & Printable Dynasty Posters
1. **[W095.1]** Launch the **Interactive Season Yearbook** inside `Career`: tap any completed season to flip through a clean, magazine-style visual summary (**Cover Photo & Record → Schedule & Highlight Photos → Stat Leaders & Portraits → Recruiting/Draft Class → Awards & Trophies**)!
2. **[W095.2]** Generate high-resolution, shareable **End-of-Season Yearbook Posters** (`PNG` / `PDF`) styled in your school or NFL franchise's authentic colors!
3. **[W095.3]** Unify **Hall of Fame Plaques**, **Rebuild Era Comparisons**, and **Season Yearbooks** so 10-year dynasties feel genuinely rewarding to look back on.
4. **[W095.4]** Guarantee immediate off-screen `Bitmap.recycle()` after every Yearbook poster export so RAM stays pristine.
5. **[W095.5]** Ensure Yearbooks look gorgeous even for fast-simmed seasons where only scores and a few key stats were logged (gracefully adapting layout to whatever data and photos exist!).
6. **[W095.6]** Verify strict Android 18 explicit URI grant compliance across all PDF/PNG share intents.
7. **[W095.7]** Archive Season Yearbooks permanently across multi-decade saves.

---

## Epoch 20: Smart Franchise Insights, Cloud Photo Backup & Sideline IQ v2.0 (Waves 096–100)

### Wave 096 — Subtle Smart GM & Recruiting Decision Scoring (`gemini-decision-2` + Deterministic Templates, Zero Clutter)
1. **[W096.1]** Use calibrated zero-output-token **`gemini-decision-2`** (`choice` / `score`) paired with deterministic Kotlin string templates (or optional `gemini-helium` phrasing) to surface single-sentence **Assistant GM / Recruiting Tips** on `Roster` and `Draft` (`3 starting CBs graduate this year — prioritize CB on your Recruiting Board`).
2. **[W096.2]** Evaluate **Trade Value & Contract Extension Verdicts** (`Fair Value`, `Strong Value`, `Slight Overpay`) via deterministic cap/OVR heuristics or `gemini-decision-2` probability scoring inside the Madden Trade Machine and Contract drawer.
3. **[W096.3]** Score your completed **Recruiting Class or NFL Draft Class (`A+` to `C`)** based on team needs filled and star/OVR talent landed, rendering a clean 1-line template summary.
4. **[W096.4]** Keep assistant tips 100% subtle, plain-English, and dismissible — zero chatbot popups, zero probability jargon, zero screen bloat!
5. **[W096.5]** Run 100% deterministically on-device whenever offline or when no API key is configured.
6. **[W096.6]** Cache evaluated roster/trade states locally so tips appear instantaneously.
7. **[W096.7]** Respect full user privacy (`store = false` on any optional cloud call).

### Wave 097 — Custom Gameplay Slider & Difficulty Profile Notebook
1. **[W097.1]** Add a clean, optional **Sliders & League Settings Note Card** per save (`Heisman / All-American / All-Madden`, `Quarter Length`, `Custom Realism Slider Set`) tucked inside your Save Settings / `Career`!
2. **[W097.2]** Compare your logged season team averages (`PPG`, `Pass YPG`, `Rush YPG`, `Sacks`) against real college/NFL averages if you enjoy tuning realism sliders!
3. **[W097.3]** Suggest gentle `+2 / -2` slider tweaks ONLY inside the optional Slider Notebook when requested.
4. **[W097.4]** Allow saving multiple named Slider Presets (`Armor & Sword CFB 27`, `Heisman Realism`, `All-Madden Sim`, `Online League Default`) and copying them across saves.
5. **[W097.5]** Support attaching a screenshot of your in-game EA slider menu directly to the preset card instead of typing 15 numbers!
6. **[W097.6]** Keep slider tracking completely invisible on `Hub`, `Schedule`, and `Roster` so main screens stay pure sports cards.
7. **[W097.7]** Export custom slider tables cleanly to `.CSV` / Google Sheets.

### Wave 098 — Full Photo + Database Backup Bundle & Seamless Phone-to-Phone Restore
1. **[W098.1]** Upgrade `Settings → Export / Restore Backup` to bundle **All Room Database Tables (dynamic WAL checkpoint & schema bundle) + DataStore Preferences + All Saved Team Logos, Player Portraits, Game Highlight Photos & Cover Art** into one portable `.zip / .sidelinebackup` archive!
2. **[W098.2]** Show a clean progress bar and plain-English summary (`Backed up 4 Saves, 86 Players, 52 Photos`) during export and restore.
3. **[W098.3]** Integrate Android 18 **Backup & Restore / Restore Credentials** hooks so upgrading to a future Pixel carries your Dynasty hub forward seamlessly.
4. **[W098.4]** Add an optional automatic **Local Safety Snapshot** before major season rollovers or data resets (`Undo Reset / Restore Previous Snapshot`).
5. **[W098.5]** Verify explicit `FLAG_GRANT_READ_URI_PERMISSION` / `FLAG_GRANT_WRITE_URI_PERMISSION` across all document backup intents.
6. **[W098.6]** Stream ZIP entries cleanly in `32 KB` chunks so even 200-photo backups use `< 8 MB` of RAM.
7. **[W098.7]** Test full round-trip backup and restore with 100% photo, theme, and team-color fidelity.

### Wave 099 — Ultra-Fast Startup, Photo Cache Hygiene & Accessibility Polish
1. **[W099.1]** Optimize cold-start `Time To Initial Display (TTID)` under **`250 ms`** on Pixel 10 Pro XL via updated Baseline Profiles covering the 5-tab Apple Sports UI.
2. **[W099.2]** Add an automatic **Orphan Media Cleaner** removing unreferenced image files under `filesDir/media/` whenever a test save or photo is deleted.
3. **[W099.3]** Run a full **Clean Light & Midnight Dark Contrast Audit** ensuring every team-color accent across all **138 FBS (+4 FCS)** and **32 NFL** teams meets crisp WCAG readability on every card!
4. **[W099.4]** Certify `0` leaked `Bitmap`, `ImageProxy`, `Cursor`, or file streams (and `0` manual `System.gc()` calls) under Android 18 StrictMode.
5. **[W099.5]** Verify complete offline airplane-mode reliability across every screen, photo picker, scanner, and spreadsheet export.
6. **[W099.6]** Ensure full TalkBack screen-reader labels, dynamic font-size scaling, and Android 18 OEM system-font height resilience across all cards and modals.
7. **[W099.7]** Lock deterministic release signing and ProGuard/R8 rules for rock-solid OTA updates.

### Wave 100 — [MAJOR UPGRADE #20] Sideline IQ v2.0 Flagship Sports Companion & Next-Gen (`CFB 28` / `Madden 28`) Migration Bridge
1. **[W100.1]** Launch **Sideline IQ v2.0**: the complete, consumer-polished **Apple Sports / ESPN / Sleeper Dynasty, Franchise & Gaming Companion** built natively for Pixel 10 Pro XL, Pixel Watch 4, and Android 18!
2. **[W100.2]** Add **Next-Gen Title Support (`EA Sports College Football 28` & `Madden NFL 28` + Future Annual Titles)** inside the Save Switcher while keeping all your `CFB 27` and `Madden 27` dynasties alive side-by-side!
3. **[W100.3]** Ship a **1-Tap Next-Gen Carry-Over Bridge** letting you bring your Coach Bio, Custom Playbooks, Custom TeamBuilder Schools, and Saturday-to-Sunday Alumni Lineage straight into `CFB 28` and `Madden 28`!
4. **[W100.4]** Deliver a unified **All-Era Franchise & Gaming Showcase** celebrating every championship, Hall of Famer, photo highlight, and completed game across years of gaming.
5. **[W100.5]** Publish an open, documented `.sidelinepack` & `.CSV` schema so community roster makers and online leagues can share clean photo-ready team packs effortlessly.
6. **[W100.6]** Certify finalized Android 18 (`API 38`) + Pixel 10 Pro XL (`120Hz LTPO`, `Tensor G5`, `5× Telephoto`) performance, battery efficiency, and memory hygiene.
7. **[W100.7]** Tag **Sideline IQ v2.0 Golden Master** — completing all **100 Waves**, **700 Improvements**, and **20 Major Upgrades** with zero clutter and 100% pure sports-app craft.
