# IRL recovery — resume checklist

**Reconstructed:** 13 December 2026, from the imported Codex thread
(`import:codex:01a24793-d198-7312-82f6-05f3b59bbc64`) plus repository inspection.
**Purpose:** let the next session resume the interrupted Goal Mode run without
restarting it, reverting work, or re-litigating approved decisions.

This is a status record, not a new implementation request.

---

## 1. Snapshot of authoritative state

| Item | Value |
| --- | --- |
| Outer checkout | Project root (standard `.git` at root since 2026-12-16; the repo was bare at `.scratch/premium-recovery-git` before that) |
| Git directory | `.git` |
| HEAD | `b7709668bb6556c75e0e7b7dc82ed88da3d10b4d` — *Compare Creator frame pacing at two emulator CPU counts* |
| Tracked working-tree changes | none (`git status --short --untracked-files=no` is empty) |
| Untracked (non-ignored) | `.~lock.README.md#`, `IRL_Brand_Assets.zip`, `artifacts/`, `backup-irl.ps1`, `error.log`, `graphify-out/`, `releases/` (checkpoint-time inventory; see layout note) |
| Last source commit | `89c67e65b5d85e051425d58b76c4a0a91429323c` — *Give the Home mascot caption its own animated space* |
| Commits after last source change | `7e7e408`, `d531a1b`, `50c1d76`, `b770966` (verification + docs only; `git diff 89c67e6..HEAD -- app` is empty) |
| Last successful build | `:app:assembleDebug -PirlOptimizedCreator=true`, 13 Dec 06:28 |
| Delivered APK | `artifacts/historical/apks/IRL-2.0-Mascot-Creator.apk`, 4.54 MB, SHA-256 `59B3432C306DBAEFF61467E75E63F7D023B1308353B2E671C280028836696F1C` |
| Byte-identical build output | `app/build/outputs/apk/debug/app-debug.apk` (same SHA-256) |
| APK vs source | **APK post-dates the newest source edit (06:28 vs 06:18) and matches the documented hash for `89c67e6`.** No stale-APK risk. |
| Signature | local Android debug key (installs/upgrades over the rejected Creator build) |
| Package / version | `com.irl.app`, versionName `1`, versionCode `9`, minSdk 29, compile/target SDK 37 |
| Recoverable checkpoint | `artifacts/historical/git-bundles/IRL-premium-checkpoints.bundle` (06:54) plus `artifacts/historical/git-bundles/*.bundle` |

> **Layout note (2026-12-16):** the repository was standardized from the bare `.scratch/premium-recovery-git` to a normal `.git` at the project root, and project files were reorganized into `docs/`, `tools/`, `assets/` and `artifacts/{releases,verification,historical}`. Rows above record the state at checkpoint time; paths reflect the current locations.

---

## 2. Original Goal Mode prompt

Recovered verbatim from the referenced pasted-text attachment:

`%USERPROFILE%\.codex\attachments\5f4888d6-b46e-4ade-a55a-9c66c7d394bb\pasted-text-1.txt` (original build PC attachment; not in repo)

Title: **IRL — Premium Quality Recovery and Smart Foundation**.
Premise: *the delivered IRL 2.0 Creator APK has been rejected*; this is a
quality-first recovery, judged by installed behaviour, not documents.

Its 13 sections, in its own terms:

1. Development authority and resource budget (checkpoint first; ~40 allowance
   points; no external spend).
2. Preserve the functional foundation (tracking, midnight rollover, exclusions,
   notification restoration, deadlines, dismissal after expiry, no `+5 minutes`,
   user data, Muted/Social Apps, ranks, dialogue/audio infrastructure).
3. Premium design system (Midnight Glass default, Soft Glass free, real backdrop
   sampling/refraction, no gradient fakes, no React/WebView).
4. Floating navigation dock (Home/Tasks/Ranked/Settings, insets, moving lens,
   elastic press, directional transitions, rapid-switch safety, back/gesture).
5. Motion and micro-interactions (restore + improve; connected to real state;
   respect reduced motion).
6. Retro Robot placement and behaviour (glide in from name entry, guide real
   tabs, explain permissions first, then settle as compact icon beside Settings;
   blink/idle/expressions; expand-react-return; no attention-seeking).
7. Premium sound effects (audible playback, licensed pack, independent voice/
   SFX/haptic controls, preview, silent-mode respect).
8. Complete every existing screen (Home, Tasks, Ranked, Settings, onboarding,
   dialogs/sheets, notification surfaces, achievement sharing, widget).
9. Smart awareness foundation — **only** if the premium foundation passes and
   allowance remains (Adaptive Awareness, Self-Improving Reminders), else defer.
10. Flexible Android testing strategy (diagnose Android 15 lag/black captures;
    fall back to a lightweight Android 14 AVD; physical phone only with approval).
11. Mandatory quality gates (navigation, rapid switching, visible animation,
    glass response, mascot placement/idle, audible UI sound, mute/reduced motion,
    tracking/notification regressions, deadlines, data survival, no release-
    blocking crashes/ANRs).
12. Human-readable `docs/IRL_SMART_FEATURES_GUIDE.md` + manual acceptance list.
13. Deliverables: installable Creator APK, smart-features guide, updated specs,
    test evidence, screenshots/recordings, audio evidence, change list,
    limitations list, recoverable checkpoint, model/skill summary — and the APK
    must match the final tested revision.

Final instruction: *do not declare success from code volume or test counts.*

---

## 3. Where the run stopped

The last recorded turn (thread item 191) announced: *"verify another surface on
the signed build: the time-reclaimed widget in the actual Android launcher."*

Evidence of the partial step:

- `artifacts/verification/premium-recovery/api34-widget-emulator.log` (06:55,
  the newest file in `artifacts/`) ends at `Boot completed in 32578 ms`.
- `api34-widget-emulator-error.log` is empty (0 bytes).
- No widget screenshot, install log, or launcher check exists after 06:54.

So the stop point is: **AVD booted for the launcher-widget check; no capture,
install, or placement was performed.** The goal was never marked complete and
the session was cut by the weekly allowance, not by a decision to finish.

---

## 4. Requirement status matrix

| # | Requirement | State | Evidence |
| --- | --- | --- | --- |
| — | Recoverable checkpoint before changes | **Completed** | commit `01f78abe…` (rejected source), bundles in `artifacts/` |
| 2 | Tracking/exclusion/midnight fixes | **Completed** | 67→80 JVM tests; `PREMIUM_RECOVERY.md`; controlled-clock test |
| 2 | Notification restore, deadline, dismissal, no `+5 min` | **Completed** | in-place upgrade check, exact `when` `1797124609215` |
| 2 | User data/preferences preserved across update | **Completed** | upgrade retained Light theme + Reduce motion |
| 3 | Glass design system with real refraction + fallback | **Completed** | AGSL runtime shader, 5-sample lens, luma measurements |
| 4 | Dock: insets, lens, transitions, rapid switching, back | **Completed** | gesture/3-button checks; y=1474 vs inset 1512 |
| 5 | Motion/dialogs/task/rank reveals, reduced motion | **Completed** | dialog 200/140 ms; recorded reduced-motion path |
| 6 | Mascot placement beside Settings + caption space | **Completed** | caption y=280, Today y=336; 1.5× font y=346/386 |
| 6 | Mascot onboarding glide, permissions-first, skip/replay | **Completed** | guided-onboarding recording; skip caption fix |
| 6 | Blink/idle/expressions/tap reaction | **Completed** | idle-eyes capture; reaction overlay |
| 7 | Audible UI sounds, 7 cues, independent controls | **Completed** | preview recording; −33.2 → −76.3 dBFS muted |
| 7 | Ringer/DND/silent respect | **Completed** | vibrate + 2 DND modes silent, restored on normal |
| 8 | Every screen at the same standard | **Mostly completed** | all tabs, dialogs, share, onboarding; widget content unverified |
| 8 | Time-reclaimed widget in launcher | **Unverified / in progress** | only the 02:09 access-message state exists |
| 9 | Adaptive Awareness + Self-Improving Reminders | **Deferred (by gate)** | guide marks Planned; recovery not yet accepted |
| 10 | Emulator diagnosis + API 34 fallback | **Completed** | WHPX + Iris Xe; 2 vs 4 vCPU compared |
| 11 | No release-blocking defects in tested scenarios | **Unverified** | emulator drops frames; physical pacing unknown |
| 11 | Smooth motion on a responsive device | **Unverified** | p95 34–40 ms emulator only |
| 12 | `IRL_SMART_FEATURES_GUIDE.md` + acceptance list | **Completed** | file exists with status table and checklist |
| 13 | APK matches final tested source | **Completed** | hash `59B3432C…` = `89c67e6` |
| 13 | Screenshots/recordings/audio evidence | **Completed** | `artifacts/verification/premium-recovery/` |
| 13 | Model/skill summary | **Completed** | Luna High / Sol High / Sol Medium recorded |
| — | Creator acceptance of the recovery | **Untouched** | no acceptance since the rejection |
| — | Approved mascot voice recordings + rights | **Blocked (user assets)** | 100-line manifest ready, no WAVs |
| — | Replacement meme assets + rights | **Blocked (user assets)** | 16 slots, credits file present |
| — | Physical-device audio comfort check | **Blocked (needs approval)** | emulator-only evidence |
| — | Lint clean without workaround | **Partial** | zero errors with `-Dlint.use.fir.uast=false` and a disabled detector |

---

## 5. Decisions that must not be reopened

- Voice: natural expressive young-adult male English, witty/dry/charismatic;
  **no accent requirement** (supersedes the earlier Indian-English preference).
  Mike Mills is a quality reference only, not licensed. Kokoro/Fable blending
  and all further auditions were rejected — **do not resume voice experiments**.
- Themes: Midnight Glass default, Soft Glass free.
- Mascot: compact circular icon beside Settings; caption gets its own space
  above Today; subtitle-only until approved audio exists.
- Dock destinations: Home / Tasks / Ranked / Settings (Habits & Routines is a
  future migration, not part of this build).
- Smart features stay deferred until recovery is accepted.

---

## 6. Next safe actions (in order)

1. **Finish the in-flight widget check.** The AVD was already booted at 06:55.
   Install `artifacts/historical/apks/IRL-2.0-Mascot-Creator.apk`, place the widget, grant usage
   access, and capture the populated state plus the insufficient-data state.
   Record it in `PREMIUM_RECOVERY.md` and commit.
2. **Re-run the baseline gate** on the current HEAD
   (`.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:lintDebug`)
   and confirm the counts still match 80 JVM / 32 Android.
3. **Close the acceptance gate** that is genuinely closeable offline: assemble a
   single evidence pack (screenshots, recordings, audio, hash) for creator
   review, and list the four blocked items explicitly.
4. **Only then** ask for the creator's phone session and the licensed voice/SFX
   assets. Do not substitute fabricated assets or unaudited recordings.

---

## 7. Guardrails for the resume

- Do not rebuild the dock, mascot placement, glass, motion or notification
  behaviour that is already verified.
- Do not mark the goal complete while physical pacing, audio comfort, widget
  content, voice, or creator acceptance remain open.
- Do not re-run voice auditions or incur paid services.
- `.git` at the project root is the Git directory. Plain `git status`, `git log` and `git diff` work from the root. (Before 2026-12-16 the repository was bare at `.scratch/premium-recovery-git` and every command needed `--git-dir`.)
