from statistics import median
from subprocess import check_output


movie = "artifacts/verification/premium-recovery/home-mascot-idle.webm"
width, height = 48, 20
raw = check_output([
    "ffmpeg", "-v", "error", "-i", movie, "-an", "-vf", "fps=30,crop=48:20:500:110",
    "-pix_fmt", "gray", "-f", "rawvideo", "-",
])
size = width * height
counts = [sum(pixel >= 175 for pixel in raw[index:index + size]) for index in range(0, len(raw), size)]
middle = counts[8:-8]
if not middle or median(middle) == 0:
    raise SystemExit("The eyes could not be identified in the sampled visor area")
blink_frame = middle.index(min(middle)) + 8
resting_frame = middle.index(median(middle)) + 8 if median(middle) in middle else 10
print(f"Captured {len(counts)} samples at 30 fps. Bright visor pixels normally {median(middle):g}, minimum {counts[blink_frame]}.")
print(f"Inspect resting frame {resting_frame} at {resting_frame / 30:.3f}s and blink frame {blink_frame} at {blink_frame / 30:.3f}s.")
