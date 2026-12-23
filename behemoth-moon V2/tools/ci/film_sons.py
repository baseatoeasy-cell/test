"""Lays the sounds the game has played on the film it has drawn: film_sons.py <screenshots> <resources of the mod> <game assets>"""
import json, math, os, subprocess, sys
import numpy as np

D, MOD, ASSETS = sys.argv[1:4]
F = 44100
index = {}
for f in sorted(os.listdir(ASSETS + "/indexes")):
    index.update(json.load(open(f"{ASSETS}/indexes/{f}"))["objects"])
cache = {}


def fichier(loc):
    ns, p = loc.split(":", 1)
    if ns == "minecraft":
        o = index.get(f"minecraft/{p}")
        return o and f"{ASSETS}/objects/{o['hash'][:2]}/{o['hash']}"
    return f"{MOD}/assets/{ns}/{p}"


def lire(loc):
    if loc not in cache:
        f = fichier(loc)
        if not f or not os.path.exists(f):
            print("absent", loc); cache[loc] = None
        else:
            b = subprocess.run(["ffmpeg", "-loglevel", "error", "-i", f, "-f", "f32le", "-ac", "2", "-ar", str(F), "-"], capture_output=True).stdout
            cache[loc] = np.frombuffer(b, np.float32).reshape(-1, 2)
    return cache[loc]


sons, vue, musique, fin = [], {}, [], 0.0
for l in open(D + "/film-sons.txt"):
    q = l.split()
    if not q: continue
    if q[0] == "L": vue[round(float(q[1]) * 24)] = tuple(map(float, q[2:])); fin = float(q[1])
    elif q[0] == "S" and "/musique/" not in q[2]: sons.append((float(q[1]), q[2], *map(float, q[3:])))
    elif q[0] == "M": musique.append((float(q[1]), q[2], float(q[3])))
n = int((fin + 1) * F); mix = np.zeros((n, 2), np.float32)
for t, loc, x, y, z, vol, pit, rel, att, _ in sons:
    a = lire(loc)
    if a is None or not len(a): continue
    pit = min(2.0, max(0.5, pit))
    if abs(pit - 1) > 0.005:
        m = np.arange(0, len(a) - 1.001, pit); m = m[m < len(a) - 1]; i = m.astype(int); w = (m - i)[:, None].astype(np.float32); a = a[i] * (1 - w) + a[i + 1] * w
    g, pan = min(1.0, vol), 0.0
    if not rel and att > 0:
        v = vue.get(round(t * 24)) or vue.get(round(t * 24) - 1)
        if v:
            dx, dy, dz = x - v[0], y - v[1], z - v[2]; d = math.sqrt(dx * dx + dy * dy + dz * dz)
            g *= max(0.0, 1 - d / (att * max(1.0, vol)))
            r = math.radians(v[3]); droite = -(dx * math.cos(r) + dz * math.sin(r)); pan = 0.55 * droite / max(3.0, d)
    if g < 0.004: continue
    i = int(t * F); a = a[: max(0, n - i)]
    mix[i:i + len(a)] += a * np.array([g * (1 - max(0, pan)), g * (1 + min(0, pan))], np.float32)
# the music: each piece from the instant it began, as loud as it was
par = {}
for t, nom, v in musique: par.setdefault(nom, []).append((t, v))
for nom, pts in par.items():
    piece = nom.split(".")[-1]; f = f"{MOD}/assets/behemothmoon/sounds/musique/khar_zuul/{piece}.ogg"
    if not os.path.exists(f):
        c = [os.path.join(r, x) for r, _, fs in os.walk(MOD + "/assets/behemothmoon/sounds") for x in fs if x == piece + ".ogg"]
        if not c: print("musique absente", nom); continue
        f = c[0]
    b = subprocess.run(["ffmpeg", "-loglevel", "error", "-i", f, "-f", "f32le", "-ac", "2", "-ar", str(F), "-"], capture_output=True).stdout
    a = np.frombuffer(b, np.float32).reshape(-1, 2)
    i0 = int(pts[0][0] * F); i1 = min(n, int((pts[-1][0] + 0.05) * F)); m = np.arange(i1 - i0)
    env = np.interp(m / F + pts[0][0], [p[0] for p in pts], [p[1] for p in pts]).astype(np.float32)
    mix[i0:i1] += a[m % len(a)] * env[:, None] * 0.8
crete = float(np.abs(mix).max()) or 1.0
# what a sound card does when everything speaks at once: it turns the whole down for an instant, it does not tear it
b = F // 100; k = len(mix) // b + 1
env = np.array([np.abs(mix[i * b:(i + 1) * b]).max() if i * b < len(mix) else 0 for i in range(k)], np.float32)
g = np.minimum(1.0, 0.80 / np.maximum(env, 1e-6)); bas = g.copy()
for d in range(1, 4): bas[:-d] = np.minimum(bas[:-d], g[d:])           # it is ready before the blow
for i in range(1, k): bas[i] = min(bas[i], bas[i - 1] + 0.022)         # and comes back in half a second
mix *= np.interp(np.arange(len(mix)) / b, np.arange(k) + 0.5, bas).astype(np.float32)[:, None]; mix = np.clip(mix, -0.97, 0.97)
print(len(sons), "sons,", len(par), "musiques, crete", round(crete, 2))
subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-i", D + "/film-muet.mp4", "-f", "f32le", "-ar", str(F), "-ac", "2", "-i", "-", "-c:v", "copy", "-c:a", "aac", "-b:a", "160k", "-shortest", "-movflags", "+faststart", D + "/film.mp4"], input=mix.astype(np.float32).tobytes(), check=True)
