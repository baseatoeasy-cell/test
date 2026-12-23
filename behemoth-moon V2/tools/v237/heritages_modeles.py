"""v2.37.0 - the bosses' heritages (ChatGPT's lot "Behemoon-Heritages"): its models, textures and icons brought into the mod.
python3 heritages_modeles.py <lot folder>
 * the five suits: the quads of the whole model, by bone, in the game's own armour space (heritages/<suit>.json), and the two atlases;
 * weapons, relics and materials: the GLB with their clips, textures in 256 colours (the jar is near GitHub's limit);
 * the 35 icons as they came; the item models (icon in the interfaces, the GLB in hand, on the ground and in a frame)."""
import io, json, os, struct, sys
import numpy as np
from PIL import Image
try:
    import oxipng
except ImportError:
    oxipng = None
LOT = sys.argv[1] if len(sys.argv) > 1 else "/home/claude/in_v237/butins/Behemoon-Heritages"
SRC = os.path.join(LOT, "02-Ressources", "assets", "behemothmoon")
A = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "src", "main", "resources", "assets", "behemothmoon")
SUITS = ("thalven", "korvath", "ysmera", "legion", "khar_zuul"); SLOTS = ("helmet", "chestplate", "leggings", "boots")
THREE = ("thalven_claw", "thalven_geode", "korvath_hammer", "korvath_horn", "korvath_ingot", "ysmera_grimoire", "ysmera_bracelet", "ysmera_sun", "legion_sword", "legion_dragon", "legion_scale",
         "khar_zuul_bow", "khar_zuul_heart", "khar_zuul_meteor", "thalven_astrolabe")
# bone -> the part of the game's body it hangs on, and that part's pivot (model space, y down)
BODY = {"armorHead": ("head", 0, 0, 0), "armorBody": ("body", 0, 0, 0), "armorRightArm": ("right_arm", -5, 2, 0), "armorLeftArm": ("left_arm", 5, 2, 0),
        "armorRightLeg": ("right_leg", -1.9, 12, 0), "armorLeftLeg": ("left_leg", 1.9, 12, 0), "armorRightBoot": ("right_leg", -1.9, 12, 0), "armorLeftBoot": ("left_leg", 1.9, 12, 0)}
SLOT = {"armorHead": "helmet", "armorBody": "chestplate", "armorRightArm": "chestplate", "armorLeftArm": "chestplate", "armorRightLeg": "leggings", "armorLeftLeg": "leggings", "armorRightBoot": "boots", "armorLeftBoot": "boots"}


def glb(p):
    b = open(p, "rb").read(); n = struct.unpack("<I", b[12:16])[0]; return json.loads(b[20:20 + n]), b[28 + n:]


def acc(j, b, i):
    a = j["accessors"][i]; v = j["bufferViews"][a["bufferView"]]; o = v.get("byteOffset", 0) + a.get("byteOffset", 0)
    t = {5126: "<f4", 5123: "<u2", 5125: "<u4", 5121: "u1"}[a["componentType"]]; k = {"SCALAR": 1, "VEC2": 2, "VEC3": 3, "VEC4": 4, "MAT4": 16}[a["type"]]
    return np.frombuffer(b, t, a["count"] * k, o).reshape(-1, k)


def small(png):
    """The same picture in 256 colours, its transparent texels kept."""
    im = Image.open(io.BytesIO(png)).convert("RGBA"); a = np.asarray(im)[..., 3]; hole = a < 128
    if len(im.getcolors(1 << 20)) <= 256:
        q = im.convert("RGB").quantize(255, method=0, dither=0)
    else:
        q = im.convert("RGB").quantize(255, method=0, kmeans=3, dither=0)
    px = np.asarray(q).copy(); px[hole] = 255; pal = q.getpalette()[:765]; pal += [0] * (765 - len(pal)) + [0, 0, 0]
    o = Image.fromarray(px, "P"); o.putpalette(pal); f = io.BytesIO(); o.save(f, "PNG", transparency=255); d = f.getvalue()
    return oxipng.optimize_from_memory(d, level=5) if oxipng else d


def suit(s):
    j, b = glb(f"{SRC}/creatures/butin_{s}.glb"); p = j["meshes"][0]["primitives"][0]; at = p["attributes"]; names = [j["nodes"][i]["name"] for i in j["skins"][0]["joints"]]; parent = {}
    for n in j["nodes"]:
        for c in n.get("children", []): parent[j["nodes"][c]["name"]] = n["name"]
    P, N, U, J = (acc(j, b, at[k]) for k in ("POSITION", "NORMAL", "TEXCOORD_0", "JOINTS_0")); I = acc(j, b, p["indices"])[:, 0]
    assert len(P) % 4 == 0 and all((I[k * 6:k * 6 + 6] - k * 4).tolist() == [0, 2, 1, 1, 2, 3] for k in range(len(P) // 4)), s
    out = {}
    pos = {}
    def world(n):  # rest translations only (the rig has no rotation at rest)
        nd = next(x for x in j["nodes"] if x["name"] == n); assert "rotation" not in nd and "scale" not in nd
        t = np.array(nd.get("translation", [0, 0, 0]), float); return t + (world(parent[n]) if n in parent and parent[n].startswith("armor") else 0)
    for n in names: pos[n] = world(n)
    for k in range(len(P) // 4):
        bone = names[int(J[k * 4][0])]; root = bone
        while root not in BODY: root = parent[root]
        part, px, py, pz = BODY[root]; own = bone != root
        # GLB (blocks, y up, facing +z) -> the armour's space (sixteenths, y down, facing -z)
        v = P[k * 4:k * 4 + 4] * np.array([16, -16, -16]) + np.array([0, 24, 0]); n = N[k * 4] * np.array([1, -1, -1])
        o = np.array([px, py, pz], float)
        if own: o = pos[bone] * np.array([16, -16, -16]) + np.array([0, 24, 0])
        v = v - o; q = []
        for i in (1, 0, 2, 3): q += [round(float(x), 3) for x in v[i]] + [round(float(U[k * 4 + i][0]), 5), round(float(U[k * 4 + i][1]), 5)]
        e = out.setdefault(SLOT[root], {}).setdefault(part if not own else bone, {"part": part, "pivot": [round(float(x), 3) for x in (o - np.array([px, py, pz]))], "quads": []})
        e["quads"].append(q + [round(float(x), 3) for x in n])
    # under the plates, a close cloth (the lot left the top of the arms, the hands and the inside of the legs bare): the darkest plain face of each limb, drawn round it
    im = np.asarray(Image.open(f"{SRC}/textures/armor/{s}.png").convert("RGB"), float)
    def cloth(quads):
        best = None
        for q in quads:
            u, v = [q[i * 5 + 3] * 512 for i in range(4)], [q[i * 5 + 4] * 512 for i in range(4)]; a, b, c, d = min(u), max(u), min(v), max(v)
            if b - a < 14 or d - c < 14: continue
            z = im[int(c) + 1:int(d) - 1, int(a) + 1:int(b) - 1].reshape(-1, 3); k = z.mean() + 1.5 * z.std()
            if best is None or k < best[0]: best = (k, a / 512, b / 512, c / 512, d / 512)
        return best[1:]
    for slot, part, y0, y1, g in (("chestplate", "right_arm", -2, 10, .27), ("chestplate", "left_arm", -2, 10, .27), ("leggings", "right_leg", 0, 12, .07), ("leggings", "left_leg", 0, 12, .07), ("boots", "right_leg", 7, 12, .11), ("boots", "left_leg", 7, 12, .11)):
        e = out[slot][part]; a, b, c, d = cloth(out["chestplate"]["right_arm"]["quads"] + out["chestplate"]["left_arm"]["quads"]); x0, x1 = (-3, 1) if part == "right_arm" else (-1, 3) if part == "left_arm" else (-2, 2)
        X0, X1, Y0, Y1, Z0, Z1 = x0 - g, x1 + g, y0 - g, y1 + (g if part.endswith("arm") else .06), -2 - g, 2 + g
        for n, v in (((0, 0, -1), ((X1, Y0, Z0), (X0, Y0, Z0), (X0, Y1, Z0), (X1, Y1, Z0))), ((0, 0, 1), ((X0, Y0, Z1), (X1, Y0, Z1), (X1, Y1, Z1), (X0, Y1, Z1))), ((-1, 0, 0), ((X0, Y0, Z0), (X0, Y0, Z1), (X0, Y1, Z1), (X0, Y1, Z0))),
                     ((1, 0, 0), ((X1, Y0, Z1), (X1, Y0, Z0), (X1, Y1, Z0), (X1, Y1, Z1))), ((0, -1, 0), ((X1, Y0, Z1), (X0, Y0, Z1), (X0, Y0, Z0), (X1, Y0, Z0))), ((0, 1, 0), ((X1, Y1, Z0), (X0, Y1, Z0), (X0, Y1, Z1), (X1, Y1, Z1)))):
            q = []
            for (px, py, pz), (uu, vv) in zip(v, ((b, c), (a, c), (a, d), (b, d))): q += [round(px, 3), round(py, 3), round(pz, 3), round(uu, 5), round(vv, 5)]
            e["quads"].append(q + list(n))
    os.makedirs(f"{A}/heritages", exist_ok=True); json.dump(out, open(f"{A}/heritages/{s}.json", "w"), separators=(",", ":"))
    for g in ("", "_glowmask"):
        open(f"{A}/textures/models/armor/heritage_{s}{'_glow' if g else ''}.png", "wb").write(small(open(f"{SRC}/textures/armor/{s}{g}.png", "rb").read()))
    return {k: {p: len(e["quads"]) for p, e in v.items()} for k, v in out.items()}


def thing(n):
    j, b = glb(f"{SRC}/creatures/butin_{n}.glb"); new = {}
    for im in j["images"]:
        v = j["bufferViews"][im["bufferView"]]; o = v.get("byteOffset", 0); new[im["bufferView"]] = small(b[o:o + v["byteLength"]])
    for a in j.get("animations", []): a["name"] = a["name"].split(".")[-1]
    data = b""
    for i, v in enumerate(j["bufferViews"]):
        o = v.get("byteOffset", 0); d = new.get(i, b[o:o + v["byteLength"]]); data += b"\0" * (-len(data) % 4); v["byteOffset"] = len(data); v["byteLength"] = len(d); data += d
    data += b"\0" * (-len(data) % 4); j["buffers"] = [{"byteLength": len(data)}]; t = json.dumps(j, separators=(",", ":"), ensure_ascii=False).encode(); t += b" " * (-len(t) % 4)
    f = f"{A}/creatures/butin_{n}.glb"; open(f, "wb").write(struct.pack("<III", 0x46546C67, 2, 28 + len(t) + len(data)) + struct.pack("<II", len(t), 0x4E4F534A) + t + struct.pack("<II", len(data), 0x004E4942) + data)
    return os.path.getsize(f)


def items():
    for s in SUITS:
        for k in SLOTS:
            n = f"{s}_{k}"; open(f"{A}/textures/item/{n}.png", "wb").write(open(f"{SRC}/textures/item/{n}.png", "rb").read())
            json.dump({"parent": "minecraft:item/generated", "textures": {"layer0": f"behemothmoon:item/{n}"}}, open(f"{A}/models/item/{n}.json", "w"), indent=2)
    for n in THREE:
        if n == "thalven_astrolabe":
            continue  # (the traveller's own astrolabe keeps its name and icon: see Astrolabe)
        open(f"{A}/textures/item/{n}.png", "wb").write(open(f"{SRC}/textures/item/{n}.png", "rb").read())
        flat = {"parent": "minecraft:item/generated", "textures": {"layer0": f"behemothmoon:item/{n}"}}
        json.dump({"parent": "minecraft:item/generated", "textures": {"particle": f"behemothmoon:item/{n}"}, "loader": "forge:separate_transforms", "gui_light": "front", "base": {"parent": "minecraft:builtin/entity"},
                   "perspectives": {"gui": flat, "fixed": {"parent": "minecraft:builtin/entity"}}}, open(f"{A}/models/item/{n}.json", "w"), indent=2)


if __name__ == "__main__":
    for s in SUITS: print(s, suit(s))
    if "tenues" not in sys.argv: print({n: thing(n) for n in THREE}); items()
