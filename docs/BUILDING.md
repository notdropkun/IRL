# Building IRL

Run everything from the repository root.

## Requirements

- JDK 17 or newer. Android Studio's bundled JDK works.
- Android SDK Platform 37 and Build Tools 36.0.0.
- Android Studio, or the Android command line tools.
- Python 3.10 or newer only if you run the scripts under `tools/`.
- Android 10 (API 29) or newer to run the app.

Point the build at your SDK with `ANDROID_HOME`, or with a `local.properties` file in the project root:

    sdk.dir=/path/to/Android/Sdk

`local.properties` is git-ignored and should stay that way.

## The wrapper

`gradlew` is the wrapper for macOS and Linux, `gradlew.bat` for Windows. The commands below use `./gradlew`; on Windows run `.\gradlew.bat` with the same task names.

## Build the debug APKs

    ./gradlew :app:assembleConsumerDebug :app:assembleCreatorDebug

Output:

- Consumer: `app/build/outputs/apk/consumer/debug/app-consumer-debug.apk`
- Creator: `app/build/outputs/apk/creator/debug/app-creator-debug.apk`

## Run the unit tests

    ./gradlew :app:testConsumerDebugUnitTest :app:testCreatorDebugUnitTest

## Run lint

Android Gradle Plugin 9.5.3 needs the FIR UAST detector disabled for this build:

    ./gradlew :app:lintConsumerDebug :app:lintCreatorDebug "-Dlint.use.fir.uast=false" --init-script tools/gradle/premium-lint.init.gradle

## Build the release APKs

    ./gradlew :app:assembleConsumerRelease :app:assembleCreatorRelease

Output:

- Consumer: `app/build/outputs/apk/consumer/release/app-consumer-release.apk`
- Creator: `app/build/outputs/apk/creator/release/app-creator-release.apk`

Release builds fall back to the local debug signing key unless you supply a keystore through the Gradle properties `irlReleaseStoreFile`, `irlReleaseStorePassword`, `irlReleaseKeyAlias` and `irlReleaseKeyPassword`, or the matching `IRL_RELEASE_*` environment variables. Never commit a keystore or its passwords.

## Install on a device

    adb install -r app/build/outputs/apk/consumer/debug/app-consumer-debug.apk
    adb install -r app/build/outputs/apk/creator/debug/app-creator-debug.apk

On first launch, follow Rio's walkthrough or tap Skip tutorial, then grant Usage Access under Settings, Android access. Notifications are needed for reminders and task timers.

## The two editions

One codebase builds both. The `consumer` edition is the public app. The `creator` edition is a development build with Creator Mode, the in-app Testing panel and diagnostics, and it lives behind `app/src/creator/`.

## Optional Gradle properties

- `irlGithubRepository=owner/repo` (or `-PirlGithubRepository=owner/repo`) makes Settings, About IRL, Check for updates open that repository's latest GitHub release page.
- `irlOptimizedCreator=true` builds a performance-representative Creator APK: the Creator sources stay, but the debuggable flag is off and R8 with resource shrinking is on.

## Verification status

Debug builds, unit tests, lint, dual-edition installation and targeted instrumentation tests pass on an Android 14 (API 34) emulator. Physical device checks are unverified for the current codebase.

## Schema changes

Exported Room schemas live in `app/schemas`. For a schema change, raise the database version, add an explicit or automatic migration, and test the migration from the previous released schema.
