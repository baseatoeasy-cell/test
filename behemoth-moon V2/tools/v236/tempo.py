"""v2.36.0 - Korvath's moves at a fighter's pace: the same clips with their long wind-ups and recoveries cut (CreatureSpecies
"warps"), and their sound re-timed on the same map (overlap-add), so the blow still sounds when it lands."""
import json, os, subprocess
import numpy as np
ROOT = os.path.normpath(os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', '..'))
RES = ROOT + '/src/main/resources/'
K = {  # new name: (source, [[time, time in the source]...])
    'garde': ('revers', [[0, .50], [1.6, .72], [3.2, .50]]),
    'taille': ('revers', [[0, .90], [.30, 1.28], [.38, 1.40], [.54, 1.86], [.72, 2.06], [1.0, 2.26]]),
    'remontee': ('revers', [[0, 2.14], [.20, 2.34], [.28, 2.45], [.44, 2.85], [.62, 3.05], [1.05, 3.60]]),
    'double': ('revers', [[0, .90], [.30, 1.28], [.38, 1.40], [.54, 1.86], [.70, 2.24], [.80, 2.42], [.96, 2.85], [1.16, 3.05], [1.55, 3.60]]),
    'fracas': ('seisme', [[0, 1.12], [.26, 1.60], [.46, 2.10], [.56, 2.43], [.68, 2.75], [.90, 3.02], [1.18, 3.50], [1.50, 3.95]]),
    'tourbillon': ('rotation', [[0, .80], [.22, 1.10], [.66, 2.45], [.661, 1.17], [1.06, 2.45], [1.061, 1.17], [1.46, 2.45], [1.62, 2.80], [1.95, 3.35]]),
    'plongeon': ('bond', [[0, .55], [.22, .95], [.60, 1.60], [.82, 1.95], [.95, 2.25], [1.15, 2.52], [1.55, 3.10]]),
    'coup_de_pied': ('talon', [[0, .45], [.32, 1.10], [.50, 1.30], [.90, 1.95]]),
    'contre': ('riposte', [[0, .25], [.16, .45], [.40, .85], [.56, 1.25], [.75, 1.50], [1.05, 2.10]]),
    'lancer': ('rappel', [[0, .80], [.42, 1.50], [.80, 2.45], [1.25, 3.40], [1.60, 4.30]]),
    'sentence': ('jugement', [[0, .80], [.42, 1.50], [.80, 2.45], [1.20, 3.40], [1.42, 4.20], [1.55, 4.55], [2.25, 6.15], [2.55, 6.60], [3.0, 7.30]]),
    'jugement_dernier': ('verdict', [[0, 0], [1.1, 2.2], [1.9, 4.0], [2.5, 5.0], [3.1, 6.0], [3.7, 7.5], [4.75, 8.85], [4.95, 9.0]]),
    'defi': ('entree', [[0, 1.2], [1.0, 2.6], [2.3, 5.45], [3.5, 7.3]]),
    'fureur': ('ascension', [[0, 0], [1.2, 1.75], [2.5, 4.1]]),
    'folie': ('apogee', [[0, 0], [1.5, 2.45], [2.8, 4.7]]),
}


def pcm(path):
    raw = subprocess.run(['ffmpeg', '-v', 'error', '-i', path, '-f', 's16le', '-ac', '1', '-ar', '44100', '-'], capture_output=True, check=True).stdout
    return np.frombuffer(raw, '<i2').astype(np.float32) / 32768


def retime(x, keys, sr=44100, g=0.05):
    """Overlap-add: the grain heard at t is the one the source had at the mapped time (the last quarter second rings on)."""
    t, s = (np.array(c, float) for c in zip(*keys)); end = t[-1] + 0.35; n = int(end * sr); w = int(g * sr); hop = w // 2; win = np.hanning(w); out = np.zeros(n + w); norm = np.zeros(n + w) + 1e-6
    for i in range(0, n, hop):
        c = (i + hop) / sr; src = np.interp(c, t, s) + max(0, c - t[-1]); a = int(src * sr) - hop
        k = max(0, -a); seg = x[max(0, a):a + w]
        if len(seg) < 8:
            continue
        out[i + k:i + k + len(seg)] += seg * win[k:k + len(seg)]; norm[i + k:i + k + len(seg)] += win[k:k + len(seg)]
    y = out / np.maximum(norm, 0.35); f = int(0.2 * sr); y[n - f:n] *= np.linspace(1, 0, f); return y[:n]


def main():
    plain = {}
    for new, (src, keys) in K.items():
        if new == 'garde':
            continue
        y = retime(pcm(RES + f'assets/behemothmoon/sounds/korvath/{src}.ogg'), keys); p = RES + f'assets/behemothmoon/sounds/korvath/{new}.ogg'
        subprocess.run(['ffmpeg', '-v', 'error', '-y', '-f', 's16le', '-ac', '1', '-ar', '44100', '-i', '-', '-c:a', 'libvorbis', '-q:a', '4', p], input=(np.clip(y, -1, 1) * 32767).astype('<i2').tobytes(), check=True)
        plain[f'creature.korvath.{new}'] = {'sounds': [{'name': f'behemothmoon:korvath/{new}'}]}
    json.dump(plain, open(os.path.join(ROOT, 'tools/v236/sons_korvath.json'), 'w'), indent=1)
    for v in ('', '_i', '_ii', '_iii'):
        p = RES + f'behemothmoon_creatures/korvath{v}.json'; j = json.load(open(p))
        j['warps'] = {'korvath.' + n: ['korvath.' + s, k] for n, (s, k) in K.items()}
        j['clips'].update({'korvath.course': 0.72, 'korvath.epaule': 0.52, 'korvath.agenouille': 4.0, 'korvath.releve': 2.25})
        j.update({'idle': 'korvath.garde', 'run': 'korvath.course', 'run_speed': 6.17, 'attack': 88, 'speed': 0.3, 'health': 1000, 'armor': 24})
        j['behavior'].update({'legion': True, 'absorb': 0.25})
        ev, cl = j['sounds']['events'], j['sounds']['clips']
        for n in K:
            if n != 'garde':
                ev[n] = f'behemothmoon:creature.korvath.{n}'; cl['korvath.' + n] = [[0.0, n]]
        cl['korvath.course'] = [[0.02, 'assaut'], [0.38, 'marche']]; cl['korvath.epaule'] = [[0.02, 'assaut']]; cl['korvath.releve'] = [[0.0, 'ascension']]
        json.dump(j, open(p, 'w'), ensure_ascii=False, separators=(',', ':'))
    print(len(plain), 'sounds re-timed')


if __name__ == '__main__':
    main()
