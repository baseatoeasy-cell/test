"""Previews of all weapons: python3 preview_weapons.py OUT_DIR"""
import sys
import numpy as np
import geokit as gk
import weapons
from materials import MATERIALS

out = sys.argv[1]
for theme in ("enderite", "behemoth"):
    frames = []
    for name, fn in weapons.WEAPONS.items():
        root = fn(theme)
        tex, glow, th = gk.paint([root], MATERIALS, 64)
        ys = [c.origin[1] for b, _ in root.walk() for c in b.cubes] + [c.origin[1] + c.size[1] for b, _ in root.walk() for c in b.cubes]
        lo, hi = min(ys), max(ys)
        L = hi - lo
        M = gk.rot_z(-42)
        for night in (False, True):
            sc = gk.Scene()
            sc.add_model([root], tex, glow, transform=M)
            scale = 330 / L
            frames.append(sc.render(size=(300, 300), scale=scale, yaw=-20, pitch=10,
                                    center=tuple(M @ np.array([0, (lo + hi) / 2, 0])), night=night))
        print(theme, name, tex.size, "length", L)
    gk.sheet(frames, cols=8, pad=4).save(f"{out}/{theme}_weapons_preview.png")
