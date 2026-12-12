# IRL 2.0 specification

Source of record: the supplied IRL update brief and the finalized requirements in the December 12, 2026 request. These requirements supersede conflicting legacy project guidance.

## Scope and approval

Phase 1 tracking is complete. The design review is approved, including the Retro Robot appearance, logo concepts, rank progression, share card, widget and motion direction. Use Midnight Glass as the default and offer Soft Glass as a free alternative. The blueprint provides visual inspiration for a native Android application. Its text, screen layout and controls are illustrative. Final mascot voice selection and individual meme rights are separate approvals.

Review the eight screen states, visual identity options, share card, widget, motion and meme slots together. [Design review](../artifacts/verification/irl-2.0/design-review.html)

The premium recovery adds a live sampled dock and selection lens on supported hardware, a fixed Home robot control beside Settings, an optional local name prompt, and individually previewable UI cues. Use the [recovery notes](PREMIUM_RECOVERY.md) for the checkpoint, runtime evidence and open acceptance checks. The [smart features guide](IRL_SMART_FEATURES_GUIDE.md) lists controls and implementation status. Adaptive Awareness and Self-Improving Reminders remain deferred while the premium foundation is being verified.

Use externally produced, approved Retro Robot recordings. The production library defines the spoken copy and cue direction. Review and import the WAVs locally, then normalize, compress and generate lip-sync data in one batch. Verify commercial offline redistribution rights for the exact source recordings before staging a public build. [Dialogue library](MASCOT_DIALOGUE.md) · [Manifest](../tools/mascot/dialogue.json) · [Recording workflow](../tools/mascot/audio-inbox/README.md)

## Finalized mascot and audio

- Base the mascot on the premium Retro Robot in the blueprint. Retain its rounded pearl-metal housing, dark CRT-like visor, antenna and expressive luminous eyes. Keep it witty, self-assured and playful for an adult audience.
- Use warm, confident English with dry sarcasm, playful cockiness, expressive reactions and realistic pauses. Bencho and TypeUI informed the sound direction. The seven interaction cues are original, synthesized locally and bundled for offline playback. The approved mascot recordings are a separate import and rights review.
- Bundle approved pre-rendered clips with captions, independent mute controls and a silent fallback. Author mouth-shape cues against each final recording and time gestures, eye expressions and reactions to its delivery. Drive all cues from the actual audio playback position. Close the mouth in silent intervals and stop cues when playback is paused, skipped or the mascot leaves the screen. Respect reduced motion.
- During onboarding, glide left to right while guiding users through the actual tabs. With reduced motion, transition directly to the next position. Explain each permission before invoking Android's prompt or opening Settings. Allow refusal, skip and replay.
- Vary returning-user greetings by local time, avoid repeats, and keep them quiet when users mute voice. The future removal of notification tone choices does not alter the approved mascot voice.
- Keep running task notifications persistent with the original timer deadline. Elapsed notifications dismiss normally. Keep the +5 minutes action removed.

## Agent routing and verification

The project roles live in .codex/agents. Confirm model and reasoning-level availability before a phase starts. GPT-6 Luna High owns bounded routine work and emulator runs. GPT-6.2 Sol Medium leads. GPT-6.2 Sol High investigates critical bugs and reviews final evidence. Astra requires explicit approval. Keep at most two concurrent delegates, use one owner per file or device and forbid recursive delegation. Use the Codex subscription workflow. Separately billed services require approval.

Use agentic-engineering to define acceptance checks, agent-sort to select phase-specific skills, ai-regression-testing to run before and after fixtures, and irl-android-engineer for production constraints. Use diagnosing-bugs and systematic-debugging when investigating tracking, Kotlin skills only where the code changes, and android-emulator-lab and android-cli for device checks. Load design, performance, accessibility and Play skills only for their relevant phases. Record actual model, skill and test evidence per phase.

The always-loaded project guidance belongs in [AGENTS.md](../AGENTS.md). The skill catalogue below stays available by phase. Preserve the native Compose stack, the test device boundary and the explicit approval gates. [Codex agent configuration](https://learn.chatgpt.com/docs/agent-configuration/subagents)
## Product direction

Evolve the existing IRL application into a polished, humorous, privacy-conscious and Play Store-ready digital wellbeing application.

Retain the name IRL and tagline "More life. Less scrolling."

Use the existing codebase, installed skills and project documentation. Delegate independent engineering, design, testing and policy-review tasks to subagents where available and genuinely useful. Avoid duplicate work and unnecessary token consumption.

## Phase 1 — Critical tracking fixes

The daily screen-time rollover bug still exists despite previous attempts to fix it.

Investigate the actual root cause instead of applying another superficial reset.

- Track daily usage from local midnight to the following local midnight.
- Split continuous usage sessions crossing midnight between the correct dates.
- Reset daily counters and notification milestones at the day boundary.
- Handle process recreation, reboot, timezone changes and continuous overnight usage.
- Preserve historical statistics, active task countdowns and existing achievements.
- Repair inaccurate historical records only where reliable source data exists.
- Add regression tests that reproduce the reported failure before verifying the fix.

Exclude launcher/home-screen usage, lock-screen time and screen-off time from tracked usage.

Count actual foreground application usage without double-counting overlapping events. Detect the current launcher dynamically rather than relying only on hardcoded package names.

## Phase 2 — Smart application reminders

Create two app-selection sections:

**Muted Apps**

Allow users to select installed applications that should not trigger reminders.

Their usage must still count towards total screen time.

Suppress app-specific reminders and overall heads-up interruptions while a muted app is foregrounded. Continue updating the ongoing overall notification silently.

**Social Apps**

Automatically suggest and preselect recognised installed social media and entertainment applications using an offline package catalogue and available Android app categories.

Include popular platforms such as Instagram, Facebook, Snapchat, TikTok, Reddit, X, Threads and YouTube where installed.

Allow users to manually select or deselect any available application. Preserve manual choices when refreshing the installed-app list.

Only selected social applications should receive the existing app-specific leave-app reminders and contextual memes.

Muted Apps take precedence over Social Apps.

Preserve the existing overall five-minute active usage awareness system and working notification restoration. Avoid duplicate alerts and respect notification permissions, dismissal, Do Not Disturb and explicit user controls.

Use scoped Android package visibility wherever possible. Do not introduce QUERY_ALL_PACKAGES without establishing a legitimate need and policy eligibility.

## Phase 3 — One humorous personality

Remove separate Minimal, Casual and Chaotic talking-style choices.

Make humour the default and only notification personality.

Messages should be human, personal, witty, cocky, sarcastic and contextually relevant. Roast scrolling behaviour, never personal insecurities.

Use actual application names, usage durations, repeated openings and task states. Avoid forced slang, generic motivational messages and repetition.

Replace the existing meme collection with 15–20 authentic, manually approved reaction memes.

I will provide the meme images for different notification situations. Give me a numbered situation-to-image mapping and support importing the approved collection.

Do not generate AI meme substitutes or bundle unapproved images.

Separate notification text from image selection to allow greater variety.

Verify asset redistribution rights before including memes in public releases.

Preserve task notification actions and countdown functionality.

## Phase 4 — Ranked achievements

Remove reward restrictions from themes, colour palettes, glass styles, application icons and other customization options. Make all appearance options freely available.

Replace cosmetic unlock progression with an achievement rank system.

Proposed ranks:

Bronze, Silver, Gold, Platinum, Diamond, Ascendant, Immortal and IRL Legend.

Prepare original rank emblem concepts and a transparent progression model for approval.

Reward sustainable improvements, consistency and progress towards personal goals. Do not penalize necessary phone usage, encourage extreme restriction or introduce competitive leaderboards.

Preserve existing earned progress through a safe migration.

Add shareable achievement cards optimized for Instagram Stories and ordinary image sharing.

Use actual verified achievement data, provide a preview and allow users to control which information is included.

No automatic posting or exposure of private app usage history.

## Phase 5 — Premium UI and animation redesign

Make native liquid glass the default visual language.

Use these references:

https://github.com/alexburlis/glassyui

https://github.com/bilalgursen/liquid-glass

https://reactbits.dev/get-started/index

Study their glass rendering, material properties, interaction behaviour, spring physics and relevant micro-animations.

Adapt selected techniques into the existing native Kotlin/Jetpack Compose architecture. Do not migrate IRL to React, React Native or a WebView-based interface.

Use native graphics and shader capabilities where compatible, with efficient visual fallbacks on older or less capable devices.

Retain required third-party notices and comply with each source's licensing conditions.

Create a cohesive, minimalistic, Apple-inspired but distinctly IRL design system.

Prioritize:

- Premium refractive glass surfaces.
- Floating glass bottom navigation.
- Consistent cards, typography, spacing and icons.
- Fluid tab transitions and spring-based interaction feedback.
- Restrained animated counters and content reveals.
- Clean, grouped settings with minimal reading.
- Improved light and dark appearances.
- Smooth, responsive and accessible interactions.

Use React Bits selectively. Suitable inspirations include Count Up, Pill Nav, Gooey Nav, Animated List, Blur Text and Specular Button.

Do not overuse animations, particles, glowing borders, background effects or expensive shaders.

Maintain readability, reduced-motion support, battery efficiency and smooth scrolling.

## Phase 6 — Brand identity and onboarding

Prepare three refined logo concepts while retaining the recognisable IRL identity.

Use the finalized Retro Robot mascot described above.

Use the mascot to introduce IRL during first-time onboarding.

Explain the purpose of each required permission in brief, friendly language before launching the corresponding Android permission request or settings screen.

Use clean character animations and smooth transitions between onboarding stages.

Allow users to skip or revisit the tutorial and respect permission refusal.

## Phase 7 — One home-screen widget

Create only one native Android widget.

Display the user's estimated time reclaimed relative to a clearly defined historical baseline.

Use the same premium design language within Android widget limitations.

Handle insufficient historical data honestly. Do not invent time-saved statistics or imply proven causation.

Update efficiently without unnecessary background processing.

## Phase 8 — Permanent Google Play compliance

Treat Play Store readiness as a permanent project requirement.

Review current official Google Play policies covering:

- Usage access and sensitive device information.
- Installed-app visibility.
- Background execution and foreground services.
- Notification behaviour.
- Permission disclosures and user consent.
- Privacy policy and Data safety declarations.
- Target SDK requirements.
- Third-party dependencies and asset licensing.

Use legitimate Android APIs. Do not bypass operating system restrictions or explicit user controls.

Keep the application offline-first, ad-free and free of unnecessary accounts, analytics or data collection.

Record actual compliance findings and unresolved policy risks. Do not claim guaranteed Play Store approval.

Update AGENTS.md and the existing project documentation to preserve these requirements for all future development.

## Execution and approval

First inspect the existing implementation and produce a concise implementation plan.

Fix and verify the midnight rollover and tracking bugs first.

Then prepare a visual design review containing:

- Two complete UI directions.
- Home, Tasks, Ranked and Settings mockups.
- Three logo concepts.
- Retro Robot poses, motion tests and production recording review.
- Rank emblem and Instagram share-card concepts.
- Widget concept.
- Proposed motion system.
- Meme situation mapping.

Present these for my approval before committing to the full visual redesign, final branding or meme integration.

Keep unrelated working functionality intact.

Use relevant existing skills and avoid unnecessary dependency changes, extensive refactoring or indiscriminate subagent use.

After approved implementation, run targeted regression, performance and UI tests, update README, project specifications, progress, privacy and test documentation, and produce the updated Creator APK.

Clearly distinguish completed work, actual test evidence, unverified behaviour and remaining blockers.

The goal is not to build the largest wellbeing app. The goal is to build a genuinely enjoyable, polished and reliable one.


# Mandatory Skill Usage and Autonomous Android Testing

## 20. Skill utilization

I have already installed an extensive collection of development, design, animation, debugging and testing skills. Do not ignore them.

Before implementing each phase, explicitly discover and read the relevant SKILL.md files.

Use the following task-specific skill selection:

**Core engineering and bug fixing**

- irl-android-engineer
    
- systematic-debugging
    
- diagnosing-bugs
    
- kotlin-patterns
    
- kotlin-coroutines-flows
    
- android-clean-architecture
    

**Premium liquid-glass UI**

- impeccable
    
- ui-ux-pro-max
    
- design-system
    
- liquid-glass-design
    
- make-interfaces-feel-better
    
- adaptive
    
- edge-to-edge
    

**Animations and navigation**

- compose-animations
    
- compose-state-and-effects
    
- jetpack-compose-performance
    
- navigation-3
    

**Mascot, branding and personality**

- imagegen
    
- brand
    
- brand-voice
    
- humanizer
    

Use image generation for original mascot concepts, never for replacement internet memes.

**Android testing and debugging**

- android-emulator-lab
    
- android-cli
    
- testing-setup
    
- kotlin-testing
    
- tdd
    
- verification-before-completion
    

**Performance**

- android-profiler
    
- anr-audit-and-fix
    
- jetpack-compose-performance
    

**Security, accessibility and Play Store readiness**

- accessibility
    
- play-policy-insights
    
- android-permissions-security
    
- android-intent-security
    
- r8-analyzer
    

**Project documentation**

- writing-for-agents
    

Prefer project-specific skills over general-purpose alternatives. Use platform-specific implementation guidance appropriate for native Kotlin and Jetpack Compose. Adapt web and iOS design techniques without introducing incompatible frameworks.

If a skill is not automatically discovered, locate its installed SKILL.md and review it directly. Verify that cached skills are usable before relying on them.

Do not load every skill simultaneously. Select the smallest relevant combination for each task to conserve context and credits.

Record these skill-routing instructions permanently in AGENTS.md so future Codex, OpenCode and T3 Code sessions follow them.

Each phase's completion report must briefly identify the skills actually used and how they contributed.

## 21. Autonomous Android 15 emulator testing

I have already installed an Android 15 emulator (API 35) on my computer.

Use this existing emulator as the primary development, debugging and testing environment. Do not depend on my physical phone for routine testing.

Use android-emulator-lab and android-cli.

Automatically:

- Discover the installed AVD using emulator -list-avds.
    
- Start the existing Android 15 emulator if it is not running.
    
- Verify the ADB connection and completed boot.
    
- Build and install the latest Creator APK.
    
- Launch IRL and interact with its interface using ADB, UI Automator and available instrumentation tools.
    
- Capture screenshots and inspect the actual rendered interface.
    
- Collect Logcat output and relevant Android diagnostics.
    
- Reproduce bugs, implement fixes, rebuild, reinstall and retest.
    

Test the following:

- Midnight rollover during continuous usage.
    
- Launcher and lock-screen exclusions.
    
- Muted and Social Apps.
    
- Five-minute heads-up reminders.
    
- Notification dismissal and restoration.
    
- Active task countdowns and expiry.
    
- First-time mascot onboarding.
    
- Permission granting and refusal.
    
- Mascot animations and audio synchronization.
    
- Liquid-glass rendering.
    
- Tab transitions and micro-animations.
    
- Ranked rewards and achievement sharing.
    
- Home-screen widget functionality.
    
- Crashes, ANRs, layout defects and performance regressions.
    

Use isolated emulator test data. For midnight testing, use an injectable test clock and a controlled emulator time-boundary test where supported. Do not change the host computer's clock.

For UI improvements, follow a build, screenshot, inspect, refine and retest workflow rather than relying solely on source code or visual assumptions.

Perform targeted tests after each implementation phase and a complete relevant regression test before final delivery.

Explicitly target the emulator's ADB serial number. Do not accidentally modify my physical phone, personal data or unrelated applications.

If the emulator encounters an error, investigate and attempt reasonable recovery before declaring testing blocked.

Do not claim that a feature works merely because the APK builds successfully. Provide actual test evidence.

Clearly distinguish emulator-verified functionality from behaviour that still requires physical-device testing.

Keep emulator testing efficient, avoid unnecessary rebuilds and repeated screenshots, and preserve the existing design, branding, meme and voice approval checkpoints.
