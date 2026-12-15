# Current State

Last updated: 2026-12-16 00:35 IST (Phase 0 reconciliation)

## Repository & Git
- Workspace: `C:\Users\Teseract\OneDrive\Documents\IRL`
- Git directory: `.scratch\premium-recovery-git` (no `.git` at root)
- Branch: `master`, HEAD: `d4c3f0c` ("Fix widget providers excluded from launcher picker")
- Prior checkpoint: `0859fca` ("Adopt master checkpoint and T3 handoff package as recovery baseline")
- Recovery bundle: `artifacts/IRL-premium-checkpoints.bundle`

## Uncommitted Working Tree (Inherited from Interrupted OpenCode Session)
The previous run (`ordinal:5`) began Phase 1 and Phase 2 and stopped on a provider usage limit:
- New files: `IrlChrome.kt`, `RankEmblems.kt`, `RankForge.kt`, `RankForgeTest.kt`
- Modified UI/tests: `IrlApp.kt`, `IrlDesign.kt`, `GlassLens.kt`, `HomeScreen.kt`, `TasksScreen.kt`, `RewardsScreen.kt`, `SettingsScreen.kt`, `DailyRecap.kt`, `MascotCompanion.kt`, `NotificationPreviews.kt`, `RankShareCard.kt`, `RankedCelebration.kt`, `IrlNavigationTest.kt`, `WidgetAndroidTest.kt`
- Build status verified locally: `.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug` PASSED (0 errors).

## Attached Device
- `emulator-5556` (`IRL_API_34`, Android 14 / SDK 34, `emu64x`) is connected.
- Note: `artifacts/verification/premium-recovery/p1-*.png` and `widget-verify-*.png` created in the prior session were corrupted by PowerShell `>` UTF-16LE redirection and must be re-captured via `adb shell screencap -p` + `adb pull`.
