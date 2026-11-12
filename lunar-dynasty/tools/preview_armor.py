"""Full-armor previews: python3 preview_armor.py OUT_DIR"""
import sys
import geokit as gk
import armor
from materials import MATERIALS

out = sys.argv[1]
for theme in ("enderite", "behemoth"):
    roots = armor.build(theme)
    tex, glow, th = gk.paint(roots, MATERIALS, 128, uv_round="ceil")
    frames = []
    for yaw, pitch, night in ((-30, 10, False), (0, 4, False), (-90, 4, False), (150, 10, False), (-30, 10, True)):
        sc = gk.Scene()
        gk.mannequin(sc, legs=True)
        sc.add_model(roots, tex, glow)
        frames.append(sc.render(size=(400, 640), scale=13, yaw=yaw, pitch=pitch, center=(0, 18, 0), night=night))
    gk.sheet(frames, pad=4).save(f"{out}/{theme}_armor_preview.png")
    print(theme, tex.size)
