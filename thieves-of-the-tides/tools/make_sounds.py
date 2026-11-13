"""
Original Thieves of the Tides sounds (pure synthesis, no samples), mono OGG Vorbis. Deliberately soft:
low booms, no harsh highs, moderate level.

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


def bandpass(x, lo, hi, order=2):
    return signal.sosfilt(signal.butter(order, [lo, hi], btype="band", fs=SR, output="sos"), x)


def hit(t, start, attack, decay):
    e = np.zeros_like(t)
    m = t >= start
    tt = t[m] - start
    e[m] = np.minimum(tt / max(attack, 1e-4), 1.0) * np.exp(-np.maximum(tt - attack, 0) / decay)
    return e


def sweep(t, start, f0, f1, tau):
    """Sine whose pitch falls from f0 to f1."""
    tt = np.maximum(t - start, 0)
    f = f1 + (f0 - f1) * np.exp(-tt / tau)
    return np.sin(2 * np.pi * np.cumsum(f) / SR)


def reverb(x, seconds=1.4, mix=0.3):
    n = int(seconds * SR)
    ir = rng.standard_normal(n) * np.exp(-np.arange(n) / SR / (seconds / 6)) * np.linspace(1, 0, n) ** 2
    ir = lowpass(ir, 3500)
    wet = signal.fftconvolve(x, ir)[: len(x)]
    wet /= np.max(np.abs(wet)) + 1e-9
    return (1 - mix) * x + mix * wet * np.max(np.abs(x))


def finish(x, peak, fade_out=0.15):
    n = int(fade_out * SR)
    x = x.copy()
    x[-n:] *= np.linspace(1, 0, n) ** 2
    x[: int(0.002 * SR)] *= np.linspace(0, 1, int(0.002 * SR))
    return x / (np.max(np.abs(x)) + 1e-9) * peak


def save(name, x):
    os.makedirs(OUT, exist_ok=True)
    with tempfile.NamedTemporaryFile(suffix=".wav", delete=False) as f:
        wav = f.name
    wavfile.write(wav, SR, (np.clip(x, -1, 1) * 32767).astype(np.int16))
    subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-i", wav, "-ac", "1", "-c:a", "libvorbis", "-q:a", "4", os.path.join(OUT, name + ".ogg")], check=True)
    os.remove(wav)


def cannon():
    t = t_axis(2.0)
    boom = sweep(t, 0, 95, 38, 0.12) * hit(t, 0, 0.004, 0.45)
    crack = lowpass(rng.standard_normal(len(t)), 1600) * hit(t, 0, 0.002, 0.11)
    rumble = lowpass(rng.standard_normal(len(t)), 260) * hit(t, 0.03, 0.05, 0.6)
    return finish(reverb(boom * 1.0 + crack * 0.55 + rumble * 0.8, 1.6, 0.3), 0.72)


def shot(decay, low, peak):
    t = t_axis(0.9)
    bang = bandpass(rng.standard_normal(len(t)), 250, 3200) * hit(t, 0, 0.001, decay)
    thump = sweep(t, 0, low * 2.2, low, 0.04) * hit(t, 0, 0.002, decay * 1.4)
    tail = lowpass(rng.standard_normal(len(t)), 900) * hit(t, 0.02, 0.02, 0.18)
    return finish(reverb(lowpass(bang * 0.8 + thump * 0.9 + tail * 0.25, 4200), 0.8, 0.22), peak)


def horn():
    t = t_axis(3.2)
    out = np.zeros_like(t)
    for start, f0, dur in ((0.0, 130.8, 1.2), (1.25, 174.6, 1.7)):
        m = (t >= start) & (t < start + dur)
        tt = t[m] - start
        vib = 1 + 0.004 * np.sin(2 * np.pi * 4.5 * tt)
        note = sum(np.sin(2 * np.pi * f0 * k * tt * vib) / (k ** 1.8) for k in range(1, 7))
        env = np.minimum(tt / 0.18, 1.0) * np.minimum((dur - tt) / 0.35, 1.0)
        out[m] += note * env
    return finish(reverb(lowpass(out, 1300), 1.8, 0.35), 0.5, 0.3)


def drum():
    t = t_axis(1.5)
    out = np.zeros_like(t)
    for start, gain in ((0.0, 1.0), (0.26, 0.8), (0.52, 1.0), (0.9, 1.1)):
        out += gain * sweep(t, start, 105, 58, 0.05) * hit(t, start, 0.003, 0.2)
        out += gain * 0.35 * lowpass(rng.standard_normal(len(t)), 500) * hit(t, start, 0.002, 0.05)
    return finish(reverb(out, 1.0, 0.25), 0.6)


def bell():
    t = t_axis(2.6)
    out = np.zeros_like(t)
    partials = [(0.5, 0.5, 2.0), (1.0, 1.0, 1.6), (1.19, 0.6, 1.2), (1.5, 0.4, 0.9), (2.0, 0.5, 0.7), (2.51, 0.25, 0.5), (3.0, 0.15, 0.35)]
    for start in (0.0, 0.42):
        for ratio, amp, decay in partials:
            out += amp * np.sin(2 * np.pi * 540 * ratio * np.maximum(t - start, 0)) * hit(t, start, 0.002, decay * 0.5)
    return finish(reverb(lowpass(out, 3800), 1.4, 0.25), 0.42, 0.4)


if __name__ == "__main__":
    save("cannon_fire", cannon())
    save("pistol_shot", shot(0.07, 70, 0.55))
    save("musket_shot", shot(0.11, 55, 0.62))
    save("raid_horn", horn())
    save("war_drum", drum())
    save("ship_bell", bell())
    print("sounds ok")
