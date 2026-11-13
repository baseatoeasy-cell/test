"""
Original Renforceur sounds (pure synthesis, no samples), mono OGG Vorbis.

    python tools/make_sounds.py      (needs numpy, scipy and ffmpeg with libvorbis)
"""
import os
import subprocess
import tempfile

import numpy as np
from scipy import signal
from scipy.io import wavfile

SR = 44100
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "src", "main", "resources", "assets", "renforceur", "sounds")
rng = np.random.default_rng(2611)


def t_axis(seconds):
    return np.arange(int(seconds * SR)) / SR


def lowpass(x, cutoff, order=4):
    return signal.sosfilt(signal.butter(order, cutoff, btype="low", fs=SR, output="sos"), x)


def highpass(x, cutoff, order=2):
    return signal.sosfilt(signal.butter(order, cutoff, btype="high", fs=SR, output="sos"), x)


def bandpass(x, lo, hi, order=2):
    return signal.sosfilt(signal.butter(order, [lo, hi], btype="band", fs=SR, output="sos"), x)


def env_at(t, start, attack, decay):
    """0 before start, linear attack, exponential decay."""
    e = np.zeros_like(t)
    m = t >= start
    tt = t[m] - start
    e[m] = np.minimum(tt / max(attack, 1e-4), 1.0) * np.exp(-np.maximum(tt - attack, 0) / decay)
    return e


def reverb(x, seconds=1.6, mix=0.35):
    n = int(seconds * SR)
    ir = rng.standard_normal(n) * np.exp(-np.arange(n) / SR / (seconds / 6)) * np.linspace(1, 0, n) ** 2
    ir = lowpass(ir, 6000)
    wet = signal.fftconvolve(x, ir)[: len(x)]
    wet /= np.max(np.abs(wet)) + 1e-9
    return (1 - mix) * x + mix * wet * np.max(np.abs(x))


def fade(x, fin=0.0, fout=0.0):
    n_in, n_out = int(fin * SR), int(fout * SR)
    if n_in:
        x[:n_in] *= np.linspace(0, 1, n_in)
    if n_out:
        x[-n_out:] *= np.linspace(1, 0, n_out) ** 2
    return x


def normalize(x, peak_db=-1.0):
    return x / (np.max(np.abs(x)) + 1e-9) * 10 ** (peak_db / 20)


def save_ogg(name, x):
    os.makedirs(OUT, exist_ok=True)
    with tempfile.TemporaryDirectory() as tmp:
        wav = os.path.join(tmp, name + ".wav")
        wavfile.write(wav, SR, (np.clip(x, -1, 1) * 32767).astype(np.int16))
        subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-i", wav, "-ac", "1", "-c:a", "libvorbis",
                        "-q:a", "6", os.path.join(OUT, name + ".ogg")], check=True)
    print(f"{name}.ogg  {len(x) / SR:5.2f}s")


def reinforce():
    """Rising arcane charge -> massive metallic strike -> shimmering crystal chord."""
    total = 4.2
    t = t_axis(total)
    hit = 0.85
    out = np.zeros_like(t)

    # 1. Charge: rising filtered noise + rising tone (0 -> hit)
    rise = np.clip(t / hit, 0, 1)
    charge = bandpass(rng.standard_normal(len(t)), 300, 5000) * rise ** 3 * (t < hit)
    f = 180 + 900 * rise ** 2
    tone = np.sin(2 * np.pi * np.cumsum(f) / SR) * rise ** 2 * (t < hit)
    out += 0.35 * charge + 0.25 * tone

    # 2. Strike: sub boom + inharmonic metal partials (anvil-like) + crack
    f_boom = 30 + 90 * np.exp(-np.maximum(t - hit, 0) / 0.25)
    boom = np.sin(2 * np.pi * np.cumsum(f_boom) / SR) * env_at(t, hit, 0.004, 0.9)
    out += 1.0 * boom
    for ratio, amp, dec in [(1.0, 0.5, 1.4), (2.76, 0.35, 1.0), (5.40, 0.25, 0.7), (8.93, 0.18, 0.45), (13.3, 0.1, 0.3)]:
        out += amp * np.sin(2 * np.pi * 410 * ratio * (t - hit)) * env_at(t, hit, 0.002, dec)
    out += 0.6 * highpass(rng.standard_normal(len(t)), 2000) * env_at(t, hit, 0.001, 0.05)

    # 3. Crystal chord (E major add9, detuned shimmer)
    for k, freq in enumerate([659.3, 830.6, 987.8, 1318.5, 1480.0]):
        start = hit + 0.05 + 0.06 * k
        trem = 1 + 0.25 * np.sin(2 * np.pi * 6.5 * t)
        for det in (-3.0, 3.0):
            out += 0.11 * np.sin(2 * np.pi * (freq + det) * (t - start)) * env_at(t, start, 0.01, 1.5) * trem

    # 4. Sparkle tail: random high pings
    for _ in range(26):
        s = hit + 0.2 + rng.random() * 2.2
        fr = rng.uniform(2500, 6500)
        out += 0.06 * np.sin(2 * np.pi * fr * (t - s)) * env_at(t, s, 0.001, 0.12)

    out = reverb(out, 2.2, 0.4)
    return fade(normalize(out, -0.5), 0.02, 0.6)


def ambient():
    """Soft magical hum with slow beating, for the block's aura."""
    total = 4.0
    t = t_axis(total)
    out = np.zeros_like(t)
    for freq, amp in [(110, 0.5), (110.7, 0.5), (220.4, 0.25), (330, 0.12), (659.3, 0.05)]:
        out += amp * np.sin(2 * np.pi * freq * t)
    out *= 0.7 + 0.3 * np.sin(2 * np.pi * 0.5 * t)
    out += 0.05 * bandpass(rng.standard_normal(len(t)), 3000, 8000) * (0.5 + 0.5 * np.sin(2 * np.pi * 0.75 * t))
    out = reverb(out, 1.5, 0.3)
    return fade(normalize(out, -6), 1.2, 1.4)


def deny():
    """Dull magical refusal: low buzz dropping in pitch."""
    total = 0.9
    t = t_axis(total)
    f = 160 * np.exp(-t / 0.6)
    buzz = signal.sawtooth(2 * np.pi * np.cumsum(f) / SR) * np.exp(-t / 0.3)
    out = lowpass(buzz, 1200) + 0.4 * np.sin(2 * np.pi * np.cumsum(f * 0.5) / SR) * np.exp(-t / 0.35)
    out = reverb(out, 0.8, 0.25)
    return fade(normalize(out, -3), 0.005, 0.2)


if __name__ == "__main__":
    save_ogg("reinforce", reinforce())
    save_ogg("ambient", ambient())
    save_ogg("deny", deny())
