# Changelog

All notable public changes to IRL are documented in this file.

## [1.0.6] - 2026-12-29

### Changed

- **Phone Gate:** The unlock prompt appears over your current app, with one-tap presets and a quicker custom reason field.
- **Reels counter:** The floating count is larger and reacts to each increment, and the expanded timer shows live progress.
- **Interface polish:** The dock is larger, header gradients are smoother, and page headings use Bricolage Grotesque.
- **Settings:** A new opening transition leads to live status summaries, collapsible Screen time options, Appearance previews, and developer contact under About IRL.
- **Daily defaults:** The default screen-time goal is 4 hours, and bedtime hours are 11:30 PM to 6:30 AM.

### Security & Privacy

- **Developer contact:** IRL links to the developer’s public GitHub profile.
- **Permissions:** The release declares the same permissions as v1.0.5.

## [1.0.5] - 2026-12-26

### Changed
- **New application ID:** The package ID is now `dev.notdropkun.irl`; the app name, UI, and local data model are unchanged.
- **Fresh install required:** Android treats `dev.notdropkun.irl` as a separate app from the old `com.irl.app` build, so uninstall the old build first before installing v1.0.5.

### Security & Privacy
- No new permissions were added beyond v1.0.4; the only network permissions remain `INTERNET` and `REQUEST_INSTALL_PACKAGES` for the optional update check.

## [1.0.4] - 2026-12-26

### Added
- **Primary focus goal:** Set what you are working toward in **Spaces** or **Settings → Screen time** so timer check-ins and Reels prompts remind you directly.
- **Media pause & instant screen off:** Ending a **Phone Gate** timer, an expired task timer, or hitting the Reels cap pauses active media and offers one-tap screen lock alongside `+5 min`.

### Changed
- **Reels cap confrontation & rank stakes:** Hitting your configurable daily cap pauses media and lets you lock the screen or continue (`+5` reels) at `-50 XP` (`-1` rank point) with Rio marked burnt out for the day.
- **Dynamic Island pill upgrade:** Added an alive blinking Rio mascot, breathing status halo, capsule progress strip, and quick goal + media controls inside the expanded card.

### Security & Privacy
- No new permissions added beyond `v1.0.3`; media pausing uses local `AudioManager` controls with zero network or cloud calls.

## [1.0.3] - 2026-12-25

### Added
- **Rio voice library:** 102 bundled mascot lines with matching cue data, generated with the Kokoro recipe in `tools/mascot/`.
- **Rio in Dynamic Island pill:** Added the animated mascot inside the floating pill with progressive fatigue (`Fresh`, `Tired`, `Strained`, `Burnt out`) as daily reels increase.
- **Space Grotesk** display font (SIL OFL, licence bundled in `assets/fonts/`).
- **In-app error page** and a Developer & Contact panel in Settings.
- **Optional in-app update check:** **Settings → About → Check for updates** reads the public GitHub releases API, downloads the newest APK when the tag is newer than the installed version, and opens Android's installer. It runs only when you tap it.

### Changed
- **Reels limit removed in v1.0.3:** Replaced the blocking pause overlay with limit-free counting and visual Rio fatigue across the floating pill, Bento widget, and tutorial.

### Security & Privacy
- The update check adds `INTERNET` and `REQUEST_INSTALL_PACKAGES` to the manifest. Nothing is uploaded, and no usage data leaves the device. `FOREGROUND_SERVICE` stays removed. Details in [docs/PRIVACY.md](docs/PRIVACY.md).

## [1.0.1] - 2026-12-25

Feature & polish update (`com.irl.app`, `versionCode = 2`, `versionName = "1.0.1"`).

### Added
- **Unified Dynamic Island & translucent Phone Gate:** Movable, edge-snapping liquid-glass overlay pill with progress ring, expand/collapse controls, API 31+ blur behind + frost fallback, and persisted position. Phone Gate and Reels blocker now use centered blurred cards with abbreviation badges (`CAL`, `MSG`, `URG`, `ENT`, `CST` / `IG`, `YT`, `FB`, `SC`).
- **Stackable daily Reels extra-timer uses:** Every new calendar day at midnight adds `+5` uses of **Watch 5 more** (`+10/day` for `Immortal` and `IRL Legend`). Unused uses never expire and stack across days (30-day catch-up cap, clock-rollback safe).
- **Daily Screen-Time XP (`Today` vs `Yesterday`):** Complete consecutive days earn `+10 XP/hr` saved or lose `-10 XP/hr` added (capped `±100 XP/day`, `50 net XP = 1 rank point`). Shows **XP gained / XP lost** over the last 7 days on Home (**The last 7 days**) and Ranked (**Weekly recap**).
- **Screen time heatmap widget (`4×2`):** 10-week × 7-day Mon–Sun rounded-cell bitmap mapped to 5 goal-relative heat levels with today outline ring, daily average, and `Light · Heavy` legend.
- **Magic Bento widget (`Today & Tasks`, `4×2`):** Nested frosted/obsidian glass tiles combining Today's screen time + goal ring, live Reels & uses (or Active Space fallback), and top 2 open tasks with quick check-off and `+` add.
- **Redesigned launch reveal & 9-step animated tutorial:** Subtle `560ms` optical aperture ring launch reveal, segmented progress bar, directional slide transitions, interactive live feature preview stages (`Welcome`, `Home`, `Tasks`, `Spaces`, `Phone Gate & Reels`, `Ranked`), and streamlined navigation with no mid-tutorial tab-opening buttons.

### Changed
- **All optional features ON by default (opt-out):** `loopAwareness`, `notificationImagesEnabled`, `taskFollowUpsEnabled`, `dailyRecapEnabled`, `momentsEnabled`, and `radarBedtimeEnabled` (`23:00–07:00`) now start enabled via a one-time `allFeaturesOnV1Migration` while respecting any later user opt-out.
- Kept existing **Tasks**, **Screen time today**, and **Estimated time reclaimed** widgets intact.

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
