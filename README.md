<div align="center">
  <a href="https://github.com/notdropkun/IRL/releases/latest">
    <img src="docs/assets/banner.png" alt="IRL — More life. Less scrolling." width="100%" />
  </a>

  <br /><br />

  <p>
    <strong>An offline-first Android wellbeing app for people who want less phone time —<br />no accounts, no cloud, no ads, no tracking. The only network call is an update check you start yourself.</strong>
  </p>

  <p>
    <a href="https://github.com/notdropkun/IRL/releases/download/v1.0.6/IRL-1.0.6.apk">
      <img src="https://img.shields.io/badge/Download-IRL--1.0.6.apk-D97245?style=for-the-badge&labelColor=0E1318&logo=android&logoColor=DCE5EE" alt="Download IRL-1.0.6.apk" />
    </a>
    <a href="https://github.com/notdropkun/IRL/releases/latest">
      <img src="https://img.shields.io/badge/Release-v1.0.6-E8AE74?style=for-the-badge&labelColor=0E1318" alt="Release v1.0.6" />
    </a>
    <img src="https://img.shields.io/badge/Android-10%2B_(API_29)-DCE5EE?style=for-the-badge&labelColor=0E1318" alt="Android 10+" />
    <img src="https://img.shields.io/badge/Network-Offline_by_default-6EE7B7?style=for-the-badge&labelColor=0E1318" alt="Offline by default" />
    <a href="LICENSE">
      <img src="https://img.shields.io/badge/License-MIT-DCE5EE?style=for-the-badge&labelColor=0E1318" alt="MIT License" />
    </a>
  </p>

  <p>
    <a href="#visual-tour">Visual Tour</a> &nbsp;&middot;&nbsp;
    <a href="#bento-overview">Overview</a> &nbsp;&middot;&nbsp;
    <a href="#poster-stamp-identity">Brand</a> &nbsp;&middot;&nbsp;
    <a href="#quick-start">Download APK</a> &nbsp;&middot;&nbsp;
    <a href="#architecture">Architecture</a> &nbsp;&middot;&nbsp;
    <a href="#security-and-privacy">Privacy</a> &nbsp;&middot;&nbsp;
    <a href="#build-from-source">Build</a>
  </p>
</div>

<br />

<div align="center">
  <img src="docs/assets/mockups/hero.png" alt="IRL floating device preview with Poster Stamp identity" width="92%" />
</div>

---

## Bento Overview

<table>
  <tr>
    <td width="50%" valign="top">
      <h3>01 &nbsp;&middot;&nbsp; Honest Measurement</h3>
      Separates measured foreground app time, estimated gaps, and missing history across <strong>Today</strong>, <strong>The last 7 days</strong>, and your <strong>24-hour Rhythm</strong> — excluding launchers, lock screens, and screen-off intervals.
    </td>
    <td width="50%" valign="top">
      <h3>02 &nbsp;&middot;&nbsp; Phone Gate &amp; Reels Companion</h3>
      Blurred unlock prompt (<code>CAL</code>, <code>MSG</code>, <code>URG</code>, <code>ENT</code>, <code>CST</code>), edge-snapping <strong>Dynamic Island</strong> pill with live Rio mascot fatigue, and a configurable Reels/Shorts counter.
    </td>
  </tr>
  <tr>
    <td width="50%" valign="top">
      <h3>03 &nbsp;&middot;&nbsp; 5 Native Home Widgets</h3>
      Includes the 10-week <strong>Screen Time Heatmap</strong>, modular <strong>Magic Bento (Today &amp; Tasks)</strong> card, interactive <strong>Tasks</strong> checklist, <strong>Screen time today</strong>, and <strong>Estimated time reclaimed</strong>.
    </td>
    <td width="50%" valign="top">
      <h3>04 &nbsp;&middot;&nbsp; Private by Architecture</h3>
      Removes <code>FOREGROUND_SERVICE</code> in the manifest, sets <code>android:allowBackup="false"</code>, and stores everything locally in Room v4, DataStore, and scoped prefs. <code>INTERNET</code> exists only for the optional update check.
    </td>
  </tr>
</table>

---

## Visual Tour

<table>
  <tr>
    <td align="center" width="50%">
      <img src="docs/assets/mockups/dashboard.png" alt="Today Dashboard and Daily XP" width="96%" /><br />
      <sub><strong>Today &amp; Daily XP</strong> &mdash; Measured screen time, 7-day bars, <code>&plusmn;10 XP/hr</code> daily net XP, and opt-out <em>IRL Moments</em>.</sub>
    </td>
    <td align="center" width="50%">
      <img src="docs/assets/mockups/phonegate.png" alt="Phone Gate, Dynamic Island and Reels Guard" width="96%" /><br />
      <sub><strong>Phone Gate &amp; Dynamic Island</strong> &mdash; Translucent unlock prompt, movable timer pill, and stackable Reels uses.</sub>
    </td>
  </tr>
  <tr>
    <td align="center" width="50%">
      <img src="docs/assets/mockups/widgets.png" alt="Screen Time Heatmap and Magic Bento Widgets" width="96%" /><br />
      <sub><strong>Heatmap &amp; Magic Bento Widgets</strong> &mdash; 70-day goal-relative heat matrix, Bento Today + Tasks card, and classic Tasks list.</sub>
    </td>
    <td align="center" width="50%">
      <img src="docs/assets/mockups/spaces_ranked.png" alt="Spaces, Anchors and Gravity Forge V8" width="96%" /><br />
      <sub><strong>Spaces, Anchors &amp; Forge V8</strong> &mdash; 24-hour rhythm strip, offline QR/NFC physical anchors, and 8 AGSL rank emblems.</sub>
    </td>
  </tr>
</table>

---

## Poster Stamp Identity

IRL `v1.0.1` introduces the **Poster Stamp** brutalist geometric mark across all native Android adaptive launcher aliases (`Default`, `Alternate`, `Dusk`, and Material You `Monochrome`).

<div align="center">
  <img src="docs/assets/brand-poster-stamp.png" alt="IRL Poster Stamp Logo Suite" width="100%" />
</div>

| Variant | File | Surface Role |
| --- | --- | --- |
| **Light Primary** | [`irl-poster-stamp-light.svg`](assets/brand/poster-stamp/irl-poster-stamp-light.svg) | Default launcher & light brand plate (`#DCE5EE` / `#0E1318` / `#D97245`) |
| **Obsidian Dark** | [`irl-poster-stamp-dark.svg`](assets/brand/poster-stamp/irl-poster-stamp-dark.svg) | Alternate launcher & dark surfaces (`#0E1318` / `#E7EDF4` / `#D97245`) |
| **Dusk Slate** | [`irl-poster-stamp-dusk.svg`](assets/brand/poster-stamp/irl-poster-stamp-dusk.svg) | Dusk launcher & warm amber accent (`#1C2130` / `#E6EEF6` / `#E8AE74`) |
| **Monochrome** | [`irl-poster-stamp-monochrome.svg`](assets/brand/poster-stamp/irl-poster-stamp-monochrome.svg) | Android themed adaptive icon (`Monochrome`) |
| **Transparent** | [`irl-poster-stamp-transparent.svg`](assets/brand/poster-stamp/irl-poster-stamp-transparent.svg) | Transparent vector lockup for dark/light overlays |

---

## Quick Start

**Direct APK:** [`IRL-1.0.6.apk`](https://github.com/notdropkun/IRL/releases/download/v1.0.6/IRL-1.0.6.apk) &nbsp;&middot;&nbsp; **SHA-256:** `812b6033ac23b7268ac02cc9b46ee3d9b35b7bf7df57b5cd55e6ada2d899b4d0` &nbsp;&middot;&nbsp; **GitHub Releases:** [`v1.0.6`](https://github.com/notdropkun/IRL/releases/latest)

### Verify & Install via ADB (Android 10 / API 29+)

```powershell
# 1. Verify the downloaded APK
Get-FileHash .\IRL-1.0.6.apk -Algorithm SHA256
# Expected: 812b6033ac23b7268ac02cc9b46ee3d9b35b7bf7df57b5cd55e6ada2d899b4d0

# 2. Install on a connected Android 10+ device or emulator
adb install -r .\IRL-1.0.6.apk
```

On first launch, IRL opens with a `560ms` optical aperture reveal followed by **Rio**'s 9-step interactive tour (or tap **Skip tutorial**). Grant **Usage Access** and **Notifications** under **Settings &rarr; Android access** for measured screen time and milestone reminders. **Phone Gate** and **Reels** also surface their optional Accessibility and Display over other apps settings there.

---

## Architecture

```mermaid
flowchart LR
    OS["Android OS: UsageStats, Scoped Accessibility, CameraX/NFC"] --> Platform["Platform Layer: Reconciliation, Radar, Phone Gate & Reels"]
    Platform --> Data["Local Data: Room v4, DataStore & Scoped Prefs"]
    Data --> UI["Compose + AGSL UI: Home, Tasks, Spaces, Ranked"]
    Data --> Widgets["5 Home Widgets: Heatmap, Bento, Tasks, Daily, Weekly"]
    Platform --> Notif["Notifications: 5-min Cards, RemoteInput & Tiles"]
```

<div align="center">
  <img src="docs/assets/architecture-map.png" alt="IRL On-Device Architecture Map" width="100%" />
</div>

| Edition / Layer | Source Folder | Build Output | Purpose |
| --- | --- | --- | --- |
| `consumer` (`dev.notdropkun.irl`) | `app/src/main/`, `app/src/consumer/` | [`IRL-1.0.6.apk`](https://github.com/notdropkun/IRL/releases/download/v1.0.6/IRL-1.0.6.apk) | Public release; R8 strips all creator/testing classes |
| `creator` (`dev.notdropkun.irl.creator`) | `app/src/main/`, `app/src/creator/` | `app-creator-debug.apk` | Dev build with **Settings &rarr; Testing**, diagnostics &amp; previews |
| Mascot Catalogue | `tools/mascot/dialogue.json` | Packaged at build time | 104 stable subtitle cues and fallback poses |
| Widgets & Tiles | `app/src/main/java/com/irl/app/widget/`, `platform/` | Included in both flavors | Heatmap, Magic Bento, Tasks, Daily, Weekly &amp; Space QS tile |

---

## Feature Highlights

<details>
<summary><strong>Screen Time, Tasks &amp; Daily XP</strong> &mdash; honest foreground totals, persistent timers, and daily qualification</summary>

- **Honest foreground accounting:** Excludes lock screens, screen-off periods, and resolved home launchers. Distinguishes measured totals, estimated gaps, and missing history.
- **Persistent focus timers:** Create tasks with 5, 15, or 30-minute presets (in-app or via notification `RemoteInput`). Deadlines survive process death and device reboots.
- **Daily Screen-Time XP (`Today` vs `Yesterday`):** Complete consecutive calendar days in the same time zone earn `+10 XP/hr` saved or lose `-10 XP/hr` added (capped at `&plusmn;100 XP/day`; `50 net XP = 1 rank point`). Last-7-day XP gained/lost appears on **Home** and **Ranked**.
- **Gravity Forge V8 &amp; IRL Wrapped:** Eight 3D metallic emblems (`Bronze` to `IRL Legend`) rendered with AGSL shaders, plus local `1:1` / `9:16` share cards with exact screen time hidden by default.

</details>

<details>
<summary><strong>Phone Gate, Dynamic Island &amp; Reels</strong> &mdash; intentional unlocks and stackable daily uses</summary>

- **Phone Gate on unlock:** A full-screen overlay card (no separate app/activity) prompts for intent in one tap (`Calling` 5m, `Messages` 3m, `Urgent` 10m, `Entertainment` 2m, or custom 5m) and launches a movable, edge-snapping **Dynamic Island** pill over any app. At zero, **Yes** closes out or **No** adds 5 minutes.
- **Reels Guard &amp; Dynamic Island Rio:** Tracks dedicated Reels, Shorts, Facebook Reels, and Snapchat Spotlight viewers (never home feeds), shows progressive Rio fatigue inside the floating pill (`Fresh`, `Tired`, `Strained`, `Burnt out`), pauses media at the cap, and records local discipline penalties if you continue scrolling.
- **Opt-out smart defaults:** Habit Radar, Bedtime nudge (`23:30–06:30`), Loop awareness, Notification images, Task follow-ups, Daily Recap, and IRL Moments start ON by default, with a `4h` daily screen-time goal, and can be disabled individually in Settings.

</details>

<details>
<summary><strong>Spaces, Physical Anchors &amp; 5 Widgets</strong> &mdash; context rituals and home-screen surfaces</summary>

- **Spaces &amp; 24h Rhythm:** Switch between `Default`, `Deep Focus`, `Learning`, and `Wind Down` from the **Spaces** tab, Quick Settings tile, or app shortcuts, paired with a local 24-hour rhythm strip.
- **Offline QR &amp; NFC Anchors:** Bind `irl://anchor/&lt;uuid&gt;` tags to physical places via CameraX + ZXing Core or NFC (`android:required="false"`).
- **Five Home Widgets:** **Screen time heatmap** (70-day Mon–Sun grid), **Bento &middot; Today &amp; Tasks**, **Tasks** (quick check-off + `+`), **Screen time today**, and **Estimated time reclaimed**.
- **Rio &amp; Sound Lab:** Compact Retro Robot with 5 unlockable finishes (`Classic`, `Sage Visor`, `Desk Lamp`, `Starlight`, `Legend Halo`) and 9 subtle offline UI sounds at 20% default gain.

</details>

---

## Security and Privacy

- **One optional network call:** `INTERNET` is declared for a single user-initiated check in **Settings &rarr; About &rarr; Check for updates**. It reads GitHub's public releases API, downloads the APK when a newer version exists, and hands it to Android's installer, which needs the "install unknown apps" permission (`REQUEST_INSTALL_PACKAGES`). Nothing is uploaded and no usage data leaves the device. `FOREGROUND_SERVICE` is still removed in [`AndroidManifest.xml`](app/src/main/AndroidManifest.xml).
- **Scoped Accessibility service:** `IrlAccessibilityService` inspects only window changes, package names, scroll direction, view-id resource names, and class names for Phone Gate and dedicated Reels viewers &mdash; never screen text, messages, keystrokes, or content.
- **Local-only storage &amp; export:** All Room, DataStore, and preference records stay on-device with `android:allowBackup="false"`. Export JSON or wipe all local data anytime in **Settings &rarr; Privacy and data**.
- **Consumer flavor isolation:** `app/src/creator/` tools are excluded from `consumer` releases (verified in R8 `mapping.txt`).
- **Verify APK authenticity:** Signed with V2 certificate SHA-256 `9ca6323e4a57d7b052c3a1a425f4024f9fe155682d34ad9940a41f06c3ceae66`. See [`SECURITY.md`](SECURITY.md) for responsible disclosure.

---

## Build from Source

Requires **JDK 17+**, **Android SDK Platform 37**, and **Build Tools 36.0.0**.

```powershell
# Debug APKs for both flavors
.\gradlew.bat :app:assembleConsumerDebug :app:assembleCreatorDebug --no-daemon

# JVM unit tests (Consumer: 124, Creator: 128)
.\gradlew.bat :app:testConsumerDebugUnitTest :app:testCreatorDebugUnitTest --no-daemon

# Android Lint (AGP 9.5.3 requires FIR UAST disabled)
.\gradlew.bat :app:lintConsumerDebug :app:lintCreatorDebug "-Dlint.use.fir.uast=false" --init-script tools\gradle\premium-lint.init.gradle --no-daemon

# Minified Consumer release APK & R8 Path A check
.\gradlew.bat :app:assembleConsumerRelease :app:analyzeConsumerReleaseR8Config --no-daemon
```

Release signing reads `IRL_RELEASE_STORE_FILE`, `IRL_RELEASE_STORE_PASSWORD`, `IRL_RELEASE_KEY_ALIAS`, and `IRL_RELEASE_KEY_PASSWORD` from environment variables or matching `irlRelease*` Gradle properties.

---

## Project Structure &amp; Docs

```text
IRL/
├── .github/                  # CI, CodeQL, Dependabot, templates & social preview
├── app/
│   ├── schemas/              # Room schema history (v1..v4)
│   └── src/
│       ├── main/             # Kotlin, Compose, AGSL, Room, widgets & adaptive icons
│       ├── consumer/         # Public edition stubs (no creator code)
│       ├── creator/          # Dev/testing tools (excluded from consumer)
│       ├── test*/            # JVM unit tests (124 consumer / 128 creator)
│       └── androidTest*/     # Instrumentation suites
├── assets/                   # Poster Stamp brand SVGs & font license texts
├── docs/                     # Architecture, privacy, specs, test report & assets
├── releases/                 # Historical release notes and SHA-256 checksums
├── tools/                    # Mascot dialogue manifest & Gradle init scripts
├── CHANGELOG.md · CONTRIBUTING.md · LICENSE · SECURITY.md
```

| Document | Purpose |
| --- | --- |
| [`docs/ARCHITECTURE.md`](docs/ARCHITECTURE.md) | App layers, Room v4 migrations, and platform boundaries |
| [`docs/PRIVACY.md`](docs/PRIVACY.md) &middot; [`docs/PLAY_POLICY_REVIEW.md`](docs/PLAY_POLICY_REVIEW.md) | Privacy model and Play policy alignment |
| [`docs/THIRD_PARTY_NOTICES.md`](docs/THIRD_PARTY_NOTICES.md) &middot; [`docs/IMAGE_PACKS.md`](docs/IMAGE_PACKS.md) | Font, Sound Lab, and bundled image licenses |
| [`docs/TEST_REPORT.md`](docs/TEST_REPORT.md) &middot; [`docs/PROGRESS.md`](docs/PROGRESS.md) | Verification suites and milestone history |
| [`CHANGELOG.md`](CHANGELOG.md) &middot; [`docs/BUILDING.md`](docs/BUILDING.md) | Release notes and build instructions |

---

## License

Original source code is licensed under the [MIT License](LICENSE). Bundled fonts (`Bricolage Grotesque`, `Space Grotesk`, `Manrope`, `Inter` under SIL OFL 1.1), Sound Lab UI cues (MIT + Commons Clause v1.0, in-app playback only), and reaction images retain their respective licenses in [`docs/THIRD_PARTY_NOTICES.md`](docs/THIRD_PARTY_NOTICES.md).
