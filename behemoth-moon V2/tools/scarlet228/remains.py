"""v2.28.0 - the human skeleton redrawn (Alexandre 14/12: the shoulders did not join, the bones were badly made):
lying on its back, head to the north, every bone joined to the next; a skull with its eye sockets."""
import json, os, random, sys
sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "scarlet227"))
from PIL import Image
import assets as A227  # noqa: E402  (el, w, paths)

el, w, A = A227.el, A227.w, A227.A


def rot(origin, angle):
    return {"angle": angle, "axis": "y", "origin": origin}


sk = []
# skull: the cranium (its top face drawn with the sockets), the cheekbones, the jaw toward the chest
cr = el([6, 0, -2.5], [10, 3.5, 1.5])
cr["faces"]["up"]["texture"] = "#crane"
cr["faces"]["up"]["uv"] = [0, 0, 16, 16]
sk += [cr, el([6.25, 0, 1.5], [9.75, 2.2, 2.5]), el([6.75, 0, 2.5], [9.25, 1.1, 3.8])]
# neck, collarbones, the heads of the shoulder blades
sk += [el([7.5, 0.4, 4], [8.5, 1.4, 5.5]), el([3.5, 1.2, 5.5], [12.5, 2, 6.5]),
       el([3, 0.4, 5], [4.6, 2, 7]), el([11.4, 0.4, 5], [13, 2, 7])]
# spine and breastbone; four pairs of arched ribs, narrowing
sk += [el([7.5, 0.4, 5.5], [8.5, 1.4, 16]), el([7.5, 2.2, 6.5], [8.5, 3, 11])]
for i, z in enumerate((7, 8.5, 10, 11.5)):
    x0 = 4.5 + (0.5 if i == 3 else 0)
    sk += [el([x0, 0.3, z], [x0 + 1, 2.2, z + 0.9]), el([x0 + 0.5, 2.0, z], [7.6, 2.8, z + 0.9]),
           el([16 - x0 - 1, 0.3, z], [16 - x0, 2.2, z + 0.9]), el([8.4, 2.0, z], [16 - x0 - 0.5, 2.8, z + 0.9])]
# pelvis: the two wings and the sacrum
sk += [el([5, 0, 15], [7.5, 2, 17.5]), el([8.5, 0, 15], [11, 2, 17.5]), el([7.5, 0.4, 15.5], [8.5, 1.6, 18])]
# left arm along the body; right forearm folded over the belly (the bones turned about the elbow stay on it)
sk += [el([3.25, 0.4, 6.5], [4.25, 1.4, 13]), el([3, 0.2, 12.5], [4.5, 1.6, 13.5]),
       el([3.25, 0.4, 13.5], [4.25, 1.2, 19]), el([2.75, 0, 19], [4.75, 0.8, 21.5])]
sk += [el([11.75, 0.4, 6.5], [12.75, 1.4, 13]), el([11.5, 0.2, 12.5], [13, 1.6, 13.5]),
       el([11.75, 0.4, 13.5], [12.75, 1.2, 19], rot=rot([12.25, 0.8, 13.5], -22.5)),
       el([11.25, 0, 19], [13.25, 0.8, 21.5], rot=rot([12.25, 0.8, 13.5], -22.5))]
# legs: thighs, knees, shins, feet with the toes up
for x in (5.75, 9.25):
    sk += [el([x, 0.4, 17.5], [x + 1, 1.4, 24.5]), el([x - 0.25, 0.3, 24.5], [x + 1.25, 1.7, 25.5]),
           el([x, 0.4, 25.5], [x + 1, 1.3, 30.5]), el([x - 0.5, 0, 30.5], [x + 1.5, 2.5, 32])]
model = {"parent": "minecraft:block/block", "ambientocclusion": False,
         "textures": {"os": A227.BONE, "crane": "behemothmoon:block/crane_blanchi", "particle": A227.BONE},
         "elements": sk}
w(os.path.join(A, "models", "block", "squelette_humain.json"), model)

# the skull seen from above: bone, two deep sockets, the nasal hole, the cranial seam
rnd = random.Random(2282)
bone = Image.open(os.path.join(A, "textures", "block", "os_blanchi.png")).convert("RGBA")
im = bone.copy()
for (x, y) in [(4, 9), (5, 9), (4, 10), (5, 10), (6, 10), (10, 9), (11, 9), (10, 10), (11, 10), (9, 10)]:
    im.putpixel((x, y), (40, 32, 28, 255))
for (x, y) in [(4, 8), (5, 8), (10, 8), (11, 8)]:
    im.putpixel((x, y), (120, 108, 92, 255))
for (x, y) in [(7, 12), (8, 12), (8, 13), (7, 13)]:
    im.putpixel((x, y), (60, 50, 44, 255))
for y in range(1, 7):
    im.putpixel((8 if y % 2 else 7, y), (150, 138, 120, 255))
im.save(os.path.join(A, "textures", "block", "crane_blanchi.png"))
print(len(sk), "elements")
