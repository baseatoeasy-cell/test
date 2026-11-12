"""Previews of both helmets: python3 preview_helmets.py OUT_DIR"""
import sys
import geokit as gk
import helmets
from materials import MATERIALS

out = sys.argv[1] if len(sys.argv) > 1 else "/tmp"
for theme in ("enderite", "behemoth"):
    root = helmets.build(theme)
    tex, glow, th = gk.paint([root], MATERIALS, 128)
    tex.save(f"{out}/{theme}_helmet_tex.png")
    glow.save(f"{out}/{theme}_helmet_glow.png")
    frames = []
    for yaw, pitch, night in ((-32, 14, False), (0, 6, False), (-90, 6, False), (148, 18, False), (-32, 14, True)):
        sc = gk.Scene()
        gk.mannequin(sc)
        sc.add_model([root], tex, glow)
        frames.append(sc.render(size=(400, 420), scale=17, yaw=yaw, pitch=pitch, center=(0, 29.5, 0), night=night))
    gk.sheet(frames, cols=5, pad=4).save(f"{out}/{theme}_helmet_preview.png")
    print(theme, tex.size)
