# Next Action

1. Complete `:app:connectedDebugAndroidTest` on `emulator-5556` (`IRL_API_34`).
2. Run `:app:lintDebug "-Dlint.use.fir.uast=false" --init-script .scratch\premium-lint.init.gradle` and `:app:compileReleaseKotlin`.
3. Capture valid PNG screenshots via `adb shell screencap -p` + `adb pull` for Home (Midnight/Soft Glass + selected day + caption), Tasks, Ranked, Share card, Gravity Forge, Settings/FAQ, and Launcher widgets (`U07`).
4. Profile `gfxinfo` frame timings and verify in-place upgrade from `artifacts/IRL-2.0-Mascot-Creator.apk`.
5. Package Creator APK in `artifacts/`, compute full SHA-256, update `CREATOR_ACCEPTANCE.md` and `VERIFICATION.md`.
