"""Find coplanar overlapping faces (z-fighting) in block models: two elements' faces looking the same way, on the same
plane, sharing an area. Rotated elements are compared only with elements of the same rotation. Usage:
  python3 zfight.py model.json [model2.json ...]   (several models: checked together, as drawn together)"""
import json, os, sys

AXIS = {"north": (2, -1), "south": (2, 1), "west": (0, -1), "east": (0, 1), "down": (1, -1), "up": (1, 1)}


def load(path):
    m = json.load(open(path))
    out = []
    for i, e in enumerate(m.get("elements", [])):
        rot = json.dumps(e.get("rotation"), sort_keys=True) if e.get("rotation") else ""
        out.append((os.path.basename(path), i, e, rot))
    return out


def faces(e):
    f, t = e["from"], e["to"]
    for d, fd in e["faces"].items():
        ax, sgn = AXIS[d]
        plane = t[ax] if sgn > 0 else f[ax]
        o = [k for k in range(3) if k != ax]
        yield d, plane, (f[o[0]], t[o[0]], f[o[1]], t[o[1]]), fd


def check(paths, eps=1e-3):
    els = []
    for p in paths:
        els += load(p)
    hits = []
    for a in range(len(els)):
        for b in range(a + 1, len(els)):
            na, ia, ea, ra = els[a]
            nb, ib, eb, rb = els[b]
            if ra != rb:
                continue
            for da, pa, ra2, _ in faces(ea):
                for db, pb, rb2, _ in faces(eb):
                    if da != db or abs(pa - pb) > eps:
                        continue
                    ox = min(ra2[1], rb2[1]) - max(ra2[0], rb2[0])
                    oy = min(ra2[3], rb2[3]) - max(ra2[2], rb2[2])
                    if ox > eps and oy > eps:
                        hits.append((na, ia, nb, ib, da, pa, round(ox * oy, 2)))
    return hits


if __name__ == "__main__":
    hs = check(sys.argv[1:])
    for h in hs:
        print("%s#%d / %s#%d  %s @%.3f  area %.2f" % h)
    print(len(hs), "overlap(s)")
