"""Previews of the Admiral (Workbench, a second a view): the four views of the sheet, close-ups, and the short film to
judge before anything is built in the game.

    python3 tools/blender/admiral_preview.py RAW.blend OUTDIR views|grey|heads|video [fps]

views: front, three-quarters, side, back in his flat colours (the sheet's), orthographic; grey: the same in matte grey
(the shapes alone); heads: close-ups; video: the film (admiral_film.py).
"""
import math
import os
import sys

import bpy  # noqa: E402
from mathutils import Vector  # noqa: E402

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)

GREY = (0.6, 0.6, 0.61, 1.0)
BG = (0.62, 0.64, 0.72)


def setup(res, grey=False):
    sc = bpy.context.scene
    sc.render.engine = "BLENDER_WORKBENCH"
    sc.render.resolution_x, sc.render.resolution_y = res
    sc.render.resolution_percentage = 100
    sh = sc.display.shading
    sh.light = "STUDIO"
    sh.studio_light = "Default"
    sh.color_type = "MATERIAL"
    sh.show_cavity = True
    sh.cavity_type = "WORLD"
    sh.cavity_ridge_factor = 0.5
    sh.cavity_valley_factor = 0.8
    sh.show_specular_highlight = False
    sc.display.render_aa = "16"
    world = bpy.data.worlds.new("w")
    sc.world = world
    world.color = BG
    sc.view_settings.view_transform = "Standard"
    if grey:
        for m in bpy.data.materials:
            m.diffuse_color = (0.9, 0.2, 0.15, 1.0) if m.name in ("eye", "ember") else GREY
    for m in bpy.data.materials:
        m.roughness = 1.0
        m.metallic = 0.0
    cam = bpy.data.objects.get("cam") or bpy.data.objects.new("cam", bpy.data.cameras.new("cam"))
    if cam.name not in sc.collection.objects:
        sc.collection.objects.link(cam)
    cam.data.type = "ORTHO"
    sc.camera = cam
    return cam


def show_sabre(body, drawn):
    """The drawn sabre (and the fist on it) or the sheathed hilt (and the open hand): one of each pair shown."""
    for mod in list(body.modifiers):
        if mod.type == "MASK":
            body.modifiers.remove(mod)
    hide = ("hilt_sheathed", "palm_r") if drawn else ("sabre", "fist_r")
    grp = body.vertex_groups.get("_hidden") or body.vertex_groups.new(name="_hidden")
    idx = {body.vertex_groups[n].index for n in hide if n in body.vertex_groups}
    grp.remove([v.index for v in body.data.vertices])
    grp.add([v.index for v in body.data.vertices if any(g.group in idx and g.weight > 0.5 for g in v.groups)], 1.0, "REPLACE")
    mask = body.modifiers.new("hide", "MASK")
    mask.vertex_group = "_hidden"
    mask.invert_vertex_group = True
    bpy.context.view_layer.objects.active = body
    while body.modifiers[0].name != "hide":
        bpy.ops.object.modifier_move_up(modifier="hide")


def look(cam, yaw, target, dist, pitch=0.0, scale=5.4):
    a, p = math.radians(yaw), math.radians(pitch)
    t = Vector(target)
    cam.location = t + Vector((math.sin(a) * math.cos(p), -math.cos(a) * math.cos(p), math.sin(p))) * dist
    cam.rotation_euler = (t - cam.location).to_track_quat("-Z", "Y").to_euler()
    cam.data.ortho_scale = scale


def shot(path):
    bpy.context.scene.render.filepath = path
    bpy.ops.render.render(write_still=True)


if __name__ == "__main__":
    blend, out, what = sys.argv[1], sys.argv[2], sys.argv[3]
    bpy.ops.wm.open_mainfile(filepath=blend)
    body = bpy.data.objects["Admiral"]
    os.makedirs(out, exist_ok=True)
    if what in ("views", "grey"):
        cam = setup((760, 1000), grey=what == "grey")
        show_sabre(body, False)
        for yaw, name in ((0, "front"), (-35, "front34"), (-90, "side"), (180, "back")):
            look(cam, yaw, (0, 0, 2.2), 12.0, scale=5.0)
            shot(os.path.join(out, "%s_%s.png" % (what, name)))
    elif what == "heads":
        cam = setup((800, 800))
        show_sabre(body, False)
        for yaw, pitch, name in ((0, 2, "head_front"), (-35, 4, "head_34"), (-90, 2, "head_side"), (150, 10, "head_back")):
            look(cam, yaw, (0, -0.05, 3.9), 8.0, pitch=pitch, scale=1.5)
            shot(os.path.join(out, "%s.png" % name))
    elif what == "drawn":
        cam = setup((760, 1000))
        show_sabre(body, True)
        for yaw, name in ((0, "front"), (-35, "front34")):
            look(cam, yaw, (0, 0, 2.2), 12.0, scale=5.0)
            shot(os.path.join(out, "drawn_%s.png" % name))
