<div align="center">

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/media/readme-logo.png">
  <img src="docs/media/readme-logo-charcoal.png" alt="IRL" width="240">
</picture>

<p><strong>Put the phone down. Go live your life.</strong></p>

<p><sub>Android 10 and up&nbsp; ·&nbsp; MIT licensed&nbsp; ·&nbsp; No internet permission</sub></p>

</div>

IRL is a screen time app for Android. It measures where the hours actually go, gives you one goal to hold and a few short tasks to keep, then gets out of the way.

![A running task, the rank screen and today's screen time](docs/media/readme-hero.png)

There is no `INTERNET` permission in the app. No accounts, no ads, no analytics, no server, nothing to sign up for. What it measures stays on the phone.

## What it does

**Home.** Today's screen time against a goal you set yourself, and the last seven days as a chart. A day the app could not measure stays missing instead of turning into a zero, and today is marked partial while it fills. Two optional cards add a recap of yesterday and one IRL Moments idea for something to do instead.

**Tasks.** A task is a name and a timer: 5, 15 or 30 minutes, or any length up to a day. Timers are stored as deadlines, so a running task survives a reboot. Pause it, extend it, mark it done or cancel it.

**Ranked.** Eight tiers, Bronze to IRL Legend. A complete week where you held your goal earns a point, and so does a week that beat a comparable week by 5% or more. Points never go down. Tap the emblem for the full-screen rank reveal, or share the rank card as a square or a story. The card carries no usage history.

**Widgets.** Screen time today as a progress ring, and a task list you can tick off from the home screen. Native RemoteViews, refreshed when the app reconciles usage or a task changes.

**Notifications.** One quiet card for overall screen time that updates every five minutes of active use, and a separate card for the app you are in. Task timers carry their actions, unfinished tasks get a follow-up, weekly recaps arrive on their own channel, and milestones get a heads-up. Swipe a card away and it comes back once, silently.

**Onboarding.** Rio, the app's robot, walks through Home, Tasks, Ranked and Settings, and explains each Android permission before it is asked for. You can skip it, and replay it from Settings.

**Your data.** Export everything as JSON to a folder you choose, or delete all of it from Settings.

<div align="center">
  <img src="docs/media/readme-settings.png" alt="Settings: screen time, notifications, home preferences, appearance, ranks and unlocks, replay tutorial, Android access, privacy and data, about IRL" width="360">
</div>

## Install

There is no Play Store listing and no APK in this repository yet, so you build IRL from source.

```bash
git clone https://github.com/notdropkun/IRL.git
cd IRL
./gradlew :app:assembleConsumerDebug
```

You need JDK 17, Android SDK Platform 37, and a phone on Android 10 (API 29) or newer. [docs/BUILDING.md](docs/BUILDING.md) covers the rest: tests, lint, release signing and the Windows commands. One source tree builds two editions.

| Edition | Package | What it is |
| --- | --- | --- |
| `consumer` | `com.irl.app` | The public app. |
| `creator` | `com.irl.app.creator` | Debug build with the in-app testing panel. |

## Privacy

IRL asks for Usage Access, the Android permission that reports which app is in the foreground. That is how it measures time, and it is the only thing it reads. It does not read app content, messages, browsing history or credentials.

- **Off the device:** nothing. `INTERNET` is removed in the manifest, so the app cannot open a connection.
- **On the device:** daily totals, task history, your settings and the rank ledger.
- **Only when you choose:** a JSON export written to the folder you pick, or a rank card you share yourself.

Backup and device transfer are switched off for the app's files. [docs/PRIVACY.md](docs/PRIVACY.md) has the full detail.

## How it is built

Kotlin and Jetpack Compose, one module, Material 3. Room holds the database, DataStore the settings, WorkManager the maintenance work. There is no networking library in the app at all.

[docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) explains how the pieces fit.

## Built with

Written with Codex as a coding assistant. The product, design and release decisions are mine.

## License

The source is MIT licensed. Bundled fonts, notification images and UI audio keep their own licenses, so read [Third-Party Notices](docs/THIRD_PARTY_NOTICES.md) before redistributing.
