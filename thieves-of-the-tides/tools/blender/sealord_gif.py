"""Joins the frames rendered by sealord_grey.py (gif) into one animated .gif (20 frames a second, looping).

    python3 tools/blender/sealord_gif.py FRAMES_DIR OUT.gif
"""
import glob
import os
import sys

from PIL import Image

frames = [Image.open(f).convert("RGB") for f in sorted(glob.glob(os.path.join(sys.argv[1], "f*.png")))]
pal = frames[0].quantize(colors=96, method=Image.MEDIANCUT)          # one palette for the whole loop, no dithering
q = [f.quantize(palette=pal, dither=Image.Dither.NONE) for f in frames]
q[0].save(sys.argv[2], save_all=True, append_images=q[1:], duration=50, loop=0, optimize=True, disposal=1)
print(len(frames), "frames", frames[0].size, os.path.getsize(sys.argv[2]) // 1024, "KB")
