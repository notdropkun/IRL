"""Generate original, offline IRL interaction cues as compact mono WAV files."""

from __future__ import annotations

import math
import wave
from pathlib import Path


ROOT = Path(__file__).resolve().parents[2] / "app" / "src" / "main" / "res" / "raw"
RATE = 22_050


def render(name: str, notes: list[tuple[float, float, float]], duration: float, noise: float = 0.0) -> None:
    """Render notes of (start seconds, frequency Hz, amplitude) with a soft bell/tap envelope."""
    frames = int(RATE * duration)
    samples: list[int] = []
    for index in range(frames):
        t = index / RATE
        value = 0.0
        for start, frequency, amplitude in notes:
            local = t - start
            if local < 0:
                continue
            attack = min(1.0, local / 0.003)
            decay = math.exp(-local * (9.0 if frequency < 500 else 13.0))
            tone = math.sin(math.tau * frequency * local)
            tone += 0.18 * math.sin(math.tau * frequency * 2.01 * local)
            value += amplitude * attack * decay * tone
        if noise:
            # Deterministic, high-passed-like noise click with a very short envelope.
            seed = (index * 1_103_515_245 + 12_345) & 0x7FFFFFFF
            white = ((seed / 0x7FFFFFFF) * 2.0) - 1.0
            value += noise * white * math.exp(-t * 110.0)
        value = max(-0.95, min(0.95, value * 0.68))
        samples.append(round(value * 32767))

    ROOT.mkdir(parents=True, exist_ok=True)
    with wave.open(str(ROOT / f"{name}.wav"), "wb") as output:
        output.setnchannels(1)
        output.setsampwidth(2)
        output.setframerate(RATE)
        output.writeframes(b"".join(sample.to_bytes(2, "little", signed=True) for sample in samples))


if __name__ == "__main__":
    render("irl_toggle", [(0.000, 690, 0.35), (0.028, 940, 0.25)], 0.16, noise=0.08)
    render("irl_confirm", [(0.000, 480, 0.30), (0.012, 720, 0.16)], 0.19, noise=0.09)
    render("irl_mascot", [(0.000, 560, 0.23), (0.075, 820, 0.20), (0.145, 1040, 0.14)], 0.36)
    render("irl_rank_up", [(0.000, 523.25, 0.22), (0.075, 659.25, 0.20), (0.150, 783.99, 0.18)], 0.48)
    render("irl_achievement", [(0.000, 659.25, 0.20), (0.095, 783.99, 0.18), (0.190, 987.77, 0.16), (0.285, 1318.51, 0.12)], 0.62)
