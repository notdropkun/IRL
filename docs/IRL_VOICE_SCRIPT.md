# Retro Robot recording script

Archived recording draft. Use the [production dialogue library](MASCOT_DIALOGUE.md) for current copy and delivery instructions.

Kokoro voice direction. Speak conversationally, with the confidence of someone who knows when to leave a pause. Let the joke land before moving on. Keep permissions clear and unhurried. Roast the feed and its tricks.

| Clip ID | Dialogue | Performance |
| --- | --- | --- |
| intro | “I’m IRL. I keep an eye on your screen time so you can get back to whatever you picked up the phone to do. Yes, even if you’ve forgotten.” | Warm opening. Brief pause before the aside. |
| permission_usage | “Usage access lets me measure how long apps are on screen. I don’t read what’s in them. If you’re ready, I’ll open Android Settings.” | Plain and calm. Wait for the user to continue. |
| permission_notifications | “Allow notifications if you want screen-time nudges and task timers in your notification shade. You can leave them off.” | Clear invitation. |
| permission_alarms | “Precise reminders help timers ring closer to when you expect. That’s optional.” | Matter-of-fact. |
| permission_battery | “Android can delay reminders in the background. Battery settings let you choose how much leeway IRL gets.” | Calm. No request to disable a safeguard. |
| tab_home | “Home shows today’s measured app time and your goal. Somewhere in there is the thing you meant to do.” | Point at today’s time first. |
| tab_tasks | “Give a task a name and pick five, fifteen, or thirty minutes. I’ll keep time. You do the interesting bit.” | Small smile on the last line. |
| tab_ranked | “Ranked tracks progress against your own goals. A steady week counts for more than one heroic Tuesday.” | Lift slightly on “heroic Tuesday.” |
| tab_settings | “Settings is where you pick your reminders, tune the look, or mute me. Bold option to put right there.” | Deadpan aside. |
| morning_a | “Morning. The feed has already started without us. How brave.” | Quiet and dry. |
| morning_b | “Good morning. We could give the day a head start.” | Easy smile. |
| afternoon_a | “Afternoon. The feed is still available for meetings that could have been a walk.” | Businesslike setup. |
| afternoon_b | “Welcome back. What are we actually here to do?” | Curious. |
| evening_a | “Evening. The scroll can end on a cliffhanger.” | Soft landing. |
| evening_b | “I had a word with the feed. It said this time would be different. Adorable.” | Pause before “Adorable.” |
| night_a | “Quiet hours for the rest of the world. The feed never got the memo.” | Lower volume and slower pace. |
| night_b | “Still up? I’ll keep this brief. What did you come here for?” | Gentle. |
| reaction_return | “Back already? The feed must have put out fresh towels.” | Brief surprise. |
| reaction_loop | “Same door, same room. The algorithm really should pay you rent.” | Observant and dry. |
| reaction_milestone | “Quick time check. Want to keep going, or was this the bit where we meant to leave?” | Neutral choice. |
| reaction_intention | “Remember what you opened your phone for? I can wait while you check.” | Warm. |
| reaction_elapsed | “Time’s up. If you need another minute to finish, the dramatic pause is entirely yours.” | Easy, without urgency. |
| task_done_a | “Done. That went surprisingly well for a plan made on a phone.” | Smile, then land “phone” lightly. |
| task_done_b | “Task complete. Look at us using technology on purpose.” | Understated satisfaction. |
| rank_bronze | “Bronze. Every good comeback needs a first scene.” | Warm. |
| rank_silver | “Silver. A little consistency looks good on you.” | Genuine. |
| rank_gold | “Gold. Apparently the plan had legs.” | A small amused lift. |
| rank_platinum | “Platinum. You’re making steady look suspiciously easy.” | Playful. |
| rank_diamond | “Diamond. All those little choices started adding up.” | Give the line room. |
| rank_ascendant | “Ascendant. The algorithm can file an appeal.” | Deadpan. |
| rank_immortal | “Immortal. The rank, obviously. I’m a robot, not a doctor.” | Pause before “obviously.” |
| rank_legend | “IRL Legend. That’s a lot of time spent on things you actually meant to do.” | Sincere. |

## Producer handoff

Render one clean, dry, mono 16-bit PCM WAV per clip with the approved Kokoro recipe. Use the clip ID as the filename and include the final caption. Retain evidence of the model and voice terms for commercial, offline redistribution.

Place approved files under `app/src/main/assets/mascot/`. For each `intro.wav`, provide `intro.json` with a caption and a time-ordered cue list. Each cue is a complete pose, timed against the final WAV in milliseconds. Start at zero with a closed mouth, close the mouth during pauses and at the end, and use only the pose names supported by the player.

```json
{
  "caption": "Example",
  "cues": [
    {"ms": 0, "mouth": "closed", "eyes": "neutral", "gesture": "none"},
    {"ms": 170, "mouth": "wide", "eyes": "smile", "gesture": "nod"},
    {"ms": 810, "mouth": "closed", "eyes": "neutral", "gesture": "none"}
  ]
}
```

Use mouth shapes `closed`, `open`, `wide`, `round`, and `teeth`. Eyes support `neutral`, `smile`, `squint`, `blink`, and `wide`. Gestures support `none`, `nod`, `point`, `tilt`, and `shrug`. The example timestamps are illustrative.

Run `python tools/import_mascot_audio.py <folder>` from the project root to validate the delivery. Add `--stage-approved` after checking the producer’s grant. Staging rejects existing names.

Bencho and TypeUI effects belong on a separate effects track. Use short approved sounds at transitions or confirmation cues and keep speech intelligible. The exact sound assets and their redistribution terms are still needed.

When wiring the approved mascot, use `rememberMascotPlayback` with the clip ID, fallback text and the user's mute and motion preferences. Bind the returned pose to the robot's face and gesture state and show the caption beneath it. Pass a null clip when the robot leaves the screen and issue a new request number when the user replays a line.
