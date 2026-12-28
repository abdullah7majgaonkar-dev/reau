# REau Enhancements Branch (`feat/reau-enhancements`)

This document tracks the new pure-Kotlin modules, build options, localization audit results, and remaining UI/refactor integration steps added on `feat/reau-enhancements`.

> **Protocol safety note:** Per `CONTRIBUTING.md`, no wire-protocol logic inside `aa/` (existing protocol handlers), `dash/protocol/`, handshake, or video pacing was modified without testing on a physical Tripper Dash.

## 1. Added Modules & Unit Tests

All new logic modules avoid Android framework imports and ship with matching JUnit tests (following REau's existing `*Test.kt` conventions):

### Batch 1 — Reliability, Packaging & Integrity
- **OEM Background Keep-Alive Deep Links:** Updated `ui/KeepAliveOpen.kt` and `ui/KeepAliveOpenTest.kt` with safe fallback intent chains for **OPPO / realme / OnePlus** (`oplus`/`coloros`), **vivo / iQOO**, and **Huawei / Honor** (always ending at Android's `AppDetails` screen, logging every refusal, zero `AndroidManifest.xml` changes).
- **Release Checksum Verification:** `update/ReleaseChecksum.kt` + `ReleaseChecksumTest.kt` — parses GitHub `SHA256SUMS` files, validates expected digests for `REau.apk` / `REau-<version>.apk` / `REau-Dev.apk`, and verifies streams/files using constant-time `MessageDigest.isEqual`.
- **MediaTek Compatibility Preset:** `settings/MediaTekCompatPreset.kt` + `MediaTekCompatPresetTest.kt` — one-tap conservative software-encoder preset (`SOFTWARE`, `ORIGINAL` pace, 4 fps cap, 200 kbps, `strongerVideo=false`, `containBigFrames=true`) + suggestion rule after repeated dash drops.
- **Opt-In ABI Splits:** Added `-PreauAbiSplits=true` flag in `app/build.gradle.kts` to generate `arm64-v8a`, `armeabi-v7a`, and universal APKs without changing R8 (`BuildSetupTest` stays green) or default reproducible universal release builds.

### Batch 2 — Backup, Diagnostics, Pre-Ride Check & Automation
- **Settings Export/Import (JSON):** `settings/SettingsBackup.kt` + `SettingsBackupTest.kt` — schema-versioned flat JSON export/import that explicitly forbids credential keys (`wifi_ssid`, `wifi_password`, `ssid`, `password`, `bssid`, `pairing_key`, `pin`) and sanitizes imported settings.
- **Smarter Log Filtering:** `data/LogFilter.kt` + `LogFilterTest.kt` — filters ride logs by severity (`ALL`, `WARN_OR_ERROR`, `ERROR_ONLY`), subsystem (`WIFI`, `AA`, `VIDEO`, `POD`, `DASH`), and search text, plus issue counts.
- **GitHub Bug Report Formatter:** `data/BugReportFormatter.kt` + `BugReportFormatterTest.kt` — generates a masked Markdown issue summary (REau version/commit, phone/Android/AA version, MediaTek flag, dash firmware, key settings, last 15 warnings/errors).
- **AA 18.3+ Misclassification Tagging:** `video/ScreenTagMark.kt` + `ScreenTagMarkTest.kt` — rate-limited, pixel-free ride-log tag helper for flagging `BarJudge` / `ScreenNetBar` errors.
- **Pre-Ride Readiness Checklist:** `ui/PreRideCheck.kt` + `PreRideCheckTest.kt` — evaluates Head Unit Server, battery optimization, location (Dash) / Bluetooth (Pod), phone battery threshold, VPN, competing dash apps, and helmet headset.
- **Tasker / MacroDroid Automation Contract:** `service/AutomationContract.kt` + `AutomationContractTest.kt` — documented intent action constants, typed parser, and opt-in Bluetooth auto-start matching policy.

### Batch 3 — Rider Features, Touring & Tripper Pod UX
- **Multi-Bike / Style Profiles:** `settings/BikeProfiles.kt` + `BikeProfilesTest.kt` — capped (8) named presets bundling panel type, fits, joystick profile/page, spoken alerts, info ring, and Pod unit.
- **Per-App Crop/Fit Overrides:** `settings/PerAppFit.kt` + `PerAppFitTest.kt` — package-keyed fit overrides with fallback to default `navFit` and compact encode/decode.
- **Custom Joystick Remapping Helper:** `aa/CustomJoystickEditor.kt` + `CustomJoystickEditorTest.kt` — editable-slot filtering, safe `assign`/`swap` respecting locked dash keys & `INFO_RING_SLOT`, and profile cycling.
- **Touring Telemetry Overlays:** `video/TouringTelemetry.kt` + `TouringTelemetryTest.kt` — altitude (`m`/`ft`), 8-point compass heading, trip timer, proactive rain alert window, and break/hydration reminder rules.
- **Opt-In Local Ride Stats & GPX 1.1 Export:** `data/GpxRecorder.kt` + `GpxRecorderTest.kt` — haversine distance, moving time, avg/max speed, elevation gain, max altitude, and XML-escaped GPX 1.1 export (no cloud upload).
- **Offline Maintenance Reminders:** `data/MaintenanceReminders.kt` + `MaintenanceRemindersTest.kt` — distance/time reminders (chain lube, fuel stop, hydration break, custom).
- **Tripper Pod Retry Policy:** `pod/PodRetryPolicy.kt` + `PodRetryPolicyTest.kt` — exponential backoff beyond the 30-minute timeout with `keepWaiting` and `onManualRetry` support.
- **Home Screen Widget Model:** `ui/WidgetState.kt` + `WidgetStateTest.kt` — pure state/action model for a compact status widget (connection state, panel, profile, battery, toggle/lock actions).
- **Glove-Friendly Quick Actions:** `ui/GloveQuickActions.kt` + `GloveQuickActionsTest.kt` — 64 dp+ touch-target quick action tiles for Dash and Pod modes.

## 2. Localization Audit Results (All 10 Languages)

Python audit across `app/src/main/res/values*/strings.xml` (base: **1,378** translatable keys):
- `values-de`, `values-es`, `values-fr`, `values-hi`, `values-in`, `values-it`, `values-ko`, `values-pt`, `values-th`: **0 missing keys, 0 extra keys, 0 format-specifier mismatches, 0 untranslated long English strings**.
- Remaining manual work: native-speaker phrasing review for the 6 newest languages (`de`, `fr`, `id`, `it`, `ko`, `th`), plus UI truncation verification on large font sizes.

## 3. Completed UI Wiring, Persistence & Android Components

1. **Rider Name & Welcome Rider:** `settings/RiderGreeting.kt` + `RiderGreetingTest.kt`, `REauSettings.riderName`/`welcomeRider` persisted in `SettingsStore`, `MainUiState.withRider`, `WelcomeRiderCard` on `MainScreen`, and `RiderWelcomeGroup` on `SettingsScreen`.
2. **Compose UI Wiring:**
   - `ui/HomeEnhancements.kt` + `MainScreen.kt`: `WelcomeRiderCard` and collapsible `PreRideChecklistCard`.
   - `ui/EnhancementsSettings.kt` + `SettingsScreen.kt`: `RiderWelcomeGroup` and `EnhancementsToolsGroup` (leaving `SettingsSection` enum ordinals unchanged).
   - `ui/LogViewerScreen.kt`: `LogFilter` severity/subsystem/search filtering, `BugReportFormatter` copy report button, and `ScreenTagMark` tagging action.
   - `ui/JoystickScreen.kt`: `CustomJoystickEditor` quick profile cycle and left/right swap controls.
   - `ui/ScreenLockScreen.kt`: `GloveQuickStrip` (64 dp+ touch targets, visible only while lock texts are shown so OLED fade/blackout remain untouched).
3. **Persistent Storage (Dedicated `SharedPreferences` Files):**
   - `settings/BikeProfilesStore.kt` (+ `BikeProfilesCodec`)
   - `settings/PerAppFitStore.kt`
   - `data/MaintenanceRemindersStore.kt` (+ `MaintenanceRemindersCodec`)
   - Unit tests: `settings/PersistentCodecsTest.kt`
4. **Home Screen Widget & Automation Receiver:**
   - `ui/REauWidgetProvider.kt`, `res/layout/widget_reau.xml`, `res/xml/reau_widget_info.xml` (`exported="true"` for `APPWIDGET_UPDATE`)
   - `service/AutomationReceiver.kt` (`exported="false"` internal receiver dispatching `AutomationContract` actions safely without widening app attack surface)
5. **Remaining Modularization / Future Work:**
   - `dash/DashSession.kt` (3,047 lines) and `MainActivity.kt` (1,108 lines) splitting + `config/detekt/baseline.xml` (42 accepted findings) burn-down.
   - Native-speaker review for the 6 newest languages (`de`, `fr`, `id`, `it`, `ko`, `th`).
   - Optional Dash video compositor overlays for `TouringTelemetry` (requires on-bike validation per `CONTRIBUTING.md`).

## 4. Verification Status

- Python test suite (`scripts/test_*.py`): **273 tests passed (2 skipped)**.
- Kotlin delimiter/syntax lexer check across all modified/new `.kt` files: **0 errors**.
- Privacy guard regex scan (`PrivacyGuardTest` patterns) across all modified/new files: **0 hits**.
- XML validation (manifest, widget layout/info, all 10 `strings.xml`) & key/format parity (**1,452** base translatable strings): **0 errors**.
- Note: `./gradlew :app:testDebugUnitTest :app:detekt` could not complete in this sandbox because `repo.maven.apache.org` returned HTTP 429 rate limits when resolving uncached plugins/dependencies; run them locally or on GitHub Actions CI before merging.
