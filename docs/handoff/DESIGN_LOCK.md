# Creator-approved IRL 2.0 design
IRL is an offline-first digital awareness app, not a forced blocker, competitive leaderboard or productivity suite. More life. Less scrolling. No guilt, no ads, no accounts. User chooses meaningful activity. Keep Midnight Glass and Soft Glass, native Compose, accessible layouts, premium tactile material.

## Seventeen original changes
1. Fix top clipping on Home/Ranked and all shared scroll/inset paths; first/last content accessible, no obscured headings, natural scroll behind floating surfaces.
2. Shared floating glass header; circular irl. wordmark, + Tasks, Retro Robot and Settings on Home; appropriate section titles and Settings elsewhere. Mascot caption below header and above Today, never covering headings.
3. Enlarge bottom dock substantially, icons, labels, padding and lens; preserve currently working interaction.
4. Correct live reflective glass backdrop sampling/coordinate transforms, no ghosts, jumps or fake opaque overlay; same optical identity in header.
5. Dock exactly Home, Tasks, Ranked; Settings in section headers. Back restores previous tab and scroll.
6. Home order Today, last 7 days, IRL Moments, then Daily recap if available.
7. Remove Your Tasks card from Home without deleting tasks.
8. + Tasks labeled pill quick-add in header.
9. Remove Past achievements from Ranked visible page, preserve history.
10. Simple rank share: consistent theme, 9:16 1080x1920 target, privacy default, preview then native Android Sharesheet, no redundant instructions.
11. Eight distinct original rank emblems; see geometry reference. Preserve actual progression thresholds.
12. Compact Ranked hierarchy, progressive disclosure, current rank hero and weekly recap; compact retained Legacy XP as in approved previews.
13. Circular irl. wordmark same diameter as mascot/settings.
14. Daily recap only with meaningful new data; persistent per-recap X dismissal, retain history.
15. Small subtly tinted share control at corner of rank hero.
16. + Tasks same height/material as other header controls; wider for label.
17. Earlier unlocks and How ranks work in Settings; expandable FAQ covering actual tracking, ranks, reclaimed time, permissions, notification behavior, muted/social apps and privacy.

## Motion / touch
Pill Nav + Glass Surface-inspired dock; shared glass header with Elastic + touch-triggered Glare (not mouse hover). Gradual Blur at boundaries; Animated Content-style page transitions; Count Up for stats, Split Flap for main time; staggered chart entry, animated goal ring and touch-selectable daily stats; animate on first display or meaningful changes, not endlessly. Magic Bento + Holo Card-inspired rank hero, Metallic Paint-inspired emblem surfaces, Blur Text for mascot, Animated List for Settings/FAQ, Animated Content recap, Click Spark for meaningful completion, subtle Star Border for celebration without overriding Gravity Forge. Native implementations, not direct React migration. Space Grotesk rank display and Manrope supporting text in reveal; verify bundled font license. Preserve existing body typography unless required.

## Existing behavior to protect
- Foreground eligible app usage only; exclude launcher, lock, screen-off/nonapp; dynamic launcher detection; correct midnight/timezone splits; preserve real history, avoid fabricated repairs and inflated counts.
- Muted apps count usage but suppress awareness interruptions while foreground; muted precedence. Social Apps user-editable defaults for known installed social apps; app-specific memes only social.
- Ongoing overall usage status; existing five-minute active heads-up behavior; restore legitimate ongoing notifications without overriding system refusal. Active task ongoing with same deadline after restart; expiry normal dismissible notification with Mark done/Cancel, no +5 action, optional follow-up existing flow. Preserve task semantics, do not infer real-world completion from elapsed timer.
- Preserve actual rank qualification/threshold logic; no losses or competitive leaderboards. Reclaimed time requires comparable historical baseline and honest insufficient-data state.
- Existing widget, onboarding permissions, saved settings, task data and ranks must survive upgrade.
- Retro Robot pearl/silver/graphite, black CRT visor, mint expressive eyes, antenna and articulated arms. Onboarding from name entry through permission explanations and actual pages; respect skip/refusal and replay. Circular icon near Settings, expressive idle blink/eyes; tap/appropriate events expand/caption/return. Existing cooldown, quiet hours, voice mute/subtitles and no overlapping speech. Do not change approved character.
- No new volume slider or sound preview section. Retain existing controls without inventing rejected additions. Respect system audio and haptics settings.
- IRL Moments only currently approved smart feature; Adaptive Awareness, advanced insights, Habits & Routines, ecosystem/sync and other roadmap ideas deferred.
