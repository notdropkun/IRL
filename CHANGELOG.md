# Changelog

All notable public changes to IRL are documented in this file.

## [1.0.0] - 2026-12-23

First public release (`com.irl.app`, `versionCode = 1`, `versionName = "1.0.0"`), built from the finalized IRL 2.0 codebase.

### Added
- **Optical Liquid Glass & Lunar Silver UI:** Native AGSL runtime glass refraction, shape-exact touch glare and elastic press feedback, edge-to-edge transparent bars, and a draggable glass dock lens.
- **On-device screen-time measurement:** Uses `UsageStatsManager` to distinguish measured, estimated, and missing usage across the Today dashboard and **The last 7 days** chart.
- **Tasks & focus timers:** Create tasks with 5, 15, or 30-minute presets (or custom duration), notification `RemoteInput` task creation, pause/resume/extend controls, and reboot-safe deadline restoration.
- **Ranked & Gravity Forge 3D emblems:** Eight metallic rank silhouettes (`Bronze` through `IRL Legend`) with molten-metal advancement reveal, manual 3D inspection, and minimalist 1:1 / 9:16 share cards.
- **Rio companion:** Interactive Retro Robot guide with skippable 8-step onboarding, 6 tinted local interest tiles, pointed speech bubbles, and 100-line offline subtitle library.
- **Home-screen widgets:** Interactive **Tasks** list widget and **Screen time today** widget.
- **Offline audio & haptics:** 9 bundled Sound Lab UI cues (20% default gain) and task-expiry haptic pulses honoring silent mode and Do Not Disturb.
- **Product flavors & release hardening:** Separate `consumer` (`com.irl.app`) and `creator` (`com.irl.app.creator`) flavors; R8 strips all creator/testing code from consumer releases.
- **Dedicated release signing & GitHub CI:** SHA-pinned CI, CodeQL, Dependabot, and verified signed APK release workflow.

### Security & Privacy
- Removed `INTERNET` and `FOREGROUND_SERVICE` permissions.
- Disabled automatic Android cloud backups (`android:allowBackup="false"`).
- Local-only Room and DataStore persistence with user-initiated JSON export and full erase controls.
