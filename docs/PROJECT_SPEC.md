> The [IRL 2.0 master specification](IRL_2.0_SPEC.md) takes precedence over conflicting milestone guidance below. The 1.3 and 1.2.2 notification rules continue to apply where IRL 2.0 preserves delivery and restoration.

## Current development update

- Default to the frosted mint and charcoal appearance. Preserve the existing earned Glass theme as an alternate finish, plus Twilight glass and all cosmetic unlocks. Keep light, dark and system appearance and make motion optional.
- Show a skippable interactive tutorial at first launch with an IRL mascot, usage and notification explanations, sample tasks and tones, weekly rewards and Android permission choices. Let returning users replay it from Settings. Tutorial samples do not modify task history, preferences or rewards.
- Measure each day between consecutive local midnights, including daylight-saving transitions. Split continuous sessions at the boundary. Scope the persistent card, its confirmed total and its five-minute milestones to that date and timezone. Restore it silently after a swipe, re-read the clock after restart or a timezone change, and keep task deadlines independent of the usage day. Use confirmed usage for reminders. Repair historical totals only when comparable Android events cover the interval. Keep existing reward transactions and unlocks.
- Offer an optional reopening-loop prompt on the individual app card after at least three observed visits in ten minutes and five measured minutes in that app. Honor the current swipe bucket and a thirty-minute loop cooldown. A preset phone intention can appear once at an overall milestone ten minutes to two hours after selection. Reuse existing channels and keep all processing on-device. Mild, Unhinged and Menace change Chaotic copy and its selection from the approved reactions. Casual and Minimal retain their professional art.
- Provide native daily screen time, active task and weekly progress widgets. Honor hidden comparisons and missing measurements. Use the system countdown display for running tasks. The active task widget can mark its displayed task done. In Tasks, pausing saves the remaining duration and resuming establishes a new deadline. Preserve RemoteInput, 5/15/30-minute presets, active-card restoration, expiry and follow-up behavior.
- Home can show the previous completed calendar day’s recap and a rotating offline activity suggestion. Both are off by default. The recap labels partial days, counts locally completed tasks, and compares against available complete days within the previous week. Rewards add Twilight glass, Iris accents and the Dusk launcher icon through the existing XP system.
- Debug Creator Tools can exercise the midnight boundary, contextual notifications, native widget layouts, sample recap and cosmetic unlocks using isolated fixtures. Public release identity and signing follow the existing release process.

## Chaotic copy and meme approval

Write Chaotic messages in a conversational, playful voice. Base references to usage, app returns, and task progress on data IRL has actually measured or recorded. Rotate jokes even when the numbers in the rendered copy change. Preserve the copy and media of the other tones.

Prepare a numbered visual preview of 15–20 authentic, recognizable reaction memes with source and reuse information. The creator approved all 15 candidates from the first sheet and revised second sheet. Integrate those exact source images into Chaotic Mode.

## 1.3 heads-up reminders and active task timers

Each newly reached five-minute overall active-usage milestone can post a brief heads-up reminder through a separate Android channel. The ongoing overall card and its immediate swipe restoration continue to use the original notification. Android notification permissions, channel settings, and delivery policies control the pop-up.

A swipe while a task timer runs defers that task card until its next restore opportunity. The countdown continues using the original deadline. At expiry, the same task becomes a normal dismissible notification with Mark done and Cancel. A swipe after expiry never schedules active-timer restoration. The existing optional follow-up policy is independent.

## 1.2.2 overall and individual awareness

Restore the overall notification after every swipe as soon as Android delivers its dismissal event. Reuse the same silent notification ID. The five-minute active-time milestones still update the measured total. Each valid dismissal can trigger one restoration. Explicit monitoring or notification disablement and Android controls still apply.

The app-specific card becomes eligible after five active minutes attributed to an app. A swipe keeps that app's card hidden until its next five-minute active-use milestone, including when the user switches away and returns. Its background schedule continues to follow measured active use and Android delivery.

# PROJECT: IRL — In Real Life

## 1. Your role

Act as a senior Android software engineer, UI/UX designer, product architect, QA engineer and digital wellbeing product specialist.

Your objective is to design, develop, test and deliver a fully functional, polished, native Android application named IRL.

Do not merely create a UI prototype, mockup, static demonstration or development tutorial. Implement the actual working application with functional Android system integrations.

Work independently through implementation, debugging, testing and refinement. Make sensible technical decisions when necessary, document those decisions, and avoid asking unnecessary questions.

Inspect the existing project and development environment before making changes. If no project exists, initialize one.

## 2. Product identity

- Application name: IRL
- Full meaning: In Real Life
- Wordmark: irl.
- Tagline: More life. Less scrolling.
- Category: Digital wellbeing and productivity
- Target audience: Gen Z, students and everyday smartphone users
- Platform: Native Android
- Core philosophy: Awareness over restriction

IRL helps users become conscious of their screen time and encourages intentional phone usage without forcibly blocking applications.

The application should make people feel better about their progress, not guilty about their previous behaviour.

IRL should ultimately succeed by reducing the need for users to interact with IRL itself.

## 3. Non-negotiable product requirements

- Never block applications.
- Never forcibly close applications.
- Never lock the user's phone.
- Never shame users for their screen time.
- Never display a most-used-apps leaderboard, graph or list.
- Never penalize users for increased screen time.
- No mandatory accounts or registration.
- No advertisements.
- No subscriptions.
- No cloud dependency.
- No external AI API dependency.
- All core features must work completely offline.
- No unnecessary Android permissions.
- No addictive engagement mechanics.
- Always allow users to pause reminders, cancel tasks and control monitoring.

## 4. Technology stack

Use native Android development rather than a website, PWA, WebView wrapper or simulated application.

Preferred technologies:

- Kotlin
- Android Studio
- Jetpack Compose
- Material 3 foundation with a custom visual design system
- Gradle Kotlin DSL
- MVVM architecture
- Unidirectional data flow
- Kotlin Coroutines
- StateFlow and Flow
- Room Database
- Preferences DataStore
- UsageStatsManager
- NotificationCompat
- RemoteInput
- PendingIntent
- BroadcastReceiver
- WorkManager
- AlarmManager where justified
- Compose Navigation
- Compose Animation
- Dependency injection using Hilt or an appropriately lightweight alternative

Use a maintainable, modular architecture.

Prefer the latest stable compatible Android SDK and dependencies available in the environment. Verify versions against official documentation. A proposed minimum SDK is Android 10, API 29, unless a better compatibility decision is justified.

Do not blindly add dependencies. Avoid unnecessary frameworks and excessive application size.

## 5. Visual design direction

Create a premium, Apple-inspired visual experience using original design elements.

The design should feel like a combination of modern iOS glass interfaces, premium digital wellbeing applications and clean contemporary typography.

Do not simply use default Material Design components without customization.

Design characteristics:

- Frosted glass surfaces
- Translucent cards
- Soft background gradients
- Layered visual depth
- Floating navigation bar
- Large rounded corners
- Thin, elegant borders
- Subtle ambient lighting
- Minimal shadows
- Generous whitespace
- Smooth spring animations
- Refined micro-interactions
- Subtle haptic feedback
- Responsive layouts
- Edge-to-edge interface
- Beautiful light and dark themes
- Accessible text contrast
- Support for reduced motion and large text sizes

Avoid excessive blur, neon colours, cluttered gradients, overdesigned cards, generic AI dashboard layouts and distracting animations.

Use efficient approximations of glass effects on lower-powered devices where real-time blur would negatively affect performance.

### Colour palette

Primary mint: #B9E9C9

Secondary sage: #78B99B

Dark background: #101113

Dark surface: #1D1F22

Light background: #F0F2F5

Light surface: #FFFFFF

Soft mint surface: #E0EDE5

Use these as the initial brand palette and derive accessible theme tokens for both modes.

### Typography

Use Inter, Manrope or another appropriately licensed modern sans-serif font.

Typography should feature large screen-time figures, clear information hierarchy, restrained headings, readable body text and consistent spacing.

Bundle any required fonts locally.

### Branding

Use the lowercase wordmark “irl.” throughout the application.

Create an original minimal adaptive app icon based on the IRL identity, with appropriate foreground, background and monochrome assets.

Do not use copyrighted Apple assets.

## 6. Navigation

The application should have three primary tabs:

1. Home
2. Tasks
3. Rewards

Settings should be accessible from the top-right corner of the Home screen.

The bottom navigation should be floating, rounded, visually lightweight and glass-inspired.

Use smooth but restrained transitions between destinations.

## 7. Home screen

The Home screen should be peaceful, minimal and progress-oriented.

Include:

- IRL wordmark.
- Settings button.
- Short welcoming message.
- Today's total screen time.
- Customizable daily screen-time goal.
- Circular progress visualization.
- Time reclaimed this week.
- Weekly screen-time progress.
- Minimal seven-day screen-time graph.
- Active task preview.
- Quick task creation option.

Do not include:

- Most-used applications.
- Individual app usage rankings.
- App-specific usage graphs.
- Red warning cards when a goal is exceeded.
- Shame-based comparisons.
- Negative productivity scores.

If the user exceeds their goal, display neutral, supportive messaging rather than alarming warnings.

Examples:

“Today's been a busy one.”

“Make the rest of your day intentional.”

“Your goal is a guide, not a rule.”

Allow users to hide progress comparisons if they find them stressful.

All dashboard statistics must come from actual local data. Do not use fabricated statistics in the production interface.

Handle loading states, missing permissions, insufficient historical data and empty states gracefully.

## 8. Screen-time tracking

Implement real Android screen-time tracking.

Use UsageStatsManager and relevant supported usage events to determine foreground interactive usage.

Clearly define what counts as screen time. Avoid double-counting overlapping application activity, split-screen sessions or background processes.

Requirements:

- Track total daily screen time.
- Maintain historical daily usage totals.
- Support weekly aggregation.
- Handle midnight rollover.
- Handle timezone changes.
- Handle daylight-saving changes where applicable.
- Handle device restarts.
- Handle missing or incomplete usage records.
- Avoid duplicate usage accounting.
- Reconcile recent usage data when the application is reopened.
- Clearly communicate when usage information is incomplete.
- Exclude non-interactive background activity wherever technically possible.

If feasible, support optional exclusion of educational, work, accessibility and essential communication usage from reduction goals.

Do not show excluded application names or app rankings on the Home screen.

Store only the minimum usage data necessary for the product.

Do not read the contents of other applications.

Do not use accessibility services, overlays, root access or other intrusive workarounds merely to circumvent Android background restrictions.

## 9. Screen-time goals and reminders

Allow users to customize their daily screen-time limit.

Provide recommended presets alongside a custom duration field.

Allow users to configure:

- Daily screen-time goal.
- Reminder frequency.
- Continuous usage reminder interval, where reliably supported.
- Quiet hours.
- Notification personality.
- Monitoring status.
- Whether meme notifications are enabled.
- Whether follow-up task reminders are enabled.

When a user reaches a configured threshold, IRL should send a notification that makes them aware of the time spent.

Do not block their current application.

Do not force them to take a break.

Avoid notification flooding.

Implement deduplication, cooldowns and sensible reminder limits.

If Android delays monitoring because of battery or background restrictions, do not falsely claim real-time precision.

## 10. Notification-first experience

Notifications are the primary unique selling point of IRL.

The user should be able to interact with IRL and create tasks without needing to enter the main application.

### Desired task creation interface

Ideally, a notification should contain:

- A humorous notification title.
- A short message.
- A field where the user can type their own task.
- A duration selector positioned beside the text field.
- Three duration presets: 5 minutes, 15 minutes and 30 minutes.

Example:

Title: “side quest unlocked.”

Message: “the algorithm can wait. got something to do?”

Task field: “Type your task…”

Duration presets: 5 min / 15 min / 30 min.

The exact inline text field and adjacent dropdown are design intentions. Android's native notification system may not permit their exact implementation.

Do not fake unsupported functionality.

### Required native fallback

Use Android RemoteInput for direct text entry inside the notification shade.

Implement a reliable notification-only workflow:

1. IRL displays a screen-time reminder.
2. The user taps Add task.
3. The user types a custom task using native notification text input.
4. The entered task is saved as a draft.
5. The notification updates to offer three duration actions: 5 min, 15 min and 30 min.
6. The user selects a duration.
7. IRL creates the task and starts its timer.
8. The notification updates to show the active task.

Where technically supported, explore duration-labelled RemoteInput actions as an alternative shorter workflow.

Prefer whichever supported native implementation provides the most intuitive and reliable experience.

No main application launch should be required for ordinary task creation.

Do not attempt to replace Android's native keyboard or force unsupported dropdowns into notifications.

## 11. Task management

Users must be able to create their own tasks, such as:

- Finish homework.
- Read a chapter.
- Clean my desk.
- Practice guitar.
- Take a short walk.
- Complete an assignment.

Every task should contain:

- Unique identifier.
- Task title.
- Creation timestamp.
- Selected duration.
- Start timestamp.
- Target completion timestamp.
- Task status.
- Completion timestamp, when applicable.
- Reminder state.

Suggested statuses:

- Draft
- Active
- Time elapsed
- Completed
- Cancelled

Tasks should support:

- Creation from notifications.
- Creation inside the application.
- Editing.
- Completion.
- Cancellation.
- Task history.
- Optional deletion.

The Tasks screen should have a clean design with active and completed sections.

## 12. Active task notifications

When a task starts, display an active task notification containing:

- Task name.
- Remaining time, where supported.
- Completion action.
- Cancel action.
- Optional extend action.

Use a checkbox-like completion action with a clear label such as “Mark done” or “Complete.”

If a real interactive checkbox is unsupported in a native notification, use the closest supported action.

The notification should preferably remain visible while the task is unfinished.

Android may allow users to dismiss ongoing notifications. Therefore:

- Persist the task independently of its notification.
- Dismissing a notification must not automatically complete the task.
- Allow an optional follow-up reminder after a configurable interval.
- Respect quiet hours and user notification preferences.
- Never immediately recreate a notification repeatedly after dismissal.
- Never bypass Android's notification controls.
- Stop reminders when the task is completed or cancelled.

When a timer expires, do not automatically mark the task as completed.

Display a friendly notification offering completion, extension or cancellation.

Example:

“time's up. done or need a little longer?”

Restore unfinished tasks after application process death and device restart, subject to Android restrictions.

Use timestamp-based timers rather than depending on a continuously running countdown loop.

## 13. Notification personality

The application interface should feel calm and premium.

Notifications should feel humorous, slightly chaotic, witty, relatable and human.

Avoid generic AI motivational language, repetitive messages, forced slang and robotic productivity advice.

Use primarily short, lowercase conversational text.

Examples of acceptable notifications:

- “the algorithm can wait.”
- “side quest unlocked.”
- “bro discovered infinite scroll.”
- “intermission. even movies get one.”
- “plot twist: there's a world outside this screen.”
- “the reels will survive without you.”
- “just checking in. it's been 30 minutes.”
- “your daily dose of pixels has been delivered.”
- “the algorithm lost this round.”
- “common irl w.”
- “new week, fresh save file.”
- “grass has officially been touched.”
- “one less thing on the mental to-do list.”
- “quest complete. go do your thing.”

Humour must target scrolling habits or algorithms, never the user's character, intelligence or worth.

Do not shame users or describe them as failures.

Provide notification personalities:

1. Chaotic — meme-inspired, playful humour.
2. Casual — friendly conversational reminders.
3. Minimal — direct, informative reminders.

Create a sufficiently varied offline notification content library, categorized by notification event and personality.

Avoid recently repeated messages.

## 14. Meme and GIF support

Include optional humorous visual notifications.

Requirements:

- Bundle media locally.
- Use original, public-domain or appropriately licensed assets.
- Use static reaction images for Android notifications where supported.
- Use BigPictureStyle where appropriate.
- Support optional locally stored GIFs or animations inside the application.
- Do not depend on online GIF or meme services.
- Do not claim animated notification GIF support when Android does not provide it reliably.
- Allow users to disable image-based notifications.

Keep image assets compressed and the application size reasonable.

## 15. Weekly reward system

Implement a fully functional offline gamification system.

Its purpose is to celebrate progress, not pressure users into continually reducing their screen time.

### Weekly evaluation

The first complete seven-day period establishes the user's baseline.

Every subsequent complete seven-day period is compared against the previous comparable period.

Calculate percentage reduction using:

Reduction percentage = ((previous weekly screen time - current weekly screen time) / previous weekly screen time) × 100.

Handle zero baselines, missing usage data and incomplete weeks safely.

Do not award artificial improvements caused by missing records, revoked permissions or tracking failures.

Award XP only once for each completed evaluation period.

Store weekly evaluations and XP transactions in the local database.

### Reward tiers

Initial proposed reward tiers:

- Positive reduction below 5%: Small Wins — 25 XP.
- 5% to below 10%: First Step — 50 XP.
- 10% to below 15%: Touch Grass — 100 XP.
- 15% to below 20%: Focus Builder — 250 XP.
- 20% to below 30%: Time Master — 500 XP.
- 30% or more: Certified IRL — 750 XP.

Only the highest applicable tier is awarded for a particular week.

These tiers must be configurable within the reward engine rather than scattered throughout the source code.

Do not provide additional incentives for extreme reductions.

Also provide positive recognition for maintaining a reasonable personal goal or consistently practicing intentional usage, so users are not encouraged to reduce screen time indefinitely.

Never penalize necessary educational, professional, accessibility or communication-related phone use.

### No-improvement handling

When screen time stays the same or increases:

- Do not deduct XP.
- Do not remove unlocked achievements.
- Do not reset existing rewards.
- Do not display failure messages.
- Do not display a negative productivity score.

Use neutral messaging such as:

“new week, fresh save file.”

“some weeks are busier than others.”

### Rewards screen

Create a premium-looking Rewards screen with:

- Total XP balance.
- Weekly recap.
- Time reclaimed.
- Percentage improvement when applicable.
- Achievement collection.
- Unlocked rewards.
- Available cosmetic rewards.
- Past weekly achievements.

Do not create an endless engagement feed or addictive reward system.

### Unlockable rewards

Allow XP to unlock local cosmetic content.

Initial proposed items:

- Additional notification meme pack: 150 XP.
- Exclusive glass theme: 250 XP.
- Alternative app icon: 500 XP.
- Additional notification personalities.
- Collectible achievement badges.

All purchases use earned in-app XP only.

No real-money purchases, randomized loot boxes, gambling mechanics or reward advertisements.

Maintain a permanent local reward transaction ledger to prevent accidental duplicate awards and incorrect balances.

### Weekly celebration notifications

Examples:

“rare screen time w.”

“you made more time for real life this week.”

“the algorithm lost this round.”

“common irl w. new achievement unlocked.”

Allow users to disable weekly celebration notifications.

## 16. Automatic startup and background operation

IRL should resume its permitted background functions after a device restart without requiring the user to open the main application every time.

Implement supported reboot handling using BroadcastReceiver and appropriate background scheduling APIs.

Requirements:

- Restore scheduled reminders after reboot.
- Restore unfinished task state.
- Reconcile usage statistics.
- Restore weekly reward evaluation scheduling.
- Persist preferences.
- Prevent duplicate background workers.
- Avoid excessive battery consumption.

Use WorkManager for suitable deferrable background tasks.

Do not use periodic WorkManager alone for precise five-minute timers.

Use AlarmManager or other appropriate supported scheduling mechanisms for task completion reminders.

Request exact alarm access only when justified, supported and compliant with relevant policies.

If precise scheduling is unavailable, provide a reliable fallback and communicate limitations.

If considering a foreground service for monitoring, verify the applicable foreground service type, permissions, current Android restrictions and distribution policies before implementing it.

Avoid permanent high-frequency polling, unnecessary wake locks and battery-draining loops.

Do not forcibly launch the application UI on boot.

Do not promise operation after explicit force-stop, permission revocation or system restrictions that prevent background execution.

Provide a monitoring status indicator that explains whether background monitoring is available, limited or paused.

## 17. Permission onboarding

Create a polished first-launch onboarding experience.

Explain why each permission is needed before directing users to grant it.

Permissions and capabilities to consider:

### Usage access

Required for actual screen-time tracking.

Open the appropriate Android Usage Access settings screen.

Detect whether access has actually been granted.

### Notification permission

Request the runtime notification permission on applicable Android versions.

Explain that this enables reminders and notification-based tasks.

### Automatic startup

Implement supported reboot handling.

Where device manufacturers impose additional auto-start controls, provide appropriate instructions or supported settings shortcuts.

Do not invent a universal Android auto-start permission.

### Battery optimization

Check whether the application's background operation is restricted.

Provide optional assistance with battery settings when appropriate.

Do not automatically bypass restrictions.

Only request direct battery optimization exemptions if the application genuinely qualifies and the request complies with applicable policies.

### Precise reminders

Request any necessary special alarm access only if the chosen implementation requires it.

Support a degraded but functional fallback when the permission is denied.

### Permission UX

- Request permissions individually.
- Explain their purpose clearly.
- Verify permission status after returning from system settings.
- Handle denied permissions without crashing.
- Allow optional steps to be skipped.
- Provide a way to revisit permission setup.
- Never repeatedly pressure users to grant permissions.

Do not request contacts, microphone, camera, location, SMS or unrelated permissions.

## 18. Settings screen

Include:

- Daily screen-time goal.
- Reminder intervals.
- Quiet hours.
- Notification personality.
- Meme notifications toggle.
- Task follow-up reminder preferences.
- Automatic startup information.
- Background monitoring status.
- Permission management.
- Battery optimization guidance.
- Appearance: system, light or dark.
- Haptic feedback toggle.
- Reduced motion option.
- Weekly reward notification toggle.
- Optional essential-use exclusions.
- Privacy information.
- Local data export, if feasible.
- Delete all local data.
- Application version.
- About IRL.

Destructive actions must require confirmation.

Settings must remain saved across restarts.

## 19. Offline architecture and privacy

Every core feature must work with airplane mode enabled.

Do not add a backend.

Do not use Firebase for core functionality.

Do not integrate remote analytics, advertising SDKs, crash-reporting trackers or external telemetry by default.

Store data locally using Room and DataStore.

Avoid adding the INTERNET permission unless a separately approved feature genuinely requires it.

Configure Android backup rules deliberately so that the promise of local-only storage is not unintentionally contradicted by automatic cloud backup.

Do not collect sensitive application content, messages, browser history or credentials.

Use appropriate Android security practices for receivers, PendingIntents, exported components and input validation.

Validate notification input and avoid trusting arbitrary external intent data.

## 20. Data architecture

Create appropriately structured local entities and repositories for:

### DailyUsage

- Local date or stable evaluation-period identifier.
- Total tracked screen time.
- Eligible screen time.
- Tracking completeness.
- Last reconciliation timestamp.

### Task

- Unique ID.
- Title.
- Duration.
- Creation timestamp.
- Start timestamp.
- Due timestamp.
- Status.
- Completion timestamp.

### WeeklyEvaluation

- Unique evaluation period.
- Previous period usage.
- Current period usage.
- Reduction percentage.
- Time reclaimed.
- Evaluation validity.
- XP awarded.
- Achievement awarded.

### RewardTransaction

- Unique transaction ID.
- XP delta.
- Transaction type.
- Associated evaluation or cosmetic reward.
- Timestamp.

### Achievement

- Achievement identifier.
- Unlock timestamp.
- Associated evaluation, where applicable.

### UnlockedReward

- Reward identifier.
- Unlock timestamp.

Use DataStore for preferences and configuration.

Use database transactions where necessary to ensure that XP awards and reward unlocks are atomic and cannot be duplicated.

Provide a clear migration strategy for future database schema changes.

## 21. Project architecture

Organize code into maintainable packages or modules, such as:

- core/designsystem
- core/database
- core/preferences
- core/notifications
- core/permissions
- data/repository
- domain/model
- domain/usecase
- feature/onboarding
- feature/home
- feature/tasks
- feature/rewards
- feature/settings
- worker
- receiver
- service, only if required

Separate platform integrations, business logic, persistence and presentation.

Make screen-time calculation, reward calculation and task state transitions independently testable.

Use meaningful identifiers and avoid unnecessary abstraction.

## 22. Performance requirements

Optimize for ordinary Android devices, including mid-range hardware.

- Fast application startup.
- Smooth scrolling.
- Efficient Compose recomposition.
- Minimal background processing.
- No unnecessary polling.
- No memory leaks.
- No unnecessary network activity.
- Efficient database queries.
- Compressed local media assets.
- Graceful degradation of expensive visual effects.
- Avoid excessive background battery drain.

Do not invent benchmark results.

Measure performance where the development environment permits and document untested areas.

## 23. Testing requirements

Implement and execute meaningful tests.

### Unit tests

Test:

- Screen-time aggregation.
- Day rollover.
- Weekly comparison.
- Reward percentage calculations.
- Every reward tier boundary.
- Zero previous-week usage.
- Missing usage data.
- Incomplete weeks.
- Duplicate reward prevention.
- XP spending.
- Task state transitions.
- Timer expiry.
- Reminder deduplication.
- Quiet-hour behaviour.
- Notification message rotation.

### Integration tests

Test:

- Room persistence.
- DataStore preferences.
- Notification input processing.
- Task creation through notification actions.
- Task completion.
- Background worker scheduling.
- Task restoration.
- Reward transaction integrity.

### UI tests

Test:

- Onboarding.
- Home screen.
- Task creation.
- Task completion.
- Rewards screen.
- Settings.
- Light and dark themes.
- Empty states.
- Permission-denied states.
- Large font sizes.

### Device and emulator validation

Where the environment permits, verify:

- Fresh installation.
- Airplane mode.
- Usage access grant and denial.
- Notification permission grant and denial.
- Notification-only task creation.
- All three task duration presets.
- Notification dismissal.
- Reminder restoration.
- Application process death.
- Device restart.
- Background restrictions.
- Timer scheduling.
- Timezone changes.
- Screen-time reconciliation.
- Actual weekly reward evaluation using controlled test data.

Never report a test as passed unless it was actually executed successfully.

## 24. Development execution plan

Work through the following milestones.

### Milestone 1 — Environment and project foundation

- Inspect the current workspace.
- Verify Android SDK, JDK, Gradle and build tools.
- Initialize or repair the project.
- Establish architecture.
- Create the design system.
- Confirm that the project builds.

### Milestone 2 — Core tracking and permissions

- Implement onboarding.
- Implement usage access handling.
- Implement real screen-time calculation.
- Implement local persistence.
- Build the functional Home screen.

### Milestone 3 — Notifications and tasks

- Implement notification channels.
- Implement reminder scheduling.
- Implement RemoteInput task creation.
- Implement duration actions.
- Implement task timers.
- Implement completion and cancellation.
- Implement the Tasks screen.
- Verify background behaviour where possible.

### Milestone 4 — Weekly rewards

- Implement weekly usage evaluation.
- Implement the reward engine.
- Implement XP transactions.
- Implement cosmetic unlocks.
- Implement achievements.
- Build the Rewards screen.

### Milestone 5 — Personalization

- Add notification personalities.
- Add local meme assets.
- Add theme unlocks.
- Implement appearance settings.
- Refine animations and haptic feedback.
- Polish the complete interface.

### Milestone 6 — Reliability

- Implement restart recovery.
- Handle permission changes.
- Handle missing usage data.
- Validate notification scheduling.
- Fix bugs.
- Optimize background battery usage.
- Verify privacy requirements.

### Milestone 7 — Final delivery

- Run all available tests.
- Build the application.
- Review UI screenshots if emulator tools are available.
- Fix remaining defects.
- Generate an installable debug APK.
- Generate an unsigned release APK or AAB if feasible.
- Complete documentation.
- Report any remaining technical limitations.

Maintain a progress file recording completed milestones, outstanding issues, technical decisions and actual test results.

## 25. Required deliverables

Deliver:

1. Complete native Android source code.
2. Functional Gradle project.
3. Installable debug APK, if the SDK and build environment support it.
4. Release build configuration.
5. Original adaptive application icon.
6. Fully implemented UI.
7. Functional Android notification integrations.
8. Offline usage tracking.
9. Task management.
10. Weekly reward engine.
11. Automated tests.
12. README.md.
13. ARCHITECTURE.md.
14. PRIVACY.md.
15. TEST_REPORT.md.
16. PROGRESS.md.
17. Documentation of known limitations.
18. Clear installation and build instructions.

Do not embed private signing credentials or generate a production signing identity without authorization.

## 26. Definition of done

The project is complete only when:

- The Android project builds successfully.
- An installable APK has been generated where the build environment permits.
- Screen-time tracking uses actual Android usage data.
- The Home screen does not contain a most-used-apps section.
- Screen-time goals are customizable.
- Notifications function through real Android APIs.
- Users can create custom tasks from notifications.
- The 5, 15 and 30-minute duration presets work.
- Task completion and cancellation function correctly.
- Unfinished tasks are persisted independently of notifications.
- The weekly reward system performs real calculations.
- XP cannot be accidentally awarded twice for the same week.
- Cosmetic reward unlocks work.
- All core features operate offline.
- Light and dark modes work.
- Permissions are handled correctly.
- Background recovery is implemented within Android restrictions.
- Available automated tests pass.
- The interface is consistent with the premium Apple-inspired design direction.
- No essential feature is represented by a non-functional placeholder.
- Any features that could not be tested on a real device are explicitly identified.

## 27. Working instructions

Do not stop after producing a plan.

Do not stop after generating screenshots or mockups.

Do not substitute a React website or browser-based demonstration for the Android application.

Implement actual source code and build the project.

Run relevant commands and inspect their real output.

Fix build errors rather than merely describing how to fix them.

Check official Android documentation when encountering platform restrictions.

If a requested interaction is technically unsupported, implement the closest reliable native alternative and document the difference.

Do not introduce unnecessary paid services.

Do not fabricate implementation progress, screenshots, test results or build artifacts.

Preserve working code and avoid destructive changes unrelated to the goal.

When blocked by missing tools, credentials, SDK components or device access, document the exact blocker and continue with independent tasks that remain possible.

Prioritize:

1. Working functionality.
2. Android compatibility and reliability.
3. Privacy and offline functionality.
4. Battery efficiency.
5. User wellbeing.
6. Premium visual design.
7. Maintainability.

Begin by inspecting the development environment, establishing the implementation plan and then immediately proceeding with development.

The final result should be a genuinely usable Android application, not an AI-generated visual prototype.

---

# Notification System V2 refinement

# IRL — Major Experience Refinement, Notification System V2 and Creator Testing Mode

The existing IRL application is working, and I am satisfied with its overall UI and design.

Do not rebuild the application from scratch. Inspect the existing codebase and implement the following changes while preserving all existing working functionality, user data and design consistency.

This specification supersedes conflicting requirements in PROJECT_SPEC.md and any previous refinement instructions.

## 1. Product philosophy

IRL is a non-restrictive digital wellbeing application.

Its purpose is to make users aware of their phone usage through contextual reminders, humorous notifications and positive reinforcement.

Never block applications, forcibly close applications, interrupt the user's activities or shame users.

The interface should remain calm, premium and Apple-inspired. Notifications should have distinct personalities depending on the user's chosen notification tone.

## 2. Creator Mode — Full Developer Access

I am the creator of this application and need unrestricted access to all cosmetic features for testing purposes.

Implement a private Creator Mode exclusively in development and debug builds.

Use appropriate Android build variants, debug source sets or BuildConfig flags.

Creator Mode must not be available in public production builds.

When Creator Mode is enabled:

- Unlock all glassmorphism features.
- Unlock all premium themes.
- Unlock all alternative application icons.
- Unlock all cosmetic rewards.
- Unlock all notification personalities.
- Unlock all meme packs.
- Unlock all professional image packs.
- Allow previewing every achievement badge.
- Provide unlimited test XP or an isolated test balance sufficient to purchase every reward.
- Automatically include newly added cosmetic rewards in the developer testing catalogue.

Do not require the creator to wait multiple weeks to earn rewards.

Add a Developer Tools or Creator Tools section to the Settings screen in debug builds only.

Include:

- Enable or disable Creator Mode.
- Unlock all rewards.
- Grant test XP.
- Reset test XP.
- Preview all achievement badges.
- Preview all notification tones.
- Preview all image packs.
- Trigger a test screen-time notification.
- Trigger a test individual-app notification.
- Trigger a test task notification.
- Trigger a test weekly reward notification.
- Simulate weekly screen-time improvements.
- Test every reward tier.
- Preview locked and unlocked states.
- Reset developer test data.

Maintain separate test and genuine reward state wherever practical.

Disabling Creator Mode must restore normal reward restrictions without corrupting genuine XP, achievement history or user data.

Do not permanently insert fake weekly usage records into the real usage database.

Never implement a secret production password, hidden gesture or production backdoor.

Verify that production release builds cannot access Creator Mode.

Provide a creator/debug APK for my personal testing and a normal production-compatible build configuration.

## 3. Completely redesign the screen-time reminder mechanism

Remove the configurable Reminder Spacing feature.

Screen-time awareness reminders should now use a fixed five-minute active usage milestone.

Do not retain the previous reminder spacing slider, selector or interval settings.

When the user enables IRL monitoring:

- Record the monitoring activation timestamp.
- Immediately display an ongoing screen-time notification.
- Begin monitoring actual active phone usage.
- Update the notification after every additional five minutes of active phone usage.
- Continue updating the same notification rather than creating unnecessary duplicate notifications.
- Pause usage accumulation when the screen is off or the device is locked.
- Resume usage accumulation when the user starts using their phone again.
- Do not count background application activity as active screen time.
- Do not count overlapping application sessions multiple times.

Track usage using supported Android APIs.

Keep the daily screen-time goal separate from the notification milestone mechanism.

The user must receive awareness updates even if the daily goal has not yet been reached.

The five-minute milestone is fixed and is not a user-configurable reminder spacing setting.

Do not simply change the old WorkManager periodic interval to five minutes. Periodic WorkManager cannot reliably provide five-minute scheduling.

Inspect the existing architecture and implement the most appropriate supported Android monitoring and scheduling approach.

If Android delays background execution, reconcile the actual accumulated usage and update the notification with accurate data at the next available opportunity.

Do not send a burst of outdated notifications after delayed execution.

Do not falsely claim guaranteed real-time delivery.

## 4. Two primary awareness notifications

Implement two separate ongoing notification types with stable notification IDs.

These notifications must coexist independently of task and weekly reward notifications.

### Notification A — Overall phone usage

Purpose: Make the user aware of their total phone screen time.

Display:

- IRL branding.
- Total active screen time.
- A tone-appropriate message.
- Optional progress towards the daily goal.
- An Add Task action.
- Optional contextual notification image.

Example:

Title: 50 minutes online.

Chaotic message: "the algorithm's quarterly profits are looking good."

Casual message: "You've spent 50 minutes on your phone today."

Minimal message: "Total screen time: 50 min."

Update this notification after every additional five minutes of active usage.

Reuse the same notification ID and update the existing notification instead of creating a separate notification for every milestone.

Maintain the total Android usage value independently of individual application usage.

Clearly distinguish today's total screen time from screen time recorded since monitoring was enabled. Do not misleadingly label partial usage data as a complete daily total.

### Notification B — Individual application awareness

Purpose: Make the user aware of how much time they have spent using the application they are currently opening or using.

Track individual application usage privately without displaying a most-used-apps section on the Home screen.

Use supported Android UsageStatsManager and usage event APIs.

Example scenario:

- The user has used their phone for 50 minutes.
- Instagram accounts for 15 minutes of that usage.
- The user opens Instagram again.
- IRL displays a contextual notification showing Instagram's accumulated usage.

Example notification:

Title: Instagram — 15 minutes

Chaotic message: "back for the season finale?"

Body: "You've already spent 15 minutes here. Want to continue?"

The question is informational only.

Do not add Yes or No confirmation buttons.

Do not require the user to respond.

Do not block Instagram or any other application.

Do not display an intrusive overlay.

Do not forcibly open IRL.

Allow the user to continue using the application normally.

Use an initial 15-minute accumulated app-usage threshold for contextual awareness notifications.

After the threshold is reached, update the app-awareness notification when the user meaningfully returns to that application or reaches another relevant usage milestone.

Deduplicate repeated app openings, rapid application switches and duplicated Android activity events.

Do not send a new alert every time an activity within the same application changes.

Use the actual application name, icon and measured usage duration where Android permits access to that information.

Avoid unnecessary awareness alerts for system interfaces, launchers, emergency applications and the IRL application itself.

If an individual-app reminder is not currently relevant, retain or clear the notification appropriately rather than displaying misleading information about the foreground application.

Per-app usage must remain private and local.

Do not reintroduce individual app rankings or most-used-apps graphs into the Home screen.

## 5. Persistent notification experience

The overall screen-time notification should behave as an ongoing monitoring notification while monitoring is enabled.

The individual application awareness notification should also remain available while relevant.

Use supported Android ongoing notification capabilities, stable notification IDs and appropriate notification channels.

Where supported, mark notifications as ongoing.

The desired experience is that users can glance at their notification panel and see their current screen-time information without opening IRL.

Android versions and manufacturers differ in notification dismissibility.

If the user dismisses an ongoing notification:

- Preserve the underlying monitoring state.
- Do not lose screen-time records.
- Do not immediately recreate the notification in an endless repost loop.
- Publish the next legitimate usage milestone update if the user has enabled ongoing awareness notifications.
- Respect explicit monitoring disablement and notification preferences.

Do not create fake media sessions, fake calls or misleading foreground services to obtain non-dismissible behaviour.

Do not bypass Android Do Not Disturb, silent mode, notification permissions, notification filters or other operating system controls.

Allow users to disable monitoring and ongoing awareness notifications.

Use separate notification channels for:

- Overall screen-time awareness.
- Individual application awareness.
- Active tasks.
- Task follow-ups.
- Weekly rewards.

Use silent or low-interruption updates for routine ongoing notification refreshes where appropriate.

Avoid unnecessary sounds, vibrations and notification spam.

Preserve existing task notification interactions.

## 6. Improve Chaotic Notification Mode substantially

The current Chaotic notification text is too generic and feels artificially generated.

Rewrite the notification library to reflect contemporary Instagram and internet meme humour.

The desired personality is:

- Cocky.
- Sarcastic.
- Casual.
- Deadpan.
- Slightly absurd.
- Self-aware.
- Occasionally unhinged in a harmless and relatable way.
- Natural rather than forced.
- Predominantly lowercase.

The notifications should read like a witty, sarcastic friend commenting on a scrolling situation.

Do not make every notification a motivational message.

Do not force Gen Z terminology into every sentence.

Do not excessively use emojis.

Do not repeatedly use "bro," "bestie," "slay" or other stereotypical expressions.

Examples of the intended tone:

- "the algorithm says thanks btw"
- "the reels aren't paying you"
- "back for another episode?"
- "the plot is not progressing"
- "this scroll session has lore now"
- "a quick scroll. famous last words."
- "instagram's most loyal shareholder"
- "the algorithm is thriving"
- "apparently there was a season two"
- "your thumb has its own career now"
- "this is not a paid internship"
- "the feed will still be there tomorrow"
- "no way we're getting a sequel"
- "the loading screen gets more breaks than this"
- "side quest available."
- "you can clock out now"
- "the internet will survive. probably."
- "the algorithm wasn't expecting overtime"
- "we've got a whole cinematic universe now"
- "this notification is part of the problem. ironic."
- "intermission?"
- "the scroll continues. apparently."
- "episode 47 of just checking something"
- "somehow we returned to the same app"
- "your phone has excellent employee retention"

Use these as tone references.

Write additional original messages instead of relying only on these examples.

Humour should target the algorithm, scrolling situation and internet culture rather than the user's intelligence, appearance, personality or worth.

Never use abusive, discriminatory, humiliating or aggressively guilt-inducing messages.

## 7. Expand notification message libraries

Create at least 100 original Chaotic notification messages, categorized by their purpose.

Categories should include:

- General screen-time milestones.
- Extended phone usage.
- Individual application usage.
- Returning to a previously used application.
- Task creation.
- Task expiry.
- Task follow-up.
- Task completion.
- Weekly rewards.
- Achievement unlocks.

Ensure messages are compatible with dynamic placeholders such as:

- Application name.
- Total screen time.
- Individual app usage time.
- Task name.
- Weekly screen-time reduction.
- Time reclaimed.
- XP earned.

Do not fabricate time measurements for humorous effect.

Rotate messages intelligently.

Avoid repeating recently used messages.

Select the message according to the current event rather than selecting blindly from a single list.

Preserve Casual and Minimal notification modes as genuinely distinct personalities.

Casual should be friendly, natural and professional.

Minimal should be short, precise and informative.

## 8. Replace Meme Images with Notification Images

Rename the existing Meme Images setting to Notification Images.

The setting should control whether notifications contain visual media.

Its behaviour must depend on the selected notification tone.

### Notification Images disabled

All notification modes display text-only notifications.

### Notification Images enabled + Chaotic mode

Display contextual reaction memes and humorous visual assets.

### Notification Images enabled + Casual mode

Display premium, friendly and professional digital wellbeing illustrations.

Do not show memes in Casual mode.

### Notification Images enabled + Minimal mode

Display understated, elegant and minimal professional illustrations.

Do not show memes in Minimal mode.

Changing the notification tone should automatically change the image category used by future notifications.

Do not require the user to manually switch between meme images and professional images.

## 9. Chaotic meme image library

Build a substantial reaction image library containing a target of 50 to 100 distinct visual assets.

Research contemporary mainstream internet and Instagram-style meme culture.

The images should feel relevant to current internet humour rather than outdated corporate stock photography or obviously artificial motivational illustrations.

Explore recognizable visual formats and reaction styles such as:

- Confused animal reactions.
- Dramatic side-eye.
- Blank stares.
- Suspicious reactions.
- Deadpan reactions.
- Absurd low-resolution humour.
- Unexpected zoomed-in expressions.
- Dramatic disappointment.
- Confused or bewildered characters.
- Celebratory reactions.
- Ironic victory reactions.
- Relatable scrolling situations.
- Waiting reactions.
- Awkward silence.
- Cinematic reaction-style images.

Use original, public-domain or appropriately licensed visual assets that can legally be redistributed within the application.

Do not scrape Instagram accounts or download copyrighted meme collections without permission.

Do not assume that an image is free to redistribute simply because it is popular online.

Research popular formats for inspiration, and use legally reusable images or original interpretations.

Maintain source, author and licensing information for every externally sourced asset.

If sufficient licensed assets cannot be obtained, document the actual number available and do not claim the target has been completed.

Avoid watermarks, offensive imagery, explicit content and excessively large image files.

Images should be optimized for Android notification rendering.

## 10. Context-aware meme selection

Do not randomly display unrelated memes.

Create an image metadata system.

Each image asset should contain:

- Asset identifier.
- Local file path.
- Image category.
- Compatible notification events.
- Mood tags.
- Reaction tags.
- Applicable tone.
- Source information.
- Licensing information.
- Recent usage information.

Examples:

A long scrolling session should use a confused, surprised or deadpan reaction.

Returning to Instagram should use a suspicious, side-eye or familiar reaction.

An unfinished task should use a waiting or impatient reaction.

A completed task should use a celebration reaction.

A weekly screen-time reduction should use a victory reaction.

A minimal usage update should not display a chaotic meme.

Use the metadata to match the notification message with a compatible image.

Prevent recently displayed images from repeating too frequently.

If no suitable image is available, use a text-only notification rather than displaying an unrelated image.

The selection system must work offline.

## 11. Five premium professional notification images

Create five original, premium-looking notification illustrations for Casual and Minimal modes.

These should follow IRL's existing Apple-inspired visual identity.

Use:

- Frosted glass.
- Translucent materials.
- Soft lighting.
- Sage and mint green.
- Charcoal and neutral colours.
- Minimal compositions.
- Refined gradients.
- Subtle visual depth.
- Clean backgrounds.
- No unnecessary text.
- No external branding.

Create the following five visual concepts:

1. Time Awareness — a premium translucent glass clock or hourglass.
2. Take a Break — a minimal pause symbol with soft ambient lighting.
3. Intentional Focus — a clean, elegant abstract focus or ripple illustration.
4. Task Progress — a frosted glass checkmark or progress indicator.
5. Weekly Achievement — a premium glass achievement symbol with subtle celebratory details.

Use suitable variations or treatments for dark and light backgrounds where necessary.

Casual mode can use the warmer and friendlier versions.

Minimal mode should use restrained versions.

Bundle these five professional images with the base application so they work immediately and offline.

Use supported Android notification image rendering APIs.

Ensure images remain legible and attractive when the notification is expanded or cropped by the Android system.

Preserve important notification content and action buttons.

## 12. Image pack installation strategy

Avoid making the base APK unnecessarily large.

Preferred implementation:

### Base installation

Bundle:

- Five professional notification illustrations.
- A starter pack of approximately 10 to 15 optimized reaction images.

### Additional meme pack

Provide the remaining licensed meme assets as an optional additional pack, targeting 50 to 100 total reaction images.

Add an Image Packs section in Settings.

Display:

- Professional Image Pack.
- Starter Meme Pack.
- Extended Meme Pack.
- Number of available images.
- Installation status.
- Actual download size, if applicable.
- Download or import button.
- Remove downloaded pack button.
- Pack preview.

If an actual downloadable pack is implemented, use an appropriately hosted and versioned asset package with validated integrity.

Do not invent a download URL, backend service or successful download.

If hosting is not available, implement a local image pack import mechanism or bundle the complete optimized meme library with the application instead.

Do not require paid hosting or introduce a backend without my approval.

All installed images must work offline.

The application's core functionality must remain fully offline regardless of whether the extended image pack has been installed.

Never automatically download large assets without user consent.

If optional downloads are implemented, clearly explain that internet access is required only for downloading the pack.

Update the privacy documentation accordingly.

For Creator Mode, allow access to all image packs and preview every available asset without requiring XP purchases.

## 13. Remove Reminder Spacing settings

Remove the previous Reminder Spacing preference and settings interface.

The new fixed five-minute active usage milestone replaces it.

Remove obsolete preference entries, selectors, descriptions and scheduling logic.

Safely migrate existing preferences.

Do not retain multiple conflicting screen-time reminder mechanisms.

## 14. Remove Continuous Use Reminder

Remove the separate Continuous Use Reminder feature entirely.

It is redundant with the new five-minute usage awareness mechanism.

Remove:

- Settings toggle.
- Duration selector.
- Associated preferences.
- Separate notification triggers.
- Redundant background scheduling.
- Obsolete documentation and tests.

Do not accidentally remove the active usage tracking functionality required by the new notification system.

## 15. Remove Quiet Hours

Remove the Quiet Hours feature entirely.

Remove its settings, start time, end time, scheduling logic, obsolete preferences and related documentation.

Do not reintroduce an equivalent feature under another name.

Continue respecting Android's native notification permissions, Do Not Disturb, silent mode and operating system notification controls.

## 16. Task Follow-up Delay

Preserve the existing Task Follow-up Delay feature.

It already works satisfactorily.

Requirements:

- Minimum delay: 5 minutes.
- Default delay for new users: 10 minutes.
- Suggested presets: 5, 10, 15, 20 and 30 minutes.
- Preserve existing valid user preferences.
- Preserve unfinished task state.
- Stop follow-up reminders when a task is completed or cancelled.
- Prevent duplicate follow-ups.

Do not confuse Task Follow-up Delay with the removed screen-time Reminder Spacing setting.

Preserve notification-only task creation, custom task text and the 5/15/30-minute task duration presets.

## 17. Premium tab transition animations

Add subtle premium animations between the Home, Tasks and Rewards tabs.

Preserve the current UI, layout, typography, colour palette and glassmorphism effects.

Desired animation:

- Soft crossfade.
- Very slight horizontal movement.
- Smooth deceleration.
- Subtle spring-based selected-tab indicator.
- Approximately 180 to 250 milliseconds.
- No excessive bouncing.
- No dramatic zoom.
- No unnecessary animations.

The animation should feel comparable to a polished premium mobile application.

Preserve screen state, task state and scroll positions when navigating.

Avoid screen recreation, duplicate navigation destinations and visible flickering.

Respect reduced motion and Android animation accessibility preferences.

Optimize for mid-range Android devices.

## 18. Updated Settings structure

Organize the Settings interface into clearly separated categories.

### Monitoring

- Enable or disable monitoring.
- Daily Screen-time Goal.
- Monitoring status.
- Ongoing awareness notification preferences.
- Required permission management.
- Automatic startup information.
- Background battery usage guidance.

### Notifications

- Notification Tone.
- Notification Images.
- Image Packs.
- Task Follow-up Delay.
- Notification previews where appropriate.

### Appearance

- Current theme.
- Glass effects.
- Light mode.
- Dark mode.
- System appearance.
- Available cosmetic customization.

### Privacy and information

- Local data management.
- Privacy information.
- Application version.
- About IRL.

### Creator Tools

Debug builds only.

Remove Reminder Spacing, Continuous Use Reminder and Quiet Hours.

Maintain a clean, visually balanced settings interface.

Use plain descriptions that explain the actual behaviour of each setting.

## 19. Preserve the existing weekly rewards system

The existing weekly reward system should remain functional.

Preserve:

- Weekly screen-time comparisons.
- Time reclaimed.
- XP calculations.
- Achievement history.
- Cosmetic reward unlocks.
- Premium themes.
- Glass effects.
- Alternative application icons.
- Existing purchased rewards.
- Existing earned XP.

Do not change normal-user reward thresholds unnecessarily.

Creator Mode must allow immediate testing without permanently altering normal-user data.

Never penalize users for increased screen time or necessary educational, professional, accessibility or communication usage.

Preserve the guilt-free product philosophy.

## 20. Android reliability and battery efficiency

Inspect the existing Android architecture before implementing the new notification system.

Verify current official Android documentation concerning:

- UsageStatsManager.
- UsageEvents.
- Foreground service eligibility.
- Background execution restrictions.
- Notification dismissibility.
- Notification permissions.
- Ongoing notifications.
- Application visibility.
- Notification image styles.
- Device reboot handling.
- Battery optimization.
- WorkManager limitations.
- Android version compatibility.

Use legitimate supported Android APIs.

Do not use intrusive accessibility services, overlays, root access or unsupported workarounds to bypass platform restrictions.

Avoid excessive polling and battery-draining background loops.

Recover monitoring and unfinished tasks after device restart wherever supported.

Handle force-stop, permission revocation and manufacturer-specific background restrictions honestly.

If a requested behaviour is technically impossible, implement the closest legitimate alternative and document the exact difference.

## 21. Testing requirements

Verify the following scenarios through automated tests and actual device or emulator testing wherever available.

### Screen-time notifications

- Enable monitoring on a fresh installation.
- Display the initial ongoing notification.
- Accumulate five minutes of active phone usage.
- Update the overall notification correctly.
- Continue for subsequent five-minute milestones.
- Lock the phone and verify inactive time is not counted.
- Resume usage.
- Switch between applications.
- Reach 15 minutes of individual application usage.
- Reopen that application.
- Verify the contextual application awareness notification.
- Verify actual app names and usage durations.
- Verify rapid switching does not cause notification spam.
- Dismiss an ongoing notification and verify legitimate subsequent updates.
- Disable monitoring and verify that awareness notifications stop.

### Notification personalities and images

- Chaotic mode with images enabled.
- Chaotic mode with images disabled.
- Casual mode with professional images.
- Minimal mode with professional images.
- No memes in Casual or Minimal modes.
- Contextual message selection.
- Contextual image selection.
- Recent message and image repetition prevention.
- Offline image rendering.
- Image pack installation or import.
- Missing image fallback.
- Preservation of notification action buttons.

### Creator Mode

- Enable Creator Mode in the debug build.
- Verify all glass features are accessible.
- Verify all themes are accessible.
- Verify all app icons are accessible.
- Verify all rewards are testable.
- Verify unlimited test XP or sufficient test balance.
- Preview every achievement.
- Preview each reward tier.
- Trigger test notifications.
- Disable Creator Mode.
- Verify normal reward restrictions return.
- Verify genuine reward records remain intact.
- Verify Creator Mode is absent from production builds.

### Existing functionality

- Screen-time tracking.
- Task creation through notifications.
- Custom task input.
- 5/15/30-minute task presets.
- Task completion.
- Task cancellation.
- Task persistence.
- Task follow-up delay.
- Weekly rewards.
- XP transactions.
- Cosmetic unlocks.
- Device restart recovery.
- Offline functionality.
- Light and dark modes.
- Tab animations.
- Preference and database migration.
- Permission-denied states.

Verify that Reminder Spacing, Continuous Use Reminder and Quiet Hours are removed.

Do not report unexecuted tests as passed.

## 22. Final delivery

Use the existing installed Android development skills and irl-android-engineer skill where available.

Implement these changes directly in the existing codebase.

Do not merely describe how they could be implemented.

Update:

- PROJECT_SPEC.md
- PROGRESS.md
- TEST_REPORT.md
- PRIVACY.md
- Relevant architecture and build documentation

Build and provide:

1. An updated creator/debug APK with Creator Mode.
2. A normal production-compatible build configuration with no Creator Mode.
3. The updated complete source code.
4. Image pack inventory and licensing documentation.
5. Actual build and test results.
6. A list of any Android platform limitations.
7. A list of features still requiring physical-device verification.

Preserve the existing application ID and database wherever appropriate so the updated application can be installed without unnecessarily losing previous data.

Do not silently uninstall the existing application or erase its data.

The application should remain visually consistent with its current premium design.

The final experience should be simpler, more humorous, more context-aware and substantially easier for me to test as its creator.

Begin by inspecting the existing implementation, then implement and verify all feasible changes.

# IRL — Critical Notification Persistence Fix and Meme Pack Replacement

The current application is looking good. I am satisfied with the glass themes, alternate application icons, professional notification images and overall UI.

Do not redesign the application.

There are three specific issues that must be fixed in this update.

## 1. CRITICAL: Screen-time notifications disappear after dismissal

This is the highest-priority issue.

I have repeatedly requested persistent screen-time notifications, but when I swipe the notification away from the Android notification panel, it disappears and does not reliably return.

Notification persistence is a fundamental feature of IRL.

Do not simply set the ongoing notification flag again and claim the issue has been fixed.

Investigate the actual root cause in the existing implementation.

### Expected behaviour

When monitoring is enabled:

- IRL displays its ongoing screen-time notification.
- The notification displays actual accumulated active phone usage.
- The notification updates every additional five minutes of active usage.
- If the user swipes the notification away, monitoring continues.
- The next legitimate five-minute active usage milestone must recreate the notification if it is absent.
- This behaviour must continue without requiring the user to reopen IRL.
- Individual application awareness notifications should also be restored at subsequent relevant usage events.
- Do not allow notification dismissal to accidentally stop the monitoring mechanism.

Example:

The notification displays 50 minutes of phone usage.

The user swipes it away.

The user continues using their phone.

At the next five-minute active usage milestone, IRL posts its updated notification displaying 55 minutes.

If the user dismisses it again, the next legitimate milestone restores it with the updated usage information.

Continue this behaviour while monitoring and awareness notifications remain enabled.

Use ongoing notification capabilities wherever supported, but recognize that Android 14 and newer allow users to dismiss most ongoing notifications.

Do not attempt to bypass Android's operating system controls or implement an immediate, unlimited notification repost loop.

Respect notification permission revocation, disabled notification channels, explicit monitoring disablement and Android notification settings.

### Root-cause investigation

Inspect all existing code related to:

- Screen-time monitoring.
- Foreground services, if used.
- NotificationManager.
- NotificationCompat.
- Notification dismissal.
- Notification IDs.
- Notification state management.
- Background scheduling.
- UsageStatsManager.
- Device screen state.
- Battery optimization.
- Process lifecycle.
- Reboot recovery.

Determine whether the current notification failure is caused by:

- Missing dismissal handling.
- Incorrect cached notification visibility.
- Monitoring stopping after dismissal.
- Incorrect milestone tracking.
- WorkManager scheduling limitations.
- Foreground service termination.
- Invalid notification channel configuration.
- Battery or manufacturer restrictions.
- Incorrect notification cancellation logic.
- Another issue identified during investigation.

Do not assume the cause without inspecting the source code and available runtime logs.

### Implementation requirements

Use appropriate supported Android APIs, including where applicable:

- NotificationCompat.Builder.setOngoing().
- NotificationCompat.Builder.setDeleteIntent().
- A properly configured dismissal receiver.
- NotificationManager or NotificationManagerCompat.
- Stable notification IDs.
- Active notification state reconciliation.
- Persisted usage milestones.
- Appropriate background monitoring and recovery mechanisms.

Notification dismissal must be treated separately from monitoring disablement.

The usage counter must continue correctly after dismissal.

When the next usage milestone occurs, the notification must be published even if the previous notification is no longer present.

Do not rely solely on a cached Boolean indicating that a notification has already been created.

Prevent duplicate notifications, unnecessary sounds, vibrations and notification bursts.

Do not use fake media sessions, call notifications, accessibility services or unsupported workarounds to bypass Android restrictions.

### Debug diagnostics

Add notification diagnostics to the existing debug-only Creator Tools section.

Include:

- Monitoring active or inactive.
- Actual accumulated screen time.
- Last successful usage reconciliation.
- Last notification publication timestamp.
- Last notification dismissal timestamp, where available.
- Whether the overall notification is currently present.
- Whether the individual app notification is currently present.
- Last processed usage milestone.
- Next expected usage milestone.
- Background monitoring status.
- Notification permission status.
- Notification channel status.
- Battery restriction status.
- Last monitoring or notification error.

Add a debug-only action to test notification publication and milestone-based restoration.

Do not expose unnecessary personal usage details in production logs.

### Mandatory verification

Test the following sequence on an actual Android device or emulator wherever available:

1. Enable monitoring.
2. Verify the notification appears.
3. Continue using the device.
4. Swipe the notification away.
5. Continue accumulating active usage.
6. Verify the notification returns at the next usage milestone.
7. Swipe it away again.
8. Verify it returns at the following milestone.
9. Lock the phone and verify inactive time is not counted.
10. Unlock and resume usage.
11. Verify monitoring continues.
12. Disable monitoring and verify notifications stop.
13. Verify explicit notification disablement is respected.

Test repeated dismissals, not just one dismissal.

Test with IRL in the background and its main interface closed.

Where possible, test Android 14 and newer as well as older Android versions.

If actual device testing is unavailable, report this explicitly and provide a reproducible ADB testing procedure.

Do not claim this issue is fixed solely because the code compiles.

Document the actual root cause, code changes and test results.

## 2. Replace the entire AI-generated meme collection

The existing meme assets do not meet my expectations.

They look AI-generated and do not resemble authentic internet reaction memes.

Remove the existing AI-generated meme collection from the Chaotic notification image library.

Do not generate replacement meme images using AI.

Do not draw original illustrations intended to imitate popular memes.

Do not use generic AI-generated animals, expressions or reaction characters.

I want authentic, existing internet reaction memes and actual photographs used in contemporary meme culture.

### Meme discovery

Research current internet reaction memes using publicly accessible sources, including:

- Pinterest.
- Know Your Meme.
- Public meme communities.
- Original creator pages.
- Public-domain and openly licensed image repositories.

Use Pinterest as a discovery and visual-reference source.

Locate original image sources and verify reuse permissions before bundling externally sourced images in a distributable application.

Do not assume that Pinterest availability grants redistribution rights.

Do not scrape restricted accounts or bypass website access controls.

### Desired meme categories

Build a collection of 50–100 authentic reaction images, subject to asset availability and redistribution permissions.

Include:

- Confused animal reactions.
- Side-eye reactions.
- Shocked reactions.
- Suspicious expressions.
- Blank stares.
- Awkward reactions.
- Deadpan reactions.
- Dramatic disappointment.
- Absurd internet reaction photographs.
- Relatable scrolling reactions.
- Waiting and impatience reactions.
- Celebration reactions.
- Ironic victory reactions.

The images should feel like genuine reaction images shared on Instagram and other contemporary social platforms.

Prioritize visual authenticity and actual meme culture.

Do not fill the collection with generated substitutes simply to reach the target image count.

If fewer than 50 appropriately licensed authentic memes are available, report the actual number instead of fabricating assets.

### Creator-provided meme pack

Add or preserve a local meme pack import mechanism.

Allow me to import a folder or ZIP collection of my own curated images for personal testing.

Support suitable common image formats such as JPG, PNG and WebP.

Validate imported files and safely handle ZIP extraction.

Prevent oversized images, duplicate assets, invalid image files and unsafe archive paths.

Keep imported images locally available offline.

Allow imported images to be categorized by reaction type and notification context.

The creator-provided testing collection must not automatically be included in public distribution builds.

### Contextual meme selection

Preserve the existing image notification mechanism because the way the images appear inside Android notifications is already good.

Only replace the actual Chaotic meme content and improve its contextual selection if necessary.

Match images with notification situations:

- Reopening an application: side-eye or suspicious reaction.
- Extended scrolling: confused or deadpan reaction.
- Task follow-up: waiting or impatient reaction.
- Task completion: celebration reaction.
- Weekly achievement: victory reaction.

Avoid repeatedly displaying the same image.

Use authentic, casual, cocky and naturally humorous notification captions.

Do not make the captions excessively motivational or insulting.

### Preserve professional images

The current professional images for Casual and Minimal notification modes are satisfactory.

Do not replace them.

Do not redesign them.

Do not regenerate them.

Do not change their rendering implementation unless necessary to fix a genuine bug.

Keep the Notification Images toggle working.

- Chaotic mode: authentic reaction memes.
- Casual mode: existing professional illustrations.
- Minimal mode: existing professional illustrations.
- Images disabled: text-only notifications.

## 3. Remove the +5 minutes notification action

Active task notifications currently display three actions:

- Mark done.
- Cancel.
- +5 minutes.

Remove the +5 minutes action from the notification.

The active task notification should contain only:

- Mark done.
- Cancel.

Remove the +5 minutes action from task-expiry and follow-up notifications wherever it is currently present.

Do not accidentally remove the original 5-minute task duration preset.

The existing 5, 15 and 30-minute task creation presets must remain functional.

Preserve the existing Task Follow-up Delay feature.

Remove obsolete notification extension handlers, PendingIntents and tests only if they are no longer used elsewhere.

Do not unnecessarily remove existing in-app task editing functionality.

## 4. Preserve everything else

Do not redesign or unnecessarily modify:

- Home screen.
- Tasks screen.
- Rewards screen.
- Glass themes.
- Alternate application icons.
- Creator Mode.
- Test XP.
- Reward unlocks.
- Professional notification images.
- Notification image rendering.
- Tab animations.
- Screen-time goals.
- Offline functionality.
- Existing user data.
- Task creation from notifications.
- Weekly reward calculations.

This update is specifically for notification persistence, authentic meme images and removing the unwanted notification action.

## 5. Final acceptance criteria

This update is complete when:

- The root cause of disappearing notifications has been investigated and documented.
- Monitoring does not stop merely because a notification was dismissed.
- Dismissed screen-time notifications return at subsequent active usage milestones while monitoring remains enabled.
- Notification restoration has been tested repeatedly.
- The existing AI-generated meme collection has been removed.
- Authentic, legally reusable internet reaction images or creator-provided testing images replace the generated collection.
- The professional notification images remain unchanged.
- The +5 minutes notification action has been removed.
- Mark done and Cancel still work.
- The 5/15/30-minute task creation presets remain functional.
- Existing features and user data remain intact.
- Available automated tests pass.
- The updated APK builds successfully.

Use the installed Android development and IRL-specific skills.

Update PROJECT_SPEC.md, PROGRESS.md and TEST_REPORT.md.

Provide the updated creator APK for testing.

Report actual test results, the number of genuine meme assets included and any remaining Android-specific limitations.

Do not stop at superficial changes. Prioritize investigating and fixing the notification persistence issue before working on the other two changes.

## Independent Android emulator verification

Use a dedicated Android 14 or newer emulator for live notification testing. The Google Play reference app is ProLearn (`app.prolearn`). Inspect its public behavior through Google Play when an independently usable emulator and authorized sign-in are available. Use Android SDK tools, ADB, real System UI swipes, instrumentation, screenshots, and diagnostics. Verify two successive real dismissals, app switches, locked time, unlock, reboot, permission revocation, and the monitoring toggle. Keep accelerated debug samples separate from live timing results. Document unavailable checks and continue with the build and other verification independently of the physical phone.
