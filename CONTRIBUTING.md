# Contributing

Contributions that keep IRL offline-first, fast, honest about screen-time data, and free of tracking are welcome.

## Before You Start

1. Read [README.md](README.md) and [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md).
2. Keep the non-negotiables intact:
   - No accounts, ads, analytics, or background network activity. `INTERNET` is used only for the optional, user-initiated update check.
   - Room and DataStore upgrade compatibility for existing installs.
   - Clear distinction between measured, estimated, and missing usage.
   - Creator/testing code strictly inside `app/src/creator/` (`BuildConfig.CREATOR_EDITION`).
3. Keep PRs small and focused on a single fix or improvement.

## Development Setup

- JDK 17+
- Android SDK Platform 37 and Build Tools 36.0.0
- Android 10 (API 29) or newer device or AVD (`IRL_API_34`, Android 14 API 34)

## Checks to Run Locally

```powershell
.\gradlew.bat :app:assembleConsumerDebug :app:assembleCreatorDebug
.\gradlew.bat :app:testConsumerDebugUnitTest :app:testCreatorDebugUnitTest
.\gradlew.bat :app:lintConsumerDebug :app:lintCreatorDebug "-Dlint.use.fir.uast=false" --init-script tools\gradle\premium-lint.init.gradle
```

## Pull Requests

- Describe what changed, why, and how you tested it.
- Include before/after screenshots for UI changes (without personal data).
- Never commit `local.properties`, keystores, passwords, tokens, APKs, or heavy local artifacts.

## Good First Issues

See issues labeled [`good first issue`](https://github.com/notdropkun/IRL/labels/good%20first%20issue) for scoped tasks including:
- Documenting the remaining AGSL lint warning baseline in `docs/TEST_REPORT.md`.
- Adding unit tests for edge-case timezone and DST rollover behavior in `app/src/test/`.
- Improving accessibility labels and talkback descriptions in `app/src/main/java/com/irl/app/ui/`.
