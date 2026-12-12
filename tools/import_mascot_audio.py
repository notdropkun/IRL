"""Validate and stage licensed offline mascot WAV/JSON pairs."""

import argparse
import json
from pathlib import Path
import re
import shutil
import wave


POSES = {
    "mouth": {"closed", "open", "wide", "round", "teeth"},
    "eyes": {"neutral", "smile", "squint", "blink", "wide"},
    "gesture": {"none", "nod", "point", "tilt", "shrug"},
}


def validate(audio, sidecar):
    with wave.open(str(audio), "rb") as recording:
        if recording.getnchannels() != 1 or recording.getsampwidth() != 2:
            raise ValueError(f"{audio.name}: expected mono 16-bit PCM")
        duration = recording.getnframes() * 1000 / recording.getframerate()
    data = json.loads(sidecar.read_text(encoding="utf-8"))
    if not isinstance(data["caption"], str) or not data["caption"].strip():
        raise ValueError(f"{sidecar.name}: missing caption")
    cues = data["cues"]
    if not cues or cues[0]["ms"] != 0:
        raise ValueError(f"{sidecar.name}: first cue must start at zero")
    if cues[0]["mouth"] != "closed" or cues[-1]["mouth"] != "closed":
        raise ValueError(f"{sidecar.name}: start and end with a closed mouth")
    previous = -1
    for cue in cues:
        time = cue["ms"]
        if type(time) is not int or not previous < time <= duration:
            raise ValueError(f"{sidecar.name}: cues must increase within the WAV duration")
        if any(cue[key] not in values for key, values in POSES.items()):
            raise ValueError(f"{sidecar.name}: unsupported pose")
        previous = time


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("folder", type=Path)
    parser.add_argument("--stage-approved", action="store_true",
                        help="Copy pairs after checking the producer's redistribution grant")
    args = parser.parse_args()
    pairs = []
    audio_files = sorted(args.folder.glob("*.wav"))
    if not audio_files:
        parser.error("no WAV files found")
    for audio in audio_files:
        if not re.fullmatch(r"[a-z0-9_]+", audio.stem):
            parser.error(f"invalid clip ID: {audio.name}")
        sidecar = audio.with_suffix(".json")
        try:
            validate(audio, sidecar)
        except (OSError, wave.Error, ValueError, TypeError, KeyError) as error:
            parser.error(f"{audio.name}: {error}")
        pairs.extend((audio, sidecar))
    if args.stage_approved:
        target = Path(__file__).resolve().parents[1] / "app/src/main/assets/mascot"
        for file in pairs:
            if (target / file.name).exists():
                parser.error(f"asset already exists: {file.name}")
        target.mkdir(parents=True, exist_ok=True)
        for file in pairs:
            with (target / file.name).open("xb") as output, file.open("rb") as source:
                shutil.copyfileobj(source, output)
    print(f"Validated {len(audio_files)} mascot recording(s).")


if __name__ == "__main__":
    main()
