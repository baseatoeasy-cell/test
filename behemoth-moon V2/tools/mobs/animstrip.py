"""python animstrip.py ravager ATTACK [frames] [yaw]: a strip of frames across one animation."""
import importlib
import sys

from PIL import Image, ImageDraw

import modelkit as mk
from materials import MATERIALS

mod = importlib.import_module(sys.argv[1])
anim_name = sys.argv[2]
n = int(sys.argv[3]) if len(sys.argv) > 3 else 6
yaw = float(sys.argv[4]) if len(sys.argv) > 4 else -60
root = mod.build()
tex, glow, _ = mk.paint(root, MATERIALS, mod.TEX_W)
anim = mod.ANIMS[anim_name]
big = mod.NAME.endswith("ravager")
W, H = (330, 470) if big else (330, 300)
scale = 5.5 if big else 6.5
frames = []
for i in range(n):
    t = anim["length"] * i / (n - 1 if not anim.get("loop") else n)
    pose = mk.pose_at({anim_name: anim}, {anim_name: t})
    img = mk.render(root, tex, glow, pose, size=(W, H), scale=scale, yaw=yaw, pitch=10)
    ImageDraw.Draw(img).text((6, 6), "%s %.2fs" % (anim_name, t), fill=(220, 220, 220))
    frames.append(img)
sheet = Image.new("RGB", (W * n, H))
for i, f in enumerate(frames):
    sheet.paste(f, (W * i, 0))
out = "/home/claude/behemoth-moon/build/previews/%s_%s.png" % (mod.NAME, anim_name.lower())
sheet.save(out)
print(out)
