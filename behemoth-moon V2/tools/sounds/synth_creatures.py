"""v2.19.0 - the Vale's own creature sounds, synthesised (no recording, nothing taken from Minecraft): the Valcorne's
bugle and grunts, the Plieur's trill, the Oriflamme's airy hum, the Sonde-roche's resonant knocks, the Echassier's
croak, and the Vale's wind chimes and breeze. Writes mono Ogg Vorbis files into
src/main/resources/assets/behemothmoon/sounds/creature/ and .../ambient/.

    python3 tools/sounds/synth_creatures.py
"""
import os
import subprocess
import tempfile
import wave

import numpy as np
from scipy import signal

SR = 44100
ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "src", "main", "resources", "assets", "behemothmoon", "sounds")
rng = np.random.default_rng(7)


def t_(d):
    return np.arange(int(SR * d)) / SR


def env(n, a, r, hold=None):
    e = np.ones(n)
    na, nr = max(1, int(a * SR)), max(1, int(r * SR))
    e[:na] = np.linspace(0, 1, na) ** 1.5
    e[-nr:] *= np.linspace(1, 0, nr) ** 2
    return e


def bp(x, lo, hi, order=2):
    b, a = signal.butter(order, [lo / (SR / 2), hi / (SR / 2)], btype="band")
    return signal.lfilter(b, a, x)


def lp(x, f, order=2):
    b, a = signal.butter(order, f / (SR / 2))
    return signal.lfilter(b, a, x)


def hp(x, f, order=2):
    b, a = signal.butter(order, f / (SR / 2), btype="high")
    return signal.lfilter(b, a, x)


def formant(x, f, q=6.0):
    b, a = signal.iirpeak(f / (SR / 2), q)
    return signal.lfilter(b, a, x)


def osc(freq):
    """Oscillator following a frequency curve (array), returns the phase."""
    return 2 * np.pi * np.cumsum(freq) / SR


def reverb(x, size=0.25, mix=0.25):
    n = int(SR * size)
    ir = rng.standard_normal(n) * np.exp(-np.linspace(0, 6, n))
    ir = lp(ir, 3200)
    y = np.convolve(x, ir)[: len(x) + n // 2]
    y = y / (np.max(np.abs(y)) + 1e-9) * np.max(np.abs(x))
    out = np.zeros(len(y))
    out[: len(x)] += x * (1 - mix)
    out += y * mix
    return out


def save(x, rel):
    x = np.asarray(x, dtype=np.float64)
    x = x - np.mean(x)
    peak = np.max(np.abs(x)) + 1e-9
    x = x / peak * 0.89
    fade = int(0.01 * SR)
    x[-fade:] *= np.linspace(1, 0, fade)
    path = os.path.join(ROOT, rel + ".ogg")
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with tempfile.NamedTemporaryFile(suffix=".wav", delete=False) as f:
        tmp = f.name
    with wave.open(tmp, "wb") as w:
        w.setnchannels(1)
        w.setsampwidth(2)
        w.setframerate(SR)
        w.writeframes((x * 32767).astype(np.int16).tobytes())
    subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-i", tmp, "-ac", "1", "-c:a", "libvorbis", "-q:a", "4", path], check=True)
    os.remove(tmp)
    print(rel, round(len(x) / SR, 2), "s")


# ---------------------------------------------------------------- Valcorne

def bugle(f0, rise, hold, drop, young=False):
    """A deer's bugle: a breathy rise to a long whistled note with vibrato, then a fall and two grunts."""
    d = rise + hold + drop
    t = t_(d)
    f = np.interp(t, [0, rise * 0.4, rise, rise + hold, d], [f0 * 0.32, f0 * 0.6, f0, f0 * 1.04, f0 * 0.42])
    f = f * (1 + 0.012 * np.sin(2 * np.pi * 5.5 * t) * (t > rise))
    ph = osc(f)
    tone = np.sin(ph) + 0.45 * np.sin(2 * ph) + 0.18 * np.sin(3 * ph) + 0.08 * np.sin(4 * ph)
    breath = bp(rng.standard_normal(len(t)), 900, 4200) * 0.16
    x = tone * env(len(t), 0.12, 0.35) + breath * env(len(t), 0.05, 0.2)
    if not young:
        for k, start in enumerate([d - 0.05, d + 0.28]):
            g = grunt(105 + k * 8, 0.22)
            pad = np.zeros(int((start) * SR) + len(g))
            pad[int(start * SR):] += g * 0.8
            x = np.concatenate([x, np.zeros(len(pad) - len(x))]) + pad
    return reverb(x, 0.35, 0.18)


def grunt(f0, d):
    t = t_(d)
    f = f0 * (1 + 0.15 * np.exp(-t * 12)) * (1 + 0.02 * rng.standard_normal(len(t)).cumsum() / np.sqrt(len(t)))
    ph = osc(f)
    pulses = signal.sawtooth(ph) + 0.3 * rng.standard_normal(len(t))
    v = formant(pulses, 480, 4) + 0.7 * formant(pulses, 1150, 5) + 0.3 * formant(pulses, 2400, 6)
    return lp(v, 3500) * env(len(t), 0.02, d * 0.6)


# ---------------------------------------------------------------- Plieur de cime

def trill(base, notes, gap):
    out = []
    for i in range(notes):
        d = 0.055 + rng.random() * 0.03
        t = t_(d)
        f = base * (1 + 0.25 * t / d) * (1 + 0.06 * i)
        x = np.sin(osc(f)) * env(len(t), 0.005, d * 0.7) + 0.2 * np.sin(2 * osc(f)) * env(len(t), 0.005, d * 0.7)
        out.append(x)
        out.append(np.zeros(int(gap * SR * (0.7 + rng.random() * 0.6))))
    return reverb(np.concatenate(out), 0.2, 0.2)


# ---------------------------------------------------------------- Oriflamme du Val

def hum(f0, d):
    t = t_(d)
    x = np.zeros(len(t))
    for k, (m, a) in enumerate([(1, 1.0), (1.5, 0.5), (2.0, 0.35), (3.01, 0.15)]):
        det = 1 + 0.003 * np.sin(2 * np.pi * (0.3 + k * 0.17) * t)
        x += a * np.sin(osc(f0 * m * det))
    x *= 0.6 + 0.4 * np.sin(2 * np.pi * 1.7 * t) ** 2
    air = bp(rng.standard_normal(len(t)), 1500, 6000) * 0.25 * (0.5 + 0.5 * np.sin(2 * np.pi * 0.6 * t))
    return reverb((x + air) * env(len(t), 0.4, 0.8), 0.5, 0.35)


def puff(d=1.6):
    t = t_(d)
    n = lp(rng.standard_normal(len(t)), 1800) * env(len(t), 0.03, d * 0.8)
    sparkle = np.zeros(len(t))
    for i in range(14):
        s = int(rng.random() * (d - 0.3) * SR)
        f = 2500 + rng.random() * 3500
        dd = 0.18
        tt = t_(dd)
        sparkle[s:s + len(tt)] += np.sin(osc(np.full(len(tt), f))) * np.exp(-tt * 18) * 0.25
    return reverb(n * 0.7 + sparkle, 0.4, 0.3)


# ---------------------------------------------------------------- Sonde-roche

def knock(pitch):
    d = 0.45
    t = t_(d)
    hit = bp(rng.standard_normal(len(t)), 600, 3000) * np.exp(-t * 90)
    modes = sum(a * np.sin(osc(np.full(len(t), f * pitch))) * np.exp(-t * dec)
                for f, a, dec in [(820, 0.7, 14), (1340, 0.5, 18), (2210, 0.35, 24), (3480, 0.2, 30)])
    return reverb(hit * 1.2 + modes * 0.6, 0.25, 0.25)


def clicks(n):
    out = []
    for i in range(n):
        t = t_(0.03)
        out.append(hp(rng.standard_normal(len(t)), 1500) * np.exp(-t * 200) * (0.5 + rng.random() * 0.5))
        out.append(np.zeros(int((0.05 + rng.random() * 0.09) * SR)))
    return reverb(np.concatenate(out), 0.15, 0.2)


# ---------------------------------------------------------------- Echassier d'Ilun

def croak(f0, d, harsh=1.0):
    t = t_(d)
    f = f0 * (1 + 0.08 * np.sin(np.pi * t / d)) * (1 + 0.03 * rng.standard_normal(len(t)))
    ph = osc(f)
    src = signal.square(ph, 0.3) + harsh * 0.6 * rng.standard_normal(len(t))
    v = formant(src, 760, 4) + 0.8 * formant(src, 1450, 5) + 0.4 * formant(src, 2600, 6)
    am = 0.7 + 0.3 * np.sign(np.sin(2 * np.pi * 38 * t))
    return reverb(lp(v * am, 4500) * env(len(t), 0.015, d * 0.4), 0.3, 0.2)


# ---------------------------------------------------------------- the Vale

def chimes(d=3.0, count=5, base=880):
    t = t_(d)
    x = np.zeros(len(t))
    scale = [1, 9 / 8, 5 / 4, 3 / 2, 5 / 3, 2]
    for i in range(count):
        s = int(rng.random() * (d - 1.2) * SR)
        f = base * scale[rng.integers(len(scale))]
        tt = t_(1.2)
        bell = sum(a * np.sin(osc(np.full(len(tt), f * m))) * np.exp(-tt * dec) for m, a, dec in [(1, 1, 3), (2.76, 0.4, 6), (5.4, 0.2, 9)])
        x[s:s + len(tt)] += bell * (0.4 + rng.random() * 0.5)
    return reverb(x, 0.8, 0.45)


def breeze(d=4.0):
    t = t_(d)
    n = rng.standard_normal(len(t))
    sweep = 400 + 600 * (0.5 + 0.5 * np.sin(2 * np.pi * t / d - np.pi / 2))
    y = np.zeros(len(t))
    block = 2048
    for i in range(0, len(t), block):
        f = sweep[i]
        b, a = signal.butter(2, [f * 0.7 / (SR / 2), f * 1.6 / (SR / 2)], btype="band")
        y[i:i + block] = signal.lfilter(b, a, n[i:i + block])
    return y * np.sin(np.pi * t / d) ** 2


def bell(f0, d=2.2):
    t = t_(d)
    x = sum(a * np.sin(osc(np.full(len(t), f0 * m))) * np.exp(-t * dec) for m, a, dec in
            [(1, 1.0, 2.2), (2.0, 0.5, 3.0), (2.76, 0.45, 4.0), (5.4, 0.25, 7.0), (8.93, 0.12, 10.0)])
    strike = hp(rng.standard_normal(len(t)), 3000) * np.exp(-t * 120) * 0.3
    return reverb(x + strike, 0.6, 0.3)


def ping(f0, d=1.2):
    t = t_(d)
    k = knock(1.15)[: len(t)]
    tone = sum(a * np.sin(osc(np.full(len(t), f0 * m))) * np.exp(-t * dec) for m, a, dec in [(1, 1.0, 4), (2.0, 0.3, 6), (3.01, 0.15, 9)])
    return reverb(np.pad(k, (0, max(0, len(t) - len(k))))[: len(t)] * 0.6 + tone * 0.8, 0.5, 0.35)


# ---------------------------------------------------------------- v2.21.0: softer voices (Alexandre: shrill sounds everywhere)

def chitter(f0, syll):
    """Plieur de cime: a soft chitter of a small glider, low and short (no whistle): voiced chirps around f0."""
    out = []
    for i in range(syll):
        d = 0.05 + rng.random() * 0.04
        t = t_(d)
        f = f0 * (1.08 - 0.16 * t / d) * (1 + 0.04 * rng.standard_normal())
        src = signal.sawtooth(osc(f), 0.5) * 0.6 + 0.4 * rng.standard_normal(len(t))
        v = formant(src, f0 * 1.2, 5) + 0.5 * formant(src, f0 * 2.1, 6)
        out.append(lp(v, 2600) * env(len(t), 0.008, d * 0.6))
        out.append(np.zeros(int((0.04 + rng.random() * 0.05) * SR)))
    return reverb(np.concatenate(out), 0.18, 0.15)


def pebbles(n):
    """Sonde-roche: the little taps of its claws on a pebble, dull and low (no hiss)."""
    out = []
    for i in range(n):
        d = 0.09
        t = t_(d)
        p = 0.85 + rng.random() * 0.3
        modes = sum(a * np.sin(osc(np.full(len(t), f * p))) * np.exp(-t * dec)
                    for f, a, dec in [(520, 0.8, 60), (910, 0.45, 75), (1380, 0.2, 90)])
        hit = lp(rng.standard_normal(len(t)), 1200) * np.exp(-t * 160) * 0.5
        out.append((modes + hit) * (0.6 + rng.random() * 0.4))
        out.append(np.zeros(int((0.08 + rng.random() * 0.12) * SR)))
    return reverb(np.concatenate(out), 0.2, 0.2)


def drone(f0, d):
    """Oriflamme du Val: a low, soft hum of a floating sail (no high harmonics, no air hiss)."""
    t = t_(d)
    x = np.zeros(len(t))
    for k, (m, a) in enumerate([(1, 1.0), (2.0, 0.3), (3.0, 0.08)]):
        det = 1 + 0.004 * np.sin(2 * np.pi * (0.25 + k * 0.13) * t)
        x += a * np.sin(osc(f0 * m * det))
    x *= 0.7 + 0.3 * np.sin(2 * np.pi * 0.9 * t) ** 2
    return reverb(lp(x, 900) * env(len(t), 0.5, 0.9), 0.5, 0.3)


def rustle(d=1.4):
    """Oriflamme's seeds let go: a soft rustle, low-passed."""
    t = t_(d)
    n = lp(rng.standard_normal(len(t)), 900) * env(len(t), 0.06, d * 0.7)
    grains = np.zeros(len(t))
    for i in range(10):
        s = int(rng.random() * (d - 0.2) * SR)
        tt = t_(0.06)
        grains[s:s + len(tt)] += lp(rng.standard_normal(len(tt)), 1500) * np.exp(-tt * 50) * 0.4
    return reverb(n * 0.6 + grains, 0.35, 0.25)


def flutter(d, rate=18.0):
    """Papillon des voutes: the soft beat of four wings, a breath of air (very quiet)."""
    t = t_(d)
    beat = 0.5 + 0.5 * np.sin(2 * np.pi * rate * t + 0.3 * np.sin(2 * np.pi * 1.3 * t))
    n = bp(rng.standard_normal(len(t)), 150, 700) * beat ** 3
    return n * env(len(t), 0.05, 0.25)


def chuff(f0, d):
    """Mousselet des corniches: a soft nasal chuff (a small grazer content)."""
    t = t_(d)
    f = f0 * (1 - 0.15 * t / d)
    src = 0.5 * signal.sawtooth(osc(f), 0.4) + 0.8 * lp(rng.standard_normal(len(t)), 1400)
    v = formant(src, 420, 3) + 0.5 * formant(src, 950, 4)
    return reverb(lp(v, 1800) * env(len(t), 0.02, d * 0.6), 0.25, 0.2)


def squeak(f0, d):
    """Mousselet: a short, low squeak when startled (not shrill)."""
    t = t_(d)
    f = f0 * (1 + 0.3 * np.sin(np.pi * t / d))
    x = np.sin(osc(f)) + 0.3 * np.sin(2 * osc(f))
    return reverb(lp(x, 2200) * env(len(t), 0.01, d * 0.5), 0.2, 0.2)



# ---------------------------------------------------------------- v2.22.0: the Mers de Regolithe (low voices, no shrill highs)

def bleat(f0, d):
    """Sautefaille: a short nasal bleat of a small leaping grazer (wobbling pitch, two formants)."""
    t = t_(d)
    f = f0 * (1 + 0.08 * np.sin(2 * np.pi * 9.0 * t)) * np.interp(t, [0, d * 0.3, d], [0.92, 1.05, 0.85])
    ph = osc(f)
    pulses = signal.sawtooth(ph) * 0.8 + 0.15 * rng.standard_normal(len(t))
    v = formant(pulses, 620, 4) + 0.8 * formant(pulses, 1450, 5)
    return reverb(lp(v, 3000) * env(len(t), 0.03, d * 0.5), 0.2, 0.15)


def howl(f0, d):
    """Loup des iles: a low howl rising to a held note then falling (breathy, no whistle)."""
    t = t_(d)
    f = np.interp(t, [0, d * 0.25, d * 0.7, d], [f0 * 0.7, f0, f0 * 1.03, f0 * 0.6])
    f = f * (1 + 0.01 * np.sin(2 * np.pi * 5.0 * t))
    ph = osc(f)
    tone = np.sin(ph) + 0.35 * np.sin(2 * ph) + 0.1 * np.sin(3 * ph)
    breath = bp(rng.standard_normal(len(t)), 300, 2200) * 0.12
    return reverb(lp(tone + breath, 2500) * env(len(t), 0.25, d * 0.4), 0.45, 0.3)


def snarl(f0, d):
    """Loup des iles / Fendecume: a growl, rough pulses under a low formant."""
    t = t_(d)
    am = 0.6 + 0.4 * np.sin(2 * np.pi * 28 * t + rng.random() * 6)
    ph = osc(f0 * (1 + 0.05 * rng.standard_normal(len(t)).cumsum() / np.sqrt(len(t))))
    x = (signal.sawtooth(ph) + 0.6 * rng.standard_normal(len(t))) * am
    v = formant(x, 380, 3) + 0.6 * formant(x, 900, 4)
    return lp(v, 2200) * env(len(t), 0.04, d * 0.4)


def rumble(f0, d):
    """Kraken: a deep rumble under the water, slow beats."""
    t = t_(d)
    x = np.sin(osc(f0 * (1 + 0.03 * np.sin(2 * np.pi * 0.7 * t)))) + 0.5 * np.sin(osc(f0 * 1.5))
    x = x * (0.7 + 0.3 * np.sin(2 * np.pi * 3.0 * t)) + 0.3 * lp(rng.standard_normal(len(t)), 300)
    return reverb(lp(x, 600) * env(len(t), 0.3, d * 0.5), 0.6, 0.35)


def blub(n, base=220):
    """Meduse-lanterne: a few soft bubbles rising (low glides, no pop)."""
    out = []
    for i in range(n):
        d = 0.07 + rng.random() * 0.05
        t = t_(d)
        f = base * (1 + i * 0.12) * np.interp(t, [0, d], [1.0, 2.2])
        out.append(np.sin(osc(f)) * env(len(t), 0.01, d * 0.7))
        out.append(np.zeros(int((0.05 + rng.random() * 0.08) * SR)))
    return reverb(lp(np.concatenate(out), 1800), 0.3, 0.3)


def moan(f0, d):
    """Pelerin du Croissant: a long low song of a great sea animal."""
    t = t_(d)
    f = np.interp(t, [0, d * 0.4, d * 0.8, d], [f0, f0 * 1.35, f0 * 1.2, f0 * 0.8])
    ph = osc(f)
    x = np.sin(ph) + 0.4 * np.sin(2 * ph) + 0.15 * np.sin(3 * ph)
    return reverb(lp(x, 1200) * env(len(t), 0.4, d * 0.4), 0.8, 0.4)


def blow(d=1.4):
    """Pelerin: the blow of its vent, a low breath burst."""
    t = t_(d)
    x = bp(rng.standard_normal(len(t)), 120, 1600) * np.exp(-t * 2.2) * env(len(t), 0.04, 0.5)
    return reverb(x, 0.4, 0.25)


def glass(f0, d):
    """Rosace des tombants: a soft, low resonant hum while its crown opens (no high chime)."""
    t = t_(d)
    x = np.sin(osc(np.full(len(t), f0))) + 0.5 * np.sin(osc(np.full(len(t), f0 * 1.5))) + 0.2 * np.sin(osc(np.full(len(t), f0 * 2.01)))
    x = x * (0.75 + 0.25 * np.sin(2 * np.pi * 1.3 * t))
    return reverb(lp(x, 1400) * env(len(t), 0.5, d * 0.5), 0.6, 0.35)


def rattle(d):
    """Fendecume: the rattle of its opening gills, rough and dry, low."""
    t = t_(d)
    am = (np.sin(2 * np.pi * 34 * t) > 0.2).astype(float)
    x = bp(rng.standard_normal(len(t)), 250, 2400) * am
    return lp(x, 2600) * env(len(t), 0.02, d * 0.3)


def chirp(f0, d):
    """Picore-lune: a soft low chirp (two quick syllables, not shrill)."""
    out = []
    for k in range(2):
        tt = t_(d)
        f = f0 * np.interp(tt, [0, d], [1.0, 1.25 - 0.1 * k])
        out.append(np.sin(osc(f)) * env(len(tt), 0.006, d * 0.6) + 0.2 * np.sin(2 * osc(f)) * env(len(tt), 0.006, d * 0.6))
        out.append(np.zeros(int(0.05 * SR)))
    return reverb(lp(np.concatenate(out), 3000), 0.2, 0.2)


def horn(f0, d):
    """v2.26.0 - a war horn of the Legion: a brass note scooping up into pitch, brightening as it swells, a slow vibrato."""
    t = t_(d)
    f = f0 * (1 - 0.07 * np.exp(-t * 9)) * (1 + 0.005 * np.sin(2 * np.pi * 5.2 * t) * np.clip(t * 2, 0, 1))
    ph = osc(f)
    e = env(len(t), 0.10, 0.40)
    bright = np.clip(e * 1.3, 0, 1)
    x = sum((1.0 / k ** (1.7 - 0.9 * bright)) * np.sin(k * ph) for k in range(1, 16))
    x = lp(x, 2800) * e
    x = x + bp(rng.standard_normal(len(t)), 250, 1600) * 0.04 * e
    return x


def legion_alarm():
    """The Vigie's alarm: two blasts of the war horn, a fourth apart, over the open crests."""
    a = horn(98, 1.35)
    b = horn(131, 1.25)
    gap = np.zeros(int(0.12 * SR))
    return reverb(np.concatenate([a, gap, b]), 0.9, 0.32)


def alarm_bell():
    """The lantern's bell rung hard, three strokes."""
    one = bell(640, 1.3)
    out = np.zeros(int(SR * 2.2))
    for k, start in enumerate((0.0, 0.32, 0.64)):
        i = int(start * SR)
        n = min(len(one), len(out) - i)
        out[i:i + n] += one[:n] * (1.0 - 0.1 * k)
    return out


if __name__ == "__main__":
    import sys
    if "--v226" in sys.argv:
        # v2.26.0: the Vigie's alarm (Alexandre: the lantern works, no alarm is heard)
        save(legion_alarm(), "creature/vigie/horn")
        save(alarm_bell(), "creature/vigie/bell")
        sys.exit(0)
    if "--v222" in sys.argv:
        # v2.22.0: the Mers de Regolithe
        for i, (f, d) in enumerate([(300, 0.32), (340, 0.26), (280, 0.38)]):
            save(bleat(f, d), f"creature/sautefaille/bleat{i + 1}")
        save(howl(330, 2.4), "creature/loup/howl1")
        save(howl(300, 2.0), "creature/loup/howl2")
        for i, (f, d) in enumerate([(90, 0.6), (80, 0.8)]):
            save(snarl(f, d), f"creature/loup/growl{i + 1}")
        for i, (f, d) in enumerate([(70, 0.7), (60, 0.9)]):
            save(snarl(f, d), f"creature/fendecume/growl{i + 1}")
        save(rattle(1.1), "creature/fendecume/rattle")
        save(rumble(42, 2.6), "creature/kraken/rumble1")
        save(rumble(36, 3.0), "creature/kraken/rumble2")
        save(blub(4), "creature/meduse/bubble1")
        save(blub(6, 200), "creature/meduse/bubble2")
        save(moan(95, 3.2), "creature/pelerin/song1")
        save(moan(82, 3.8), "creature/pelerin/song2")
        save(blow(), "creature/pelerin/blow")
        save(glass(196, 2.4), "creature/rosace/hum1")
        save(glass(174, 2.8), "creature/rosace/hum2")
        save(chirp(900, 0.07), "creature/picore/chirp1")
        save(chirp(820, 0.09), "creature/picore/chirp2")
        save(pebbles(4), "creature/retourne/clicks1")
        save(pebbles(6), "creature/retourne/clicks2")
        sys.exit(0)
    if "--v221" in sys.argv:
        # only the voices redone in v2.21.0 (the others are kept as they are)
        for i, (f, n) in enumerate([(1500, 3), (1350, 4), (1650, 2)]):
            save(chitter(f, n), f"creature/plieur/trill{i + 1}")
        save(pebbles(3), "creature/sonde/clicks1")
        save(pebbles(5), "creature/sonde/clicks2")
        save(drone(196, 2.2), "creature/oriflamme/hum1")
        save(drone(175, 1.9), "creature/oriflamme/hum2")
        save(rustle(), "creature/oriflamme/dispersion")
        save(flutter(0.9), "creature/papillon/flutter1")
        save(flutter(1.2, 15.0), "creature/papillon/flutter2")
        for i, (f, d) in enumerate([(150, 0.22), (135, 0.28), (165, 0.18)]):
            save(chuff(f, d), f"creature/mousselet/chuff{i + 1}")
        save(squeak(780, 0.16), "creature/mousselet/squeak1")
        save(squeak(700, 0.2), "creature/mousselet/squeak2")
        sys.exit(0)
    save(bell(1318), "item/clochette_jade")
    save(ping(988), "block/balise_echo")
    save(bugle(980, 0.55, 0.9, 0.35), "creature/valcorne/call1")
    save(bugle(900, 0.45, 1.1, 0.4), "creature/valcorne/call2")
    save(bugle(1500, 0.25, 0.45, 0.2, young=True), "creature/valcorne/young_call1")
    save(bugle(1650, 0.2, 0.35, 0.2, young=True), "creature/valcorne/young_call2")
    for i, (f, d) in enumerate([(98, 0.32), (112, 0.26), (90, 0.4)]):
        save(grunt(f, d), f"creature/valcorne/grunt{i + 1}")
    for i, (f, d) in enumerate([(165, 0.2), (180, 0.16)]):
        save(grunt(f, d), f"creature/valcorne/young_grunt{i + 1}")
    for i, (b, n) in enumerate([(3600, 5), (4200, 4), (3300, 6)]):
        save(trill(b, n, 0.045), f"creature/plieur/trill{i + 1}")
    save(hum(392, 2.2), "creature/oriflamme/hum1")
    save(hum(440, 1.9), "creature/oriflamme/hum2")
    save(puff(), "creature/oriflamme/dispersion")
    for i, p in enumerate([1.0, 0.92, 1.08]):
        save(knock(p), f"creature/sonde/knock{i + 1}")
    save(clicks(5), "creature/sonde/clicks1")
    save(clicks(8), "creature/sonde/clicks2")
    save(croak(230, 0.36), "creature/echassier/croak1")
    save(croak(205, 0.42), "creature/echassier/croak2")
    a = croak(290, 0.18, 1.4)
    save(np.concatenate([a, np.zeros(int(0.08 * SR)), croak(300, 0.2, 1.4)]), "creature/echassier/alarm")
    # v2.21.0: the Vale's chimes and breeze are gone (Alexandre: only the animals)
