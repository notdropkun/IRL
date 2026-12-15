# Verification Evidence

## Verified in Current Session (2026-12-16)
- `.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug` on inherited working tree: **PASSED** (`BUILD SUCCESSFUL in 14s`, exit code 0).
- `.\gradlew.bat :app:lintDebug "-Dlint.use.fir.uast=false" --init-script .scratch\premium-lint.init.gradle` on inherited working tree: **PASSED** (`0 errors, 28 warnings, 3 hints`, `BUILD SUCCESSFUL in 2m 12s`).
- Attached emulator: `emulator-5556` (`IRL_API_34`, Android 14).

## Invalidated / Needs Re-verification
- `artifacts/verification/premium-recovery/p1-*.png` and `widget-verify-*.png` from 2026-12-15 23:47–2026-12-16 00:22 are corrupted UTF-16LE streams from PowerShell `>` redirection (`text/plain; charset=utf-16le`) and cannot serve as visual evidence.
- All `ACCEPTANCE_TESTS.md` rows remain **NOT RUN** for the final T3 delivery until re-verified on the completed APK.
