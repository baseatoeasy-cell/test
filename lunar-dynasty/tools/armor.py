"""
Full samurai armor: kabuto + menpo (helmet), do + sode + kote (chestplate), obi + kusazuri + haidate (leggings,
the skirt follows the body), suneate + feet (boots).

Rendered as classic Minecraft armor models (HumanoidModel, generated into ArmorMeshes.java by export_assets.py) so
that vanilla AND Epic Fight draw them. Slots: HEAD -> armorHead, CHEST -> armorBody + arms,
LEGS -> armorWaist (drawn on the body part) + legs, FEET -> boots.
Every visible face sits at least 0.25px outside the player's skin overlay (hat +0.5, jacket/sleeves/pants +0.25)
so the skin never shows through. Right limbs are designed, left limbs are their mirror image.
Design pivots: arms (+-5, 22, 0) like vanilla, legs (+-2, 12, 0).
"""
from geokit import Bone, Cube, sym, mirror_x
import helmets
from helmets import crescent_cells, column_runs

T = helmets.THEMES


def mirrored(bone, name, pivot=None):
    out = Bone(name, pivot if pivot is not None else (-bone.pivot[0], bone.pivot[1], bone.pivot[2]))
    for c in bone.cubes:
        out.cubes.append(Cube(mirror_x(c.origin, c.size), c.size, c.mat, c.inflate, c.seed + 1000))
    return out


def body(t, theme):
    b = Bone("armorBody", (0, 24, 0))
    b.box((-4.5, 12.5, -2.5), (9, 12, 5), t["plate_dark"])               # do (cuirass core)
    b.box((-4.5, 21, -3), (9, 3, 1), t["plate"])                          # munaita (chest plate)
    b.box((-3.5, 23.5, -3.25), (7, 1, 1), t["trim"])                      # neck rim
    for k in range(4):                                                    # horizontal lames, flaring out
        y = 19.25 - 1.75 * k
        b.box((-4.5, y, -3 - 0.25 * k), (9, 2, 1), t["lame"], seed=k)
        b.box((-4.5, y, 2 + 0.25 * k), (9, 2, 1), t["lame"], seed=10 + k)
    b.box((-4.5, 21, 2), (9, 3, 1), t["plate"])                           # back plate
    sym(b, (4.25, 13, -2.25), (1, 10, 5), t["plate_dark"])               # side plates
    sym(b, (1.5, 23.75, -2.75), (3, 1, 6), t["trim"])                     # watagami (shoulder straps)
    if theme == "enderite":
        b.box((-0.5, 20.25, -3.75), (1, 3, 1), t["crystal"])              # Enderite crystal on the chest
        b.box((-1.5, 21.25, -3.75), (3, 1, 1), t["crystal"])
        b.box((-1, 19, 3.25), (2, 2, 1), t["trim"])                        # agemaki knot on the back
        b.box((-0.5, 17.5, 3.5), (1, 2, 1), t["trim"])
    else:
        for x, y, h in column_runs(crescent_cells(outer=(21.4, 2.7), inner=(22.4, 2.4), x_range=(-3, 3), y_range=(17, 25))):
            b.box((x, y, -3.75), (1, h, 1), t["moon"], seed=x)            # crescent moon on the chest
        for i, (x, y, h, z) in enumerate(((-2.75, 19.5, 3, 3.25), (-0.5, 20, 4, 3.5), (1.75, 19, 3, 3.25))):
            b.box((x, y, z), (1, h, 1), t["crystal"], seed=i)             # crystal shards on the back
            b.box((x + 0.1, y + h - 0.1, z + 0.1), (1, 1, 1), t["crystal"], inflate=-0.3, seed=i + 5)
    return Bone("bipedBody", (0, 24, 0), children=[b])


def right_arm(t, theme):
    a = Bone("armorRightArm", (-5, 22, 0))
    a.box((-9, 22.5, -3), (6, 2, 6), t["plate"])                          # shoulder cap
    a.box((-9.75, 23.25, -3.5), (2, 1, 7), t["trim"])                     # sode top bar
    for k in range(4):                                                    # sode: laced lames
        a.box((-9.75 - 0.25 * k, 21.5 - 1.75 * k, -3.5), (2, 2, 7), t["lame"], seed=k)
    a.box((-8.75, 17, -2.5), (5, 6, 5), t["dark"])                        # sleeve
    a.box((-8.75, 12.5, -2.5), (5, 5, 5), t["plate_dark"])                # kote (forearm guard)
    a.box((-9, 12, -3), (6, 1, 6), t["trim"])                             # cuffs
    a.box((-9, 16.5, -3), (6, 1, 6), t["trim"])
    if theme == "enderite":
        a.box((-11, 19.25, -0.5), (1, 1, 1), t["crystal"])                # crystal stud on the sode
    else:
        a.box((-11, 19.0, -0.5), (1, 1, 1), t["moon"])
        a.box((-7.0, 24.25, -0.75), (1, 2, 1), t["crystal"], seed=3)      # shards on the shoulder
        a.box((-5.75, 24.25, 0.5), (1, 1, 1), t["crystal"], seed=4)
    return a


def waist(t, theme):
    w = Bone("armorWaist", (0, 24, 0))
    w.box((-5, 12, -3), (10, 1, 6), t["dark"])                            # obi belt
    w.box((-1, 11.5, -3.5), (2, 2, 1), t["trim"])                         # knot
    for j in range(3):                                                    # kusazuri: front, back, sides
        y = 10.5 - 1.75 * j
        sym(w, (0.25, y, -3 - 0.25 * j), (4.25, 2, 1), t["lame"], seed=j)
        sym(w, (0.25, y, 2 + 0.25 * j), (4.25, 2, 1), t["lame"], seed=j + 5)
        sym(w, (4.75 + 0.25 * j, y, -2.25), (1, 2, 4.5), t["lame"], seed=j + 9)
    if theme == "behemoth":
        w.box((-0.5, 11.75, -4), (1, 1, 1), t["moon"])
    else:
        w.box((-0.5, 11.75, -4), (1, 1, 1), t["crystal"])
    return Bone("bipedWaist", (0, 24, 0), children=[w])


def right_leg(t, theme):
    l = Bone("armorRightLeg", (-2, 12, 0))
    l.box((-4.5, 6, -2.5), (4.5, 6, 5), t["dark"])                        # hakama
    l.box((-4.5, 8, -3), (4.5, 2, 1), t["lame"], seed=1)                  # haidate (thigh apron)
    l.box((-4.5, 6.25, -3.25), (4.5, 2, 1), t["lame"], seed=2)
    return l


def right_boot(t, theme):
    f = Bone("armorRightBoot", (-2, 12, 0))
    f.box((-4.5, 1, -2.5), (4.5, 5, 5), t["dark"])                        # kyahan (calf wrap)
    f.box((-4.5, 1.5, -3), (4.5, 4, 1), t["plate_dark"])                  # suneate base
    for x in (-4.2, -2.75, -1.3):
        f.box((x, 1.5, -3.25), (1, 4, 1), t["plate"], inflate=-0.1)        # splints
    f.box((-4.75, 1.5, -1.5), (1, 4, 3), t["plate"])                      # outer splint
    f.box((-4.5, 5.5, -3.5), (4.5, 2, 1), t["trim"])                      # tateage (knee guard)
    f.box((-4.5, -0.25, -3), (4.5, 2, 5.5), t["plate_dark"])              # kogake (foot)
    f.box((-4.5, 0.75, -3.25), (4.5, 1, 1), t["trim"])                    # strap
    if theme == "enderite":
        f.box((-2.75, 6.0, -3.85), (1, 1, 1), t["crystal"])
    else:
        f.box((-2.75, 6.0, -3.85), (1, 2, 1), t["crystal"], seed=2)
    return f


def build(theme):
    t = T[theme]
    head = helmets.build(theme)                                            # bipedHead -> armorHead
    ra = right_arm(t, theme)
    la = mirrored(ra, "armorLeftArm")
    rl, rb = right_leg(t, theme), right_boot(t, theme)
    ll, lb = mirrored(rl, "armorLeftLeg"), mirrored(rb, "armorLeftBoot")
    return [
        head,
        body(t, theme),
        Bone("bipedRightArm", (-5, 22, 0), children=[ra]),
        Bone("bipedLeftArm", (5, 22, 0), children=[la]),
        waist(t, theme),
        Bone("bipedRightLeg", (-2, 12, 0), children=[rl, rb]),
        Bone("bipedLeftLeg", (2, 12, 0), children=[ll, lb]),
    ]
