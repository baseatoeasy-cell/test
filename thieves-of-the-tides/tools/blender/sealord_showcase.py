"""Presentation renders of the Lord of the Seas: turnaround, portrait, Brise-Horizon, rig poses, at night.

    python3 tools/blender/sealord_showcase.py BLEND OUTDIR
"""
import math
import os
import sys

import bpy  # noqa: E402
import bmesh
from mathutils import Vector

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
sys.path.insert(0, os.path.dirname(HERE))
import sealord_render as R  # noqa: E402


def aura_preview(sc):
    """What the in-game aura is meant to look like (it will be drawn by the renderer, animated): turquoise streams of
    sea water winding up around him, glowing droplets rising, rings on the ground at his feet."""
    import random
    rnd = random.Random(3)
    m = bpy.data.materials.new("aura_mat")
    m.use_nodes = True
    nt = m.node_tree
    for n in list(nt.nodes):
        nt.nodes.remove(n)
    outn = nt.nodes.new("ShaderNodeOutputMaterial")
    em = nt.nodes.new("ShaderNodeEmission")
    em.inputs["Color"].default_value = (0.08, 0.85, 0.7, 1)
    em.inputs["Strength"].default_value = 1.4
    tr = nt.nodes.new("ShaderNodeBsdfTransparent")
    mix = nt.nodes.new("ShaderNodeMixShader")
    mix.inputs[0].default_value = 0.32
    nt.links.new(tr.outputs[0], mix.inputs[1])
    nt.links.new(em.outputs[0], mix.inputs[2])
    nt.links.new(mix.outputs[0], outn.inputs[0])
    try:
        m.surface_render_method = "BLENDED"
    except Exception:
        pass
    bm = bmesh.new()
    for k in range(3):
        a0 = k * 2 * math.pi / 3
        prev = None
        steps = 60
        for i in range(steps + 1):
            u = i / steps
            a = a0 + u * 1.8 * math.pi
            r = 1.3 + 0.35 * math.sin(u * 5 + k)
            z = 0.15 + u * 4.3
            w = 0.1 * math.sin(u * math.pi) + 0.012
            c = Vector((math.cos(a) * r, math.sin(a) * r, z))
            t = Vector((-math.sin(a), math.cos(a), 0.0))
            up = Vector((0, 0, 1)).cross(t).normalized()
            v1 = bm.verts.new(c + Vector((0, 0, w)))
            v2 = bm.verts.new(c - Vector((0, 0, w)))
            if prev:
                bm.faces.new([prev[0], prev[1], v2, v1])
            prev = (v1, v2)
    for i in range(70):
        a = rnd.random() * 2 * math.pi
        r = 0.7 + rnd.random() * 1.3
        c = Vector((math.cos(a) * r, math.sin(a) * r, rnd.random() * 4.6))
        s = 0.015 + rnd.random() * 0.02
        bmesh.ops.create_cube(bm, size=s * 2, matrix=__import__("mathutils").Matrix.Translation(c))
    for rr in (1.1, 1.5, 1.9):
        ring_in, ring_out = [], []
        for i in range(48):
            a = 2 * math.pi * i / 48
            ring_in.append(bm.verts.new((math.cos(a) * rr, math.sin(a) * rr, 0.02)))
            ring_out.append(bm.verts.new((math.cos(a) * (rr + 0.05), math.sin(a) * (rr + 0.05), 0.02)))
        for i in range(48):
            j = (i + 1) % 48
            bm.faces.new([ring_in[i], ring_in[j], ring_out[j], ring_out[i]])
    me = bpy.data.meshes.new("aura")
    bm.to_mesh(me)
    me.materials.append(m)
    ob = bpy.data.objects.new("aura", me)
    sc.collection.objects.link(ob)


def main():
    blend, out = sys.argv[1], sys.argv[2]
    os.makedirs(out, exist_ok=True)
    bpy.ops.wm.open_mainfile(filepath=blend)
    body = bpy.data.objects["SeaLord"]
    rig = bpy.data.objects["SeaLordRig"]
    d = os.path.dirname(blend)
    R.setup_materials(body, False, os.path.join(d, "sea_lord_tex.png"), os.path.join(d, "sea_lord_glow_tex.png"))
    cam = R.scene_setup("EEVEE", res=(900, 1100))
    sc = bpy.context.scene
    only = sys.argv[3].split(",") if len(sys.argv) > 3 else ["views", "portrait", "sabre", "poses", "night"]

    # ---- turnaround, the sabre in its scabbard
    R.mask_groups(body, ["sabre"])
    if "views" in only:
        for yaw, name in ((0, "front"), (35, "front34"), (90, "side"), (180, "back")):
            R.look(cam, yaw)
            R.render(os.path.join(out, "view_%s.png" % name))
    # ---- portrait
    if "portrait" in only:
        cam.data.ortho_scale = 1.9
        sc.render.resolution_x, sc.render.resolution_y = 900, 900
        R.look(cam, 25, height=4.78, pitch_deg=2)
        R.render(os.path.join(out, "portrait.png"))
    # ---- poses, with the rig (keyframes of the first version, in the game's convention)
    if "poses" in only:
        import make_sealord as MS
        MS.build_anims()
        cam.data.ortho_scale = 6.6
        sc.render.resolution_x, sc.render.resolution_y = 700, 900
        for name, anim, t, drawn in (("stance", "stance", 0, True), ("draw", "draw", 16, True), ("cut1", "attack1", 11, True),
                                     ("cut2", "attack2", 15, True), ("walk", "walk", 10, False), ("kneel", "death", 40, True)):
            rot, off = MS.pose_at(anim, t)
            # the epaulettes stay level (as the game's model does)
            for s in ("r", "l"):
                a = rot.get("arm_" + s, (0, 0, 0))
                rot["epaulette_" + s] = (-a[0] * 0.75, -a[1] * 0.5, -a[2] * 0.75)
            R.pose(rig, rot, off)
            R.mask_groups(body, ["hilt_sheathed"] if drawn else ["sabre"])
            R.look(cam, 30, height=2.7)
            R.render(os.path.join(out, "pose_%s.png" % name))
        R.pose(rig, {}, {})
    # ---- night: the glow of his eyes, of the collar's edge and of the crack in the blade
    if "night" in only:
        import make_sealord as MS
        MS.build_anims()
        rot, off = MS.pose_at("stance", 0)
        R.pose(rig, rot, off)
        R.mask_groups(body, ["hilt_sheathed"])
        sc.world.node_tree.nodes["Background"].inputs[0].default_value = (0.01, 0.015, 0.03, 1)
        sc.world.node_tree.nodes["Background"].inputs[1].default_value = 1.0
        for ob in sc.objects:
            if ob.type == "LIGHT":
                ob.data.energy *= 0.06
                ob.data.color = (0.55, 0.65, 1.0)
        aura_preview(sc)
        cam.data.ortho_scale = 8.0
        sc.render.resolution_x, sc.render.resolution_y = 1000, 1100
        R.look(cam, 20, height=2.9)
        R.render(os.path.join(out, "night.png"))
        for ob in [o for o in sc.objects if o.name.startswith("aura")]:
            bpy.data.objects.remove(ob)
        R.pose(rig, {}, {})
    # ---- Brise-Horizon alone
    if "sabre" in only:
        me = body.data.copy()
        bm = bmesh.new()
        bm.from_mesh(me)
        gi = body.vertex_groups["sabre"].index
        dl = bm.verts.layers.deform.active
        kill = [v for v in bm.verts if v[dl].get(gi, 0.0) < 0.5]
        bmesh.ops.delete(bm, geom=kill, context="VERTS")
        bm.to_mesh(me)
        sab = bpy.data.objects.new("sabre_only", me)
        sc.collection.objects.link(sab)
        body.hide_render = True
        for ob in sc.objects:
            if ob.type == "LIGHT":
                ob.data.energy = 4.0
                ob.data.color = (1, 1, 1)
        sc.world.node_tree.nodes["Background"].inputs[0].default_value = (0.32, 0.33, 0.36, 1)
        lo = Vector((min(v.co[i] for v in me.vertices) for i in range(3)))
        hi = Vector((max(v.co[i] for v in me.vertices) for i in range(3)))
        c = (lo + hi) / 2
        cam.data.ortho_scale = 3.6
        sc.render.resolution_x, sc.render.resolution_y = 1400, 700
        cam.location = c + Vector((-6, 0, 0.0))
        cam.rotation_euler = (math.pi / 2, 0.0, -math.pi / 2)        # looking along +x, z up: the flat of the blade
        R.render(os.path.join(out, "sabre.png"))


if __name__ == "__main__":
    main()
