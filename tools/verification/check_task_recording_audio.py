from array import array
from argparse import ArgumentParser
from math import sqrt
from pathlib import Path
from subprocess import check_output


SAMPLE_RATE = 4000


def read_samples(path):
    samples = array("f")
    samples.frombytes(check_output([
        "ffmpeg", "-v", "error", "-i", str(path), "-vn", "-ac", "1", "-ar", str(SAMPLE_RATE),
        "-f", "f32le", "-",
    ]))
    return samples


def best_match(recording, cue):
    cue_energy = sum(sample ** 2 for sample in cue)
    prefix_energy = [0.0]
    for sample in recording:
        prefix_energy.append(prefix_energy[-1] + sample ** 2)
    best = (0.0, 0, 0.0)
    for offset in range(0, len(recording) - len(cue), 3):
        energy = prefix_energy[offset + len(cue)] - prefix_energy[offset]
        if energy < 0.0005:
            continue
        section = recording[offset:offset + len(cue)]
        score = sum(actual * target for actual, target in zip(section, cue)) / sqrt(energy * cue_energy)
        if score > best[0]:
            best = score, offset, energy
    return best


parser = ArgumentParser()
parser.add_argument("--cue", type=Path, default=Path("app/src/main/res/raw/irl_completion_chime.wav"))
parser.add_argument("recordings", nargs="+")
args = parser.parse_args()
cue = read_samples(args.cue)
for filename in args.recordings:
    score, offset, energy = best_match(read_samples(filename), cue)
    print(f"{Path(filename).name}: {args.cue.stem} correlation {score:.3f} at {offset / SAMPLE_RATE:.3f}s (energy {energy:.6f})")
