"""1.2.0 - the clips of the Backpack of Vesh, from those of the Heliorite one (python3 tools/vesh.py)."""
from PIL import Image
T = "src/main/resources/assets/behemoon_backpacks/textures/block/"
V = [(14, 10, 14), (44, 20, 22), (104, 30, 18), (214, 92, 26), (255, 214, 120)]
im = Image.open(T + "heliorite_clips.png").convert("RGBA"); px = im.load(); L = lambda p: .299 * p[0] + .587 * p[1] + .114 * p[2]
v = [L(px[x, y]) for y in range(im.height) for x in range(im.width) if px[x, y][3]]; lo, hi = min(v), max(v)
for y in range(im.height):
    for x in range(im.width):
        p = px[x, y]
        if p[3]:
            t = (L(p) - lo) / (hi - lo) * (len(V) - 1); i = min(int(t), len(V) - 2); f = t - i
            px[x, y] = tuple(round(V[i][k] + (V[i + 1][k] - V[i][k]) * f) for k in range(3)) + (p[3],)
im.save(T + "vesh_clips.png")
