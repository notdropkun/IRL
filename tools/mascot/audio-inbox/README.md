# Externally produced mascot recordings

Use the exact WAV filenames in [the manifest](../dialogue.json). Keep original recordings in this inbox and signed agreements or evidence of rights in a private location outside the app. Use clean, dry dialogue and one take per file. WAV input must be PCM. Production processing outputs mono, losslessly compressed FLAC at 24 kHz.

From the project root, start the review page with `python -m http.server 8765 --bind 127.0.0.1 --directory tools/mascot` and open `http://127.0.0.1:8765/`. The page reads selected WAVs locally for playback. In a browser supporting directory selection, use **Import into inbox** and select this directory. File Explorer also works. Stop the server when finished.

Run `python tools/mascot/process_recordings.py --validate-only` to list missing, duplicate or incorrectly named recordings. The browser only checks the selected files. The command validates the whole inbox, including duplicates whose WAV metadata differs.

For the complete production batch, run `python tools/mascot/process_recordings.py --rhubarb <path-to-rhubarb.exe>` with FFmpeg on PATH. This normalizes each line, compresses it with FLAC and runs the local English recognizer with the subtitle as a transcript hint. Review the resulting mouth timing and expression and gesture cues in `tools/mascot/processed`. Use a fresh output directory for another pass.

For a public build, verify who owns the performance and recording and confirm explicit commercial, worldwide, offline app redistribution rights, including any applicable performer consent or provider restrictions. Keep evidence privately. After verifying it, prepare a private JSON file keyed by exact source filename. Each value must contain `sha256` of the approved WAV, `commercial_offline_distribution` set to true, and an `evidence` reference to the reviewed document. Then run the processor with `--stage <private-rights.json>` and a fresh `--output` directory. This validates the exact source hashes and stages playable pairs under `app/src/main/assets/mascot`. A rights JSON entry records human review and cannot establish rights by itself.

The Android player reads these assets locally and selects cues from the current audio position. Wire the manifest's trigger IDs into the approved mascot UI as each feature lands. Existing screens and the current tutorial can continue using caption fallback.
