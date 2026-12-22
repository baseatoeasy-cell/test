"""v2.36.0 - the scout of the ford as she is found on the bridge: one still clip, "gisante", written into eclaireuse.glb."""
import os, sys
import numpy as np
HERE = os.path.dirname(os.path.abspath(__file__)); sys.path[:0] = [os.path.join(HERE, "..", "glb"), os.path.join(HERE, "..", "creatures")]
import anim_author as aa, slim
aa.gp.acc = slim.acc
G = os.path.join(HERE, "..", "..", "src/main/resources/assets/behemothmoon/creatures/eclaireuse.glb")
r = aa.Rig(G); r.j["animations"] = [a for a in r.j["animations"] if a["name"] != "gisante"]
trs = r.local("repos", 0.0); I = {n: i for i, n in enumerate(r.names) if n}
P = {n: np.array(trs[I[n]][0], float) for n in I}; Q = {n: aa.q2m(trs[I[n]][1]) for n in I}
BODY = [n for n in I if n not in ("base", "eclaireuse")]


def turn(names, R, about):
    about = np.array(about, float)
    for n in names:
        P[n] = about + R @ (P[n] - about); Q[n] = R @ Q[n]


X, Y, Z = (1, 0, 0), (0, 1, 0), (0, 0, 1)
turn(BODY, aa.rot(X, -90), (0, 0, 0))                       # on her back: her head to -Z, her face to the sky
for n in BODY: P[n] += (0, 0.17, 0.85)
AR, AL, LR, LL = ["brasD", "avantbrasD", "mainD"], ["brasG", "avantbrasG", "mainG", "dague"], ["cuisseD", "tibiaD", "piedD"], ["cuisseG", "tibiaG", "piedG"]


def aim(names, joint, tip, to):
    """The limb from its joint: the tip bone is carried toward a direction."""
    turn(names, aa.between(P[tip] - P[joint], to), P[joint])


aim(AR, "brasD", "avantbrasD", (-0.86, -0.16, -0.30)); aim(["avantbrasD", "mainD"], "avantbrasD", "mainD", (-0.55, -0.12, -0.80))     # the arm thrown out, the hand by her head
aim(AL, "brasG", "avantbrasG", (0.62, -0.12, 0.62)); aim(["avantbrasG", "mainG", "dague"], "avantbrasG", "mainG", (-0.72, 0.30, 0.18))   # the other hand on her belly
aim(LR, "cuisseD", "tibiaD", (-0.22, -0.02, 1)); aim(["tibiaD", "piedD"], "tibiaD", "piedD", (0.05, -0.06, 1))
aim(LL, "cuisseG", "tibiaG", (0.62, 0.02, 0.75)); aim(["tibiaG", "piedG"], "tibiaG", "piedG", (-0.62, -0.05, 0.72))                      # a knee fallen to the side
turn(["tete", "queue0"], aa.rot(X, 6), P["tete"]); turn(["tete", "queue0"], aa.rot(Z, 30), P["tete"])
for n in ("tete", "queue0"): P[n] += (0, 0.10, 0)
# her sword lies out of her hand; the dagger on the other side
Q["epee"] = aa.rot(Y, 38) @ aa.rot(Z, 90) @ aa.rot(X, 0); P["epee"] = np.array([-0.92, 0.05, 0.15])
Q["dague"] = aa.rot(Y, -60) @ aa.rot(Z, 90); P["dague"] = np.array([0.78, 0.05, 0.75])
key = [[a.copy(), b.copy(), c.copy()] for a, b, c in trs]
for n in BODY: key[I[n]][0] = P[n]; key[I[n]][1] = aa.m2q(Q[n])
if __name__ == "__main__":
    aa.write_clip(r, "gisante", [(0.0, key, "lin"), (1.0, key, "lin")], 1.0, fps=2)
    aa.save(r)
    # her eyes closed, no light left on her: her own two textures on the same body
    import io; from PIL import Image
    a, b = (Image.open(io.BytesIO(x)).convert("RGB") for x in slim.images(G)); skin = a.crop((0, 0, 16, 16)).point(lambda v: int(v * .72))
    for k in (2, 5, 20, 28): a.paste(skin, (16 * k, 0))
    a = Image.blend(a, a.convert("L").convert("RGB"), .28); out = []
    for im in (a, Image.new("RGB", b.size)): f = io.BytesIO(); im.save(f, "PNG"); out.append(f.getvalue())
    slim.skin(os.path.join(os.path.dirname(G), "eclaireuse_tombee.glb"), "eclaireuse", out)
