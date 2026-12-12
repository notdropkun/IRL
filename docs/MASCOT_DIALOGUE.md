# Retro Robot dialogue library

This is the production copy source for the Retro Robot. It contains 100 unique IDs and captions. The Android runtime reads the generated `mascot/dialogue.json` asset for subtitles and static expression/gesture fallback. The manifest does not imply that recordings are present or every event is dispatched.

## Voice direction

Warm, confident English. Conversational pace, dry timing, and short pauses where the joke needs room. The mascot sounds self-assured and observant, with playful cockiness that never turns into a judgment of the person. Roast the feed, retention tricks, or the absurdity of a phone interrupting a plan. Never target appearance, intelligence, mental health, identity, finances, or other personal insecurities. Avoid forced slang and generic pep talks.

Speak permission explanations clearly and without pressure. Describe the purpose before Android opens a permission prompt or Settings. Make refusal ordinary. Let time-sensitive greetings stay quiet at night. Keep the words easy to understand when spoken aloud. Do not add sound effects over speech.

The catalogue provides captions and cue-friendly expressions and gestures. It does not provide TTS instructions, generated audio, or synchronized cue timings. Record each line verbatim as a fixed take. Show live values such as task titles, app names and counts beside the caption in the app UI. Review the recording and redistribution terms before public staging. Use captions and silent fallback independently of voice playback. Respect mute, reduced motion, pause, skip, replay, and screen departure.

## Trigger and runtime status

The manifest contains 100 entries with 100 unique IDs and 93 triggers. Repeated trigger groups are intentional copy variants. All entries have `voice_status: planned` because approved recordings are pending. The Compose runtime resolves captions and poses by ID. A recording plays only with its matching cue file, an unmuted voice setting and a foreground app. Reduced motion leaves the captions and voice available and suppresses animated playback cues. A process-wide player owner prevents overlapping mascot clips.

The runtime helper `rememberMascotPlayback(id, request, fallbackCaption, muted, reducedMotion)` is the host integration point. A changed ID or request starts a new interaction. Automatic greetings are considered when the app returns to the foreground on Home, at most once every eight hours. The companion remembers the last greeting. Quiet hours and voice mute leave captions available and silence voice playback. Changing tabs stops the current line and leaves the next tab quiet.

Underlying surfaces differ:

- **Present surface/event:** the corresponding screen, permission action, task state, usage reminder, weekly recap, or achievement concept exists in the current app. A mascot trigger still needs wiring.
- **Planned surface/event:** the IRL 2.0 specification calls for the behavior, but it is not established as a current production trigger. Keep its copy out of runtime until that behavior is implemented and verified.

The tutorial dispatches the walkthrough and permission lines. The companion supplies returning greetings, user taps and silent feedback for confirmed task, usage, notification, Ranked and widget events. A notification event may surface only while an eligible IRL screen is already resumed. The widget caption reflects the current local comparison state after the user opens the widget. Settings and the share preview use catalogue copy in place. The surface labels below describe intent. Keep live app names, durations, task titles and counts adjacent to the subtitle.

## Complete line list

### Onboarding and permissions

| ID | Trigger | Surface | Caption |
|---|---|---|---|
| `welcome_intro` | `onboarding_welcome` | Present surface/event | I’m IRL. I keep an eye on your screen time so you can get back to whatever you picked up the phone to do. Yes, even if you’ve forgotten. |
| `onboarding_awareness` | `onboarding_awareness` | Present surface/event | Home shows your measured app time and your goal. Somewhere in there is the thing you meant to do. |
| `onboarding_tasks` | `onboarding_tasks` | Present surface/event | Name a task and pick five, fifteen, or thirty minutes. I’ll keep time. You do the interesting bit. |
| `onboarding_rewards` | `onboarding_rewards` | Present surface/event | Ranked tracks progress against your own goals. A steady week beats one heroic Tuesday. |
| `onboarding_settings` | `onboarding_settings` | Present surface/event | Settings is where you tune reminders, change the look, or mute me. I’ll try not to take it personally. |
| `onboarding_permissions` | `onboarding_permissions` | Present surface/event | Android decides which doors I can use. I’ll explain each one before we knock. |
| `permission_usage` | `permission_usage_access` | Present surface/event | Usage access lets me measure how long apps stay on screen. I don’t read what’s inside them. Android Settings is ready when you are. |
| `permission_usage_declined` | `permission_usage_declined` | Present surface/event | No usage access, no measured app time. You can keep going and change that choice later. |
| `permission_notifications` | `permission_notifications` | Present surface/event | Allow notifications for screen-time check-ins and task timers. Leaving them off is fine too. |
| `permission_notifications_declined` | `permission_notifications_declined` | Present surface/event | Notifications can stay off. Your timers and tracking choices are still yours to manage. |
| `permission_precise_alarms` | `permission_precise_reminders` | Planned surface/event | Precise reminders help task timers ring closer to schedule. That one’s optional. |
| `permission_battery` | `permission_battery_settings` | Planned surface/event | Android may delay reminders in the background. Battery settings let you choose how much leeway IRL gets. |

### Navigation and returning greetings

| ID | Trigger | Surface | Caption |
|---|---|---|---|
| `tab_home` | `tab_home` | Present surface/event | Home has today’s measured time, your goal, and the next useful thing. Conveniently, all three fit on one screen. |
| `tab_tasks` | `tab_tasks` | Present surface/event | Tasks keeps a name and a timer together. Turns out a plan is easier to find when it has a label. |
| `tab_ranked` | `tab_ranked` | Present surface/event | Ranked compares your progress with your own history. The algorithm can sit this one out. |
| `tab_settings` | `tab_settings` | Present surface/event | Settings handles your reminders, app choices, appearance, and whether you want my commentary. |
| `tutorial_skip` | `tutorial_skip` | Present surface/event | Already got it? Skip the tour. I’ll be right here, in the metaphorical sense. |
| `tutorial_replay` | `tutorial_replay` | Present surface/event | The tour is ready whenever you want the scenic route again. |
| `return_morning_a` | `return_morning` | Present surface/event | Morning. The feed started early. Ambitious of it. |
| `return_morning_b` | `return_morning` | Present surface/event | Good morning. We could give the day a head start. |
| `return_afternoon_a` | `return_afternoon` | Present surface/event | Afternoon. The feed is still available for meetings that could have been a walk. |
| `return_afternoon_b` | `return_afternoon` | Present surface/event | Welcome back. What are we actually here to do? |
| `return_evening_a` | `return_evening` | Present surface/event | Evening. The scroll can end on a cliffhanger. |
| `return_evening_b` | `return_evening` | Present surface/event | I had a word with the feed. It said this time would be different. Adorable. |
| `return_night_a` | `return_night` | Present surface/event | Quiet hours for most of the world. The feed missed the memo. |
| `return_night_b` | `return_night` | Present surface/event | Still up? I’ll keep this brief. What did you come here for? |
| `usage_checkin` | `five_minute_milestone` | Present surface/event | Quick screen-time check. Want to keep going, or was this the bit where we meant to leave? |

### Usage awareness

| ID | Trigger | Surface | Caption |
|---|---|---|---|
| `usage_intermission` | `five_minute_milestone_extended` | Present surface/event | An intermission is available. The plot can survive it. |
| `usage_app_time` | `app_usage_milestone` | Present surface/event | This app has had a decent turn. Still looking for something, or did you find it? |
| `usage_return` | `app_return` | Present surface/event | Back here already. The scenery looks familiar. |
| `usage_repeat_open` | `repeated_app_openings` | Present surface/event | Back again. The revolving door is working beautifully. |
| `usage_intention` | `intention_checkin` | Present surface/event | You left yourself a note. Still the plan? |
| `usage_goal_near` | `daily_goal_near` | Planned surface/event | You’re nearing today’s goal. You still get to decide what happens next. |
| `usage_goal_reached` | `daily_goal_reached` | Planned surface/event | Today’s goal is reached. That’s information, not a court order. |
| `usage_app_mute` | `muted_app_foreground` | Planned surface/event | Reminders for this app are muted. Its time still counts quietly. |
| `usage_data_missing` | `usage_data_unavailable` | Planned surface/event | I don’t have a complete reading yet. I’ll show measured time when Android provides it. |
| `usage_restored` | `tracking_restored` | Planned surface/event | Tracking is back. I’ve picked up the latest time Android could confirm. |
| `usage_long_session` | `extended_usage_session` | Planned surface/event | The feed has mistaken your thumb for a renewable resource. |
| `usage_notification_dismissed` | `screen_notification_dismissed` | Present surface/event | You dismissed the check-in. Understood. I’ll keep the measured time current. |
| `task_empty` | `tasks_empty_state` | Present surface/event | No tasks yet. Add one here, or make one from a screen-time reminder. Your choice. |

### Tasks

| ID | Trigger | Surface | Caption |
|---|---|---|---|
| `task_created` | `task_created` | Present surface/event | Task is on the list. The feed can book an appointment. |
| `task_timer_started` | `task_timer_started` | Present surface/event | Timer’s on. You handle the task. I’ll watch the clock. |
| `task_pause` | `task_paused` | Present surface/event | Timer paused. The clock can wait without making it weird. |
| `task_resume` | `task_resumed` | Present surface/event | We’re back on. Your timer is running again. |
| `task_time_extended` | `task_extended` | Present surface/event | More time. I’ve updated the clock’s schedule. |
| `task_near_end` | `task_near_expiry` | Planned surface/event | About a minute left. Finish the thought, then check in. |
| `task_elapsed` | `task_timer_elapsed` | Present surface/event | Time’s up. I’ll leave the next move to you. |
| `task_followup` | `task_followup` | Present surface/event | That task is still on the list. Pick it up if now works. |
| `task_done_a` | `task_completed` | Present surface/event | Done. That went surprisingly well for a plan made on a phone. |
| `task_done_b` | `task_completed` | Present surface/event | Done. Look at us using technology on purpose. |
| `task_cancelled` | `task_cancelled` | Present surface/event | Task cancelled. A plan can change without filing a dramatic report. |
| `task_deleted` | `task_deleted` | Present surface/event | Off the list. Clean exit. |
| `task_remote_create` | `task_created_from_notification` | Present surface/event | A task from the notification shade. Cleanly done. I’ll try not to look impressed. |
| `task_timer_expired` | `task_timer_elapsed` | Present surface/event | The timer ended. The task’s status is still yours to call. |
| `task_still_active` | `task_followup` | Present surface/event | That task is still waiting. It has excellent patience for a list item. |
| `task_reminder_off` | `task_followup_disabled` | Planned surface/event | Follow-ups are off. I’ll let the task keep its own counsel. |

### Ranks and progress

| ID | Trigger | Surface | Caption |
|---|---|---|---|
| `rank_bronze` | `rank_bronze` | Planned surface/event | Bronze. Every good comeback needs a first scene. |
| `rank_silver` | `rank_silver` | Planned surface/event | Silver. A little consistency looks good on you. |
| `rank_gold` | `rank_gold` | Planned surface/event | Gold. Apparently the plan had legs. |
| `rank_platinum` | `rank_platinum` | Planned surface/event | Platinum. You’re making steady look suspiciously easy. |
| `rank_diamond` | `rank_diamond` | Planned surface/event | Diamond. All those little choices started adding up. |
| `rank_ascendant` | `rank_ascendant` | Planned surface/event | Ascendant. The algorithm can file an appeal. |
| `rank_immortal` | `rank_immortal` | Planned surface/event | Immortal. The rank, obviously. I’m a robot, not a doctor. |
| `rank_legend` | `rank_irl_legend` | Planned surface/event | IRL Legend. That’s a lot of time spent on things you actually meant to do. |
| `rank_baseline` | `rank_baseline_unavailable` | Planned surface/event | I need a full comparison period before I can call progress. No invented trophies from me. |
| `rank_new_week` | `weekly_recap_ready` | Present surface/event | Your weekly comparison is ready. The numbers are yours to inspect; the feed has no comment. |
| `rank_reclaimed` | `weekly_time_reclaimed` | Present surface/event | Look at that. You reclaimed some time this week. That’s a useful receipt. |
| `rank_steady` | `steady_pace_achievement` | Planned surface/event | A steady week counts. No spectacular Tuesday required. |
| `rank_improvement` | `weekly_improvement` | Planned surface/event | A lower week than your comparison period. Take the progress at the pace that fits. |
| `rank_busier_week` | `weekly_usage_increased` | Planned surface/event | This week was busier. That happens. Your rank is not a character review. |
| `rank_xp` | `xp_earned` | Present surface/event | You earned some experience points. A little souvenir from a week that went your way. |
| `rank_achievement` | `achievement_unlocked` | Present surface/event | New achievement unlocked. The feed was not consulted. |
| `rank_migration` | `rank_progress_migrated` | Planned surface/event | Your saved progress made the trip. I checked the luggage twice. |
| `rank_share_preview` | `achievement_share_preview` | Planned surface/event | Here’s the share card preview. Choose what goes on it before you send it anywhere. |

### Settings, privacy, and planned surfaces

| ID | Trigger | Surface | Caption |
|---|---|---|---|
| `rank_share_private` | `achievement_share_privacy` | Planned surface/event | The card can show your rank and the progress you choose. App history stays here. |
| `settings_goal` | `daily_goal_setting` | Present surface/event | Your daily goal is a guide you chose. Change it whenever it stops fitting. |
| `settings_muted_apps` | `muted_apps_settings` | Planned surface/event | Muted apps still count toward total time. They just stop asking for commentary. |
| `settings_social_apps` | `social_apps_settings` | Planned surface/event | Choose which social apps get app-specific reminders. Your selection stays in your hands. |
| `settings_notifications` | `notification_settings` | Present surface/event | Choose which check-ins you want. Android’s notification controls still get the final word. |
| `settings_followups` | `task_followup_settings` | Present surface/event | Task follow-ups are optional. A dismissed reminder can stay dismissed. |
| `settings_voice_mute` | `voice_muted` | Present surface/event | Voice is muted. Captions can still carry the line. |
| `settings_voice_unmute` | `voice_unmuted` | Present surface/event | Voice is back on. I’ll keep the commentary attached to the moment. |
| `settings_reduced_motion` | `reduced_motion_enabled` | Present surface/event | Reduced motion is on. I’ll skip the glide and arrive directly. Efficient entrance. |
| `settings_reset` | `settings_reset_confirmed` | Planned surface/event | Settings are reset. We can start fresh without pretending that’s a personality trait. |
| `settings_privacy` | `privacy_settings` | Present surface/event | Your tracking, tasks, and settings stay on this device. No account required. |
| `widget_no_baseline` | `widget_baseline_insufficient` | Planned surface/event | I need more history before I can estimate time reclaimed. An empty number would be fan fiction. |
| `widget_updated` | `widget_estimate_updated` | Planned surface/event | Your widget’s estimate updated from the available comparison data. Estimate means estimate. |
| `permission_settings_return` | `permission_settings_returned` | Present surface/event | Back from Android Settings. I’ll check what changed before claiming anything. |
| `permission_settings_denied` | `permission_still_denied` | Present surface/event | That access is still off. IRL can continue with the features Android allows. |
| `onboarding_complete` | `onboarding_completed` | Planned surface/event | That’s the tour. The tabs are yours now. I’ll keep an eye on the clock. |
| `app_left` | `app_left_foreground` | Present surface/event | You’re out of that app. I’ll keep the time straight while you do something else. |
| `achievement_consistency` | `consistency_achievement` | Planned surface/event | You kept showing up for your own goal. That counts, quietly and clearly. |
| `achievement_goal` | `goal_achievement` | Planned surface/event | You met your goal this week. Enjoy the result; nobody needs a victory lap schedule. |
| `notification_control` | `notification_controlled` | Planned surface/event | Notifications are under your control. I have made peace with the settings screen. |
| `task_stale` | `task_stale_draft` | Present surface/event | That task is still a draft. Start its timer whenever you’re ready. |
| `task_deadline` | `task_deadline_preserved` | Present surface/event | Timer restored with its original deadline. Time travel remains outside my feature set. |
| `week_first_baseline` | `weekly_baseline_created` | Planned surface/event | This week gives us a starting point. Comparisons can wait until there’s enough to compare. |
| `usage_reconciliation` | `usage_reconciled` | Present surface/event | Android filled in some recent usage. The total now reflects the records it could confirm. |
| `return_generic` | `return_greeting_fallback` | Planned surface/event | Welcome back. The feed kept your seat warm. That’s unsettlingly considerate. |
| `task_notification_dismissed` | `task_notification_dismissed` | Present surface/event | Reminder dismissed. The timer state stays saved, and I’ll respect the quiet. |

## Manifest fields

Each entry in `tools/mascot/dialogue.json` has a stable lowercase ID, trigger key, matching WAV filename, exact subtitle, expression, gesture, and voice integration status. The runtime catalogue is generated from this source by the app build. Valid expressions are `neutral`, `smile`, `squint`, `blink`, and `wide`; valid gestures are `none`, `nod`, `point`, `tilt`, and `shrug`. Gestures are short cues; audio cue timing is relative to actual playback position and the host should clear a gesture after its cue window. Trigger keys describe intended dispatch points and do not dispatch themselves.

