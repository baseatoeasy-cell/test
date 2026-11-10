"""Isometric preview of a block model JSON (only north / west / up faces, like the inventory icon).
Usage: python3 tools/render_model.py <model.json> <textures dir> <out.png> [size]"""
import json
import math
import sys
from pathlib import Path

from PIL import Image, ImageDraw

SHADE = {'up': 1.0, 'north': 0.8, 'west': 0.6}


def project(p, s, ox, oy):
    x, y, z = p
    sx = (-x + z) * math.cos(math.radians(30)) * s
    sy = (-y) * s - (x + z) * 0.5 * s
    return ox + sx, oy + sy


def face_corners(face, f, t):
    """Returns a function (u in [0,1], v in [0,1]) -> 3D point, following Minecraft's uv orientation."""
    (x1, y1, z1), (x2, y2, z2) = f, t
    if face == 'north':
        return lambda u, v: (x2 - u * (x2 - x1), y2 - v * (y2 - y1), z1)
    if face == 'west':
        return lambda u, v: (x1, y2 - v * (y2 - y1), z1 + u * (z2 - z1))
    if face == 'up':
        return lambda u, v: (x1 + u * (x2 - x1), y2, z1 + v * (z2 - z1))
    raise ValueError(face)


def main(model_path, tex_dir, out, size=256):
    model = json.load(open(model_path))
    textures = {}
    for key, ref in model['textures'].items():
        name = ref.split(':')[-1].split('/')[-1]
        textures[key] = Image.open(Path(tex_dir) / f'{name}.png').convert('RGBA')
    s = size / 30.0
    ox, oy = size, size * 1.5
    img = Image.new('RGBA', (size * 2, size * 2), (0, 0, 0, 0))
    draw = ImageDraw.Draw(img)
    quads = []
    for el in model['elements']:
        f, t = el['from'], el['to']
        for face, data in el['faces'].items():
            if face not in SHADE:
                continue
            tex = textures[data['texture'].lstrip('#')]
            u1, v1, u2, v2 = data['uv']
            fn = face_corners(face, f, t)
            nu, nv = int(abs(u2 - u1)), int(abs(v2 - v1))
            for j in range(nv):
                for i in range(nu):
                    tu = int(min(u1, u2) + i) if u2 > u1 else int(u1 - 1 - i)
                    tv = int(min(v1, v2) + j) if v2 > v1 else int(v1 - 1 - j)
                    r, g, b, a = tex.getpixel((tu, tv))
                    if a == 0:
                        continue
                    k = SHADE[face]
                    color = (int(r * k), int(g * k), int(b * k), 255)
                    pts3 = [fn(i / nu, j / nv), fn((i + 1) / nu, j / nv), fn((i + 1) / nu, (j + 1) / nv), fn(i / nu, (j + 1) / nv)]
                    cx = sum(p[0] for p in pts3) / 4
                    cy = sum(p[1] for p in pts3) / 4
                    cz = sum(p[2] for p in pts3) / 4
                    depth = cx + cz - cy
                    quads.append((depth, [project(p, s, ox, oy) for p in pts3], color))
    quads.sort(key=lambda q: -q[0])
    for _, pts, color in quads:
        draw.polygon(pts, fill=color, outline=color)
    img = img.crop(img.getbbox())
    scale = (size * 0.9) / max(img.size)
    img = img.resize((max(1, int(img.width * scale)), max(1, int(img.height * scale))), Image.LANCZOS)
    final = Image.new('RGBA', (size, size), (0, 0, 0, 0))
    final.paste(img, ((size - img.width) // 2, (size - img.height) // 2), img)
    final.save(out)
    print('wrote', out)


if __name__ == '__main__':
    main(sys.argv[1], sys.argv[2], sys.argv[3], int(sys.argv[4]) if len(sys.argv) > 4 else 256)
