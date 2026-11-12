"""Combined preview per theme (helmet row + katana row): python3 preview_sheet.py OUT_DIR"""
import sys
import numpy as np
from PIL import Image, ImageDraw, ImageFont
import geokit as gk
import helmets
import weapons
from materials import MATERIALS

out = sys.argv[1]
BG = (24, 22, 30)
try:
    FONT = ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf", 26)
    SMALL = ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf", 18)
except OSError:
    FONT = SMALL = ImageFont.load_default()

TITLES = {"enderite": "Armure de samouraï en Enderite", "behemoth": "Armure de samouraï Behemoth"}

for theme in ("enderite", "behemoth"):
    helm = helmets.build(theme)
    htex, hglow, _ = gk.paint([helm], MATERIALS, 128)
    kat = weapons.katana(theme)
    ktex, kglow, _ = gk.paint([kat], MATERIALS, 64)

    hviews = [((-32, 14, False), "3/4 avant"), ((0, 6, False), "face"), ((-90, 6, False), "profil"),
              ((148, 18, False), "3/4 arrière"), ((-32, 14, True), "de nuit")]
    hframes = []
    for (yaw, pitch, night), label in hviews:
        sc = gk.Scene()
        gk.mannequin(sc)
        sc.add_model([helm], htex, hglow)
        im = sc.render(size=(400, 420), scale=17, yaw=yaw, pitch=pitch, center=(0, 29.5, 0), night=night)
        ImageDraw.Draw(im).text((14, 390), label, font=SMALL, fill=(170, 165, 185))
        hframes.append(im)

    tilt = gk.rot_z(-42)
    kviews = [((-25, 12, False, tilt, (0, 7.5, 0), 13.5), "katana"),
              ((-35, 22, False, gk.rot_z(-30), (0, 1.5, 0), 24), "garde et poignée"),
              ((-25, 12, True, tilt, (0, 7.5, 0), 13.5), "de nuit")]
    kframes = []
    for (yaw, pitch, night, M, center, scale), label in kviews:
        sc = gk.Scene()
        sc.add_model([kat], ktex, kglow, transform=M)
        im = sc.render(size=(460, 460), scale=scale, yaw=yaw, pitch=pitch, center=tuple(M @ np.array(center)), night=night)
        ImageDraw.Draw(im).text((14, 430), label, font=SMALL, fill=(170, 165, 185))
        kframes.append(im)

    top = gk.sheet(hframes, pad=4, bg=BG)
    bottom = gk.sheet(kframes, pad=4, bg=BG)
    W = max(top.width, bottom.width)
    head_h = 56
    canvas = Image.new("RGB", (W, head_h + top.height + 8 + bottom.height), BG)
    d = ImageDraw.Draw(canvas)
    d.text((18, 14), TITLES[theme] + " — casque (kabuto + menpō) et katana", font=FONT, fill=(230, 226, 240))
    canvas.paste(top, ((W - top.width) // 2, head_h))
    canvas.paste(bottom, ((W - bottom.width) // 2, head_h + top.height + 8))
    canvas.save(f"{out}/apercu_{theme}.png")
    print(canvas.size)
