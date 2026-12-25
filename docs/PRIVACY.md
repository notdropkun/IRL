# IRL privacy

IRL stores tasks, settings, aggregate usage and reward records on your device. The app has no account, analytics, advertising, or cloud service. Android Usage Access lets IRL read supported usage events and measure time. IRL does not access app content, messages, browsing history, or credentials.

**Phone Gate and Reels (optional).** Both features work offline and use a local Accessibility service plus, optionally, Android's "Display over other apps" permission. The Accessibility service reads window changes, package names, scroll direction, view-id resource names, and class names only to (a) detect when the screen is unlocked and (b) recognize the dedicated Reels, Shorts, Facebook Reels, and Spotlight viewer containers. It never reads on-screen text, content descriptions, messages, keystrokes, or credentials, and nothing is sent anywhere. Phone Gate stores the current session locally (topic, optional custom reason, timers, extra minutes); Reels stores a local daily count and bonus. Both are cleared by **Delete all local data**, Phone Gate clears when you end a session or turn the feature off, and Reels resets automatically at each local calendar day.

IRL keeps your essential-use, muted and social app selections on the device. It uses Android's scoped list of launchable apps, local foreground events, and available app categories to suggest social apps and deliver the reminders you select. Muting an app keeps it in the overall total and quiets interruptions. App awareness keeps the minimal milestone and repeat-suppression state. The Home dashboard shows aggregate time.

Notifications can show a task title or app name. Your Android notification and lock-screen settings control where that information is visible. Image packs are bundled with the app and require no network or uploads.

The Phone Gate keeps its active reason and timer in a private local preference file so the unlock prompt and floating pill stay in sync across the app and the Accessibility service. Reopening-loop prompts use recent foreground events without saving an app-by-app list of visits. The home-screen widget can display an estimate from two comparable weeks in your launcher. Daily recap and IRL Moments are optional Home cards generated on the device.

The mascot uses local time and a small local history of greeting IDs to vary interactions. Optional voice and sound effects play on the device. To share an achievement, preview a rank card and choose what to include before opening Android's Sharesheet. Cards exclude individual app history and task titles.

Creator builds keep their test balance, simulated purchases, and preview settings in a separate local store. A Creator import copies only the selected images into private storage, normalizes them without their original metadata, and uses them locally for notifications while Creator Mode is enabled. The Settings export and normal progression contain genuine data.

IRL disables app backup and excludes its files from Android data transfer. You can export a JSON copy to a location you choose through Android's document picker. You can also confirm **Delete all local data** in Settings to remove IRL's stored data. Exports you already saved and Android's own Usage Access records remain under your control.
