"""
Item display transforms for the weapons (builtin/entity models rendered by AzureLib).

The in-hand transforms re-use Samurai Dynasty's proven numbers (odachi for the swords, tonbukiri for the naginata):
our models are built along +y, so the frame change is folded into the rotation and the guards are lined up.
GUI / item frame / ground transforms are computed so each weapon fits its slot diagonally.

Vanilla applies:  p_item = T/16 + R(rx, ry, rz) * S * (M p / 16 + (0, 0.01, 0))   with R = Rx Ry Rz,
M = x-mirror (AzureLib renders Bedrock geometry mirrored), +0.01 = AzureLib's item offset (0.5, 0.51, 0.5) - 0.5.
Left-hand contexts are applied mirrored by vanilla (x translation and y/z rotation negated).
"""
import math
import numpy as np

M = np.diag([-1.0, 1.0, 1.0])
OFF = np.array([0.0, 0.16, 0.0])  # 0.01 block in px


def rx(a):
    a = math.radians(a); c, s = math.cos(a), math.sin(a)
    return np.array([[1, 0, 0], [0, c, -s], [0, s, c]])


def ry(a):
    a = math.radians(a); c, s = math.cos(a), math.sin(a)
    return np.array([[c, 0, s], [0, 1, 0], [-s, 0, c]])


def rz(a):
    a = math.radians(a); c, s = math.cos(a), math.sin(a)
    return np.array([[c, -s, 0], [s, c, 0], [0, 0, 1]])


def euler_to_matrix(e):
    return rx(e[0]) @ ry(e[1]) @ rz(e[2])


def matrix_to_euler(R):
    b = math.asin(max(-1.0, min(1.0, R[0][2])))
    if abs(math.cos(b)) > 1e-6:
        a = math.atan2(-R[1][2], R[2][2])
        c = math.atan2(-R[0][1], R[0][0])
    else:
        a = math.atan2(R[2][1], R[1][1])
        c = 0.0
    return [round(math.degrees(v), 2) for v in (a, b, c)]


F = np.diag([-1.0, 1.0, 1.0])  # vanilla's left-hand mirror


def compose(base, frame_R, frame_t, left=False):
    """New transform t.q. new(p) == base(frame_R p + frame_t) for model points p (Bedrock data space, px)."""
    rot = base.get("rotation", [0, 0, 0])
    tr = np.array(base.get("translation", [0, 0, 0]), dtype=float)
    sc = base.get("scale", [1, 1, 1])
    s = float(sc[0])
    Rb = euler_to_matrix(rot)
    if left:  # vanilla applies F * stored * F
        Rb_eff, Tb_eff = F @ Rb @ F, F @ tr
    else:
        Rb_eff, Tb_eff = Rb, tr
    Rm = M @ frame_R @ M                       # frame change, expressed on the mirrored (in-game) model
    tm = M @ np.array(frame_t, dtype=float)
    R_eff = Rb_eff @ Rm
    T_eff = Tb_eff + s * (Rb_eff @ (tm + OFF)) - s * (R_eff @ OFF)
    if left:
        R_st, T_st = F @ R_eff @ F, F @ T_eff
    else:
        R_st, T_st = R_eff, T_eff
    return {"rotation": matrix_to_euler(R_st), "translation": [round(float(v), 3) for v in T_st], "scale": [s, s, s]}


def fit(rotation, center, length, target=21.0, extra=1.0):
    """Centered transform showing the weapon along the slot diagonal."""
    R = euler_to_matrix(rotation)
    s = round(target / length * extra, 3)
    T = -s * (R @ (M @ np.array(center, dtype=float) + OFF))
    return {"rotation": list(rotation), "translation": [round(float(v), 3) for v in T], "scale": [s, s, s]}


# Samurai Dynasty 0.0.51 display transforms (odachi_netherite and tonbukiri item models)
SD_ODACHI = {
    "thirdperson_righthand": {"rotation": [91.5, 0, 0], "translation": [0, 1.5, 0], "scale": [0.6, 0.6, 0.6]},
    "thirdperson_lefthand": {"rotation": [90, 0, 0], "translation": [0, 1.5, 0], "scale": [0.6, 0.6, 0.6]},
    "firstperson_righthand": {"rotation": [87.8, -38.44, -16.84], "translation": [-1.75, 0, -6.5]},
    "firstperson_lefthand": {"rotation": [92.58, -30.27, -12.64], "translation": [0, 0, -8.75]},
}
SD_TONBUKIRI = {
    "thirdperson_righthand": {"rotation": [0, 90, 0], "translation": [0, -5.25, 1.5], "scale": [0.7, 0.7, 0.7]},
    "thirdperson_lefthand": {"rotation": [0, 90, 0], "translation": [0, -5.25, 1.5], "scale": [0.7, 0.7, 0.7]},
    "firstperson_righthand": {"rotation": [-25, 106, 0], "translation": [8.5, -13, 0], "scale": [0.7, 0.7, 0.7]},
    "firstperson_lefthand": {"rotation": [-25, 106, 0], "translation": [8.5, -13, 0], "scale": [0.7, 0.7, 0.7]},
}
SD_ODACHI_STATIC = {
    "gui": {"rotation": [125, -43, 125.59], "translation": [-2.5, -4, 0], "scale": [0.3, 0.3, 0.3]},
    "fixed": {"rotation": [90, 180, 90], "translation": [-0.75, 10.5, 0]},
    "ground": {"scale": [0.4, 0.4, 0.4]},
}
# The cutting edge of our blades is modelled on +x; turned half a turn around the blade so it faces the right way
# in the hand (feedback from the first in-game test).
EDGE_FLIP = np.diag([-1.0, 1.0, -1.0])
# our swords: blade +y, width +x, thickness +z  ->  SD odachi frame: blade -z, width +y, thickness -x
SWORD_FRAME = np.array([[0, 0, -1], [1, 0, 0], [0, -1, 0]], dtype=float) @ EDGE_FLIP
SWORD_GUARD = np.array([0, -0.5, 0])            # centre of our tsuba
SD_ODACHI_GUARD = np.array([0, 1.5, -1])        # centre of Samurai Dynasty's odachi tsuba
NAGINATA_GUARD = np.array([0, 30.5, 0])
SD_TONBUKIRI_GUARD = np.array([0, 31.0, 0])


def bounds(root):
    lo = np.full(3, 1e9); hi = np.full(3, -1e9)
    for b, _ in root.walk():
        for c in b.cubes:
            o = np.array(c.origin); s = np.array(c.size)
            lo = np.minimum(lo, o - c.inflate); hi = np.maximum(hi, o + s + c.inflate)
    return lo, hi


def weapon_display(kind, root):
    lo, hi = bounds(root)
    center = (lo + hi) / 2
    length = hi[1] - lo[1]
    out = {}
    if kind == "naginata":
        t = SD_TONBUKIRI_GUARD - NAGINATA_GUARD
        for ctx, base in SD_TONBUKIRI.items():
            out[ctx] = compose(base, EDGE_FLIP, t, left=ctx.endswith("lefthand"))
    else:
        t = SD_ODACHI_GUARD - SWORD_FRAME @ SWORD_GUARD
        for ctx, base in SD_ODACHI.items():
            out[ctx] = compose(base, SWORD_FRAME, t, left=ctx.endswith("lefthand"))
        if kind == "wakizashi":
            for ctx in ("firstperson_righthand", "firstperson_lefthand"):
                out[ctx]["scale"] = [1.0, 1.0, 1.0]
    if kind == "odachi":
        # no Samurai Dynasty JSON model to borrow for the odachi icon: frame ours exactly like its odachi
        t = SD_ODACHI_GUARD - SWORD_FRAME @ SWORD_GUARD
        for ctx, base in SD_ODACHI_STATIC.items():
            out[ctx] = compose(base, SWORD_FRAME, t)
    else:
        out["gui"] = fit([0, 0, -45], center, length, target=21.5)
        out["fixed"] = fit([0, 180, -45], center, length, target=21.5)
        out["ground"] = fit([0, 0, -45], center, length, target=14.0)
    return out


if __name__ == "__main__":
    # self-check: the composed transform must send every model point where the base transform sends its image
    import weapons
    rng = np.random.default_rng(1)

    def apply(tr, p, left=False):
        R = euler_to_matrix(tr.get("rotation", [0, 0, 0])); T = np.array(tr.get("translation", [0, 0, 0]), float); s = tr.get("scale", [1, 1, 1])[0]
        if left:
            R, T = F @ R @ F, F @ T
        return T / 16 + R @ (s * (M @ p / 16 + OFF / 16))

    for kind, frame, t, base_set in (("katana", SWORD_FRAME, SD_ODACHI_GUARD - SWORD_FRAME @ SWORD_GUARD, SD_ODACHI),
                                     ("odachi", SWORD_FRAME, SD_ODACHI_GUARD - SWORD_FRAME @ SWORD_GUARD,
                                      {**SD_ODACHI, **SD_ODACHI_STATIC}),
                                     ("naginata", EDGE_FLIP, SD_TONBUKIRI_GUARD - NAGINATA_GUARD, SD_TONBUKIRI)):
        d = weapon_display(kind, weapons.WEAPONS[kind]("enderite"))
        for ctx, base in base_set.items():
            left = ctx.endswith("lefthand")
            for _ in range(5):
                p = rng.normal(size=3) * 20
                a = apply(d[ctx], p, left)
                b = apply(base, frame @ p + t, left)
                assert np.allclose(a, b, atol=2e-3), (kind, ctx, a, b)
    print("display transforms OK")
