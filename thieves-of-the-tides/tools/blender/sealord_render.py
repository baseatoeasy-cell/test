"""Renders the Lord of the Seas (tools/blender/sea_lord.blend) from several angles, for checking against the sheet.

    python3 tools/blender/sealord_render.py BLEND OUTDIR [--flat] [--engine EEVEE|CYCLES|WORKBENCH] [--poses]
"""
import math
import os
import sys

import bpy  # noqa: E402
from mathutils import Matrix, Vector, Euler

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

FLAT = {"coat": (0.12, 0.14, 0.18), "lining": (0.15, 0.45, 0.42), "bronze": (0.55, 0.42, 0.22), "belt": (0.22, 0.16, 0.12),
        "boot": (0.1, 0.1, 0.11), "glove": (0.1, 0.1, 0.1), "trousers": (0.15, 0.15, 0.17), "skin": (0.66, 0.5, 0.41),
        "hair": (0.13, 0.13, 0.15), "beard": (0.3, 0.3, 0.32), "felt": (0.09, 0.09, 0.11), "steel": (0.6, 0.62, 0.64),
        "blade": (0.1, 0.11, 0.13), "grip": (0.12, 0.1, 0.11), "eye": (0.4, 1.0, 0.9), "vest": (0.18, 0.18, 0.21),
        "sole": (0.07, 0.06, 0.06), "collar_glow": (0.2, 0.8, 0.72), "epaulet": (0.36, 0.27, 0.15), "brow": (0.06, 0.05, 0.05)}


def setup_materials(body, flat, tex=None, glow=None):
    from sealord_model import MATS
    if flat:
        for n in MATS:
            m = bpy.data.materials[n]
            m.use_nodes = True
            bsdf = m.node_tree.nodes["Principled BSDF"]
            c = FLAT[n]
            m.diffuse_color = (c[0], c[1], c[2], 1)
            bsdf.inputs["Base Color"].default_value = (c[0], c[1], c[2], 1)
            bsdf.inputs["Roughness"].default_value = 0.8
            if n in ("eye", "collar_glow"):
                bsdf.inputs["Emission Color"].default_value = (c[0], c[1], c[2], 1)
                bsdf.inputs["Emission Strength"].default_value = 4.0
            if n in ("bronze", "steel"):
                bsdf.inputs["Metallic"].default_value = 0.6
                bsdf.inputs["Roughness"].default_value = 0.45
        return
    body.data.materials.clear()
    body.data.uv_layers["UVMap"].active_render = True
    m = bpy.data.materials.new("skin")
    m.use_nodes = True
    nt = m.node_tree
    bsdf = nt.nodes["Principled BSDF"]
    t = nt.nodes.new("ShaderNodeTexImage")
    t.image = bpy.data.images.load(tex)
    t.interpolation = "Closest"
    nt.links.new(t.outputs["Color"], bsdf.inputs["Base Color"])
    bsdf.inputs["Roughness"].default_value = 0.85
    if glow:
        g = nt.nodes.new("ShaderNodeTexImage")
        g.image = bpy.data.images.load(glow)
        g.interpolation = "Closest"
        nt.links.new(g.outputs["Color"], bsdf.inputs["Emission Color"])
        bsdf.inputs["Emission Strength"].default_value = 3.0
    body.data.materials.append(m)
    for f in body.data.polygons:
        f.material_index = 0


def scene_setup(engine, res=(900, 1100), bg=(0.6, 0.62, 0.66)):
    sc = bpy.context.scene
    sc.render.engine = {"EEVEE": "BLENDER_EEVEE", "CYCLES": "CYCLES", "WORKBENCH": "BLENDER_WORKBENCH"}[engine]
    sc.render.resolution_x, sc.render.resolution_y = res
    sc.render.film_transparent = False
    if engine == "CYCLES":
        sc.cycles.samples = 48
        sc.cycles.device = "CPU"
        sc.cycles.use_denoising = True
    if engine == "WORKBENCH":
        sc.display.shading.light = "STUDIO"
        sc.display.shading.color_type = "MATERIAL" if True else "OBJECT"
    world = bpy.data.worlds.new("w")
    sc.world = world
    world.use_nodes = True
    world.node_tree.nodes["Background"].inputs[0].default_value = (*bg, 1)
    world.node_tree.nodes["Background"].inputs[1].default_value = 1.0
    for name, rot, energy in (("key", (math.radians(50), 0, math.radians(-30)), 4.5), ("fill", (math.radians(60), 0, math.radians(130)), 2.0),
                              ("rim", (math.radians(35), 0, math.radians(180)), 2.5)):
        L = bpy.data.lights.new(name, "SUN")
        L.energy = energy
        ob = bpy.data.objects.new(name, L)
        ob.rotation_euler = rot
        sc.collection.objects.link(ob)
    cam = bpy.data.objects.new("cam", bpy.data.cameras.new("cam"))
    cam.data.type = "ORTHO"
    cam.data.ortho_scale = 6.4
    sc.collection.objects.link(cam)
    sc.camera = cam
    return cam


def look(cam, yaw_deg, height=2.85, dist=12.0, pitch_deg=4.0):
    """Camera turning around the character: yaw 0 = in front of him (he faces -y)."""
    a = math.radians(yaw_deg)
    p = math.radians(pitch_deg)
    cam.location = Vector((math.sin(a) * dist * math.cos(p), -math.cos(a) * dist * math.cos(p), height + math.sin(p) * dist))
    d = Vector((0, 0, height)) - cam.location
    cam.rotation_euler = d.to_track_quat("-Z", "Y").to_euler()


def render(path):
    bpy.context.scene.render.filepath = path
    bpy.ops.render.render(write_still=True)


def set_visible(name, vis):
    ob = bpy.data.objects.get(name)
    if ob:
        ob.hide_render = not vis


def pose(rig, rots, offs=None):
    """Poses the rig from the game's convention: per bone (rx, ry, rz) about the model axes (Minecraft's, ZYX order),
    added at the bone's head; offsets in sixteenths of a block (Minecraft's model units)."""
    C = Matrix(((1, 0, 0), (0, 0, 1), (0, -1, 0)))      # Minecraft model axes -> Blender (x, y down, z front)
    for pb in rig.pose.bones:
        pb.rotation_mode = "QUATERNION"
        pb.rotation_quaternion = (1, 0, 0, 0)
        pb.location = (0, 0, 0)
    for name, (rx, ry, rz) in rots.items():
        pb = rig.pose.bones.get(name)
        if not pb:
            continue
        Rmc = Matrix.Rotation(rz, 3, "Z") @ Matrix.Rotation(ry, 3, "Y") @ Matrix.Rotation(rx, 3, "X")
        Rb = C @ Rmc @ C.inverted()
        Brest = pb.bone.matrix_local.to_3x3()
        pb.rotation_quaternion = (Brest.inverted() @ Rb @ Brest).to_quaternion()
    for name, (dx, dy, dz) in (offs or {}).items():
        pb = rig.pose.bones.get(name)
        if not pb:
            continue
        d = C @ Vector((dx, dy, dz)) / 16.0
        pb.location = pb.bone.matrix_local.to_3x3().inverted() @ d
    bpy.context.view_layer.update()


if __name__ == "__main__":
    blend, out = sys.argv[1], sys.argv[2]
    flat = "--flat" in sys.argv
    engine = sys.argv[sys.argv.index("--engine") + 1] if "--engine" in sys.argv else "EEVEE"
    bpy.ops.wm.open_mainfile(filepath=blend)
    body = bpy.data.objects["SeaLord"]
    tex = os.path.join(os.path.dirname(blend), "sea_lord_tex.png")
    glow = os.path.join(os.path.dirname(blend), "sea_lord_glow_tex.png")
    setup_materials(body, flat, tex if not flat else None, glow if not flat and os.path.exists(glow) else None)
    cam = scene_setup(engine)
    mask = body.modifiers.new("hide", "MASK")
    mask.vertex_group = "sabre"
    mask.invert_vertex_group = True
    bpy.ops.object.select_all(action="DESELECT")
    bpy.context.view_layer.objects.active = body
    while body.modifiers[0].name != "hide":
        bpy.ops.object.modifier_move_up(modifier="hide")
    os.makedirs(out, exist_ok=True)
    views = ((0, "front"),) if "--quick" in sys.argv else ((0, "front"), (35, "front34"), (90, "side"), (180, "back"))
    for yaw, name in views:
        look(cam, yaw)
        render(os.path.join(out, "view_%s.png" % name))


def mask_groups(body, hide):
    """Hides the vertices of the given vertex groups (the sabre in hand, or the one in the scabbard)."""
    for m in [m for m in body.modifiers if m.type == "MASK"]:
        body.modifiers.remove(m)
    for g in hide:
        mk = body.modifiers.new("hide_" + g, "MASK")
        mk.vertex_group = g
        mk.invert_vertex_group = True
    bpy.context.view_layer.objects.active = body
    for m in [m for m in body.modifiers if m.type == "MASK"]:
        bpy.ops.object.modifier_move_to_index(modifier=m.name, index=0)
