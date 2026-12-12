"""Render four IRL auditions with Kokoro v1.0 on CPU."""

import argparse
import json
from pathlib import Path
import wave

from kokoro_onnx import Kokoro
import numpy as np
import onnxruntime as ort


DIALOGUE = (
    "Oh, we're back. The feed said this time would be different. "
    "Adorable. So... what did we actually come here to do?"
)
SPEED = 0.93
BLENDS = {
    "original": {"bm_fable": 1.0},
    "irl-alpha": {"bm_fable": 0.7, "bm_george": 0.3},
    "irl-beta": {"bm_fable": 0.7, "bm_daniel": 0.3},
    "irl-gamma": {"bm_fable": 0.5, "bm_george": 0.3, "bm_lewis": 0.2},
}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("model", type=Path)
    parser.add_argument("voices", type=Path)
    parser.add_argument("output", type=Path)
    args = parser.parse_args()
    config = ort.SessionOptions()
    config.intra_op_num_threads = 2
    config.inter_op_num_threads = 1
    session = ort.InferenceSession(str(args.model), sess_options=config, providers=["CPUExecutionProvider"])
    engine = Kokoro.from_session(session, str(args.voices))
    args.output.mkdir(parents=True, exist_ok=True)

    for name, weights in BLENDS.items():
        voices = np.stack([engine.get_voice_style(voice) for voice in weights])
        coefficients = np.array(list(weights.values()), dtype=np.float32)
        embedding = np.tensordot(coefficients, voices, axes=1).astype(np.float32)
        if not np.isfinite(embedding).all():
            raise ValueError(f"{name} has a non-finite embedding")
        samples, rate = engine.create(DIALOGUE, voice=embedding, speed=SPEED, lang="en-gb")
        pcm = (np.clip(samples, -1.0, 1.0) * 32767).astype("<i2")
        with wave.open(str(args.output / f"{name}.wav"), "wb") as recording:
            recording.setnchannels(1)
            recording.setsampwidth(2)
            recording.setframerate(rate)
            recording.writeframes(pcm.tobytes())
        print(f"{name}: {len(samples) / rate:.2f} s", flush=True)

    manifest = {"model": args.model.name, "voice_pack": args.voices.name, "language": "en-gb",
                "speed": SPEED, "dialogue": DIALOGUE, "voices": BLENDS}
    (args.output / "recipes.json").write_text(json.dumps(manifest, indent=2) + "\n", encoding="utf-8")


if __name__ == "__main__":
    main()
