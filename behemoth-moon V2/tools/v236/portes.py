"""v2.36.0 - the doors of the three peoples open for real (Alexandre, 22/12: "les portes, elles disparaissent"): the frame
(what the open model kept) and the leaf (the rest of the closed one) are told apart, cell by cell; the leaf is drawn by the
block entity while it moves and when it stands open (client/VantauxRenderer). Prints what the Java side needs."""
import json, os
B = os.path.normpath(os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', '..', 'src/main/resources/assets/behemothmoon')) + '/'
DOORS = {'val/huis': (2, 3, 'val_huis'), 'val/grande_porte': (4, 5, 'val_grande_porte'), 'legion/herse': (3, 3, 'legion_herse'), 'legion/cachot': (1, 2, 'legion_cachot'), 'croissant/rideau': (2, 3, 'croissant_rideau')}


def load(p):
    return json.load(open(B + p))


def dump(p, j):
    json.dump(j, open(B + p, 'w'), separators=(',', ':'))


def inside(e, frame):
    return any(all(f['from'][k] - 0.26 <= e['from'][k] and e['to'][k] <= f['to'][k] + 0.26 for k in range(3)) for f in frame)


def main():
    for d, (w, h, bs) in DOORS.items():
        lo, hi, n, fr = [99] * 3, [-99] * 3, 0, 0
        for i in range(w * h):
            s = '' if i == 0 else f'_{i}'; shut = load(f'models/block/{d}{s}.json'); op = load(f'models/block/{d}{s}_ouvert.json'); frame = op.get('elements', [])
            leaf = [e for e in shut['elements'] if not inside(e, frame)]; fr += len(frame); n += len(leaf)
            for e in leaf:
                for k in range(3):
                    off = (i % w * 16, i // w * 16, 0)[k]; lo[k] = min(lo[k], e['from'][k] + off); hi[k] = max(hi[k], e['to'][k] + off)
                for f in e['faces'].values():
                    f.pop('cullface', None)
            m = dict(shut); m['elements'] = leaf or [{'from': [0, 0, 0], 'to': [0, 0, 0], 'faces': {}}]; dump(f'models/block/{d}_feuille{s or "_0"}.json', m)
        v = load(f'blockstates/{bs}.json')['variants']; out = {}
        for k, x in v.items():
            if 'mouvement' in k:
                continue
            if 'open=false' in k:
                out[k + ',mouvement=false'] = x; o = dict(v[k.replace('open=false', 'open=true')]); out[k + ',mouvement=true'] = o
            else:
                out[k] = x
        dump(f'blockstates/{bs}.json', {'variants': out}); print(d, 'leaf boxes', n, 'frame', fr, 'leaf', [round(x, 2) for x in lo], [round(x, 2) for x in hi])


main()
