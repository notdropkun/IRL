# IRL 2.0 — T3 recovery checkpoint

Live resume document. Read this before touching code. It records what was verified in this
session, the conflicts found between the authorising documents, and the exact stop point.

Last updated: 2026-12-15 (T3 Code session).

## 1. Baseline verified locally (not taken from the historical report)

| Item | Value |
|---|---|
| Working directory | Project root (`IRL/`) |
| Git directory | `.git` at the project root (was `.scratch\premium-recovery-git` at checkpoint time) |
| Branch | `master` |
| HEAD at session start | `b7709668bb6556c75e0e7b7dc82ed88da3d10b4d` |
| Checkpoint commit this session | `0859fca` — "Adopt master checkpoint and T3 handoff package as recovery baseline" |
| Tracked tree | clean after that commit; only untracked artifacts, brand assets, `graphql-out/`, `releases/` remain |
| Last source commit | `89c67e65b5d85e051425d58b76c4a0a91429323c` |
| APK | `artifacts/historical/apks/IRL-2.0-Mascot-Creator.apk`, SHA-256 `59B3432C306DBAEFF61467E75E63F7D023B1308353B2E671C280028836696F1C`, built 2026-12-13 06:28:34 |
| APK provenance | byte-identical to `app/build/outputs/apk/debug/app-debug.apk` at that time |
| Handoff package | `docs/handoff\`, all 12 SHA-256 sums verified |
| Emulator | `emulator-5556`, AVD `IRL_API_34`, Android 14 (SDK 34), 720×1560, app installed versionCode 9 at 06:55:25 |

`docs/IRL_MASTER_CHECKPOINT_2026-12-13.md` in the repo is byte-identical to the attachment the
creator supplied (SHA-256 `0BAC778566C8B128A9F4FA4A6B909DC5DDF235D04B77B025865CA14DB9686A64`).

## 2. Authority order used in this session

1. `docs/handoff\MASTER_PROMPT.md` — instruction for this continuation.
2. `docs/handoff\DESIGN_LOCK.md`, `GRAVITY_FORGE.md`, `rank_geometry.json`,
   `sound_manifest.json`, `ASSETS.md`, `ACCEPTANCE_TESTS.md` — creator-approved requirements.
3. `docs/IRL_MASTER_CHECKPOINT_2026-12-13.md` — product identity, design preferences, horizons.
4. Code, tests and `docs/PREMIUM_RECOVERY.md` — implementation status.

## 3. Conflicts found (recorded, not silently resolved)

### C1 — Dock tab count

- `docs/IRL_MASTER_CHECKPOINT_2026-12-13.md` §56: "The dock must work: Home / Tasks / Ranked /
  Settings for current 2.0 scope".
- `DESIGN_LOCK.md` items 5 and 13 and `ACCEPTANCE_TESTS.md` U02: "Dock exactly Home, Tasks,
  Ranked; Settings in section headers", "Exactly three tabs".

The handoff is the later, creator-approved baseline and MASTER_PROMPT makes it authoritative, so
the dock becomes three tabs and Settings moves into section headers. The checkpoint wording is
treated as superseded for layout only, not for behaviour (state restoration, back, insets).

### C2 — Voice decision location

`docs/IRL_2.0_SPEC.md` records no voice decision. The authoritative rule (natural expressive
young-adult male English, witty/dry/charismatic, no accent requirement, Mike Mills as quality
reference only) lives only in the master checkpoint and the original thread. No code change made.

### C3 — IRL Moments status

Master checkpoint §3 lists Moments as a 2.5 priority while `docs/IRL_SMART_FEATURES_GUIDE.md` and
`docs/PROGRESS.md` describe it as implemented and shipping. DESIGN_LOCK calls it "the only
currently approved smart feature", which supports keeping the existing implementation. No change.

### C4 — Sound assets

`sound_manifest.json` lists every creator-selected preset as `creator_selected_export_pending`
with `file: null`, and Banner as `preset_availability_unverified`. The app currently synthesises
its cues. Phase 3 cannot be completed without the real exports; the manifest is the specification
of record and no substitute sound is to be invented.

## 4. Defect found and fixed this session — widgets invisible in the picker

Reproduced on `IRL_API_34`: long-press home → Widgets → the IRL row reported **"1 widget"** and
only offered "Estimated time reclaimed".

Cause: `app/src/main/res/xml/widget_daily.xml` and `widget_task.xml` declared
`android:widgetCategory="0"`. `widgetCategory` is a flag attribute (`home_screen` / `keyguard`);
`0` registers the provider for neither surface, so Launcher3 drops it from the picker. Only
`widget_weekly.xml` used `home_screen`, which is exactly the one widget that appeared.

Fix: both files now use `android:widgetCategory="home_screen"`.

Evidence: `artifacts/verification/premium-recovery/widget-step*.png`,
`appwidget-dump.txt`.

## 5. State of the 17 design-lock items in the code at this checkpoint

Verified by reading the sources; this is a code audit, not a visual pass.

| # | Item | Current code |
|---|---|---|
| 1 | Top clipping, scroll/inset paths | `Screen()` puts the header in a `Column` above the list; content does not scroll behind it. Needs the floating-header restructure. |
| 2 | Shared floating glass header | Header is a row of independent glass controls, not a floating glass surface. Wordmark is plain text. |
| 3 | Enlarged dock | Dock is 3-line 19 dp icons in a 52 dp cell; "substantially" not met. |
| 4 | Live reflective glass | `rememberGlassRefraction` exists and is wired to the dock; header is not sampled. |
| 5 | Three dock tabs | Not met — four tabs including Settings. |
| 6 | Home order | Order is Today, screen time, 7 days, recap, Moments, tasks. Needs Today → 7 days → Moments → recap. |
| 7 | Remove Your Tasks card | Not met — card still on Home. |
| 8 | Labelled `+ Tasks` pill | Not met — icon-only circle. |
| 9 | Remove Past achievements | Not met — card still on Ranked. |
| 10 | Simple rank share | Exists (`RankShareCard.kt`, 1080×1920, preview then sharesheet) but includes redundant instruction copy. |
| 11 | Eight distinct emblems | Not met — `RankEmblem` draws one hexagon for every tier. |
| 12 | Compact Ranked | Not met — seven separate cards. |
| 13 | Circular wordmark | Not met — text label. |
| 14 | Recap only when meaningful, persistent dismissal | Meaningfulness partly handled; no per-recap dismissal. |
| 15 | Corner share control on hero | Not met — separate "Share your rank" card. |
| 16 | `+ Tasks` height/material | Not met. |
| 17 | Ranks/unlocks/FAQ in Settings | Not met — no FAQ, no ranks explanation, unlocks live on Ranked. |

Other required work with no implementation at all: Gravity Forge (Phase 2) — no source file,
symbol or shader exists; real Sound Lab exports (Phase 3) — blocked on assets.

## 6. Next actions

1. Finish the widget verification on the rebuilt APK: confirm all three widgets are offered,
   place each, capture content, revoke usage access and confirm graceful recovery.
2. Phase 1 header/dock restructure (items 1–5, 8, 13, 16), then Home (6, 7, 14), Ranked
   (9, 10, 12, 15), emblems (11), Settings (17).
3. Phase 2 Gravity Forge.
4. Phase 3 only when exports exist.
5. Phase 4 verification matrix; Phase 5 delivery.

## 7. Open gates (unchanged)

- Launcher widget live-content verification (in progress this session).
- Physical-device frame pacing, audio comfort, haptic feel — needs creator consent and the exact
  APK.
- Licensed mascot voice recordings; meme/sound rights.
- Creator acceptance of the recovered build.
