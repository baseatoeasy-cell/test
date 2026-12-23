"""v2.36.0 - the Lord of the Legions (ChatGPT's lot V6: Sources/Chef.glb), taken into the mod: cut to the clips used and slimmed,
his travels taken out of the clips (the game moves him; the tracks are kept), at his size in blocks; then what the lot did not
have: a fighting stance, a run, his fall. Run: python3 tools/v236/chef.py [path of the lot's Chef.glb]"""
import json, os, struct, sys
import numpy as np
H = os.path.dirname(os.path.abspath(__file__)); sys.path[:0] = [os.path.join(H, '..', 'creatures'), os.path.join(H, '..', 'glb')]
import anim_author as aa, slim
aa.gp.acc = slim.acc
SRC = [a for a in sys.argv[1:] if a.endswith('.glb')][0] if any(a.endswith('.glb') for a in sys.argv[1:]) else '/home/claude/in_v236/chef/Chef-V6-Pour-Claude/Sources/Chef.glb'
RES = os.path.join(H, '..', '..', 'src/main/resources/'); GLB = RES + 'assets/behemothmoon/creatures/chef_des_legions.glb'
TALL = 4.35; E = aa.euler
KEEP = 'Garde Marche Braise Faille Croissants Phase Phase2 Phase3 Degainer Sceller Salve Eclair Gueule Riposte Emprise Legion Cercle Essor Sentence Ultime'.split()
FLY = {'Faille', 'Eclair', 'Ultime'}   # (their height too is the game's)


def scaled(src, dst):
    """The lot's model with the clips kept, renamed "chef.x", every length times TALL, the root's travel taken out (returned)."""
    j, b = slim.load(src); out = bytearray(b); N = [n.get('name') for n in j['nodes']]; done = set(); travel = {}
    j['animations'] = [a for a in j['animations'] if a['name'] in KEEP]

    def times(i, k):
        if i in done: return
        done.add(i); a = j['accessors'][i]; bv = j['bufferViews'][a['bufferView']]; o = bv.get('byteOffset', 0) + a.get('byteOffset', 0); n = a['count'] * {'VEC3': 3, 'MAT4': 16}[a['type']]
        assert a['componentType'] == 5126 and not bv.get('byteStride') or bv.get('byteStride') == 12, i
        v = np.frombuffer(bytes(out[o:o + 4 * n]), '<f4').copy().reshape(a['count'], -1)
        if a['type'] == 'MAT4': v[:, 12:15] *= k
        else: v *= k
        out[o:o + 4 * n] = v.astype('<f4').tobytes()
        if 'min' in a: a['min'], a['max'] = v.min(0).tolist(), v.max(0).tolist()
    for m in j['meshes']:
        for p in m['primitives']: times(p['attributes']['POSITION'], TALL)
    for s in j['skins']: times(s['inverseBindMatrices'], TALL)
    for n in j['nodes']:
        if 'translation' in n: n['translation'] = [v * TALL for v in n['translation']]
    for a in j['animations']:
        for c in a['channels']:
            if c['target']['path'] == 'translation': times(a['samplers'][c['sampler']]['output'], TALL)
    root = N.index('racine')
    for a in j['animations']:
        name = 'chef.' + a['name'].lower()
        for c in a['channels']:
            if c['target'] == {'node': root, 'path': 'translation'}:
                s = a['samplers'][c['sampler']]; t = slim.acc(j, bytes(out), s['input'])[:, 0]; v = slim.acc(j, bytes(out), s['output']).astype(float)
                if np.ptp(v, 0).max() > 0.05: travel[name] = (t.astype(float), v.copy())
                w = v.copy(); w[:, 0] = w[:, 2] = 0
                if a['name'] in FLY: w[:, 1] = 0
                ac = j['accessors'][s['output']]; o = j['bufferViews'][ac['bufferView']].get('byteOffset', 0) + ac.get('byteOffset', 0); raw = w.astype('<f4').tobytes(); out[o:o + len(raw)] = raw
        a['name'] = name
    js = json.dumps(j, separators=(',', ':')).encode(); js += b' ' * (-len(js) % 4)
    with open(dst, 'wb') as f: f.write(struct.pack('<III', 0x46546C67, 2, 28 + len(js) + len(out)) + struct.pack('<II', len(js), 0x4E4F534A) + js + struct.pack('<II', len(out), 0x4E4942) + bytes(out))
    return travel


def ik(r, t, up, mid, end, target, pole):
    """Two bones by their joints' places in the world (his arms and legs have twist bones between them)."""
    ix = r.idx; w = r.world(t); A, B, C = (w[ix(n)][:3, 3] for n in (up, mid, end)); l1, l2 = np.linalg.norm(B - A), np.linalg.norm(C - B); T = np.asarray(target, float); d = T - A
    n = d / np.linalg.norm(d); L = min(max(np.linalg.norm(d), abs(l1 - l2) + 1e-3), l1 + l2 - 1e-3); a = np.arccos(np.clip((l1 * l1 + L * L - l2 * l2) / (2 * l1 * L), -1, 1)); p = np.asarray(pole, float); p = p - n * p.dot(n); p /= np.linalg.norm(p)
    M = A + n * np.cos(a) * l1 + p * np.sin(a) * l1; r.turn(t, up, aa.between(B - A, M - A)); w = r.world(t); B, C = w[ix(mid)][:3, 3], w[ix(end)][:3, 3]; r.turn(t, mid, aa.between(C - B, A + n * L - B))


# ------------------------------------------------------------------ what he did not have

class Pose:
    """From his fighting stance (the end of the draw): hips, chest, head, feet solved; the right arm swung with its sword."""

    def __init__(s, rig, clip='chef.degainer', t=2.0):
        s.r = rig; s.g = rig.local(clip, t); w = rig.world(s.g); s.w = w
        s.foot = {k: w[rig.idx('pied_' + k)].copy() for k in 'dg'}

    def __call__(s, hip=(0, 0, 0), tilt=(0, 0, 0), chest=(0, 0, 0), head=(0, 0, 0), feet=None, right=(0, 0, 0), left=(0, 0, 0), elbow=(0, 0), wrist=(0, 0, 0), cape=0.0, sway=0.0, u=0.0, base=None):
        r, ix = s.r, s.r.idx; t = aa.copy(base or s.g)
        r.move(t, 'bassin', np.array(hip, float)); r.turn(t, 'bassin', E(*tilt))
        for n in ('abdomen', 'torse', 'dos'): r.turn(t, n, E(*(np.array(chest, float) / 3)))
        r.turn(t, 'cou', E(*(np.array(head, float) / 2))); r.turn(t, 'heaume', E(*(np.array(head, float) / 2)))
        for k, a, e in (('d', right, elbow[0]), ('g', left, elbow[1])):
            r.turn(t, 'epaule_' + k, E(*a))
            if e:
                w = r.world(t); d = w[ix('main_' + k)][:3, 3] - w[ix('coude_' + k)][:3, 3]; up = w[ix('coude_' + k)][:3, 3] - w[ix('bras_' + k)][:3, 3]; ax = np.cross(up, d)
                if np.linalg.norm(ax) > 1e-3: r.turn(t, 'coude_' + k, aa.rot(ax / np.linalg.norm(ax), e))
        if any(wrist): r.turn(t, 'poignet_d', E(*wrist))
        for k, sx in (('d', -1), ('g', 1)):
            M = s.foot[k]; pos, pitch, yaw = (feet or {}).get(k, (None, 0, 0)); pos = M[:3, 3] if pos is None else np.array(pos, float)
            ik(r, t, 'cuisse_' + k, 'tibia_' + k, 'pied_' + k, pos, np.array([sx * 0.1, 0.15, 1.0])); r.set_world_rot(t, 'pied_' + k, E(0, yaw, 0) @ E(pitch, 0, 0) @ s.flat(k))
        if cape or sway:
            for c in range(13):
                for q in range(10):
                    n = f'cape_{c:02d}_{q:02d}'
                    if n in r.names: r.turn(t, n, E((cape + sway * np.sin(2 * np.pi * u * 2 - q * 0.7 + c * 0.25) * (0.3 + q / 9)) / 6 if q else cape / 6, 0, 0))
        return t

    def flat(s, k):
        """The foot's own rotation in the stance, without its yaw."""
        return s.foot[k][:3, :3] / np.linalg.norm(s.foot[k][:3, :3], axis=0)


def foot(u, reach, lift, duty, back, y0):
    if u < duty:
        f = u / duty; return reach * (1 - 2 * f) + back, y0, 0
    f = (u - duty) / (1 - duty); e = f * f * (3 - 2 * f)
    return -reach + 2 * reach * e + back, y0 + lift * np.sin(np.pi * min(1, f * 1.05)) ** 1.2, 48 * np.sin(np.pi * f) * (1 - f) + 12 * (1 - f) - 14 * f ** 3


def run(P, dur, n=24, reach=0.98, lift=0.62, duty=0.36, lean=23, drop=0.26, bob=0.08):
    keys = []; y0 = P.foot['d'][1, 3]
    for i in range(n + 1):
        u = i / n; w = 2 * np.pi * u; ft = {}; s = np.cos(w)
        for k, ph, sx in (('d', 0.0, -1), ('g', 0.5, 1)):
            z, y, p = foot((u + ph) % 1.0, reach, lift, duty, 0.12, y0); ft[k] = ((sx * 0.30, y, z), p, 0)
        # the sword held back and low on his right, the left arm working
        keys.append((dur * u, P((0.05 * np.sin(w), -drop + bob * np.cos(2 * w + 0.9), 0.05), (lean * 0.45, -6 * s, 1.5 * np.sin(w)), (lean * 0.65, 12 * s, 0), (-lean * 0.85, -7 * s, 0), ft,
                                right=(46 + 9 * s, -8, 10), left=(-6 - 38 * s, 0, -4), elbow=(-14, 34), wrist=(58, 0, 0), cape=30, sway=22, u=u), 'lin'))
    return keys


def main():
    travel = scaled(SRC, '/tmp/chef_t.glb'); slim.slim('/tmp/chef_t.glb', GLB, rot=0.06, pos=0.002)
    rig = aa.Rig(GLB); P = Pose(rig)
    # on his guard: the stance, breathing
    n = 12
    aa.write_clip(rig, 'chef.en_garde', [(2.4 * i / n, P((0, -0.05 - 0.02 * np.cos(2 * np.pi * i / n), 0.02), (4, 0, 0), (5 + 2.2 * np.sin(2 * np.pi * i / n), 0, 0), (-7, 0, 0), right=(-3 + 2 * np.sin(2 * np.pi * i / n + 0.6), 0, 0), cape=2, sway=5, u=i / n), 'lin') for i in range(n + 1)], 2.4, fps=12)
    aa.write_clip(rig, 'chef.course', run(P, 0.76), 0.76)
    # his fall: the sword planted, a knee, the head; still at the end
    S = Pose(rig, 'chef.sceller', 2.0); y0 = S.foot['d'][1, 3]; keys = [(t, rig.local('chef.sceller', s), 'lin') for t, s in ((0, 0.35), (0.25, 0.75), (0.5, 1.1), (0.75, 1.45), (1.0, 2.0))]
    G = S.g; ix = rig.idx; W0 = rig.world(G); sword = W0[ix('ancrage')].copy(); hands = {k: np.linalg.inv(sword) @ W0[ix('main_' + k)] for k in 'dg'}

    def kneel(k, bow, sag=0.0):
        ft = {'g': ((0.34, y0, 0.10 + 0.52 * k), 0, 6), 'd': ((-0.34, y0 + 0.10 * k, -0.05 - 0.86 * k), 62 * k, -4)}
        t = S((0, -1.04 * k, -0.16 * k), (6 * k, 0, 0), (16 * k + 10 * bow, 0, 0), (10 * k + 30 * bow, 0, 0), ft, cape=-8 * k)
        # both hands stay on the planted sword, which sinks a little and leans
        M = sword.copy(); M[:3, 3] += np.array([0, -0.30 * k - 0.10 * sag, 0.24 * k]); M[:3, :3] = E(-3 * k, 0, 4 * sag) @ M[:3, :3]
        for q, sx in (('d', -1), ('g', 1)):
            T = M @ hands[q]; ik(rig, t, 'bras_' + q, 'coude_' + q, 'main_' + q, T[:3, 3], np.array([sx * 0.9, -0.35, -0.4])); rig.set_world_rot(t, 'main_' + q, T[:3, :3])
        return t
    for t, k, b in ((1.35, .10, .1), (1.7, .55, .25), (1.95, .98, .35), (2.1, 1.0, .45), (2.5, 1.0, .4), (3.2, 1.0, .8), (3.6, 1.0, 1.0), (4.6, 1.0, 1.0)): keys.append((t, kneel(k, b, max(0, b - .4)), 'smooth'))
    aa.write_clip(rig, 'chef.mort', keys, 4.6)
    aa.save(rig); slim.slim(GLB, GLB, rot=0.06, pos=0.002); print(round(os.path.getsize(GLB) / 1e6, 2), 'MB', {k: [v[1].min(0).round(2).tolist(), v[1].max(0).round(2).tolist()] for k, v in travel.items()})
    np.savez('/tmp/chef_travel.npz', **{k: np.column_stack([t, v]) for k, (t, v) in travel.items()})


# ------------------------------------------------------------------ his species file: paced clips, tracks, sounds

W = {  # name: (clip, [[time, time in the clip]...])
    'taille': ('braise', [[0, .95], [.26, 1.42], [.36, 1.62], [.50, 2.02], [.66, 2.14]]),
    'revers': ('braise', [[0, 2.02], [.14, 2.15], [.40, 2.70], [.60, 2.86]]),
    'tournante': ('braise', [[0, 2.78], [.14, 2.92], [.48, 3.60], [.70, 3.85], [1.05, 4.45]]),
    'fendoir': ('faille', [[0, 1.85], [.30, 2.5], [.46, 3.05], [.62, 3.5], [.85, 3.95], [1.2, 4.3]]),
    'crochet': ('faille', [[0, 4.1], [.2, 4.42], [.46, 5.0], [.66, 5.2]]),
    'plongeon': ('faille', [[0, 5.02], [.22, 5.45], [.78, 6.35], [.92, 6.72], [1.15, 7.1], [1.5, 7.9]]),
    'croisee': ('croissants', [[0, .10], [.20, .52], [.42, 1.0], [.48, 1.06], [.72, 1.55], [.92, 1.80]]),
    'bondissante': ('croissants', [[0, 1.62], [.18, 1.92], [.50, 2.55], [.74, 2.85], [1.1, 3.5]]),
    'salve_infernale': ('salve', [[0, 4.55], [.32, 5.1], [.46, 5.45], [.6, 5.75], [.86, 6.2], [.98, 6.5], [1.1, 6.75], [1.34, 7.45], [1.46, 7.92], [1.6, 8.1], [1.95, 9.3], [2.08, 9.7], [2.35, 10.4], [2.8, 11.2]]),
    'foudre': ('eclair', [[0, .55], [.30, 1.15], [.42, 1.36], [.66, 1.95], [.70, 2.02], [1.0, 2.5], [1.35, 3.2]]),
    'souffle': ('gueule', [[0, 1.7], [.45, 3.0], [.55, 3.15], [2.35, 5.6], [2.8, 6.6]]),
    'contre': ('riposte', [[0, .35], [.10, .70], [.55, 1.30], [.78, 1.95], [.94, 2.35], [1.3, 3.1]]),
    'poigne': ('emprise', [[0, .55], [.26, 1.0], [.36, 1.25], [1.35, 2.9], [1.62, 3.65], [2.0, 4.4]]),
    'appel': ('legion', [[0, .2], [.55, 1.35], [.95, 2.1], [1.15, 2.65], [2.0, 3.6], [2.7, 5.6]]),
    'cendres': ('cercle', [[0, .05], [.16, .32], [.40, .66], [.62, .98], [.86, 1.28], [1.08, 1.7], [1.30, 2.32], [1.65, 3.0], [1.95, 3.5]]),
    'dragon': ('essor', [[0, .35], [.35, 1.0], [1.55, 3.4], [1.92, 4.15], [2.9, 6.2], [3.2, 6.7]]),
    'execution': ('sentence', [[0, .7], [.55, 1.75], [.85, 2.45], [1.0, 2.76], [1.16, 3.1], [1.7, 3.95]]),
    'eclipse': ('ultime', [[0, .1], [.6, 1.15], [1.5, 2.6], [2.5, 4.75], [2.72, 5.1], [2.78, 5.2], [3.6, 6.6], [4.3, 7.8]]),
    'defi': ('phase', [[0, .1], [.5, .95], [1.7, 2.8], [2.4, 3.9]]), 'fureur': ('phase2', [[0, .1], [.5, .95], [1.7, 2.8], [2.4, 3.9]]), 'feu_noir': ('phase3', [[0, .1], [.5, .95], [1.7, 2.8], [2.4, 3.9]])}
S = {  # sounds along the clips
    'taille': [(.06, 'lame'), (.32, 'taille')], 'revers': [(.16, 'taille')], 'tournante': [(.16, 'taille'), (.34, 'taille')], 'fendoir': [(.12, 'lame'), (.48, 'taille'), (.62, 'faille')], 'crochet': [(.24, 'taille')],
    'plongeon': [(.12, 'armement'), (.72, 'taille'), (.92, 'faille')], 'croisee': [(.22, 'taille'), (.50, 'taille')], 'bondissante': [(.30, 'taille'), (.66, 'reception')],
    'salve_infernale': [(.05, 'armement'), (.46, 'salve'), (.98, 'salve'), (1.46, 'salve'), (2.08, 'faille')], 'foudre': [(.05, 'armement'), (.42, 'foudre'), (.68, 'faille')], 'souffle': [(.1, 'dragon'), (.55, 'souffle')],
    'contre': [(.08, 'lame'), (.80, 'taille')], 'poigne': [(.1, 'plaques'), (1.62, 'taille')], 'appel': [(.1, 'lame'), (1.15, 'phase1')], 'cendres': [(.18, 'taille'), (.64, 'taille'), (1.32, 'eruption')],
    'dragon': [(.2, 'dragon'), (1.92, 'eruption')], 'execution': [(.1, 'lame'), (1.0, 'taille'), (1.16, 'faille')], 'eclipse': [(.3, 'phase2'), (2.72, 'eruption'), (3.06, 'eruption'), (3.34, 'eruption')],
    'defi': [(.1, 'phase1')], 'fureur': [(.1, 'phase2')], 'feu_noir': [(.1, 'phase3')], 'marche': [(.05, 'step'), (1.05, 'step')], 'course': [(.08, 'step'), (.46, 'step')], 'mort': [(.05, 'lame'), (1.0, 'pointe'), (1.95, 'reception')]}


def tracks():
    rig = aa.Rig(GLB); tr = np.load('/tmp/chef_travel.npz'); fx = {}; ix = rig.idx; r3 = lambda v: [round(float(x), 3) for x in v]
    for c in rig.clip_names():
        if c in ('chef.garde', 'chef.en_garde', 'chef.course', 'chef.marche'): continue
        d = rig.duration(c); a, p, g, h = [], [], [], []
        for t in np.arange(0, d + 1e-6, 1 / 30):
            w = rig.world(rig.local(c, t)); t = round(float(t), 3)
            a.append([t] + r3(w[ix('espadon')][:3, 3]) + r3(w[ix('extremite')][:3, 3]))
            if c == 'chef.emprise': p.append([t] + r3(w[ix('main_g')][:3, 3]) + [0, 0, 1])
            if c == 'chef.gueule': g.append([t] + r3(w[ix('machoire')][:3, 3]) + r3(w[ix('dragon')][:3, 3]))
            if c == 'chef.essor': h.append([t] + r3(w[ix('dragon')][:3, 3]) + [0, 0, 1])
        fx[c + '@lame'] = a
        for k, v in (('@paume', p), ('@gueule', g), ('@dragon', h)):
            if v: fx[c + k] = v
        if c in tr: fx[c + '@racine'] = [[round(float(x), 3) for x in q] + [0, 0, 1] for q in tr[c]]
    return rig, fx


def species():
    rig, fx = tracks(); src = {c: round(rig.duration(c), 4) for c in rig.clip_names()}
    kinds = ['step', 'plaques', 'pointe', 'lame', 'pierre', 'taille', 'faille', 'salve', 'foudre', 'souffle', 'dragon', 'eruption', 'armement', 'reception', 'phase1', 'phase2', 'phase3']
    d = {'width': 1.5, 'height': 4.15, 'health': 1024, 'speed': 0.31, 'attack': 104, 'armor': 28, 'toughness': 14, 'knockback_resistance': 1.0, 'xp': [2600, 3000], 'category': 'monster', 'fire_immune': True,
         'idle': 'chef.en_garde', 'walk': 'chef.marche', 'walk_speed': 1.25, 'run': 'chef.course', 'run_speed': 7.1, 'death': 'chef.mort', 'hurt': '', 'behavior': {'legion': True, 'detect': 44, 'attacks': [], 'absorb': 0.42},
         'sheet': "Chef des Legions (ChatGPT V6), v2.36.0", 'model': 'chef_des_legions', 'clips': src, 'warps': {'chef.' + n: ['chef.' + s, k] for n, (s, k) in W.items()}, 'fx': fx}
    d['sounds'] = {'events': {k: f'behemothmoon:creature.chef_des_legions.{k}' for k in kinds}, 'clips': {'chef.' + c: [[t, k] for t, k in v] for c, v in S.items()}, 'interval': 0}
    json.dump(d, open(RES + 'behemothmoon_creatures/chef_des_legions.json', 'w'), separators=(',', ':')); print('species', os.path.getsize(RES + 'behemothmoon_creatures/chef_des_legions.json') // 1000, 'KB')
    f = lambda *n: [{'name': f'behemothmoon:chef/{x}', 'attenuation_distance': 40} for x in n]
    T = {'step': ('Des pas lourds approchent', 'Heavy steps draw near', f('pas0', 'pas1', 'pas2', 'pas3')), 'plaques': ("Une armure s'entrechoque", 'Armour clatters', f('plaques0', 'plaques1', 'plaques2')), 'pointe': ("L'espadon du Chef frappe le sol", "The Lord's greatsword strikes the ground", f('pointe0')),
         'lame': ("L'espadon du Chef se lève", "The Lord's greatsword rises", f('lame0')), 'pierre': ("L'espadon du Chef quitte la pierre", "The Lord's greatsword leaves the stone", f('pierre0')), 'taille': ("L'espadon du Chef fend l'air", "The Lord's greatsword cuts the air", f('taille0', 'taille1', 'taille2', 'taille3')),
         'faille': ('Le sol se fend', 'The ground splits', f('faille0')), 'salve': ('Un croissant de feu part', 'A crescent of fire flies', f('salve')), 'foudre': ('Le Chef des Légions fond du ciel', 'The Lord of the Legions falls from the sky', f('foudre')), 'souffle': ('Un souffle de dragon', "A dragon's breath", f('souffle')),
         'dragon': ("Le dragon de l'épaulière gronde", 'The dragon of the pauldron growls', f('dragon')), 'eruption': ('Le feu jaillit du sol', 'Fire bursts from the ground', f('eruption0')), 'armement': ("Le Chef des Légions s'arme", 'The Lord of the Legions gathers himself', f('armement')), 'reception': ('Le Chef des Légions retombe', 'The Lord of the Legions lands', f('reception')),
         'phase1': ('Le Chef des Légions relève le défi', 'The Lord of the Legions takes the challenge', f('phase1')), 'phase2': ('Le feu écarlate monte', 'The scarlet fire rises', f('phase2')), 'phase3': ('Le feu noir monte', 'The black fire rises', f('phase3'))}
    json.dump({'kinds': {'chef_des_legions': T}, 'clips': {'chef_des_legions': d['sounds']['clips']}, 'interval': {'chef_des_legions': 0}}, open(os.path.join(H, 'voix_chef.json'), 'w', encoding='utf-8'), ensure_ascii=False, indent=1)


if __name__ == '__main__':
    if '--species' not in sys.argv: main()
    species()
