"""
Generates the mod's original sounds (no samples, pure synthesis) as mono OGG Vorbis.

    python tools/make_sounds.py

Needs numpy, scipy and ffmpeg (with libvorbis). Output: src/main/resources/assets/behemothmoon/sounds/
"""
import os
import subprocess
import sys
import tempfile

import numpy as np
from scipy import signal
from scipy.io import wavfile

SR = 44100
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "src", "main", "resources", "assets", "behemothmoon", "sounds")
rng = np.random.default_rng(1337)


def t_axis(seconds):
    return np.arange(int(seconds * SR)) / SR


def bandpass(x, lo, hi, order=2):
    sos = signal.butter(order, [lo, hi], btype="band", fs=SR, output="sos")
    return signal.sosfilt(sos, x)


def lowpass(x, cutoff, order=4):
    sos = signal.butter(order, cutoff, btype="low", fs=SR, output="sos")
    return signal.sosfilt(sos, x)


def highpass(x, cutoff, order=2):
    sos = signal.butter(order, cutoff, btype="high", fs=SR, output="sos")
    return signal.sosfilt(sos, x)


def reverb(x, seconds=2.5, damp=4000.0, wet=0.3):
    t = t_axis(seconds)
    ir = rng.standard_normal(len(t)) * np.exp(-t * 6.9 / seconds)  # -60 dB at the end
    ir = lowpass(ir, damp, order=2)
    ir /= np.sqrt(np.sum(ir ** 2))
    tail = signal.fftconvolve(x, ir)
    dry = np.concatenate([x, np.zeros(len(tail) - len(x))])
    return dry * (1 - wet) + tail * wet


def normalize(x, peak_db):
    peak = np.max(np.abs(x))
    return x / peak * (10 ** (peak_db / 20)) if peak > 0 else x


def fade(x, fade_in=0.005, fade_out=0.3):
    x = x.copy()
    n_in, n_out = int(fade_in * SR), int(fade_out * SR)
    if n_in:
        x[:n_in] *= np.linspace(0, 1, n_in)
    if n_out:
        x[-n_out:] *= np.linspace(1, 0, n_out) ** 2
    return x


def save_ogg(name, x):
    os.makedirs(OUT, exist_ok=True)
    with tempfile.TemporaryDirectory() as tmp:
        wav = os.path.join(tmp, name + ".wav")
        wavfile.write(wav, SR, (np.clip(x, -1, 1) * 32767).astype(np.int16))
        out = os.path.join(OUT, name + ".ogg")
        subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-i", wav, "-ac", "1", "-c:a", "libvorbis", "-q:a", "6", out], check=True)
    print(f"{name}.ogg  {len(x) / SR:5.2f}s  peak {20 * np.log10(np.max(np.abs(x))):6.2f} dBFS")


# --------------------------------------------------------------------------- boss roar
def behemoth_rise():
    total = 5.0
    t = t_axis(total)
    out = np.zeros_like(t)

    # 1. Sub-bass impact: pitch drops 95 -> 28 Hz.
    f = 28 + 67 * np.exp(-t / 0.35)
    boom = np.sin(2 * np.pi * np.cumsum(f) / SR) * np.exp(-t / 1.1)
    out += 0.9 * boom

    # 2. Impact crack: short low-passed noise burst.
    crack = lowpass(rng.standard_normal(len(t)), 1500) * np.exp(-t / 0.08)
    out += 0.6 * crack

    # 3. The roar: a growling, pitch-sagging harmonic voice through mouth-like formants.
    start, length = 0.12, 3.6
    rt = t_axis(length)
    f0 = 64 - 16 * (rt / length) ** 1.5
    f0 *= 1 + 0.03 * np.sin(2 * np.pi * 5.3 * rt) + 0.012 * lowpass(rng.standard_normal(len(rt)), 8, order=2) * 20
    phase = 2 * np.pi * np.cumsum(f0) / SR
    voice = sum(np.sin(k * phase) / k ** 0.9 for k in range(1, 48))
    voice *= 1 + 0.55 * np.sin(2 * np.pi * 27 * rt)               # throat rattle
    breath = bandpass(rng.standard_normal(len(rt)), 250, 3200) * 0.6
    src = voice / np.max(np.abs(voice)) + breath
    formants = (1.0 * bandpass(src, 380, 700) + 0.8 * bandpass(src, 900, 1400) + 0.35 * bandpass(src, 2200, 2900)
                + 0.9 * lowpass(src, 300))
    roar = np.tanh(2.8 * formants / np.max(np.abs(formants)))   # beastly saturation
    env = np.minimum(1, rt / 0.3) * np.where(rt > length - 1.4, ((length - rt) / 1.4).clip(0, 1) ** 1.5, 1)
    roar *= env
    i0 = int(start * SR)
    out[i0:i0 + len(roar)] += 0.75 * roar

    # 4. Ominous low bell under it (inharmonic partials).
    bell = sum(a * np.sin(2 * np.pi * 73.4 * r * t) * np.exp(-t / d)
               for r, a, d in [(1.0, 1.0, 2.8), (2.76, 0.5, 1.6), (5.40, 0.25, 0.9), (8.93, 0.12, 0.5)])
    out += 0.28 * bell

    out = highpass(out, 22)
    out = reverb(out, seconds=2.8, damp=3000, wet=0.32)
    out = fade(out, 0.002, 0.8)
    return normalize(out, -1.0)


# --------------------------------------------------------------------------- night drone (seamless loop)
def behemoth_ambience():
    loop = 30.0
    xfade = 3.0
    t = t_axis(loop + xfade)

    def k(freq):  # snap to a whole number of cycles per loop so sines loop perfectly
        return round(freq * loop) / loop

    drone = (1.0 * np.sin(2 * np.pi * k(36.7) * t)
             + 0.7 * np.sin(2 * np.pi * k(55.0) * t)
             + 0.45 * np.sin(2 * np.pi * k(73.4) * t)
             + 0.25 * np.sin(2 * np.pi * k(110.0) * t)
             + 0.25 * np.sin(2 * np.pi * k(110.4) * t))           # slow beating
    drone *= 0.75 + 0.25 * np.sin(2 * np.pi * t / 10.0)

    # Eerie dissonant "choir" (minor second), breathing in and out.
    choir = (np.sin(2 * np.pi * k(293.7) * t) + 0.8 * np.sin(2 * np.pi * k(311.1) * t)
             + 0.3 * np.sin(2 * np.pi * k(440.0) * t))
    choir *= (0.5 - 0.5 * np.cos(2 * np.pi * t / 15.0)) ** 2 * (1 + 0.15 * np.sin(2 * np.pi * 4.8 * t))

    # Cold wind.
    wind = bandpass(rng.standard_normal(len(t)), 180, 900)
    wind *= 0.6 + 0.4 * np.sin(2 * np.pi * t / 7.5 + 1.0)

    # Distant heartbeat every 2 s (15 beats per loop).
    beat = np.zeros_like(t)
    for start in np.arange(0, loop + xfade, 2.0):
        for offset, amp in [(0.0, 1.0), (0.28, 0.7)]:
            i = int((start + offset) * SR)
            n = min(int(0.25 * SR), len(t) - i)
            if n > 0:
                bt = np.arange(n) / SR
                beat[i:i + n] += amp * np.sin(2 * np.pi * 48 * bt) * np.exp(-bt / 0.06)

    mix = 0.55 * drone / 3 + 0.10 * choir + 0.35 * wind / np.max(np.abs(wind)) + 0.30 * beat
    mix = lowpass(mix, 2500)

    # Seamless loop: cross-fade the extra tail into the head.
    n, f = int(loop * SR), int(xfade * SR)
    out = mix[:n].copy()
    w = np.linspace(0, 1, f)
    out[:f] = mix[:f] * np.sqrt(w) + mix[n:n + f] * np.sqrt(1 - w)
    return normalize(out, -7.0)


# --------------------------------------------------------------------------- happy jingle
def bell_note(freq, seconds, amp=1.0):
    t = t_axis(seconds)
    partials = [(1.0, 1.0, 1.4), (2.0, 0.45, 0.8), (3.0, 0.25, 0.5), (4.2, 0.15, 0.3), (5.4, 0.08, 0.2)]
    note = sum(a * np.sin(2 * np.pi * freq * r * t) * np.exp(-t / d) for r, a, d in partials)
    attack = np.minimum(1, t / 0.004)
    return amp * note * attack


def happy_day():
    total = 3.6
    out = np.zeros(int(total * SR))

    def place(x, at):
        i = int(at * SR)
        n = min(len(x), len(out) - i)
        out[i:i + n] += x[:n]

    c5, e5, g5, c6, e6, g6 = 523.25, 659.25, 783.99, 1046.5, 1318.5, 1568.0
    for i, f in enumerate([c5, e5, g5, c6]):                    # rising arpeggio
        place(bell_note(f, 2.5, 0.8), 0.12 * i)
    for f in [c5, e5, g5, c6, e6]:                              # warm final chord
        place(bell_note(f, 2.6, 0.45), 0.62)
    place(bell_note(g6, 1.5, 0.35), 0.74)
    for _ in range(14):                                         # sparkles
        place(bell_note(rng.uniform(2000, 4200), 0.6, rng.uniform(0.05, 0.14)), rng.uniform(0.6, 2.2))

    out = reverb(out, seconds=1.8, damp=7000, wet=0.25)
    out = fade(out, 0.001, 0.6)
    return normalize(out, -2.0)


# --------------------------------------------------------------------------- achievement fanfares
def brass_note(freq, seconds, amp=1.0, swell=0.12, harmonics=14):
    """Brass-like tone: the higher harmonics open up after the attack (filter sweep), with a slight vibrato."""
    t = t_axis(seconds)
    bright = np.minimum(1, t / swell) * (0.65 + 0.35 * np.exp(-t / 0.5))
    vib = 1 + 0.004 * np.sin(2 * np.pi * 5.2 * t) * np.minimum(1, t / 0.4)
    phase = 2 * np.pi * freq * np.cumsum(vib) / SR
    note = np.zeros_like(t)
    for k in range(1, harmonics + 1):
        if freq * k > 12000:
            break
        note += (1.0 / k) * np.exp(-(k - 1) * (1.15 - bright)) * np.sin(k * phase)
    env = np.minimum(1, t / (swell * 0.6)) * np.exp(-t / (seconds * 0.9))
    return amp * note * env


def boom(seconds=2.0, amp=1.0):
    t = t_axis(seconds)
    sub = np.sin(2 * np.pi * (38 + 40 * np.exp(-t / 0.08)) * t) * np.exp(-t / 0.7)
    hit = lowpass(rng.standard_normal(len(t)), 900) * np.exp(-t / 0.12) * 0.6
    return amp * (sub + hit)


def epic_unlock():
    """Played for EPIC / LEGENDARY advancements: a dark boom, then a rising brass fanfare that blooms into a major chord."""
    total = 4.2
    out = np.zeros(int(total * SR))

    def place(x, at):
        i = int(at * SR)
        n = min(len(x), len(out) - i)
        out[i:i + n] += x[:n]

    place(boom(2.4, 0.9), 0.0)
    d3, a3, d4, f4, fs4, a4, d5, a5 = 146.83, 220.0, 293.66, 349.23, 369.99, 440.0, 587.33, 880.0
    for f in (d3, a3, d4):                       # low call
        place(brass_note(f, 0.55, 0.30), 0.02)
    for f in (f4, a4, d5):                       # rising minor step
        place(brass_note(f, 0.5, 0.26), 0.42)
    for f in (d3, a3, d4, fs4, a4, d5):          # the epic resolve: D major
        place(brass_note(f, 3.4, 0.24, swell=0.18), 0.86)
    place(brass_note(a5, 2.8, 0.10, swell=0.3), 0.95)
    for _ in range(26):                          # star sparkles
        place(bell_note(rng.uniform(2400, 5200), 0.7, rng.uniform(0.03, 0.09)), rng.uniform(0.9, 3.0))
    out = reverb(out, seconds=2.6, damp=6000, wet=0.32)
    out = fade(out, 0.001, 0.9)
    return normalize(out, -1.5)


def rare_unlock():
    """Played for RARE advancements: a short bright two-note chime."""
    total = 1.9
    out = np.zeros(int(total * SR))

    def place(x, at):
        i = int(at * SR)
        n = min(len(x), len(out) - i)
        out[i:i + n] += x[:n]

    place(bell_note(880.0, 1.6, 0.7), 0.0)
    place(bell_note(1318.5, 1.6, 0.6), 0.11)
    place(bell_note(1760.0, 1.3, 0.25), 0.11)
    for _ in range(8):
        place(bell_note(rng.uniform(2600, 4800), 0.5, rng.uniform(0.03, 0.08)), rng.uniform(0.1, 0.8))
    out = reverb(out, seconds=1.4, damp=7000, wet=0.25)
    out = fade(out, 0.001, 0.5)
    return normalize(out, -3.0)


# --------------------------------------------------------------------------- falling stars (v1.4.1)
def star_launch():
    """A star leaving the beam: a rushing whoosh of air that sweeps down, with a faint crystalline glint."""
    total = 1.6
    t = t_axis(total)
    noise = rng.standard_normal(len(t))
    out = np.zeros(len(t))
    # sweep the band of the noise from high to low (air rushing past), in short overlapping blocks
    block = 1024
    for i in range(0, len(t), block // 2):
        seg = noise[i:i + block]
        if len(seg) < 64:
            break
        f = 3200 * np.exp(-t[i] / 0.45) + 350
        filt = bandpass(seg, f * 0.55, min(f * 1.6, 18000))
        win = np.hanning(len(seg))
        out[i:i + len(seg)] += filt * win
    env = np.minimum(1, t / 0.08) * np.exp(-t / 0.42)
    out *= env
    rumble = lowpass(rng.standard_normal(len(t)), 160) * np.exp(-t / 0.5) * 0.8
    glint = sum(bell_note(f, total, a) for f, a in ((2637.0, 0.05), (3520.0, 0.035)))
    out = out * 1.0 + rumble + glint
    out = reverb(out, seconds=1.2, damp=5000, wet=0.2)
    out = fade(out, 0.002, 0.4)
    return normalize(out, -4.0)


def star_impact():
    """A star hitting the ground: a deep thump, a crack of stone, then crackling debris."""
    total = 2.2
    t = t_axis(total)
    thump = np.sin(2 * np.pi * (42 + 70 * np.exp(-t / 0.05)) * t) * np.exp(-t / 0.28)
    crack = highpass(rng.standard_normal(len(t)), 900) * np.exp(-t / 0.035) * 0.9
    body = lowpass(rng.standard_normal(len(t)), 700) * np.exp(-t / 0.22) * 0.9
    debris = np.zeros(len(t))
    for _ in range(40):
        at = rng.uniform(0.05, 1.3)
        i = int(at * SR)
        n = int(rng.uniform(0.004, 0.012) * SR)
        if i + n < len(t):
            debris[i:i + n] += highpass(rng.standard_normal(n), 1500) * np.hanning(n) * rng.uniform(0.1, 0.35) * np.exp(-at / 0.6)
    out = thump * 1.2 + crack + body + debris
    out = reverb(out, seconds=1.6, damp=3500, wet=0.25)
    out = fade(out, 0.001, 0.5)
    return normalize(out, -2.0)


# --------------------------------------------------------------------------- the Presences (v2.4)
PRESENCE_LOOP = 16.0


def circular_reverb(x, seconds=4.0, damp=5000.0, wet=0.45):
    """Reverb whose tail wraps around: the result still loops seamlessly."""
    t = t_axis(seconds)
    ir = rng.standard_normal(len(t)) * np.exp(-t * 6.9 / seconds)
    ir = lowpass(ir, damp, order=2)
    ir /= np.sqrt(np.sum(ir ** 2))
    tail = signal.fftconvolve(x, ir)
    n = len(x)
    wrapped = tail[:n].copy()
    rest = tail[n:]
    while len(rest):
        m = min(n, len(rest))
        wrapped[:m] += rest[:m]
        rest = rest[m:]
    return x * (1 - wet) + wrapped * wet


def snap(freq, loop=PRESENCE_LOOP):
    """A whole number of cycles per loop: sines loop perfectly."""
    return max(1, round(freq * loop)) / loop


def formant(f, peaks=((730, 90, 1.0), (1090, 110, 0.55), (2440, 170, 0.35))):
    """Spectral envelope of a sung 'aah'."""
    return 0.12 + sum(a * np.exp(-((f - c) / w) ** 2) for c, w, a in peaks)


def choir_voice(freq, t, loop=None, vib_rate=4.6, vib_depth=0.0025, phase0=0.0, max_f=3600.0):
    rate = snap(vib_rate, loop) if loop else vib_rate
    phase = 2 * np.pi * freq * t + (vib_depth * freq / rate) * np.sin(2 * np.pi * rate * t + phase0)
    out = np.zeros_like(t)
    k = 1
    while freq * k < max_f:
        out += formant(freq * k) / k ** 0.95 * np.sin(k * phase)
        k += 1
    return out


def presence_dawn():
    """The Watcher of the Dawn: a vast, serene choir chord with high shimmer, looping."""
    loop = PRESENCE_LOOP
    t = t_axis(loop)
    chord = [146.83, 220.0, 293.66, 369.99, 440.0, 659.25]
    pad = np.zeros_like(t)
    for i, f in enumerate(chord):
        for v, detune in enumerate((-0.003, 0.0, 0.0031)):
            fq = snap(f * (1 + detune))
            swell = 0.6 + 0.4 * np.sin(2 * np.pi * t / (loop / (1 + (i + v) % 3)) + i * 1.7 + v)
            pad += swell * choir_voice(fq, t, loop, vib_rate=4.2 + 0.4 * v, phase0=i + v) / (1 + 0.25 * i)
    sub = np.sin(2 * np.pi * snap(73.42) * t) * (0.8 + 0.2 * np.sin(2 * np.pi * t / loop))
    shimmer = np.zeros_like(t)
    for j, f in enumerate((1760.0, 2217.5, 2637.0, 3520.0, 2960.0)):
        env = np.clip(np.sin(2 * np.pi * t / (loop / (2 + j % 3)) + j * 2.1), 0, 1) ** 3
        shimmer += env * np.sin(2 * np.pi * snap(f) * t)
    noise = rng.standard_normal(len(t))
    air = bandpass(np.concatenate([noise, noise]), 2500, 6000)[len(t):]
    air *= 0.012 / np.std(air)
    mix = pad / np.max(np.abs(pad)) * 0.8 + 0.22 * sub + 0.035 * shimmer + air
    mix = circular_reverb(mix, seconds=4.5, damp=5000, wet=0.5)
    mix = lowpass(np.concatenate([mix, mix]), 4500)[len(mix):]   # filter without a seam
    return normalize(mix, -9.0)


def presence_dusk():
    """The Watcher of the Dusk: a deep dissonant drone, the slow breath of a giant, a distant heartbeat, looping."""
    loop = PRESENCE_LOOP
    t = t_axis(loop)
    drone = (np.sin(2 * np.pi * snap(55.0) * t) + 0.75 * np.sin(2 * np.pi * snap(58.27) * t)
             + 0.5 * np.sin(2 * np.pi * snap(82.41) * t) + 0.3 * np.sin(2 * np.pi * snap(110.0) * t))
    # a growl: rich low tone whose brightness slowly opens and closes
    cut = 160 + 140 * (0.5 - 0.5 * np.cos(2 * np.pi * t / (loop / 2)))
    growl = np.zeros_like(t)
    f0 = snap(41.2)
    for k in range(1, 18):
        growl += (1.0 / k) / (1 + np.exp((f0 * k - cut) / 25.0)) * np.sin(2 * np.pi * f0 * k * t + k)
    # breathing: inhale 2.5 s, hold, exhale 3.5 s (two breaths per loop)
    breath_env = np.zeros_like(t)
    for start in (0.0, loop / 2):
        for a, b, rise in ((0.0, 2.5, True), (3.0, 6.5, False)):
            m = (t >= start + a) & (t < start + b)
            x = (t[m] - start - a) / (b - a)
            breath_env[m] = np.sin(np.pi * x) ** 2 * (0.7 if rise else 1.0)
    noise = rng.standard_normal(len(t))
    breath = bandpass(np.concatenate([noise, noise]), 120, 650)[len(t):] * breath_env
    # whispered dissonance high above
    whisper = (np.sin(2 * np.pi * snap(622.25) * t) + np.sin(2 * np.pi * snap(659.25) * t))
    whisper *= (0.5 - 0.5 * np.cos(2 * np.pi * t / loop)) ** 3 * (1 + 0.3 * np.sin(2 * np.pi * snap(5.5) * t))
    # heartbeat every 4 s
    beat = np.zeros_like(t)
    for st in np.arange(0, loop, 4.0):
        for off, amp in ((0.0, 1.0), (0.32, 0.65)):
            i = int((st + off) * SR)
            n = min(int(0.3 * SR), len(t) - i)
            bt = np.arange(n) / SR
            beat[i:i + n] += amp * np.sin(2 * np.pi * 44 * bt) * np.exp(-bt / 0.07)
    mix = (0.5 * drone / 2.5 + 0.35 * growl / np.max(np.abs(growl)) + 0.45 * breath / np.max(np.abs(breath))
           + 0.04 * whisper + 0.4 * beat)
    mix = circular_reverb(mix, seconds=3.5, damp=2500, wet=0.4)
    mix = lowpass(np.concatenate([mix, mix]), 3000)[len(mix):]
    return normalize(mix, -9.0)


def presence_dawn_gaze():
    """Meeting the Dawn's eyes: a shimmering swell blooming into a bright choir and bell chord."""
    total = 7.0
    t = t_axis(total)
    out = np.zeros_like(t)
    swell_t = 1.2
    sw = bandpass(rng.standard_normal(len(t)), 1200, 5000) * np.clip(t / swell_t, 0, 1) ** 3 * (t < swell_t + 0.05)
    out += 0.18 * sw / np.max(np.abs(sw))
    env = np.clip((t - swell_t * 0.6) / 0.8, 0, 1) * np.exp(-np.clip(t - swell_t, 0, None) / 2.6)
    for f in (293.66, 369.99, 440.0, 587.33):
        out += 0.18 * env * choir_voice(f, t, None, vib_rate=4.8)
    i = int(swell_t * SR)
    for f, a in ((587.33, 0.5), (739.99, 0.4), (880.0, 0.35), (1174.66, 0.3)):
        b = bell_note(f, total - swell_t, a)
        out[i:i + len(b)] += b
    for _ in range(10):
        st = rng.uniform(swell_t, 4.0)
        b = bell_note(rng.uniform(1800, 4000), 0.8, rng.uniform(0.04, 0.1))
        j = int(st * SR)
        n = min(len(b), len(out) - j)
        out[j:j + n] += b[:n]
    out = lowpass(out, 6000)
    out = reverb(out, seconds=3.5, damp=6000, wet=0.45)[:len(t)]
    return normalize(fade(out, 0.01, 1.5), -3.0)


def presence_dusk_gaze():
    """Meeting the Dusk's eyes: a rising rush, a deep blow, a dissonant low brass cluster and two heavy heartbeats."""
    total = 7.0
    t = t_axis(total)
    out = np.zeros_like(t)
    hit = 1.4
    rush = bandpass(rng.standard_normal(len(t)), 80, 1200) * np.clip(t / hit, 0, 1) ** 4 * (t < hit + 0.03)
    out += 0.45 * rush / np.max(np.abs(rush))
    i = int(hit * SR)
    b = boom(3.0, 1.0)
    out[i:i + len(b)] += b[:len(out) - i]
    for f, a in ((110.0, 0.55), (116.54, 0.45), (164.81, 0.35), (55.0, 0.5)):
        n = brass_note(f, total - hit, a, swell=0.25, harmonics=10)
        out[i:i + len(n)] += n[:len(out) - i]
    for st in (hit + 1.2, hit + 2.6):
        for off, amp in ((0.0, 1.0), (0.3, 0.7)):
            j = int((st + off) * SR)
            n = min(int(0.35 * SR), len(out) - j)
            bt = np.arange(n) / SR
            out[j:j + n] += 0.9 * amp * np.sin(2 * np.pi * 42 * bt) * np.exp(-bt / 0.08)
    whisper = bandpass(rng.standard_normal(len(t)), 1800, 4200)
    whisper *= np.clip((t - hit) / 0.5, 0, 1) * np.exp(-np.clip(t - hit, 0, None) / 1.8)
    whisper *= 0.5 + 0.5 * np.sin(2 * np.pi * 7.0 * t) ** 2
    out += 0.08 * whisper / np.max(np.abs(whisper))
    out = lowpass(out, 5000)
    out = reverb(out, seconds=3.0, damp=3000, wet=0.4)[:len(t)]
    return normalize(fade(out, 0.01, 1.5), -3.0)


if __name__ == "__main__":
    if subprocess.run(["ffmpeg", "-version"], capture_output=True).returncode != 0:
        sys.exit("ffmpeg is required")
    save_ogg("behemoth_rise", behemoth_rise())
    save_ogg("behemoth_ambience", behemoth_ambience())
    save_ogg("happy_day", happy_day())
    save_ogg("epic_unlock", epic_unlock())
    save_ogg("rare_unlock", rare_unlock())
    save_ogg("star_launch", star_launch())
    save_ogg("star_impact", star_impact())
    save_ogg("presence_dawn", presence_dawn())
    save_ogg("presence_dusk", presence_dusk())
    save_ogg("presence_dawn_gaze", presence_dawn_gaze())
    save_ogg("presence_dusk_gaze", presence_dusk_gaze())
