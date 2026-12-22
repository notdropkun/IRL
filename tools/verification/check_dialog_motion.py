from pathlib import Path
from statistics import mean, median
from subprocess import check_output
import sys


for name in sys.argv[1:]:
    clip = Path(name)
    # Sample a solid mint patch in the selected timer preset with no text in it.
    frame_bytes = 24 * 35
    pixels = check_output([
        "ffmpeg", "-hide_banner", "-loglevel", "error", "-i", str(clip), "-an",
        "-vf", "fps=30,crop=24:35:241:790", "-pix_fmt", "gray", "-f", "rawvideo", "-",
    ])
    levels = [
        round(mean(pixels[start:start + frame_bytes]))
        for start in range(0, len(pixels), frame_bytes)
    ]
    background = median(levels[:15])
    settled = median(sorted(levels)[-15:])
    if settled - background < 80:
        raise SystemExit(f"{clip.name}: the timer preset did not appear clearly in the measured region")
    brightness = [(level - background) / (settled - background) for level in levels]
    fully_open = [index for index, fraction in enumerate(brightness) if fraction >= .95]
    opening = [level for level, fraction in zip(levels[:fully_open[0]], brightness) if fraction >= .08]
    after_close = fully_open[-1] + 1
    closing = [level for level, fraction in zip(levels[after_close:], brightness[after_close:]) if fraction >= .08]
    print(f"{clip.name}: luma {background} to {settled}, intermediate opening {opening}, closing {closing}")
