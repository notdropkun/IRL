# IRL development progress

## Polish pass (28 Dec 2026)

- **Phone Gate overlay:** Replaced `PhoneGateActivity` with a service-owned `WindowManager` overlay (`PhoneGateOverlay`) that renders `PhoneGateScreen` with its own lifecycle, saved-state and Back dispatcher. Kept one-tap presets, custom input/IME, Back-to-choices and the session state machine; the island, Reels blocker and scanner stay suppressed while the gate is visible, and the gate hides on screen off, lock, disable, session start, or Home/own-activity foreground after a short grace period.
- **Dock and glass:** Enlarged the floating dock and icon sizing, fixed the banded upper plus-button gradient, and smoothed the shared liquid-glass specular fill used by the Settings gear.
- **Settings cleanup:** Moved Email developer, GitHub repository and Report a bug or idea under **About IRL**; the credit is now `notdropkun` only. Removed Copy email, Copy GitHub link, Copy device info and Preview error page. Removed tutorial replay and the replay link.
- **Appearance and Screen time:** Added local previews for Soft Glass, alternate app icon and Dusk app icon. Turned Screen time settings into collapsed-by-default **Awareness**, **Behavior radar** and **Comparisons and exclusions** sections.
- **Defaults:** New and untouched legacy installs now use a `4h` daily goal and `23:30–06:30` bedtime window; `polishDefaultsV1Migration` moves untouched old defaults (`3h`, `23:00–07:00`) while preserving custom values.

## IRL 1.0.1

- Unified movable liquid-glass `DynamicIslandOverlay` (edge-snapping, drag persistence, expand/collapse, API 31+ blur behind + frost fallback) and translucent blurred Phone Gate / Reels blocker cards with abbreviation badges.
- Replaced Focus Tokens permanently with stackable daily Reels extra-timer uses (`+5/day` standard, `+10/day` for `Immortal`/`IRL Legend`, 30-day catch-up cap, clock-rollback safe).
- Added `DailyXpRules` (`Today` vs `Yesterday` complete days, `±10 XP/hr`, capped `±100 XP/day`, `50 net XP = 1 rank point`) across Rank calculations, Rio milestone sync, Home **The last 7 days**, Ranked **Weekly recap**, and Settings **How ranks work**.
- Enabled all optional features ON by default via one-time `allFeaturesOnV1Migration` (`loopAwareness`, `notificationImagesEnabled`, `taskFollowUpsEnabled`, `dailyRecapEnabled`, `momentsEnabled`, `radarBedtimeEnabled` `23:00–07:00`).
- Rebuilt `StartupRevealOverlay` (`560ms` optical aperture ring reveal) and `IrlTutorial` (`TutorialStages.kt`: 9-step animated feature walkthrough with tab-opening buttons removed).
- Added **Screen time heatmap** (`4×2`, 70-day Mon–Sun goal-relative bitmap) and **Magic Bento · Today & Tasks** (`4×2`, modular rimmed glass cells) widgets while keeping the existing **Tasks** widget unchanged.
- Verified with `124` Consumer / `128` Creator unit tests, lint, both debug APKs, and live physical Android 14 device checks.

## IRL 2.0 Creator implementation

- Integrated Midnight Glass, free Soft Glass and legacy appearance options, the native glass dock, and an animated Retro Robot tour through live screens and permission explanations.
- Connected foreground mascot greetings, explicit taps, permission outcomes, task changes and rank reactions. The 100-line source catalogue supplies subtitles and fallback poses. Voice imports remain pending. Navigation clicks and completion chimes use original offline sounds with a separate Settings control.
- Extended the dialogue wiring to verified reminder publications, notification and widget actions, settings, tutorial exits and private rank sharing. Background-originated events carry just a dialogue ID and a short lifetime. The visible app can turn them into a silent caption.
- Added local muted and social app filters, a single public notification style, durable qualification points, private-by-default rank card sharing, and one reclaimed-time widget in the Android home-screen category. Legacy XP and earlier unlocks remain recorded.
- Ranked presents newly earned tiers and achievements on the next Ranked visit. Each reveal is acknowledged locally and respects Weekly celebrations and reduced motion. The progress bar measures earned points against the full span of the current tier.
- The shared Android dialog now fades and scales on entry and exit. Reduce motion disables the app’s dialog animation. The verified task and rank-share flows retain native dismissal and safe input behavior.
- Verified Android gesture navigation, three-button clearance, tab scroll restoration and keyboard use after rotation on an Android 14 AVD with software navigation. Skipping onboarding now points directly to where the tour can be replayed.
- Softened the backdrop text that showed through the dock while keeping the moving lens and live refraction. Matched emulator captures verify the effect in Midnight Glass and Light Soft Glass.
- Home mascot captions now expand below the toolbar beside the compact robot control. The Today heading stays visible at standard and larger Android text sizes.
- Verified that the signed Creator APK's navigation sounds pause during vibrate and both tested Do Not Disturb modes, then return with the normal ringer on the Android 14 AVD.
- Verified a running task, its exact deadline and appearance preferences across a direct upgrade from the rejected Creator APK. Android shade swipes restored the running card and permanently dismissed the elapsed card.
- The [Play policy review](PLAY_POLICY_REVIEW.md) records source findings and open submission checks. See [test evidence](TEST_REPORT.md) for the current verification scope.

## IRL 2.0 tracking and review

- Captured a failing test that showed 60 units of unlocked display time charged for 10 units of foreground activity. Reconciliation now requires foreground app evidence and excludes Android's resolved home activities, screen-off and locked intervals.
- Rollover clears the visible stale card before saving the new local scope. Reconciliation can silently recover a missing same-day card. An observed startup beyond midnight prevents uncertain pre-reboot time from being marked complete. Task deadlines and earned records stay independent of the usage scope.
- Consolidated the 2.0 master specification. The visual and audio concepts are ready for review. [Specification](IRL_2.0_SPEC.md)

## Glass and onboarding update

- Made frosted mint and charcoal surfaces standard across tabs, dialogs and Settings. The earned Glass theme and Twilight glass still apply their own finishes.
- Grouped Settings into focused pages with advanced permissions and data controls, an expandable cosmetics section, and tutorial replay.
- Replaced first launch with Bud’s skippable tutorial. Task and tone samples are local to the tutorial. Android access remains optional and existing installs keep their onboarding state.
- Added short transitions and feedback for tabs, cards, task completion, reward unlocks and button presses. The Reduce motion switch covers the new effects.

## Current development build

- Scoped confirmed awareness totals and five-minute milestones to one local day. Added conservative historical repair and a continuous-session midnight regression.
- Added optional reopening-loop and intention reminders, three Chaotic intensities and contextual selection from the existing approved art.
- Added three native widgets and persistent task pause/resume. Room migrates existing installations from schema 1 to 2.
- Added optional Daily recap and IRL Moments on Home, three cosmetic unlocks and debug-only Creator previews. Public release metadata continues to identify v1, versionCode 8.
- Build and device results are recorded in the [test report](TEST_REPORT.md).

## Version 1.4 Chaotic Mode

- [x] Use measured time, app openings, and task state in Chaotic notification copy.
- [x] Integrate all 15 creator-approved memes with their individual credits. Preserve the existing image-pack unlock and five professional illustrations.
- [x] Build and audit both variants. Pass 51 JVM tests and decode all 20 notification images on the Android 14 test phone.

## Version 1.3 notification timing

- [x] Add a separate heads-up channel driven by measured five-minute milestones.
- [x] Restore dismissed running timer notifications without resetting the countdown. Separate active timer swipes from elapsed-card dismissals.
- [x] Build and install in place. Pass 48 JVM tests, both targeted Android task tests, and lint with zero errors.
- [x] Verify real Android milestone publication on the separate high-importance channel, its automatic expiry, and continued overall-card swipe restoration. See [the test report](TEST_REPORT.md).

## Version 1.2.2 notification behavior

- [x] Restore the overall card after every valid swipe with the same silent notification ID.
- [x] Start individual app awareness at five active minutes and defer dismissed app cards to their next five-minute milestone.
- [x] Build and install in place on Android 14. Pass all 45 JVM tests with zero lint errors. See [the test report](TEST_REPORT.md).
- [x] Verify eight immediate overall-card restores on the Android 14 phone, all in the same milestone.
- [x] Observe the app-specific card at five and ten active minutes and verify it stayed hidden immediately after a swipe. The later return was outside the physical test window.

## Version 1.2.1 physical retest

- [x] Apply signed 1.2.0 and 1.2.1 upgrades without reinstalling or clearing data on the Android 14 phone.
- [x] Reproduce the 1.2.0 delay and verify the 1.2.1 immediate return. The first swipe restored the same card in 236 ms. The second swipe stayed dismissed within the same milestone.
- [x] Verify the card returned at the next five-minute milestone after a second swipe.
- [x] Build the 1.2.1 Creator APK and pass 45 JVM tests. See [the device logs and test report](TEST_REPORT.md).

## Version 1.2 notification persistence and reaction images

- [x] Trace and reproduce two notification policy failures in focused JVM tests using the earlier rules.
- [x] Separate dismissal and reply tokens, keep pending awareness deadlines, and add a debug-only diagnostics and milestone preview.
- [x] Remove notification timer extensions while preserving in-app editing, task actions, and 5/15/30-minute creation presets.
- [x] Replace 50 generated reactions with 14 licensed photos and stills. Keep the five professional assets and add private Creator imports.
- [x] Build delivery APKs and bundle, pass all 44 JVM tests, and verify release isolation and asset hashes.
- [ ] Verify at least two real background swipes and restorations on an Android emulator. Local emulator startup failed before Android booted. See the [test report and ADB reproduction procedure](TEST_REPORT.md).

## Version 1.1 refinement

- [x] Preserve the `com.irl.app` package and Room schema while migrating legacy notification preferences.
- [x] Implement independent overall and app awareness cards, contextual copy and image packs, and the revised Settings and transitions.
- [x] Add isolated debug Creator Tools and a release source set with genuine rewards and settings.
- [x] Build the signed Creator APK and unsigned release outputs. Verify release isolation, 40 JVM tests, zero lint errors, and 14 offline Android tests.
- [x] Verify an in-place update, live overall and Calculator awareness, and cold task recovery on Android 14. See [the test report](TEST_REPORT.md) for remaining device coverage.

## Version 1.0 implementation milestones

- [x] Foundation. Native Kotlin and Compose project, Gradle wrapper, adaptive icon, and debug and release builds.
- [x] Tracking. Usage Access, interactive usage reconciliation, Room history, and Home dashboard. Real usage events and changing totals verified on Android 14.
- [x] Notifications and tasks. Native RemoteInput, all three duration actions, task persistence, process recovery, and background timer expiry verified on Android 14. Delivery timing depends on Android scheduling.
- [x] Rewards. Comparable weekly periods and atomic XP and cosmetic redemption verified against controlled local data.
- [x] Personalization. Themes and navigation tested on Android 14. Notification rotation, optional reaction imagery, and local settings implemented.
- [x] Reliability. Quiet hours, permission changes, process recovery, airplane-mode operation, and cold reboot recovery verified.
- [x] Build and delivery artifacts. Debug APK, unsigned release APK and AAB produced. JVM tests, Android tests and lint ran.

## Decisions

- One Android app module with distinct Compose, local data, and Android platform packages. A small application-owned dependency graph shares repositories with workers and receivers.
- Android 10 is the minimum supported release. The installed Android 17 SDK and Android Gradle Plugin 9.5 series are the initial build toolchain.
- Room and DataStore own persistent state. Android timers, workers, and notifications are derived from persisted state.
- A screen-time reminder can use confirmed eligible minutes from a partial day. Estimated minutes stay on the dashboard, and incomplete weeks stay ineligible for XP.

## Environment

- Gradle 9.6.0 ran using Android Studio's bundled JDK 25.0.4.1.
- Android SDK Platform 37.0 and Build Tools 36.0.0 are installed.
- Emulator acceleration reported a missing hypervisor driver, and software boots were unsuccessful. Device checks progressed on a connected Android 14 phone.

## Verified checks

- All 32 JVM tests passed. The new reminder cases cover reboot gaps, estimated usage, unknown foreground apps under exclusions, and verified continuous sessions.
- The final Gradle build succeeded and Android lint reported zero errors and nine warnings.
- All nine instrumented tests passed on Android 14 with the delivery debug build, including notification cancellation and dismissal without completing or immediately reposting the task.
- All nine instrumented tests also passed on the same device with airplane mode enabled, Wi-Fi disabled, and no default network. The original network settings were restored.
- After a full Android reboot, the device delivered the boot broadcast and IRL restored the original unfinished task and its notification without opening the app.
- On the updated debug build, real Android usage triggered a screen-time notification after setting a one-minute custom goal. The original goal and Usage Access state were restored.
- Android's APK verifier accepted the debug signature. The packaged manifest has no Internet or foreground service permission.
- See [the test report](TEST_REPORT.md) for coverage and pending device checks.
