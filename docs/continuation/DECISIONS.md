# Engineering Decisions

1. **Git checkpoint location:** Repository uses `.scratch\premium-recovery-git` with work-tree `C:\Users\Teseract\OneDrive\Documents\IRL` (no root `.git`). All commits use `--git-dir` and `--work-tree`.
2. **PowerShell screenshot rule:** Never use `adb exec-out screencap -p > file.png` in Windows PowerShell 5.1 because `>` re-encodes binary stdout as UTF-16LE and corrupts PNGs. Always capture on-device (`adb shell screencap -p /sdcard/...`) and `adb pull`.
3. **Authority order:** `IRL_2_0_T3_Handoff/MASTER_PROMPT.md` and `DESIGN_LOCK.md` / `GRAVITY_FORGE.md` / `ASSETS.md` / `sound_manifest.json` supersede conflicting earlier documents (e.g., 3-tab dock with Settings in headers supersedes 4-tab dock in `IRL_MASTER_CHECKPOINT_2026-12-13.md` §56).
4. **Lint invocation:** AGP 9.5.3 / Lint FIR UAST crashes on this project's Compose/Kotlin 2.3.20 setup without `-Dlint.use.fir.uast=false` (quoted in PowerShell as `"-Dlint.use.fir.uast=false"`). This limitation is explicitly documented rather than hidden.
5. **No unapproved features or asset fabrication:** Unlicensed voice, replacement memes, and unavailable Sound Lab presets (e.g. `Banner` if absent) remain explicitly pending/blocked rather than silently substituted.
