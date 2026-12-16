# Progress Tracker

Authority: User's `IRL 2.0 — Liquid Glass, Rio & Final Experience Refinement` specification, plus locked references in `IRL_2_0_T3_Handoff/` where not superseded.

## Phase 0 — Audit & Checkpoint
- [x] Audited codebase, screenshots, continuation docs, and reversible baseline commit `be561a7` in `.scratch/premium-recovery-git`.

## Phase 1 — Shared Material System & Lunar Silver
- [x] Optical AGSL `DOCK_GLASS_SHADER` + separated `LiquidGlassContainer` / `LiquidGlassBacking` (zero foreground self-blur).
- [x] Global Lunar Silver (`#D2DCE6`) visual identity across theme tokens, chrome, navigation, launcher icon XMLs, and progress indicators.
- [x] Shape-exact `graphicsLayer` clipping across `touchGlareAndElastic`, `holoBentoSurface`, buttons, and pills (zero rectangular press artifacts).

## Phase 2 — Header, Dock Drag & Home Visualization
- [x] Seamless transparent edge-to-edge status & navigation bars (`MainActivity.kt`, `IrlApp.kt`).
- [x] 4 individual floating glass header controls (`irl.`, `+ Tasks`, Rio, Settings) (`IrlChrome.kt`).
- [x] Continuous press-and-drag Lunar Glass V2 dock lens (`FloatingTabs`) verified by both `IrlNavigationTest.dockLensDragsContinuouslyToSwitchTabs` and `adb` swipe screenshot `04-after-dock-drag-tasks.png`.
- [x] Home `WeekCard` distinguishing missing history vs measured `0m` vs scaled daily usage (`HomeScreen.kt`).

## Phase 3 — Metallic Paint, Ranked Hero & Minimal Share
- [x] High-contrast fluid metallic paint reflections across all 8 emblem geometries + preserved 8.60s Gravity Forge V8 choreography (`RankEmblems.kt`, `RankForge.kt`).
- [x] Centered Bronze–IRL Legend centerpiece, removed `0`-point progress bar trailing dot bug, removed hero instructional wall (`RewardsScreen.kt`).
- [x] Minimalist Square (`1080×1080` default) and Story (`1080×1920`) exports without stat toggles or private usage stats (`RankShareCard.kt`, `06-share-square.png`).

## Phase 4 — Rio Identity, Anchored Bubbles & Onboarding
- [x] Mascot officially named **Rio** (`RetroRobot` canvas art preserved).
- [x] Pointed `AnchoredSpeechBubble` attached directly to Rio across Home, Tasks/Ranked, and onboarding (`MascotCompanion.kt`, `01-onboarding-rio.png`, `03-home-glass-silver.png`).
- [x] Stationary `irl.` + Lunar Silver sweep startup reveal, focus-reactive name entry eyes, 4 non-repeating interactive movements (`SkySweep`, `OrbitalLoop`, `Peekaboo`, `HappyBounce`), and `"Make time for life."` 6 individually tinted transparent liquid glass interests (`IrlTutorial.kt`, `02-onboarding-interests.png`).

## Phase 5 — Widgets & Simplified `Settings → Testing`
- [x] Interactive **Tasks** list widget (`+` new task launch + completion checkboxes), Lunar Silver transparent **Screen time today** widget (`Canvas` Bitmap ring), and hidden **Estimated time reclaimed** picker entry (`widgetCategory="0"`) with legacy fallback preserved (`IrlWidgetContent.kt`, `IrlWidgets.kt`, `08-widgets-picker.png`).
- [x] Replaced Creator Tools with isolated `Settings → Testing` (`SettingsScreen.kt`, `CreatorTools.kt`, `07-settings-testing.png`).

## Phase 6 — Regression Verification & Delivery
- [x] `.\gradlew.bat :app:testDebugUnitTest` (`83/83` passed, `0` skipped) and `:app:lintDebug "-Dlint.use.fir.uast=false" --init-script .scratch\premium-lint.init.gradle` (`0` issues).
- [x] `.\gradlew.bat :app:connectedDebugAndroidTest` (`44/44` passed on `IRL_API_34(AVD) - 14`, `0` skipped, including `startupOverlayExitsWhenReadyArrivesAfterInitialComposition`).
- [x] `.\gradlew.bat :app:assembleDebug -PirlOptimizedCreator=true :app:compileReleaseKotlin` passed; R8 Creator APK packaged at `artifacts/IRL-2.0-Creator.apk` (`SHA-256: 4D97AD295C22C0E5ADF98DB18FBD8F35950E4651D42BC0969C104FFA8A3F642E`).
- [x] Reworked Gravity Forge V8 (`RankForge.kt`) recorded on `IRL_API_34` ([forge-bronze-silver.mp4](file:///C:/Users/Teseract/OneDrive/Documents/IRL/artifacts/verification/irl-2.0-polish/forge-bronze-silver.mp4)) and all 7 consecutive rank transitions (`Bronze→Silver`..`Immortal→IRL Legend`) verified cleanly with zero IRL logcat errors (`forge-7pairs.txt`, `forge-pair-2..7.png`), installed onto `TECNO_LH8n`.
- [x] Emulator verification (`artifacts/verification/irl-2.0-polish/`) covering in-place upgrade preservation, dock drag transition, Lunar Silver glass, onboarding + interests, Share square preview, Testing tools, and `IRL · 2 widgets` picker.
- [ ] Physical device verification (`P04` — pending creator authorization).
- [ ] Creator explicit sign-off (`C01` — pending creator review).
