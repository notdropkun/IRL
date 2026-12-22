# Acceptance and evidence matrix
Every row starts NOT RUN for this handoff. T3 records pass/fail/blocked, device/API, build commit/hash, steps, observed result, evidence path. No claims of testing based only on code or browser concept.

| ID | Area | Required test / acceptance |
|---|---|---|
| R01 | Recovery | Verify git and APK provenance, backup/rollback, existing data-preserving upgrade. |
| R02 | Tracking | Midnight, timezone, screen-off, lock, launcher exclusions, reboot, app switches, no inflated usage. |
| R03 | Awareness | Muted precedence, social selection persistence, permission refusal, DND/notification behavior. |
| R04 | Tasks | Start/expire/background/reboot; deadline retained; done/cancel; no duplicate/ongoing expiry notice; five short pulses once when enabled. |
| U01 | Insets | All tabs, first/last scroll positions, gesture and three-button navigation, varying window sizes/font scale. No clipping or overlapping. |
| U02 | Dock/header | Exactly three tabs, enlarged touch targets, state restoration, glass live sampling, no jump or ghost. Elastic + Glare on finger touch. |
| U03 | Home | Order and cards match design; chart touch labels/data accurate; recap only meaningful, dismissal persistent. |
| U04 | Ranked | Compact hero, corner share, no old achievement clutter, legacy retained, FAQ/unlocks moved. Share preview and native sharesheet 9:16 privacy-safe. |
| U05 | Settings | Back restores tab/scroll; actual FAQ content; theme and existing controls persist; no unapproved audio settings. |
| U06 | Mascot | Onboarding, permission refusal/skip, caption placement, cooldown/quiet hours, offline safe fallback, no overlaps. |
| U07 | Widget | Complete missing launcher placement and meaningful real/fixture data validation; revoke permissions and recover gracefully. |
| G01 | Trigger | Genuine rank advancement notification, user chooses reveal; persist pending state across interruption, no duplicate rank grant. |
| G02 | Melt | Levitation, cohesive reflective metal, gravity, full exit, empty suspense, bottom-up reconstruction. Video comparison with approved V7/V8 design. |
| G03 | Hold | Fully formed destination geometry with SOURCE colour, 1.5 s rotating before any plating. |
| G04 | Plate | Edge-first permanent coating; correct material; 8.6 s nominal timeline; final typography and haptic/sound cues. |
| G05 | Collection | All eight unique silhouettes; test all seven adjacent rank transitions and source/destination materials, compare monochrome. |
| G06 | Inspect | All axes, pinch, twist, momentum, double tap/reset; bounded viewport, no overlap/clipping at supported zoom; reflections and ripples. |
| G07 | V8 | Rank-tinted lighting, optional gyro, magnetic rest, depth focus, return to actual Ranked card and reopen. |
| G08 | Fallback | Reduced motion, unsupported GPU/sensor, background/resume, orientation change; no loss of earned rank. |
| A01 | Assets | Authentic approved audio exports and hashes, rights notices, Banner verified or explicitly blocked, intentional silent events. |
| A02 | Audio | 20% default, offline, system silent/DND, no unexpected audio, existing voice controls preserved. |
| A03 | Haptics | Light click, five task-expiry pulses, aligned rank reveal, no indefinite/repeated pulses; system settings/hardware fallback. |
| P01 | Build | Existing/new tests, assemble, lint and documented limitations; exact APK/full SHA-256 and commit. |
| P02 | Performance | Measure frame durations/jank for navigation, scroll, glass, reveal and inspection using actual refresh rate; memory/GPU, no ANR/crash; compare baseline. |
| P03 | Lifecycle | No GPU/sensor loops offscreen/background, no lingering sound/haptics; battery and thermal behavior checked. |
| P04 | Physical | One creator-authorized phone session: visuals, gesture, audio comfort, pulse feel, sensor, FPS, notifications, widget and preserved data. |
| C01 | Acceptance | Creator explicitly approves exact tested APK or lists remaining defects. |

## Engineering defaults (not creator-verified thresholds)
Use native profiling tools and record actual device refresh rate/frame budgets (e.g. 60 Hz ≈16.7 ms/frame). Aim for refresh-rate-suitable smoothness, no visible jank, no regressions vs actual baseline. Do not invent percentile targets or hide weak-device results. Establish measured pass thresholds after baseline; report unsupported hardware and fallback behavior.

## Physical session
Ask once for consent with scope and exact APK. Verify upgrade/install strategy and backup safeguards; never clear app data, reset phone, inspect unrelated files/accounts, or override OS controls. Use non-sensitive fixture data for screenshots, avoid personal details. Obtain creator feedback on appearance, real feel of sound and haptics. Log final decision and unresolved items.
