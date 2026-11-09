"""Quick previews: python preview.py ravager|stalker [anim time ...]"""
import importlib
import sys

from PIL import Image

import modelkit as mk
from materials import MATERIALS

mod = importlib.import_module(sys.argv[1])
root = mod.build()
tex, glow, th = mk.paint(root, MATERIALS, mod.TEX_W)
out = sys.argv[2] if len(sys.argv) > 2 else "/home/claude/behemoth-moon/build/previews/%s.png" % mod.NAME
views = [(-35, 12), (35, 12), (-90, 5), (180 - 35, 12)]
frames = []
ref = mk.steve_quads(-34 if mod.NAME.endswith("ravager") else -24)
for yaw, pitch in views:
    frames.append(mk.render(root, tex, glow, {}, size=(460, 620), scale=(16.0 if "minion" in mod.NAME else 7.0), yaw=yaw, pitch=pitch, extras=ref if yaw == -35 else ()))
sheet = Image.new("RGB", (460 * len(frames), 620))
for i, f in enumerate(frames):
    sheet.paste(f, (460 * i, 0))
sheet.save(out)
tex.save(out.replace(".png", "_tex.png"))
print("texture", tex.size, "->", out)
