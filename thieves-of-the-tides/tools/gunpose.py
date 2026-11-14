"""
Display transforms for the guns, computed from target poses (never tuned by eye), plus the aim-down-sights matrices
written to client/GunPoses.java. Uses posekit's reproduction of the vanilla transform chain.

Pistol  : third person = barrel along the forearm (mobs and players extend the arm to aim).
Musket  : third person = "crossbow-equivalent": the musket sits relative to the hand exactly like the vanilla crossbow
          (forward, up, grip point), so vanilla CROSSBOW_HOLD and Epic Fight's crossbow animations hold it properly.
First person (both): hip position + aim-down-sights position (barrel straight ahead, sights on the crosshair).
"""
import math
import os

import numpy as np

import posekit as pk
from art import ROOT

CROSSBOW_TP = {"rotation": [-90, 0, -60], "translation": [2, 0.1, -3], "scale": [0.9, 0.9, 0.9]}
CROSSBOW_HAND = np.array([9.78, 4.41, 8.0])       # crossbow sprite point under the fist (posekit, see make notes)
ARM = pk.translate(0.56, -0.52, -0.72)
RUM_GRIP = (8, 10.8, 8)      # the fist closes on the neck of the bottle
RUM_SIZE = 0.45
# Aim down sights with the musket, like Call of Duty: barrel straight ahead in the middle of the screen, the rear sight
# just under the crosshair, the stock running down to the bottom of the screen.
MUSKET_ADS = (0.0, -0.05, -0.42)


def euler_xyz(R):
    b = math.asin(max(-1.0, min(1.0, R[0, 2])))
    a = math.atan2(-R[1, 2], R[2, 2])
    c = math.atan2(-R[0, 1], R[0, 0])
    return [round(math.degrees(v), 3) for v in (a, b, c)]


def to_item_transform(M):
    """Split a similarity matrix into the JSON translation (px), XYZ rotation (deg) and uniform scale."""
    L = M[:3, :3]
    s = float(np.cbrt(np.linalg.det(L)))
    R = L / s
    rot = euler_xyz(R)
    t = [round(float(v) * 16, 4) for v in M[:3, 3]]
    back = pk.item_transform({"rotation": rot, "translation": t, "scale": [s] * 3})
    assert np.allclose(back, M, atol=1e-3), "decomposition failed"
    return {"rotation": rot, "translation": t, "scale": [round(s, 4)] * 3}


def frame(forward, up):
    f = np.array(forward, float)
    f /= np.linalg.norm(f)
    u = np.array(up, float)
    r = np.cross(f, u)
    r /= np.linalg.norm(r)
    u = np.cross(r, f)
    m = np.eye(4)
    m[:3, 0], m[:3, 1], m[:3, 2] = r, u, -f            # model +X -> r, +Y -> u, -Z -> forward
    return m


def place(anchor_px, target, forward, up, s):
    """Matrix: item model pixels -> target space (blocks), anchor_px landing on target, barrel (-Z) along forward."""
    return pk.translate(*target) @ frame(forward, up) @ pk.scale(s / 16.0) @ pk.translate(*(-np.array(anchor_px)))


def first_person(hip_anchor, hip_pos, hip_dir, sight_anchor, ads_pos, s, ads_dir=(0, 0, -1)):
    P_hip = place(hip_anchor, hip_pos, hip_dir, (0, 1, 0), s)
    base_inv = np.linalg.inv(pk.item_base())
    D = np.linalg.inv(ARM) @ P_hip @ base_inv
    disp = to_item_transform(D)
    D = pk.item_transform(disp)
    P_ads = place(sight_anchor, ads_pos, ads_dir, (0, 1, 0), s)
    A = P_ads @ base_inv @ np.linalg.inv(D)
    # A must be rigid: rotation + translation
    R = A[:3, :3]
    assert np.allclose(R @ R.T, np.eye(3), atol=1e-4)
    return disp, A


def quat(R):
    w = math.sqrt(max(0.0, 1 + R[0, 0] + R[1, 1] + R[2, 2])) / 2
    x = (R[2, 1] - R[1, 2]) / (4 * w)
    y = (R[0, 2] - R[2, 0]) / (4 * w)
    z = (R[1, 0] - R[0, 1]) / (4 * w)
    return x, y, z, w


def crossbow_equivalent(anchor_px, s):
    """Third-person transform putting the gun where the vanilla crossbow is (forward = sprite (-1,1), up = sprite +Z)."""
    f = np.array([-1.0, 1.0, 0.0]) / math.sqrt(2)
    u = np.array([0.0, 0.0, 1.0])
    r = np.cross(f, u)
    rot = np.eye(4)
    rot[:3, 0], rot[:3, 1], rot[:3, 2] = r, u, -f
    k = s / 0.9
    Acb = pk.translate(*CROSSBOW_HAND) @ rot @ pk.scale(k) @ pk.translate(*(-np.array(anchor_px)))   # gun px -> crossbow px
    base = pk.item_base()
    M = pk.item_transform(CROSSBOW_TP) @ base @ Acb @ np.linalg.inv(base)
    return to_item_transform(M)


def third_person_place(anchor_px, hand_px, forward, up, s):
    """Third-person transform putting anchor_px at hand_px (right arm ModelPart frame, pixels: +y down the arm, -z forward)."""
    target = pk.translate(*hand_px) @ frame(forward, up) @ pk.scale(s) @ pk.translate(*(-np.array(anchor_px)))   # px -> arm px
    L = pk.rot_x(-90 * pk.D) @ pk.rot_y(180 * pk.D) @ pk.translate(1 / 16, 0.125, -0.625)
    D = np.linalg.inv(L) @ pk.scale(1 / 16) @ target @ np.linalg.inv(pk.item_base())
    return to_item_transform(D)


def mirror_left(tr):
    """thirdperson_lefthand: ItemTransform mirrors x/rotations itself; the same values give a mirrored hold."""
    return dict(tr)


def guns():
    out = {}
    # -------- pistol (model: barrel along -Z, muzzle z=0.3, grip down/back, rear of the barrel z ~ 11.5, sight top y ~ 11.5)
    disp_p, A_p = first_person(hip_anchor=(8, 7.6, 12.0), hip_pos=(0.30, -0.33, -0.56), hip_dir=(-0.06, 0.03, -1),
                               sight_anchor=(8, 11.55, 10.6), ads_pos=(0.0, -0.03, -0.58), s=0.7)
    out["flintlock_pistol"] = {"first": disp_p, "ads": A_p, "zoom": 0.82}
    # -------- musket (model already shifted +2 on z: muzzle z=-10, bayonet to -15, lock ~12, butt 26.4)
    disp_m, A_m = first_person(hip_anchor=(8, 8.4, 13.5), hip_pos=(0.24, -0.31, -0.56), hip_dir=(-0.05, 0.025, -1),
                               sight_anchor=(8, 11.55, 11.0), ads_pos=MUSKET_ADS, s=0.6,
                               ads_dir=(0.0, 0.0, -1.0))
    out["musket"] = {"first": disp_m, "ads": A_m, "zoom": 0.55,
                     "third": crossbow_equivalent((8, 8.6, 13.2), 0.62)}
    # -------- rum: held by the neck, bottle hanging under the fist, label to the front
    rum_tp = third_person_place(RUM_GRIP, (-1, 9.3, 0), (0, 0, -1), (0, -1, 0), RUM_SIZE)
    P = place((8, 4.0, 8), (0.36, -0.40, -0.70), (0.25, 0, -1), (0.0, 1, 0.05), 0.5)
    rum_fp = to_item_transform(np.linalg.inv(ARM) @ P @ np.linalg.inv(pk.item_base()))
    out["rum"] = {"third": rum_tp, "first": rum_fp}
    return out


def java(out, path):
    lines = ["package dev.thievestides.client;", "",
             "/** Generated by tools/gunpose.py: aim-down-sights placement (first person, camera space) and zoom. */",
             "public final class GunPoses {", "    private GunPoses() {}", ""]
    for name, key in (("flintlock_pistol", "PISTOL"), ("musket", "MUSKET")):
        A = out[name]["ads"]
        q = quat(A[:3, :3])
        t = A[:3, 3]
        lines.append("    public static final float[] %s_ADS_T = {%.5fF, %.5fF, %.5fF};" % (key, t[0], t[1], t[2]))
        lines.append("    public static final float[] %s_ADS_Q = {%.6fF, %.6fF, %.6fF, %.6fF};" % ((key,) + q))
        lines.append("    public static final float %s_ZOOM = %.3fF;" % (key, out[name]["zoom"]))
    lines.append("}")
    with open(path, "w") as f:
        f.write("\n".join(lines) + "\n")


if __name__ == "__main__":
    o = guns()
    for k, v in o.items():
        print(k, v["first"], v.get("third"))
    java(o, os.path.join(ROOT, "src/main/java/dev/thievestides/client/GunPoses.java"))
