"""v2.31.0 - the mist lighthouse three blocks tall (Alexandre, 15/12: "le phare, fais-le sur 3 blocs de haut ... et
des bannières de croissant mieux installées"). From ChatGPT's V3 model (atelier3/phare.json, phare_eteint.json):
the base stays, the tower between the base collar and the belt is drawn up 32 px higher (core and corner posts
stretched; the X braces repeated once per storey at their own thickness; two silver rings at the storeys' joints),
the belt, the lantern and the roof go up 32 px; the four crescent banners hang flat, flush with the posts, on the
middle storey under a silver rod (they leaned out at 22.5 degrees). Cut into phare_bas / phare_milieu / phare_haut
(+ phare_haut_eteint), each element clipped to its storey with its side UVs cut to match; an item model of the whole
tower at 0.6. Writes the blockstate (facing x lit x part)."""
import copy, json, os
ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
A = os.path.join(ROOT, "src/main/resources/assets/behemothmoon")
M = os.path.join(A, "models/block/atelier3")
SIDES = ("north", "south", "east", "west")
LOW, HIGH, SHIFT = 2.78, 7.12, 32.0  # the stretched band [LOW, HIGH] becomes [LOW, HIGH + SHIFT]

def T(y):
    if y <= LOW:
        return y
    if y >= HIGH:
        return y + SHIFT
    return LOW + (y - LOW) * (HIGH + SHIFT - LOW) / (HIGH - LOW)

def tower(src):
    els = json.load(open(src))["elements"]
    out, braces, panels, pearl, rods = [], [], [], [], []
    for e in els:
        y0, y1 = e["from"][1], e["to"][1]
        rot = e.get("rotation")
        if e.get("name") == "body_panel":
            panels.append(e)
            continue
        if e.get("name") == "body_plum" and rot and abs(rot["angle"]) == 45:
            braces.append(e)
            continue
        e = copy.deepcopy(e)
        if y1 <= LOW or y0 >= HIGH or (y0 >= LOW - 1e-6 and y1 > HIGH):
            n0, n1 = T(y0), T(y1)          # base (unchanged) or upper parts (shifted), or the stretched core/posts
        else:
            n0, n1 = T(y0), T(y1)
        if y0 >= HIGH - 0.01 and y1 - y0 < 2 and e.get("name") in ("body_pearl",):
            pearl.append(copy.deepcopy(e))
        e["from"][1], e["to"][1] = n0, n1
        if rot:
            rot["origin"][1] = T(rot["origin"][1]) if rot["origin"][1] >= HIGH or rot["origin"][1] <= LOW else rot["origin"][1] + (n0 - y0)
        out.append(e)
    # X braces: once per storey, their own thickness (centres at 9.5, 28.5, 35.0)
    c0 = (braces[0]["from"][1] + braces[0]["to"][1]) / 2
    for cy in (9.5, 28.5, 35.0):
        for b in braces:
            b = copy.deepcopy(b)
            d = cy - c0
            b["from"][1] += d; b["to"][1] += d; b["rotation"]["origin"][1] += d
            out.append(b)
    # silver rings at the storeys' joints (the belt's own texture)
    belt = next(e for e in els if e.get("name") == "body_pur" and abs(e["from"][1] - 7.79) < 0.01)
    for y in (15.6, 31.6):
        r = copy.deepcopy(belt)
        r["from"] = [3.15, y, 3.15]; r["to"] = [12.85, y + 0.8, 12.85]
        out.append(r)
    # the crescent banners: flat, flush with the posts' faces, on the middle storey, each under a silver rod
    p = panels[0]
    hang = next(e for e in els if e.get("name") == "body_silver" and abs(e["from"][1] - 8.1) < 0.01)
    y0, h, w = 18.0, 5.44, 4.4
    for face in ("north", "south", "east", "west"):
        q = copy.deepcopy(p); q.pop("rotation", None)
        rod = copy.deepcopy(hang)
        if face in ("north", "south"):
            z0, z1 = (3.26, 3.55) if face == "north" else (12.45, 12.74)
            q["from"] = [8 - w / 2, y0, z0]; q["to"] = [8 + w / 2, y0 + h, z1]
            rod["from"] = [5.29, y0 + h, z0 + 0.02]; rod["to"] = [10.71, y0 + h + 0.32, z1 - 0.02]
            if face == "south":  # its crescent seen from the south as the north one from the north
                q["faces"]["north"], q["faces"]["south"] = q["faces"]["south"], q["faces"]["north"]
        else:
            x0, x1 = (3.26, 3.55) if face == "west" else (12.45, 12.74)
            q["from"] = [x0, y0, 8 - w / 2]; q["to"] = [x1, y0 + h, 8 + w / 2]
            nf, sf, ef = p["faces"]["north"], p["faces"]["south"], p["faces"]["east"]
            q["faces"] = {"up": p["faces"]["up"], "down": p["faces"]["down"], "west": copy.deepcopy(nf), "east": copy.deepcopy(sf),
                          "north": copy.deepcopy(ef), "south": copy.deepcopy(ef)}
            rod["from"] = [x0 + 0.02, y0 + h, 5.29]; rod["to"] = [x1 - 0.02, y0 + h + 0.32, 10.71]
        rod["name"] = "body_silver"
        out.append(q); out.append(rod)
    return out

def cut(e, a, b):
    """The element clipped to the storey [a, b), moved down by a; None when it is not in it."""
    y0, y1 = e["from"][1], e["to"][1]
    rot = e.get("rotation")
    if rot and rot["axis"] != "y":
        cy = rot["origin"][1]  # a rotated piece is not cut: it goes whole with its centre's storey
        if not (a <= cy < b):
            return None
        e = copy.deepcopy(e)
        e["from"][1] -= a; e["to"][1] -= a; e["rotation"]["origin"][1] -= a
        return e
    lo, hi = max(y0, a), min(y1, b)
    if hi - lo <= 1e-4 and not (y0 == y1 and a <= y0 < b):
        return None
    e = copy.deepcopy(e)
    faces = e["faces"]
    for s in SIDES:
        f = faces.get(s)
        if f and "uv" in f and (lo > y0 or hi < y1):
            u1, v1, u2, v2 = f["uv"]
            f["uv"] = [u1, v1 + (v2 - v1) * (y1 - hi) / (y1 - y0), u2, v1 + (v2 - v1) * (y1 - lo) / (y1 - y0)]
    if hi < y1:
        faces.pop("up", None)
    if lo > y0:
        faces.pop("down", None)
    for f in faces.values():
        f.pop("cullface", None)
    e["from"][1], e["to"][1] = lo - a, hi - a
    if rot:
        e["rotation"]["origin"][1] -= a
    return e if faces else None

def model(elements, src):
    d = json.load(open(src))
    d = {k: v for k, v in d.items() if k != "elements"}
    d["elements"] = elements
    return d

def main():
    lit, dark = os.path.join(M, "phare.json"), os.path.join(M, "phare_eteint.json")
    for name, src in (("lit", lit), ("dark", dark)):
        t = tower(src)
        parts = [[c for c in (cut(e, a, a + 16 if a < 32 else 99) for e in t) if c] for a in (0, 16, 32)]
        if name == "lit":
            for nm, els in (("phare_bas", parts[0]), ("phare_milieu", parts[1]), ("phare_haut", parts[2])):
                json.dump(model(els, src), open(os.path.join(M, nm + ".json"), "w"), indent=1)
            whole = copy.deepcopy(t)
            for e in whole:
                for k in ("from", "to"):
                    e[k] = [8 + (e[k][0] - 8) * 0.6, e[k][1] * 0.6, 8 + (e[k][2] - 8) * 0.6]
                if e.get("rotation"):
                    o = e["rotation"]["origin"]; e["rotation"]["origin"] = [8 + (o[0] - 8) * 0.6, o[1] * 0.6, 8 + (o[2] - 8) * 0.6]
                for f in e["faces"].values():
                    f.pop("cullface", None)
            item = model(whole, src)
            item["display"] = {
                "gui": {"rotation": [30, 225, 0], "translation": [0, -3.5, 0], "scale": [0.48, 0.48, 0.48]},
                "ground": {"rotation": [0, 0, 0], "translation": [0, 2, 0], "scale": [0.3, 0.3, 0.3]},
                "fixed": {"rotation": [0, 0, 0], "translation": [0, -3.5, 0], "scale": [0.5, 0.5, 0.5]},
                "thirdperson_righthand": {"rotation": [75, 45, 0], "translation": [0, 2.5, 0], "scale": [0.3, 0.3, 0.3]},
                "firstperson_righthand": {"rotation": [0, 45, 0], "translation": [0, 0, 0], "scale": [0.3, 0.3, 0.3]},
                "firstperson_lefthand": {"rotation": [0, 225, 0], "translation": [0, 0, 0], "scale": [0.3, 0.3, 0.3]}}
            json.dump(item, open(os.path.join(M, "phare_item.json"), "w"), indent=1)
        else:
            json.dump(model(parts[2], src), open(os.path.join(M, "phare_haut_eteint.json"), "w"), indent=1)
    json.dump({"parent": "behemothmoon:block/atelier3/phare_item"}, open(os.path.join(A, "models/item/phare.json"), "w"), indent=1)
    rot = {"north": 0, "east": 90, "south": 180, "west": 270}
    variants = {}
    for f, y in rot.items():
        for l in ("true", "false"):
            for part, m in ((0, "phare_bas"), (1, "phare_milieu"), (2, "phare_haut" if l == "true" else "phare_haut_eteint")):
                v = {"model": "behemothmoon:block/atelier3/" + m}
                if y:
                    v["y"] = y
                variants[f"facing={f},lit={l},part={part}"] = v
    json.dump({"variants": variants}, open(os.path.join(A, "blockstates/phare.json"), "w"), indent=1)
    print("phare: 3 storeys", [len(json.load(open(os.path.join(M, n + ".json")))["elements"]) for n in ("phare_bas", "phare_milieu", "phare_haut", "phare_item")])

if __name__ == "__main__":
    main()
