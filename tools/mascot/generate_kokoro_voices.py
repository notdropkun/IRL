"""Batch-render IRL mascot voices using Kokoro-82M (Apache-2.0) + lip-sync cues."""

import argparse
import json
from pathlib import Path
import subprocess
import tempfile
import wave

from kokoro_onnx import Kokoro
import numpy as np
import onnxruntime as ort

ROOT = Path(__file__).resolve().parent
ASSETS_DIR = ROOT.parents[1] / "app" / "src" / "main" / "assets" / "mascot"
SPEED = 0.93
VOICE_BLEND = {"bm_fable": 0.7, "bm_george": 0.3}


def build_cues(samples: np.ndarray, sample_rate: int, expression: str, gesture: str) -> list[dict]:
    """Generate MascotPlayback-compatible mouth/expression/gesture cues from PCM amplitude."""
    duration_ms = max(250, int(len(samples) * 1000 / sample_rate))
    end_ms = max(2, duration_ms - 40)
    window_ms = 90
    window_samples = max(1, int(sample_rate * window_ms / 1000))
    cues: list[dict] = [{"ms": 0, "mouth": "closed", "eyes": expression, "gesture": "none"}]

    peak = float(np.max(np.abs(samples))) if len(samples) else 1.0
    peak = max(peak, 1e-4)
    gesture_end = min(700, end_ms - 1) if gesture != "none" else 0
    last_mouth = "closed"

    for start in range(window_samples, max(window_samples + 1, len(samples) - window_samples), window_samples):
        ms = min(end_ms - 1, int(start * 1000 / sample_rate))
        if ms <= cues[-1]["ms"]:
            continue
        rms = float(np.sqrt(np.mean(np.square(samples[start : start + window_samples]))))
        norm = rms / peak
        mouth = when_mouth(norm, ms)
        active_gesture = gesture if (gesture_end > 0 and ms <= gesture_end) else "none"
        if mouth != last_mouth or (cues[-1]["gesture"] != active_gesture):
            cues.append({"ms": ms, "mouth": mouth, "eyes": expression, "gesture": active_gesture})
            last_mouth = mouth

    if cues[-1]["ms"] < end_ms:
        cues.append({"ms": end_ms, "mouth": "closed", "eyes": "neutral", "gesture": "none"})
    else:
        cues[-1] = {"ms": cues[-1]["ms"], "mouth": "closed", "eyes": "neutral", "gesture": "none"}
    return cues


def when_mouth(norm_rms: float, ms: int) -> str:
    if norm_rms < 0.08:
        return "closed"
    if norm_rms > 0.42:
        return "wide"
    if norm_rms > 0.24:
        return "open" if (ms // 90) % 2 == 0 else "round"
    return "teeth"


def encode_flac(pcm_samples: np.ndarray, sample_rate: int, flac_path: Path) -> None:
    arr = np.asarray(pcm_samples, dtype=np.float32)
    rms = float(np.sqrt(np.mean(np.square(arr)))) if len(arr) else 0.0
    if rms > 1e-4:
        gain = min(0.11 / rms, 0.85 / max(float(np.max(np.abs(arr))), 1e-4))
        arr = arr * gain
    pcm = (np.clip(arr, -1.0, 1.0) * 32767).astype("<i2")
    with tempfile.TemporaryDirectory() as tmp:
        raw_wav = Path(tmp) / "raw.wav"
        with wave.open(str(raw_wav), "wb") as wav_file:
            wav_file.setnchannels(1)
            wav_file.setsampwidth(2)
            wav_file.setframerate(sample_rate)
            wav_file.writeframes(pcm.tobytes())
        subprocess.run(
            [
                "ffmpeg",
                "-nostdin",
                "-loglevel",
                "error",
                "-y",
                "-i",
                str(raw_wav),
                "-ar",
                "24000",
                "-sample_fmt",
                "s16",
                "-ac",
                "1",
                "-c:a",
                "flac",
                str(flac_path),
            ],
            check=True,
            timeout=60,
        )


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("model", type=Path, help="Path to kokoro-v1.0.onnx")
    parser.add_argument("voices", type=Path, help="Path to voices-v1.0.bin")
    parser.add_argument("--out", type=Path, default=ASSETS_DIR, help="Output assets directory")
    parser.add_argument("--limit", type=int, default=0, help="Optional max clips to render (0 = all)")
    parser.add_argument("--ids", nargs="*", help="Optional subset of dialogue IDs")
    parser.add_argument("--overwrite", action="store_true", help="Re-render existing FLAC/JSON pairs")
    args = parser.parse_args()

    options = ort.SessionOptions()
    options.intra_op_num_threads = 2
    options.inter_op_num_threads = 1
    session = ort.InferenceSession(str(args.model), sess_options=options, providers=["CPUExecutionProvider"])
    engine = Kokoro.from_session(session, str(args.voices))

    voice_stack = np.stack([engine.get_voice_style(v) for v in VOICE_BLEND])
    weights = np.array(list(VOICE_BLEND.values()), dtype=np.float32)
    embedding = np.tensordot(weights, voice_stack, axes=1).astype(np.float32)

    manifest = json.loads((ROOT / "dialogue.json").read_text(encoding="utf-8-sig"))["dialogue"]
    if args.ids:
        wanted = set(args.ids)
        manifest = [entry for entry in manifest if entry["id"] in wanted]
    if args.limit > 0:
        manifest = manifest[: args.limit]

    args.out.mkdir(parents=True, exist_ok=True)
    rendered = 0
    for index, entry in enumerate(manifest, start=1):
        clip_id = entry["id"]
        flac_path = args.out / f"{clip_id}.flac"
        sidecar_path = args.out / f"{clip_id}.json"
        if not args.overwrite and flac_path.exists() and sidecar_path.exists():
            continue
        samples, rate = engine.create(entry["subtitle"], voice=embedding, speed=SPEED, lang="en-gb")
        cues = build_cues(samples, rate, entry["expression"], entry["gesture"])
        encode_flac(samples, rate, flac_path)
        sidecar = {"caption": entry["subtitle"], "cues": cues}
        sidecar_path.write_text(json.dumps(sidecar, indent=2) + "\n", encoding="utf-8")
        rendered += 1
        print(f"[{index}/{len(manifest)}] {clip_id} ({len(samples) / rate:.2f}s)", flush=True)


if __name__ == "__main__":
    main()
