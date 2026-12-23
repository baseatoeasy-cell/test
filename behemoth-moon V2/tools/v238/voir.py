"""Previews: what hangs on the back, the bow in the hand (voir.py out.jpg)."""
import math, os, sys
import numpy as np
HERE = os.path.dirname(os.path.abspath(__file__)); sys.path[:0] = [os.path.join(HERE, "..", "glb"), os.path.join(HERE, "..", "v237")]
import icon, mains
from PIL import Image
from mains import H, T, rot, C
S = 330; o = Image.new("RGB", (S * 6, S * 3), (92, 98, 104)); k = 0


def put(parts, yaw, pitch=8, span=2.9, center=(0, .95, 0)):
    global k
    im = icon.render(parts, S, yaw, pitch, span=span, center=center, ss=1); o.paste(im, (k % 6 * S, k // 6 * S), im); k += 1


for w in (["legion_sword"], ["korvath_hammer"], ["khar_zuul_bow"], ["thalven_claw"], ["legion_sword", "korvath_hammer", "khar_zuul_bow", "thalven_claw"]): put(mains.scene(worn=w), 200)
put(mains.scene(worn=["legion_sword", "korvath_hammer", "khar_zuul_bow", "thalven_claw"]), 110)
arms = {"right_arm": rot("y", -0.1 * 57) @ rot("x", -90), "left_arm": rot("y", 0.5 * 57) @ rot("x", -90)}
put(mains.scene("khar_zuul_bow", t=1.0, clip="tension", arms=arms), 40); put(mains.scene("khar_zuul_bow", t=1.0, clip="tension", arms=arms), 90); put(mains.scene("khar_zuul_bow", t=1.0, clip="tension", arms=arms), 0); put(mains.scene("khar_zuul_bow"), 60)


def fp(n, use, t):  # the game's own hand, and its own way of drawing a bow
    M = H(t=(.56, -.52, -.72))
    if use: M = M @ H(t=(-.2785682, .18344387, .15731531)) @ H(rot("x", -13.935)) @ H(rot("y", 35.3)) @ H(rot("z", -9.785)) @ H(t=(0, 0, .04)) @ H(np.diag([1, 1, 1.2])) @ H(rot("y", -45))
    M = M @ T[n]["fp"]; a = icon.still(C + n + ".glb", "tension" if use else None, t); v = (np.c_[a[0], np.ones(len(a[0]))] @ M.T)[:, :3]; d = np.maximum(.05, -v[:, 2:3]); f = 1 / math.tan(math.radians(35))
    return [(np.c_[v[:, 0:1] / d * f, v[:, 1:2] / d * f, .3 / d],) + a[1:]]


for u, t in ((False, 0), (True, .3), (True, 1.0)): put(fp("khar_zuul_bow", u, t), 0, 0, 2 * 16 / 9, (0, 0, 0))
o.save(sys.argv[1], quality=88)
