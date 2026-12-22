# IRL recovery notes

## Recovered baseline

Recovery began on Windows 11 on 2026-12-06. The ZIP `IRL-backup-2026-12-05.zip` in the neighboring `AI` directory passed its archive integrity check. All 247 archived files matched the restored copies byte for byte before recovery edits. The restored directory has the source snapshot and release artifacts. Git is available on this machine, and the snapshot has no Git history.

- **Version.** Internal version 1.4.0, public v1 with manifest display version `1`, versionCode `8`, and package `com.irl.app`. Min SDK 29, compile and target SDK 37, AGP 9.5.3, and Gradle Wrapper 9.6.0.
- **Product.** Native Kotlin and Compose with offline Room and DataStore persistence. Keep the current design and privacy model, comparable weekly rewards, and the distinction between measured, estimated, and missing usage.
- **Notifications.** The overall card silently returns after every valid swipe and updates at measured five-minute milestones. A brief heads-up can post on a separate channel. A dismissed app card waits for its next milestone. RemoteInput creates a draft with 5/15/30-minute presets. Running timers restore with their original deadlines. Elapsed cards are dismissible, with optional follow-ups governed separately.
- **Creator and images.** Debug includes isolated Creator Tools, diagnostics, private imports, and simulated rewards. Public release uses real settings and rewards. Version 1.4.0 uses measured context in Chaotic copy and bundles 15 approved memes plus five professional illustrations with the existing pack unlock.

Start with [AGENTS.md](../AGENTS.md) and [README.md](../README.md). Consult the [specification](PROJECT_SPEC.md), [progress](PROGRESS.md), [architecture](ARCHITECTURE.md), [test report](TEST_REPORT.md), [image inventory](IMAGE_PACKS.md), and [privacy policy](PRIVACY.md). The archived 1.4.0 checks passed 51 JVM tests, reported zero lint errors and nine warnings, and decoded all 20 notification images on Android 14. The Android 14 runs are historical evidence from before the Windows restore.

## Chat and skills

The previous IRL chat did not appear in active or archived Codex or ChatGPT history visible to this session. The signed-in Codex Cloud task list was empty. The source, backup, and project records supplied the recovered context. See [backup and restore](BACKUP_AND_RESTORE.md) for account and archive details.

All eight bundled project skills were discovered. Five official Google skills were added under `.agents/skills`. The custom IRL skill now points at the current docs and reflects the removal of app-level Quiet Hours. See [SKILLS.md](SKILLS.md) for exact names, installation sources, and plugin inventory. ECC Universal 2.2.3 had no detected installation on this machine. Its broad Codex sync adds capabilities beyond this restore, so the earlier timed-out install was left unretried.

## Public release signing

The backup includes [the signed public v1 APK](../releases/v1/IRL-v1.apk). Android Build Tools verified its signature and reported signer SHA-256 `3e03b9683a5c4d4f27457df5337a0963e1e3d8b7bc804781522c96704476a2d7`. Neither `irl-release.p12` nor `keystore-password.dpapi` was present at `%LOCALAPPDATA%\IRL\ReleaseSigning`. The key is excluded from the project archive. An in-place public update requires the original private key and its password from a separate secure backup.

## Windows toolchain

Android Studio Rabbit 2 Patch 3 was installed for the Windows user with its bundled JDK 25.0.4.1. `JAVA_HOME` points at the Studio JDK. `ANDROID_HOME` and the ignored `local.properties` point at `%LOCALAPPDATA%\Android\Sdk`. New shells inherit the SDK tool entries on the user PATH. The SDK has Platform 37.0 revision 2, Build Tools 36.0.0, ADB 37.0.3, and Android Emulator 37.3.10. The emulator reports that WHPX is installed and usable. Git 2.56.1 and Python 3.15.2 were already present.

The dedicated `IRL_API_34` virtual device booted with WHPX and ADB confirmed Android 14, API 34, and completion of Android startup. The verification instance was shut down after the boot check. No physical device was attached during recovery.

## Fresh verification

- `:app:assembleDebug` produced the signed debug APK at the then-current `app/build/outputs/apk/debug/app-debug.apk` using the local Android debug signer. (Since the 2026-12-16 flavor split, debug output lives at `app/build/outputs/apk/consumer/debug/` and `app/build/outputs/apk/creator/debug/`, and the root `assembleDebug` task no longer exists.)
- `:app:testDebugUnitTest` passed 51 tests across eight suites, with zero failures, errors, or skips.
- `:app:lintDebug` passed with zero errors and nine warnings. The first run flagged the unescaped Windows drive-letter colon in the newly generated `local.properties`. The drive letter was escaped and the lint analysis was forced to run again to replace Gradle’s cached report. [Successful baseline log](../artifacts/verification/windows-11-restore/baseline.log) · [Initial run log](../artifacts/verification/windows-11-restore/initial-baseline.log)
