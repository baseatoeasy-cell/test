"""
Inventory icons in the exact style of Samurai Dynasty, without copying its art.

Samurai Dynasty's textures are "All Rights Reserved", so Lunar Dynasty ships none of them. Instead it ships colour
palettes, and Minecraft's own "paletted_permutations" atlas source (the system used for armor trims) recolours
Samurai Dynasty's Netherite icons on the player's computer when the game loads its textures:

    samurai_dynasty:item/netherite_samurai_helmet  ->  samurai_dynasty:item/netherite_samurai_helmet_ld_enderite

Only the lists of colours below come from Samurai Dynasty (the palette "keys"); each key colour is mapped to an
Enderite or Behemoth colour by hue group (neutral / cool / purple / warm / gem) and brightness.
"""
import colorsys
import json
import os

from PIL import Image

# colours used by Samurai Dynasty 0.0.51's textures (palette keys)
SD_ARMOR = ['e19900', 'ffe684', 'ffcd00', 'e16d00', '271c1d', '181112', '5a575a', '4c4143', '722b1c', '3c3232',
            '5b2400', 'ce1841', 'a7003e', '491d18', '1e0014', 'ffeb93', 'ffd800']
SD_KATANA = ['543149', '4a2940', '56394d', '262d31', 'ad8f82', 'd8cac4', '5d565d', '614258', '1b2228', '141b21',
             '160814', '19100c', '261913', '9e7091', '21282d', '0d0c0b', '0b1219', '231012', '4a3024', '3d4447',
             '2f2122', '322727', '706770', '867b86', '3b393b', '51444e', '4f3c3e', 'e9e9ec', 'dedee3', 'd8d8df',
             'd2d2da', 'c8c8d5']
SD_NAGINATA = ['724535', '86543d', '192026', '322727', '58332b', '1d2429', '51444e', '633a2f', '141b21', '4a2940',
               '56394d', '614258', '794b37', '1a2126', '1c2328', '706770', '835039', '61382b', '5a342a', '867b86',
               '57312b', '5d362d', '56312b', '734634', '58322b', '7f4d37', '5d362b', '976044', '4f3c3e', '6b3e2d',
               '9a6344', '744631', '9b6343', '5d565d', '74442c', '9b6344', '77472b', '9b6444', '71432c', '885539',
               '61382a', '663b2e', '804e38', '7d4d37', '6a3f31', '60382f', '4a2b27', '412824']
SD_TEMPLATE = ['555c4e', '60665b', '677067', '454940', '4e5348', '0890b1', '35d0f6', '11b1d8']

# brightness ramps per hue group: (position 0..1, colour)
RAMPS = {
    "enderite": {
        "neutral": [(0, "01110e"), (0.12, "032620"), (0.25, "05372f"), (0.4, "0b4d42"), (0.55, "17695b"),
                    (0.75, "349988"), (0.9, "8cf4e2"), (1, "d6fff7")],
        "cool": [(0, "01110e"), (0.1, "032620"), (0.2, "05372f"), (0.3, "0b4d42"), (0.45, "105e51"),
                 (0.7, "349988"), (0.88, "8cf4e2"), (1, "e0fffa")],
        "purple": [(0, "01110e"), (0.15, "032620"), (0.3, "0b4d42"), (0.4, "105e51"), (0.6, "258474"),
                   (0.8, "5cc7b5"), (1, "b8fff3")],
        "warm": [(0, "021a16"), (0.2, "05372f"), (0.35, "0b4d42"), (0.5, "1b6b5c"), (0.75, "258474"),
                 (0.87, "349988"), (0.95, "5cc7b5"), (1, "c4fff4")],
        "gem": [(0, "349988"), (0.6, "5cd6c4"), (0.8, "b8fff3"), (1, "e0fffa")],
    },
    "behemoth": {
        "neutral": [(0, "0a060d"), (0.12, "170f1c"), (0.25, "221829"), (0.4, "33273f"), (0.55, "4a3b58"),
                    (0.75, "8a4bb8"), (0.9, "d58bff"), (1, "f3e6ff")],
        "cool": [(0, "0a060d"), (0.1, "120c17"), (0.2, "1b1422"), (0.3, "2a2033"), (0.45, "3a2e47"),
                 (0.7, "8a3ce0"), (0.88, "d58bff"), (1, "ffd3fb")],
        "purple": [(0, "0a060d"), (0.15, "1b0f22"), (0.3, "33193f"), (0.45, "5a2a78"), (0.65, "8a4bb8"),
                   (0.85, "c78bff"), (1, "f3e6ff")],
        "warm": [(0, "0f0a13"), (0.2, "1b1422"), (0.35, "33193f"), (0.5, "5a2a78"), (0.75, "6e3592"),
                 (0.87, "8a3ce0"), (0.95, "b16ef0"), (1, "f3e6ff")],
        "gem": [(0, "8a3ce0"), (0.6, "ff8fe8"), (0.8, "ffd3fb"), (1, "fff0fd")],
    },
    # the lunar template: Samurai Dynasty's template stone -> Behemoth stone, its cyan arrow -> glowing moon violet
    "lunar": {
        "neutral": [(0, "0a060d"), (0.25, "1b1422"), (0.35, "2a2033"), (0.45, "3e3150"), (0.6, "5f4c70"),
                    (1, "c7a6e6")],
        "cool": [(0, "33193f"), (0.6, "8a3ce0"), (0.8, "c78bff"), (0.95, "ffd3fb"), (1, "fff0fd")],
    },
}


def hex_rgb(h):
    return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4))


def ramp(stops, t):
    t = max(0.0, min(1.0, t))
    for (p0, c0), (p1, c1) in zip(stops, stops[1:]):
        if p0 <= t <= p1:
            k = (t - p0) / max(1e-9, p1 - p0)
            a, b = hex_rgb(c0), hex_rgb(c1)
            return tuple(round(a[i] + (b[i] - a[i]) * k) for i in range(3))
    return hex_rgb(stops[-1][1])


def group(h, s, v):
    hd = h * 360
    if s < 0.12 or v < 0.1:
        return "neutral"
    if s > 0.8 and v > 0.6 and (hd > 330 or hd < 10):
        return "gem"
    if 170 <= hd <= 265:
        return "cool"
    if 265 < hd <= 345:
        return "purple"
    return "warm"


def recolour(key, theme):
    ramps = RAMPS[theme]
    out = []
    for hx in key:
        r, g, b = (c / 255 for c in hex_rgb(hx))
        h, s, v = colorsys.rgb_to_hsv(r, g, b)
        grp = group(h, s, v)
        if grp not in ramps:
            grp = "neutral"
        pos = v
        if grp == "warm":
            pos -= max(0.0, 45 - h * 360) / 300      # orange/brown a bit darker than gold
        out.append(ramp(ramps[grp], pos))
    return out


def strip(colours):
    im = Image.new("RGBA", (len(colours), 1))
    for i, c in enumerate(colours):
        im.putpixel((i, 0), (*(hex_rgb(c) if isinstance(c, str) else c), 255))
    return im


# atlas sources: (Samurai Dynasty textures, key name, key colours, {suffix: theme})
SOURCES = [
    (["samurai_dynasty:item/netherite_samurai_helmet", "samurai_dynasty:item/netherite_samurai_chestplate",
      "samurai_dynasty:item/netherite_samurai_leggings", "samurai_dynasty:item/netherite_samurai_boots"],
     "sd_armor", SD_ARMOR, {"ld_enderite": "enderite", "ld_behemoth": "behemoth"}),
    (["samurai_dynasty:item/katana_netherite"], "sd_katana", SD_KATANA,
     {"ld_enderite": "enderite", "ld_behemoth": "behemoth"}),
    (["samurai_dynasty:item/naginata_netherite"], "sd_naginata", SD_NAGINATA,
     {"ld_enderite": "enderite", "ld_behemoth": "behemoth"}),
    (["samurai_dynasty:item/spirit_upgrade_smithing_template"], "sd_template", SD_TEMPLATE, {"ld_lunar": "lunar"}),
]


def sprite(texture, suffix):
    """Id of the recoloured sprite generated by Minecraft."""
    return f"{texture}_{suffix}"


def write(resources):
    pal_dir = os.path.join(resources, "assets/lunardynasty/textures/palettes")
    os.makedirs(pal_dir, exist_ok=True)
    sources = []
    for textures, name, key, perms in SOURCES:
        assert len(set(key)) == len(key), name
        strip(key).save(os.path.join(pal_dir, f"{name}_key.png"))
        permutations = {}
        for suffix, theme in perms.items():
            strip(recolour(key, theme)).save(os.path.join(pal_dir, f"{name}_{theme}.png"))
            permutations[suffix] = f"lunardynasty:palettes/{name}_{theme}"
        sources.append({"type": "paletted_permutations", "textures": textures,
                        "palette_key": f"lunardynasty:palettes/{name}_key", "permutations": permutations})
    atlas = os.path.join(resources, "assets/minecraft/atlases/blocks.json")
    os.makedirs(os.path.dirname(atlas), exist_ok=True)
    with open(atlas, "w", encoding="utf-8") as f:
        json.dump({"sources": sources}, f, indent=2)
        f.write("\n")


def preview(sd_jar_dir, out_path):
    """Local check only (needs an extracted Samurai Dynasty jar): what the recoloured icons will look like."""
    tiles = []
    for textures, name, key, perms in SOURCES:
        for suffix, theme in perms.items():
            mapping = {hex_rgb(k): c for k, c in zip(key, recolour(key, theme))}
            for tex in textures:
                path = os.path.join(sd_jar_dir, "assets/samurai_dynasty/textures", tex.split(":")[1] + ".png")
                im = Image.open(path).convert("RGBA")
                px = im.load()
                for y in range(im.height):
                    for x in range(im.width):
                        p = px[x, y]
                        if p[3] and p[:3] in mapping:
                            px[x, y] = (*mapping[p[:3]], p[3])
                scale = 8 if im.width == 16 else 4
                tiles.append(im.resize((im.width * scale, im.height * scale), Image.NEAREST))
    w = sum(t.width for t in tiles) + 8 * len(tiles)
    sheet = Image.new("RGBA", (w, max(t.height for t in tiles)), (60, 58, 70, 255))
    x = 0
    for t in tiles:
        sheet.alpha_composite(t, (x, 0))
        x += t.width + 8
    sheet.save(out_path)


if __name__ == "__main__":
    import sys
    preview(sys.argv[1], sys.argv[2])
