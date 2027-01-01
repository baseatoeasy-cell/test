"""The two items made with Behemoth Moon: the Basalt Cannonball and the Crescent Sails. Run: python tools/make_behemoon_items.py"""
import json, math, os, random
from art import mix, outline, ramp, save, sprite
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = (22, 14, 18, 255)
rng = random.Random(7)


def ball():
    img = sprite(32); px = img.load(); r = ramp((58, 48, 54), 7, 0.9)
    # cracks that glow: a few broken lines across the stone
    veins = [((9, 13), (14, 16), (13, 21), (17, 25)), ((14, 16), (20, 14), (23, 18)), ((18, 7), (20, 14)), ((20, 14), (25, 11))]
    def vein(x, y):
        best = 9
        for v in veins:
            for (ax, ay), (bx, by) in zip(v, v[1:]):
                t = max(0, min(1, ((x - ax) * (bx - ax) + (y - ay) * (by - ay)) / ((bx - ax) ** 2 + (by - ay) ** 2)))
                best = min(best, math.hypot(x - ax - t * (bx - ax), y - ay - t * (by - ay)))
        return best
    for y in range(32):
        for x in range(32):
            d = math.hypot(x - 16, y - 16.5) / 10.5
            if d > 1: continue
            l = math.hypot(x - 12.0, y - 12.0) / 10.5
            c = r[max(0, 6 - int(min(6, l * 4.6)))]
            if rng.random() < 0.14: c = mix(c[:3], (20, 16, 20), 0.35)
            if d > 0.86 and (x - 16) + (y - 16.5) > 0: c = r[0]
            v = vein(x, y)
            if v < 0.62: c = (255, 214, 96)
            elif v < 1.15: c = (240, 110, 30)
            elif v < 1.9: c = mix(c[:3], (170, 44, 20), 0.55)
            px[x, y] = tuple(c[:3]) + (255,)
    return outline(img, OUT)


def sails():
    img = sprite(32); px = img.load()
    cloth = ramp((206, 214, 232), 6, 0.45); wood = ramp((122, 92, 66), 5, 0.6); moon = ramp((56, 122, 200), 5, 0.45)
    # the yard above, the cloth billowing under it, its foot curved
    for y in range(7, 29):
        for x in range(4, 28):
            t = (y - 7) / 21
            edge = 4 + 1.2 * math.sin(t * math.pi)
            foot = 27.5 - 3.2 * math.sin((x - 4) / 23 * math.pi)
            if x < edge or x > 31 - edge or y > foot: continue
            s = 0.5 + 0.5 * math.cos((x - 11) / 14 * math.pi) * 0.9 - 0.35 * abs(t - 0.45)
            if x in (11, 20): s -= 0.28                       # the seams
            c = cloth[max(0, min(5, int(s * 6)))]
            a, b = math.hypot(x - 15.5, y - 16.0), math.hypot(x - 18.6, y - 15.0)
            if a < 6.2 and b > 5.0: c = moon[max(0, min(4, int(s * 4)))]
            px[x, y] = tuple(c[:3]) + (255,)
    for x in range(2, 30):
        for k, y in enumerate((4, 5, 6)): px[x, y] = tuple(wood[3 - k][:3]) + (255,)
    for x in (6, 11, 16, 20, 25):                              # the lashings
        for y in (4, 5, 6, 7): px[x, y] = (226, 210, 168, 255) if y < 7 else (176, 158, 118, 255)
    return outline(img, OUT)


if __name__ == "__main__":
    for name, img in (("basalt_cannonball", ball()), ("crescent_sails", sails())):
        save(img, "item", name + ".png")
        p = os.path.join(ROOT, "src/main/resources/assets/thieves_tides/models/item", name + ".json")
        json.dump({"parent": "minecraft:item/generated", "textures": {"layer0": "thieves_tides:item/" + name}}, open(p, "w"), indent=2)
