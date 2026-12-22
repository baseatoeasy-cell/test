"""v2.34.0 - the royal greatsword guardian's new clips (Alexandre, 19/12: "au repos, la lame est plantée vers le sol,
les deux mains dessus" - "un dash, une belle animation" - "il peut faire un coup, se rapprocher, refaire un coup" -
"plus vifs"). Written into the mod's copy of the GLB from the delivered file (source/Gardien-Espadon.glb, never
changed): repos_plante (rest, sword planted, both hands on the grip, breathing as the delivered rest), taille (one cut,
cut out of the triple cut and brought back on guard), dash (a lunge: crouch, two long strides leaning, back on guard),
and the triple cut and the overhead cut played 1.25 times faster.

    python3 tools/garde_royale/anims.py
"""
import os, sys, shutil
import numpy as np
HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HERE, "..", "creatures"))
import anim_author as aa

SRC = os.path.join(HERE, "source", "Gardien-Espadon.glb")
OUT = os.path.join(HERE, "..", "..", "src", "main", "resources", "assets", "behemothmoon", "creatures", "gardien_espadon.glb")
FAST = 0.8      # the cuts' durations x0.8 (1.25 times faster)
BLADE = 19.5 / 16    # guard to point
GRIP_R, GRIP_L = 2.099 / 16, 5.715 / 16
# the bones of the upper body hanging on the base (they follow the chest when it leans)
UPPER = ["heaume", "cimier", "spaliere_D", "spaliere_G", "cape_1", "cape_2", "cape_3", "cape_4", "cape_5", "cape_6"]


def m4(R, p):
    m = np.eye(4)
    m[:3, :3] = R
    m[:3, 3] = p
    return m


def lean(rig, trs, deg):
    """The whole upper body pitched forward (+) about the waist."""
    if abs(deg) < 1e-3:
        return
    pivot = rig.pos(trs, "ceinture")
    R = aa.rot((1, 0, 0), deg)
    for b in ["plastron"] + UPPER:
        p = rig.pos(trs, b)
        Rw = rig.wrot(trs, b)
        rig.move(trs, b, pivot + R @ (p - pivot) - p)
        rig.set_world_rot(trs, b, R @ Rw)


def fist(rig, trs, side, E, height, pole):
    """v2.35.0 - one fist closed round the upright grip, thumb up (Alexandre, 21/12: "ses mains sont à l'envers": the
    fighting grip kept its thumbs toward the blade, so they pointed at the ground). In the hand's own space the grip
    runs along Y (thumb at -Y), 1.515 px out from the palm, the fingers' middle 0.9 px under the origin; the forearm
    comes in from behind the palm."""
    hand, up, low = "main_" + side, "bras_" + side, "avant_bras_" + side
    s = 1 if side == "D" else -1
    axis, ydir = E[:3, 3], E[:3, :3] @ np.array([0, 1.0, 0])
    grip = axis + ydir * height / 16
    x = np.array([s * 0.9, 0, 0.35])                     # from the forearm toward the grip (right hand), mirrored left
    for _ in range(4):
        x = x - ydir * (x @ ydir)
        x /= np.linalg.norm(x)
        Y = -ydir
        X = x * s
        R = np.stack([X, Y, np.cross(X, Y)], 1)
        origin = grip - x * 1.515 / 16 + ydir * -0.9 / 16
        rig.ik(trs, up, low, hand, origin, pole)
        elbow = rig.pos(trs, low)
        x = 0.35 * x + 0.65 * (grip - elbow) / np.linalg.norm(grip - elbow)
    rig.set_world_rot(trs, hand, R)


def planted(rig, trs):
    """The sword planted before him, point on the ground, both fists on the grip, thumbs up."""
    R = aa.rot((1, 0, 0), -5) @ aa.rot((0, 1, 0), 90)     # upright, edges fore and aft, the pommel a little toward him
    tip = np.array([0.0, 0.04, 0.52])
    E = m4(R, tip + R @ np.array([0, BLADE, 0]))
    fist(rig, trs, "D", E, 2.3, np.array([-1.0, -0.55, -0.25]))
    fist(rig, trs, "G", E, 5.3, np.array([1.0, -0.45, -0.25]))
    p = rig.pos(trs, "espadon")
    rig.move(trs, "espadon", E[:3, 3] - p)
    rig.set_world_rot(trs, "espadon", E[:3, :3])


def main():
    shutil.copyfile(SRC, OUT)
    rig = aa.Rig(OUT)
    d_rest = rig.duration("repos")
    # 1. at rest, the sword planted (follows the delivered rest: breathing, head)
    keys = []
    for t in np.arange(0, d_rest + 1e-6, 0.25):
        trs = rig.local("repos", float(min(t, d_rest)))
        planted(rig, trs)
        keys.append((float(t), trs, "lin"))
    aa.write_clip(rig, "repos_plante", keys, d_rest)
    # 2. one cut: out of the triple cut (its first blow), back on guard
    guard = rig.local("triple_taille", 0.0)
    keys = [(0.0, rig.local("triple_taille", 1.30), "smooth"), (0.30, rig.local("triple_taille", 1.75), "lin"),
            (0.42, rig.local("triple_taille", 1.919), "lin"), (0.62, rig.local("triple_taille", 2.12), "smooth"), (1.0, guard, "smooth")]
    aa.write_clip(rig, "taille", keys, 1.0)
    # 3. the dash: crouch, two long leaning strides, back on guard
    run = rig.duration("course")
    def stride(f, deg, drop=0.0):
        trs = rig.local("course", f * run)
        lean(rig, trs, deg)
        if drop:
            rig.move(trs, "base", np.array([0, -drop, 0]))
        return trs
    crouch = rig.local("repos", 0.0)
    lean(rig, crouch, 14)
    rig.move(crouch, "base", np.array([0, -0.14, 0]))
    keys = [(0.0, rig.local("repos", 0.0), "out"), (0.10, crouch, "in"), (0.20, stride(0.12, 30, 0.04), "lin"), (0.32, stride(0.40, 32), "lin"),
            (0.44, stride(0.66, 26), "out"), (0.62, guard, "smooth")]
    aa.write_clip(rig, "dash", keys, 0.62)
    # 4. the cuts, quicker
    for clip in ("triple_taille", "fendant"):
        d = rig.duration(clip)
        keys = [(float(t) * FAST, rig.local(clip, float(t)), "lin") for t in np.arange(0, d + 1e-6, 1 / 30)]
        aa.write_clip(rig, clip, keys, d * FAST)
    aa.compact(rig)
    aa.save(rig)
    print("clips:", rig.clip_names(), {c: round(rig.duration(c), 3) for c in ("repos_plante", "taille", "dash", "triple_taille", "fendant")})


if __name__ == "__main__":
    main()
