# IRL

**More life. Less scrolling.** IRL is a native Android app for noticing screen time, setting personal goals, and making time for things you want to do.

For IRL 2.0 development, start with the [master specification](docs/IRL_2.0_SPEC.md), [current progress](docs/PROGRESS.md), and [test evidence](docs/TEST_REPORT.md). The [mascot dialogue library](docs/MASCOT_DIALOGUE.md) and [recording workflow](tools/mascot/audio-inbox/README.md) cover the subtitle fallback and approved offline audio imports.

## Project layout

| Folder | Contents |
| --- | --- |
| [app/](app/) | Android source, resources, tests, and Room schemas |
| [gradle/](gradle/) | Gradle wrapper files |
| [docs/](docs/) | Project specification, architecture, privacy policy, and test report |
| [releases/v1/](releases/v1/) | Version 1 APK and public release notes |
| [artifacts/verification/](artifacts/verification/) | Build logs, device test evidence, and emulator verification script |
| [artifacts/meme-preview/](artifacts/meme-preview/) | Image approval sheets and source credits |

## Build and install

Use Android Studio with Android SDK Platform 37.0, Build Tools 36.0.0, and JDK 17 or a compatible newer JDK. IRL runs on Android 10 and later. Open this directory in Android Studio, or set `JAVA_HOME` and `ANDROID_HOME` and run the following commands.

```powershell
.\gradlew.bat :app:assembleDebug
.\gradlew.bat :app:testDebugUnitTest :app:lintDebug
.\gradlew.bat :app:assembleRelease :app:bundleRelease
```

The Creator APK is the debug build at `app/build/outputs/apk/debug/app-debug.apk`. **Creator Tools** appears in Settings on debug builds and uses a separate test balance and preview settings. Release builds omit these tools and use the genuine rewards ledger. Release outputs are unsigned unless you add your own signing configuration. The first build downloads dependencies. The installed app and bundled image packs work offline.

Enable Creator Mode to see awareness diagnostics, post a simulated milestone card, or import a personal ZIP or folder. The simulated card exercises the publication rules without changing real monitoring. The private import accepts JPEG, PNG, and WebP by reaction category. [Image credits and import details](docs/IMAGE_PACKS.md)

Install from Android Studio or run `adb install -r app/build/outputs/apk/debug/app-debug.apk`. The package remains `com.irl.app`. Android can update a prior installation in place when the signing certificates match.

## First launch

Follow Bud’s quick tutorial or skip straight to Home. Replay it any time from **Settings → Replay tutorial**. Grant Usage Access to see measured screen time, and enable notifications if you want reminders and notification tasks. Find these permissions and optional precise alarm access under **Settings → Android access**. Pause monitoring under **Settings → Screen time**.

Use **Home** to see your goals and recent progress, **Tasks** to make or finish a task, and **Rewards** to see completed weekly comparisons or redeem earned XP. The overall card returns after each swipe and updates every five active minutes when Android lets IRL run. The app-awareness card can appear after five confirmed minutes in an app. Swipe it away to hide it until that app reaches its next milestone. The overall card offers **Add task**, then a choice of five, fifteen, or thirty minutes after you submit a title.

See [the project specification](docs/PROJECT_SPEC.md), [architecture](docs/ARCHITECTURE.md), [privacy information](docs/PRIVACY.md), and [image pack inventory](docs/IMAGE_PACKS.md).

## Public APK and updates

Build `:app:assembleRelease` for GitHub distribution. The public build reports its display version independently of Android's numeric `versionCode`. Set `irlGithubRepository` to `owner/repo` in `gradle.properties` or pass it as `-PirlGithubRepository=owner/repo`. **Settings → About IRL → Check for updates** opens that repository's latest published release in the browser. Users can download the APK and confirm the update in Android.

Sign release APKs with the dedicated IRL release key. Use the same key and increase `versionCode` for each published update. Attach the signed APK to the GitHub release. Keep the private key and its password outside version control. [Android signing guide](https://developer.android.com/studio/publish/app-signing)

On the original build PC, the private key is at `%LOCALAPPDATA%\IRL\ReleaseSigning\irl-release.p12`. Its companion `keystore-password.dpapi` is encrypted for the current Windows account on that PC. For migration or recovery, keep a private backup of the keystore and store its password separately in a password manager. The Windows-encrypted password file alone cannot recover the password on another PC.

For public release notes, see [IRL — About the App](<releases/v1/IRL - About the App.txt>).
