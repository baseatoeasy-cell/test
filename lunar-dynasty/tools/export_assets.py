"""
Writes every generated asset of Lunar Dynasty into src/main/resources/assets/lunardynasty:
armor + weapon geometry (AzureLib), textures and glow masks, item models with display transforms, 16x16 icons.
Usage: python3 export_assets.py [path/to/lunar-dynasty]
"""
import json
import os
import sys

import numpy as np
from PIL import Image

import armor
import display
import geokit as gk
import icons
import weapons
from materials import MATERIALS

ROOT = sys.argv[1] if len(sys.argv) > 1 else os.path.join(os.path.dirname(__file__), "..")
A = os.path.join(ROOT, "src/main/resources/assets/lunardynasty")
THEMES = ("enderite", "behemoth")
PIECES = ("helmet", "chestplate", "leggings", "boots")


def write_json(rel, data):
    path = os.path.join(A, rel)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(data, f, indent=2, ensure_ascii=False)
        f.write("\n")


def save_png(rel, img):
    path = os.path.join(A, rel)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    img.save(path)


def glowmask(glow):
    """AzureLib glow mask: opaque where the material glows (>= 40 %), transparent elsewhere."""
    g = np.asarray(glow).copy()
    on = g[..., 3] >= 102
    g[..., 3] = np.where(on, 255, 0)
    g[~on, :3] = 0
    return Image.fromarray(g, "RGBA")


def main():
    for theme in THEMES:
        roots = armor.build(theme)
        tex, glow, th = gk.paint(roots, MATERIALS, 128)
        write_json(f"geo/armor/{theme}_samurai_armor.geo.json",
                   gk.export_geo(roots, f"lunardynasty.{theme}_samurai_armor", 128, th, bounds=(2, 2.5, (0, 1, 0))))
        save_png(f"textures/armor/{theme}_samurai_armor.png", tex)
        save_png(f"textures/armor/{theme}_samurai_armor_glowmask.png", glowmask(glow))

        for kind, build in weapons.WEAPONS.items():
            root = build(theme)
            wtex, wglow, wh = gk.paint([root], MATERIALS, 64)
            name = f"{theme}_{kind}"
            write_json(f"geo/item/{name}.geo.json",
                       gk.export_geo([root], f"lunardynasty.{name}", 64, wh, bounds=(5, 5, (0, 1, 0))))
            save_png(f"textures/item/weapon/{name}.png", wtex)
            save_png(f"textures/item/weapon/{name}_glowmask.png", glowmask(wglow))
            write_json(f"models/item/{name}.json", {
                "parent": "builtin/entity",
                "gui_light": "front",
                "textures": {"particle": f"lunardynasty:item/weapon/{name}"},
                "display": display.weapon_display(kind, root),
            })

        for piece in PIECES:
            name = f"{theme}_samurai_{piece}"
            save_png(f"textures/item/{name}.png", icons.armor_icon(theme, piece))
            write_json(f"models/item/{name}.json", {"parent": "minecraft:item/generated",
                                                     "textures": {"layer0": f"lunardynasty:item/{name}"}})

    save_png("textures/item/lunar_upgrade_smithing_template.png", icons.template_icon())
    write_json("models/item/lunar_upgrade_smithing_template.json",
               {"parent": "minecraft:item/generated",
                "textures": {"layer0": "lunardynasty:item/lunar_upgrade_smithing_template"}})
    logo().save(os.path.join(ROOT, "src/main/resources/lunardynasty_logo.png"))
    print("assets written to", A)


def logo():
    """Mod list logo: the two helmets side by side, transparent background."""
    import helmets
    tiles = []
    for theme, yaw in (("enderite", -28), ("behemoth", 28)):
        root = helmets.build(theme)
        tex, glow, _ = gk.paint([root], MATERIALS, 128)
        sc = gk.Scene()
        sc.add_model([root], tex, glow)
        img, alpha, _ = sc.render(size=(256, 256), scale=10.5, yaw=yaw, pitch=12, center=(0, 29.5, 0),
                                  background=(0, 0, 0), halo=False, with_alpha=True)
        img = img.convert("RGBA")
        img.putalpha(alpha)
        tiles.append(img)
    out = Image.new("RGBA", (512, 256), (0, 0, 0, 0))
    out.alpha_composite(tiles[0], (0, 0))
    out.alpha_composite(tiles[1], (256, 0))
    return out


if __name__ == "__main__":
    main()
