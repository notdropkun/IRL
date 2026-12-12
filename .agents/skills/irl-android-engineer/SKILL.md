---
name: irl-android-engineer
description: Implement, review, debug and verify native Android features for IRL, especially usage tracking, notification-only tasks, background scheduling, offline weekly rewards, Compose design and release readiness. Use when developing or testing IRL against docs/PROJECT_SPEC.md.
---

# IRL Android engineering workflow

## Start each milestone
1. Read docs/PROJECT_SPEC.md, AGENTS.md, and docs/PROGRESS.md. Inspect existing code, Gradle configuration, SDK and available device tools. Preserve existing working changes.
2. Select a small vertical slice with measurable acceptance criteria. Verify version-sensitive APIs against official Android documentation. Keep the specification authoritative; surface contradictions rather than silently changing product behavior.
3. Implement actual functionality, run focused tests and build, inspect results, fix failures, then update PROGRESS.md with evidence and blockers. Do not claim unexecuted tests passed.

## Android integrations
- Define screen time explicitly and use permitted UsageStatsManager events, accounting for interactive state, overlapping sessions, midnight, reboot, permission loss and incomplete coverage. Never present missing usage as zero.
- For notification-only tasks, use RemoteInput and supported action buttons for 5/15/30-minute presets. Validate input and scope PendingIntents and receivers securely; use mutability only where needed for RemoteInput. Do not fake an inline dropdown or checkbox if native Android cannot support it.
- Persist draft, active, elapsed, completed and cancelled tasks in Room. Dismissal does not imply completion. Follow-up reminders are opt-in and bounded; respect Android notification controls, Do Not Disturb, and cancellation.
- Use timestamp-based timers and reconcile after process death or reboot. Use WorkManager for deferrable work, not precision five-minute timing. Choose supported alarm scheduling and gracefully handle denied special access. Check current foreground service and battery policies before implementing monitoring. Do not bypass force-stop or system restrictions.
- Restore permitted background work after boot without launching the UI. Avoid continuous high-frequency polling and unnecessary wake locks.

## Offline rewards and privacy
- Use complete comparable seven-day periods; first complete period is baseline. Respect eligible-use exclusions and ensure coverage is comparable. Handle zero baselines and missing data; do not fabricate improvements.
- Use the XP tiers in docs/PROJECT_SPEC.md, atomic Room transactions and unique period keys to prevent duplicate awards. Keep permanent achievements, no penalties, no pressure to continuously reduce essential usage. Recognize maintaining reasonable goals.
- Keep all core data and media local; do not add analytics, advertising, unnecessary permissions, cloud sync or runtime network dependencies. Check backup configuration and input validation. Use only original or appropriately licensed media.

## Compose UI and copy
- Build accessible, responsive native Compose UI: mint/sage, charcoal, frosted surfaces, restrained motion, floating navigation, light/dark modes. Use performance-friendly glass approximations and verify contrast and large text.
- No most-used-apps list or rankings, red shame indicators, forced blocking or guilt-inducing messages. Use real data and honest empty states.
- Humorous notifications target the algorithm or scrolling, not the person. Keep them short and natural; offer quieter options.

## Verification gates
- Run available Gradle build, unit tests and lint using the repository wrapper. Run relevant instrumented tests if a device/emulator is available. Use actual logs; do not invent command output or artifacts.
- Test permission grant/denial, notification-only task flow, all durations, completion/cancellation, notification dismissal, process death, reboot, airplane mode, Android notification controls, duplicate scheduling, weekly boundaries, missing data and duplicate XP.
- Inspect actual screenshots when possible; separate emulator results from physical-device results. Report battery and timer limitations honestly.
- Generate a debug APK only when builds succeed; record exact path. Document unsupported behaviors and untested OEM conditions. Do not create production signing credentials without authorization.

## References
- https://developer.android.com/reference/android/app/usage/UsageStatsManager
- https://developer.android.com/reference/android/app/RemoteInput
- https://developer.android.com/develop/ui/compose/notifications/create-notification
- https://developer.android.com/develop/background-work/background-tasks
- https://developer.android.com/develop/background-work/services/alarms
- https://developer.android.com/training/data-storage/room
- https://developer.android.com/compose
- https://developer.android.com/tools/agents/android-skills/browse
