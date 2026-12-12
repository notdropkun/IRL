# IRL architecture

IRL is a single Kotlin Android app. `IrlApplication` owns one repository and one platform controller. `IrlViewModel` translates repository flows and Android permissions into immutable Compose screen state and routes user actions back to the repository or platform. Workers and manifest receivers use the same application-owned dependencies.

| Area | Responsibility |
| --- | --- |
| `ui` | Compose screens, navigation, typography, accessibility, and editable settings. |
| `data` | Room entities, settings in Preferences DataStore, task state transitions, usage history, and the rewards ledger. |
| `platform` | Android usage queries, notification actions, reminders, and recovery. |
| `widget` | Native RemoteViews for the launcher. Providers read aggregate records and refresh on existing reconciliation and task changes. A running task uses Android’s countdown chronometer. |

IRL 2.0 presents one home-screen widget. It reads the latest finalized, comparable weekly evaluation to display the estimated time reclaimed. The legacy provider classes remain available to the app lifecycle and Creator previews.

Room schema 3 snapshots rank qualification on each weekly evaluation. Migration rechecks retained measurements before backfilling and leaves the legacy XP ledger intact. Goal changes mark those local dates as ineligible for stable-goal qualification. Improvement compares comparable weekly evaluations and uses a fixed 5% threshold.

The mascot reads the generated catalogue from the canonical JSON under `tools/mascot`. A single foreground playback owner reads packaged FLAC and cue files. The same controller resolves the caption and static pose when audio is missing or muted. Settings persist voice and effects separately. The native dock uses a local AGSL light sample on supported Android versions and a cached Compose gradient elsewhere.

Successful platform and task actions publish ephemeral dialogue IDs with a ten-second lifetime. The companion discards cues emitted before the current resume, expired cues and cues intended for a different active route. These cues use subtitles and poses. Greeting and tap interactions use the same offline player and respect voice mute and quiet hours.

## Local usage and time

Usage accounting measures the union of foreground app intervals on an unlocked, interactive display. Android resolves installed home activities so launcher time is excluded. A foreground app can count toward total time and be excluded from goal progress. Local date boundaries split continuous use. Source gaps and uncertain reboot tails are recorded as partial. Rewards require complete, comparable seven-day periods with compatible timezone and exclusion configuration. An incomplete week can still qualify if Android supplies its missing data within the two-day reconciliation window. The store keeps daily totals and the minimum metadata needed for reconciliation and reward eligibility.

## Notification System V2

Two stable, separate Android notifications represent overall awareness and currently relevant app awareness. Overall notification updates use fixed five-minute active-usage buckets. App awareness starts at five measured minutes attributed to the current app and suppresses repeated or very brief returns. The daily goal affects context and the dashboard. App attribution is kept on-device and package details are absent from the Home dashboard.

Usage event reconciliation runs on app resume, available display and unlock events, system recovery, and periodic WorkManager maintenance. The next active milestone gets one non-waking inexact alarm and a matching in-process callback while Android keeps the process runnable. Either delivery path consumes the deadline and rearms sampling before querying Android events. An overdue alarm stays pending until consumed. Android controls process freezing and inexact alarm delivery. IRL publishes the latest eligible milestone once, even if several passed while Android delayed delivery. Task alarms continue to use their separate scheduling path. IRL does not use a foreground service.

An Android swipe uses an immutable delete intent tied to the displayed notification token. The token is separate from the one-use RemoteInput action. Each overall swipe consumes that card's token and posts a silent replacement with a fresh token and the same notification ID. A dismissed app card waits for that app's next five-minute bucket even if the user switches apps. When available, the scheduler uses the earlier of the overall and foreground-app deadlines. The notification toggle, channel, and permission gate publication. The debug diagnostics show actual reconciliation and publication state alongside a separate simulated card.

The overall notification accepts a task name through RemoteInput. IRL saves a draft in Room and offers duration buttons. Task countdowns use persisted timestamps. A dismissed notification and a completed task are separate events. Optional follow-ups use a distinct channel and preserve valid existing delay settings.

Real overall milestone advancement can publish a short-lived notification on the Screen-time pop-ups channel. The persistent card still uses its original low-importance channel and remains silent. Re-showing the main card after a swipe does not publish a pop-up. Android governs heads-up presentation and sound.

An active task swipe records its dismissal and schedules a short, non-waking restore opportunity with an in-process callback. The task's independent expiry alarm remains in place. Reconciliation restores only a still-running timer, using its original deadline. Elapsed notifications are dismissible and use the existing optional follow-up policy.

## Variants and upgrade

Gradle builds the Creator controls, synthetic reward simulation, test preferences, test notifications, and personal meme importer from the debug source set. Release code reads genuine settings and rewards directly. The debug store keeps test XP, test purchases, and cosmetic overrides apart from normal settings and Room data. Disabling Creator Mode returns to the genuine catalog and appearance. Imported images are normalized and stored privately by category and content hash.

For a performance-representative Creator APK, run `gradlew.bat :app:assembleDebug -PirlOptimizedCreator=true`. This keeps the Creator source set and debug signer, disables the Android debuggable flag, and enables R8 and resource shrinking. Regular debug builds still support debugger attachment. The public release uses its own build configuration and signer.

The Settings DataStore migration carries forward the reminder opt-out and image choice. Room’s automatic migration from schema 1 to 2 adds the nullable `tasks.pausedRemainingMillis` column. Pausing saves the remaining duration and clears the active deadline. Resuming calculates the deadline from the saved duration. Existing tasks, usage, achievements and the XP ledger carry forward.

## Schema changes

Keep exported Room schemas in `app/schemas`. For each schema change, increment the database version, add an explicit or auto migration as appropriate, and test migration from the previous released schema. Installations retain their task history and rewards ledger across upgrades.
