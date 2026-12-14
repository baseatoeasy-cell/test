"""Ateliers de fin de jeu, lot 2 (Alexandre's board 02, "La vie au camp"): the Valcornes' trough, the mist lighthouse,
the basalt seismograph, the jade loom, the islands' drying rack, the tempering press. Textures and block models; the
moving parts (the press's screw and plate, the fish on the rack, the dial's needle, the water's level) come from
their renderers."""
import json, math, os, random, sys
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HERE, "..", "scarlet228"))
from workshops import box  # noqa: E402
sys.path.insert(0, HERE)
from lot1 import jit, fill, save, bevel, model, marble  # noqa: E402

rnd = random.Random(3002)
# ---------------------------------------------------------------- textures
im = fill((214, 206, 182), 6)  # the Vale's pale stone, carved blocks
for y in range(16):
    for x in range(16):
        if y % 8 == 7 or (x + (4 if (y // 8) % 2 else 0)) % 8 == 7:
            im.putpixel((x, y), jit((160, 152, 130), 4))
save(im, "camp_pierre_val")
im = fill((196, 172, 128), 5)  # pale Vale wood
for x in range(16):
    for y in range(16):
        if x % 5 == 0:
            im.putpixel((x, y), jit((164, 140, 98), 4))
save(im, "camp_bois_val")
save(fill((70, 200, 190), 8), "camp_eau_turquoise")
im = fill((96, 150, 60), 12)
for _ in range(18):
    im.putpixel((rnd.randint(0, 15), rnd.randint(0, 15)), jit((130, 190, 80), 10))
save(im, "camp_mousse")
im = fill((226, 222, 206), 5)  # antler/horn
for y in range(0, 16, 5):
    for x in range(16):
        im.putpixel((x, y), jit((72, 190, 170), 5))
save(im, "camp_corne")
save(bevel(fill((40, 210, 160), 10), (190, 255, 230, 255), (10, 120, 90, 255)), "camp_gemme_jade")
im = fill((200, 200, 214), 4)  # silver fittings
save(bevel(im, (240, 240, 250, 255), (120, 120, 140, 255)), "camp_argent")
im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))  # the lighthouse's lantern pane
for x in range(16):
    for y in range(16):
        e = x in (0, 15) or y in (0, 15) or x == 7 or y == 7
        im.putpixel((x, y), (90, 50, 150, 255) if e else jit((214, 150, 255), 18))
save(im, "camp_lanterne")
dark = Image.new("RGBA", (16, 16))
for x in range(16):
    for y in range(16):
        r, g, b, a = im.getpixel((x, y))
        dark.putpixel((x, y), (int(r * 0.45), int(g * 0.4), int(b * 0.55), a))
save(dark, "camp_lanterne_eteinte")
im = fill((60, 30, 110), 4)  # the banner with its crescent
for x in range(16):
    for y in range(16):
        d = math.hypot(x - 7.5, y - 6.5)
        if 3.0 < d < 4.6 and x < 9:
            im.putpixel((x, y), (230, 226, 245, 255))
for x in range(16):
    if x % 4 < 2:
        im.putpixel((x, 15), (0, 0, 0, 0))
save(im, "camp_banniere")
im = fill((44, 42, 46), 4)  # basalt blocks
for y in range(16):
    for x in range(16):
        if y % 5 == 4 or x % 6 == 5:
            im.putpixel((x, y), jit((28, 26, 30), 3))
        elif y % 5 == 0:
            im.putpixel((x, y), jit((64, 62, 66), 3))
save(im, "camp_basalte")
save(bevel(fill((190, 140, 60), 8), (250, 210, 120, 255), (110, 76, 26, 255)), "camp_laiton")
im = fill((170, 96, 60), 8)  # copper feet, with green patina
for _ in range(14):
    im.putpixel((rnd.randint(0, 15), rnd.randint(0, 15)), jit((70, 150, 120), 10))
save(im, "camp_cuivre")
im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))  # the seismograph's dial
for x in range(16):
    for y in range(16):
        d = math.hypot(x - 7.5, y - 12)
        if d < 7.5 and y <= 12:
            im.putpixel((x, y), (190, 140, 60, 255) if d > 6.4 else jit((236, 224, 196), 4))
for a in range(0, 181, 30):
    r = math.radians(a)
    x, y = int(7.5 - math.cos(r) * 5.8), int(12 - math.sin(r) * 5.8)
    im.putpixel((x, y), (60, 40, 30, 255))
save(im, "camp_cadran")
save(bevel(fill((230, 40, 44), 12), (255, 150, 150, 255), (120, 10, 16, 255)), "camp_cristal_rouge")
save(bevel(fill((70, 30, 32), 5), (110, 60, 60, 255), (40, 14, 16, 255)), "camp_cristal_eteint")
save(bevel(fill((240, 150, 40), 10), (255, 220, 140, 255), (150, 80, 10, 255)), "camp_cristal_dort")
save(bevel(fill((235, 36, 40), 12), (255, 150, 150, 255), (120, 10, 16, 255)), "camp_cristal_eveil")
save(bevel(fill((255, 235, 225), 8), (255, 255, 255, 255), (255, 120, 90, 255)), "camp_cristal_fore")
save(fill((200, 30, 26), 6), "camp_aiguille")
im = fill((40, 150, 130), 8)  # the jade cloth, with its pattern
for x in range(16):
    for y in range(16):
        if (x + y) % 8 == 0 or (x - y) % 8 == 0:
            im.putpixel((x, y), jit((210, 236, 200), 6))
save(im, "camp_etoffe")
im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))  # the warp threads
for x in range(1, 16, 2):
    for y in range(16):
        im.putpixel((x, y), jit((236, 230, 214), 6))
save(im, "camp_fils")
im = fill((230, 226, 240), 8)  # the salt in the rack's tray
save(im, "camp_sel_blanc")
im = fill((210, 40, 30), 14)  # the press's glowing plate
save(bevel(im, (255, 140, 90, 255), (120, 10, 10, 255)), "camp_plaque_rouge")
im = fill((110, 20, 26), 5)  # its red banners
for x in range(16):
    for y in range(16):
        if x in (0, 15):
            im.putpixel((x, y), (200, 150, 60, 255))
save(im, "camp_banniere_rouge")
im = Image.new("RGBA", (16, 16))  # the screw's thread
for y in range(16):
    for x in range(16):
        im.putpixel((x, y), jit((90, 88, 96), 3) if (y + x // 4) % 3 else jit((50, 48, 54), 2))
save(im, "camp_vis")
im = bevel(fill((206, 206, 220), 4), (246, 246, 255, 255), (120, 120, 140, 255))
for x in range(16):
    for y in range(16):
        if 3.2 < math.hypot(x - 7.5, y - 7.5) < 5.2 and math.hypot(x - 9.5, y - 6.5) > 4.2:
            im.putpixel((x, y), (60, 50, 90, 255))
save(im, "camp_embleme_croissant")

# ---------------------------------------------------------------- models
CP = "behemothmoon:block/crescent_planks"
CL = "behemothmoon:block/crescent_log"
# the Valcornes' trough: carved pale stone, moss and vines, a jade gem in front, turquoise water, two horns
model("abreuvoir", {"pierre": "behemothmoon:block/camp_pierre_val", "eau": "behemothmoon:block/camp_eau_turquoise", "mousse": "behemothmoon:block/camp_mousse",
                    "corne": "behemothmoon:block/camp_corne", "gemme": "behemothmoon:block/camp_gemme_jade"},
      [box([0, 0, 2], [16, 2, 14], "#pierre"), box([0, 2, 2], [16, 8, 4], "#pierre"), box([0, 2, 12], [16, 8, 14], "#pierre"),
       box([0, 2, 4], [2, 8, 12], "#pierre"), box([14, 2, 4], [16, 8, 12], "#pierre"),
       box([6.5, 3, 1.6], [9.5, 6, 2], "#gemme"), box([0, 7.5, 2], [5, 8.3, 4.5], "#mousse"), box([11, 7.5, 11.5], [16, 8.3, 14], "#mousse"),
       box([0.5, 8, 6.5], [2.5, 10.5, 9.5], "#corne"), box([-0.5, 10, 7], [1.5, 12.5, 9], "#corne"), box([-1.5, 12, 7.2], [0.5, 14.5, 8.8], "#corne"), box([-1.5, 14.5, 7.5], [-0.2, 16.5, 8.5], "#corne"), box([-1, 16.5, 7.7], [0, 18, 8.3], "#corne"), box([13.5, 8, 6.5], [15.5, 10.5, 9.5], "#corne"), box([14.5, 10, 7], [16.5, 12.5, 9], "#corne"), box([15.5, 12, 7.2], [17.5, 14.5, 8.8], "#corne"), box([16.2, 14.5, 7.5], [17.5, 16.5, 8.5], "#corne"), box([16, 16.5, 7.7], [17, 18, 8.3], "#corne")])
for lvl, h in ((1, 3.0), (2, 4.2), (3, 5.4), (4, 6.6)):
    model("abreuvoir_eau_%d" % lvl, {"eau": "behemothmoon:block/camp_eau_turquoise"}, [box([2, 2, 4], [14, h, 12], "#eau")])
# the mist lighthouse (two blocks high): a frame of crescent wood on a silver-cornered plinth, a violet lantern, a roof,
# a crescent on top, banners with crescents
ph = [box([1, 0, 1], [15, 2, 15], "#planches"), box([0.5, 0, 0.5], [3, 2.5, 3], "#argent"), box([13, 0, 0.5], [15.5, 2.5, 3], "#argent"),
      box([0.5, 0, 13], [3, 2.5, 15.5], "#argent"), box([13, 0, 13], [15.5, 2.5, 15.5], "#argent"),
      box([2.5, 2, 2.5], [4.5, 14, 4.5], "#bois"), box([11.5, 2, 2.5], [13.5, 14, 4.5], "#bois"), box([2.5, 2, 11.5], [4.5, 14, 13.5], "#bois"), box([11.5, 2, 11.5], [13.5, 14, 13.5], "#bois"),
      box([4.5, 2, 4.5], [11.5, 13.5, 11.5], "#planches"), box([2, 13.5, 2], [14, 15, 14], "#argent"),
      box([3.5, 15, 3.5], [12.5, 21, 12.5], "#lanterne"),
      box([3, 15, 3], [4, 21, 4], "#argent"), box([12, 15, 3], [13, 21, 4], "#argent"), box([3, 15, 12], [4, 21, 13], "#argent"), box([12, 15, 12], [13, 21, 13], "#argent"),
      box([1, 21, 1], [15, 22.5, 15], "#planches"), box([3, 22.5, 3], [13, 24, 13], "#planches"), box([5.5, 24, 5.5], [10.5, 25.5, 10.5], "#planches"),
      box([0, 22, 0], [2, 23.5, 2], "#argent"), box([14, 22, 0], [16, 23.5, 2], "#argent"), box([0, 22, 14], [2, 23.5, 16], "#argent"), box([14, 22, 14], [16, 23.5, 16], "#argent"),
      box([7, 25.5, 7.5], [9, 26.5, 8.5], "#argent"), box([6, 26.5, 7.5], [7.5, 30.5, 8.5], "#argent"), box([7.5, 29.5, 7.5], [9.5, 31, 8.5], "#argent"), box([7.5, 26, 7.5], [9, 27.5, 8.5], "#argent"),
      {"from": [5, 4, 2.4], "to": [11, 12.5, 2.4], "faces": {"north": {"texture": "#banniere", "uv": [0, 0, 16, 16]}, "south": {"texture": "#banniere", "uv": [0, 0, 16, 16]}}},
      {"from": [5, 4, 13.6], "to": [11, 12.5, 13.6], "faces": {"north": {"texture": "#banniere", "uv": [0, 0, 16, 16]}, "south": {"texture": "#banniere", "uv": [0, 0, 16, 16]}}}]
for d in ph[11]["faces"].values():
    d["forge_data"] = {"block_light": 15, "sky_light": 15}
PH_TEX = {"planches": CP, "bois": CL, "argent": "behemothmoon:block/camp_argent", "lanterne": "behemothmoon:block/camp_lanterne",
          "banniere": "behemothmoon:block/camp_banniere"}
model("phare", PH_TEX, ph)
dim = json.loads(json.dumps(ph))
for d in dim[11]["faces"].values():
    d.pop("forge_data", None)
model("phare_eteint", dict(PH_TEX, lanterne="behemothmoon:block/camp_lanterne_eteinte"), dim)
# the basalt seismograph: a basalt case on copper feet, its brass dial in front, three red crystals in brass sockets
sis = [box([0.5, 0, 0.5], [3, 2, 3], "#cuivre"), box([13, 0, 0.5], [15.5, 2, 3], "#cuivre"), box([0.5, 0, 13], [3, 2, 15.5], "#cuivre"),
       box([13, 0, 13], [15.5, 2, 15.5], "#cuivre"), box([1, 1, 1], [15, 10, 15], "#basalte"), box([2, 10, 2], [14, 11, 14], "#basalte"),
       box([3.5, 3, 0.4], [12.5, 9, 1], "#laiton"), box([0.6, 3, 3], [1.2, 9, 4.5], "#laiton"), box([14.8, 3, 3], [15.4, 9, 4.5], "#laiton")]
dial = {"from": [4, 3.5, 0.3], "to": [12, 8.5, 0.3], "faces": {"north": {"texture": "#cadran", "uv": [0, 5, 16, 13]}}}
sis.append(dial)
for i, (x0, h) in enumerate(((3, 3.5), (6.5, 5.0), (10, 7.0))):
    sis.append(box([x0, 11, 6], [x0 + 3, 12, 9], "#laiton"))
    for look in ("eteint", "dort", "eveil", "fore"):
        c = box([x0 + 0.6, 12, 6.6], [x0 + 2.4, 12 + h, 8.4], "#cristal")
        if look != "eteint":
            for d in c["faces"].values():
                d["forge_data"] = {"block_light": 15, "sky_light": 15}
        model("sismographe_cristal_%d_%s" % (i + 1, look), {"cristal": "behemothmoon:block/camp_cristal_" + look}, [c])
model("sismographe_aiguille", {"aiguille": "behemothmoon:block/camp_aiguille"}, [box([7.75, 4.1, 0.05], [8.25, 7.7, 0.25], "#aiguille")])
model("sismographe", {"basalte": "behemothmoon:block/camp_basalte", "cuivre": "behemothmoon:block/camp_cuivre", "laiton": "behemothmoon:block/camp_laiton",
                      "cadran": "behemothmoon:block/camp_cadran", "cristal": "behemothmoon:block/camp_cristal_rouge"}, sis)
# the jade loom: a frame of pale wood with vines, the warp, the cloth falling over its front, a spool, a jade gem
lo = [box([0.5, 0, 2], [3, 14, 4.5], "#bois"), box([13, 0, 2], [15.5, 14, 4.5], "#bois"), box([0.5, 0, 11.5], [3, 12, 14], "#bois"),
      box([13, 0, 11.5], [15.5, 12, 14], "#bois"), box([0.5, 12, 2], [15.5, 14, 4.5], "#bois"), box([0.5, 10, 11.5], [15.5, 12, 14], "#bois"),
      box([3, 4, 2.5], [13, 5.5, 13.5], "#bois"),
      {"from": [3, 5.5, 3.2], "to": [13, 12, 11.8], "rotation": {"origin": [8, 5.5, 3.2], "axis": "x", "angle": -22.5},
       "faces": {"north": {"texture": "#fils", "uv": [0, 0, 16, 16]}, "south": {"texture": "#fils", "uv": [0, 0, 16, 16]}}},
      box([3, 0.5, 1.4], [13, 5.5, 2], "#etoffe"), box([3, 5.5, 1.4], [13, 6, 4], "#etoffe"),
      box([12.5, 12, 11.5], [15, 15, 14], "#fil_bobine"), box([6.5, 7, 13.9], [9.5, 10, 14.4], "#gemme"),
      box([0.5, 13.5, 2], [4, 14.3, 4.5], "#mousse"), box([12, 11.5, 11.5], [15.5, 12.3, 14], "#mousse")]
model("metier_jade", {"bois": "behemothmoon:block/camp_bois_val", "fils": "behemothmoon:block/camp_fils", "etoffe": "behemothmoon:block/camp_etoffe",
                      "fil_bobine": "behemothmoon:block/camp_etoffe", "gemme": "behemothmoon:block/camp_gemme_jade", "mousse": "behemothmoon:block/camp_mousse"}, lo)
# the islands' drying rack: two A-legs of crescent wood, a beam with three cords (the fish are its renderer's), a tray
se = [box([0.5, 0, 6.5], [3, 16, 9.5], "#bois"), box([13, 0, 6.5], [15.5, 16, 9.5], "#bois"),
      box([-0.5, 0, 3], [3.5, 2, 13], "#planches"), box([12.5, 0, 3], [16.5, 2, 13], "#planches"),
      box([0.5, 14, 7], [15.5, 16, 9], "#planches"), box([0, 13, 6], [3.5, 16.5, 10], "#embleme"), box([12.5, 13, 6], [16, 16.5, 10], "#embleme"), box([0.5, 4, 6.2], [3, 5, 9.8], "#argent"), box([13, 4, 6.2], [15.5, 5, 9.8], "#argent"),
      box([3, 1, 4], [13, 3, 12], "#planches"), box([3.5, 3, 4.5], [12.5, 3.5, 11.5], "#sel")]
for x0 in (4.5, 7.5, 10.5):
    se.append(box([x0, 11, 7.7], [x0 + 0.5, 14, 8.3], "#corde"))
model("sechoir", {"bois": CL, "planches": CP, "argent": "behemothmoon:block/camp_argent", "sel": "behemothmoon:block/camp_sel_blanc", "embleme": "behemothmoon:block/camp_embleme_croissant",
                  "corde": "behemothmoon:block/camp_fils"}, se)
# the tempering press: a basalt frame with brass corners, red banners, the hot plate on its anvil-bed; the screw and its
# head come down at the end of each cycle (renderer); here at rest
pr = [box([0, 0, 0], [16, 3, 16], "#basalte"), box([0.5, 3, 0.5], [3.5, 15, 3.5], "#basalte"), box([12.5, 3, 0.5], [15.5, 15, 3.5], "#basalte"),
      box([0.5, 3, 12.5], [3.5, 15, 15.5], "#basalte"), box([12.5, 3, 12.5], [15.5, 15, 15.5], "#basalte"), box([0, 14, 0], [16, 16, 16], "#basalte"),
      box([4, 3, 4], [12, 5, 12], "#laiton"), box([5, 5, 5], [11, 6.5, 11], "#plaque"),
      {"from": [4, 6, 3.4], "to": [12, 13, 3.4], "faces": {"north": {"texture": "#banniere", "uv": [4, 0, 12, 16]}}},
      {"from": [4, 6, 12.6], "to": [12, 13, 12.6], "faces": {"south": {"texture": "#banniere", "uv": [4, 0, 12, 16]}}}]
for x0, z0 in ((0, 0), (13, 0), (0, 13), (13, 13)):
    pr.append(box([x0, 0, z0], [x0 + 3, 3.5, z0 + 3], "#cuivre"))
for d in pr[7]["faces"].values():
    d["forge_data"] = {"block_light": 15, "sky_light": 15}
# the screw, its bar, its cap and the ram under the frame: the renderer turns it and brings it down 4/16 on the plate
model("presse_trempe_vis", {"laiton": "behemothmoon:block/camp_laiton", "vis": "behemothmoon:block/camp_vis", "cuivre": "behemothmoon:block/camp_cuivre"},
      [box([6.5, 12, 6.5], [9.5, 21, 9.5], "#vis"), box([1.5, 19, 7], [14.5, 20.5, 9], "#laiton"), box([0, 18.7, 6.6], [2, 20.8, 9.4], "#cuivre"),
       box([14, 18.7, 6.6], [16, 20.8, 9.4], "#cuivre"), box([6, 19, 6], [10, 21.5, 10], "#laiton"), box([5, 10.5, 5], [11, 12, 11], "#laiton")])
model("presse_trempe", {"basalte": "behemothmoon:block/camp_basalte", "laiton": "behemothmoon:block/camp_laiton", "plaque": "behemothmoon:block/camp_plaque_rouge",
                        "vis": "behemothmoon:block/camp_vis", "banniere": "behemothmoon:block/camp_banniere_rouge", "cuivre": "behemothmoon:block/camp_cuivre"}, pr)
print("lot 2 drawn")
