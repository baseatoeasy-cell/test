"""v2.44.0 - the scouts of the Vale at peace (Alexandre, 27/12: "faudrait qu'ils sortent les lames que quand ils se battent").
Two scabbards are added to her three models, and seven clips: at rest, walking and running with her blades in, drawing and putting them
away, standing or on the move. Everything is placed by hand, wrist and foot first (two-bone limbs), on the skeleton as delivered.
    python3 eclaireuse_calme.py <folder of the original GLBs> [picture]"""
import io, json, struct, sys, os
import numpy as np
from PIL import Image
HERE = os.path.dirname(os.path.abspath(__file__)); DST = os.path.join(HERE, '..', '..', 'src', 'main', 'resources', 'assets', 'behemothmoon', 'creatures')
SRC = sys.argv[1]
V = lambda *a: np.array(a, float)
unit = lambda v: v / (np.linalg.norm(v) + 1e-12)
TY = {'SCALAR': 1, 'VEC2': 2, 'VEC3': 3, 'VEC4': 4, 'MAT4': 16}
DT = {5126: np.float32, 5123: np.uint16, 5121: np.uint8, 5125: np.uint32, 5122: np.int16, 5120: np.int8}


def qm(q):
    x, y, z, w = unit(np.array(q, float))
    return np.array([[1 - 2 * (y * y + z * z), 2 * (x * y - z * w), 2 * (x * z + y * w)], [2 * (x * y + z * w), 1 - 2 * (x * x + z * z), 2 * (y * z - x * w)], [2 * (x * z - y * w), 2 * (y * z + x * w), 1 - 2 * (x * x + y * y)]])


def mq(m):
    t = np.trace(m)
    if t > 0:
        s = np.sqrt(t + 1) * 2; q = [(m[2, 1] - m[1, 2]) / s, (m[0, 2] - m[2, 0]) / s, (m[1, 0] - m[0, 1]) / s, s / 4]
    else:
        i = int(np.argmax(np.diag(m))); j, k = (i + 1) % 3, (i + 2) % 3; s = np.sqrt(max(1e-12, 1 + m[i, i] - m[j, j] - m[k, k])) * 2; q = [0, 0, 0, 0]
        q[i] = s / 4; q[j] = (m[j, i] + m[i, j]) / s; q[k] = (m[k, i] + m[i, k]) / s; q[3] = (m[k, j] - m[j, k]) / s
    return unit(np.array(q))


def rot(axis, deg):
    a = np.radians(deg) / 2; return qm([*(unit(np.array(axis, float)) * np.sin(a)), np.cos(a)])


def slerp(A, B, f):
    a, b = mq(A), mq(B); b = -b if a @ b < 0 else b; return qm(unit(a + (b - a) * f))


ease = lambda f: (lambda x: x * x * (3 - 2 * x))(min(1.0, max(0.0, f)))
span = lambda t, a, b: ease((t - a) / (b - a))


class Glb:
    def __init__(s, f):
        b = open(f, 'rb').read(); n = struct.unpack('<I', b[12:16])[0]; s.j = json.loads(b[20:20 + n]); s.bin = bytearray(b[28 + n:28 + n + struct.unpack('<I', b[20 + n:24 + n])[0]])
        s.names = {x.get('name'): i for i, x in enumerate(s.j['nodes'])}; s.sk = s.j['skins'][0]; s.IB = {n: m.reshape(4, 4).T for n, m in zip(s.sk['joints'], s.acc(s.sk['inverseBindMatrices']))}

    def acc(s, i):
        a = s.j['accessors'][i]; v = s.j['bufferViews'][a['bufferView']]; n = TY[a['type']]; dt = DT[a['componentType']]; k = np.dtype(dt).itemsize; st = v.get('byteStride', 0) or n * k; o = v.get('byteOffset', 0) + a.get('byteOffset', 0)
        r = np.array([np.frombuffer(s.bin, dt, n, o + q * st) for q in range(a['count'])])
        return r / {np.int16: 32767., np.int8: 127., np.uint16: 65535., np.uint8: 255.}[dt] if a.get('normalized') else r

    def add(s, arr, ct, ty, target=None, **k):
        while len(s.bin) % 4: s.bin.append(0)
        arr = np.ascontiguousarray(arr, DT[ct]); v = {'buffer': 0, 'byteOffset': len(s.bin), 'byteLength': arr.nbytes, **({'target': target} if target else {})}
        s.bin += arr.tobytes(); s.j['bufferViews'].append(v); s.j['accessors'].append({'bufferView': len(s.j['bufferViews']) - 1, 'componentType': ct, 'count': len(arr), 'type': ty, **k}); return len(s.j['accessors']) - 1

    def pose(s, clip, t):
        """The bones (all of them hang from the root, which does not move) at t of a clip: name -> (place, turn)."""
        o = {n: [np.array(s.j['nodes'][i].get('translation', [0, 0, 0]), float), np.array(s.j['nodes'][i].get('rotation', [0, 0, 0, 1]), float)] for n, i in s.names.items()}
        a = next((a for a in s.j['animations'] if a['name'] == clip), {'channels': []})
        for c in a['channels']:
            p = {'translation': 0, 'rotation': 1}.get(c['target']['path'])
            if p is None: continue
            q = a['samplers'][c['sampler']]; T = s.cache(q['input'])[:, 0]; X = s.cache(q['output']); k = max(0, min(int(np.searchsorted(T, t, 'right')) - 1, len(T) - 1)); n = min(k + 1, len(T) - 1)
            f = 0 if n == k else min(1, max(0, (t - T[k]) / (T[n] - T[k]))); x, y = X[k], X[n]; y = -y if p and x @ y < 0 else y; o[s.j['nodes'][c['target']['node']]['name']][p] = x + (y - x) * f
        return {n: (v[0], qm(v[1])) for n, v in o.items()}

    def cache(s, i):
        s.__dict__.setdefault('c', {}); s.c.setdefault(i, None)
        if s.c[i] is None: s.c[i] = s.acc(i).astype(float)
        return s.c[i]

    def save(s, f):
        while len(s.bin) % 4: s.bin.append(0)
        s.j['buffers'][0]['byteLength'] = len(s.bin); t = json.dumps(s.j, separators=(',', ':'), ensure_ascii=False).encode(); t += b' ' * (-len(t) % 4)
        open(f, 'wb').write(struct.pack('<III', 0x46546C67, 2, 12 + 8 + len(t) + 8 + len(s.bin)) + struct.pack('<II', len(t), 0x4E4F534A) + t + struct.pack('<II', len(s.bin), 0x004E4942) + bytes(s.bin))


class Limb:
    """Two bones and an end, measured on the pose they were made in; then set by where the end goes and which way the joint looks."""
    def __init__(s, P, a, b, c, body='buste'):
        s.n = (a, b, c); (C1, R1), (C2, R2), (C3, R3) = P[a], P[b], P[c]
        a1, a2 = R1[:, 1] * np.sign(R1[:, 1] @ (C2 - C1)), R2[:, 1] * np.sign(R2[:, 1] @ (C3 - C2))
        h = np.linalg.lstsq(np.c_[a1, a2], C2 - C1, rcond=None)[0]; h1, h2 = max(.08, h[0]), max(.08, h[1])
        E = (C1 + a1 * h1 + C2 - a2 * h2) / 2; e2 = (C3 - C2) @ a2
        s.h1, s.h2, s.L1, s.L2 = h1, h2, 2 * h1 if body == 'buste' else 2 * h1, h2 + e2; s.d1, s.d2 = a1, a2
        B, RB = P[body]; s.S = RB.T @ (C1 - a1 * h1 - B); s.body = body; F = s.frame(a1, a2, None)
        s.K = [F.T @ R1, F.T @ R2, F.T @ R3]

    @staticmethod
    def frame(d1, d2, hinge):
        h = unit(np.cross(d1, d2)) if hinge is None else hinge; return np.c_[d1, h, np.cross(d1, h)]

    def set(s, P, T, pole, hand=None):
        """T: where the end goes; pole: towards which the elbow (or knee) looks; hand: the end's own turn (else it goes on from the limb)."""
        B, RB = P[s.body]; S = B + RB @ s.S; v = T - S; d = min(np.linalg.norm(v), (s.L1 + s.L2) * .9995); v = unit(v); T = S + v * d
        c = np.clip((s.L1 ** 2 + d * d - s.L2 ** 2) / (2 * s.L1 * d), -1, 1); p = unit(pole - v * (pole @ v)); d1 = v * c + p * np.sqrt(1 - c * c); E = S + d1 * s.L1; d2 = unit(T - E)
        h = unit(np.cross(v, p)) * -1; F1 = np.c_[d1, h, np.cross(d1, h)]; F2 = np.c_[d2, h, np.cross(d2, h)]; f0 = s.F0
        P[s.n[0]] = (S + d1 * s.h1, F1 @ s.A[0]); P[s.n[1]] = (E + d2 * s.h2, F2 @ s.A[1]); P[s.n[2]] = (T, F2 @ s.A[2] if hand is None else hand)
        return S, E, T

    def tie(s, P, pole):
        """How each piece sits on its own bone, read from the pose they were delivered in."""
        d1, d2 = s.d1, s.d2; h = unit(np.cross(d1, d2)); v = unit(d1 * s.L1 + d2 * s.L2); q = unit(d1 - v * (d1 @ v)); h = unit(np.cross(v, q)) * -1
        s.F0 = None; s.A = [np.c_[d1, h, np.cross(d1, h)].T @ P[s.n[0]][1], np.c_[d2, h, np.cross(d2, h)].T @ P[s.n[1]][1], np.c_[d2, h, np.cross(d2, h)].T @ P[s.n[2]][1]]


def mul(A, B): return (A[0] + A[1] @ B[0], A[1] @ B[1])
def inv(A): return (-A[1].T @ A[0], A[1].T)


# where the blades are kept, seen from the chest (x: her left, z: before her); a blade runs along its own +y
def along(d, flat):
    y = unit(V(*d)); x = unit(V(*flat) - y * (V(*flat) @ y)); return np.c_[x, y, np.cross(x, y)]
EPEE = (V(.335, .045, .095), along((.04, -.70, -.71), (0, -.71, .70)))
DAGUE = (V(.235, .10, -.275), along((-.985, -.17, 0), (0, 0, 1)) @ rot((0, 1, 0), 90))


def box(x0, x1, y0, y1, z0, z1, cell):
    o = []
    for ax, s in ((0, 1), (0, -1), (1, 1), (1, -1), (2, 1), (2, -1)):
        n = np.zeros(3); n[ax] = s; u, v = [i for i in range(3) if i != ax]; c = np.array([[x0, x1], [y0, y1], [z0, z1]]); q = []
        for a, b in ((0, 0), (1, 0), (1, 1), (0, 1)):
            p = np.zeros(3); p[ax] = c[ax][1 if s > 0 else 0]; p[u] = c[u][a]; p[v] = c[v][b]; q.append((p, n, ((cell * 16 + 3 + 10 * a) / 512, (3 + 10 * b) / 128)))
        if (np.cross(q[1][0] - q[0][0], q[2][0] - q[0][0]) @ n) < 0: q.reverse()
        o.append(q)
    return o


def scabbards(g):
    k = g.sk['joints'].index(g.names['buste']); bind = np.linalg.inv(g.IB[g.names['buste']]); p = g.j['meshes'][0]['primitives'][0]; at = p['attributes']
    P, N, U, J, W, I = [], [], [], [], [], []; n0 = g.j['accessors'][at['POSITION']]['count']
    def put(H, faces):
        for q in faces:
            b = n0 + len(P)
            for x, n, uv in q:
                y = H[0] + H[1] @ x; P.append(bind[:3, :3] @ y + bind[:3, 3]); N.append(bind[:3, :3] @ H[1] @ n); U.append(uv); J.append([k, 0, 0, 0]); W.append([1, 0, 0, 0])
            I.extend([b, b + 1, b + 2, b, b + 2, b + 3])
    # (each model has its own palette, sixteen pixels a colour on the first row: the same three are found in each)
    v = g.j['bufferViews'][g.j['images'][0]['bufferView']]; im = Image.open(io.BytesIO(bytes(g.bin[v.get('byteOffset', 0):v.get('byteOffset', 0) + v['byteLength']]))).convert('RGB')
    row = [im.getpixel((i * 16 + 8, 8)) for i in range(29)]; LEATHER, GOLD, STRAP = (min(range(29), key=lambda i: sum(abs(x - y) for x, y in zip(row[i], c))) for c in ((0x57, 0x34, 0x26), (0xd6, 0x93, 0x38), (0x99, 0x5b, 0x3a)))
    put(EPEE, box(-.066, .066, .055, .80, -.040, .040, LEATHER) + box(-.078, .078, .045, .105, -.052, .052, GOLD) + box(-.074, .074, .33, .37, -.048, .048, STRAP) + box(-.058, .058, .76, .835, -.046, .046, GOLD))
    put(DAGUE, box(-.056, .056, .055, .48, -.038, .038, LEATHER) + box(-.066, .066, .045, .095, -.048, .048, GOLD) + box(-.050, .050, .455, .51, -.044, .044, GOLD))
    for name, new, ct in (('POSITION', P, 5126), ('NORMAL', N, 5126), ('TEXCOORD_0', U, 5126), ('JOINTS_0', J, 5123), ('WEIGHTS_0', W, 5126)):
        a = np.r_[g.acc(at[name]), np.array(new)]; x = {'min': [float(v) for v in a.min(0)], 'max': [float(v) for v in a.max(0)]} if name == 'POSITION' else {}
        at[name] = g.add(a, ct, g.j['accessors'][at[name]]['type'], 34962, **x)
    p['indices'] = g.add(np.r_[g.acc(p['indices'])[:, 0], np.array(I)].reshape(-1, 1), 5123, 'SCALAR', 34963)


class Scout:
    def __init__(s, g):
        s.g = g; R = g.pose('', 0); s.R = R
        s.arm = {c: Limb(R, 'bras' + c, 'avantbras' + c, 'main' + c) for c in 'DG'}; s.leg = {c: Limb(R, 'cuisse' + c, 'tibia' + c, 'pied' + c) for c in 'DG'}
        for l in (*s.arm.values(), *s.leg.values()): l.tie(R, None)
        s.hip = {c: s.leg[c].S for c in 'DG'}
        s.up = R['buste'][0][1]; tenu = {'base', 'buste', 'epee', 'dague', *(n for l in (*s.arm.values(), *s.leg.values()) for n in l.n)}
        s.libres = [g.j['nodes'][b]['name'] for b in g.sk['joints'] if g.j['nodes'][b]['name'] not in tenu]; print(s.libres)
        s.haut = min(l.L1 + l.L2 for l in s.leg.values()) + .116 - s.leg['D'].S[1]      # (the chest's height with the legs straight)

    def soft(s, P, clip, t):
        """Scarf, hair and head follow the chest as they do in one of her own clips."""
        Q = s.g.pose(clip, t); B = inv(Q['buste'])
        for n in s.libres: P[n] = mul(P['buste'], mul(B, Q[n]))

    def blades(s, P):
        P['epee'] = mul(P['buste'], EPEE); P['dague'] = mul(P['buste'], DAGUE)

    def hang(s, c, P, swing, out=.07, bend=.0):
        """An arm that hangs by her side: swing in degrees, forward positive."""
        l = s.arm[c]; k = 1 if c == 'G' else -1; B, RB = P['buste']; S = B + RB @ l.S; r = (l.L1 + l.L2) * (.965 - bend); a = np.radians(swing)
        T = S + V(k * out, -np.cos(a) * r, np.sin(a) * r); hinge = V(k * .25, -.1, -1); l.set(P, T, hinge, None)

    def on_hilt(s, P):
        """Her left hand rests on the sword's pommel."""
        H = mul(P['buste'], EPEE); T = H[0] - H[1][:, 1] * .13 + V(.01, .05, .0); s.arm['G'].set(P, T, V(.8, -.1, -.6), None)

    def idle(s, t):
        T = 3.2; b = np.sin(2 * np.pi * t / T); P = {n: v for n, v in s.g.pose('repos', t).items()}
        P['buste'] = (V(0, s.haut - .012 + .006 * b, .0), rot((1, 0, 0), .8 + .7 * b) @ rot((0, 1, 0), -4)); s.soft(P, 'repos', t); h = P['tete']; P['tete'] = (h[0], rot((0, 1, 0), 4 + 7 * np.sin(2 * np.pi * t / T + .8)) @ h[1])
        for c, x, z, y in (('D', -.165, -.03, -14), ('G', .165, .05, 12)): s.leg[c].set(P, V(x, .116, z - .03), V(0, 0, 1), rot((0, 1, 0), y))
        s.hang('D', P, 3 + 1.5 * b, .08, .015); s.blades(P); s.on_hilt(P); return P

    def walk(s, t, T=1.12, stride=.63):
        """A walk of her own: the foot is still on the ground for sixty per cent of the step, the hips sink at each heel, the arms answer the legs."""
        f = t / T; w = 2 * np.pi * f; P = dict(s.g.pose('marche', t))
        P['buste'] = (V(.012 * np.sin(w), s.haut - .040 - .016 * np.cos(2 * w), .0), rot((1, 0, 0), 2.5) @ rot((0, 1, 0), 5 * np.sin(w + np.pi / 2)) @ rot((0, 0, 1), 1.5 * np.sin(w)))
        s.soft(P, 'marche', t); h = P['tete']; P['tete'] = (h[0], slerp(h[1], rot((1, 0, 0), 1), .7))
        for c, o in (('D', 0.0), ('G', .5)):
            u = (f + o) % 1.0; k = 1 if c == 'G' else -1
            if u < .6:
                z = stride * (.5 - u / .6); y = 0.0; pitch = -16 * (1 - ease(u / .09)) + 34 * ease((u - .42) / .18); lift = .055 * ease((u - .44) / .16)
            else:
                g = (u - .6) / .4; z = stride * (-.5 + ease(g)); pitch = 34 + (-16 - 34) * ease(g * 1.15); lift = .055 * (1 - ease(g * 2)) + .085 * np.sin(np.pi * g)
            s.leg[c].set(P, V(k * .115, .116 + lift, z - .015), V(k * .08, 0, 1), rot((0, 1, 0), k * 5) @ rot((1, 0, 0), pitch))
        # (right leg forward at 0: left arm forward)
        s.hang('D', P, 4 - 21 * np.cos(w), .075, .02 + .02 * (1 + np.cos(w + np.pi)) / 2); s.hang('G', P, 8 + 13 * np.cos(w), .13, .035); s.blades(P); return P

    def run(s, t, T=.6):
        P = dict(s.g.pose('course', t)); w = 2 * np.pi * t / T; Q = s.g.pose('course', t); zD = Q['piedD'][0][2] - Q['piedG'][0][2]; k = np.clip(zD / .7, -1, 1); B, RB = P['buste']
        for c, q in (('D', -k), ('G', k)):
            e = 1 if c == 'G' else -1; l = s.arm[c]; S = B + RB @ l.S; T_ = S + RB @ V(-e * .02 * q + e * .05, -.27 + .07 * abs(q), .10 + .23 * q); l.set(P, T_, RB @ V(e * .35, -.35, -1), None)
        s.blades(P); return P

    def draw(s, t, dur, legs, arms=('repos', 0.0), phase=0.0):
        """From the calm pose to the drawn one: hands to the hilts, out along the scabbards, on guard."""
        a, b = legs; f = t / dur; P0 = a((phase + t)); P1 = s.g.pose(*b(phase + t)); g = span(f, .30, 1.0); P = {}
        for n in P0: P[n] = (P0[n][0] + (P1[n][0] - P0[n][0]) * g, slerp(P0[n][1], P1[n][1], g))
        for c, n, H in (('D', 'epee', EPEE), ('G', 'dague', DAGUE)):
            K = mul(P['buste'], H); grip = lambda M: M[0]; q = span(f, 0, .32)
            if f < .34:                                               # the hand goes to the hilt
                T = P0['main' + c][0] + (K[0] - P0['main' + c][0]) * q; R = slerp(P0['main' + c][1], K[1], q); P[n] = K
            else:                                                     # and comes away with the blade
                o = span(f, .34, .62); e = span(f, .52, 1.0); O = (K[0] - K[1][:, 1] * .46 * o + (V(-.10, .06, .10) if c == 'D' else V(.10, .0, .04)) * o, K[1]); M1 = P1[n]
                T = O[0] + (M1[0] - O[0]) * e; R = slerp(O[1], M1[1], e)
            k = 1 if c == 'G' else -1; X = s.arm[c].set(P, T, P['buste'][1] @ V(k * .8, -.45, -.5), R)
            if f >= .34: P[n] = (X[2], R)
            if f > .86:                                               # (the last of the way: exactly the pose of the clip that follows)
                z = span(f, .86, 1.0)
                for m in ('bras' + c, 'avantbras' + c, 'main' + c, n): P[m] = (P[m][0] + (P1[m][0] - P[m][0]) * z, slerp(P[m][1], P1[m][1], z))
        return P


def clips(s):
    D, S = .5, .8; idle, walk, run = s.idle, s.walk, s.run
    st = (lambda t: idle(0), lambda t: ('repos', 0.0)); go = (lambda t: run(t % .6), lambda t: ('course', t % .6)); wk = (lambda t: walk(t % 1.12), lambda t: ('marche', t % 1.12))
    return {'repos_calme': (3.2, 24, idle), 'marche_calme': (1.12, 28, walk), 'course_calme': (.6, 18, run),
            'degaine': (D, 15, lambda t: s.draw(t, D, st)), 'degaine_course': (D, 15, lambda t: s.draw(t, D, go)),
            'rengaine': (S, 20, lambda t: s.draw(D * (1 - t / S), D, st)),
            'rengaine_marche': (S, 20, lambda t: s.draw(D * (1 - t / S), D, (lambda u, t=t: walk(t % 1.12), lambda u, t=t: ('marche', t % 1.12))))}


def bake(g, s):
    for name, (dur, n, fn) in clips(s).items():
        T = np.linspace(0, dur, n + 1); K = [fn(min(t, dur - 1e-6) if 'calme' not in name else t % dur if t < dur else 0.0) for t in T]; ti = g.add(T.reshape(-1, 1), 5126, 'SCALAR', min=[0.0], max=[float(np.float32(dur))]); a = {'name': name, 'channels': [], 'samplers': []}
        for b in g.sk['joints']:
            m = g.j['nodes'][b]['name']; Q = []
            if m == 'base': continue
            for k in K:
                q = mq(k[m][1]); q = -q if Q and Q[-1] @ q < 0 else q; Q.append(q)
            for path, arr, ty in (('translation', np.array([k[m][0] for k in K]), 'VEC3'), ('rotation', np.array(Q), 'VEC4')):
                a['samplers'].append({'input': ti, 'output': g.add(arr, 5126, ty), 'interpolation': 'LINEAR'}); a['channels'].append({'sampler': len(a['samplers']) - 1, 'target': {'node': b, 'path': path}})
        g.j['animations'] = [x for x in g.j['animations'] if x['name'] != name] + [a]


if __name__ == '__main__':
    for f in ('eclaireuse', 'eclaireuse_ivoire', 'eclaireuse_jade'):
        g = Glb(os.path.join(SRC, f + '.glb')); assert not any(a['name'] == 'marche_calme' for a in g.j['animations']), 'give the original models'
        s = Scout(g); 
        if f == 'eclaireuse': print({c: (round(l.L1, 3), round(l.L2, 3)) for c, l in {**s.arm, 'jD': s.leg['D'], 'jG': s.leg['G']}.items()}, 'chest', round(s.haut, 3), round(s.up, 3))
        scabbards(g); bake(g, s); g.save(os.path.join(DST, f + '.glb')); print(f, os.path.getsize(os.path.join(DST, f + '.glb')) // 1024, 'KB')
