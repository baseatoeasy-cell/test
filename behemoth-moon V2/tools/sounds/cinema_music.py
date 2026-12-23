"""v2.38.0 - the music and the airs of the film of the first arrival (original, synthesised here): python3 cinema_music.py <out dir>
voyage: 0-53 s follows the shots 1-8 (0, 5, 12, 19, 26, 33, 40, 47), then 22 s of the scarlet drone in reserve if lands come late.
ciel: from shot 9 (the sky, 7 s) through the title (shot 10) and its long tail."""
import subprocess, sys
import numpy as np
from numba import njit
SR = 44100
rng = np.random.default_rng(9)
OUT = sys.argv[1]


def hz(m): return 440.0 * 2 ** ((m - 69) / 12)


def env(n, a, r, curve=1.0):
    e = np.ones(n); na = min(n, int(a * SR)); nr = min(n, int(r * SR))
    e[:na] *= (0.5 - 0.5 * np.cos(np.pi * np.arange(na) / max(1, na))) ** curve
    e[n - nr:] *= 0.5 + 0.5 * np.cos(np.pi * np.arange(nr) / max(1, nr))
    return e


@njit(cache=True)
def lp(x, fc, q):
    """state-variable low pass with a moving cutoff"""
    y = np.zeros_like(x); a = b = 0.0
    for i in range(len(x)):
        g = np.tan(np.pi * min(fc[i], 19000.0) / 44100.0); k = 1.0 / q
        a1 = 1 / (1 + g * (g + k)); v3 = x[i] - b; v1 = a1 * a + a1 * g * v3; v2 = b + g * v1
        a = 2 * v1 - a; b = 2 * v2 - b; y[i] = v2
    return y


@njit(cache=True)
def hp1(x, fc):
    y = np.zeros_like(x); a = np.exp(-2 * np.pi * fc / 44100.0); l = 0.0
    for i in range(len(x)):
        l = (1 - a) * x[i] + a * l; y[i] = x[i] - l
    return y


class Mix:
    def __init__(s, sec): s.n = int(sec * SR); s.dry = np.zeros((s.n, 2)); s.wet = np.zeros((s.n, 2))

    def add(s, t, x, gain=1.0, pan=0.0, send=0.35):
        if x.ndim == 1:
            l, r = np.cos((pan + 1) * np.pi / 4), np.sin((pan + 1) * np.pi / 4); x = np.stack([x * l, x * r], 1) * 1.2
        i = int(t * SR); x = x[:max(0, s.n - i)] * gain
        s.dry[i:i + len(x)] += x * (1 - send * 0.5); s.wet[i:i + len(x)] += x * send

    def out(s, decay=4.2, bright=5200, level=0.9):
        m = int(decay * 1.3 * SR); t = np.arange(m) / SR; ir = np.zeros((m, 2))
        for c in range(2):
            w = rng.standard_normal(m); ir[:, c] = lp(w, 800 + (bright - 800) * np.exp(-t * 2.2 / decay * 2), 0.7) * np.exp(-6.9 * t / decay) * np.minimum(1, t / 0.03)
        ir /= np.sqrt((ir ** 2).sum(0)); N = 1 << int(np.ceil(np.log2(s.n + m)))
        wet = np.fft.irfft(np.fft.rfft(s.wet, N, axis=0) * np.fft.rfft(ir, N, axis=0), N, axis=0)[:s.n]
        y = s.dry + wet * 1.15
        for c in range(2): y[:, c] = hp1(y[:, c], 24.0)
        # a gentle bus: slow levelling, then a soft ceiling
        p = np.sqrt(np.convolve((y ** 2).sum(1), np.ones(SR // 2) / (SR // 2), 'same') + 1e-9); y *= (0.16 / np.maximum(p, 0.03))[:, None] ** 0.35
        y /= np.abs(y).max() * 0.78; return np.tanh(y) / np.tanh(1 / 0.78) * level


def pad(m, dur, a=2.0, r=2.5, bright=1400, sweep=0.5, voices=7, detune=0.09):
    n = int(dur * SR); t = np.arange(n) / SR; o = np.zeros((n, 2)); f0 = hz(m)
    fc = bright * (1 + sweep * np.sin(2 * np.pi * t / max(4, dur) - 1.2)) * (0.45 + 0.55 * env(n, a * 1.3, r))
    for c in range(2):
        x = np.zeros(n)
        for v in range(voices):
            d = (v / (voices - 1) - 0.5) * 2 * detune + rng.normal(0, 0.012); lfo = 0.022 * np.sin(2 * np.pi * (0.13 + 0.07 * v) * t + rng.uniform(0, 6))
            ph = np.cumsum(hz(m + d + lfo)) / SR + rng.uniform(); x += 2 * (ph % 1) - 1
        o[:, c] = lp(x / voices, fc, 0.75)
    return o * env(n, a, r)[:, None]


def choir(m, dur, a=1.6, r=2.4, vowel=0.0, breath=0.05):
    """voices: a glottal pulse through the formants of oo -> ah"""
    n = int(dur * SR); t = np.arange(n) / SR; o = np.zeros((n, 2))
    F0 = np.array([[320, 800, 2500, 3300], [720, 1150, 2700, 3400]]); G = np.array([1.0, 0.55, 0.16, 0.08]); Fm = F0[0] + (F0[1] - F0[0]) * vowel
    for c in range(2):
        for v in range(4):
            vib = 0.13 * np.sin(2 * np.pi * (4.6 + 0.35 * v) * t + rng.uniform(0, 6)) * np.clip(t / 1.4 - 0.3, 0, 1) + rng.normal(0, 0.05)
            ph = np.cumsum(hz(m + vib)) / SR + rng.uniform(); f = hz(m); s = np.zeros(n)
            for h in range(1, 26):
                fh = f * h
                if fh > 6500: break
                g = sum(G[i] / (1 + ((fh - Fm[i]) / (90 + 40 * i)) ** 2) for i in range(4)) + 0.02
                s += np.sin(2 * np.pi * h * ph) * g / h ** 0.35
            o[:, c] += s
        w = rng.standard_normal(n); o[:, c] += breath * lp(w, np.full(n, 2600.0), 0.9)
    return o / 5 * env(n, a, r)[:, None]


def bell(m, dur=5.0, soft=0.0):
    n = int(dur * SR); t = np.arange(n) / SR; f = hz(m); x = np.zeros(n)
    for r, g, d in [(1, 1, 1), (2.0, .55, .75), (3.01, .3, .5), (4.18, .22, .34), (5.43, .12, .24), (6.8, .07, .16)]:
        if f * r < 16000: x += g * (1 - soft) ** (r - 1) * np.sin(2 * np.pi * f * r * t + r) * np.exp(-t * 5.2 / (dur * d))
    return x * np.minimum(1, t / 0.004) * env(n, 0.001, 0.3)


def harp(m, dur=3.0):
    n = int(dur * SR); t = np.arange(n) / SR; f = hz(m); x = np.zeros(n)
    for h in range(1, 15):
        if f * h < 14000: x += np.sin(2 * np.pi * f * h * np.sqrt(1 + 0.0002 * h * h) * t) * np.abs(np.sin(np.pi * h * 0.22)) / h * np.exp(-t * (1.3 + 0.55 * h))
    return x * np.minimum(1, t / 0.003) * env(n, 0.001, 0.2)


def flute(m, dur, a=0.12, r=0.5, bend=0.0):
    n = int(dur * SR); t = np.arange(n) / SR; vib = 0.16 * np.sin(2 * np.pi * 4.9 * t) * np.clip(t * 1.6 - 0.5, 0, 1); ph = np.cumsum(hz(m + vib - bend * np.exp(-t * 14))) / SR
    x = np.sin(2 * np.pi * ph) + 0.28 * np.sin(4 * np.pi * ph) + 0.09 * np.sin(6 * np.pi * ph)
    w = rng.standard_normal(n); f = hz(m) * 2; air = lp(w, np.full(n, min(9000., f * 1.6)), 1.2) - lp(w, np.full(n, f * 0.6), 0.8)
    return (x * (0.9 + 0.1 * np.sin(2 * np.pi * 4.9 * t)) + 0.16 * air) * env(n, a, r)


def low(m, dur, a=0.6, r=1.5, drive=1.6):
    n = int(dur * SR); t = np.arange(n) / SR; ph = hz(m) * t; x = np.sin(2 * np.pi * ph) + .5 * np.sin(4 * np.pi * ph + .4) + .22 * np.sin(6 * np.pi * ph)
    return np.tanh(x * drive) * 0.6 * env(n, a, r)


def drum(f=46, dur=2.6, click=.25):
    n = int(dur * SR); t = np.arange(n) / SR; ph = np.cumsum(f * (1 + 1.5 * np.exp(-t * 26))) / SR
    return np.sin(2 * np.pi * ph) * np.exp(-t * 2.5) + click * lp(rng.standard_normal(n), np.full(n, 420.), .8) * np.exp(-t * 20)


def noise(dur, f0, f1, q=.8, hi=0):
    n = int(dur * SR); fc = np.geomspace(f0, f1, n); o = np.stack([lp(rng.standard_normal(n), fc, q) for _ in range(2)], 1)
    if hi: o -= np.stack([lp(o[:, c], np.full(n, float(hi)), .7) for c in range(2)], 1)
    return o


def brass(m, dur, a=.5, r=.9, bright=1100):
    n = int(dur * SR); t = np.arange(n) / SR; o = np.zeros((n, 2)); e = env(n, a, r)
    for c in range(2):
        x = np.zeros(n)
        for v in range(5): x += 2 * ((np.cumsum(hz(m + rng.normal(0, .05) + .03 * np.sin(2 * np.pi * (.3 + .1 * v) * t + v))) / SR + rng.uniform()) % 1) - 1
        o[:, c] = lp(np.tanh(x / 3), 180 + bright * e ** 1.6, .9)
    return o * e[:, None]


def save(name, y, q=5):
    y = np.clip(y, -1, 1).astype(np.float32)
    subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-f", "f32le", "-ar", str(SR), "-ac", "2", "-i", "-", "-c:a", "libvorbis", "-q:a", str(q), f"{OUT}/{name}.ogg"], input=y.tobytes(), check=True)
    print(name, round(len(y) / SR, 1), "s, rms", round(float(np.sqrt((y ** 2).mean())), 3))


def voyage():
    """D lydian, then through the violet seas (B minor), under them, the caves, and the scarlet D phrygian"""
    M = Mix(75)
    # 1 - the light lets go: a high glass chord, one deep breath
    M.add(0, drum(41, 4, .1), .8, 0, .5); M.add(0, low(26, 7, .05, 3), .42, 0, .1)
    for i, m in enumerate([62, 69, 74, 80, 81]): M.add(.05 + i * .11, bell(m + 12, 6, .3), .11, -.5 + i * .25, .7)
    M.add(0, choir(62, 6.2, .8, 2, .1), .34); M.add(0, choir(69, 6.2, 1.2, 2, .1), .26); M.add(.5, pad(50, 6.5, 1.5, 2, 900), .5)
    M.add(3.2, noise(2.0, 300, 7000, .9, 250) * env(int(2 * SR), 1.8, .1, 2)[:, None], .22, 0, .6)
    # 2 - the Vale opens: strings wide, the theme on the flute
    M.add(5, drum(44, 4, .3), .9, 0, .5)
    for t0, d, ch, b in [(5, 4.1, [50, 57, 62, 66, 69, 76], 38), (8.6, 4.1, [52, 59, 64, 68, 71, 76], 40), (12.2, 3.9, [47, 54, 62, 66, 69, 73], 35), (15.6, 4.2, [43, 55, 59, 62, 66, 73], 31)]:
        for i, m in enumerate(ch): M.add(t0, pad(m, d + 1.6, .9 if t0 > 5 else .35, 1.9, 1700 + 350 * (t0 < 12)), .3, 0, .45)
        M.add(t0, low(b, d + .8, .3, 1.2), .42, 0, .1); M.add(t0, choir(ch[3] + 12, d + 1.4, 1, 1.8, .55), .13, 0, .6)
    theme = [(5.6, 69, .9), (6.5, 74, 1.3), (7.8, 76, .45), (8.25, 78, 1.7), (9.95, 80, .5), (10.45, 78, .6), (11.05, 76, 1.5), (12.7, 78, .8), (13.5, 81, 1.25), (14.75, 80, .4), (15.15, 78, .5), (15.65, 74, 1.7), (17.35, 73, .5), (17.85, 69, 1.5)]
    for t0, m, d in theme: M.add(t0, flute(m, d + .35, .1, .4, .25), .2, .12, .6)
    arp = [62, 69, 74, 78, 81, 78, 74, 69]; arps = {5: 0, 8.6: 2, 12.2: -3, 15.6: -7}
    for k in range(int(13.6 / .3)):
        t0 = 5.2 + k * .3; base = max(x for x in arps if x <= t0); m = [arp, [64, 68, 71, 76, 80, 76, 71, 68], [59, 62, 66, 69, 74, 69, 66, 62], [55, 62, 66, 71, 73, 71, 66, 62]][sorted(arps).index(base)][k % 8]
        M.add(t0 + rng.normal(0, .008), harp(m + (12 if t0 > 12 and k % 3 == 0 else 0), 2.6), .16 * (1 - .35 * (k % 2)), .5 * np.sin(k * .9), .45)
    for k in range(9): M.add(12.3 + k * .72, bell([86, 90, 93, 88, 85, 90, 93, 97, 90][k], 3.5, .4), .05, -.7 + k * .17, .8)
    # 4 - the Seas: B minor, wide and slow, the swell of the water
    for t0, d, ch, b in [(19, 3.7, [47, 54, 59, 62, 66, 73], 35), (22.5, 3.9, [43, 50, 59, 62, 66, 69], 31)]:
        for m in ch: M.add(t0, pad(m, d + 1.6, .8, 1.6, 1300), .33, 0, .5)
        M.add(t0, low(b, d + .6, .4, 1), .45, 0, .1)
    for t0, m, d in [(19.5, 66, 1.4), (20.9, 73, 1.5), (22.6, 71, .6), (23.2, 69, .6), (23.8, 74, 2.0)]: M.add(t0, choir(m, d + .7, .3, .8, .7), .32, .1, .6); M.add(t0, flute(m + 12, d + .3, .15, .5), .06, -.2, .7)
    M.add(23.4, noise(2.6, 5000, 260, .8, 90) * env(int(2.6 * SR), 1.7, .5)[:, None], .34, 0, .3)
    # 5 - under the surface: everything muffled, pearls of light, a slow giant
    M.add(26, drum(36, 5, .5), .95, 0, .7); M.add(26, low(28, 7.6, .4, 2), .46, 0, .2)
    for m in [52, 59, 62, 66]: M.add(26, pad(m, 8.2, 1, 2.2, 420, .4), .55, 0, .6)
    for k in range(17): M.add(26.5 + k * .39 + rng.normal(0, .03), bell([78, 83, 86, 90, 85, 81, 78, 88][k % 8] - (12 if k % 5 == 0 else 0), 3.4, .5), .085, .8 * np.sin(k * 1.7), .9)
    for t0, m0, m1 in [(27.6, 50, 45), (30.3, 47, 40)]: # a far call
        n = int(2.7 * SR); t = np.arange(n) / SR; g = m0 + (m1 - m0) * np.clip(t / 2.2, 0, 1) ** 1.4 + .2 * np.sin(2 * np.pi * 3.1 * t); ph = np.cumsum(hz(g)) / SR
        M.add(t0, (np.sin(2 * np.pi * ph) + .5 * np.sin(4 * np.pi * ph) + .2 * np.sin(6 * np.pi * ph)) * env(n, .7, 1.3), .2, .4 if t0 < 29 else -.4, .95)
    # 6 - the depths: a held breath, drops of crystal
    M.add(33, low(33, 7.6, .8, 1.6), .34, 0, .3)
    for m in [57, 64, 69, 71]: M.add(33, choir(m, 7.8, 2, 2, .05, .1), .2, 0, .8)
    M.add(33.2, pad(76, 7.4, 2.4, 2.2, 2400), .09, 0, .9)
    for t0, m in [(33.5, 88), (34.1, 83), (34.75, 81), (35.9, 86), (36.5, 88), (37.1, 93), (38.2, 81), (38.7, 83), (39.3, 76)]: M.add(t0, bell(m, 4.5, .15), .12, rng.uniform(-.7, .7), .9)
    for k in range(8): M.add(33.9 + k * .8, harp(45 + [0, 7, 12, 14, 19, 14, 12, 7][k], 3), .16, .3 * (-1) ** k, .7)
    M.add(38.2, noise(1.9, 90, 900, 1.1) * env(int(1.9 * SR), 1.75, .08, 2)[:, None], .55, 0, .4)
    # 7 - the Scarlet Lands: D phrygian, war drums, the choir sinks
    for t0, g in [(40, 1.15), (41.75, .6), (42.2, .75), (43.5, 1), (45.25, .6), (45.7, .75), (47, 1.15), (48.75, .55), (49.2, .75), (50.5, 1), (52.25, .6), (52.7, .8)]: M.add(t0, drum(39, 2.6, .55), g, 0, .45)
    for t0, d, ch in [(40, 3.6, [38, 45, 50, 53]), (43.5, 3.6, [39, 46, 51, 55]), (47, 3.6, [38, 45, 50, 53, 57]), (50.5, 3.4, [36, 43, 51, 55, 58])]:
        for m in ch: M.add(t0, brass(m, d + .7, .35, .9, 1000 if t0 < 47 else 1250), .27, 0, .4)
        M.add(t0, low(ch[0] - 12, d + .5, .05, .9, 2.6), .5, 0, .1)
    for t0, m, d in [(40.6, 62, 1.7), (42.3, 63, 1.1), (43.6, 67, 1.6), (45.2, 63, 1.6), (47.2, 69, 1.7), (48.9, 70, 1.4), (50.5, 67, 1.3), (51.8, 63, 2.2)]:
        M.add(t0, choir(m, d + .7, .2, .8, .85), .36, -.1, .6); M.add(t0, choir(m - 12, d + .7, .2, .8, .6), .36, .15, .6)
    for k in range(52): M.add(40 + k * .25, harp(38 + [0, 0, 12, 1, 0, 7, 0, 13][k % 8], .5), .13 * (.7 + .5 * (k % 4 == 0)), .35 * (-1) ** k, .2)
    # reserve: the drone goes on, dying slowly
    for t0 in (53.5, 59, 65): 
        for m in (38, 45, 50): M.add(t0, pad(m, 7.5, 2, 3, 500), .4 * (1 - (t0 - 53) / 22), 0, .5)
    y = M.out(4.4); n = len(y); y[-6 * SR:] *= np.linspace(1, 0, 6 * SR)[:, None] ** 1.5; return y


def ciel():
    """the sky: B flat over D, everything rises to D major with the title at 7.5 s"""
    M = Mix(26)
    for m in [46, 58, 62, 65, 69]: M.add(0, pad(m, 4.6, 1.0, 1.6, 1500), .33, 0, .6)
    for m in [48, 60, 64, 67, 74]: M.add(3.5, pad(m, 4.8, .9, 1.4, 2000), .33, 0, .6)
    M.add(0, low(34, 4.2, .8, 1), .38, 0, .1); M.add(3.5, low(36, 4.3, .4, .8), .42, 0, .1)
    for t0, m, d in [(.4, 74, 1.7), (2.1, 77, 1.3), (3.5, 79, 1.6), (5.1, 81, 2.3)]: M.add(t0, choir(m, d + 1, .5, 1.1, .5), .27, 0, .8); M.add(t0, choir(m - 12, d + 1, .5, 1.1, .4), .22, 0, .8)
    st = [86, 93, 89, 98, 94, 101, 91, 96]
    for k in range(20): M.add(.2 + k * .35 + rng.normal(0, .02), bell(st[k % 8] - (12 if k % 7 == 3 else 0), 4, .35), .05, .9 * np.sin(k * 2.1), .95)
    M.add(5.2, noise(2.3, 250, 9000, .8, 250) * env(int(2.3 * SR), 2.15, .1, 2)[:, None], .26, 0, .7)
    M.add(7.4, drum(37, 6, .3), 1.2, 0, .7); M.add(7.4, low(26, 11, .05, 6), .5, 0, .15)
    for m in [50, 57, 62, 66, 69, 76, 81]: M.add(7.4, pad(m, 12.5, .3, 8, 2300, .3), .3, 0, .6)
    for m in [62, 69, 74, 78]: M.add(7.4, choir(m, 9, .35, 5.5, .8), .25, 0, .75)
    for i, m in enumerate([62, 69, 74, 78, 81, 86, 90, 93]): M.add(7.45 + i * .13, bell(m, 8, .25), .12, -.6 + i * .17, .8)
    for t0, m, d in [(8.4, 69, .9), (9.3, 74, 1.4), (10.7, 76, .5), (11.2, 78, 3.4)]: M.add(t0, flute(m + 12, d + .5, .12, 1.0, .2), .17, .1, .8)
    for k in range(22): M.add(8.2 + k * .34, harp([50, 57, 62, 66, 69, 74, 78, 81][k % 8], 3), .13 * (1 - k / 26), .5 * np.sin(k), .6)
    y = M.out(5.5); y[-7 * SR:] *= np.linspace(1, 0, 7 * SR)[:, None] ** 1.6; return y


def wind(sec, lo, hi, speed, depth, seed):
    global rng; rng = np.random.default_rng(seed); n = int(sec * SR); t = np.arange(n) / SR; o = np.zeros((n, 2))
    for c in range(2):
        g = .5 + .5 * np.sin(2 * np.pi * speed * t + c * .8 + seed) * np.sin(2 * np.pi * speed * .43 * t + seed * 2); f = lo + (hi - lo) * g; o[:, c] = lp(rng.standard_normal(n), f, .9) * (1 - depth + depth * g)
    return o


def airs():
    def fin(name, y, lev, a=.4, r=1.0): y = y / (np.sqrt((y ** 2).mean()) + 1e-9) * lev; y = np.tanh(y) * env(len(y), a, r)[:, None]; save(name, y, 3)
    # the Vale: leaves, a brook, birds of nowhere (15 s: shots 2 and 3)
    y = wind(17, 350, 1500, .13, .5, 1) * .5; n = len(y); t = np.arange(n) / SR; lv = np.stack([hp1(rng.standard_normal(n), 3500.) for _ in range(2)], 1) * (.05 + .05 * np.sin(2 * np.pi * .19 * t) ** 2)[:, None]; y += lv * .8
    for k in range(26):
        t0 = rng.uniform(.5, 15.5); f = rng.uniform(1500, 3000); d = rng.uniform(.09, .2); p = rng.uniform(-.8, .8)
        for j in range(rng.integers(1, 5)):
            m = int(d * SR); u = np.arange(m) / m; s = np.sin(2 * np.pi * np.cumsum(f * (1 + .22 * np.sin(np.pi * u * rng.uniform(.8, 2)))) / SR) * np.sin(np.pi * u) ** 1.5 * rng.uniform(.05, .13); i = int((t0 + j * d * 1.35) * SR)
            if i + m < n: y[i:i + m, 0] += s * (1 - p) * .7; y[i:i + m, 1] += s * (1 + p) * .7
    fin("air_val", y, .10)
    y = wind(9, 300, 1700, .22, .6, 4) * .8; t = np.arange(len(y)) / SR; y += np.stack([lp(rng.standard_normal(len(y)), 500 + 1400 * np.clip(np.sin(2 * np.pi * .16 * t + c), 0, 1) ** 2, .7) * (.25 + np.clip(np.sin(2 * np.pi * .16 * t + c), 0, 1) ** 2) for c in range(2)], 1); y *= (.5 + .5 * np.clip(t / 6, 0, 1))[:, None]; fin("air_mer", y, .15)
    y = np.stack([lp(rng.standard_normal(9 * SR), 170 + 60 * np.sin(2 * np.pi * .2 * np.arange(9 * SR) / SR + c), 1.0) for c in range(2)], 1); n = len(y); y *= .5
    sp = noise(1.4, 6000, 200, .7) * env(int(1.4 * SR), .01, 1.3)[:, None] ** 2; y[:len(sp)] += sp * .5
    for k in range(60):
        t0 = rng.exponential(1.4) if k < 30 else rng.uniform(0, 8.5); f = rng.uniform(300, 1100); m = int(rng.uniform(.03, .09) * SR); u = np.arange(m) / SR; i = int(t0 * SR); p = rng.uniform()
        if i + m < n: s = np.sin(2 * np.pi * f * u * (1 + 4 * u)) * np.exp(-u * 45) * .28; y[i:i + m, 0] += s * p; y[i:i + m, 1] += s * (1 - p)
    fin("air_fond", y, .16, .02)
    M = Mix(9); w = wind(9, 90, 260, .1, .4, 7); M.add(0, w, .5, 0, .5)
    for k in range(15): M.add(rng.uniform(.2, 7.5), bell(rng.integers(84, 98), .5, .6), rng.uniform(.1, .35), rng.uniform(-.9, .9), .9)
    fin("air_grotte", M.out(3.0), .10)
    y = wind(9, 120, 700, .21, .6, 11); n = len(y); t = np.arange(n) / SR; y += np.stack([lp(rng.standard_normal(n), np.full(n, 70.), 1.2) for _ in range(2)], 1) * 3.2 * (.6 + .4 * np.sin(2 * np.pi * .31 * t))[:, None]
    for k in range(150): i = rng.integers(0, n - 900); s = rng.standard_normal(600) * np.exp(-np.arange(600) / rng.uniform(25, 120)) * rng.uniform(.1, .7); p = rng.uniform(); y[i:i + 600, 0] += s * p; y[i:i + 600, 1] += s * (1 - p)
    fin("air_cendre", y, .17)
    y = wind(8, 200, 800, .2, .5, 13) * .6; t = np.arange(len(y)) / SR; y += np.stack([lp(rng.standard_normal(len(y)), 260 + 1500 * np.clip(np.sin(2 * np.pi * .21 * t + c * .5 - .4), 0, 1) ** 2, .7) * (.3 + 1.3 * np.clip(np.sin(2 * np.pi * .21 * t + c * .5 - .4), 0, 1) ** 2) for c in range(2)], 1); fin("air_rivage", y, .15)
    y = wind(9, 180, 700, .12, .5, 17); n = len(y); t = np.arange(n) / SR
    for k in range(5): f = 3600 + 310 * k; g = (np.sin(2 * np.pi * (7 + k) * t) > .1) * (np.sin(2 * np.pi * (.4 + .09 * k) * t + k) > .1); g = lp(g.astype(float), np.full(n, 60.), .7); s = np.sin(2 * np.pi * f * t) * g * .05; y[:, 0] += s * (.2 + .2 * k); y[:, 1] += s * (1 - .2 * k)
    fin("air_nuit", y, .08)


if __name__ == "__main__":
    what = sys.argv[2:] or ["voyage", "ciel", "airs"]
    if "voyage" in what: save("voyage", voyage())
    if "ciel" in what: rng = np.random.default_rng(3); save("ciel", ciel())
    if "airs" in what: airs()
