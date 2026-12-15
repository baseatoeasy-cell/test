"""v2.31.0 - the Drake de Vesh's gear (Alexandre, 15/12: armour a little above the selenite, shield, elytra, weapon;
"un joli rendu 3D avec des effets de lumière", good in the inventory and in the hand). Colours of Syrkha's own items
(charcoal scales, crimson membranes, ember crystals, grey stinger).

Writes:
  - the icons (32 px) and their 3D held models (tools/make_moon_items.py's sprites: glowing pixels full-bright);
  - the worn armour's 3D model: the boxes below, packed on a 128x64 atlas, painted (scales, membranes, bone, crystals)
    with an additive glow atlas (cracks, veins, crystals), and the Java layer definitions (client/model/VeshArmorLayers);
  - the elytra's texture (vanilla elytra layout, cut-out membranes between bone fingers) and glow;
  - the shield's texture (vanilla shield layout) and glow.
    python3 tools/vesh/gear.py [--preview out.png]"""
import json, math, os, random, subprocess, sys
import numpy as np
from PIL import Image

TOOLS = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
sys.path.insert(0, TOOLS)
import make_moon_items as mi  # noqa: E402

ROOT = os.path.dirname(TOOLS)
A = os.path.join(ROOT, "src/main/resources/assets/behemothmoon")
JAVA = os.path.join(ROOT, "src/main/java/dev/behemothmoon/client/model/VeshArmorLayers.java")
hx = mi.hexes
mi.RAMP["vesh"] = hx("#140a0c", "#2a1216", "#47191c", "#6b2423", "#963631", "#c65a46")
mi.ACCENT["vesh"] = hx("#2a0507", "#560c10", "#8a1719", "#bf2622", "#e84a33", "#ff9566")
mi.GRIP["vesh"] = hx("#18161a", "#2e2a32", "#48434d", "#68636c", "#8f8a91", "#bdb6b6")
mi.GLOW["vesh"] = hx("#ff6a1e", "#ffd07a")
mi.SHELL["vesh"] = hx("#0d090c", "#1b1418", "#2b2026", "#3e2e35", "#57404a", "#77575f")  # charcoal scales
mi.TRIM["vesh"] = mi.ACCENT["vesh"]                                                      # crimson trims
CRYSTAL = hx("#4a0e06", "#8c240c", "#cc4a16", "#ff7a26", "#ffb24c", "#ffe2a4")
M = "vesh"
G0, G1 = mi.GLOW[M]

# ------------------------------------------------------------------ icons and held models

def helmet():
    s = mi.helmet(M)
    s.part("crest", CRYSTAL, 2.2)
    s.poly("crest", [(13, 6), (15, 0.5), (16.5, 6)])
    s.poly("crest", [(9.5, 8), (9.5, 2.5), (12, 7)])
    s.poly("crest", [(22.5, 8), (22.5, 2.5), (20, 7)])
    s.part("horn", mi.GRIP[M], 1.8)
    s.poly("horn", [(6, 13), (2, 9), (3, 15)])
    s.poly("horn", [(26, 13), (30, 9), (29, 15)])
    s.glow_px([(15, 2), (15, 3), (15, 4), (10, 4), (10, 5), (22, 4), (22, 5)], G1)
    return s


def chestplate():
    s = mi.chestplate(M)
    s.part("membrane", mi.ACCENT[M], 1.4)
    s.poly("membrane", [(9, 17), (14, 17), (14, 26), (11, 24), (9, 26)])
    s.poly("membrane", [(18, 17), (23, 17), (23, 26), (21, 24), (18, 26)])
    s.part("spike", CRYSTAL, 2.0)
    s.poly("spike", [(3, 7), (1, 2), (6, 6)])
    s.poly("spike", [(29, 7), (31, 2), (26, 6)])
    s.glow_px([(11, 20), (11, 22), (20, 20), (20, 22), (2, 3), (29, 3)], G0)
    return s


def leggings():
    s = mi.leggings(M)
    s.part("membrane", mi.ACCENT[M], 1.4)
    s.poly("membrane", [(12, 9), (20, 9), (19, 16), (16, 14), (13, 16)])
    s.glow_px([(16, 11), (16, 12)], G1)
    return s


def boots():
    s = mi.boots(M)
    s.part("talon", mi.GRIP[M], 1.8)
    s.poly("talon", [(3, 28), (0.5, 30), (5, 29)])
    s.poly("talon", [(16, 28), (13.5, 30), (18, 29)])
    return s


def glaive():
    s = mi.Sprite()
    s.part("shaft", mi.GRIP[M], 1.6)
    s.line("shaft", (3.5, 29.5), (21, 12), 2.0)
    s.part("band", mi.RAMP[M], 2.2)
    for t in (0.12, 0.42, 0.72):
        x, y = 3.5 + (21 - 3.5) * t, 29.5 + (12 - 29.5) * t
        s.line("band", (x - 0.9, y + 0.9), (x + 0.9, y - 0.9), 2.6)
    s.part("blade", mi.GRIP[M], 1.2)   # the stinger: a hooked grey blade
    s.poly("blade", [(18.5, 13), (21, 8), (24.5, 4), (29, 1.5), (30.5, 3), (28, 6.5), (27.5, 10), (25.5, 14.5), (22.5, 15.5)])
    s.part("hook", mi.ACCENT[M], 1.4)
    s.poly("hook", [(25.5, 14.5), (27.5, 10), (29.5, 12.5), (28, 16.5)])
    s.part("crystal", CRYSTAL, 2.4)
    s.disc("crystal", (20.5, 13.5), 2.0)
    s.glow_px([(20, 13), (21, 13), (20, 14), (21, 14)], G1)
    s.glow_px([(22, 11), (23, 9), (25, 7), (27, 5), (29, 3)], G0)  # the venom line along the edge
    return s


def elytra():
    s = mi.Sprite()
    s.part("membrane", mi.ACCENT[M], 1.0)
    s.poly("membrane", [(15, 3), (6, 5), (2, 12), (3, 22), (6, 18), (8, 26), (10, 20), (13, 28), (15, 18)])
    s.poly("membrane", [(17, 3), (26, 5), (30, 12), (29, 22), (26, 18), (24, 26), (22, 20), (19, 28), (17, 18)])
    s.part("bone", mi.GRIP[M], 1.6)
    for a, b in (((15, 3), (3, 21)), ((15, 4), (8, 25)), ((15, 5), (13, 27)), ((17, 3), (29, 21)), ((17, 4), (24, 25)), ((17, 5), (19, 27))):
        s.line("bone", a, b, 1.0)
    s.part("joint", CRYSTAL, 2.0)
    s.disc("joint", (15, 4), 1.4)
    s.disc("joint", (17, 4), 1.4)
    s.glow_px([(15, 4), (16, 4), (17, 4)], G1)
    s.glow_px([(9, 12), (5, 14), (11, 18), (23, 12), (27, 14), (21, 18)], G0)
    return s


def shield_icon():
    s = mi.Sprite()
    s.part("plate", mi.SHELL[M], 1.0)
    s.poly("plate", [(6, 3), (26, 3), (27, 18), (16, 30), (5, 18)])
    s.part("membrane", mi.ACCENT[M], 1.3)
    s.poly("membrane", [(11, 7), (21, 7), (21, 18), (16, 24), (11, 18)])
    s.part("boss", CRYSTAL, 2.2)
    s.disc("boss", (16, 14), 2.6)
    s.glow_px([(15, 13), (16, 13), (15, 14), (16, 14), (17, 14)], G1)
    return s


ICONS = {"vesh_helmet": (helmet, False), "vesh_chestplate": (chestplate, False), "vesh_leggings": (leggings, False),
         "vesh_boots": (boots, False), "vesh_glaive": (glaive, True), "vesh_elytra": (elytra, False), "vesh_shield": (shield_icon, False)}

# ------------------------------------------------------------------ the worn armour: boxes, atlas, glow, Java

PIVOT = {"head": (0, 0, 0), "hat": (0, 0, 0), "body": (0, 0, 0), "right_arm": (-5, 2, 0), "left_arm": (5, 2, 0),
         "right_leg": (-1.9, 12, 0), "left_leg": (1.9, 12, 0)}
# (part, child or None, child pose (x, y, z, rx, ry, rz), box (x, y, z, w, h, d), inflate, material)
OUTER, INNER = [], []


def box(lst, part, xyz, whd, infl, mat, child=None, pose=None):
    lst.append((part, child, pose, tuple(xyz) + tuple(whd), infl, mat))


# helmet: a scaled shell, a brow ridge, cheek guards, three crest crystals swept back, two horns
box(OUTER, "head", (-4, -8, -4), (8, 8, 8), 1.0, "scale")
box(OUTER, "head", (-4.5, -6.9, -5.4), (9, 2, 1), 0.1, "dark")
box(OUTER, "head", (-3, -5.2, -5.25), (6, 1, 1), 0.0, "crystal")   # the visor's ember slit
box(OUTER, "head", (-5.4, -4.2, -3), (1, 4, 5), 0.05, "scale")
box(OUTER, "head", (4.4, -4.2, -3), (1, 4, 5), 0.05, "scale")
for i, (z, h) in enumerate(((-2.6, 3), (0.2, 4), (3.0, 3))):
    box(OUTER, "head", (-0.5, -h, -0.5), (1, h, 1), 0.0, "crystal", f"crest_{i}", (0, -9.0, z, -0.45, 0, 0))
box(OUTER, "head", (-0.5, -0.5, 0), (1, 1, 5), 0.0, "bone", "horn_right", (-4.4, -7.6, -0.5, 0.55, 0, 0))
box(OUTER, "head", (-0.5, -0.5, 0), (1, 1, 5), 0.0, "bone", "horn_left", (4.4, -7.6, -0.5, 0.55, 0, 0))
# chestplate: shell, the chest's ember crystal in a frame, ribs, a spine of crystals, folded membranes on the back
box(OUTER, "body", (-4, 0, -2), (8, 12, 4), 1.01, "scale")
box(OUTER, "body", (-2.5, 1.4, -3.4), (5, 4, 1), 0.0, "dark")
box(OUTER, "body", (-1.5, 2, -4.1), (3, 3, 1), 0.05, "crystal")
box(OUTER, "body", (-3.5, 6.6, -3.3), (7, 1, 1), 0.0, "bone")
box(OUTER, "body", (-3, 8.6, -3.3), (6, 1, 1), 0.0, "bone")
box(OUTER, "body", (-0.5, 0.5, 2.9), (1, 10, 1), 0.0, "bone")
for i, y in enumerate((1.5, 4.5, 7.5)):
    box(OUTER, "body", (-0.5, -2, -0.5), (1, 2, 1), 0.0, "crystal", f"spine_{i}", (0, y, 3.9, -0.6, 0, 0))
box(OUTER, "body", (0, 0, -0.5), (5, 8, 1), 0.0, "membrane", "wing_left", (0.8, 0.6, 3.4, 0, 0.5, 0))
box(OUTER, "body", (-5, 0, -0.5), (5, 8, 1), 0.0, "membrane", "wing_right", (-0.8, 0.6, 3.4, 0, -0.5, 0))
# arms: shells, pauldrons with a membrane flap and a crystal spike, bracers with a stinger spur
for side, sx in (("right", -1), ("left", 1)):
    p = side + "_arm"
    box(OUTER, p, (-3 if side == "right" else -1, -2, -2), (4, 12, 4), 1.0, "scale")
    box(OUTER, p, (-5 if side == "right" else 0, -3.4, -3), (5, 3, 6), 0.1, "dark")
    box(OUTER, p, (-5.7 if side == "right" else 4.7, -1.2, -2.5), (1, 4, 5), 0.0, "membrane")
    box(OUTER, p, (-0.5, -3, -0.5), (1, 3, 1), 0.0, "crystal", side + "_spike", (2.6 * sx, -3.6, 0, 0, 0, 0.35 * sx))
    box(OUTER, p, (-3 if side == "right" else -1, 6, -2), (4, 3, 4), 1.3, "scale")
    box(OUTER, p, (-0.5, -0.5, 0), (1, 1, 3), 0.0, "bone", side + "_spur", (3.4 * sx - (1 if side == "right" else -1) * 0.0, 7.5, 1.4, -0.35, 0, 0))
# boots: shells, a talon cap, a heel spur, an ember at the ankle
for side, infl in (("right", 1.0), ("left", 1.06)):
    p = side + "_leg"
    box(OUTER, p, (-2, 6, -2), (4, 6, 4), infl, "scale")
    box(OUTER, p, (-2, 10.6, -4.6), (4, 2, 2), 0.15 + (infl - 1), "bone")
    box(OUTER, p, (-0.5, 9.4, 2.6), (1, 2, 2), 0.0 + (infl - 1), "bone")
    box(OUTER, p, (-0.5, 7.2, -3.4), (1, 1, 1), 0.05 + (infl - 1), "crystal")
# leggings: a belt with an ember buckle and a membrane tasset, leg shells with knee plates and side membranes
box(INNER, "body", (-4, 6, -2), (8, 6, 4), 0.6, "scale")
box(INNER, "body", (-1, 6.6, -3.1), (2, 2, 1), 0.1, "crystal")
box(INNER, "body", (-2.5, 8.4, -3.0), (5, 5, 1), 0.0, "membrane")
for side, infl, sx in (("right", 0.5, -1), ("left", 0.56, 1)):
    p = side + "_leg"
    box(INNER, p, (-2, 0, -2), (4, 12, 4), infl, "scale")
    box(INNER, p, (-2, 3.5, -3.3), (4, 3, 1), 0.2 + (infl - 0.5), "dark")
    box(INNER, p, (-3.3 if side == "right" else 2.3, 0.6, -2), (1, 5, 4), 0.05 + (infl - 0.5), "membrane")


def pack(boxes, W=128, H=64):
    """Shelf packing of the box UV regions (2(d+w) x (d+h))."""
    out, x, y, row = [], 0, 0, 0
    order = sorted(range(len(boxes)), key=lambda i: -(boxes[i][3][5] + boxes[i][3][4]))
    uv = {}
    for i in order:
        bx = boxes[i][3]
        w, h, d = int(math.ceil(bx[3])), int(math.ceil(bx[4])), int(math.ceil(bx[5]))
        rw, rh = 2 * (d + w), d + h
        if x + rw > W:
            x, y, row = 0, y + row, 0
        if y + rh > H:
            raise SystemExit("atlas full")
        uv[i] = (x, y)
        x += rw
        row = max(row, rh)
    return [uv[i] for i in range(len(boxes))]


def faces(u, v, w, h, d):
    """The six face rectangles of a box at texOffs(u, v): name -> (x0, y0, x1, y1)."""
    return {"top": (u + d, v, u + d + w, v + d), "bottom": (u + d + w, v, u + 2 * w + d, v + d),
            "right": (u, v + d, u + d, v + d + h), "front": (u + d, v + d, u + d + w, v + d + h),
            "left": (u + d + w, v + d, u + 2 * d + w, v + d + h), "back": (u + 2 * d + w, v + d, u + 2 * d + 2 * w, v + d + h)}


def c8(col):
    return tuple(int(max(0, min(1, c)) * 255) for c in col)


def paint(boxes, uvs, W=128, H=64, seed=3):
    rng = random.Random(seed)
    im = np.zeros((H, W, 4), np.uint8)
    gl = np.zeros((H, W, 4), np.uint8)
    gl[..., 3] = 255
    for (part, child, pose, bx, infl, mat), (u, v) in zip(boxes, uvs):
        w, h, d = (int(math.ceil(q)) for q in bx[3:])
        for fname, (x0, y0, x1, y1) in faces(u, v, w, h, d).items():
            fw, fh = x1 - x0, y1 - y0
            for yy in range(y0, y1):
                for xx in range(x0, x1):
                    i, j = xx - x0, yy - y0          # i across, j down the face
                    t = j / max(1, fh - 1)
                    edge = i == 0 or j == 0 or i == fw - 1 or j == fh - 1
                    if mat in ("scale", "dark"):
                        R = mi.SHELL[M]
                        # overlapping scales: a lit upper rim every other row, staggered
                        row, off = j // 2, (j // 2) % 2
                        lit = j % 2 == 0 and (i + off) % 3 != 2
                        k = 3 if lit else 2
                        if mat == "dark":
                            k -= 1
                        if fname == "top":
                            k = min(5, k + 1)
                        if rng.random() < 0.08:
                            k = max(0, k - 1)
                        col = R[min(5, k + 1)] if lit and mat == "scale" else R[k]
                        if edge and mat == "scale" and fname in ("front", "back", "left", "right"):
                            col = mi.ACCENT[M][2 if (i + j) % 2 else 3]   # the crimson trim of each plate
                        im[yy, xx] = c8(col) + (255,)
                        # ember cracks: a few short runs, more on the fronts
                        if mat == "scale" and not edge and rng.random() < (0.05 if fname in ("front", "back") else 0.025):
                            im[yy, xx] = c8(G0 * 0.85) + (255,)
                            gl[yy, xx, :3] = c8(G0 * 0.8)
                    elif mat == "membrane":
                        R = mi.ACCENT[M]
                        vein = (i % 3 == 1) and fname in ("front", "back", "left", "right")
                        k = 1 if vein else (3 if 0.2 < t < 0.8 else 2)
                        if edge:
                            k = 0
                        im[yy, xx] = c8(R[k]) + (255,)
                        if vein and not edge:
                            gl[yy, xx, :3] = c8(np.array(G0) * 0.35)
                    elif mat == "bone":
                        R = mi.GRIP[M]
                        k = 4 if j == 0 else 3 if (i + j) % 4 else 2
                        if edge and j:
                            k = 2
                        im[yy, xx] = c8(R[k]) + (255,)
                    else:  # crystal: hot core, darker rims, all of it glowing
                        k = 5 if (0 < i < fw - 1 and 0 < j < fh - 1) else 3
                        if fh > 2 and j == 0:
                            k = 5
                        im[yy, xx] = c8(CRYSTAL[k]) + (255,)
                        gl[yy, xx, :3] = c8(CRYSTAL[min(5, k)] if k == 5 else np.array(G0))
    return Image.fromarray(im, "RGBA"), Image.fromarray(gl, "RGBA")


def java(outer, ou, inner, iu):
    def mesh(name, boxes, uvs, tw, th):
        lines = [f"    public static LayerDefinition {name}() {{", "        MeshDefinition mesh = new MeshDefinition();", "        PartDefinition root = mesh.getRoot();"]
        for p in ("head", "hat", "body", "right_arm", "left_arm", "right_leg", "left_leg"):
            own = [(b, uv) for b, uv in zip(boxes, uvs) if b[0] == p and b[1] is None]
            cubes = "".join(f"\n                .texOffs({uv[0]}, {uv[1]}).addBox({b[3][0]}F, {b[3][1]}F, {b[3][2]}F, {b[3][3]}F, {b[3][4]}F, {b[3][5]}F, new CubeDeformation({round(b[4], 3)}F))" for b, uv in own)
            px, py, pz = PIVOT[p]
            lines.append(f"        PartDefinition p_{p} = root.addOrReplaceChild(\"{p}\", CubeListBuilder.create(){cubes},")
            lines.append(f"                PartPose.offset({px}F, {py}F, {pz}F));")
            for b, uv in zip(boxes, uvs):
                if b[0] == p and b[1] is not None:
                    ox, oy, oz, rx, ry, rz = b[2]
                    lines.append(f"        p_{p}.addOrReplaceChild(\"{b[1]}\", CubeListBuilder.create().texOffs({uv[0]}, {uv[1]})"
                                 f".addBox({b[3][0]}F, {b[3][1]}F, {b[3][2]}F, {b[3][3]}F, {b[3][4]}F, {b[3][5]}F, new CubeDeformation({round(b[4], 3)}F)),")
                    lines.append(f"                PartPose.offsetAndRotation({ox}F, {oy}F, {oz}F, {rx}F, {ry}F, {rz}F));")
        lines.append(f"        return LayerDefinition.create(mesh, {tw}, {th});")
        lines.append("    }")
        return "\n".join(lines)
    src = ("package dev.behemothmoon.client.model;\n\n"
           "import net.minecraft.client.model.geom.PartPose;\nimport net.minecraft.client.model.geom.builders.CubeDeformation;\n"
           "import net.minecraft.client.model.geom.builders.CubeListBuilder;\nimport net.minecraft.client.model.geom.builders.LayerDefinition;\n"
           "import net.minecraft.client.model.geom.builders.MeshDefinition;\nimport net.minecraft.client.model.geom.builders.PartDefinition;\n\n"
           "/** v2.31.0 - the Drake de Vesh's armour, worn (generated by tools/vesh/gear.py: do not edit by hand). */\n"
           "public final class VeshArmorLayers {\n\n    private VeshArmorLayers() {\n    }\n\n"
           + mesh("outer", outer, ou, 128, 64) + "\n\n" + mesh("inner", inner, iu, 128, 64) + "\n}\n")
    open(JAVA, "w").write(src)

# ------------------------------------------------------------------ elytra and shield (vanilla layouts)

def wing_texture():
    W, H = 64, 32
    im = np.zeros((H, W, 4), np.uint8)
    gl = np.zeros((H, W, 4), np.uint8); gl[..., 3] = 255
    R, B = mi.ACCENT[M], mi.GRIP[M]
    # the wing box at texOffs(22, 0): 10 x 20 x 2 -> front (24, 2) 10x20, back (36, 2) 10x20, sides (22, 2) and (34, 2) 2x20,
    # top (24, 0) and bottom (34, 0) 10x2
    def membrane(x0, y0, flip):
        for j in range(20):
            for i in range(10):
                ii = 9 - i if flip else i     # ii: 0 at the body, 9 at the tip
                # three bone fingers from the shoulder (top, near the body) to the trailing edge
                fingers = [abs(ii - (1 + j * 0.42)) < 0.6, abs(ii - (2 + j * 0.3)) < 0.6 and j > 3, abs(ii - (1 + j * 0.12)) < 0.6 and j > 6]
                scallop = j > 13 and (ii % 4 in (2, 3)) and j > 13 + (ii % 4)
                x, y = x0 + i, y0 + j
                if scallop:
                    continue  # cut-out between the finger tips
                if j == 0 or any(fingers):
                    im[y, x] = c8(B[3 if j else 4]) + (255,)
                else:
                    k = 3 if (ii + j) % 5 else 2
                    if j > 15:
                        k = 2
                    im[y, x] = c8(R[k]) + (255,)
                    if (ii * 7 + j * 3) % 11 == 0:
                        gl[y, x, :3] = c8(np.array(G0) * 0.5)
        # the crystal at the shoulder joint
        for (i, j) in ((0, 0), (1, 0), (0, 1), (1, 1)):
            x = x0 + (9 - i if flip else i); y = y0 + j
            im[y, x] = c8(CRYSTAL[5]) + (255,); gl[y, x, :3] = c8(CRYSTAL[5])
    membrane(24, 2, False)
    membrane(36, 2, True)
    for x0 in (22, 34):
        for j in range(20):
            for i in range(2):
                im[2 + j, x0 + i] = c8(B[2]) + (255,)
    for x0 in (24, 34):
        for i in range(10):
            for j in range(2):
                im[j, x0 + i] = c8(B[3]) + (255,)
    return Image.fromarray(im, "RGBA"), Image.fromarray(gl, "RGBA")


def shield_texture():
    W = H = 64
    im = np.zeros((H, W, 4), np.uint8)
    gl = np.zeros((H, W, 4), np.uint8); gl[..., 3] = 255
    R, MEMB, B = mi.SHELL[M], mi.ACCENT[M], mi.GRIP[M]
    rng = random.Random(11)
    # plate: texOffs(0, 0), 12 x 22 x 1 -> front (1, 1) 12x22, back (14, 1), sides (0, 1) (13, 1) 1x22, top (1, 0), bottom (13, 0)
    for j in range(22):
        for i in range(12):
            x, y = 1 + i, 1 + j
            rim = i in (0, 11) or j in (0, 21)
            cx, cy = (i - 5.5) / 6.0, (j - 9.5) / 11.0
            inner = abs(cx) < 0.62 - max(0, cy) * 0.5 and -0.7 < cy < 0.75
            if rim:
                im[y, x] = c8(B[3 if (i + j) % 2 else 4]) + (255,)
            elif inner:
                k = 2 if i % 3 == 1 else 3
                im[y, x] = c8(MEMB[k]) + (255,)
                if i % 3 == 1:
                    gl[y, x, :3] = c8(np.array(G0) * 0.4)
            else:
                k = 3 if (j % 2 == 0 and (i + (j // 2) % 2) % 3 != 2) else 2
                im[y, x] = c8(R[k]) + (255,)
                if rng.random() < 0.05:
                    im[y, x] = c8(G0 * 0.85) + (255,); gl[y, x, :3] = c8(np.array(G0) * 0.8)
            if (i - 5.5) ** 2 + (j - 8.5) ** 2 < 4.2:   # the ember boss
                im[y, x] = c8(CRYSTAL[5 if (i - 5.5) ** 2 + (j - 8.5) ** 2 < 1.6 else 3]) + (255,)
                gl[y, x, :3] = c8(CRYSTAL[5])
            im[y, 14 + i] = c8(R[1]) + (255,)   # the back
    for j in range(22):
        im[1 + j, 0] = im[1 + j, 13] = c8(B[2]) + (255,)
    for i in range(12):
        im[0, 1 + i] = im[0, 13 + i] = c8(B[3]) + (255,)
    # handle: texOffs(26, 0), 2 x 6 x 6
    for y in range(0, 12):
        for x in range(26, 42):
            im[y, x] = c8(B[2 if (x + y) % 3 else 1]) + (255,)
    return Image.fromarray(im, "RGBA"), Image.fromarray(gl, "RGBA")


def recolour_layer(src, dst):
    """The flat fallback armour layers (when the 3D model cannot be built): the selenite's, in the Vesh scales."""
    im = Image.open(src).convert("RGBA")
    a = np.array(im).astype(float) / 255
    lum = a[..., :3].mean(-1)
    R = mi.RAMP[M]
    idx = np.clip((lum * 6).astype(int), 0, 5)
    out = np.zeros_like(a)
    for k in range(6):
        out[idx == k, :3] = R[k]
    out[..., 3] = a[..., 3]
    Image.fromarray((out * 255).astype(np.uint8), "RGBA").save(dst)


D = os.path.join(ROOT, "src/main/resources/data/behemothmoon")


def recipes():
    """The gear is made from the selenite pieces (and the elytra) with the drake's materials (Alexandre's choice)."""
    K = {"E": "behemothmoon:ecaille_de_vesh", "M": "behemothmoon:syrkha_membrane", "C": "behemothmoon:syrkha_crystal",
         "D": "behemothmoon:syrkha_stinger"}
    R = {"vesh_helmet": (["ECE", "ESE"], {"S": "behemothmoon:selenite_helmet"}),
         "vesh_chestplate": (["MCM", "ESE", "MEM"], {"S": "behemothmoon:selenite_chestplate"}),
         "vesh_leggings": (["MEM", "MSM", "E E"], {"S": "behemothmoon:selenite_leggings"}),
         "vesh_boots": (["M M", "ESE"], {"S": "behemothmoon:selenite_boots"}),
         "vesh_glaive": (["  D", " C ", "S  "], {"S": "behemothmoon:selenite_sword"}),
         "vesh_shield": (["MEM", "MCM", " E "], {}),
         "vesh_elytra": (["MCM", "MLM", "M M"], {"L": "minecraft:elytra"})}
    for name, (pat, extra) in R.items():
        keys = dict(K, **extra)
        used = {c for row in pat for c in row if c != " "}
        json.dump({"type": "minecraft:crafting_shaped", "category": "equipment", "pattern": pat,
                   "key": {c: {"item": keys[c]} for c in sorted(used)}, "result": {"item": "behemothmoon:" + name}},
                  open(os.path.join(D, "recipes", name + ".json"), "w"), indent=2)
    # the drake's scales: 3 to 6 (the armour asks for 12 of them)
    p = os.path.join(D, "loot_tables/entities/drake_de_vesh.json")
    lt = json.load(open(p))
    for pool in lt["pools"]:
        for e in pool["entries"]:
            if e.get("name") == "behemothmoon:ecaille_de_vesh":
                for f in e.get("functions", []):
                    if f.get("function") == "minecraft:set_count":
                        f["count"] = {"type": "minecraft:uniform", "min": 3, "max": 6}
    json.dump(lt, open(p, "w"), indent=2)


def main(preview=None):
    recipes()
    rows = []
    for name, (f, held) in ICONS.items():
        s = f()
        rgba = s.save(name)
        mi.write(name, s, rgba, held)
        rows.append((name, rgba))
    # the glaive is a long weapon: a little larger in the hand
    p = os.path.join(A, "models/item/vesh_glaive.json")
    g = json.load(open(p))
    for k in ("thirdperson_righthand", "thirdperson_lefthand"):
        g["display"][k]["scale"] = [1.05, 1.05, 1.05]
    json.dump(g, open(p, "w"), separators=(",", ":"))
    ou, iu = pack(OUTER), pack(INNER)
    T = os.path.join(A, "textures/models/armor")
    for name, boxes, uvs, seed in (("vesh_outer", OUTER, ou, 3), ("vesh_inner", INNER, iu, 5)):
        im, gl = paint(boxes, uvs, seed=seed)
        im.save(os.path.join(T, name + ".png")); gl.save(os.path.join(T, name + "_glow.png"))
    recolour_layer(os.path.join(T, "selenite_layer_1.png"), os.path.join(T, "vesh_layer_1.png"))
    recolour_layer(os.path.join(T, "selenite_layer_2.png"), os.path.join(T, "vesh_layer_2.png"))
    java(OUTER, ou, INNER, iu)
    E = os.path.join(A, "textures/entity")
    os.makedirs(E, exist_ok=True)
    im, gl = wing_texture(); im.save(os.path.join(E, "vesh_elytra.png")); gl.save(os.path.join(E, "vesh_elytra_glow.png"))
    im, gl = shield_texture(); im.save(os.path.join(E, "vesh_shield.png")); gl.save(os.path.join(E, "vesh_shield_glow.png"))
    # the shield's item model: drawn by its own renderer (builtin/entity), with the vanilla shield's hands
    disp = {"thirdperson_righthand": {"rotation": [0, 90, 0], "translation": [10, 6, -4], "scale": [1, 1, 1]},
            "thirdperson_lefthand": {"rotation": [0, 90, 0], "translation": [10, 6, 12], "scale": [1, 1, 1]},
            "firstperson_righthand": {"rotation": [0, 180, 5], "translation": [-10, 2, -10], "scale": [1.25, 1.25, 1.25]},
            "firstperson_lefthand": {"rotation": [0, 180, 5], "translation": [10, 0, -10], "scale": [1.25, 1.25, 1.25]},
            "gui": {"rotation": [15, -25, -5], "translation": [2, 3, 0], "scale": [0.65, 0.65, 0.65]},
            "fixed": {"rotation": [0, 180, 0], "translation": [-4.5, 4.5, -5], "scale": [0.55, 0.55, 0.55]},
            "ground": {"rotation": [0, 0, 0], "translation": [2, 4, 2], "scale": [0.25, 0.25, 0.25]}}
    block = {"thirdperson_righthand": {"rotation": [45, 135, 0], "translation": [3.51, 11, -2], "scale": [1, 1, 1]},
             "thirdperson_lefthand": {"rotation": [45, 135, 0], "translation": [13.51, 3, 5], "scale": [1, 1, 1]},
             "firstperson_righthand": {"rotation": [0, 180, -5], "translation": [-15, 5, -11], "scale": [1.25, 1.25, 1.25]},
             "firstperson_lefthand": {"rotation": [0, 180, -5], "translation": [5, 5, -11], "scale": [1.25, 1.25, 1.25]},
             "gui": {"rotation": [15, -25, -5], "translation": [2, 3, 0], "scale": [0.65, 0.65, 0.65]}}
    MI = os.path.join(A, "models/item")
    json.dump({"parent": "builtin/entity", "gui_light": "front", "textures": {"particle": "behemothmoon:item/vesh_shield"}, "display": disp,
               "overrides": [{"predicate": {"blocking": 1}, "model": "behemothmoon:item/vesh_shield_blocking"}]}, open(os.path.join(MI, "vesh_shield.json"), "w"), indent=1)
    json.dump({"parent": "builtin/entity", "gui_light": "front", "textures": {"particle": "behemothmoon:item/vesh_shield"}, "display": block},
              open(os.path.join(MI, "vesh_shield_blocking.json"), "w"), indent=1)
    print("vesh gear:", len(ICONS), "icons;", len(OUTER), "+", len(INNER), "armour boxes")
    if preview:
        S = 6
        sheet = Image.new("RGBA", (len(rows) * (32 * S + 8), 32 * S + 8), (38, 38, 46, 255))
        for i, (n, rgba) in enumerate(rows):
            im = Image.fromarray((np.clip(rgba, 0, 1) * 255).astype(np.uint8), "RGBA").resize((32 * S, 32 * S), Image.NEAREST)
            sheet.alpha_composite(im, (i * (32 * S + 8) + 4, 4))
        sheet.save(preview)


if __name__ == "__main__":
    main(sys.argv[sys.argv.index("--preview") + 1] if "--preview" in sys.argv else None)
