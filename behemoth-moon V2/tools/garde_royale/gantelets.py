"""v2.35.0 - the gauntlet guardian's leap (Alexandre, 21/12: "devrait pouvoir sauter sur sa cible pour la rattraper et
lui infliger de gros dégâts"). The clip "bond" is made of the delivered crash's poses: crouch, the dive with both fists
raised, the fists brought down, back on guard. The jump itself (height, distance) belongs to the server, so the rise the
crash plays in its bones is taken out. The delivered file (source/Gardien-Gantelets.glb) is never changed.

    python3 tools/garde_royale/gantelets.py
"""
import os, sys, shutil
import numpy as np
HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HERE, "..", "creatures"))
import anim_author as aa

SRC = os.path.join(HERE, "source", "Gardien-Gantelets.glb")
OUT = os.path.join(HERE, "..", "..", "src", "main", "resources", "assets", "behemothmoon", "creatures", "gardien_gantelets.glb")
# clip time -> the crash's time
MAP = [(0.0, 0.0), (0.16, 0.30), (0.30, 0.55), (0.55, 0.88), (0.80, 1.10), (0.92, 1.24), (1.0, 1.322), (1.20, 1.50), (1.75, 2.6)]
LEAN = [(0.0, 0), (0.30, 6), (0.45, 24), (0.75, 30), (0.95, 10), (1.05, 0), (1.75, 0)]    # diving forward


def at(tab, t):
    return float(np.interp(t, [a for a, _ in tab], [b for _, b in tab]))


def main():
    shutil.copyfile(SRC, OUT)
    rig = aa.Rig(OUT)
    ground = min(rig.pos(rig.local("fracas", 0.0), b)[1] for b in ("sabot_D", "sabot_G"))
    keys = []
    for t in np.arange(0, 1.75 + 1e-6, 1 / 30):
        t = float(min(t, 1.75))
        trs = rig.local("fracas", at(MAP, t))
        lift = min(rig.pos(trs, b)[1] for b in ("sabot_D", "sabot_G")) - ground
        if 0.24 < t < 1.0 and lift > 0:
            rig.move(trs, "base", np.array([0, -lift, 0]))
        # the crash's own step forward belongs to the server too (given back while he stands up again)
        step = rig.pos(trs, "ceinture")[2] - rig.pos(trs, "base")[2]
        rig.move(trs, "base", np.array([0, 0, -step * at([(0.0, 0), (0.3, 1), (1.75, 1)], t)]))
        deg = at(LEAN, t)
        if deg > 0.1:
            # the whole body tips forward about the hips
            p = rig.pos(trs, "ceinture")
            b = rig.pos(trs, "base")
            R = aa.rot((1, 0, 0), deg)
            Rw = rig.wrot(trs, "base")
            rig.move(trs, "base", p + R @ (b - p) - b)
            rig.set_world_rot(trs, "base", R @ Rw)
        keys.append((t, trs, "lin"))
    bones = sorted(set(rig.j["skins"][0]["joints"]) | {rig.idx("base")})    # the base is not a joint of the skin
    aa.write_clip(rig, "bond", keys, 1.75, bones=bones)
    aa.compact(rig)
    aa.save(rig)
    print("clips:", rig.clip_names(), round(rig.duration("bond"), 3))


if __name__ == "__main__":
    main()
