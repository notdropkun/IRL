from pathlib import Path
from statistics import mean
from subprocess import check_output


EVIDENCE = Path("artifacts/verification/premium-recovery")


def ghost_band(build, theme, scroll):
    image = EVIDENCE / f"glass-clarity-{build}-{theme}-{scroll}.png"
    return check_output([
        "ffmpeg", "-v", "error", "-i", str(image), "-vf", "crop=260:20:76:1519",
        "-frames:v", "1", "-pix_fmt", "gray", "-f", "rawvideo", "-",
    ])


def spread(pixels):
    levels = sorted(pixels)
    return levels[int(.9 * len(levels))] - levels[int(.1 * len(levels))]


for theme in ("midnight", "soft"):
    for build in ("baseline", "candidate"):
        at_top = ghost_band(build, theme, "top")
        after_scroll = ghost_band(build, theme, "scroll")
        motion_difference = mean(abs(a - b) for a, b in zip(at_top, after_scroll))
        print(f"{theme:8} {build:9} 10th-to-90th luma spread at top {spread(at_top):2d}; "
              f"mean band change after scroll {motion_difference:4.1f}")
