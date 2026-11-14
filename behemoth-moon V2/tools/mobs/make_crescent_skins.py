"""
The skins of the Crescent scouts (the travellers' explorer and the Emissary's escort share them), v2.6.5. Same body and UV
layout as crescent_traveller.py; only the colours change, all within the Crescent's astral theme:

  0  violet   - the dusty violet mantle (the original)
  1  night    - an indigo mantle of the deep night, silver-blue scarf
  2  plum     - a wine-dark plum mantle, copper scarf, warmer skin
  3  ash      - an ash-lilac mantle bleached by the road, pale violet scarf, greyer skin

Writes textures/entity/crescent_traveller_<n>.png and _glow.png (n = 1..3; skin 0 is crescent_traveller.png itself).

    cd tools/mobs && python make_crescent_skins.py
"""
import os

import numpy as np
from PIL import Image

import crescent_explorer as ce
import crescent_traveller as ex
import modelkit as mk
from materials import MATERIALS, rgb

TEX = os.path.join(os.path.dirname(__file__), "..", "..", "src", "main", "resources", "assets", "behemothmoon", "textures", "entity")

SKINS = {
    1: {"DUST": ("141a3a", "2c3a6e", "4f62a0"), "CLOAK": ("0f1430", "263266", "3f55a8"), "SCARF": ("3a4a7a", "a9bbe8")},
    2: {"DUST": ("2a1225", "5a2a4e", "8a4a78"), "CLOAK": ("2a0d24", "5a1f4c", "8e3a7a"), "SCARF": ("6e3a2a", "c08a5a"),
        "SKIN": ("a493b8", "dccbe6")},
    3: {"DUST": ("2b2833", "55506a", "807a96"), "CLOAK": ("1e1a2a", "3e3656", "645a86"), "SCARF": ("4a3a6e", "b39ae0"),
        "SKIN": ("8f88a8", "c4bed8"), "LEATHER": ("221510", "43291a", "6a4630")},
}


def apply(skin):
    defaults = {
        "DUST": (ex, ("DUST_DARK", "DUST", "DUST_LIGHT")), "CLOAK": (ce, ("CLOAK_DARK", "CLOAK", "CLOAK_LIGHT")),
        "SCARF": (ce, ("SCARF_DARK", "SCARF")), "SKIN": (ce, ("SKIN_DARK", "SKIN")),
        "LEATHER": (ce, ("LEATHER_DARK", "LEATHER", "LEATHER_LIGHT")),
    }
    saved = []
    for key, (module, names) in defaults.items():
        if key in skin:
            for name, colour in zip(names, skin[key]):
                saved.append((module, name, getattr(module, name)))
                setattr(module, name, rgb(colour))
    return saved


def save(tex, glow, name):
    tex.save(os.path.join(TEX, name + ".png"))
    g = np.asarray(glow).astype(np.float64)
    g[..., :3] *= g[..., 3:4] / 255.0
    g[..., 3] = np.where(g[..., 3] > 0, 255, 0)
    Image.fromarray(g.clip(0, 255).astype(np.uint8), "RGBA").save(os.path.join(TEX, name + "_glow.png"))


def main():
    for n, skin in SKINS.items():
        saved = apply(skin)
        root = ex.build()
        tex, glow, _ = mk.paint(root, MATERIALS, ex.TEX_W)
        save(tex, glow, "crescent_traveller_%d" % n)
        for module, name, value in saved:
            setattr(module, name, value)
        print("skin", n, "written")


if __name__ == "__main__":
    main()
