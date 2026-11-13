"""
Original Thieves of the Tides sounds (pure synthesis, no samples), mono OGG Vorbis.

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
OUT = os.path.join(ROOT, "src", "main", "resources", "assets", "thieves_tides", "sounds")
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



def cannon_fire():
    """Black-powder cannon: sharp crack, huge low boom, rumbling tail."""
    t = t_axis(2.6)
    out = 1.0 * lowpass(rng.standard_normal(len(t)), 900) * env_at(t, 0.0, 0.002, 0.25)
    f = 38 + 70 * np.exp(-t / 0.12)
    out += 1.2 * np.sin(2 * np.pi * np.cumsum(f) / SR) * env_at(t, 0.0, 0.003, 0.5)
    out += 0.7 * highpass(rng.standard_normal(len(t)), 1500) * env_at(t, 0.0, 0.0005, 0.03)
    out += 0.35 * lowpass(rng.standard_normal(len(t)), 300) * env_at(t, 0.05, 0.1, 0.9)
    out = reverb(out, 1.8, 0.35)
    return fade(normalize(out, -0.5), 0.0, 0.5)


def pistol_shot():
    """Flintlock: flint click, then a short dry bang."""
    t = t_axis(1.1)
    click = highpass(rng.standard_normal(len(t)), 3000) * env_at(t, 0.0, 0.0005, 0.008)
    bang = lowpass(rng.standard_normal(len(t)), 2500) * env_at(t, 0.06, 0.001, 0.09)
    thump = np.sin(2 * np.pi * np.cumsum(70 + 90 * np.exp(-np.maximum(t - 0.06, 0) / 0.05)) / SR) * env_at(t, 0.06, 0.002, 0.15)
    out = 0.35 * click + 1.0 * bang + 0.7 * thump
    out = reverb(out, 0.9, 0.3)
    return fade(normalize(out, -1.0), 0.0, 0.3)


def raid_horn():
    """Conch horn: two long brassy notes, the second one lower."""
    total = 3.6
    t = t_axis(total)
    out = np.zeros_like(t)
    for start, dur, f0 in [(0.0, 1.5, 146.8), (1.55, 1.9, 110.0)]:
        m = (t >= start) & (t < start + dur)
        tt = t[m] - start
        vib = 1 + 0.006 * np.sin(2 * np.pi * 5.0 * tt)
        env = np.minimum(tt / 0.25, 1.0) * np.minimum((dur - tt) / 0.35, 1.0)
        note = np.zeros_like(tt)
        for k, amp in enumerate([1.0, 0.65, 0.45, 0.3, 0.18, 0.1], start=1):
            note += amp * np.sin(2 * np.pi * f0 * k * vib * tt)
        breath = 0.08 * bandpass(rng.standard_normal(len(tt)), 400, 2500)
        out[m] += (np.tanh(1.6 * note) + breath) * env
    out = lowpass(out, 3500)
    out = reverb(out, 2.0, 0.35)
    return fade(normalize(out, -1.0), 0.02, 0.4)


if __name__ == "__main__":
    save_ogg("cannon_fire", cannon_fire())
    save_ogg("pistol_shot", pistol_shot())
    save_ogg("raid_horn", raid_horn())
