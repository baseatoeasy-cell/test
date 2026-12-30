"""v2.37.0 - how each heritage is held: writes heritages/mains.json (one 4x4 matrix, column by column, per item and per view), and draws the
player holding them, the way the game will (python3 mains.py apercu out.jpg item,item… [use] [suit]).
Hand space of the game (arm hanging): x = the player's right, y = forward, z = up along the arm; blocks. First person: x right, y up, z to the eye."""
import json, math, os, sys
import numpy as np
HERE = os.path.dirname(os.path.abspath(__file__)); sys.path[:0] = [os.path.join(HERE, "..", "glb")]
A = os.path.join(HERE, "..", "..", "src", "main", "resources", "assets", "behemothmoon"); C = f"{A}/creatures/butin_"
AX = {"x": (1, 0, 0), "y": (0, 1, 0), "z": (0, 0, 1)}


def rot(axis, d):
    a = math.radians(d); c, s = math.cos(a), math.sin(a)
    return np.array({"x": [[1, 0, 0], [0, c, -s], [0, s, c]], "y": [[c, 0, s], [0, 1, 0], [-s, 0, c]], "z": [[c, -s, 0], [s, c, 0], [0, 0, 1]]}[axis])


def basis(x, y):
    """The model's x and y laid along these axes ("-y" allowed); its z follows."""
    f = lambda k: np.array(AX[k[-1]], float) * (-1 if k[0] == "-" else 1)
    X, Y = f(x), f(y); return np.stack([X, Y, np.cross(X, Y)], 1)


def pose(x, y, t, s=1.0, *turns, grip=(0, 0, 0)):
    """The model's point grip (sixteenths) brought to t (sixteenths of the space), turned by basis then by turns (axis, degrees), scaled."""
    R = basis(x, y)
    for a, d in turns: R = rot(a, d) @ R
    M = np.eye(4); M[:3, :3] = R * s; M[:3, 3] = np.array(t, float) / 16 - R @ (np.array(grip, float) / 16) * s
    return M


def left(M, keep="x"):
    """The same thing in the left hand: mirrored in space, and once more in the model so that it stays itself."""
    S = np.diag([-1, 1, 1, 1.0]); return S @ M @ np.diag([-1 if keep == "x" else 1, -1 if keep == "y" else 1, -1 if keep == "z" else 1, 1.0])


T = {}


def item(n, keep="x", **views):
    T[n] = {}
    for k, M in views.items():
        if k == "fixed": M = M @ np.diag([1.45, 1.45, 1.45, 1])
        T[n][k] = M
        if k.startswith(("tp", "fp")): T[n][k + "_g"] = left(M, keep)


# ------------------------------------------------------------------ the fifteen
# a long arm: the blade goes forward from the fist, its edges up and down (as the game's own swords)
item("legion_sword", tp=pose("z", "y", (0, 0.6, 1.6), 0.92, ("x", -10)), fp=pose("-z", "y", (2.0, 1.4, 0.5), 0.62, ("x", -14), ("z", 6)), ground=pose("x", "y", (0, 1, 0), 0.5), fixed=pose("x", "y", (0, 0, 0), 0.42, ("z", -45), grip=(0, 11, 0)))
item("korvath_hammer", tp=pose("z", "y", (0, 0.4, 1.6), 0.88, ("x", -8)), fp=pose("-z", "y", (1.6, 0.6, -3.0), 0.44, ("x", -16), ("y", 24), ("z", 8)), ground=pose("x", "y", (0, 0, 0), 0.5), fixed=pose("x", "y", (0, 0, 0), 0.5, ("z", -45), grip=(0, 8, 0)))
# worn on the forearm: the claw's cuff round the wrist, the geode outside; the dragon's muzzle along the arm
item("thalven_claw", tp=pose("y", "z", (0, -2, 3.4), 0.86), fp=pose("-x", "z", (1.0, 3.0, -1.0), 0.62, ("x", 14), ("y", 10)), ground=pose("x", "y", (0, 4, 0), 0.6), fixed=pose("x", "y", (0, 0, 0), 0.8, grip=(0, -3, 0)))
item("legion_dragon", tp=pose("-x", "y", (0, -2, 3.6), 0.84), fp=pose("-x", "y", (0.4, 2.0, -2.5), 0.62, ("x", 6), ("y", 8)), ground=pose("x", "y", (0, 3, 0), 0.6), fixed=pose("z", "y", (0, 0, 0), 0.7, grip=(0, 1, 3)))
# round the wrist, its ruby forward
item("ysmera_bracelet", tp=pose("-x", "z", (0, -2, 5.0), 0.80), fp=pose("x", "y", (-0.4, 4.4, -1.0), 0.56, ("x", 22), ("y", -12)), ground=pose("x", "y", (0, 3, 0), 0.6), fixed=pose("x", "y", (0, 0, 0), 0.9, grip=(0, -1.6, 0)))
# the open book over the palm, its pages to the reader
item("ysmera_grimoire", tp=pose("x", "z", (0, 3.2, 3.6), 0.62, ("x", -28)), fp=pose("x", "y", (-0.8, 2.6, -2.5), 0.50, ("x", -24), ("y", -12)), ground=pose("x", "y", (0, 4, 0), 0.5), fixed=pose("x", "y", (0, 0, 0), 0.62, grip=(0, 3, 0)))
# held by the mouthpiece's side, the bell forward
item("korvath_horn", keep="z", tp=pose("y", "z", (0, 0.5, 0.8), 0.72, ("x", 8)), fp=pose("-z", "y", (0.4, 3.6, -2.0), 0.52, ("y", -24), ("x", 8)), tp_use=pose("y", "z", (0, 0, 1.0), 0.72, ("x", -84), grip=(-3, 1, 0)), fp_use=pose("-z", "y", (-5.6, 1.8, 2.0), 0.56, ("y", 10)), ground=pose("x", "y", (0, 4, 0), 0.5), fixed=pose("x", "y", (0, 0, 0), 0.75))
# the astrolabe hangs from its ring
item("thalven_astrolabe", tp=pose("-x", "z", (0, 1.2, 0.8), 0.62, grip=(0, 6.6, 0)), fp=pose("x", "y", (-0.4, 3.8, -1.5), 0.50, ("y", -10)), ground=pose("x", "y", (0, 4, 0), 0.5), fixed=pose("x", "y", (0, 0, 0), 0.9))
# the bow (v2.38.0): held and drawn as the game's own, with the game's own numbers (models/item/bow.json): ours lies on it as its picture does
def jeu(r, t, k, left=False):
    """The game's own transform of an item model (degrees, sixteenths), as it is applied to the given hand."""
    x, y, z = r[0], -r[1] if left else r[1], -r[2] if left else r[2]
    M = np.eye(4); M[:3, :3] = rot("x", x) @ rot("y", y) @ rot("z", z) * k; M[:3, 3] = np.array([-t[0] if left else t[0], t[1], t[2]]) / 16; return M


def arc(k): return pose("x", "y", (-3.2, 3.2, 0), k, ("z", -45))


item("khar_zuul_bow", keep="z", tp=jeu((-80, 260, -40), (-1, -2, 2.5), .9) @ arc(.70), fp=jeu((0, -90, 25), (1.13, 3.2, 1.13), .68) @ arc(.60), ground=pose("x", "y", (0, 2, 0), 0.4), fixed=pose("x", "y", (0, 0, 0), 0.4))
T["khar_zuul_bow"]["tp_g"] = jeu((-80, -280, 40), (-1, -2, 2.5), .9, True) @ arc(.70); T["khar_zuul_bow"]["fp_g"] = jeu((0, 90, -25), (1.13, 3.2, 1.13), .68, True) @ arc(.60)
# the heart floats before the hand
item("khar_zuul_heart", tp=pose("-x", "z", (0, 4.2, 2.6), 0.55), fp=pose("x", "y", (-0.8, 4.2, -2.0), 0.44, ("y", -10)), ground=pose("x", "y", (0, 4, 0), 0.5), fixed=pose("x", "y", (0, 0, 0), 0.85))
# v2.48.0 (tools/v248/armes.py): held like the Lord's sword, the Verdict's hammer, the bow of the three stars
item("peuples_lame", tp=pose("z", "y", (0, 0.4, 1.6), 0.94, ("x", -10)), fp=pose("-z", "y", (2.0, 1.2, 0.5), 0.62, ("x", -14), ("z", 6)), ground=pose("x", "y", (0, 1, 0), 0.5), fixed=pose("x", "y", (0, 0, 0), 0.44, ("z", -45), grip=(0, 12, 0)))
item("lame_des_dragons", tp=pose("z", "y", (0, 0.2, 1.6), 0.98, ("x", -10)), fp=pose("-z", "y", (2.0, 1.0, 0.5), 0.60, ("x", -14), ("z", 6)), ground=pose("x", "y", (0, 1, 0), 0.5), fixed=pose("x", "y", (0, 0, 0), 0.40, ("z", -45), grip=(0, 11, 0)))
item("katana_khar_zuul", tp=pose("-z", "y", (0, 0.4, 1.6), 0.92, ("x", -10)), fp=pose("z", "y", (2.0, 1.2, 0.5), 0.62, ("x", -14), ("z", 6)), ground=pose("x", "y", (0, 1, 0), 0.5), fixed=pose("x", "y", (0, 0, 0), 0.40, ("z", -45), grip=(-1, 13, 0)))
item("soif_ysmera", tp=pose("z", "y", (0, 0.3, 1.6), 0.96, ("x", -10)), fp=pose("-z", "y", (2.0, 1.1, 0.5), 0.60, ("x", -14), ("z", 6)), ground=pose("x", "y", (0, 1, 0), 0.5), fixed=pose("x", "y", (0, 0, 0), 0.40, ("z", -45), grip=(0, 12, 0)))
item("peuples_marteau", tp=pose("z", "y", (0, 0.4, 1.6), 0.84, ("x", -8)), fp=pose("-z", "y", (1.6, 0.6, -3.0), 0.46, ("x", -16), ("y", 24), ("z", 8)), ground=pose("x", "y", (0, 0, 0), 0.5), fixed=pose("x", "y", (0, 0, 0), 0.5, ("z", -45), grip=(0, 8, 0)))
item("marteau_dore", tp=pose("z", "y", (0, 0.4, 1.6), 0.84, ("x", -8)), fp=pose("-z", "y", (1.6, 0.6, -3.0), 0.46, ("x", -16), ("y", 24), ("z", 8)), ground=pose("x", "y", (0, 0, 0), 0.5), fixed=pose("x", "y", (0, 0, 0), 0.5, ("z", -45), grip=(0, 8, 0)))
T["peuples_arc"] = {}
for n, k in (("thalven_geode", 0.46), ("korvath_ingot", 0.50), ("ysmera_sun", 0.40), ("legion_scale", 0.50), ("khar_zuul_meteor", 0.46)):
    item(n, tp=pose("-x", "z", (0, 2.6, 1.6), k, ("x", 10)), fp=pose("x", "y", (-0.6, 4.4, -1.6), k, ("y", 16)), ground=pose("x", "y", (0, 4, 0), k), fixed=pose("x", "y", (0, 0, 0), k * 1.7))


# ------------------------------------------------------------------ carried on the body (v2.38.0, client/SurLeCorps): the body's own space, blocks, y down, the back at +z
def dos(n, blade, face, t, s, grip):
    """The model's y laid along blade, its z along face; its point grip at t (sixteenths)."""
    y = np.array(blade, float); y /= np.linalg.norm(y); z = np.array(face, float); z -= y * (z @ y); z /= np.linalg.norm(z); R = np.stack([np.cross(y, z), y, z], 1)
    M = np.eye(4); M[:3, :3] = R * s; M[:3, 3] = np.array(t, float) / 16 - R @ (np.array(grip, float) / 16) * s; T[n]["dos"] = M


dos("legion_sword", (.60, .80, .02), (0, 0, 1), (-4.6, 0.6, 4.6), .74, (0, 5, 0))           # hilt over the right shoulder, the point by the left calf
dos("korvath_hammer", (.62, -.78, 0), (0, 0, 1), (1.4, 4.6, 7.2), .62, (0, 12, 0))          # its head behind the left shoulder, the haft towards the right hip
dos("khar_zuul_bow", (.45, -.89, 0), (0, 0, -1), (-0.6, 6.0, 5.4), .60, (0, 0, 0))           # across the back, the string outwards
dos("thalven_claw", (.10, 1, .10), (-1, 0, 0), (-5.4, 11.5, 0.5), .62, (0, -3, 0))            # hung at the right hip
for n, t in (("legion_dragon", (5.6, 12, 0.6)), ("ysmera_grimoire", (5.4, 11.5, 0.8)), ("korvath_horn", (5.6, 11, 1.4)), ("ysmera_bracelet", (-5.2, 11, 2.0)), ("khar_zuul_heart", (0, 9.5, 5.2)), ("thalven_astrolabe", (4.0, 11.5, 3.6))):
    dos(n, (0, -1, 0), (0, 0, 1) if n in ("khar_zuul_heart", "thalven_astrolabe") else (1, 0, 0), t, .46, (0, 2, 0))


dos("soif_ysmera", (.60, .80, .02), (0, 0, 1), (-4.6, 0.6, 4.7), .74, (0, 5, 0)); dos("peuples_lame", (.60, .80, .02), (0, 0, 1), (-4.6, 0.6, 4.6), .74, (0, 5, 0)); dos("lame_des_dragons", (.60, .80, .02), (0, 0, 1), (-4.6, 0.6, 4.8), .74, (0, 5, 0)); dos("katana_khar_zuul", (.30, -.75, -.60), (1, 0, 0), (-5.0, 11.0, 1.0), .70, (0, 5, 0))
dos("peuples_marteau", (.62, -.78, 0), (0, 0, 1), (1.4, 4.6, 7.0), .58, (0, 12, 0)); dos("marteau_dore", (.62, -.78, 0), (0, 0, 1), (1.4, 4.6, 7.2), .56, (0, 12, 0))
T["peuples_arc"] = dict(T["khar_zuul_bow"])  # (made on the measures of the other: same grip, same nock)


def write():
    json.dump({n: {k: [round(float(x), 5) for x in M.T.ravel()] for k, M in v.items()} for n, v in T.items()}, open(f"{A}/heritages/mains.json", "w"), separators=(",", ":"))


# ------------------------------------------------------------------ the preview
def H(R=np.eye(3), t=(0, 0, 0)):
    M = np.eye(4); M[:3, :3] = R; M[:3, 3] = t; return M


def box(lo, hi, col):
    x0, y0, z0 = lo; x1, y1, z1 = hi
    F = [[(x0, y0, z0), (x1, y0, z0), (x1, y1, z0), (x0, y1, z0)], [(x0, y0, z1), (x1, y0, z1), (x1, y1, z1), (x0, y1, z1)], [(x0, y0, z0), (x0, y0, z1), (x0, y1, z1), (x0, y1, z0)], [(x1, y0, z0), (x1, y0, z1), (x1, y1, z1), (x1, y1, z0)],
         [(x0, y0, z0), (x1, y0, z0), (x1, y0, z1), (x0, y0, z1)], [(x0, y1, z0), (x1, y1, z0), (x1, y1, z1), (x0, y1, z1)]]
    v = np.array(F, float).reshape(-1, 3); I = np.array([[k * 4, k * 4 + 1, k * 4 + 2, k * 4, k * 4 + 2, k * 4 + 3] for k in range(6)]).reshape(-1, 3)
    return v, np.zeros((len(v), 2)), I, np.array([[list(col) + [1.0]]]), None


PARTS = {"head": ((0, 0, 0), (-4, -8, -4), (4, 0, 4), (.78, .60, .48)), "body": ((0, 0, 0), (-4, 0, -2), (4, 12, 2), (.25, .45, .50)), "right_arm": ((-5, 2, 0), (-3, -2, -2), (1, 10, 2), (.78, .60, .48)), "left_arm": ((5, 2, 0), (-1, -2, -2), (3, 10, 2), (.74, .57, .45)),
         "right_leg": ((-1.9, 12, 0), (-2, 0, -2), (2, 12, 2), (.24, .24, .42)), "left_leg": ((1.9, 12, 0), (-2, 0, -2), (2, 12, 2), (.22, .22, .39))}


def scene(right=None, leftn=None, use=False, suit=None, slots=("helmet", "chestplate", "leggings", "boots"), t=0.0, clip=None, arms=None, worn=()):
    import icon
    from PIL import Image
    W = H(np.diag([1, -1, -1.0]), (0, 1.501, 0)) @ H(np.eye(3) / 16)  # model (sixteenths, y down, facing -z) -> blocks, y up, facing +z
    pose_ = {k: np.eye(3) for k in PARTS}
    pose_["right_arm"] = rot("x", -90 if use else -18 if right else 0); pose_["left_arm"] = rot("x", -90 if use else -18 if leftn else 0)
    if arms: pose_.update(arms)
    out = []; frame = {}
    for k, (pv, lo, hi, col) in PARTS.items():
        M = W @ H(t=pv) @ H(pose_[k]); frame[k] = M; b = box(lo, hi, col); out.append(((np.c_[b[0], np.ones(len(b[0]))] @ M.T)[:, :3],) + b[1:])
    if suit:
        d = json.load(open(f"{A}/heritages/{suit}.json")); col = np.asarray(Image.open(f"{A}/textures/models/armor/heritage_{suit}.png").convert("RGBA"), float) / 255; gl = np.asarray(Image.open(f"{A}/textures/models/armor/heritage_{suit}_glow.png").convert("RGBA"), float) / 255
        for s in slots:
            for b, e in d[s].items():
                q = np.array(e["quads"]); v = q[:, :20].reshape(-1, 5); M = frame[e["part"]] @ H(t=e["pivot"]); I = np.array([[k * 4, k * 4 + 1, k * 4 + 2, k * 4, k * 4 + 2, k * 4 + 3] for k in range(len(q))]).reshape(-1, 3)
                out.append(((np.c_[v[:, :3], np.ones(len(v))] @ M.T)[:, :3], v[:, 3:5], I, col, gl))
    for n in worn:
        m = icon.still(C + n + ".glb", None, 0); M = frame["body"] @ H(np.eye(3) * 16) @ T[n]["dos"]; out.append(((np.c_[m[0], np.ones(len(m[0]))] @ M.T)[:, :3],) + m[1:])
    for n, arm, side in ((right, "right_arm", 1), (leftn, "left_arm", -1)):
        if not n: continue
        k = "tp_use" if use and "tp_use" in T[n] else "tp"; k += "" if side > 0 else "_g"
        M = frame[arm] @ H(np.eye(3) * 16) @ H(rot("x", -90) @ rot("y", 180)) @ H(t=(side / 16, .125, -.625)) @ T[n][k]
        m = icon.still(C + n + ".glb", clip, t); out.append(((np.c_[m[0], np.ones(len(m[0]))] @ M.T)[:, :3],) + m[1:])
    return out


def first(n, use=False, l=None, t=0.0, clip=None):
    """The view of the one who holds it (70 degrees), as points already in perspective."""
    import icon
    out = []
    for m, side in ((n, 1), (l, -1)):
        if not m: continue
        k = "fp_use" if use and "fp_use" in T[m] else "fp"; k += "" if side > 0 else "_g"
        M = H(t=(side * 0.56, -0.52, -0.72)) @ T[m][k]; a = icon.still(C + m + ".glb", clip, t); v = (np.c_[a[0], np.ones(len(a[0]))] @ M.T)[:, :3]; d = np.maximum(0.05, -v[:, 2:3]); f = 1 / math.tan(math.radians(35))
        out.append((np.c_[v[:, 0:1] / d * f, v[:, 1:2] / d * f, 0.3 / d],) + a[1:])
    return out


if __name__ == "__main__":
    write()
    if len(sys.argv) > 2 and sys.argv[1] == "premiere":
        import icon
        from PIL import Image
        L = sys.argv[3].split(","); W, S = 5, 384; o = Image.new("RGB", (S * W, (S * 9 // 16) * ((len(L) + W - 1) // W)), (92, 98, 104))
        for i, n in enumerate(L):
            r, _, l = n.partition("+"); u = r.endswith("!"); r = r.rstrip("!"); im = icon.render(first(r or None, u, l or None, 1.0 if u else 0, "tension" if u and "bow" in r else None), S, 0, 0, span=2 * 16 / 9, center=(0, 0, 0), ss=1); im = im.crop((0, (S - S * 9 // 16) // 2, S, (S + S * 9 // 16) // 2)); o.paste(im, ((i % W) * S, (i // W) * (S * 9 // 16)), im)
        o.save(sys.argv[2], quality=88)
    if len(sys.argv) > 2 and sys.argv[1] == "apercu":
        import icon
        from PIL import Image
        L = sys.argv[3].split(","); use = "use" in sys.argv; S = 300; views = (28, 90, 200); o = Image.new("RGB", (S * len(L), S * len(views)), (92, 98, 104))
        for i, n in enumerate(L):
            r, _, l = n.partition("+"); l, _, su = l.partition("/"); r, _, s2 = r.partition("/")
            sc = scene(r or None, l or None, use, su or s2 or None)
            for j, y in enumerate(views):
                im = icon.render(sc, S, y, 10, span=2.9, center=(0, 1.0, 0), ss=1); o.paste(im, (i * S, j * S), im)
        o.save(sys.argv[2], quality=88)
