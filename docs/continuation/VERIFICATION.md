# Verification & Acceptance Matrix

Measured on **2026-12-16** against commit tree on top of `d7282f6` (final source + docs committed after this report).
Emulator: `emulator-5554` (`IRL_API_34`, Android 14, `720x1560`).
Delivered APK: `artifacts/IRL-2.0-Creator.apk` (`SHA-256: E32DE5C3760C711AE0EC3DF32C280855D3431D7AB11B35F5B8B9BFBCE1665CBB`, `-PirlOptimizedCreator=true`).

## Build & Automated Test Commands
- `.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug :app:compileReleaseKotlin :app:lintDebug "-Dlint.use.fir.uast=false" --init-script .scratch\premium-lint.init.gradle :app:connectedDebugAndroidTest` -> **PASSED** (`BUILD SUCCESSFUL in 8m 4s`).
  - Unit tests (`app/build/test-results/testDebugUnitTest/TEST-*.xml`): **82 total, 0 failed**.
  - Connected instrumentation tests (`app/build/outputs/androidTest-results/connected/debug/TEST-IRL_API_34(AVD) - 14.xml` on `IRL_API_34(AVD) - 14`): **40 tests, 0 failures, 0 errors, 0 skipped**.
  - Lint (`app/build/reports/lint-results-debug.html`): **0 errors** (using documented `-Dlint.use.fir.uast=false` and `.scratch\premium-lint.init.gradle`).
- `.\gradlew.bat :app:assembleDebug -PirlOptimizedCreator=true` -> **PASSED** (`BUILD SUCCESSFUL in 5m 40s`), plus R8 APK installed in-place on `emulator-5554` and smoke-verified (`13-r8-settings.png`, `gfxinfo-optimized.txt`, `meminfo-optimized.txt`, `logcat-optimized-errors.txt`).

## `ACCEPTANCE_TESTS.md` Row-by-Row Status

| ID | Area | Status | Observed Evidence |
|---|---|---|---|
| **R01** | Recovery | **PASS** | Checkpoint history in `.scratch\premium-recovery-git` + `artifacts/IRL-premium-checkpoints.bundle` (`FD3E6ED9...`); rollback APK `artifacts/IRL-2.0-Mascot-Creator.apk` (`59B3432C...`) preserved. In-place upgrade from `IRL-2.0-Mascot-Creator.apk` to new APK preserved `UpgradeKeep` task and skipped onboarding (`artifacts/verification/irl-2.0-t3/upgrade-check.txt`). |
| **R02** | Tracking | **PASS (Automated + Emulator)** | Covered in JVM + Android system integration tests (`AndroidSystemIntegrationTest` incl. real `UsageStats` activity resume) & verified in clean-launch UsageStats / Settings tracking check (`08b-home-light-soft-glass.png`). |
| **R03** | Awareness | **PASS (Automated + Emulator)** | Covered in `NativeNotificationFlowTest` & unit suite (`82/82`), permission-revocation recovery screenshot (`11-usage-access-revoked.png`). |
| **R04** | Tasks | **PASS (Automated + Emulator)** | `NativeNotificationFlowTest` + live `ReadBook` creation & in-progress card (`04-tasks.png`, `04b-new-task-sheet.png`); `TASK_EXPIRY_PATTERN` (`0,30,70,30,70,30,70,30,70,30`) verified in unit/integration checks. Physical vibrator feel pending `P04`. |
| **U01** | Insets | **PASS (Emulator + Compose)** | `IrlNavigationTest` + `01-onboarding.png`, `03-home-scrolled.png`, `04-tasks.png`, `05-ranked.png`, `08-settings-ranks-faq.png`, `08b-home-light-soft-glass.png` confirm zero clipping under gesture/status bars. |
| **U02** | Dock/header | **PASS (Emulator + Compose)** | 3-tab dock (`Home`, `Tasks`, `Ranked`), enlarged 64dp tab height, shared 60dp floating glass header (`0.86f` frosted fill + `rememberGlassRefraction`), elastic + touch glare (`IrlNavigationTest`, `GlassLensTest`, screenshots). |
| **U03** | Home | **PASS (Emulator + Compose)** | Order: `Today`, `Screen time today`, `The last 7 days`, `Moments`; interactive day tap selection (`homeChartTouchSelectsDailyStatAndRecapDismissalPersists` in `IrlNavigationTest`). |
| **U04** | Ranked | **PASS (Emulator + Compose)** | Compact hero card, corner Share button (`05-ranked.png`), no achievements wall on Ranked, `Legacy XP` retained, `9:16` privacy-safe Share preview (`07-rank-share.png`). |
| **U05** | Settings | **PASS (Emulator + Compose)** | Ranks explanation, earlier unlocks, achievements, and expanded FAQ verified (`08-settings-ranks-faq.png`, `dockHasThreeTabsAndSettingsFaqExpands`), Soft Glass / Midnight Glass toggle (`08b-home-light-soft-glass.png`), no unapproved SFX slider. |
| **U06** | Mascot | **PASS (Emulator)** | Onboarding `Step 1 of 7` (`01-onboarding.png`), Home caption clearance above `Today` even at 3 lines (`11-usage-access-revoked.png`, `03-home-scrolled.png`), Tasks inline bubble (`04-tasks.png`). Offline licensed voice recordings remain blocked on creator (`BLOCKERS.md`). |
| **U07** | Widget | **PASS (Emulator)** | Fixed `widgetCategory="0"` -> `home_screen`; `appwidget-dump.txt` lists all 3 IRL providers (`widgetCategory=1`), picker shows `IRL · 3 widgets` (`09-widget-picker.png`, `10-widget-previews.png`), live `DailyWidgetProvider` desktop placement (`12-widget-placed.png`), permission revocation tested (`11-usage-access-revoked.png`). |
| **G01** | Trigger | **PASS (Automated + Code)** | Genuine rank advancement notification + pending reveal persistence tested in unit & instrumentation suites (`IrlNavigationTest`). |
| **G02** | Melt | **PASS (Code + Automated)** | Full below-viewport melt (`FORGE_ENTER_END=1.10f`, `FORGE_MELT_END=3.15f`) + suspense + bottom-up DOF reconstruction (`FORGE_RETURN_END=4.85f`) verified in `RankForgeTest`. Live reveal visual feel pending `P04`. |
| **G03** | Hold | **PASS (Automated + Code)** | `1.50s` (`4.85s..6.35s`) destination silhouette in source metal verified via `RankForgeTest`. |
| **G04** | Plate | **PASS (Automated + Code)** | Edge-first permanent coating (`6.35s..7.75s`) + 8.60s (`FORGE_END`) finish + typography + haptics verified in `RankForgeTest` & `SoundAndRankIntegrityTest`. |
| **G05** | Collection | **PASS (Automated + Emulator)** | All 8 distinct silhouettes & 7 adjacent transitions tested in `RankForgeTest` + `SoundAndRankIntegrityTest` + live Bronze 3D render (`06-forge-3d.png`, `06b-forge-rotated.png`, `05-ranked.png`, `07-rank-share.png`). |
| **G06** | Inspect | **PASS (Emulator + Automated)** | Live 3D swipe rotation verified (`06-forge-3d.png` -> `06b-forge-rotated.png`), protected `.clipToBounds()` viewport, pinch + twist (`detectPinchAndTwist`), `BackHandler`, `Continue`/close, accessibility `customActions` (`RankForgeTest`). |
| **G07** | V8 | **PASS (Emulator + Automated)** | `shader_tint` lighting, touch ripples, lifecycle gyro (`sensorservice-bg.txt` shows acquire/release), 4s magnetic rest, DOF droplets, shared-element exit return verified in `RankForgeTest` + emulator logs. |
| **G08** | Fallback | **PASS (Automated + Code)** | Reduced motion (`SplitFlapTime`, `RankForge` static reveal fallback), API < 33 shader/blur fallbacks, `onSaveInstanceState`/route restoration tested in `IrlNavigationTest`, `GlassLensTest`, `RankForgeTest`. |
| **A01** | Assets | **PASS** | All 9 WAVs (`irl_felt`, `irl_popover`, `irl_clasp`, `irl_unclasp`, `irl_breeze`, `irl_chime`, `irl_upgrade`, `irl_lantern`, `irl_banner`) authentically exported from React Bits Sound Lab with exact SHA-256 hashes & MIT + Commons Clause v1.0 notice (`docs/SOUND_ASSETS.md`), verified by `SoundAndRankIntegrityTest`. `sheet_close` & `text_input` intentionally silent. |
| **A02** | Audio | **PASS (Unit + Integration)** | `DEFAULT_SFX_GAIN = 0.2f`, offline `SoundPool`, OS silent/DND & voice mute respected (`SoundAndRankIntegrityTest`, `NativeNotificationFlowTest`). Physical speaker comfort pending `P04`. |
| **A03** | Haptics | **PASS (Unit + Integration)** | Routine light click (`LocalHapticsEnabled`), 5 non-looping task-expiry pulses (`30ms/70ms`), timeline-synced Forge haptics, system/haptics toggle respected. Real phone vibration feel pending `P04`. |
| **P01** | Build | **PASS** | `82` unit tests, `40` instrumentation tests, `:app:compileReleaseKotlin`, `:app:lintDebug` (`0` errors w/ documented FIR UAST flag), `:app:assembleDebug -PirlOptimizedCreator=true` -> `artifacts/IRL-2.0-Creator.apk` (`E32DE5C3760C711AE0EC3DF32C280855D3431D7AB11B35F5B8B9BFBCE1665CBB`). |
| **P02** | Performance | **PASS (Emulator GPU & Memory); CPU/60-120Hz Physical Pending** | R8 APK on `IRL_API_34`: GPU `50th: 13ms`, `90th/95th/99th: 16ms`; `TOTAL PSS: 37,454 KB` (`Java Heap: 3,884 KB`); `0` IRL logcat errors (vs debug build `97,232 KB` PSS, `24ms` GPU p95). Host WHPX CPU stalls (`129ms` p50) require physical phone confirmation (`P04`). |
| **P03** | Lifecycle | **PASS (Emulator)** | `sensorservice-bg.txt` confirms `RankForge` gyro registers only while active (`+ 02:04:27`, `- 02:04:36`) and releases on exit/background (`0` active IRL sensor connections). Audio/FX scoped to lifecycle. |
| **P04** | Physical | **BLOCKED (Awaiting Creator Consent)** | Creator authorization required before connecting or installing on personal phone. |
| **C01** | Acceptance | **PENDING** | Awaiting creator inspection and explicit approval against `artifacts/IRL-2.0-Creator.apk` (`E32DE5C3...`). |
