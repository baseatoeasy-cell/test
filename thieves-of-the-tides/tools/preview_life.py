"""(05/12) Preview of the garrison's task loops (client/SeafarerModel.activity): frames of each loop, side by side.
Run: python tools/preview_life.py OUTDIR [frames] [fps]"""
import math
import os
import sys

from PIL import Image, ImageDraw

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import make_mobs as mm  # noqa: E402
from mobkit import pack  # noqa: E402


def sin(x):
    return math.sin(x)


def ease(t):
    t = max(0.0, min(1.0, t))
    return t * t * (3 - 2 * t)


def lerp(t, a, b):
    return a + (b - a) * t


SEATED = {"right_leg": (-1.4137, math.pi / 10, 0.0785), "left_leg": (-1.4137, -math.pi / 10, -0.0785)}


def pose(act, a):
    """The same numbers as SeafarerModel.activity (radians; x, y, z)."""
    if act == "EAT":
        c = (a % 40.0) / 40.0
        up = ease(c / 0.25) if c < 0.25 else 1.0 if c < 0.5 else 1.0 - ease((c - 0.5) / 0.2) if c < 0.7 else 0.0
        return {"right_arm": (lerp(up, -0.75, -1.95), lerp(up, -0.1, 0.45), 0), "left_arm": (-0.7, 0.2, 0),
                "head": (lerp(up, 0.35, 0.05) + sin(a * 0.9) * up * 0.04, 0, 0), **SEATED}
    if act == "READ":
        turn = max(0.0, sin(a * 0.04) - 0.9) * 8.0
        return {"right_arm": (-0.95, -0.35, 0), "left_arm": (-0.95 + turn * 0.15, 0.4 - turn * 0.5, 0), "head": (0.5, sin(a * 0.05) * 0.12, 0), **SEATED}
    if act == "MEET":
        point = max(0.0, sin(a * 0.035) - 0.6) * 2.5
        return {"right_arm": (-0.8 - point * 0.45, -0.15 + point * 0.25, 0), "left_arm": (-0.65, 0.35, 0),
                "head": (0.55 - point * 0.3, sin(a * 0.02) * 0.25, 0), **SEATED}
    if act == "WORK":
        blow = sin(a * 0.3)
        return {"right_arm": (-1.25 + blow * 0.55, -0.1, 0), "left_arm": (-0.85, 0.35, 0), "head": (0.55, 0, 0)}
    if act == "COOK":
        return {"right_arm": (-0.95 + math.cos(a * 0.25) * 0.12, -0.15 + sin(a * 0.25) * 0.2, 0), "left_arm": (-0.7, 0.3, 0),
                "head": (0.45, sin(a * 0.03) * 0.15, 0)}
    if act == "TEACH":
        sweep = sin(a * 0.03)
        raise_ = max(0.0, sin(a * 0.05 + 1.0))
        return {"right_arm": (-0.6 - raise_ * 1.3, -0.2 + sweep * 0.35, 0), "left_arm": (0.45, 0, -0.15), "head": (-0.05, sweep * 0.45, 0)}
    if act == "CHAT":
        talk = max(0.0, sin(a * 0.06) - 0.55) * 2.2
        return {"right_arm": (lerp(talk, 0.4, -0.9 + sin(a * 0.5) * 0.15), lerp(talk, 0, -0.3), lerp(talk, 0.15, 0)), "left_arm": (0.4, 0, -0.15),
                "head": (sin(a * 0.11) * 0.06, 0, 0)}
    if act == "SALUTE":
        return {"right_arm": (-2.8, -0.6, -0.05), "left_arm": (0, 0, -0.04), "head": (-0.08, 0, 0)}
    return {}


ACTS = [("EAT", "marine", 0, "Manger (assis)"), ("READ", "marine", 2, "Lire / etudier (assis)"), ("MEET", "navy_officer", 0, "Salle de guerre (assis)"),
        ("TEACH", "navy_officer", 1, "Instructeur"), ("WORK", "marine", 1, "Atelier"), ("COOK", "marine", 3, "Cuisinier"),
        ("CHAT", "navy_swordsman", 0, "Discussion (cour)"), ("SALUTE", "navy_warden", 1, "Salut (inspection)")]


def hidden_for(name, i, v):
    h = set(mm.INSTRUMENT_PARTS) | {"sheathed"}
    fl = v.get("flags", 0)
    if not fl & mm.B_BEARD:
        h.add("beard")
    if not fl & mm.B_PONY:
        h.add("ponytail")
    if not fl & mm.B_EARRING:
        h.add("earring")
    if not fl & mm.B_FEATHER:
        h.update(("feather", "feather2"))
    h.add("stump")
    if name == "marine":
        h.add("scabbard" if i % 2 == 0 else "pack")
    return h


def main():
    out = sys.argv[1]
    frames = int(sys.argv[2]) if len(sys.argv) > 2 else 120
    fps = int(sys.argv[3]) if len(sys.argv) > 3 else 60
    os.makedirs(out, exist_ok=True)
    models = {}
    for act, style, var, label in ACTS:
        key = "navy_swordsman" if style == "navy_swordsman" else style
        st = "marine" if key == "navy_swordsman" else key
        if st not in models:
            builder, variants = mm.STYLES[st]
            parts = builder()
            pack(parts)
            models[st] = (parts, variants)
    W, H = 300, 380
    for f in range(frames):
        a = f * 20.0 / fps                                   # game ticks
        sheet = Image.new("RGB", (W * 4, H * 2), (46, 50, 60))
        d = ImageDraw.Draw(sheet)
        for k, (act, style, var, label) in enumerate(ACTS):
            st = "marine" if style == "navy_swordsman" else style
            parts, variants = models[st]
            v = variants[var]
            img = mm.paint(parts, v)
            p = pose(act, a + k * 13.0)
            yaw = 240 if act in ("EAT", "READ", "MEET", "WORK", "COOK") else 205
            pic = mm.preview(parts, img, p, hidden_for(st, var, v), size=(W, H), yaw=yaw)
            sheet.paste(pic, ((k % 4) * W, (k // 4) * H))
            d.text(((k % 4) * W + 8, (k // 4) * H + 6), label, fill=(235, 235, 235))
        sheet.save(os.path.join(out, "f%04d.png" % f))
    print("frames", frames)


if __name__ == "__main__":
    main()
