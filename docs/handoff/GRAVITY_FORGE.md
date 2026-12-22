# Gravity Forge — V7 baseline + V8 locked additions
Creator approved V7 timing and all seven V8 enhancements, then approved the distinct eight-emblem collection. The final preview was a procedural shader concept, not verified native fluid physics. Recreate its visual intent faithfully, do not claim physical realism without evidence.

## State sequence (seconds)
0–1.10: user has explicitly opened pending rank advancement; darken and isolate, gently levitate old emblem.
1.10–3.15: old emblem softens into cohesive reflective molten metal, stretches and falls under gravity completely below visible screen. Brief empty suspense at end. No simple shrink, disappear, unrelated falling beads or explosion.
3.15–4.85: metal returns upward from below as flowing droplets/streams, merges into destination geometry. Preserve source material; Silver to Gold example is silver throughout reconstruction. For other pairs keep source metallic finish until plating.
4.85–6.35: hold fully reconstructed new geometry for 1.50 s WITHOUT new colour. Controlled automatic 3D rotation, continuous reflections. This is essential.
6.35–7.75: luminous edge-first material coating moves inward, permanently leaving destination finish behind; rotation continues smoothly.
7.75–8.60: final metallic light sweep, focus/shine rank title, settle orientation, Upgrade sound and synchronized haptics.
After 8.60: transition into manual inspection using same model/material/pose, no hard cut/reset. Continue sends emblem into actual Ranked hero, with app background restored. Reopen from earned emblem.

## Seven approved additions
1. Dynamic studio lighting follows destination rank finish during coating, not premature gold before plating.
2. Localized touch ripples affect reflective normals on finished solid object; no permanent deformation.
3. Gyroscope tilt reflections, subtle and independent of manual rotation; no requirement for sensor access. Lifecycle-bound and respect reduced motion.
4. Magnetic resting position: prototype initial 4 s idle delay then gentle return to display orientation and hover. Treat timing as tunable engineering default; manual touch immediately interrupts.
5. Cinematic depth of field: softer near/far droplets and sharp forming geometry. Earlier preview approximated depth blur; improve if feasible.
6. Rank-specific material characteristics and distinct geometry; same collection language, not just recolouring Gold.
7. Shared-element-style return to Ranked; shrink/translate smoothly into real hero, reopen inspection naturally.

## Inspection and layout
Protected viewport; entire model including zoom/rotation must not overlap rank typography or controls. Single-finger drag, two-finger pinch/twist, momentum, double-tap/reset. Fixed model position; no dragging across text. Keyboard/accessibility alternatives as appropriate. Space Grotesk display, Manrope supporting text, focus then one metallic title sweep. No mandatory viewing; allow skip/dismiss and persist pending/seen reveal. Never replay grant or modify points. All earned rank inspection uses same renderer; locked ranks are not earned collectibles. Real geometry and thickness, inspect rear and side. Liquid finish remains animated on all ranks.

## Technical reference / performance
Use rank_geometry.json polygon arrays (positive Y up, mirrored sides) as exact design-space starting geometry. Bevel/extrude with actual thickness and visible edges; approximate prior shader signed-distance polygon union/subtracted hole, smooth-min liquid field, reflective normals, environment-like studio lighting and Fresnel. V7 shader used 28 moving blobs, gravity acceleration and smooth union, raymarched beveled extrusions; these are references, not hard production constraints. Prefer real cohesive fluid surface and rendering continuity. Validate all 7 adjacent transitions with source and destination materials and shapes. Maintain same renderer across handoff where feasible. Measure real frame pacing and thermals; adapt resolution/quality, stop animation/sensor callbacks when offscreen/backgrounded. Lightweight idle Ranked hero. Reduced-motion static/simplified reveal, low-GPU fallback preserving identity, rank grants and inspection access as feasible. No unapproved visual downgrade.

## Sound / haptics
Upgrade at final material reveal; synchronize via common timeline. Light confirmation on entering, soft melt cue, firm brief formation cue, two crisp finishing pulses (exact device-dependent envelope is a proposed tuning parameter). Respect system settings, cancel on leaving/skipping. No mandatory rank-up animation to earn the rank.
