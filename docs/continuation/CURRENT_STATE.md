# Current State

Last updated: 2026-12-16 (post-organization context sync — filesystem, docs, build config verified)

## Completed Phases (IRL 2.0 Polish Pass over `be561a7`)
- **Phase 1 — Optical Liquid Glass, Lunar Silver & Shape-Exact Clipping (`GlassLens.kt`, `IrlMotion.kt`, `IrlDesign.kt`, `values*/styles.xml`, `values/colors.xml`, `irl_launcher_*.xml`)**:
  - Upgraded `DOCK_GLASS_SHADER` (`RuntimeShader` AGSL) with rounded-box/pill/circle SDF (`cornerRadius`), interior magnification (`magnify`), Snell edge refraction (`bend`), chromatic dispersion, Fresnel highlights, and touch illumination inside `LiquidGlassContainer` and `BoxScope.LiquidGlassBacking` so parent `RenderEffect` never blurs foreground text/icons.
  - Replaced mint-green accent (`#B9E9C9`) with **Lunar Silver (`#D2DCE6`)** + Obsidian Ink (`#0E1318`) / Paper (`#F1F4F8`) across theme tokens, surfaces, and launcher icon resources, keeping semantic colors, optional unlocked cosmetics, Gravity Forge ranks, mascot artwork, and the 6 onboarding interest tints distinct.
  - Clipped `touchGlareAndElastic` and `holoBentoSurface` strictly to their component `Shape` (`graphicsLayer { this.shape = shape; clip = true }`) and removed rectangular `LocalIndication.current` from `IrlButton` / `IrlIconButton`.
- **Phase 2 — Edge-to-Edge Status Bar, Floating Header, Draggable Dock Lens & Home Data (`MainActivity.kt`, `IrlChrome.kt`, `IrlApp.kt`, `HomeScreen.kt`)**:
  - Configured transparent system bars via `enableEdgeToEdge(SystemBarStyle.auto(TRANSPARENT, TRANSPARENT))`, removed redundant `WindowInsets.safeDrawing` / inner duplicate backdrop so radial glow flows continuously behind the Android status bar, and wired `"new_task"` widget launch intent handling.
  - Refactored `HeaderBar` into individual floating Lunar Silver liquid glass chips (`irl.`, `+ Tasks`, Rio avatar, Settings).
  - Implemented continuous press-and-drag **Lunar Glass V2** lens tracking in `FloatingTabs` (`PointerEventPass.Initial` on the parent `Box` wrapping the tab row, velocity projection, dynamic stretched scaling & tilt, settling cleanly onto the target destination on release in both animated and reduced-motion modes).
  - Updated `WeekCard` (`HomeScreen.kt`) to visually distinguish unavailable history (`3.dp` hairline dash), measured `0m` (`5.dp` hollow pill), and proportional usage bars scaled against `max(maxUsage, goalMillis)`.
- **Phase 3 — Metallic Paint Emblems, Ranked Centerpiece & Minimal Share (`RankEmblems.kt`, `RankForge.kt`, `RewardsScreen.kt`, `RankShareCard.kt`)**:
  - Upgraded multi-stop high-contrast metallic surface gradients across all 8 approved emblem silhouettes and preserved the `8.60s` Gravity Forge V8 choreography + manual 3D inspection controls.
  - Centered the current rank emblem (`104.dp`) on `RewardsScreen`, removed verbose inline explanatory copy inside the hero card (keeping detailed FAQ in `Settings`), and fixed Material3 `LinearProgressIndicator` trailing stop-dot artifact (`gapSize = 0.dp`, `drawStopIndicator = {}`) at `0` qualification points.
  - Simplified `RankShareCard` to `1080×1080` **Square (1:1)** default and `1080×1920` **Story (9:16)** without stat checkboxes or personal usage history.
- **Phase 4 — Rio Identity, Anchored Speech Bubbles, 4 Movements & Tinted Interests (`RetroRobot.kt`, `MascotCompanion.kt`, `IrlTutorial.kt`, `IrlApp.kt`)**:
  - Renamed mascot to **Rio** across user-facing labels/strings while keeping the original `RetroRobot` Canvas art and offline `dialogue.json` library.
  - Built `AnchoredSpeechBubble` with pointed SVG-free Path tail (`TopEnd` on Home toolbar, `Right` on Tasks/Ranked, `TopCenter` on onboarding), removing duplicate mascot portraits inside dialogue cards and preserving full `taskReaction(...)` / `replacesTimerCaption` / timer cooldown logic.
  - Added stationary `StartupRevealOverlay` (`irl.` + single Lunar Silver sweep + `"More life. Less scrolling."`), focus-reactive eye gaze toward `Name or nickname`, optional `"Make time for life."` step with 6 individually tinted transparent liquid glass tiles (`Music`, `Hobbies`, `Family & friends`, `Learning`, `Outdoors`, `Anything else`) saved locally, and Rio's 4 randomized non-repeating movements (`SkySweep`, `OrbitalLoop`, `Peekaboo`, `HappyBounce`).
- **Phase 5 — Interactive Tasks & Screen Time Widgets, Simplified `Settings → Testing` (`IrlWidgetContent.kt`, `IrlWidgets.kt`, `res/xml/widget_*.xml`, `SettingsScreen.kt`, `CreatorTools.kt`)**:
  - Replaced `Active task` widget with interactive **Tasks** list (`+` new task launch + per-task completion checkboxes backed by Room `IrlDatabase.widgetTasks()`), redesigned **Screen time today** widget with Lunar Silver transparent glass card & Canvas Bitmap progress ring, and hid `Estimated time reclaimed` (`widget_weekly.xml` `widgetCategory="0"`) from widget pickers while preserving legacy placed instances and in-app statistics.
  - Replaced legacy `Creator Tools` with isolated `Settings → Testing` (`Glass`, `Gravity Forge & Rank Emblems`, `Rio — Movements & Expressions`, `Onboarding & Interests Glass`, `Sounds & Haptics`, `Notifications & Widgets`).
- **Phase 6 — Verification & Delivery**:
  - Executed `83/83` JVM unit tests, `45/45` Android instrumentation tests on `IRL_API_34` (including `RankForgeTest.forgeShadersCompileOnApi33Plus`), `:app:lintDebug` (`0` errors with documented FIR UAST flag), `:app:compileReleaseKotlin`, R8-minified Creator APK (`-PirlOptimizedCreator=true`), in-place upgrade preservation check (`KeepData` + onboarding skipped), cold-start transition past `StartupRevealOverlay` verified on physical `TECNO_LH8n` (`10.0.0.3:41615`), and emulator screenshot/video verification (`artifacts/verification/irl-2.0-polish/`).
  - Packaged `releases/IRL-2.0-Creator.apk` (`5,984,514` bytes, SHA-256 `AAEA0609A69CAF9220FA19A4F99AAD633824B2BF909ED4003D7C3BE1EBFBBA31`), including premultiplied `bgColor` AGSL compositing for non-whiteish optical Liquid Glass, full-screen `Dialog` hosting for `RankForge` inside `Settings → Testing`, and completed Gravity Forge V8 corrections (`METALLIC_PAINT_FACE_SHADER` + `METALLIC_LIQUID_FORGE_SHADER` with constant-indexed `sdQuad4` AGSL SDFs verified to compile on API 33+, seamless `1.10s` levitation-to-melt and `4.85s` reconstruction-to-hold transitions, C¹-smooth `smoothstep` molten gravity drain offscreen, bottom-up liquid reconstruction in source material with cinematic edge softness, camera-facing cap uniform alignment, zero-pop edge-first plating, parallel touch-interruptible 4-axis magnetic rest, and BlurText destination reveal verified across `forge-bronze-silver.mp4`, `forge-silver-gold.mp4`, `forge-01`..`07`, and all 7 transitions).

## Phase 7 — Dual-Edition Product Flavors & GitHub Release Preparation (`consumer` & `creator`)
- **Gradle Product Flavors (`app/build.gradle.kts`, `AndroidManifest.xml`, `SettingsScreen.kt`)**:
  - Added `edition` flavor dimension with `consumer` (`com.irl.app`, `CREATOR_EDITION=false`, `app_name="IRL"`) and `creator` (`com.irl.app.creator`, `CREATOR_EDITION=true`, `app_name="IRL Creator"`, debug-key signed) so both editions coexist on the same device from a single shared codebase.
  - Moved all creator/testing implementations (`app/src/creator/`) and creator-only tests (`app/src/testCreator/`, `app/src/androidTestCreator/`) out of shared `debug`/`testDebug` source sets so `consumer` builds completely exclude `CreatorTools`, `CreatorSimulation`, `CosmeticOverrides`, `CreatorMemePack`, `CreatorPreviews`, and `irl_creator_testing`.
  - Verified `0` creator-class entries in `app/build/outputs/mapping/consumerRelease/mapping.txt`, `isDebuggable=false` (`application-debuggable` absent), `79/79` Consumer unit tests, `83/83` Creator unit tests, `0` Lint errors on both flavors, and side-by-side install + Consumer `Settings` / Gravity Forge inspection on `IRL_API_34`.
  - Delivered `releases/IRL-2.0.apk` (`5,950,867` bytes, `SHA-256: 0047F642EB6811B7F08F292867C6EE3FBD14A1331C3421D2CBCCC7CFD6CC90F0`) and `releases/IRL-2.0-Creator.apk` (`5,983,727` bytes, `SHA-256: 1E827C8FE37BB1361010CEFB6D52D31A85592B19BD06848494DD763EBD73BCED`), plus GitHub release documentation at `releases/v2.0/IRL-2.0-RELEASE-NOTES.md`.

## Remaining Open Gates (External to Agent)
- Physical phone verification session (`P04`: explicit creator consent required before connecting/installing on personal device `10.0.0.3:42895` / physical phone).
- Licensed mascot voice recordings & replacement meme rights (pending creator supply).
- Creator explicit acceptance sign-off (`C01`: remains **Pending**).

## Post-Organization Context Sync (`2026-12-16`)
The project directory was reorganized outside this session. Current layout: standard `.git` at the root, documentation in `docs/` (handoff package in `docs/handoff/`), scripts in `tools/{backup,verification,gradle}`, brand/font/audio sources in `assets/`, and deliverables in `artifacts/{releases,verification,historical}`. No application source, resource, Gradle configuration or delivered APK changed during the reorganization.

Verified after the move:
- Git: `.git` at the root, branch `master`, `HEAD` `130067c`, no remotes; plain `git status` / `git log` work.
- Handoff package: `docs/handoff/` matches all 12 entries in `SHA256SUMS.txt` (unmodified, checksum-clean).
- Delivered APKs unchanged: `releases/IRL-2.0.apk` (`5,950,867` bytes, `0047F642…`) and `releases/IRL-2.0-Creator.apk` (`5,983,727` bytes, `1E827C8F…`); public `releases/v1/IRL-v1.apk` present.
- Tests: `:app:testConsumerDebugUnitTest` **79/79** and `:app:testCreatorDebugUnitTest` **83/83**, zero failures/errors/skips (fresh runs, `--rerun`).
- Packaging: `:app:assembleConsumerDebug :app:assembleCreatorDebug` pass; outputs now `app/build/outputs/apk/{consumer,creator}/debug/`.
- Release/R8: `:app:assembleConsumerRelease` **BUILD SUCCESSFUL**; `app/build/outputs/mapping/consumerRelease/mapping.txt` contains `0` matches for `CreatorTools`, `CreatorSimulation`, `CosmeticOverrides`, `CreatorMemePack`, `CreatorPreviews`, `CreatorAwarenessDiagnostics`.
- Toolchain: Android SDK Platform 37 / Build Tools 36.0.0 via `local.properties`, AVD `IRL_API_34` present, debug keystore present; release keystore still absent from this machine (expected).
- Mascot pipeline intact: `tools/mascot/dialogue.json` is still the build input packaged into assets.

Corrections made during the sync:
- `tools/backup/backup-irl.ps1` resolved the project root as its own folder after the move; it now resolves two levels up, so archives cover the project again.
- Build/lint commands and flavor/package descriptions updated in `AGENTS.md`, `README.md` and `docs/BACKUP_AND_RESTORE.md`.
- Credits reference `docs/irl_reaction_photo_credits.txt` corrected to the real file `app/src/main/assets/irl_reaction_photo_credits.txt` (release notes and `docs/THIRD_PARTY_NOTICES.md`).
- `docs/continuation/BLOCKERS.md` now cites the delivered Creator APK hash (`1E827C8F…`) instead of the superseded R8 verification build (`AAEA0609…`).
- `docs/SKILLS.md` records the `watch` skill (14 project skills); `AGENTS.md` no longer points at skills that are not installed.
- `app/src/main/java/com/irl/app/ui/RankEmblems.kt` comment now cites `docs/handoff/rank_geometry.json`.

Known, intentional leftovers: historical records keep their original paths (`docs/handoff/RECOVERY.md`, older `artifacts/verification/**` logs, `docs/TEST_REPORT.md` evidence links). `.gitignore` keeps `/.scratch/` because the `play-policy-insights` skill still uses that workspace directory.
