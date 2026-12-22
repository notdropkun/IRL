# IRL

**More life. Less scrolling.** IRL is an offline-first native Android app for noticing screen time, setting personal goals, and making time for things you want to do.

No accounts, no ads, no analytics, and no `INTERNET` permission.

## Project layout

| Path | Contents |
| --- | --- |
| [app/](app/) | Android source, product flavors (`consumer`, `creator`), unit & UI tests, and Room schemas |
| [gradle/](gradle/) | Gradle wrapper (`gradlew`, `gradlew.bat`) |
| [assets/](assets/) | Brand assets, licensed font sources, and Sound Lab exports |
| [tools/](tools/) | Mascot dialogue manifest (`tools/mascot/dialogue.json`, used at build time), audio/backup/verification scripts, and Gradle init scripts |
| [releases/](releases/) | Release notes (`v1/`, `v2.0/`) and locally built ready-to-install APKs (APKs are git-ignored; upload via GitHub Releases) |
| [docs/](docs/) | Specs, architecture, privacy, third-party notices, sound/image inventories, and handoff docs |
| [.agents/](.agents/), [.codex/](.codex/) | Project agent skills and role configs |

Build outputs (`app/build/`, `.gradle/`, `.kotlin/`), local config (`local.properties`), and heavy local artifacts (`artifacts/historical/`, `artifacts/verification/`) are excluded via [.gitignore](.gitignore).

## Requirements

- **JDK 17** or newer (Android Studio's bundled JDK works)
- **Android SDK Platform 37**, **Build Tools 36.0.0**, and Android Studio (or command-line tools)
- **Android 10 (API 29)** or later to run the app
- Python 3.10+ only if using scripts in `tools/mascot/` or `tools/audio/`

## Product flavors

One codebase builds two side-by-side editions:

| Flavor | Package ID | App name | Details |
| --- | --- | --- | --- |
| `consumer` | `com.irl.app` | `IRL` | Public build (`CREATOR_EDITION=false`). Excludes `app/src/creator/` (Creator Mode and **Settings → Testing**) from the binary. |
| `creator` | `com.irl.app.creator` | `IRL Creator` | Development build (`CREATOR_EDITION=true`). Includes Creator tools, preview settings, and diagnostics. |

Both flavors currently report `versionCode = 9` and `versionName = "1"`.

## Build and test

Run from the project root in PowerShell (with `JAVA_HOME` and `ANDROID_HOME` set, or `local.properties` pointing to your Android SDK):

```powershell
# Build debug APKs for both flavors
.\gradlew.bat :app:assembleConsumerDebug :app:assembleCreatorDebug

# Run JVM unit tests for both flavors
.\gradlew.bat :app:testConsumerDebugUnitTest :app:testCreatorDebugUnitTest

# Run Android Lint for both flavors (AGP 9.5.3 requires FIR UAST disabled)
.\gradlew.bat :app:lintConsumerDebug :app:lintCreatorDebug "-Dlint.use.fir.uast=false" --init-script tools\gradle\premium-lint.init.gradle

# Build R8-minified release APKs
.\gradlew.bat :app:assembleConsumerRelease :app:assembleCreatorRelease
```

Debug APK outputs:
- Consumer: `app/build/outputs/apk/consumer/debug/app-consumer-debug.apk`
- Creator: `app/build/outputs/apk/creator/debug/app-creator-debug.apk`

Release APK outputs:
- Consumer: `app/build/outputs/apk/consumer/release/app-consumer-release.apk`
- Creator: `app/build/outputs/apk/creator/release/app-creator-release.apk`

Release builds fall back to the local debug signing key unless you supply the release keystore via Gradle properties (`irlReleaseStoreFile`, `irlReleaseStorePassword`, `irlReleaseKeyAlias`, `irlReleaseKeyPassword`) or matching `IRL_RELEASE_*` environment variables. Never commit keystores or passwords.

## Install and run

Install from Android Studio or with `adb`:

```powershell
adb install -r app/build/outputs/apk/consumer/debug/app-consumer-debug.apk
adb install -r app/build/outputs/apk/creator/debug/app-creator-debug.apk
```

On first launch, follow **Rio**'s walkthrough or tap **Skip tutorial** (replay any time from **Settings → Replay tutorial**). Grant **Usage Access** to measure foreground screen time, and **Notifications** for reminders and task timers. Both are under **Settings → Android access**.

Set `irlGithubRepository` to `owner/repo` in `gradle.properties` (or `-PirlGithubRepository=owner/repo`) so **Settings → About IRL → Check for updates** opens your repository's latest GitHub release page.

## Verification status

- **Emulator (`IRL_API_34`, Android 14 API 34):** Debug builds, unit tests, lint, dual-flavor installation, and targeted instrumentation tests pass.
- **Physical device:** Checks on real hardware are **unverified** for the current codebase until tested on a physical phone.

## Documentation

- [Project Specification](docs/PROJECT_SPEC.md) · [IRL 2.0 Spec](docs/IRL_2.0_SPEC.md)
- [Architecture](docs/ARCHITECTURE.md) · [Privacy](docs/PRIVACY.md)
- [Progress](docs/PROGRESS.md) · [Test Report](docs/TEST_REPORT.md)
- [Image Packs](docs/IMAGE_PACKS.md) · [Sound Assets](docs/SOUND_ASSETS.md) · [Mascot Dialogue](docs/MASCOT_DIALOGUE.md)
- [Third-Party Notices](docs/THIRD_PARTY_NOTICES.md) · [Play Policy Review](docs/PLAY_POLICY_REVIEW.md)
- [Backup and Restore](docs/BACKUP_AND_RESTORE.md) · [PC Restore Handoff](docs/IRL_PC_RESTORE_HANDOFF.md)
- [Release Notes (v2.0)](releases/v2.0/IRL-2.0-RELEASE-NOTES.md) · [Release Notes (v1)](<releases/v1/IRL - About the App.txt>)

## License

Original source code is licensed under the [MIT License](LICENSE). Bundled third-party fonts, audio, and images keep their own licenses; see [Third-Party Notices](docs/THIRD_PARTY_NOTICES.md) before redistributing.
