"""Matte grey renders of the Lord of the Seas in neutral light, to judge the shapes alone (before any texture).

    python3 tools/blender/sealord_grey.py BLEND OUTDIR [views|heads|shoulders|gif|video]

views: front, three-quarters (from his front left, like the sheet), side and back, the whole figure, orthographic;
heads: close-ups of the head from the front, three-quarters and above;
shoulders: close-ups of the shoulders and upper arms (front, both three-quarters, side, back);
gif / video (20 or 60 frames a second, like the game drawing between ticks; ffmpeg makes the .mp4): a short loop seen from three-quarters: standing, a few steps, a slight turn, back to standing, with the game's
       animations (SeaLordAnims, by way of make_sealord's keyframes) and the skirts swinging like in the game
       (SeaLordCloth's springs), the frames written as PNG (gif.py makes the .gif from them).

Workbench engine, studio light, every material the same grey except the eyes (a faint turquoise, to read the gaze).
"""
import math
import os
import sys

import bpy  # noqa: E402
from mathutils import Vector, Matrix  # noqa: E402

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
sys.path.insert(0, os.path.dirname(HERE))
from sealord_render import pose  # noqa: E402

GREY = (0.6, 0.6, 0.61, 1.0)
EYE = (0.36, 0.78, 0.72, 1.0)
BG = (0.8, 0.81, 0.83)


def setup(res):
    sc = bpy.context.scene
    sc.render.engine = "BLENDER_WORKBENCH"
    sc.render.resolution_x, sc.render.resolution_y = res
    sc.render.resolution_percentage = 100
    sc.render.film_transparent = False
    sh = sc.display.shading
    sh.light = "STUDIO"
    sh.studio_light = "Default"
    sh.color_type = "MATERIAL"
    sh.show_cavity = True
    sh.cavity_type = "WORLD"
    sh.cavity_ridge_factor = 0.6
    sh.cavity_valley_factor = 1.0
    sh.show_specular_highlight = False
    sh.show_object_outline = False
    sh.background_type = "VIEWPORT" if hasattr(sh, "background_type") else sh.background_type
    try:
        sh.background_color = BG
    except Exception:
        pass
    sc.display.render_aa = "16"
    world = bpy.data.worlds.new("w")
    sc.world = world
    world.color = BG
    for m in bpy.data.materials:
        m.diffuse_color = EYE if m.name == "eye" else GREY
        m.roughness = 1.0
        m.metallic = 0.0
    cam = bpy.data.objects.new("cam", bpy.data.cameras.new("cam"))
    cam.data.type = "ORTHO"
    sc.collection.objects.link(cam)
    sc.camera = cam
    return cam


def hide_sabre_in_hand(body, inhand=False):
    """The sabre in his hand and the hilt in the scabbard are both in the mesh: show one."""
    for mod in list(body.modifiers):
        if mod.type == "MASK":
            body.modifiers.remove(mod)
    # with the sabre in hand: the right fist on it, the open right hand and the sheathed hilt hidden (and the reverse)
    hide = ("hilt_sheathed", "palm_r", "keg") if inhand else ("sabre", "fist_r", "keg")
    if inhand == "drink":
        hide = ("hilt_sheathed", "palm_r")
    if inhand == "helm":
        hide = ("sabre", "palm_r", "keg")            # both fists closed on the wheel, the sabre sheathed
    grp = body.vertex_groups.get("_hidden") or body.vertex_groups.new(name="_hidden")
    idx = {body.vertex_groups[n].index for n in hide if n in body.vertex_groups}
    allv = [v.index for v in body.data.vertices]
    grp.remove(allv)
    grp.add([v.index for v in body.data.vertices if any(g.group in idx and g.weight > 0.5 for g in v.groups)], 1.0, "REPLACE")
    mask = body.modifiers.new("hide", "MASK")
    mask.vertex_group = "_hidden"
    mask.invert_vertex_group = True
    bpy.context.view_layer.objects.active = body
    while body.modifiers[0].name != "hide":
        bpy.ops.object.modifier_move_up(modifier="hide")


def look(cam, yaw, target, dist, pitch=0.0, scale=6.4):
    a, p = math.radians(yaw), math.radians(pitch)
    t = Vector(target)
    cam.location = t + Vector((math.sin(a) * math.cos(p), -math.cos(a) * math.cos(p), math.sin(p))) * dist
    cam.rotation_euler = (t - cam.location).to_track_quat("-Z", "Y").to_euler()
    cam.data.ortho_scale = scale


def shot(path):
    bpy.context.scene.render.filepath = path
    bpy.ops.render.render(write_still=True)


# ------------------------------------------------------------------ the loop for the gif
def gif_frames(rig, cam, out, fps=20):
    sys.argv_backup = list(sys.argv)
    sys.argv = [sys.argv[0]]
    import make_sealord as ms
    sys.argv = sys.argv_backup
    bones = ms.build()
    ms.build_anims()

    def sample(anim, t):
        rots, offs = ms.pose_at(anim, t)
        return dict(rots), dict(offs)

    sub = max(1, int(round(fps / 20)))       # frames per tick: the game draws between ticks (60 fps = 3 a tick)
    # the plan: 1.5 s standing, 2.4 s walking forward, 1.3 s a slight turn (30 degrees) on the spot, a pause, and
    # turning back the way he faced at the start (the loop joins up)
    phases = [("idle", 30), ("walk", 48), ("turn", 26), ("idle2", 14), ("back", 26)]
    total = sum(n for _, n in phases)
    WALK_STRIDE = 3.4
    speed = 2.1 / 20.0                        # blocks per tick while walking (his walk: about 2 blocks a second)
    walk_len = ms.ANIMS["walk"]["length"]
    # skirts: the springs of SeaLordCloth (k 55, c 8), driven by speed changes and turning
    names = ["front_r", "front_l", "back_r", "back_l"]
    ax = [0.0] * 4
    az = [0.0] * 4
    vx = [0.0] * 4
    vz = [0.0] * 4
    pos = Vector((0, 0, 0))
    yaw = 0.0
    dist = 0.0
    prev_speed, prev_yaw = 0.0, 0.0
    drag = 0.0
    frame = 0
    os.makedirs(out, exist_ok=True)
    tick = 0
    for phase, n in phases:
        for fi in range(n * sub):
            i = fi / sub                          # ticks into this phase
            u = min(1.0, i / max(1, n - 1))
            if phase == "walk":
                ramp = min(1.0, i / 8.0) * max(0.0, min(1.0, (n - 1 - i) / 8.0 + 0.2))
                v = speed * ramp
            else:
                v = 0.0
            if phase == "turn":
                yaw = 30.0 * (0.5 - 0.5 * math.cos(math.pi * u))       # turning towards the camera
            elif phase == "back":
                yaw = 30.0 * (0.5 + 0.5 * math.cos(math.pi * u))       # and back, so the loop joins up
            dist += v / sub
            fwd = Vector((math.sin(math.radians(yaw)), -math.cos(math.radians(yaw)), 0))
            pos += fwd * (v / sub)
            # base pose
            rots, offs = sample("idle", tick)
            walkW = max(0.0, min(1.0, (v - 0.01) / 0.05))
            if walkW > 0:
                wr, wo = sample("walk", dist / WALK_STRIDE * walk_len)
                for k in set(rots) | set(wr):
                    a, b = rots.get(k, (0, 0, 0)), wr.get(k, (0, 0, 0))
                    rots[k] = tuple(a[c] + (b[c] - a[c]) * walkW for c in range(3))
                for k in set(offs) | set(wo):
                    a, b = offs.get(k, (0, 0, 0)), wo.get(k, (0, 0, 0))
                    offs[k] = tuple(a[c] + (b[c] - a[c]) * walkW for c in range(3))
            # the epaulettes stay level on the shoulders whatever the arms do (as SeaLordModel does)
            for s in ("r", "l"):
                a = rots.get("arm_" + s, (0, 0, 0))
                rots["epaulette_" + s] = (-a[0] * 0.75, -a[1] * 0.5, -a[2] * 0.75)
            # breathing and the skirts' springs
            breath = math.sin(tick * 0.065)
            r = list(rots.get("chest", (0, 0, 0)))
            r[0] -= breath * 0.022
            rots["chest"] = tuple(r)
            acc = (v - prev_speed) * sub
            turn_rate = math.radians(yaw - prev_yaw) * sub
            drag += ((v * 6.0) - drag) * (1.0 - 0.75 ** (1.0 / sub))
            dt = 1.0 / (20.0 * sub)
            for p in range(4):
                front, right = p < 2, p % 2 == 0
                tx = drag * (0.55 if front else 1.0) + math.sin(tick / 20.0 * 1.3 + p * 1.7) * 0.03 - acc * 4.0
                tz = turn_rate * (0.8 if front else 1.1) * 6.0
                if not front:
                    tz += (1.0 if right else -1.0) * (abs(turn_rate) * 6.0 * 0.45 + abs(drag) * 0.15)
                for (a, va, target) in ((ax, vx, tx), (az, vz, tz)):
                    f = 55.0 * (target - a[p]) - 8.0 * va[p]
                    va[p] += f * dt
                    a[p] += va[p] * dt
            lean = sum(rots.get(b, (0, 0, 0))[0] for b in ("pelvis", "torso", "chest", "neck", "head"))
            for p, nm in enumerate(names):
                for k in range(3):
                    share = 0.55 if k == 0 else 0.3 if k == 1 else 0.25
                    b = "coat_%s_%d" % (nm, k)
                    rx = ax[p] * share + math.sin(tick / 20.0 * 6.0 - k * 1.2 + p) * 0.04 * min(1.0, abs(drag) * 3.0)
                    if k == 0:
                        rx -= lean * 0.35
                    rots[b] = (rx, 0.0, az[p] * share)
            # hair and beard hang
            rots["hair_back"] = tuple(x + y for x, y in zip(rots.get("hair_back", (0, 0, 0)), (-lean * 0.6 + drag * 0.35, 0, 0)))
            rots["beard_mid"] = tuple(x + y for x, y in zip(rots.get("beard_mid", (0, 0, 0)), (-lean * 0.75, 0, 0)))
            pose(rig, rots, offs)
            rig.location = pos
            rig.rotation_euler = (0, 0, math.radians(yaw))
            bpy.context.view_layer.update()
            # the camera follows him from three-quarters front left, a little above
            look(cam, 35, (pos.x, pos.y, 2.8), 14.0, pitch=6.0, scale=6.3)
            shot(os.path.join(out, "f%04d.png" % frame))
            frame += 1
            tick += 1.0 / sub
            prev_speed, prev_yaw = v, yaw
    print("frames", frame)


if __name__ == "__main__":
    blend, out, what = sys.argv[1], sys.argv[2], sys.argv[3]
    bpy.ops.wm.open_mainfile(filepath=blend)
    body = bpy.data.objects["SeaLord"]
    rig = bpy.data.objects["SeaLordRig"]
    os.makedirs(out, exist_ok=True)
    if what == "views":
        cam = setup((900, 1100))
        hide_sabre_in_hand(body)
        for yaw, name in ((0, "front"), (35, "front34"), (90, "side"), (180, "back")):
            look(cam, yaw, (0, 0, 2.85), 12.0, pitch=0.0, scale=6.4)
            shot(os.path.join(out, "grey_%s.png" % name))
    elif what == "heads":
        cam = setup((800, 800))
        hide_sabre_in_hand(body)
        for yaw, pitch, name in ((0, 2, "head_front"), (35, 4, "head_34"), (28, 62, "head_top")):
            look(cam, yaw, (0, -0.1, 4.82), 8.0, pitch=pitch, scale=1.9)
            shot(os.path.join(out, "grey_%s.png" % name))
    elif what == "shoulders":
        cam = setup((1000, 640))
        hide_sabre_in_hand(body)
        for yaw, pitch, name in ((0, 2, "sh_front"), (35, 6, "sh_34"), (-35, 6, "sh_34b"), (90, 2, "sh_side"), (180, 6, "sh_back")):
            look(cam, yaw, (0, 0, 3.9), 10.0, pitch=pitch, scale=3.4)
            shot(os.path.join(out, "grey_%s.png" % name))
    elif what in ("gif", "video"):
        cam = setup((580, 710))
        hide_sabre_in_hand(body)
        gif_frames(rig, cam, out, fps=60 if what == "video" else 20)
