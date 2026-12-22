# IRL — In Real Life (Version 2.0)

**More life. Less scrolling.** IRL is an offline-first Android app for noticing how you spend time on your phone, setting personal goals, and making room for things you care about.

---

## Release Checksums & Package Info

- **Consumer APK:** `IRL-2.0.apk` (`5,950,867` bytes)
- **Package ID:** `com.irl.app` (`versionCode` `9`, `versionName` `"1"`)
- **Minimum Android Version:** Android 10 (API 29) — compiled/targeted for Android SDK 37
- **SHA-256 Checksum (`IRL-2.0.apk`):**
  ```text
  0047F642EB6811B7F08F292867C6EE3FBD14A1331C3421D2CBCCC7CFD6CC90F0
  ```
- **Signing Note:** This build is locally v2-signed (`SHA-256: ce39fa494a8f4a1fde36b787e4a57bb49a1b970b1eb87f0128ed85b1999bbebc`) for verification and direct installation. If publishing an in-place upgrade over the public `IRL-v1.apk` (`3e03b9683a5c4d4f27457df5337a0963e1e3d8b7bc804781522c96704476a2d7`), re-sign the unsigned/release artifact with the original release keystore before uploading to GitHub Releases.

---

## What's New in IRL 2.0

- **Optical Liquid Glass & Lunar Silver Identity:** Native AGSL runtime glass refraction (`Midnight Glass` default, `Soft Glass` included free), shape-exact touch glare and elastic press feedback, edge-to-edge transparent system bars, and floating header chips.
- **Draggable Dock Lens:** Smooth press-and-drag glass selection lens across **Home**, **Tasks**, and **Ranked**, with full state and scroll restoration.
- **Rio (Mascot Companion):** Interactive Retro Robot character with pointed speech bubbles, onboarding walkthrough with 6 individually tinted interest tiles, 4 movement animations, and offline subtitle fallback.
- **Gravity Forge V8 & 8 Rank Emblems:** Eight distinct 3D metallic rank silhouettes (`Bronze` through `IRL Legend`) with cohesive molten-metal rank advancement reveal, edge-first plating, localized touch ripples, optional gyroscope lighting, and minimalist Square (1:1) / Story (9:16) share exports.
- **Home & Widgets:** Updated 7-day history chart distinguishing missing history from measured `0m`, interactive **Tasks** home-screen widget with completion checkboxes, and **Screen time today** widget.
- **Sound & Haptics:** Bundled offline Sound Lab UI cues (20% default gain) and 5-pulse task-expiry haptics, respecting silent mode and Do Not Disturb.

---

## Installation Instructions

1. Download `IRL-2.0.apk` from the release assets and verify its SHA-256 checksum matches `0047F642EB6811B7F08F292867C6EE3FBD14A1331C3421D2CBCCC7CFD6CC90F0`.
2. Open the APK on your Android 10+ device and allow installation from your browser/file manager if prompted.
3. On first launch, follow **Rio**'s walkthrough (or tap **Skip tutorial**) to grant **Usage Access** and **Notifications** as desired.
4. **Update Checks:** Open **Settings → About IRL → Check for updates** to visit the latest GitHub release page.

---

## Permissions Explained

IRL requests only the permissions required for on-device screen-time awareness, timers, and widgets, and explicitly removes `INTERNET` and `FOREGROUND_SERVICE`:

- **Usage Access (`PACKAGE_USAGE_STATS`):** Measures active, unlocked foreground screen time on your device (excluding launchers, lock screen, and screen-off time).
- **Notifications (`POST_NOTIFICATIONS`):** Delivers overall 5-minute milestone cards, optional social-app awareness cards, and active task countdowns.
- **Run at Startup (`RECEIVE_BOOT_COMPLETED`):** Restores active task countdown deadlines and permitted monitoring after a device reboot without launching the UI.
- **Exact Alarms (`SCHEDULE_EXACT_ALARM`):** Optional permission for timely task countdown completion alerts.
- **Vibration (`VIBRATE`):** Tactile feedback for UI interactions and task-expiry pulses when haptics are enabled.

---

## Privacy Information

- **100% Offline & Local:** All screen-time records, tasks, preferences, and rank history are stored locally on your device using Room and DataStore.
- **Zero Tracking or Network Access:** No accounts, no analytics, no advertising, no cloud sync, and no `INTERNET` permission.
- **No Content Inspection:** IRL never reads messages, notifications from other apps, keystrokes, or browsing history.
- **User Control:** Export a local JSON backup or erase all stored data anytime via **Settings → Privacy and data**. App backup is disabled (`android:allowBackup="false"`). See `docs/PRIVACY.md` for full details.

---

## Third-Party License Notices

- **Space Grotesk** (`irl_space_grotesk.ttf`) — Copyright 2020 The Space Grotesk Project Authors, licensed under the **SIL Open Font License, Version 1.1**.
- **Manrope** (`irl_manrope.ttf`) — Copyright 2018 The Manrope Project Authors, licensed under the **SIL Open Font License, Version 1.1**.
- **Sound Lab UI Audio (`app/src/main/res/raw/irl_*.wav`):** Exported from React Bits Sound Lab (`Copyright (c) 2026 David Haz`), licensed under **MIT + Commons Clause License Condition v1.0** (bundled for in-app playback; standalone redistribution of exports is prohibited).
- **Bundled Visual Assets:** Original IRL artwork and documented photo credits in `docs/IMAGE_PACKS.md` and `app/src/main/assets/irl_reaction_photo_credits.txt`.

Full license text and hashes are available in `docs/THIRD_PARTY_NOTICES.md`.
