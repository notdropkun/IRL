# IRL — Full PC Format, Backup & AI Agent Restore Handoff

**Created:** 2026-12-16  
**Project:** IRL (In Real Life) — *"More life. Less scrolling."*  
**Purpose:** Give this file to a fresh PC / new AI coding agent after formatting Windows so it immediately understands the entire project, toolchain, build variants, signing state, and exact resume point.

---

## 1. What Was Backed Up & What Else to Copy Before Formatting

### Already Included in `IRL-backup-2026-12-16-193057.zip` (`%USERPROFILE%\Downloads\IRL-Backup\`)
- **Backup SHA-256:** `53A15A1170F16A6B3EAFA49950096C9055CA1A167A99011E2A1E2B3184774DEC` (`769,219,339` bytes)
- Contains: complete `IRL` source code (`app/src/`), Room schemas (`app/schemas/`), `.git/` history (`HEAD: 130067c`), `.agents/skills/` (including `irl-android-engineer` and `watch`), `.codex/`, `docs/` (including `docs/handoff/`), `releases/` (`v1/` and `v2.0/`), `artifacts/`, and `tools/`.
- Excluded by design (regenerable or machine-specific): `.gradle/`, `.kotlin/`, `build/`, `local.properties`, and keystore files (`*.jks`, `*.keystore`, `*.p12`).

### Copy These Outside `Documents\IRL` Before Formatting `C:`
1. **Your Backup Archive & This File:** Copy `%USERPROFILE%\Downloads\IRL-Backup\` (both `IRL-backup-2026-12-16-193057.zip` and `IRL_PC_RESTORE_HANDOFF.md`) to an **external drive or cloud storage** — formatting `C:` will erase `Downloads\`.
2. **Debug Keystore:** Copy `%USERPROFILE%\.android\debug.keystore` if you want seamless in-place upgrades over existing `IRL-2.0-Creator.apk` / `IRL-2.0.apk` test installs without uninstalling.
3. **Original Public Release Keystore (from your separate offline backup):** `irl-release.p12` + its password (public `IRL-v1.apk` signer SHA-256: `3e03b9683a5c4d4f27457df5337a0963e1e3d8b7bc804781522c96704476a2d7`). It was **not** on this PC (`%LOCALAPPDATA%\IRL\ReleaseSigning` was absent).
4. **Optional `watch` Skill Config:** `%USERPROFILE%\.config\watch\.env` (contains `WATCH_ENGINE="local"`, `WATCH_DETAIL="efficient"`, `WATCH_WHISPER_BACKEND="none"`, no API keys).

---

## 2. Fresh Windows Restoration Order

1. **Install Toolchain:**
   - **Git**
   - **JDK 17+** (Android Studio bundled JDK 25 works)
   - **Android Studio** + **Android SDK Platform 37**, **Build Tools 36.0.0**, **Android Emulator**
   - **Python 3.10+** (for `tools/mascot/` and `.agents/skills/watch/`)
   - Optional for `watch` skill: `winget install --id yt-dlp.yt-dlp --exact` and `ffmpeg`
2. **Extract Project:**
   - Extract `IRL-backup-2026-12-16-193057.zip` to a **local non-OneDrive folder** such as `C:\Dev\IRL` (avoids OneDrive file-lock contention during Gradle builds).
   - Restore `debug.keystore` to `%USERPROFILE%\.android\debug.keystore` (and `irl-release.p12` to `%LOCALAPPDATA%\IRL\ReleaseSigning\` if available).
3. **Open & Sync:**
   - Open `C:\Dev\IRL` in Android Studio (or create `local.properties` with `sdk.dir=C\:/Users/<User>/AppData/Local/Android/Sdk`) and let Gradle sync.
   - Recreate the **Android 14 (API 34)** AVD named `IRL_API_34` (`720x1560` / `720x1600`) for emulator testing.

---

## 3. Essential Commands & Build Variants

Run from the project root (`.\gradlew.bat`):

- **Product Flavors (`edition` dimension):**
  - `consumer` (`com.irl.app`, `CREATOR_EDITION=false`, `app_name="IRL"`): Public release build; completely excludes `app/src/creator/` (`CreatorTools`, `CreatorSimulation`, `CosmeticOverrides`, `Settings → Testing`).
  - `creator` (`com.irl.app.creator`, `CREATOR_EDITION=true`, `app_name="IRL Creator"`): Retains all creator/testing tools; coexists side-by-side with `consumer`.
- **Unit Tests:**
  - `.\gradlew.bat :app:testConsumerDebugUnitTest :app:testCreatorDebugUnitTest` (`79` Consumer / `83` Creator tests)
- **Lint (AGP 9.5.3 requires FIR UAST disabled):**
  - `.\gradlew.bat :app:lintConsumerDebug :app:lintCreatorDebug "-Dlint.use.fir.uast=false" --init-script tools\gradle\premium-lint.init.gradle`
- **Build Release APKs:**
  - `.\gradlew.bat :app:assembleConsumerRelease :app:assembleCreatorRelease`
  - Ready-to-install copies are stored in `releases/IRL-2.0.apk` and `releases/IRL-2.0-Creator.apk` (git-ignored; upload via GitHub Releases). Gradle outputs are in `app/build/outputs/apk/{consumer,creator}/release/`.
- **Emulator Launch (Windows WHPX + Intel Iris Xe):**
  - `emulator.exe -avd IRL_API_34 -read-only -no-snapshot -gpu host -feature -Vulkan -no-boot-anim -no-window -cores 2 -memory 1536`

---

## 4. Instructions for the Next AI Coding Agent

When resuming work on IRL:
1. Read `AGENTS.md`, `docs/IRL_MASTER_CHECKPOINT_2026-12-13.md`, `docs/continuation/CURRENT_STATE.md`, and `docs/continuation/NEXT_ACTION.md`.
2. **Non-negotiables:** Keep IRL 100% offline-first (no `INTERNET` permission, no accounts, no ads, no analytics), preserve Room/DataStore upgrade compatibility, keep `consumer` free of creator/testing code, and keep AGSL shaders (`RankForge.kt`) constant-indexed (`AGSL_EMBLEM_SDF_FUNCS`) verified by `RankForgeTest.forgeShadersCompileOnApi33Plus`.
3. **Remaining External Gates:**
   - Re-sign `IRL-2.0.apk` with the original offline release keystore (`3e03b968...`) before publishing to GitHub Releases.
   - Physical-device walkthrough (`P04`) and Creator sign-off (`C01`).
   - Licensed **Rio** mascot voice recordings and replacement meme assets when supplied.
