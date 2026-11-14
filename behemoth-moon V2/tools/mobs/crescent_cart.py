"""The Crescent travellers' wheelbarrow: an old cart of dark star-wood with brass fittings, one wheel at the back, two long
handles that the explorer holds behind him, and the whole camp piled in it: a rolled violet tent tied with leather,
its poles, a bedroll, a crate, a cooking pot and a lantern on a pole that glows violet."""
import numpy as np

import crescent_explorer as ce  # noqa: F401
from modelkit import Cube, Part
from materials import MATERIALS, finish, face_light, smooth_noise, rgb

NAME = "crescent_cart"
CLASS = "CrescentCart"
TEX_W = 128
PREVIEW_SCALE = 9

PLANK_DARK, PLANK, PLANK_LIGHT = rgb("2a1a12"), rgb("4e3322"), rgb("70503a")
CANVAS_DARK, CANVAS = rgb("3d2766"), rgb("6c4fa3")
IRON_DARK, IRON = rgb("1e1e26"), rgb("45454f")


def planks(face, w, h, cube, rng):
    n = smooth_noise(rng, h, w, 1.5)
    col = PLANK_DARK * (1 - n[..., None]) + PLANK_LIGHT * n[..., None]
    col = col * 0.7 + PLANK * 0.3
    col *= face_light(face, h, w)[..., None]
    if face in ("front", "back", "left", "right", "top") and h >= 3:
        for yy in range(2, h, 3):
            col[yy, :] *= 0.7               # plank seams
    return finish(col)


def wheel(face, w, h, cube, rng):
    rgba, g = planks(face, w, h, cube, rng)
    if face in ("left", "right") and w >= 5 and h >= 5:
        yy, xx = np.mgrid[0:h, 0:w]
        cy, cx = (h - 1) / 2, (w - 1) / 2
        r = np.sqrt((yy - cy) ** 2 + (xx - cx) ** 2)
        rgba[..., 3] = np.where(r <= max(cy, cx) + 0.3, 255, 0)
        rim = (r > max(cy, cx) - 1.0) & (r <= max(cy, cx) + 0.3)
        rgba[rim, :3] = ce.BRASS_DARK
        spokes = (np.abs(yy - cy) < 0.6) | (np.abs(xx - cx) < 0.6)
        rgba[spokes & (r < max(cy, cx) - 1.0), :3] = PLANK_LIGHT
        rgba[int(cy), int(cx), :3] = ce.BRASS_LIGHT
    elif face in ("front", "back", "top", "bottom"):
        rgba[..., 3] = 0                     # only the two discs show: the wheel looks round from every side
    return rgba, g


def canvas(face, w, h, cube, rng):
    n = smooth_noise(rng, h, w, 1.5)
    col = CANVAS_DARK * (1 - n[..., None]) + CANVAS * n[..., None]
    col *= face_light(face, h, w)[..., None]
    if face in ("front", "back", "top", "bottom") and w >= 8:
        for xx in (2, w - 3):
            col[:, xx] = ce.LEATHER_DARK          # leather ties
    return finish(col)


def iron(face, w, h, cube, rng):
    n = smooth_noise(rng, h, w, 1.0)
    col = IRON_DARK * (1 - n[..., None]) + IRON * n[..., None]
    col *= face_light(face, h, w)[..., None]
    return finish(col)


MATERIALS.update({"ca_planks": planks, "ca_wheel": wheel, "ca_canvas": canvas, "ca_iron": iron})


def build():
    # the wheel turns around its axle (x axis), at the back (+z); front (-z) faces the explorer
    wheel_part = Part("wheel", (0, -4.5, 9), cubes=[
        Cube((-1, -4.5, -4.5), (2, 9, 9), "ca_wheel"),
    ])
    cargo = Part("head", (0, -4, 0), cubes=[
        Cube((-5, -4, -6), (10, 4, 4), "ca_canvas"),            # rolled tent
        Cube((-4, -3, -1), (8, 3, 3), "cr_bedroll"),
        Cube((-1, -5, 2), (5, 5, 5), "ca_planks"),                # crate
        Cube((-4.5, -3, 3), (3, 3, 3), "ca_iron"),               # cooking pot
        Cube((-5.5, -1.5, -8), (1, 1, 14), "cr_leather"),         # tent poles
        Cube((-6, -1.5, -8), (1, 1, 14), "ca_planks"),
    ], children=[
        Part("lantern_pole", (4, -5, 5), (0, 0, 0), cubes=[
            Cube((-0.5, -10, -0.5), (1, 10, 1), "ca_planks"),
            Cube((-1.5, -9, -1.5), (3, 3, 3), "cr_cage"),
            Cube((-1, -8.5, -1), (2, 2, 2), "cr_orb"),
            Cube((-2, -10, -2), (4, 1, 4), "cr_brass"),
        ]),
    ])
    tub = Part("tub", (0, -4.5, 9), (-14, 0, 0), cubes=[
        Cube((-6, -1, -18), (12, 1, 16), "ca_planks"),           # floor, just above the axle
        Cube((-6.5, -6, -18), (1, 6, 16), "ca_planks"),          # sides
        Cube((5.5, -6, -18), (1, 6, 16), "ca_planks"),
        Cube((-6, -6, -19), (12, 6, 1), "ca_planks"),            # front board
        Cube((-6, -4, -2), (12, 4, 1), "ca_planks"),             # back board (lower, toward the wheel)
        Cube((-7, -6.5, -19.5), (14, 1, 1), "cr_brass"),         # brass rim
        Cube((-7, -6.5, -2.5), (14, 1, 1), "cr_brass"),
        Cube((-7, 0, -10), (1, 4, 1), "ca_planks"),              # resting legs
        Cube((6, 0, -10), (1, 4, 1), "ca_planks"),
        # the handles: two long poles forward, toward the explorer
        Cube((-5.5, -2, -31), (1, 1, 14), "ca_planks"),
        Cube((4.5, -2, -31), (1, 1, 14), "ca_planks"),
        Cube((-5.7, -2.2, -32), (1, 1, 2), "cr_leather"),
        Cube((4.3, -2.2, -32), (1, 1, 2), "cr_leather"),
        # the wheel's fork
        Cube((-2.5, -1, -3), (1, 2, 4), "ca_iron"),
        Cube((1.5, -1, -3), (1, 2, 4), "ca_iron"),
    ], children=[Part("cargo_mount", (0, -1, -10), children=[cargo])])
    return Part("body_root", (0, 24, 0), children=[wheel_part, tub])


ANIMS = {}

SETUP_ANIM = """
        this.root().getAllParts().forEach(ModelPart::resetPose);
        this.root.getChild("body_root").getChild("wheel").xRot = entity.wheelAngle(ageInTicks - entity.tickCount);
        // handles up while he pulls it, resting on its feet when he lets go
        this.root.getChild("body_root").getChild("tub").xRot = entity.tilt(ageInTicks - entity.tickCount);
        this.head.getChild("lantern_pole").zRot = (float) Math.sin(ageInTicks * 0.12F) * 0.06F;
"""
