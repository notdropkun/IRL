# IRL — Master Continuity Checkpoint
**Date:** 13 December 2026  
**Project:** IRL (In Real Life)  
**Tagline:** More life. Less scrolling.  
**Status:** IRL 2.0 recovery in progress, as reported by the creator. Future direction recorded; not a new implementation request.

## 0. How to use this checkpoint

This is the product-direction and continuity record for the creator, ChatGPT and future coding agents. It captures the creator's decisions after the Habits First competitor discussion. Read it before planning the next major update. It supplements `IRL update.md`, `IRL_FUTURE_ROADMAP.md`, `IRL_SMART_FEATURES_GUIDE.md` and the repository's consolidated `docs/IRL_2.0_SPEC.md`. Where product direction has explicitly changed here, prefer the newer decision; for active implementation, follow the currently authorized specification and verified source code.

**Do not treat this document as permission to implement the entire roadmap.** Do not interrupt the current recovery run. Version labels are planning horizons, not deadlines. The current APK's actual behavior and test evidence, not a roadmap or a completion report, determine implementation status.

### Latest creator decisions
- IRL is ultimately a phone-and-computer ecosystem, not merely an Android tracker. Windows and macOS are part of the long-term direction.
- Replace the old, boring standalone Tasks experience in the future with an integrated Habits & Routines experience. Preserve useful timers and existing data rather than deleting functionality blindly.
- Habit heatmaps belong in the app and potentially in a home-screen widget. The creator is interested in automatic progress tracking.
- Adaptive Awareness is a strong future direction. Self-Improving Reminders are not an exciting flagship feature; reconsider their usefulness and keep any adaptation simple and optional.
- Intentional Sessions may be useful, but IRL is not a study timer or focus app. Its central job is screen-time awareness and making more room for hobbies and life.
- IRL Moments and Advanced Insights are promising. The exact Insights design needs explanation and approval.
- Learn from competitors' successes and mistakes. Do not build out of rivalry, copy their identity, or add features just to beat a checklist.
- Finish IRL 2.0's premium recovery before broad future work.

## 1. Product identity and non-negotiables

IRL helps people notice how much time they spend on devices, understand their usage patterns and freely choose how they spend their time. It helps them rediscover activities they value: music, reading, creativity, friends, family, learning, movement, recreation and rest. The user is not required to be productive all the time. Legitimate phone/computer usage is not a failure.

IRL's value loop: **notice → understand → choose → act (if desired) → reflect.** Awareness, not coercion. Show reliable information, offer a useful optional next step, and get out of the way.

- No compulsory app blocking, forced habit completion, punitive lockouts, anti-uninstall tricks, public leaderboards, guilt, or pressure to achieve zero screen time.
- Offline-first, local processing, no mandatory account, no ads, no paid AI dependency for core functionality. Cosmetics free.
- Humour targets the scrolling habit or the feed, not the person's worth, appearance, intelligence, identity or mental health.
- No screen-content, message, keystroke or private conversation monitoring. Minimize data and permissions. Clear controls and deletion/reset options for personalization.
- Keep Home simple: no app-ranking list on the main dashboard. Detailed analysis belongs in a separate Insights view.
- Preserve accurate data, accessibility, battery life, OS controls and user autonomy ahead of visual effects.
- Success is usefulness and reduced unwanted friction, not time spent in IRL, streak addiction, or return frequency.

## 2. IRL 2.0 — Current premium recovery (active scope)

The earlier Creator APK was rejected by the creator for broken dock behavior, missing/degraded animations, unconvincing glass, wrong mascot placement and inaudible UI sounds. The recovery session is underway according to the creator. Its new output has not yet been independently verified. Do not mark the recovery successful merely because a build compiles.

### Functional foundation to retain
- Track actual eligible foreground app usage, excluding launcher, locked screen and screen-off time. Avoid overlapping/double counting. Use dynamic launcher detection.
- Split continuous sessions at local midnight; reset daily milestones correctly. Handle reboot, process recreation, timezone changes and incomplete usage history; preserve reliable historical data, weekly progress and task deadlines.
- Overall usage awareness every five minutes of genuine eligible activity, heads-up where permitted, persistent status/restoration at legitimate updates. Respect Android notification settings, dismissal and permissions; no aggressive reposting.
- Muted Apps still count usage but suppress app-specific and overall heads-up interruptions while foreground. Social Apps are a locally suggested, user-editable selection for app-specific reminders/memes; muted precedence.
- Active task countdown notification recovers with its original deadline; expired card normally dismissible. Mark done and Cancel only in the notification; do not restore +5 minutes. Maintain task follow-ups separately.
- Current timer presets and custom task input remain until a separately approved migration.
- One witty personality; approved reaction assets only, independently selected captions; no unlicensed assets or invented replacements presented as authentic memes.
- Personal ranks: Bronze, Silver, Gold, Platinum, Diamond, Ascendant, Immortal, IRL Legend. Preserve history and earned ranks; no punitive loss for necessary device usage. Use approved progression rules and original emblems. Private-by-default share preview.
- Time-reclaimed widget: transparent historical comparison, insufficient-data state, no fabricated estimates or causal claims.
- Retain user data and preferences across updates. Maintain privacy, accessibility and applicable Play Store requirements.

### Premium visual and interaction standard
Android-native Kotlin and Jetpack Compose; iOS-inspired polish, not an iOS port or a WebView. Midnight Glass default, Soft Glass free alternative. Lowercase irl. wordmark and approved original brand assets. Clean typography, consistent spacing, restrained motion, good contrast and light/dark accessibility as supported.

The dock must work: Home / Tasks / Ranked / Settings for current 2.0 scope; stable system insets, meaningful touch targets, fluid moving glass selection lens, reliable back and rapid switching, state restoration. The future Habits & Routines replacement is a later migration, not a command to change the current build.

Genuine backdrop blur/refraction where supported, subtle specular edges and optical depth, optional restrained dispersion; a static gradient alone is not genuine backdrop sampling. Provide performant accessible fallback and document differences. Restore previous working animations instead of regressing them: directional transitions, spring selection, elastic press feedback, animated numbers, toggles, sheets, lists, timers, task completion and achievement reveals. Connect animations to actual state changes. Respect reduced motion.

### Retro Robot — central brand identity
Approved compact metallic retro-tech character, CRT-like black visor, mint digital expressions, articulated gestures. Premium first, playful second; not a generic emoji, static dashboard decoration, childish pet or attention-seeking companion.

- Start at name entry during first onboarding. Glide from left to right, guide the person through real permission controls and actual tabs, point at elements and explain purposes before requests. Refusal, skip and replay must work.
- After onboarding settle into a compact circular interactive icon beside the Settings control on the Home screen. Exact final placement should be visually verified against the creator's intent. Do not permanently occupy a large dashboard card.
- Visible blinking, eye movements, facial changes, subtle idle gestures, head tilts. On tap or suitable event, expand or enter the screen, perform a reaction, then return smoothly.
- Vary greetings and contextual dialogue with cooldowns. No repetitive speech on every tab, no unexpected background speech, no overlap; quiet at night and immediate mute. Use reduced-motion fallback.
- Voice preference: natural, expressive, pleasant young-adult male English, witty/dry/charismatic; **no specific accent requirement** (supersedes earlier Indian-English preference). Mike Mills is a preferred quality reference, not an approved or licensed asset. Local auditions were rejected. Do not reopen voice experimentation or incur charges.
- The existing 100-entry dialogue manifest and import/validation/compression/cue pipeline are reported prepared. Preserve stable IDs. Check actual trigger wiring, script accuracy and current filenames. Final licensed recordings remain pending unless later evidence establishes otherwise. Captions and animations must work without audio; no paid runtime API.

### UI sound and haptics (separate from mascot voice)
Use a small cohesive, licensed sound pack, with actual audible playback for selected navigation/selection, toggle, confirmation, mascot entrance, task completion and achievement events. Independent voice/SFX/haptic controls, sound preview, respect silent mode and accessibility. No overlapping or noisy scrolling sounds. A toggle or packaged WAV alone is not proof of playback. Preserve offline playback.

### References already supplied
- Native rendering: https://github.com/Kyant0/AndroidLiquidGlass ; https://github.com/saratlse/LiquidGlassAndroid
- Visual inspiration: https://github.com/alexburlis/glassyui ; https://github.com/bilalgursen/liquid-glass
- Micro-interactions: https://reactbits.dev/get-started/index (Count Up, Pill Nav, Gooey Nav, Animated List, Blur Text, Specular Button as inspiration, not a React migration)
- Audio: https://bencho.dev/sounds ; https://github.com/cabralorenzo/bencho ; https://www.typeui.sh/ui-sounds
- Approved blueprint image and Retro Robot design review assets in project history.
These are references, not assertions that all assets are free or dependencies compatible. Check licences and compatibility before use; don't introduce paid services.

### Recovery acceptance gate
Verify real running UI, navigation, animations, visible backdrop response, mascot placement and sound audibility; compare to prior working version; no known release-blocking defects in tested scenarios. Keep actual screenshots, screen recording and playback evidence where possible. Do not substitute static mockups or hierarchy dumps for visual proof. Preserve tracking, notifications, user data and all critical behavior. Deliver fresh Creator APK matching tested revision, concise test/limitations report and plain-English smart features guide.

The Android 15 emulator is reportedly very laggy and previously returned black screenshots. Try a bounded diagnosis/optimized configuration, then a lighter Android 14 AVD if useful. Use JVM and targeted Compose/instrumentation tests and synthetic data; do not pretend they prove untested visuals. Only request the creator's phone with permission for a consolidated test session, without accessing unrelated personal data or changing device settings. If unavailable, continue non-device-dependent work and identify runtime gaps. No guarantee of zero bugs.

## 3. IRL 2.5 — Intelligence (next proposed horizon)

The purpose is useful contextual awareness, not a cloud AI chatbot, a focus timer or a productivity score.

### Adaptive Awareness — priority
Use measured usage events to recognize repeated opens of a selected social app, hopping among selected apps, extended eligible foreground use and optional user-defined bedtime patterns. Choose context-appropriate dialogue or an approved reaction asset; coalesce alerts, use cooldowns, respect Muted/Social Apps and five-minute rules. Do not claim the app knows what a person is doing inside an app or why. Exact thresholds remain undecided.

Example: several short returns to a social app could trigger one witty check-in and an optional alternative. Continue/dismiss is always valid. No forced interruption or app blocking.

### IRL Moments — priority
Optional locally stored interests chosen by the user, including custom interests and rest. When useful, offer a small meaningful alternative to scrolling: practise a song, read, work on a creative project, contact a friend, relax. Suggestions are skippable and infrequent; integrate with future Habits & Routines where helpful. No obligation, no productivity pressure, no health or body prescriptions. Allow editing/removing interests and using IRL with none selected.

### Advanced Insights — proposed, explain before design approval
A dedicated view opened from Home, not a cluttered Home or additional required dock tab. Answer three questions: How much time am I using? When and how do patterns repeat? What changes over time?

Potential contents: daily/weekly/monthly trends and comparison periods; total measured device/app time; selected social app totals; longest eligible sessions; repeated openings/app-hopping counts; time-of-day patterns; optional pickup/unlock counts only where reliably available and clearly defined; intentional session summaries; time-reclaimed estimate with baseline and completeness disclosure.

Show plain-language interpretations, not diagnoses. No automatic assertion that reduced time was caused by IRL or that device time is wasted. No fabricated or unavailable metrics. More detail only where useful; keep private by default. Example: "Your selected social apps averaged 45 minutes less this week than the previous valid week." This is an illustrative comparison, not actual user data.

### Intentional Sessions — optional supporting feature
Let someone optionally record a reason for opening an app: reply, look something up, post, watch for fun, or custom. Optional duration and gentle check-in, no blocking or compulsory focus timer. Normal usage still counts. Useful for awareness rather than forcing study. Decide precise UI and priority later.

### Self-Improving Reminders — reconsider, not a flagship
Earlier roadmap proposed adaptation. Creator is unconvinced by it as a standalone feature. Retain only useful supporting mechanisms (variety, cooldowns, deduplication, optional explicit feedback) as candidates. Do not silently infer intent, treat app exits as proof of success, or escalate pressure. Any deeper learning system needs approval, reset/off controls, and evidence of usefulness. No automatic requirement to build it in 2.5.

### IRL Intelligence umbrella (working name, not final branding)
Potential internal architecture: measured events → pattern detection → eligibility/deduplication → context and user preferences → optional reminder/alternative → local record. Separate modules for testing. No LLM is necessary. Present a simple experience rather than dozens of switches.

The active recovery prompt previously allowed a small adaptive/reminder MVP only if the foundation and usage budget permit. This checkpoint does not interrupt that run or retroactively assert it has shipped. Inspect its output before selecting the next scope.

## 4. IRL 3.0 — Lifestyle (future direction)

### Replace standalone Tasks with Habits & Routines
The creator wants a more useful lifestyle experience rather than a boring task button. Keep timer and one-off action capabilities inside the new system and migrate old data safely. Exact tab label, layout and migration behavior are open decisions.

- Habits are optional recurring activities chosen by the user, with daily/weekly frequency where appropriate.
- Routines group activities into a useful sequence (e.g. personal morning, creative evening, weekend); flexible completion/skipping and no enforced gate to using other apps.
- Keep manual completion and optional timers. Distinguish a timer ending from proof that a real-world activity was completed.
- Habit heatmap in app and a potential home-screen widget: visually show recorded activity over time with clear empty/unknown states. No shame-based streak pressure.
- Automatic progress tracking is a desired feature. Reuse existing task automation if verified. The creator reports a task may tick automatically when there is no interaction; audit what this actually means before migration. Do not assume inactivity proves task completion. For future automation, mark whether progress is self-reported, timer-based, measured in a chosen app or independently verified.
- Potential integrations: selected learning/reading/activity signals with consent and suitable permissions/licensing, optional NFC triggers, local automation hooks. Evaluate usefulness and privacy; not all are approved.
- IRL Spaces: optional reminder profiles for different contexts, transparent active profile and manual switching; scheduling only if approved.
- Quick Settings tile: optional easy access to a key IRL action; exact default action undecided.
- IRL Wrapped: occasional local monthly/yearly summaries, original visuals, preview/share with privacy choices. Not another engagement mechanic.
- Mascot Evolution: relevant reactions to actual events and milestones, not an emotional dependency or daily-care pet.

These features may be moved between 2.5 and 3.0 based on dependencies. A useful lightweight tile or Moments feature need not wait for a particular version. Habit migration is explicitly a future product direction, not an active recovery requirement.

## 5. IRL 4.0 — Ecosystem (long-term direction)

The creator explicitly wants cross-platform awareness, because unwanted screen time can shift from a phone to a computer. Android is the foundation; Windows and macOS companions are long-term goals. iOS, browsers, watches and other devices are possible explorations, not current commitments.

- Native or platform-appropriate usage measurement with explicit permissions and transparent platform limitations.
- Consistent local data model for devices, dates/timezones, active sessions, user-selected categories and unknown coverage. Distinguish sum of device usage from non-overlapping person-time when devices are used simultaneously.
- Optional, privacy-respecting cross-device synchronization if approved. Prefer offline/local use and data minimization; no mandatory account or cloud dependence. Decide pairing, storage, encryption, conflict resolution and deletion before implementation.
- Combined Insights that help people understand device switching and trends, without pretending inaccessible platforms have been measured.
- Shared habits/routines/intentions and sensible reminder coordination if useful; do not double-alert or punish switching devices.
- Windows and macOS work requires their own permissions, packaging, OS-specific testing and acceptance gates. Do not assume Android features transfer automatically.

## 6. Competitor lessons (Habits First / Reysu)

Source context: creator shared the video “I spent 1,000 hours building the ultimate screen time app (no subscriptions)”, https://youtu.be/bSDwsZujZCk, and an uploaded video. Earlier analysis was based on sampled visual frames and public product descriptions; exact transcript was unavailable. Do not treat all spoken-only details or current platform availability as verified.

Useful lessons: combine measurement with optional practical actions; routines and habits can provide lasting value; progress visualization, automation and integrations reduce manual effort; desktop support addresses device substitution. Competitor's actual maturity is a reminder to prioritize reliable systems and functional clarity over cosmetic claims. Learn from its successes and potential friction; neither assume it is flawless nor invent failures.

Do not copy its branding, interface, compulsory unlocking mechanism or distinctive assets. Do not introduce blocking simply to match a feature list. IRL's identity is non-restrictive awareness, meaningful alternatives, personal data clarity, optional habits, premium native interactions and an expressive character. The objective is a useful product, not revenge or a claim of superiority without evidence.

## 7. Engineering workflow and future release gates

- Read actual repository state, current approved spec and AGENTS.md. Use relevant installed skills only; avoid needless duplicate loading and broad scans.
- Use cost-aware delegation selectively for bounded independent work; stronger review where genuinely useful. No guarantee that more agents or maximum reasoning saves credits or improves results.
- Preserve recoverable checkpoints. Work in bounded phases; validate shared UI/interaction foundation before propagating changes. Report actual models/skills used only where known.
- Distinguish completed, implemented-but-untested, partial, blocked and planned. A class name, toggle, compilation, test count or concept image alone is not acceptance.
- Validate real UI with runtime evidence, performance, accessibility and audio checks. Test functional regressions and permissions. Use controlled clocks and synthetic event sequences for time boundaries. Do not alter the host clock or personal phone data.
- Keep release-specific human-readable guide updated with actual feature behavior, control locations, thresholds, test steps and status. Review licences and official platform policies when implementing or publishing.
- Do not incur external expenditure without explicit authorization.
- After recovery, inspect the new APK/report and obtain creator feedback before approving 2.5 or a habit migration.

## 8. Open decisions / do not silently decide

Final recovery acceptance; exact Insights metrics and layout; adaptive thresholds/cooldowns; how 2.0 smart MVP behaved if shipped; whether deeper reminder adaptation is worth doing; intentional session UX; interests and suggestion frequency; future Habits & Routines tab name, recurrence and task migration; actual task auto-tick behavior; heatmap/widget semantics; automatic verification sources; recap baseline; Spaces defaults; tile action; desktop architectures and synchronization; final voice recordings and distribution rights; remaining meme and SFX licensing.

## 9. Source and status note

This checkpoint was synthesized from the creator's latest discussion, the earlier competitor analysis and current recovery instructions, and the locally available `IRL_FUTURE_ROADMAP.md`, `IRL_SMART_FEATURES_GUIDE.md` and `IRL update.md` (original specification). The active repository's consolidated specification and new APK were not inspected for this checkpoint. No implementation was performed. Earlier roadmap details remain proposals unless independently approved; the creator's latest direction supersedes outdated preferences.

**North star:** Help people live more intentionally across devices, with reliable awareness, meaningful choices and premium design that gets out of the way. More life. Less scrolling.
