"""Exports the painted Lord of the Seas (sea_lord.blend) for the game.

    python3 tools/blender/sealord_export.py BLEND

Writes assets/thieves_tides/models/entity/sea_lord.slm (read by client/SeaLordMesh.java) and copies the painted
textures to textures/entity/sea_lord.png and sea_lord_glow.png.

The file (gzip, big-endian, as java.io.DataInputStream reads it), in Minecraft's model space (sixteenths of a block,
y down, feet at y = 24, facing -z):
    int magic 'SLM3', int version
    int bones;  per bone: UTF name, int parent (-1 for the root), float x, y, z of its head
    int verts;  per vertex: float x, y, z, then four (short bone, float weight)
    int tris;   per triangle: three shorts (vertices), six floats (u, v of each corner, v from the top),
                short bone that shows or hides it (-1: always drawn), byte 1 if it may glow
"""
import gzip
import io
import os
import shutil
import struct
import sys

import bpy  # noqa: E402

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
from sealord_model import MATS, ASSETS  # noqa: E402

GLOW_MATS = {"eye", "collar_glow", "blade", "lining", "coat"}
TOGGLED = ("sabre", "hilt_sheathed", "palm_r", "fist_r", "keg")


def mc(v):
    return (16.0 * v[0], 24.0 - 16.0 * v[2], 16.0 * v[1])


def main():
    blend = sys.argv[1]
    bpy.ops.wm.open_mainfile(filepath=blend)
    body = bpy.data.objects["SeaLord"]
    rig = bpy.data.objects["SeaLordRig"]
    me = body.data
    me.calc_loop_triangles()
    # bones, parents first
    order = []

    def walk(b):
        order.append(b)
        for c in b.children:
            walk(c)
    for b in rig.data.bones:
        if b.parent is None:
            walk(b)
    index = {b.name: i for i, b in enumerate(order)}
    out = io.BytesIO()
    w = out.write
    w(struct.pack(">ii", 0x534C4D33, 1))
    w(struct.pack(">i", len(order)))
    for b in order:
        name = b.name.encode("utf-8")
        w(struct.pack(">H", len(name)) + name)
        w(struct.pack(">i", index[b.parent.name] if b.parent else -1))
        w(struct.pack(">fff", *mc(rig.matrix_world @ b.head_local)))
    groups = {g.index: g.name for g in body.vertex_groups}
    w(struct.pack(">i", len(me.vertices)))
    main_bone = []
    for v in me.vertices:
        ws = sorted(((g.weight, groups[g.group]) for g in v.groups if g.weight > 0.001 and groups[g.group] in index), reverse=True)[:4]
        tot = sum(x for x, _ in ws) or 1.0
        ws = [(x / tot, n) for x, n in ws]
        main_bone.append(ws[0][1] if ws and ws[0][0] > 0.99 else None)
        w(struct.pack(">fff", *mc(body.matrix_world @ v.co)))
        for k in range(4):
            if k < len(ws):
                w(struct.pack(">hf", index[ws[k][1]], ws[k][0]))
            else:
                w(struct.pack(">hf", 0, 0.0))
    uv = me.uv_layers["UVMap"].data
    tris = me.loop_triangles
    w(struct.pack(">i", len(tris)))
    glowing = 0
    for t in tris:
        vs = list(t.vertices)
        w(struct.pack(">hhh", *vs))
        for l in t.loops:
            u, vv = uv[l].uv
            w(struct.pack(">ff", u, 1.0 - vv))
        mains = {main_bone[i] for i in vs}
        vis = -1
        if len(mains) == 1:
            m = next(iter(mains))
            if m in TOGGLED:
                vis = index[m]
        mat = MATS[me.polygons[t.polygon_index].material_index]
        g = 1 if mat in GLOW_MATS else 0
        glowing += g
        w(struct.pack(">hb", vis, g))
    data = gzip.compress(out.getvalue(), 9)
    d = os.path.join(ASSETS, "models", "entity")
    os.makedirs(d, exist_ok=True)
    with open(os.path.join(d, "sea_lord.slm"), "wb") as f:
        f.write(data)
    src = os.path.dirname(os.path.abspath(blend))
    tex = os.path.join(ASSETS, "textures", "entity")
    shutil.copy(os.path.join(src, "sea_lord_tex.png"), os.path.join(tex, "sea_lord.png"))
    shutil.copy(os.path.join(src, "sea_lord_glow_tex.png"), os.path.join(tex, "sea_lord_glow.png"))
    print("exported %d bones, %d vertices, %d triangles (%d may glow), %d bytes" % (len(order), len(me.vertices), len(tris), glowing, len(data)))


if __name__ == "__main__":
    main()
