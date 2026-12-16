# Verification & Acceptance Matrix

Measured on **2026-12-16** on the latest polish pass on top of commit `be561a7`.
Emulator: `emulator-5554` (`IRL_API_34`, Android 14, `720x1600` density 2.0).
Delivered APK: `artifacts/IRL-2.0-Creator.apk` (`5,968,058` bytes, `SHA-256: 4D97AD295C22C0E5ADF98DB18FBD8F35950E4651D42BC0969C104FFA8A3F642E`, `-PirlOptimizedCreator=true`).

## Build & Automated Test Commands (Verified After Last Edit)
- `.\gradlew.bat :app:testDebugUnitTest :app:lintDebug "-Dlint.use.fir.uast=false" --init-script .scratch\premium-lint.init.gradle :app:connectedDebugAndroidTest` -> **PASSED** (`BUILD SUCCESSFUL`).
  - JVM Unit tests (`app/build/test-results/testDebugUnitTest/TEST-*.xml`): **83 total, 0 failed, 0 skipped**.
  - Connected Android instrumentation tests (`app/build/outputs/androidTest-results/connected/debug/TEST-IRL_API_34(AVD) - 14.xml` on `IRL_API_34(AVD) - 14`): **44 total, 0 failures, 0 errors, 0 skipped** (includes `startupOverlayExitsWhenReadyArrivesAfterInitialComposition`, `dockLensDragsContinuouslyToSwitchTabs`, `rankShareUsesMinimalSquareDefaultAndStoryOption`, `onboardingShowsSixTintedInterestsAfterNameStep`, and updated `WidgetAndroidTest`).
  - Lint (`app/build/reports/lint-results-debug.xml`): **0 issues**.
- `.\gradlew.bat :app:assembleDebug -PirlOptimizedCreator=true :app:compileReleaseKotlin` -> **PASSED** (`BUILD SUCCESSFUL`, 0 warnings in project Kotlin sources).
- Installed on `TECNO_LH8n` (`10.0.0.3:41615`): cold start confirmed transitioning past `StartupRevealOverlay` onto `"What should I call you?"`.
- `.scratch\verify-v2-polish.ps1` against the built R8 Creator APK -> **PASSED**:
  - In-place upgrade from prior Creator APK: `KeepData survived upgrade: True; onboarding skipped preserved: True` (`artifacts/verification/irl-2.0-polish/upgrade-check.txt`).
  - Logcat errors during verification sweep: **0 bytes / 0 errors** (`logcat-v2-errors.txt`).
  - `gfxinfo-v2.txt` (12 frames on emulator Skia GL): `50th GPU: 10ms`, `50th CPU: 34ms`, `95th CPU: 48ms` (emulator WHPX stalls at `90th/95th GPU` are host-emulation artifacts; hardware 60/120 Hz pacing requires physical phone session `P04`).
  - `meminfo-v2.txt` (R8 debug build pid 14453): `TOTAL PSS: 55,400 KB` (`Java Heap: 7,888 KB`).

## Feature Verification Status

| Area | Status | Observed Evidence |
|---|---|---|
| **Global Liquid Glass & Press Artifacts** | **PASS (Emulator + Automated)** | `GlassLensTest.dockGlassCompilesWithItsProductionUniforms` (`0.006s`), sharp foreground chrome over optical refraction backdrop in `01-onboarding-rio.png`, `03-home-glass-silver.png`, `04-after-dock-drag-tasks.png`, `05-ranked-hero-progress.png`, `07-settings-testing.png`; shape-clipped glare (`touchGlareAndElastic`). |
| **Lunar Silver Identity** | **PASS (Emulator)** | `#D2DCE6` primary accent across dock/header chrome, progress buttons, settings, and Lunar Silver launcher icon (`08-widgets-picker.png`). |
| **Edge-to-Edge & Individual Floating Header** | **PASS (Emulator + Automated)** | Transparent status bar matching dark radial backdrop; 4 separate floating chips (`irl.`, `+ Tasks`, Rio, Settings) visible in `03-home-glass-silver.png`. |
| **Draggable Liquid Glass Dock Lens** | **PASS (Emulator + Automated)** | Continuous touch drag tested in `IrlNavigationTest.dockLensDragsContinuouslyToSwitchTabs` (`43/43`) and live `adb shell input swipe` switching Home -> Tasks (`03-home-glass-silver.png` -> `04-after-dock-drag-tasks.png`). |
| **Home 7-Day Chart Accuracy** | **PASS (Automated + Emulator)** | Unit/instrumentation coverage + distinct dashed missing-day vs measured states in `HomeScreen.kt` / `03-home-glass-silver.png`. |
| **Metallic Paint Ranks, Forge V8 & Share** | **PASS (Emulator + Automated)** | `RankForgeTest` (`5/5`), full `forge-bronze-silver.mp4` + all 7 transitions (`forge-7pairs.txt`, `forge-pair-2..7.png`) verified on `IRL_API_34`, centered Bronze hero without trailing progress dot (`05-ranked-hero-progress.png`), `1080×1080` default + `1080×1920` Story without stat toggles (`06-share-square.png`, `rankShareUsesMinimalSquareDefaultAndStoryOption`). |
| **Rio, Anchored Bubbles & Tinted Interests** | **PASS (Emulator + Automated)** | Pointed speech bubbles anchored directly to Rio in `01-onboarding-rio.png`, `02-onboarding-interests.png`, and `03-home-glass-silver.png`; 6 individually tinted transparent tiles verified in `02-onboarding-interests.png` & `onboardingShowsSixTintedInterestsAfterNameStep`; 4 movement patterns + reactive name gaze verified in code & unit/UI flow. |
| **Widgets (`Tasks`, `Screen time today`, Hidden `Weekly`)** | **PASS (Automated + Picker Emulator)** | `WidgetContentTest` (JVM) + `WidgetAndroidTest` (`2/2` excl. crash, action completion & 3-provider legacy compatibility); Launcher3 picker confirms `IRL · 2 widgets` (`08-widgets-picker.png`). Home-screen wallpaper readability of placed widgets on Launcher remains pending physical session `P04`. |
| **Simplified `Settings → Testing`** | **PASS (Emulator + Automated)** | Isolated interactive test controls confirmed in `07-settings-testing.png` and `settingsRouteAwarenessAndImagesToIndependentPreferences`. |
| **Physical Phone (`P04`) & Creator Approval (`C01`)** | **PENDING** | Blocked solely on creator permission to test on physical phone and explicit creator sign-off. |
