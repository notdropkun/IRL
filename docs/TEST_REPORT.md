# IRL test report

## Premium recovery

See the [premium recovery report](PREMIUM_RECOVERY.md) for the APK checkpoint, runtime captures, Android 14 regression run, recorded audio comparison and remaining frame pacing issue.

## IRL 2.0 Creator verification

- **Native-resolution host-GPU check.** Booted a temporary read-only instance of `Pixel_Play_API_35` with Intel Iris Xe graphics, verified the renderer through SurfaceFlinger, and captured the existing Creator build at 1080 × 2400. Three warm four-tab sweeps measured median frame times of 21, 28 and 31 ms and p95 times of 129, 150 and 150 ms. Jank ranged from 31% to 51%. The software-rendered recheck of the same APK at native resolution measured 133–150 ms median and 300–550 ms p95. The original SwiftShader instance booted again at 1080 × 2400 and 420 dpi after the temporary instance closed. These are emulator measurements, and tab sweeps still contain long frames. [Renderer](../artifacts/verification/irl-2.0/tab-host-gpu-renderer.txt) · [First run](../artifacts/verification/irl-2.0/tab-host-gpu-1.log) · [Second run](../artifacts/verification/irl-2.0/tab-host-gpu-2.log) · [Third run](../artifacts/verification/irl-2.0/tab-host-gpu-3.log) · [Screen capture](../artifacts/verification/irl-2.0/tab-host-gpu-api35.png) · [Software restoration](../artifacts/verification/irl-2.0/emulator-software-restored.stdout.log)

- **Rendering follow-up.** Three warm tab sweeps on the existing Creator APK had p95 frame times of 300, 250 and 200 ms. The incoming-slide-only candidate cached the backdrop and passed all 10 Compose navigation tests, but its p95 times were 2,350, 700 and 650 ms. Reinstalling the original APK produced 550, 350 and 300 ms. I restored the original transition source and Creator APK. [Baseline sweeps](../artifacts/verification/irl-2.0/tab-baseline-1.log) · [Candidate sweeps](../artifacts/verification/irl-2.0/tab-optimized-1.log) · [Candidate device tests](../artifacts/verification/irl-2.0/tab-performance-api35.log) · [Baseline recheck](../artifacts/verification/irl-2.0/tab-baseline-recheck-1.log)
- The baseline and candidate Perfetto traces show that the main draw path spent most of its time waiting on the emulator render thread. Buffer swaps and emulated GPU synchronization account for much of the traced duration. A diagnostic sweep of the restored APK at 720 × 1600, with density scaled to preserve the logical layout, produced p95 values of 250, 150 and 150 ms. The emulator was restored to its physical 1080 × 2400 resolution and 420 dpi afterward. The diagnostic supports an emulator rendering cost and leaves native-resolution smoothness unverified. GPT-6 led the measurements and GPT-6.2 Sol High reviewed the rendering change. [Baseline trace timings](../artifacts/verification/irl-2.0/tab-baseline-perfetto-slices.log) · [Candidate trace timings](../artifacts/verification/irl-2.0/tab-optimized-perfetto-slices.log) · [Lower-resolution measurement](../artifacts/verification/irl-2.0/tab-baseline-720p-1.log)

- The dialogue coverage update preserves all 100 canonical IDs. The rebuilt APK contains the matching catalogue and no mascot speech assets. 80 JVM tests passed and lint reported zero errors and 25 warnings. The Android 15 run passed 26 of 27 checks, including the new fresh-event and active-route test. The task-expiry case exceeded its 90-second deadline in the full run and passed in 61.5 seconds when rerun on the same APK. [Updated build log](../artifacts/verification/irl-2.0/mascot-current-build.log) · [Updated Android 15 run](../artifacts/verification/irl-2.0/mascot-api35.log) · [Task-expiry rerun](../artifacts/verification/irl-2.0/mascot-api35-followup.log)
- The current APK's cold launch took 3.0 seconds on the Android 15 AVD. Its four-tab sweep showed 55 frames, a 133 ms median and 1.75 s at p95. Android Settings scrolling on the same software-rendered AVD showed a 101 ms median, 150 ms at p95 and 91% janky frames. The two workloads differ, and IRL's longer tail still needs investigation. [IRL frame timings](../artifacts/verification/irl-2.0/mascot-api35-gfxinfo.log) · [System Settings frame timings](../artifacts/verification/irl-2.0/api35-system-settings-gfxinfo.log)

- The [Creator APK](../releases/IRL-2.0-Creator.apk) is signed with the Android debug key. The package remains `com.irl.app`, display version 1 and versionCode 9. The APK contains the 100-entry dialogue manifest and both original sound effects. Final voice recordings and replacement memes are pending.
- The final build produced the Creator and test APKs. The JVM run reported 80 tests and no failures. Lint completed with zero errors and 25 warnings after using `-Dlint.use.fir.uast=false` to work around a crash in the default AndroidX opt-in detector. [Final Gradle log](../artifacts/verification/irl-2.0/creator-final.log)
- The existing `Pixel_Play_API_35` AVD eventually booted after a software renderer launch with Vulkan disabled. No AVD data was wiped. The Android 15 screenshot changed from uniform luma to a range of 21–235. IRL launched through its exported launcher alias. The first instrumentation attempt hit a startup ANR while the host was also building. [Boot log](../artifacts/verification/irl-2.0/emulator-software-no-vulkan.stdout.log) · [Startup diagnostics](../artifacts/verification/irl-2.0/api35-diagnostics.log)
- Android 15 passed 24 of 26 checks in the complete suite, including midnight rollover, native task notifications, v1 and v2 database migrations, and Creator Mode. The two failures were a PixelCopy timeout and the legacy expectation of three home-screen widgets. Both corrected cases passed on the final APK. Together the runs cover all 26 cases. [Complete run](../artifacts/verification/irl-2.0/api35-instrumentation-final.log) · [Final APK follow-up](../artifacts/verification/irl-2.0/api35-instrumentation-followup.log)
- Visually inspected light Home, Midnight Glass Home and tutorial replay. Captured Ranked. Cold launch measured 9.0 seconds during the initial emulator load and 1.5 seconds with the precompiled final APK on the idle emulator. A short software-rendered navigation sample reported 76 frames, all classified as janky, with 150 ms median and 1.2 s at p95. Physical-device frame timing and battery use require separate measurement. [Light Home](../artifacts/verification/irl-2.0/creator-launch-api35.png) · [Midnight Glass](../artifacts/verification/irl-2.0/creator-midnight-api35.png) · [Retro Robot](../artifacts/verification/irl-2.0/creator-onboarding-api35.png) · [Ranked](../artifacts/verification/irl-2.0/creator-ranked-api35.png) · [Frame statistics](../artifacts/verification/irl-2.0/api35-gfxinfo.log)
- GPT-6 led integration. GPT-6 Luna High handled bounded dialogue, emulator, reminders, rank and policy tasks. GPT-6.2 Sol High reviewed migration and notification invariants. Applied IRL Android engineering, agentic engineering, Agent Sort, AI regression testing, Android Emulator Lab, Play Policy Insights, UI/UX Pro Max, Impeccable, Ponytail, Humanizer and Brand Voice guidance. [Play policy findings](PLAY_POLICY_REVIEW.md)
- In the dialogue coverage follow-up, GPT-6 Luna High owned the bounded platform event bridge. GPT-6 integrated the foreground-only UI, widget routing and Android regression checks.

## Retro Robot voice comparison

Rendered the same dialogue locally with Kyutai Pocket TTS Marius, Kokoro 82M v1.0 Michael and KittenTTS Mini 0.8 Bruno. Constant gain matched the WAVs to −23.5 LUFS while retaining their original timing and dynamics. Verified distinct 24 kHz mono 16-bit files with true peak headroom. The recordings are auditions. Final facial and gesture cues will follow the selected voice’s actual playback position. GPT-6.2 Sol handled integration and level matching. Two GPT-6 Luna High roles handled Kokoro and the Android 15 capture investigation. [Player and provenance](../artifacts/verification/irl-2.0/voice-review/index.html)

## Android 15 screenshot investigation

On Pixel_Play_API_35, ADB captured an all-black PNG both before and after relaunching IRL. The UI Automator hierarchy contained the Compose tutorial and the app logs contained no IRL fatal exception. The Android CLI captured Android Home after a normal reboot, with a System UI “isn’t responding” dialog visible. Selecting Wait returned capture to black. The AVD configuration reported graphics acceleration disabled, and the local emulator console was unreachable. The emulator-side fault remains unresolved. Actual renderer flags could not be verified. [Android CLI evidence](../artifacts/verification/irl-2.0/irl-android-cli-after-reboot.png)

## IRL 2.0 tracking

- The baseline regression reproduced 60 units of recorded time for 10 units of foreground use. After the fix, 67 JVM tests passed. Fixtures cover launcher exclusion, lock and screen-off intervals, overlapping activities, a continuous session crossing midnight, and an uncertain startup tail. [Baseline](../artifacts/verification/irl-2.0/baseline.log) · [JVM rerun](../artifacts/verification/irl-2.0/unit-tests-rerun.log)
- Pixel_Play_API_35 on Android 15 passed the controlled midnight test with a recreated platform controller backed by the same Room and DataStore fixture. Android system integration and native notification tests also passed. Those checks cover real Android foreground events, continued task countdown, swipe restoration, elapsed dismissal and the existing task actions. [Midnight](../artifacts/verification/irl-2.0/MidnightReconciliationTest.log) · [Android source](../artifacts/verification/irl-2.0/AndroidSystemIntegrationTest.log) · [Task notifications](../artifacts/verification/irl-2.0/NativeNotificationFlowTest.log)
- The full Android 15 instrumentation suite passed 25 tests on the same AVD. The rollover scenario used a controlled clock and events. Overnight delivery on a physical device remains unverified. [Full emulator suite](../artifacts/verification/irl-2.0/instrumentation-full.log)
- Android resolved the Pixel launcher dynamically. Launch, Home and relaunch reached IRL's onboarding hierarchy, which UI Automator and Artemis both read. Emulator screenshot capture returned black even with IRL resumed and the device awake. This limits independent visual verification.
- The Creator and test APKs built. Lint reported zero errors and 15 warnings. The initial combined run included a stale unit-test expectation, which was corrected before rerunning the JVM suite. [Build and lint log](../artifacts/verification/irl-2.0/gradle-validation.log)
- GPT-6.2 Sol led implementation and integration. GPT-6.2 Sol High independently reviewed rollover and recovery. GPT-6 Luna High operated the emulator and ran verification. Agentic engineering and regression guidance shaped the failing baseline and focused reruns. Agent Sort guided phase-specific skill selection. IRL Android engineering, diagnosing-bugs, systematic debugging, Kotlin Patterns and Kotlin Testing supported the tracking changes. Android Emulator Lab, Android CLI and Testing Setup supported verification.
- The design pass used the blueprint and the installed interface, design-system, brand, motion and image generation guidance. The voice samples use local Piper synthesis from one Indian-English model. The three takes vary pacing and expression. [Design review](../artifacts/verification/irl-2.0/design-review.html) · [Model](https://huggingface.co/navgurukul-ai-labs/text-to-speech-en-IN-piper)

## Glass and onboarding update

The API 34 emulator passed all 25 instrumented tests after a restart cleared a UI automation connection left by the visual inspection. All nine Compose tests also passed against the final Creator APK. Coverage includes first-run skip and denied access, Settings replay with isolated samples, light and dark modes at 160% text scale, tab scroll restoration, task completion and the unlock-to-Appearance flow. The 65 JVM tests passed. [Android suite](../artifacts/verification/glass-overhaul/android-tests.log) · [Final UI rerun](../artifacts/verification/glass-overhaul/final-ui.log)

Reviewed the tutorial, tabs and the new Settings layout on the emulator at 320 dp wide. [Tutorial](../artifacts/verification/glass-overhaul/tutorial.png) · [Home](../artifacts/verification/glass-overhaul/home-light.png) · [Tasks](../artifacts/verification/glass-overhaul/tasks-light.png) · [Rewards](../artifacts/verification/glass-overhaul/rewards-light.png) · [Light Settings](../artifacts/verification/glass-overhaul/settings-light.png) · [Dark Settings](../artifacts/verification/glass-overhaul/settings-dark.png)

The Creator APK built, release Kotlin compiled, and lint reported 0 errors and 15 existing warnings. All 20 bundled images and the credits match public v1 byte for byte. Device checks used the emulator. [Final Gradle run](../artifacts/verification/glass-overhaul/final-build.log) · [APK audit](../artifacts/verification/glass-overhaul/apk-audit.log)

## December 8, 2026 development build

The overall card previously used an activation-wide total when today’s coverage was incomplete. This could carry earlier dates’ usage into a number presented as current. Home read a separate date-keyed Room record. The original phone’s database and notification were unavailable, so the reported figure cannot be attributed to a specific surface on that device.

On an Android 14 (API 34) emulator, a controlled clock and synthetic continuous-use events exercised the production reconciler, Room, DataStore and Android notification service. The card showed 7 minutes at 23:59, 0 at midnight and 5 at 00:05. Replaying the sample kept it at 5. Android retained the active task deadline. Sufficient source events repaired a seeded 34-hour row to 8 minutes on the previous day. JVM coverage includes missing records and daylight-saving boundaries. [Midnight device run](../artifacts/verification/major-update/rollover.log)

The focused navigation and notification run exercised Home options, offline activity rotation, task actions, RemoteInput’s three duration presets, swipe restoration and elapsed-card dismissal. [Device run](../artifacts/verification/major-update/navigation-notifications.log)

Final verification passed all **65 JVM tests** and **23 Android 14 instrumented tests**, with zero skips. Coverage includes migration from the exported v1 database with an active task, a daily usage row and earned XP, pause/resume across database reopening, stale expiry/restore broadcasts, widget discovery and countdown rendering, the widget’s real Mark done action, genuine Android usage events, and isolated Creator notification, cosmetic and launcher-icon previews. The debug APK built and release Kotlin compiled. Lint found zero errors and 15 warnings. Six concern Android 12 widget cell-size hints, with `minWidth` and `minHeight` provided for Android 10 and 11. The others concern available dependency versions and an existing resource qualifier. [Final Gradle run](../artifacts/verification/major-update/final.log) · [Android test results](../artifacts/verification/major-update/android-tests.xml) · Lint report (`app/build/reports/lint-results-debug.html`, historical name; current flavor runs write `lint-results-consumerDebug.*` and `lint-results-creatorDebug.*`)

The Creator APK is `app/build/outputs/apk/debug/app-debug.apk`. Its 15 approved memes, five professional images and bundled credits match public v1 byte for byte. Its package is `com.irl.app`, display version `1`, versionCode `8`. [APK audit and SHA-256](../artifacts/verification/major-update/apk-audit.log)

The midnight check used a controlled clock. Physical-device overnight delivery, manufacturer battery restrictions and widget placement in third-party launchers remain unverified. Artemis read the app’s onboarding screen. Its autonomous walkthrough stopped because its model-provider key was unavailable. The Android instrumentation suite exercised the Home options directly.

## Version 1.4.0 Chaotic Mode

The creator approved and IRL now bundles 15 Chaotic memes. The packaged attribution lists the exact image, author, license, and changes. The five professional illustrations retain their previous file hashes. [Credits](IMAGE_PACKS.md) · [Notification crops](../artifacts/verification/chaotic-pack/notification-crops.jpg)

The Creator APK, unsigned release APK, and release bundle built successfully. Each package contains the same 15 approved memes, 15 source credits, and five byte-identical professional illustrations. All 51 JVM tests passed and lint reported zero errors and nine warnings. Regression checks use a measured app opening count, skip claims about missing values, and verify that a changing number does not repeat the same joke. [Build log](../artifacts/verification/chaotic-pack/build.log) · [Package audit](../artifacts/verification/chaotic-pack/package-audit.log)

The Creator APK updated the existing Android 14 installation in place. The phone reconnected after an initial test transfer failure, and the instrumented resource test decoded all 20 notification images successfully. [Android image test](../artifacts/verification/chaotic-pack/android-image-test.log)

## Version 1.3.0 notification timing

The signed Creator APK updated 1.2.2 in place on the Android 14 test phone. The original installation timestamp was unchanged. The debug and Android test APKs built, 48 JVM tests passed, and Android lint reported zero errors and nine warnings. [Build log](../artifacts/verification/1.3/build.log)

Both targeted Android tests passed. The notification reply flow retained the 5/15/30-minute presets and action buttons. Swiping a running timer produced an ongoing replacement with the exact original deadline and no task completion. The one-minute elapsed fixture became a normal notification, and a late active restore could not recreate it after dismissal. This expiry test explicitly reconciles the fixture so it can run with or without exact alarm access. [Android task test log](../artifacts/verification/1.3/android-task-tests.log)

The phone posted a transient notification at the 115-minute measured milestone while IRL was in the background. Android reported channel importance `4` (high). The temporary notification expired automatically and the ongoing overall card stayed in the shade. Earlier in the same session the ongoing card was restored 100 ms after a swipe. The phone verified notification delivery and the high-importance channel. Visual banner presentation was outside the captured evidence. [Live milestone log](../artifacts/verification/1.3/live-heads-up-20261205-074739.log)

## Version 1.2.2 notification behavior

The Android 14 test phone accepted the signed Creator APK as an in-place update over 1.2.1 and kept the original installation timestamp. The debug build succeeded, 45 JVM tests passed, and lint reported zero errors and nine warnings. Tests cover the exact five-minute app threshold, staying dismissed after app switching, and repeated overall swipe publications within a single usage bucket. [Build log](../artifacts/verification/1.2.2/build.log)

Eight real overall-card restorations were captured in 112–187 ms using notification ID `1`. All occurred in the same 95-minute bucket while IRL was in the background. [Overall swipe log](../artifacts/verification/1.2.2/physical-notifications-20261205-072745.log)

The separate app-specific card used notification ID `2`. It posted at five active minutes and updated at ten. A real swipe then removed it without an immediate repost. The user ended the physical test before the next milestone. Later restoration is covered by the policy tests and remains unverified on the phone in this run. [App awareness log](../artifacts/verification/1.2.2/physical-app-awareness-20261205-073306.log)

## Physical retest and 1.2.1 swipe clarification

On a USB-connected TECNO Android 14 phone, the signed 1.2.0 Creator APK updated the existing 1.1.0 installation. APK signing certificates matched and Android retained the first installation timestamp. The update used `adb install -r`.

The live 1.2.0 test recorded Android delivering the overall card's delete intent at 07:11:23. The card remained absent for about 4 minutes 53 seconds and returned at the 80-minute bucket at 07:16:16 under the same notification ID, while IRL remained in the background. The earliest next bucket was 75 minutes. A delayed sample combined passed buckets in one card. This matches the former milestone-only policy and reproduces the delay reported by the user. [Phone diagnostic log](../artifacts/verification/1.2/physical-awareness-20261205-070601.log)

Version 1.2.1 adds one immediate restoration per active-use milestone. The second in-place update retained the same first-install timestamp. On the same phone, a real swipe at the 80-minute bucket caused IRL to republish card ID `1` in **236 ms**, measured from swipe receipt to successful publication, while IRL was in the background. A second swipe in the same bucket left the card hidden for the full 14-second immediate-loop check. [Immediate restoration log](../artifacts/verification/1.2/physical-immediate-restore-20261205-071808.log)

The second dismissal remained in effect until the card returned at **85 active minutes** under the same ID. IRL was briefly opened during that waiting period and was in the background at publication. [Next-milestone log](../artifacts/verification/1.2/physical-next-milestone-20261205-071950.log)

The 1.2.1 debug APK built successfully. All 45 JVM tests passed. Lint reported zero errors and nine warnings. No unrelated apps, device settings, or personal data were changed during this physical retest. [Build log](../artifacts/verification/1.2/immediate-restore-build.log)

## Version 1.2.0 notification persistence investigation

### Findings and code changes

- The old scheduler rejected an already due alarm even if Android had delayed delivery. A refresh could then replace the same pending intent with a later deadline. A broadcast that ran out of time could also exit before the replacement deadline was armed. This produced gaps in background sampling in the source. The focused test reproduced the overdue-alarm policy failure.
- The per-app dismissal check returned before evaluating a meaningful return at the same usage bucket. The second baseline regression reproduced that failure. App awareness now evaluates meaningful returns and later buckets before considering whether an ordinary presentation refresh is allowed.
- The overall card used the one-use task reply token to identify a swipe. A reply could invalidate that token before the dismissal receiver handled the card. The displayed card now has its own persisted token. An older installation can fall back to its existing token until the first new publication.
- The fix keeps the ongoing and silent flags, stable IDs, and Android's active notification list. One deadline has a process-local callback and a non-waking inexact alarm for recovery. Sampling rearms before usage queries. The dismissal receiver records removal without disabling monitoring or reposting the card immediately. On the next eligible reconciliation IRL publishes a single current notification. Permission, channel, and app toggles still gate publication.
- The task notification fingerprint was versioned to update already visible cards during an in-place upgrade. The platform now renders only Mark done and Cancel on active, elapsed, and follow-up task notices. The independent draft actions still offer 5, 15, and 30 minutes.

The two failures reproduced in the baseline JVM run establish code defects. Actual System UI swipe delivery and resulting background cadence still require an Android runtime. [Failing baseline](../artifacts/verification/1.2/baseline-regression.log)

### Emulator and reference app

The Windows 10 host reports firmware virtualization and SLAT enabled and no running hypervisor. `emulator -accel-check` found no installed Android Emulator hypervisor driver. Official SDK Manager and AVD Manager were installed, and a dedicated Pixel 6 Android 14 Google Play AVD was created. The existing Android 17 AVD and the new Android 14 AVD both failed to boot in software mode. The emulator executable reported `0xC0000005` on software launches. Google's archived, checksum-verified emulator 35.6.11 failed with the same exit code on Android 14, including a one-core run with graphics disabled.

There was no reachable emulator after those attempts. The existing V1.1 APK was saved to `%TEMP%\irl-1.1.0-before-persistence-fix.apk` for baseline Android reproduction. Live swipes, real Usage Access sampling, switching, lock and unlock, virtual reboot, channel or permission changes, the instrumentation APK, and Android screenshots could not be exercised for 1.2. The physical phone was left out of this run. The public ProLearn listing provides no implementation or persistence details and the app could not be installed through Google Play. Android 14 permits swiping most ongoing notifications. Background scheduling, OS force-stop, battery restrictions, and user settings still govern delivery. [Android 14 dismissal behavior](https://developer.android.com/about/versions/14/behavior-changes-all#non-dismissable-notifications) · [Android alarm timing](https://developer.android.com/develop/background-work/services/alarms) · [ProLearn listing](https://play.google.com/store/apps/details?id=app.prolearn) · [Environment](../artifacts/verification/1.2/environment.log) · [Android 14 launch log](../artifacts/verification/1.2/emulator-api34.stdout.log) · [Archived emulator launch log](../artifacts/verification/1.2/emulator-api34-archive-single.stdout.log)

### Reproduction on an accelerated Android emulator

Use a fresh Android 14 or newer AVD and its explicit emulator serial. Run the same procedure against V1.1 first and then run against 1.2 on another fresh instance or after resetting the disposable emulator. While IRL is in the background, leave the display awake, swipe the overall card twice, and let real active time accumulate between swipes. Check the stable notification key and verify the new title's measured time. The script also collects shade images, relevant Logcat entries, and results for lock, reboot, permission revocation, and stopping monitoring. Run the compiled Android suite separately on the same Android version.

```powershell
$adb = "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe"
python .\verification\1.2\verify_emulator_awareness.py --adb $adb --serial emulator-5554 `
  --apk .\app\build\outputs\apk\debug\app-debug.apk --output .\verification\1.2\live
& $adb -s emulator-5554 install -r -t .\app\build\outputs\apk\androidTest\debug\app-debug-androidTest.apk
& $adb -s emulator-5554 shell am instrument -w -r com.irl.app.test/androidx.test.runner.AndroidJUnitRunner
```

Also test disabling only the overall Android notification channel through Android Settings while Usage Access remains granted. Use Creator Tools diagnostics to confirm successive real usage samples while the channel is disabled, then re-enable it. Creator Tools' **Post milestone test** can accelerate a separate sample sequence on a dedicated channel. The simulation leaves tracked totals untouched. Exact real timing and Android delivery must be evaluated separately.

### Build and asset verification

| Check | Actual result |
| --- | --- |
| Gradle delivery | Debug APK, debug instrumentation APK, unsigned release APK, and unsigned release bundle built successfully. [Final build log](../artifacts/verification/1.2/final-build.log) |
| JVM | 44 tests passed in eight suites. This includes the two red-to-green regressions, repeated simulated overall dismissals, lock and reboot event accounting, import path input validation, contextual image selection, persistence, and rewards. |
| Android instrumentation | Built successfully. The device suite is unexecuted for 1.2. It includes a simulated Creator publication and cancellation test and the native task notification flow with assertions for exactly two task controls. |
| Android lint | Zero errors and nine warnings. |
| APK and AAB audit | Debug signature verified. Both APKs retain `com.irl.app`, version code `3`, and omit Internet, foreground-service and broad package-visibility permissions. APK and AAB JPEGs match source by SHA-256. All five professional image bytes match V1.1. Each artifact contains 14 licensed replacements and the full attribution file. Creator controls and private importer markers appear only in the debug APK. [Package audit](../artifacts/verification/1.2/package-audit.log) |

## Version 1.1 verification

The delivery build is IRL 1.1.0 (`versionCode=2`, `com.irl.app`). Device verification used a TECNO LH8n running Android 14 (API 34) over USB. Earlier 1.0 results are archived below.

| Check | Result |
| --- | --- |
| Build | Passed `assembleDebug`, `assembleDebugAndroidTest`, `testDebugUnitTest`, `lintDebug`, `assembleRelease`, and `bundleRelease` using the Gradle 9.6.0 wrapper. |
| JVM tests | 40 passed across seven suites, including active time, app visit eligibility and deduplication, preference migration, notification selection, tasks, rewards, and creator simulations. |
| Android and Compose tests | All 14 passed on the delivery APK in airplane mode with Wi-Fi disabled and no active default network. |
| Android lint | Zero errors and nine warnings about available dependency updates and a redundant SDK version check. |
| Packaging | The debug APK signature verified. The release APK and AAB are unsigned and omit the debug Creator implementation. All three artifacts package the same 55 JPEGs, with SHA-256 hashes matching the source files. The packaged manifests omit Internet permission. |
| Specification | Both complete briefs are present in `PROJECT_SPEC.md`. The V2 brief takes precedence where requirements changed. |
| In-place data upgrade | Installed V2 over V1 with `adb install -r`. Confirmed the package and version on-device and found the previously created task with its duration intact. The Room schema remains at version 1. Separate JVM checks cover the legacy settings migration. |
| Cold reboot | The original unfinished test task and its ongoing notification returned after Android user unlock without opening IRL. The notification appeared after the first 25-second post-unlock check. |
| Creator notification controls | All four Settings buttons posted independent Android samples for overall awareness, app awareness, tasks, and weekly rewards. Android reported the BigPicture template for a Creator preview. |

The offline suite exercised Android Usage Access, notification RemoteInput and all three timer presets, task completion, cancellation, and dismissal, concurrent XP redemption and rewards, local persistence, image decoding for all 55 resources, and Creator purchase isolation. Compose tests covered permission-denied onboarding, settings controls and pack previews, tab scroll restoration, light and dark themes, and large text.

The phone's original network settings and Creator Mode state were restored after testing. The two named temporary V2 tasks and four Creator samples were removed.

### Live awareness on Android 14

- Enabling access produced the ongoing overall awareness card and saved the activation timestamp. The card retained notification ID `1` across successive five-minute milestones, with notices at 40 and 45 recorded minutes.
- The persisted total did not change during a 28-second display-off observation. Active tracking resumed after unlock. Android reported the Calculator resume event just before its unlock event.
- After Calculator accumulated more than fifteen unlocked minutes and was reopened, normal background scheduling posted **Calculator — 16 min** on the separate app awareness card (ID `2`). Both cards were present at once. The run crossed the threshold before delivery, consistent with Android batching the inexact alarm.
- The live run restored the prior IRL Usage Access and USB screen-awake settings.

### Android platform limits

- Awareness uses an inexact, non-waking alarm and periodic maintenance. Android controls when the app can run. An update may arrive late under battery restrictions, idle modes or OEM background policies. The next sample uses the observed events and publishes the latest eligible state once.
- If Android omits or delays usage events, IRL can undercount or defer a card. Package visibility also controls which application labels and icons are available. Notification permission, channel settings and lock-screen privacy are controlled by Android.
- Some Android versions permit swiping an ongoing card away. Eligible later activity can update the card. Task alarms are a separate path and depend on Android alarm permissions and device policy.
- Physical verification used one Android 14 phone. Remaining checks include passive timing and notification display across other Android versions and OEMs, visual comparison of expanded notification layouts across all tones, launcher icon previews, actual swipe-to-dismiss followed by a later eligible repost, and sustained monitoring-off behavior. JVM checks cover rapid return deduplication and the preference migration. The in-place smoke test verified one V1 task. Broader pre-upgrade settings and rewards coverage remains open.

## Version 1.0 archive

## Hardware

Device checks run on a connected TECNO LH8n running Android 14 (API 34). The Windows host had no active hypervisor. The Android 17 virtual device stayed offline in the first software attempt and exited before boot in the second. Other Android versions and OEM background policies are outside this device run.

## Test coverage

| Check | Result |
| --- | --- |
| Gradle build and packaging | Passed. Debug APK, instrumented-test APK, unsigned release APK, and unsigned release AAB produced. |
| JVM tests | 32 passed, zero failures, including four reminder regressions. |
| Android and Compose tests | 9 passed on Android 14 after installing the delivery debug APK. |
| Airplane-mode device run | 9 passed on Android 14 with airplane mode enabled, Wi-Fi disabled, and no default network. Original network settings restored. |
| Cold reboot recovery | Passed. New boot identifier, boot receiver delivery, and the original unfinished task and notification verified before launching IRL. |
| Live screen-time reminder | Passed. On the updated debug build, measured Android usage crossed a one-minute custom goal and posted a screen-time notification. Original goal and Usage Access state restored. |
| Android lint | Zero errors and nine warnings. Warnings flag newer dependencies and the adaptive icon resource qualifier. |
| Debug APK verification | Signature verified using APK Signature Scheme v2. The packaged manifest has no Internet or foreground service permission. |

| Suite | Coverage |
| --- | --- |
| JVM | Interactive usage unions, overlapping activities, reboots and missing timestamps, DST and day boundaries, reminder thresholds and cooldowns, quiet hours, notification copy rotation, task transitions, weekly comparisons, reward tiers, and incomplete data. |
| Android integration | Android Usage Access grant and denial with actual activity events, native RemoteInput and all duration actions, notification completion and cancellation, dismissal without completion or immediate repost, WorkManager uniqueness, concurrent weekly payout and XP spending, task restoration, DataStore, and local data reset. |
| Compose instrumentation | Onboarding without permissions, empty Home, task creation and completion, navigation to Rewards and Settings, light and dark themes, and large fonts. |

## Device validation

The live dark Home rendered a real usage total that moved from one to three minutes. A temporary 30-minute task and its ongoing notification were present after IRL's background process was killed and a different process launched. The same task and notification returned after a full reboot and Android user unlock without opening IRL. A separate one-minute task reached the elapsed state while IRL was backgrounded. Its elapsed notification was present and its completion timestamp remained unset. The phone's existing alarm permissions were used. Visual review covered the live Home screen. Automated Compose checks covered both themes and larger text.

The offline run exercised real Usage Access events, native notification replies and duration actions, Room task persistence, and reward evaluation and redemption against controlled data. It used the same delivery APK over USB.

The OEM notification shade did not reach the idle state required by the UI inspection tool. The automated Android suite tests the platform RemoteInput and PendingIntent actions. It confirmed that the cancellation action persists the cancelled status and that the dismissal callback leaves the task active without immediately reposting its notification. Manual keyboard interaction and physical swipe dismissal in that shade are outside the verified coverage. Precise-alarm special access, a live timezone change, and other OEM background policies were not exercised on hardware.

Use the following cases for further validation on different devices:

1. Start with a fresh install. Skip both permissions, grant them individually, reopen IRL, and then revoke each one. Check the dashboard and monitoring status after each change.
2. Unlock the phone and use a few apps, then lock it and resume. Compare the resulting aggregate with the known interval and Android’s activity events. Repeat with split screen and with an excluded educational app. Verify that eligible usage and total usage are distinct and that the dashboard does not list apps.
3. In the notification shade, submit a task and select each of the three presets. Test completion, extension, cancellation, swipe dismissal, and a follow-up. Confirm an elapsed timer leaves the task unfinished. Compare expiry with and without exact alarm access.
4. Start an unfinished task, terminate the process without force-stopping it, and then reboot. Check recovery after unlocking. Check quiet hours, monitoring pause, and battery-restricted operation.
5. Enable airplane mode and repeat tracking, reminders, task creation, and rewards on controlled local data. Verify that partial weeks do not issue XP and that a completed period cannot issue XP twice.
6. Repeat the core screens in light and dark themes with a large font size. Inspect edge-to-edge content, labels, contrast, reduced motion, and the adaptive launcher icons. Inspect actual screenshots on the device before sign-off.

Run the Android and Compose instrumented suites with `gradlew.bat :app:connectedDebugAndroidTest` once ADB shows a usable test target.

## Known platform limits

- Screen-time reminders use sampled usage events. Android can delay the background check.
- Some devices omit the keyguard events needed to verify historical coverage, for example when configured without a screen lock. IRL can show partial current usage where supported. Only confirmed eligible minutes count toward reminders. Incomplete weeks cannot earn XP.
- Task expiry is persisted even when delivery is delayed. Precise reminders require optional special access on supported Android versions.
- Direct replies and duration buttons use Android's native controls. Reaction images are static in the notification shade. The optional in-app preview can animate locally.
- Background operation depends on access, Android scheduling, and device policy. IRL cannot resume scheduled work while Android considers the app force-stopped.
