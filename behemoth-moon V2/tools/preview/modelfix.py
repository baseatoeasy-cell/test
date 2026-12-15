"""Model clean-up shared by the generators: UVs of parts that stick out of the block wrapped back into the texture, and
coplanar overlapping faces (z-fighting) pulled apart by nudging the smaller face outward by a hair."""
import os, sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from zfight import AXIS, faces  # noqa: E402

NUDGE = 0.04


def fix_uv(elements):
    for e in elements:
        for d in e["faces"].values():
            uv = d.get("uv")
            if not uv:
                continue
            for i in (0, 1):
                a, b = uv[i], uv[i + 2]
                lo, hi = min(a, b), max(a, b)
                if lo < 0 or hi > 16:
                    sh = 16 * (-(lo // 16)) if lo < 0 else -16 * ((hi - 0.001) // 16)
                    if 0 <= lo + sh and hi + sh <= 16:
                        uv[i], uv[i + 2] = a + sh, b + sh
                    else:
                        w = min(16, hi - lo)
                        uv[i], uv[i + 2] = (0, w) if a <= b else (w, 0)
    return elements


def _overlaps(elements, eps=1e-3):
    out = []
    for a in range(len(elements)):
        for b in range(a + 1, len(elements)):
            ea, eb = elements[a], elements[b]
            if (ea.get("rotation") or None) != (eb.get("rotation") or None):
                continue
            for da, pa, ra, _ in faces(ea):
                for db, pb, rb, _ in faces(eb):
                    if da != db or abs(pa - pb) > eps:
                        continue
                    ox = min(ra[1], rb[1]) - max(ra[0], rb[0])
                    oy = min(ra[3], rb[3]) - max(ra[2], rb[2])
                    if ox > eps and oy > eps:
                        out.append((a, b, da, (ra[1] - ra[0]) * (ra[3] - ra[2]), (rb[1] - rb[0]) * (rb[3] - rb[2])))
    return out


def separate(elements, keep=()):
    """Push, for each coplanar overlap, the smaller face (the later one if equal, never one in keep) outward by NUDGE."""
    for _ in range(12):
        hits = _overlaps(elements)
        if not hits:
            return elements
        moved = set()
        for a, b, d, area_a, area_b in hits:
            k = b if (area_b <= area_a and b not in keep) or a in keep else a
            if (k, d) in moved:
                continue
            moved.add((k, d))
            ax, sgn = AXIS[d]
            e = elements[k]
            if sgn > 0:
                e["to"][ax] = round(e["to"][ax] + NUDGE, 4)
            else:
                e["from"][ax] = round(e["from"][ax] - NUDGE, 4)
    return elements


def clean(elements, keep=()):
    return fix_uv(separate(elements, keep))
