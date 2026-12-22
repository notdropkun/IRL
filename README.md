<div align="center">
  <img src="docs/assets/banner.png" alt="IRL — More life. Less scrolling." width="100%" />

  <p><strong>An offline-first Android app for people who want less phone time — no accounts, no cloud, no tracking.</strong></p>

  <p>
    <a href="https://github.com/notdropkun/IRL/releases/latest">
      <img src="https://img.shields.io/badge/Download-v1.0.0_APK-C8A27A?style=for-the-badge&labelColor=111820&logo=android&logoColor=D2DCE6" alt="Download v1.0.0 APK" />
    </a>
    <img src="https://img.shields.io/badge/Android-10%2B_(API_29)-D2DCE6?style=for-the-badge&labelColor=111820" alt="Android 10+" />
    <img src="https://img.shields.io/badge/Kotlin-2.3.20-D2DCE6?style=for-the-badge&labelColor=111820&logo=kotlin&logoColor=D2DCE6" alt="Kotlin 2.3.20" />
    <img src="https://img.shields.io/badge/Network-None_(Offline)-6EE7B7?style=for-the-badge&labelColor=111820" alt="100% Offline" />
    <a href="LICENSE">
      <img src="https://img.shields.io/badge/License-MIT-D2DCE6?style=for-the-badge&labelColor=111820" alt="MIT License" />
    </a>
  </p>

  <p>
    <a href="#visual-tour">Visual tour</a> ·
    <a href="#how-it-works">How it works</a> ·
    <a href="#quick-start">Quick start</a> ·
    <a href="#features">Features</a> ·
    <a href="#build-from-source">Build</a> ·
    <a href="#security-and-privacy">Security</a>
  </p>
</div>

---

## Why this project

- **Honest measurement:** IRL separates measured foreground time, estimated gaps, and missing history instead of inventing charts or trophies.
- **Built for action, not guilt:** Turn any screen-time reminder directly into a timed 5, 15, or 30-minute real-world task from the notification shade.
- **Private by architecture:** The manifest removes `INTERNET` and `FOREGROUND_SERVICE`. Your data never leaves your phone.
- **Crafted native UI:** Built with Jetpack Compose and AGSL shaders (`Liquid Glass` and `Gravity Forge V8`) with zero cross-platform bloat.

---

## Visual tour

<div align="center">
  <img src="docs/assets/mockups/hero.png" alt="IRL floating device preview" width="88%" />
</div>

<br />

<table>
  <tr>
    <td align="center" width="50%">
      <img src="docs/assets/mockups/dashboard.png" alt="Today Dashboard" width="92%" /><br />
      <sub><strong>Today Dashboard</strong> — Daily screen time, goal ring, and 7-day history that marks missing records honestly.</sub>
    </td>
    <td align="center" width="50%">
      <img src="docs/assets/mockups/tasks.png" alt="Tasks and Timers" width="92%" /><br />
      <sub><strong>Tasks &amp; Timers</strong> — Focused countdown sessions with pause, resume, extend, and reboot-safe recovery.</sub>
    </td>
  </tr>
  <tr>
    <td align="center" width="50%">
      <img src="docs/assets/mockups/ranked.png" alt="Gravity Forge 3D Rank Emblem" width="92%" /><br />
      <sub><strong>Gravity Forge V8</strong> — Eight 3D metallic rank emblems rendered with AGSL shaders and interactive tilt inspection.</sub>
    </td>
    <td align="center" width="50%">
      <img src="docs/assets/mockups/rio.png" alt="Rio Companion and Onboarding" width="92%" /><br />
      <sub><strong>Rio &amp; Onboarding</strong> — Skippable 8-step tour, tinted local interest tiles, and a 100-line offline subtitle library.</sub>
    </td>
  </tr>
</table>

---

## How it works

```mermaid
flowchart LR
    OS["Android OS<br/>UsageStats &amp; Alarms"] --> Platform["Platform Layer<br/>Reconciliation &amp; Policy"]
    Platform --> Data["Local Data<br/>Room &amp; DataStore"]
    Data --> UI["Compose + AGSL UI<br/>Home, Tasks, Ranked"]
    Data --> Widgets["Home Widgets<br/>Tasks &amp; Screen Time"]
    Platform --> Notif["Notifications<br/>5-min cards &amp; RemoteInput"]
```

<div align="center">
  <img src="docs/assets/architecture-map.png" alt="IRL on-device architecture map" width="100%" />
</div>

| Edition / Layer | Source folder | Build output | Storage / transport | Purpose |
| --- | --- | --- | --- | --- |
| `consumer` (`com.irl.app`) | `app/src/main/`, `app/src/consumer/` | `app-consumer-release.apk` | Room + DataStore (offline) | Public release; R8 removes all creator/testing classes |
| `creator` (`com.irl.app.creator`) | `app/src/main/`, `app/src/creator/` | `app-creator-debug.apk` | Room + DataStore (offline) | Dev build with **Settings → Testing**, diagnostics & previews |
| Mascot catalogue | `tools/mascot/dialogue.json` | Packaged into app assets at build | Local JSON | 100 stable subtitle IDs and fallback lines |
| Widgets | `app/src/main/java/com/irl/app/widget/` | Included in both flavors | Room queries | Interactive **Tasks** list and **Screen time today** widgets |

---

## Quick start

**Latest release:** [Download signed `IRL-1.0.0.apk` from Releases](https://github.com/notdropkun/IRL/releases/latest) *(Android 10 / API 29 or newer).*

### What is in the repo

| Item | Included | Notes |
| --- | :---: | --- |
| Full Android source, flavors & Room schemas | ✓ | `app/` |
| Unit & instrumentation test suites | ✓ | `app/src/test*`, `app/src/androidTest*` |
| Docs, specs & architecture diagrams | ✓ | `docs/` |
| Signed release APKs | ✗ | Git-ignored; download from [Releases](https://github.com/notdropkun/IRL/releases/latest) |
| Release signing keystore (`irl-release.p12`) | ✗ | Kept offline outside the repo for security |
| Build caches & local SDK path | ✗ | Regenerated by Gradle and Android Studio |

### Install via ADB

```powershell
# Verify checksum against SHA256SUMS.txt from the release page
Get-FileHash .\IRL-1.0.0.apk -Algorithm SHA256

# Install on a connected Android 10+ device or emulator
adb install -r .\IRL-1.0.0.apk
```

On first launch, follow **Rio**'s walkthrough or tap **Skip tutorial** (replay any time under **Settings → Replay tutorial**). Grant **Usage Access** and **Notifications** under **Settings → Android access** to enable measured screen time and milestone reminders.

---

## Features

### Screen time & dashboard
- **Measured vs. missing:** Excludes lock screens, screen-off intervals, and resolved home launchers so totals reflect active use.
- **7-day history chart:** Draws distinct markers for unavailable days, measured `0m`, and proportional daily bars scaled to your goal.
- **Milestone notifications:** Silent overall card restores after swipe and updates every five active minutes; optional app-awareness cards wait for the next milestone after dismissal.

### Tasks & focus timers
- **RemoteInput task creation:** Start a task straight from a screen-time notification with 5, 15, or 30-minute presets.
- **Persistent timers:** Running timers survive process death and device reboots with their original deadline preserved.
- **Interactive controls:** Complete, pause, resume, extend, edit, or cancel tasks inside the app or from the **Tasks** widget.

### Ranked & Gravity Forge
- **Comparable weekly rewards:** Only complete, comparable weeks earn qualification points — no invented trophies.
- **Eight metallic emblems:** `Bronze` through `IRL Legend`, each with custom multi-stop metallic shading and AGSL molten-metal reveal.
- **Private-by-default sharing:** Export clean `1080×1080` (1:1) or `1080×1920` (9:16) rank cards with no personal usage history attached.

### Companion, audio & polish
- **Rio mascot:** Compact Retro Robot with anchored speech bubbles, four non-repeating movements, and foreground-only subtitle fallback.
- **Offline Sound Lab audio:** Nine subtle UI cues at 20% default gain plus task-expiry haptic pulses that respect silent mode and Do Not Disturb.
- **Dual home-screen widgets:** **Screen time today** ring widget and interactive **Tasks** completion widget.

---

## Build from source

### Requirements
- **JDK 17** or newer
- **Android SDK Platform 37** and **Build Tools 36.0.0**
- **Android 10 (API 29)** or newer for running/testing

### Commands

```powershell
# Debug APKs for both flavors
.\gradlew.bat :app:assembleConsumerDebug :app:assembleCreatorDebug

# JVM unit tests (Consumer: 79, Creator: 83)
.\gradlew.bat :app:testConsumerDebugUnitTest :app:testCreatorDebugUnitTest

# Android Lint (AGP 9.5.3 requires FIR UAST disabled)
.\gradlew.bat :app:lintConsumerDebug :app:lintCreatorDebug "-Dlint.use.fir.uast=false" --init-script tools\gradle\premium-lint.init.gradle

# Minified Consumer release APK
.\gradlew.bat :app:assembleConsumerRelease
```

Release signing reads `IRL_RELEASE_STORE_FILE`, `IRL_RELEASE_STORE_PASSWORD`, `IRL_RELEASE_KEY_ALIAS`, and `IRL_RELEASE_KEY_PASSWORD` from environment variables (or matching `irlRelease*` Gradle properties). Set `irlGithubRepository=owner/repo` in `gradle.properties` to configure **Settings → About IRL → Check for updates**.

---

## Security and privacy

- **Zero network access:** `INTERNET` and `FOREGROUND_SERVICE` are explicitly removed in [AndroidManifest.xml](app/src/main/AndroidManifest.xml).
- **Local storage only:** Screen-time records, tasks, ranks, and settings live in Room and DataStore with `android:allowBackup="false"`.
- **Consumer binary isolation:** `creator` tools stay in `app/src/creator/` and are excluded from `consumer` releases (verified in CI against `mapping.txt`).
- **User data control:** Export a local JSON backup or erase all data anytime from **Settings → Privacy and data**.
- **Verify downloads:** Check release APKs against `SHA256SUMS.txt` and certificate SHA-256 `9ca6323e4a57d7b052c3a1a425f4024f9fe155682d34ad9940a41f06c3ceae66`.
- **Report vulnerabilities:** See [SECURITY.md](SECURITY.md) for private reporting details.

---

## Project structure

```text
IRL/
├── .github/                  # CI, CodeQL, Dependabot, issue templates, social preview
├── app/
│   ├── schemas/              # Room database schema history
│   └── src/
│       ├── main/             # Shared Kotlin, Compose, AGSL, Room, widgets & assets
│       ├── consumer/         # Public edition stubs (no creator code)
│       ├── creator/          # Dev/testing tools (excluded from consumer)
│       ├── test/             # Shared JVM unit tests
│       ├── testCreator/      # Creator-only JVM unit tests
│       ├── androidTest/      # Shared instrumentation tests
│       └── androidTestCreator/
├── assets/                   # Brand SVGs, licensed font sources & Sound Lab exports
├── docs/                     # Specs, architecture, privacy, notices & visual assets
├── gradle/                   # Gradle wrapper (9.6.0)
├── releases/                 # Release notes (APKs stay local / in GitHub Releases)
├── tools/                    # Mascot dialogue manifest, Gradle init & helper scripts
├── CHANGELOG.md
├── CONTRIBUTING.md
├── LICENSE
├── SECURITY.md
└── README.md
```

---

## Documentation

| Document | Purpose |
| --- | --- |
| [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) | App layers, data ownership, and package boundaries |
| [docs/PROJECT_SPEC.md](docs/PROJECT_SPEC.md) · [docs/IRL_2.0_SPEC.md](docs/IRL_2.0_SPEC.md) | Product requirements and IRL 2.0 specification |
| [docs/PRIVACY.md](docs/PRIVACY.md) · [docs/PLAY_POLICY_REVIEW.md](docs/PLAY_POLICY_REVIEW.md) | Privacy model and Play policy review notes |
| [docs/THIRD_PARTY_NOTICES.md](docs/THIRD_PARTY_NOTICES.md) | Full licenses for bundled fonts, audio, and artwork |
| [docs/IMAGE_PACKS.md](docs/IMAGE_PACKS.md) · [docs/SOUND_ASSETS.md](docs/SOUND_ASSETS.md) | Media credits, audio hashes, and provenance |
| [docs/MASCOT_DIALOGUE.md](docs/MASCOT_DIALOGUE.md) | 100-line Rio subtitle library and import guide |
| [docs/TEST_REPORT.md](docs/TEST_REPORT.md) · [docs/PROGRESS.md](docs/PROGRESS.md) | Verification history and milestone log |
| [docs/BUILDING.md](docs/BUILDING.md) · [docs/BACKUP_AND_RESTORE.md](docs/BACKUP_AND_RESTORE.md) | Build, signing, lint, and backup/restore guides |
| [CHANGELOG.md](CHANGELOG.md) | Release history |

---

## Troubleshooting

| Problem | Fix |
| --- | --- |
| Screen time shows `—` instead of a number | Grant **Usage Access** under **Settings → Android access**, then return to Home. |
| Notifications do not appear | Enable notifications for IRL in Android Settings and check battery optimization. |
| Gradle lint fails with FIR UAST error on AGP 9.5.3 | Pass `"-Dlint.use.fir.uast=false" --init-script tools\gradle\premium-lint.init.gradle`. |
| Android 15 emulator captures look black | Use the Android 14 (API 34) emulator (`IRL_API_34`) for visual verification. |
| Update fails with "App not installed" | Match the package (`com.irl.app`) and signing certificate of the installed version. |

---

## Contributing

Contributions are welcome. Read [CONTRIBUTING.md](CONTRIBUTING.md) and check open issues labeled `good first issue`.

## Verification status

- **Emulator (`IRL_API_34` / `IRL_Pixel7_API_34`, Android 14 API 34):** Unit tests (79 Consumer / 83 Creator), debug/release builds, R8 creator exclusion, and visual captures verified.
- **Physical device:** Checks on real hardware are **unverified** for the `1.0.0` release build until tested on a physical phone.

## License

Original source code is licensed under the [MIT License](LICENSE). Bundled third-party fonts (`Space Grotesk`, `Manrope` under SIL OFL 1.1), Sound Lab audio (MIT + Commons Clause v1.0, in-app use only), and reaction images retain their own licenses. See [docs/THIRD_PARTY_NOTICES.md](docs/THIRD_PARTY_NOTICES.md) before redistributing.
