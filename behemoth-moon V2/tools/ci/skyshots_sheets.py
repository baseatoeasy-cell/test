"""Contact sheets of the sky captures (CI only): one per land (dawn, day, dusk, night x toward the sun, the other way,
the zenith), one of the moons' phases, and the extra shots; every capture also saved as a JPEG.

    python skyshots_sheets.py <screenshots dir> <out dir>
"""
import glob
import os
import sys

from PIL import Image, ImageDraw

src, out = sys.argv[1], sys.argv[2]
os.makedirs(out, exist_ok=True)
shots = sorted(glob.glob(os.path.join(src, "*.png")))
W = 480


def thumb(path):
    im = Image.open(path).convert("RGB")
    return im.resize((W, int(im.height * W / im.width)))


def sheet(paths, cols, name, title):
    if not paths:
        return
    ims = [thumb(p) for p in paths]
    h = ims[0].height
    rows = (len(ims) + cols - 1) // cols
    sheet_im = Image.new("RGB", (cols * (W + 6) + 6, rows * (h + 22) + 34), (20, 20, 26))
    d = ImageDraw.Draw(sheet_im)
    d.text((8, 8), title, fill=(230, 230, 240))
    for i, (p, im) in enumerate(zip(paths, ims)):
        x, y = 6 + (i % cols) * (W + 6), 30 + (i // cols) * (h + 22)
        sheet_im.paste(im, (x, y))
        d.text((x + 2, y + h + 4), os.path.basename(p)[:-4], fill=(200, 200, 210))
    sheet_im.save(os.path.join(out, name + ".jpg"), quality=88)


for p in shots:
    Image.open(p).convert("RGB").save(os.path.join(out, os.path.basename(p)[:-4] + ".jpg"), quality=86)
tags = sorted({os.path.basename(p).split("_")[0] for p in shots})
for tag in tags:
    for land in ("vale", "regolith", "wastes", "sea"):
        paths = sorted(p for p in shots if os.path.basename(p).startswith(f"{tag}_{land}_") and "_dome_" not in p and "_debug_" not in p and "_layers_" not in p and "_soft_" not in p and "_quick_" not in p
                       and not p.endswith(("_world.png", "_title.png", "_underwater.png", "_fireflies.png", "_river_night.png")))
        sheet(paths, 3, f"sheet_{tag}_{land}", f"{tag} - {land}: dawn, day, dusk, night / toward the sun, the other way, the zenith")
    sheet(sorted(p for p in shots if os.path.basename(p).startswith(f"{tag}_vale_quick_")), 3, f"sheet_{tag}_quick", f"{tag} - quick views")
    for t in ("14428", "16000"):
        sheet([p for p in shots if os.path.basename(p).startswith(f"{tag}_repro_{t}_")], 7, f"sheet_{tag}_repro_{t}",
              f"{tag} - repro {t}: all / nonebula / nogalaxies / nomoons+noworld / nometeors+nolinks+nobright / nodome / bare")
    sheet(sorted(p for p in shots if os.path.basename(p).startswith(f"{tag}_arrival_")), 5, f"sheet_{tag}_arrival",
          f"{tag} - the arrival: the light, opening on the Vale, the title, the descent, landed")
    sheet(sorted(p for p in shots if os.path.basename(p).startswith(f"{tag}_moon_")), 8, f"sheet_{tag}_moons", f"{tag} - moons (Kaelun, Ilun, Vesh) x 8 phases")
    sheet(sorted(p for p in shots if os.path.basename(p).startswith(tag + "_") and (p.endswith(("_world.png", "_title.png", "_underwater.png", "_fireflies.png", "_river_night.png")) or "_dome_" in p or "_debug_" in p or "_layers_" in p or "_soft_" in p)),
          3, f"sheet_{tag}_extra", f"{tag} - the Overworld, the title, under water, dome variants")
print(len(shots), "captures")
