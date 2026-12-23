"""v2.38.0 - the Bow of the Three Stars: one great arrow at the height of the hand (the lot's three were 5 px above it), the string drawn to it.
Edits the GLB in place, once (python3 arc.py)."""
import json, os, struct
import numpy as np
P = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "src", "main", "resources", "assets", "behemothmoon", "creatures", "butin_khar_zuul_bow.glb")
b = open(P, "rb").read(); n = struct.unpack("<I", b[12:16])[0]; g = json.loads(b[20:20 + n]); head, bn = b[:20 + n + 8], bytearray(b[20 + n + 8:])
if g["asset"].get("extras", {}).get("arc238"): raise SystemExit("already done")


def acc(i):
    a = g["accessors"][i]; v = g["bufferViews"][a["bufferView"]]; c = {"SCALAR": 1, "VEC3": 3, "VEC4": 4, "VEC2": 2, "MAT4": 16}[a["type"]]; t = {5126: "f4", 5121: "u1", 5123: "u2", 5125: "u4"}[a["componentType"]]
    assert "byteStride" not in v; o = v.get("byteOffset", 0) + a.get("byteOffset", 0); return np.frombuffer(bn, t, a["count"] * c, o).reshape(-1, c)


R, Y0, Y1 = 1 / 16, 4.71 / 16, 0.7 / 16; name = lambda k: g["nodes"][k]["name"]; ix = {g["nodes"][k]["name"]: k for k in range(len(g["nodes"]))}
at = g["meshes"][0]["primitives"][0]["attributes"]; v = acc(at["POSITION"]); j = acc(at["JOINTS_0"])[:, 0]; J = [name(k) for k in g["skins"][0]["joints"]]; of = lambda k: j == J.index(k)
LOW, HIGH = Y1 - 0.45 * R, Y1 + 0.45 * R
# the string: its three parts meet at the nock
m = of("corde_basse"); y = v[m, 1]; top = y > 0; y[top] = LOW + (y[top] - y[top].max()) * 0.2; v[m, 1] = y
m = of("corde_haute"); y = v[m, 1]; low = y < 0.6; y[low] = HIGH + (y[low] - y[low].min()) * 0.2; v[m, 1] = y
m = of("encoches"); y = v[m, 1]; v[m, 1] = np.where(y > Y0, HIGH, LOW)
for f in ("fleche_1", "fleche_2", "fleche_3"):
    m = of(f); v[m, 1] += Y1 - Y0 - g["nodes"][ix[f]]["translation"][1]; g["nodes"][ix[f]]["translation"] = [0, 0, 0]
g["nodes"][ix["encoches"]]["translation"][1] = Y1
ib = acc(g["skins"][0]["inverseBindMatrices"])
for k in ("encoches", "fleche_1", "fleche_2", "fleche_3"): ib[J.index(k)][13] = -Y1
lo, hi = v.min(0), v.max(0); g["accessors"][at["POSITION"]]["min"], g["accessors"][at["POSITION"]]["max"] = [float(x) for x in lo], [float(x) for x in hi]
X0 = g["nodes"][ix["encoches"]]["translation"][0]; A = g["nodes"][ix["corde_haute"]]["translation"][1]
for a in g["animations"]:
    ch = {(name(c["target"]["node"]), c["target"]["path"]): a["samplers"][c["sampler"]] for c in a["channels"]}; out = lambda k, p: acc(ch[(k, p)]["output"])
    for f in ("fleche_1", "fleche_3"): out(f, "scale")[:] = 0
    s = out("fleche_2", "scale")
    if a["name"] == "repos": s[:] = 0; continue
    s[:] = s * [1.22, 2.8, 2.8]
    e = out("encoches", "translation"); e[:, 1] = Y1; dx = e[:, 0] - X0
    for k, L, sg in (("corde_basse", LOW + A, -1), ("corde_haute", A - HIGH, 1)):
        an = np.arctan2(dx, L); q = out(k, "rotation"); assert len(q) == len(dx); q[:] = np.stack([0 * an, 0 * an, sg * np.sin(an / 2), np.cos(an / 2)], 1); out(k, "scale")[:, 1] = np.hypot(dx, L) / L
g["asset"].setdefault("extras", {})["arc238"] = 1
js = json.dumps(g, separators=(",", ":")).encode(); js += b" " * (-len(js) % 4)
open(P, "wb").write(struct.pack("<4sII", b"glTF", 2, 12 + 8 + len(js) + 8 + len(bn)) + struct.pack("<I4s", len(js), b"JSON") + js + struct.pack("<I4s", len(bn), b"BIN\0") + bytes(bn)); print("bow done", len(b))
