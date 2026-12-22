# irl.

**Put the phone down. Go live your life.**

IRL is a screen time app for Android. It shows you where the hours actually go, then helps you put the phone down: one daily goal, short focus tasks with timers, and a rank that only moves when your weeks improve.

![Three screens of the app: a running task, the rank screen and the home screen](docs/media/readme-hero.png)

The app has no `INTERNET` permission. No accounts, no ads, no analytics, no server. What it measures stays on the phone.

## what it does

**Home.** Today's screen time against a goal you set yourself, and the last seven days as a chart. Days the app could not measure show as missing rather than as a zero, and a day that is still filling is marked as partial. Two optional cards add a recap of yesterday and one offline activity prompt.

**Tasks.** A task is a name and a timer: 5, 15 or 30 minutes, or any length up to a day. Timers are stored as deadlines, so a task keeps running through a reboot. Pause, extend, mark done or cancel.

**Ranked.** Eight tiers, from Bronze to IRL Legend. A complete week where you held your goal earns a point, and so does a week that beat a comparable week by 5% or more. Points never go down. Tap the emblem for the full-screen liquid metal rank reveal, or share a rank card as a square or a story image. The card carries no usage history.

**Widgets.** Screen time today as a progress ring, and a task list you can tick off from the home screen. Native RemoteViews, refreshed when the app reconciles usage or a task changes.

**Notifications.** One quiet card for overall screen time that updates every five minutes of active use, a separate card for the app you are in, task timers with their actions, weekly recaps, and a heads-up channel for milestones. Swipe a card away and it comes back once, silently.

**Onboarding.** Rio, the app's robot, tours the four tabs and explains each Android permission before it is asked for. Skippable, and replayable from Settings.

**Your data.** Export everything as JSON to a folder you choose, or delete all of it from Settings.

![Settings: screen time, notifications, home preferences, appearance, ranks and unlocks, plus privacy and data controls](docs/media/readme-settings.png)

## install

IRL runs on Android 10 and up.

There is no APK in this repository and no published release yet, so for now the way to get it is to build it: [docs/BUILDING.md](docs/BUILDING.md) has the commands. A build produces two editions from the same code.

| Edition | Package | What it is |
| --- | --- | --- |
| `consumer` | `com.irl.app` | The public app. |
| `creator` | `com.irl.app.creator` | Debug build with the in-app testing panel. |

## privacy

IRL asks for Usage Access, the Android permission that reports which app is in the foreground. That is how it measures time. It does not read app content, messages, browsing history or credentials.

- Sent off the device: nothing. The app cannot open a connection, because `INTERNET` is removed in the manifest.
- Kept on the device: daily totals, task history, your settings and the rank ledger.
- Shared only when you choose: a JSON export written to the folder you pick, or a rank card you share yourself.

Backup and device transfer are switched off for the app's files. More detail in [docs/PRIVACY.md](docs/PRIVACY.md).

## how it is built

Kotlin and Jetpack Compose, one module, Material 3. Room for the database, DataStore for settings, WorkManager for maintenance. There is no networking library in the app at all.

Build, test, lint and release steps are in [docs/BUILDING.md](docs/BUILDING.md).

## built with

Written with Codex as a coding assistant. The product, design and release decisions are mine.

## license

The source is MIT licensed. Bundled fonts, notification images and UI audio keep their own licenses, so read [Third-Party Notices](docs/THIRD_PARTY_NOTICES.md) before redistributing.

More: [Architecture](docs/ARCHITECTURE.md) · [Privacy](docs/PRIVACY.md) · [Third-Party Notices](docs/THIRD_PARTY_NOTICES.md) · [Test Report](docs/TEST_REPORT.md)

