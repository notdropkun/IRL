# Progress Tracker

Authority: `IRL_2_0_T3_Handoff/MASTER_PROMPT.md`, `DESIGN_LOCK.md`, `GRAVITY_FORGE.md`, `ASSETS.md`, `sound_manifest.json`, `ACCEPTANCE_TESTS.md`.

## Phase 0 — Recover and Establish Baseline
- [x] Read all handoff files (`START_HERE.md`, `MASTER_PROMPT.md`, `DESIGN_LOCK.md`, `GRAVITY_FORGE.md`, `ACCEPTANCE_TESTS.md`, `ASSETS.md`, `RECOVERY.md`, `CREATOR_ACCEPTANCE.md`, `sound_manifest.json`, `rank_geometry.json`, `SHA256SUMS.txt`, `references/*`).
- [x] Reconcile `docs/IRL_T3_RECOVERY_CHECKPOINT.md` and `docs/IRL_MASTER_CHECKPOINT_2026-12-13.md` with actual working tree.
- [x] Verify unit tests and debug APK build on current working tree.
- [x] Complete `lintDebug` baseline check and commit reversible Phase 0/inherited checkpoint.

## Phase 1 — Approved UI & Motion (`DESIGN_LOCK.md`)
- [x] Structural shell (inherited, needs emulator verification): 3-tab dock, `HeaderBar` floating glass, `Wordmark`, `QuickAddPill`, Home section order, Your Tasks removed from Home, Ranked compact layout + corner share, Settings Ranks/Unlocks/FAQ, per-recap X dismissal, 8 distinct emblem polygons.
- [ ] Align header control diameters/heights cleanly to 48dp (`Wordmark`, `QuickAddPill`, `Mascot`, `HeaderAction`).
- [ ] Elastic + touch-triggered Glare on `HeaderBar` and `FloatingTabs` (finger touch, not hover).
- [ ] Gradual Blur / edge boundary treatment under floating header/dock.
- [ ] `CountUp` stats and `SplitFlap` main screen time display.
- [ ] Staggered chart entry & touch-selectable daily stats in `WeekCard`.
- [ ] Magic Bento + Holo Card hero touch sheen on `RankCard`; Metallic Paint-inspired sheen on `RankEmblemArt`.
- [ ] Blur Text reveal on mascot captions; Animated List on Settings/FAQ; Animated Content on Daily recap.
- [ ] Click Spark on meaningful task completion; subtle Star Border on `RankedCelebrationBanner`.
- [ ] Bundle licensed Space Grotesk + Manrope fonts locally (with license notice) and apply in reveal typography.
- [ ] Remove redundant numeral overlay from `RankShareCard` / `RankEmblem` if conflicting with `core_hole` silhouette.

## Phase 2 — Gravity Forge (`GRAVITY_FORGE.md`)
- [x] Inherited baseline `RankForge.kt` + `RankArt` polygons + `RankForgeTest.kt`.
- [ ] True 3D extruded prism geometry (front/back/side faces, depth-sorted, 360° rear/side inspection) + AGSL liquid-metal/bevel shader on API 33+ with cohesive Canvas fallback.
- [ ] Full gravity melt exit below screen + brief empty suspense (`1.10–3.15s`), bottom-up liquid coalescing (`3.15–4.85s`), 1.50s source-colored rotating hold (`4.85–6.35s`), edge-first permanent coating transitioning front + bevel + sides + studio `shader_tint` (`6.35–7.75s`), light sweep (`7.75–8.60s`).
- [ ] V8 #2 localized touch ripples on finished object normals; V8 #3 lifecycle-bound gyro tilt; V8 #5 cinematic depth of field on droplets; V8 #7 shared-element-style return to Ranked card.
- [ ] Two-finger twist + pinch + drag + momentum + double-tap reset + protected clipped viewport + `BackHandler` + accessibility rotation controls.
- [ ] Timeline-synchronized rank haptics (enter, melt, form, 2 finishing pulses) cancellable on exit/skip.

## Phase 3 — Audio & Haptics (`ASSETS.md`, `sound_manifest.json`)
- [ ] Verify React Bits Sound Lab export availability/workflow for `Felt`, `Popover`, `Clasp`, `Unclasp`, `Breeze`, `Chime`, `Upgrade`, `Lantern`, and `Banner` (leave `Banner` pending if unavailable; never fabricate).
- [ ] Default SFX gain 20% (`0.20f`); distinct `toggle_on` / `toggle_off` / `awareness_notification` wiring; `sheet_close` and `text_input` intentionally silent; no extra SFX volume slider.
- [ ] Task expiry: 5 short non-looping pulses (`30ms on / 70ms off`) respecting channel/OS/DND/haptics settings.
- [ ] Routine light tactile clicks across interactive controls respecting `hapticsEnabled`.

## Phase 4 — Verification (`ACCEPTANCE_TESTS.md`)
- [ ] Re-verify U07 widget placement, content, and permission revocation with valid PNG captures.
- [ ] Full emulator UI + functional + performance (`gfxinfo`, memory, ANR, lifecycle) + upgrade verification on `IRL_API_34`.
- [ ] Update `ACCEPTANCE_TESTS.md` / `VERIFICATION.md` matrix honestly.

## Phase 5 — Delivery
- [ ] Fresh Creator APK + full SHA-256 + `CREATOR_ACCEPTANCE.md` + rollback path + explicit blockers for physical-device session, rights-blocked voice/memes, and any unacquired Sound Lab exports.
