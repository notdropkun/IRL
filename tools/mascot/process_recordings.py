"""Build offline mascot audio and cues from externally produced WAVs."""

import argparse
import hashlib
import json
from pathlib import Path
import re
import shutil
import subprocess
import tempfile
import wave

ROOT = Path(__file__).resolve().parent
MOUTHS = dict(A="closed", B="teeth", C="open", D="wide", E="round",
              F="round", G="teeth", H="open", X="closed")
EXPRESSIONS = {"neutral", "smile", "squint", "blink", "wide"}
GESTURES = {"none", "nod", "point", "tilt", "shrug"}


def digest(path):
    with path.open("rb") as source:
        return hashlib.file_digest(source, "sha256").hexdigest()


def inventory(folder):
    expected = {}
    ids = set()
    for row in json.loads((ROOT / "dialogue.json").read_text(encoding="utf-8-sig"))["dialogue"]:
        key = row["id"]
        name = row["filename"]
        if (not re.fullmatch(r"[a-z0-9_]+", key) or key in ids or name != f"{key}.wav"
                or name in expected or not row["subtitle"].strip() or not row["trigger"].strip()
                or row["expression"] not in EXPRESSIONS or row["gesture"] not in GESTURES):
            raise ValueError(f"Invalid or duplicate manifest entry: {key}")
        ids.add(key)
        expected[name] = row
    seen = {}
    present = set()
    errors = []
    for path in sorted(folder.iterdir()):
        if not path.is_file() or path.suffix == ".md":
            continue
        if path.name not in expected:
            errors.append(f"Unexpected filename: {path.name}")
            continue
        present.add(path.name)
        try:
            with wave.open(str(path), "rb") as source:
                if not source.getnframes():
                    raise ValueError("empty WAV")
                # Ignore container metadata when comparing duplicate recordings.
                content = hashlib.sha256()
                content.update(repr(source.getparams()[:4]).encode())
                size = 0
                while frames := source.readframes(65536):
                    size += len(frames)
                    content.update(frames)
                if size != source.getnframes() * source.getnchannels() * source.getsampwidth():
                    raise ValueError("incomplete PCM data")
            key = content.hexdigest()
            if key in seen:
                errors.append(f"Duplicate audio: {seen[key]} and {path.name}")
            seen[key] = path.name
        except (OSError, ValueError, EOFError, wave.Error) as error:
            errors.append(f"{path.name}: {error}")
    missing = [name for name in expected if name not in present]
    return expected, errors, missing


def run(*args, capture=False):
    return subprocess.run(args, check=True, capture_output=capture, text=capture, timeout=120)


def build_clip(source, entry, work, rhubarb):
    wav = work / "normalized.wav"
    caption_file = work / "caption.txt"
    lip_file = work / "mouth.json"
    # Use measured EBU values for the second normalization pass.
    filters = "loudnorm=I=-19:TP=-2:LRA=9"
    args = ("ffmpeg", "-nostdin", "-hide_banner", "-y", "-i", str(source))
    analysis = run(*args, "-af", filters + ":print_format=json", "-f", "null", "-", capture=True)
    measured = json.loads(re.findall(r"\{[^{}]*\"input_i\"[^{}]*\}", analysis.stderr)[-1])
    if not all(re.fullmatch(r"-?\d+(\.\d+)?", measured[key]) for key in
               ("input_i", "input_tp", "input_lra", "input_thresh", "target_offset")):
        raise ValueError(f"Cannot measure audible speech in {source.name}")
    second_pass = (f"{filters}:measured_I={measured['input_i']}:measured_TP={measured['input_tp']}"
                   f":measured_LRA={measured['input_lra']}:measured_thresh={measured['input_thresh']}"
                   f":offset={measured['target_offset']}:linear=true")
    run(*args, "-loglevel", "error", "-af", second_pass,
        "-ar", "24000", "-ac", "1", "-c:a", "pcm_s16le", str(wav))
    caption_file.write_text(entry["subtitle"], encoding="utf-8")
    run(rhubarb, "-f", "json", "--dialogFile", str(caption_file), "-o", str(lip_file), str(wav), capture=True)
    with wave.open(str(wav), "rb") as recording:
        end = recording.getnframes() * 1000 // recording.getframerate()
    mouth_cues = json.loads(lip_file.read_text(encoding="utf-8"))["mouthCues"]
    frames = {0: ("closed", "neutral", "none"), max(1, end - 1): ("closed", "neutral", "none")}
    gesture_start = None
    for cue in mouth_cues:
        tick = max(1, round(cue["start"] * 1000))
        if tick >= end - 1:
            continue
        mouth = MOUTHS[cue["value"]]
        if mouth != "closed" and gesture_start is None:
            gesture_start = tick
        frames[tick] = (mouth, entry["expression"], "none")
    if not any(mouth != "closed" for mouth, _, _ in frames.values()):
        raise ValueError(f"No speech cues for {source.name}")
    if gesture_start is not None and entry["gesture"] != "none":
        stop = min(gesture_start + 650, end - 1)
        for tick in sorted(frames):
            if gesture_start <= tick < stop:
                mouth, eyes, _ = frames[tick]
                frames[tick] = (mouth, eyes, entry["gesture"])
        if stop not in frames:
            mouth, eyes, _ = frames[max(tick for tick in frames if tick < stop)]
            frames[stop] = (mouth, eyes, "none")
    cues = [{"ms": ms, "mouth": pose[0], "eyes": pose[1], "gesture": pose[2]}
            for ms, pose in sorted(frames.items())]
    key = entry["id"]
    run("ffmpeg", "-nostdin", "-loglevel", "error", "-y", "-i", str(wav),
        "-c:a", "flac", "-compression_level", "8", str(work / f"{key}.flac"))
    (work / f"{key}.json").write_text(json.dumps({"caption": entry["subtitle"], "cues": cues},
                                              ensure_ascii=False, indent=2), encoding="utf-8")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--input", type=Path, default=ROOT / "audio-inbox")
    parser.add_argument("--output", type=Path, default=ROOT / "processed")
    parser.add_argument("--rhubarb", default="rhubarb")
    parser.add_argument("--validate-only", action="store_true")
    parser.add_argument("--stage", type=Path, metavar="VERIFIED_RIGHTS_JSON")
    args = parser.parse_args()
    try:
        entries, errors, missing = inventory(args.input)
        if errors or missing:
            parser.error("\n".join(errors + [f"Missing: {name}" for name in missing]))
        if args.validate_only:
            print(f"Validated {len(entries)} recordings.")
            return
        if not shutil.which("ffmpeg") or not shutil.which(args.rhubarb):
            parser.error("FFmpeg and Rhubarb must be available. Use --rhubarb to specify its path.")
        targets = [args.output]
        if args.stage:
            evidence = json.loads(args.stage.read_text(encoding="utf-8-sig"))
            for name in entries:
                review = evidence.get(name, {})
                reference = review.get("evidence")
                if (review.get("sha256", "").lower() != digest(args.input / name)
                        or review.get("commercial_offline_distribution") is not True
                        or not isinstance(reference, str) or not reference.strip()):
                    parser.error(f"Missing reviewed rights evidence for {name}")
            targets.append(ROOT.parents[1] / "app/src/main/assets/mascot")
        output_names = [f"{row['id']}.{ext}" for row in entries.values() for ext in ("flac", "json")]
        for target in targets:
            for name in output_names:
                if (target / name).exists():
                    parser.error(f"Output already exists: {target / name}")
        with tempfile.TemporaryDirectory() as scratch:
            work = Path(scratch)
            for name, entry in entries.items():
                build_clip(args.input / name, entry, work, args.rhubarb)
            for target in targets:
                target.mkdir(parents=True, exist_ok=True)
                for name in output_names:
                    with (target / name).open("xb") as output, (work / name).open("rb") as source:
                        shutil.copyfileobj(source, output)
        print(f"Processed {len(entries)} recordings and cue sheets.")
    except (KeyError, TypeError, ValueError, OSError, subprocess.SubprocessError) as error:
        stderr = getattr(error, "stderr", None)
        parser.error(f"{error}" + (f"\n{stderr}" if stderr else ""))


if __name__ == "__main__":
    main()
