"""v2.36.0 - the Crescent's people (ChatGPT's lot "Les escales du Croissant", 22/12): models made lighter, the six stations cut from
his set, sounds, icons, recipes, the counter's screen. Source folder: /home/claude/in_v236/croissant/Croissant-Claude/Ressources
(skipped when it is not there)."""
import json, math, os, struct, subprocess, sys
import numpy as np
import cairocffi as cairo
from PIL import Image
HERE = os.path.dirname(os.path.abspath(__file__)); sys.path[:0] = [os.path.join(HERE, "..", "glb"), HERE]
import icon, slim
from chef_butin import w
RES = os.path.join(HERE, "..", "..", "src", "main", "resources"); A = os.path.join(RES, "assets", "behemothmoon"); D = os.path.join(RES, "data", "behemothmoon"); C = os.path.join(A, "creatures") + "/"; M = "behemothmoon"
SRC = "/home/claude/in_v236/croissant/Croissant-Claude/Ressources/"
POSTES = {"table_des_cartes": "tracer", "marmite_des_escales": "mijoter", "table_du_voilier": "coudre", "etendoir_du_croissant": "suspendre", "treuil_du_croissant": "hisser", "table_des_ballots": "sangler"}


# ------------------------------------------------------------------ models
def pieces(v, I):
    key = {}; ids = np.array([key.setdefault(tuple(np.round(p, 3)), len(key)) for p in v]); par = list(range(len(key)))
    def f(a):
        while par[a] != a: par[a] = par[par[a]]; a = par[a]
        return a
    for t in I:
        a, b, c = ids[t]; par[f(b)] = f(a); par[f(c)] = f(a)
    g = np.array([f(ids[t[0]]) for t in I]); return [np.where(g == k)[0] for k in np.unique(g)]


def fixe(src, dst, keep=lambda lo, hi: True, extra=None):
    """The station as it stands (clip "installation"), without its bones; keep(lo, hi) sorts its pieces, extra moves some again."""
    j, b = slim.load(src); p = j["meshes"][0]["primitives"][0]; v, uv, I, _, _ = icon.still(src, "installation", 0); n0 = slim.acc(j, b, p["attributes"]["NORMAL"]).astype(float)
    P, N, U, T = [], [], [], []
    def add(tris, by=(0, 0, 0)):
        for t in tris:
            q = v[I[t]]; n = np.cross(q[1] - q[0], q[2] - q[0]); l = np.linalg.norm(n); n = n / l if l > 1e-12 else n0[I[t][0]]
            T.append([len(P), len(P) + 1, len(P) + 2])
            for k in range(3): P.append(q[k] + by); N.append(n); U.append(uv[I[t][k]])
    for t in pieces(v, I):
        q = v[I[t]].reshape(-1, 3); lo, hi = q.min(0), q.max(0)
        if keep(lo, hi): add(t)
        if extra and extra(lo, hi) is not None: add(t, extra(lo, hi))
    V = np.concatenate([np.round(np.array(P), 5), np.round(np.array(N), 4), np.array(U)], 1).astype("<f4"); V, inv = np.unique(V, axis=0, return_inverse=True); out = bytearray(); views, accs = [], []
    def put(a, typ, ct, mm=False):
        views.append({"buffer": 0, "byteOffset": len(out), "byteLength": a.nbytes}); out.extend(a.tobytes()); out.extend(b"\0" * (-len(out) % 4)); x = {"bufferView": len(views) - 1, "componentType": ct, "count": len(a), "type": typ}
        if mm: x["min"], x["max"] = a.min(0).tolist(), a.max(0).tolist()
        accs.append(x); return len(accs) - 1
    at = {"POSITION": put(V[:, :3].copy(), "VEC3", 5126, True), "NORMAL": put(V[:, 3:6].copy(), "VEC3", 5126), "TEXCOORD_0": put(V[:, 6:8].copy(), "VEC2", 5126)}; ix = put(inv.reshape(-1).astype("<u2")[np.array(T).reshape(-1)], "SCALAR", 5123); im = []
    for raw in slim.images(src):
        views.append({"buffer": 0, "byteOffset": len(out), "byteLength": len(raw)}); out.extend(raw); out.extend(b"\0" * (-len(out) % 4)); im.append({"bufferView": len(views) - 1, "mimeType": "image/png"})
    g = {"asset": {"version": "2.0"}, "scene": 0, "scenes": [{"nodes": [0]}], "nodes": [{"name": "poste", "mesh": 0}], "meshes": [{"primitives": [{"attributes": at, "indices": ix, "material": 0}]}], "materials": [j["materials"][p["material"]]],
         "textures": [{"source": i} for i in range(len(im))], "images": im, "bufferViews": views, "accessors": accs, "buffers": [{"byteLength": len(out)}]}
    js = json.dumps(g, separators=(",", ":")).encode(); js += b" " * (-len(js) % 4)
    open(dst, "wb").write(struct.pack("<III", 0x46546C67, 2, 28 + len(js) + len(out)) + struct.pack("<II", len(js), 0x4E4F534A) + js + struct.pack("<II", len(out), 0x004E4942) + bytes(out))


def poisson(lo, hi):
    """Which fish of the line a piece belongs to: 1, 2, or 0."""
    if lo[1] < 0.9 or hi[1] > 1.34 or lo[1] > 1.31: return 0
    return 1 if hi[0] < -0.7 else 2 if hi[0] < -0.4 else 0


def modeles():
    for n in ("cartographe", "intendante", "voilier"):
        for i in (1, 2, 3): slim.slim(f"{SRC}Modeles/{n}_{i}.glb", f"{C}croissant_{n}_{i}.glb", rot=0.05, pos=0.0015)
    for i in (1, 2): slim.slim(f"{SRC}Modeles/voyageur_{i}.glb", f"{C}croissant_voyageur_{i}.glb", rot=0.05, pos=0.0015)
    for k, s in POSTES.items():
        f = f"{SRC}Blocs/{s}.glb"
        if s == "suspendre":
            for n in range(4): fixe(f, f"{C}etendoir_{n}.glb", lambda lo, hi, n=n: not 0 < poisson(lo, hi) or poisson(lo, hi) <= n, (lambda lo, hi: (0.31, 0, 0) if poisson(lo, hi) == 2 else None) if n == 3 else None)
        else: fixe(f, f"{C}{k}.glb", (lambda lo, hi: hi[1] < 1.6) if s == "hisser" else (lambda lo, hi: True))   # (the winch without its loose rope to a mast that is not there)
    print("models", {f: os.path.getsize(C + f) // 1024 for f in sorted(os.listdir(C)) if f.startswith(("croissant_", "etendoir", "table_des", "table_du_vo", "marmite", "treuil"))})


# ------------------------------------------------------------------ icons
def px(rows, pal, name):
    im = Image.new("RGBA", (16, 16))
    for y, r in enumerate(rows):
        for x, c in enumerate(r):
            if c in pal: im.putpixel((x, y), tuple(int(pal[c][i:i + 2], 16) for i in (0, 2, 4)) + (255,))
    im.save(f"{A}/textures/item/{name}.png")


def carte(name, marks):
    """A half-unrolled chart: parchment, its lands, and the sign of its kind."""
    im = Image.new("RGBA", (16, 16)); P = {"o": (70, 42, 40, 255), "a": (236, 208, 160, 255), "b": (214, 176, 124, 255), "c": (170, 124, 82, 255), "r": (96, 52, 138, 255), "R": (134, 82, 182, 255), "g": (240, 190, 96, 255)}
    base = ["................", ".oooooooooooo...", "oRRgRRRRRRgRRo..", "orrgrrrrrrgrro..", ".oaaaaaaaaaaco..", ".oaabaaaaabaao..", ".oaaaaaaaaaaao..", ".oaaaaabaaaaao..", ".obaaaaaaaaaao..", ".oaaaaaaaabaao..", ".oaaabaaaaaaao..", ".oaaaaaaaaaaao..", "oRRgRRRRRRgRRRo.", "orrgrrrrrrgrrro.", ".ooooooooooooo..", "................"]
    for y, r in enumerate(base):
        for x, c in enumerate(r):
            if c in P: im.putpixel((x, y), P[c])
    for (x, y), c in marks.items(): im.putpixel((x, y), tuple(int(c[i:i + 2], 16) for i in (0, 2, 4)) + (255,))
    im.save(f"{A}/textures/item/{name}.png")


def objets():
    px(["................", ".....oooo.......", "...ooaabbo......", "..oabooobbo.....", "..oao...obbo....", ".oabo....obo....", ".oao..oo.obo....", ".oabooabooabo...", "..oabaabbabo....", "...oabbabbo.....", "..oaboaboabo....", ".oabo.obooabo...", ".oao...o..oabo..", "..o........obo..", "............o...", "................"], {"o": "4a3022", "a": "e8c98a", "b": "b98a52"}, "cordage_du_croissant")
    px(["................", "..oooooooooo....", ".oRRRRRRRRRRo...", ".oRrrrrrrrrroo..", ".oRrrryyrrrrroo.", ".oRrryyrrrrrrPo.", ".oRrryrrrrrrrPo.", ".oRrryyrryrrrPo.", ".oRrrryyyrrrrPo.", ".oRrrrrrrrrrrPo.", ".oggggggggggggo.", "..oPPPPPPPPPPPo.", "..orrrrrrrrrrro.", "...ooooooooooo..", "................", "................"], {"o": "24123a", "R": "8b5fc0", "r": "6a3fa0", "P": "4d2a7c", "y": "f3cf86", "g": "d9a55a"}, "toile_du_croissant")
    px(["................", "......oooo......", ".....oggggo.....", ".....ogoogo.....", ".....oggggo.....", "......oGGo......", "..oooooGGooooo..", "..oggggGGggggo..", "..oooooGGooooo..", ".o....oGGo....o.", "oGo...oGGo...oGo", "oGGo..oGGo..oGGo", ".oGGoooGGoooGGo.", "..oGGGGGGGGGGo..", "...oooGGGGooo...", "......oooo......"], {"o": "2b1c22", "g": "f0be6a", "G": "8d93b4"}, "amarre_du_croissant")
    px(["................", "................", ".....oooooo.....", "....oyo..oyo....", "...oo......oo...", "..oooooooooooo..", ".oRRRRRRRRRRRRo.", ".oRrrrryyrrrrPo.", ".oggggyYYyggggo.", ".oRrrrryyrrrrPo.", ".oRrwwwrrwwwrPo.", ".oRrwbwrrwbwrPo.", ".oPPPPPPPPPPPPo.", "..oooooooooooo..", "................", "................"], {"o": "2a1a2a", "R": "a8683e", "r": "8c5230", "P": "6d3c26", "y": "f3cf86", "Y": "fff0c0", "g": "d9a55a", "w": "d9dbe8", "b": "7c80a4"}, "kit_de_radoub")
    V, Bl, G, Go, Re = "6a3fa0", "4f8fc8", "3fa27c", "e0a040", "d02c40"
    carte("carte_cotiere", {**{(x, y): V for x, y in ((3, 6), (4, 6), (5, 6), (4, 7), (5, 7), (6, 7), (9, 8), (10, 8), (10, 9), (9, 9), (4, 10), (5, 10))}})
    carte("carte_des_fonds", {**{(x, y): Bl for y in (6, 8, 10) for x in (3, 4, 6, 7, 9, 10)}, (5, 7): Go, (8, 9): Go})
    carte("carte_des_courants", {**{(x, y): "2f9fb8" for x, y in ((3, 9), (4, 8), (5, 8), (6, 9), (7, 9), (8, 8), (9, 7), (10, 6), (9, 6), (10, 7))}, (3, 6): V, (4, 6): V, (9, 10): V, (10, 10): V})
    carte("carte_des_ruines", {**{(x, y): Re for x, y in ((8, 7), (10, 7), (9, 8), (8, 9), (10, 9))}, (3, 6): V, (4, 6): V, (3, 7): V, **{p: "7a5236" for p in ((4, 10), (6, 10), (7, 9))}})
    carte("carte_des_escales", {**{(x, y): V for x, y in ((3, 6), (4, 6), (4, 7), (9, 9), (10, 9), (10, 10))}, **{p: Go for p in ((5, 7), (6, 8), (7, 9), (8, 8), (9, 7))}, (9, 6): "f3cf86", (10, 7): "f3cf86", (8, 7): "f3cf86", (9, 5): Re})
    ico = {"cordage_du_croissant", "toile_du_croissant", "amarre_du_croissant", "kit_de_radoub", "carte_cotiere", "carte_des_fonds", "carte_des_courants", "carte_des_ruines", "carte_des_escales"}
    for i in ico: w(f"{A}/models/item/{i}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"{M}:item/{i}"}})
    w(f"{A}/models/item/croissant_spawn_egg.json", {"parent": "minecraft:item/template_spawn_egg"})


def blocs():
    axe = f"{RES}/data/minecraft/tags/blocks/mineable/axe.json"; tag = json.load(open(axe, encoding="utf-8"))
    for k, s in POSTES.items():
        large = k not in ("marmite_des_escales", "treuil_du_croissant"); f = C + ("etendoir_2" if s == "suspendre" else k) + ".glb"
        icon.render([icon.still(f, None, 0)], 64, 145, 24, ss=4).save(f"{A}/textures/item/{k}.png")
        w(f"{A}/models/item/{k}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"{M}:item/{k}"}})
        w(f"{A}/models/block/{k}.json", {"textures": {"particle": f"{M}:block/crescent_planks"}}); w(f"{A}/blockstates/{k}.json", {"variants": {"": {"model": f"{M}:block/{k}"}}})
        e = {"type": "minecraft:item", "name": f"{M}:{k}", "functions": [{"function": "minecraft:explosion_decay"}]}
        if large: e["conditions"] = [{"condition": "minecraft:block_state_property", "block": f"{M}:{k}", "properties": {"part": "0"}}]
        w(f"{D}/loot_tables/blocks/{k}.json", {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [e]}]})
        if f"{M}:{k}" not in tag["values"]: tag["values"].append(f"{M}:{k}")
    w(axe, tag)
    I = lambda i: {"item": i if ":" in i else f"{M}:{i}"}
    def shaped(name, rows, key, n=1): w(f"{D}/recipes/{name}.json", {"type": "minecraft:crafting_shaped", "category": "misc", "pattern": rows, "key": {a: I(b) for a, b in key.items()}, "result": {"item": f"{M}:{name}", "count": n}})
    shaped("table_des_cartes", ["MPM", "LLL", "S S"], {"M": "minecraft:paper", "P": "minecraft:compass", "L": "crescent_planks", "S": "crescent_log"})
    shaped("marmite_des_escales", ["P P", "LCL", "SFS"], {"P": "prunelle_du_croissant", "L": "lunar_silver_ingot", "C": "minecraft:cauldron", "S": "crescent_log", "F": "feu_croissants"})
    shaped("table_du_voilier", ["WFW", "LLL", "S S"], {"W": "minecraft:white_wool", "F": "minecraft:string", "L": "crescent_planks", "S": "crescent_log"})
    shaped("etendoir_du_croissant", ["LLL", "FGF", "S S"], {"L": "crescent_planks", "F": "minecraft:string", "G": "gobie_des_greves_cru", "S": "crescent_log"})
    shaped("treuil_du_croissant", ["FL", "PS", " S"], {"F": "minecraft:string", "L": "lunar_silver_ingot", "P": "crescent_planks", "S": "crescent_log"})
    shaped("table_des_ballots", ["TCT", "LLL", "S S"], {"T": "toile_du_croissant", "C": "cordage_du_croissant", "L": "crescent_planks", "S": "crescent_log"})
    shaped("cordage_du_croissant", ["F", "F", "F"], {"F": "minecraft:string"}); shaped("toile_du_croissant", ["WWF"], {"W": "minecraft:white_wool", "F": "minecraft:string"})
    w(f"{D}/advancements/grand_maitre.json", {"parent": f"{M}:selenite_bloc", "display": {"icon": {"item": f"{M}:table_des_ballots"}, "title": {"translate": f"advancements.{M}.grand_maitre.title"}, "description": {"translate": f"advancements.{M}.grand_maitre.description"}, "frame": "goal", "show_toast": True, "announce_to_chat": True, "hidden": False},
      "criteria": {"grand": {"trigger": f"{M}:event", "conditions": {"event": "grand_maitre"}}}})


# ------------------------------------------------------------------ sounds
SONS = {"bois": ("Du bois craque", "Wood creaks"), "carte": ("Une carte se déroule", "A chart unrolls"), "cordage": ("Un cordage se tend", "A rope tightens"), "echange": ("Marché conclu", "A deal is struck"), "feu": ("Un feu crépite", "A fire crackles"),
        "marmite": ("Une marmite mijote", "A pot simmers"), "plume": ("Une plume gratte", "A quill scratches"), "refus": ("On vous refuse", "You are refused")}


def sons():
    os.makedirs(f"{A}/sounds/croissant", exist_ok=True); p = f"{A}/sounds.json"; d = json.load(open(p, encoding="utf-8"))
    for k in SONS:
        subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-i", f"{SRC}Sons/{k}.wav", "-ac", "1", "-c:a", "libvorbis", "-q:a", "4", f"{A}/sounds/croissant/{k}.ogg"], check=True)
        d[f"croissant.{k}"] = {"subtitle": f"subtitles.{M}.croissant.{k}", "sounds": [{"name": f"{M}:croissant/{k}", "attenuation_distance": 14}]}
    json.dump(d, open(p, "w", encoding="utf-8"), ensure_ascii=False, indent=2); open(p, "a").write("\n")


# ------------------------------------------------------------------ the counter's screen, drawn three times finer than the game's pixels
S = 3
OR, OR2, NUIT, LILAS = (.93, .72, .42), (.66, .46, .30), (.10, .055, .17), (.52, .36, .70)


def toile(n, wd, ht, draw):
    s = cairo.ImageSurface(cairo.FORMAT_ARGB32, wd * S, ht * S); g = cairo.Context(s); g.scale(S, S); draw(g); s.flush()
    a = np.frombuffer(bytes(s.get_data()), np.uint8).reshape(ht * S, -1, 4)[:, :wd * S].astype(float); al = a[..., 3:4]; rgb = np.where(al > 0, a[..., :3] * 255 / np.maximum(al, 1), 0)[..., ::-1]
    os.makedirs(f"{A}/textures/gui/croissant", exist_ok=True); Image.fromarray(np.concatenate([rgb, al], -1).clip(0, 255).astype(np.uint8)).save(f"{A}/textures/gui/croissant/{n}.png")


def cut(g, x, y, wd, ht, c):
    """A plate with its corners cut."""
    g.new_path(); g.move_to(x + c, y)
    for a, b in ((x + wd - c, y), (x + wd, y + c), (x + wd, y + ht - c), (x + wd - c, y + ht), (x + c, y + ht), (x, y + ht - c), (x, y + c)): g.line_to(a, b)
    g.close_path()


def plate(g, x, y, wd, ht, c, top, low, line, lw=.8):
    cut(g, x, y, wd, ht, c); p = cairo.LinearGradient(0, y, 0, y + ht); p.add_color_stop_rgba(0, *top); p.add_color_stop_rgba(1, *low); g.set_source(p); g.fill_preserve(); g.set_source_rgba(*line); g.set_line_width(lw); g.stroke()


def losange(g, x, y, r, col):
    g.new_path(); g.move_to(x, y - r); g.line_to(x + r, y); g.line_to(x, y + r); g.line_to(x - r, y); g.close_path(); g.set_source_rgba(*col); g.fill()


def lune(g, x, y, r, col=(*OR, 1)):
    g.push_group(); g.arc(x, y, r, 0, 7); g.set_source_rgba(*col); g.fill(); g.set_operator(cairo.OPERATOR_DEST_OUT); g.arc(x + r * .48, y - r * .22, r * .84, 0, 7); g.set_source_rgba(0, 0, 0, 1); g.fill(); g.pop_group_to_source(); g.paint()


def fond(g):
    plate(g, .6, .6, 302.8, 216.8, 5, (.155, .082, .255, 1), (.085, .045, .15, 1), (*OR, 1), 1.1); cut(g, 3.2, 3.2, 297.6, 211.6, 4); g.set_source_rgba(*OR2, .75); g.set_line_width(.5); g.stroke()
    r = np.random.default_rng(7)
    for _ in range(110): g.arc(r.uniform(6, 298), r.uniform(6, 212), r.uniform(.15, .45), 0, 7); g.set_source_rgba(.85, .75, 1, r.uniform(.08, .4)); g.fill()
    for x in (6.5, 297.5):
        for y in (6.5, 211.5): losange(g, x, y, 3.2, (*OR, 1)); losange(g, x, y, 1.9, (.12, .06, .2, 1)); losange(g, x, y, .9, (*OR, 1))
    g.set_line_width(.5)
    for a, b in ((118, 146), (158, 186)): g.move_to(a, 4.8); g.line_to(b, 4.8); g.set_source_rgba(*OR, .7); g.stroke()
    plate(g, 148, .2, 8, 8, 2, (.155, .082, .255, 1), (.155, .082, .255, 1), (*OR, .0)); lune(g, 151.6, 4.6, 3.2)
    plate(g, 8, 64.4, 107.5, 142, 2.5, (.06, .03, .11, .75), (.05, .025, .09, .75), (*LILAS, .55), .5)                 # the list
    plate(g, 117.5, 126.4, 177, 80.6, 2.5, (.06, .03, .11, .75), (.05, .025, .09, .75), (*LILAS, .55), .5)              # the bag
    for r0 in range(4):
        for c0 in range(9):
            x, y = 121 + c0 * 18, 129 + r0 * 18 + (4 if r0 == 3 else 0); case(g, x + 0.3, y + 0.3, 17.4)
    lune(g, 289.6, 137, 2.6, (*OR, .55)); lune(g, 289.6, 155, 2.6, (*OR, .4)); lune(g, 289.6, 173, 2.6, (*OR, .28))


def case(g, x, y, n, col=None):
    plate(g, x, y, n, n, 1.2, (.13, .075, .215, 1), (.10, .055, .17, 1), col or (*LILAS, .6), .45)


def echange(g):
    plate(g, .4, .4, 177.2, 57.2, 2.5, (.06, .03, .11, .75), (.05, .025, .09, .75), (*LILAS, .55), .5)
    for x in (32, 58): case(g, x + .1, 16.1, 17.8)
    case(g, 112.8, 12.8, 24.4, (*OR, 1)); g.set_source_rgba(*OR, 1); g.set_line_width(1.5); g.move_to(84, 25); g.line_to(103, 25); g.stroke(); g.move_to(100, 21); g.line_to(105, 25); g.line_to(100, 29); g.stroke()
    g.set_line_width(.4); g.set_source_rgba(*OR2, .7); g.move_to(8, 43.5); g.line_to(170, 43.5); g.stroke(); losange(g, 89, 43.5, 1.5, (*OR, 1))


def service(g):
    plate(g, .4, .4, 177.2, 57.2, 2.5, (.125, .068, .21, 1), (.075, .04, .135, 1), (*OR2, 1), .7); lune(g, 9, 7.2, 3, (*OR, .8)); lune(g, 169, 7.2, 3, (*OR, .8))
    for x in (5.2, 24.2): case(g, x, 37.2, 18)


def bouton(top, low, line, dots):
    def d(g):
        plate(g, .5, .5, 125, 14, 2, top, low, line, .8); cut(g, 1.8, 1.8, 122.4, 11.4, 1.6); g.set_source_rgba(line[0] * .7, line[1] * .55, line[2] * .5, .7); g.set_line_width(.35); g.stroke()
        for x in (6, 120): losange(g, x, 7.5, 1.4, dots)
    return d


def plaque(wd, ht, top, low, line, lw=.6):
    return lambda g: plate(g, .4, .4, wd - .8, ht - .8, 2, top, low, line, lw)


def cadre(g):
    g.set_line_width(1.6); cut(g, 1, 1, 34, 34, 3); g.set_source_rgba(*OR, 1); g.stroke(); cut(g, 2.4, 2.4, 31.2, 31.2, 2.4); g.set_source_rgba(.10, .05, .17, 1); g.set_line_width(1); g.stroke()
    for x in (1.6, 34.4):
        for y in (1.6, 34.4): losange(g, x, y, 1.6, (*OR, 1))


def ecran():
    toile("fond", 304, 218, fond); toile("echange", 178, 58, echange); toile("service", 178, 58, service); toile("cadre", 36, 36, cadre)
    toile("onglet", 92, 14, plaque(92, 14, (.18, .105, .29, 1), (.12, .065, .20, 1), (*LILAS, .8))); toile("onglet_actif", 92, 14, plaque(92, 14, (.42, .26, .60, 1), (.29, .165, .44, 1), (*OR, 1), .9))
    toile("case", 100, 22, plaque(100, 22, (.15, .085, .245, 1), (.115, .062, .19, 1), (*LILAS, .55), .5)); toile("case_survol", 100, 22, plaque(100, 22, (.22, .13, .35, 1), (.165, .095, .265, 1), (*LILAS, 1), .6))
    toile("case_choisie", 100, 22, plaque(100, 22, (.36, .215, .53, 1), (.25, .14, .385, 1), (*OR, 1), .8)); toile("case_vide", 100, 22, plaque(100, 22, (.09, .05, .15, .8), (.08, .045, .13, .8), (*LILAS, .28), .4))
    toile("bouton", 126, 15, bouton((1, .84, .55, 1), (.85, .56, .32, 1), (*OR, 1), (.55, .28, .2, 1))); toile("bouton_survol", 126, 15, bouton((1, .93, .72, 1), (.96, .69, .42, 1), (1, .9, .66, 1), (.62, .32, .22, 1)))
    toile("bouton_eteint", 126, 15, bouton((.19, .12, .28, 1), (.14, .085, .21, 1), (.36, .27, .46, 1), (.36, .27, .46, 1)))
    toile("losange", 11, 11, lambda g: (losange(g, 5.5, 5.5, 4.6, (*OR2, 1)), losange(g, 5.5, 5.5, 3.6, (*OR, 1)), losange(g, 4.8, 4.8, 1.5, (1, .93, .74, 1))))
    toile("losange_eteint", 11, 11, lambda g: (losange(g, 5.5, 5.5, 4.6, (.40, .28, .52, 1)), losange(g, 5.5, 5.5, 3.6, (.13, .075, .21, 1))))
    toile("losange_grand", 11, 11, lambda g: (losange(g, 5.5, 5.5, 5.3, (*OR, 1)), losange(g, 5.5, 5.5, 4.2, (.62, .34, .86, 1)), losange(g, 5.5, 5.5, 2, (.95, .86, 1, 1))))


if __name__ == "__main__":
    if os.path.isdir(SRC): modeles(); sons()
    objets(); blocs(); ecran(); print("the Crescent's people written")
