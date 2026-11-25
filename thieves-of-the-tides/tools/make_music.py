"""
The cabaret's music: four tunes for the piano menu (the first one, Drunken Sailor, is played on note blocks by the
piano itself), five songs for the singers, the 30-second dance track. Mono OGG Vorbis (positional sound), streamed.

A real recording replaces a placeholder: drop it as tools/music_src/<slot>.mp3 (or .ogg/.wav) where slot is
piano_1..piano_4, singer_0..singer_4 or dance, and run this again. Without a file, an original placeholder is
synthesised from a traditional (public domain) melody.

Writes: assets/thieves_tides/sounds/music/*.ogg, and src/.../Songs.java (the length of each track in ticks).

    python tools/make_music.py
"""
import json
import os
import subprocess
import tempfile

import numpy as np
from scipy import signal
from scipy.io import wavfile

SR = 32000
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRC = os.path.join(ROOT, "tools", "music_src")
OUT = os.path.join(ROOT, "src", "main", "resources", "assets", "thieves_tides", "sounds", "music")
JAVA = os.path.join(ROOT, "src", "main", "java", "dev", "thievestides", "Songs.java")
rng = np.random.default_rng(7)

NOTE = {"C": 0, "D": 2, "E": 4, "F": 5, "G": 7, "A": 9, "B": 11}


def midi(n):
    """'A4', 'G#4', 'Bb3' -> midi number."""
    k = NOTE[n[0]]
    i = 1
    if n[1] == "#":
        k += 1
        i = 2
    elif n[1] == "b":
        k -= 1
        i = 2
    return 12 * (int(n[i:]) + 1) + k


def hz(m):
    return 440.0 * 2 ** ((m - 69) / 12.0)


def tune(text):
    """'A4:1 C5:2 r:1' -> [(midi or None, beats)]."""
    out = []
    for tok in text.split():
        n, d = tok.split(":")
        out.append((None if n == "r" else midi(n), float(d)))
    return out


# ------------------------------------------------------------------ traditional melodies (public domain)
GREENSLEEVES = tune("""A4:1 C5:2 D5:1 E5:1.5 F5:0.5 E5:1 D5:2 B4:1 G4:1.5 A4:0.5 B4:1 C5:2 A4:1 A4:1.5 G#4:0.5 A4:1 B4:2 G#4:1 E4:2
A4:1 C5:2 D5:1 E5:1.5 F5:0.5 E5:1 D5:2 B4:1 G4:1.5 A4:0.5 B4:1 C5:1.5 B4:0.5 A4:1 G#4:1.5 F#4:0.5 G#4:1 A4:3 A4:3
G5:3 G5:1.5 F#5:0.5 E5:1 D5:2 B4:1 G4:1.5 A4:0.5 B4:1 C5:2 A4:1 A4:1.5 G#4:0.5 A4:1 B4:2 G#4:1 E4:3
G5:3 G5:1.5 F#5:0.5 E5:1 D5:2 B4:1 G4:1.5 A4:0.5 B4:1 C5:1.5 B4:0.5 A4:1 G#4:1.5 F#4:0.5 G#4:1 A4:3 A4:3""")
GREENSLEEVES_CHORDS = ("Am", 3, ["Am", "C", "G", "Em", "Am", "Am", "E", "E", "Am", "C", "G", "Em", "Am", "E", "Am", "Am",
                                 "C", "G", "Em", "Em", "Am", "E", "E", "E", "C", "G", "Em", "Em", "Am", "E", "Am", "Am"])
AULD = tune("""C4:1 F4:1.5 F4:0.5 F4:1 A4:1 G4:1.5 F4:0.5 G4:1 A4:1 F4:1.5 F4:0.5 A4:1 C5:1 D5:3 D5:1
C5:1.5 A4:0.5 A4:1 F4:1 G4:1.5 F4:0.5 G4:1 A4:1 F4:1.5 D4:0.5 D4:1 C4:1 F4:3 D5:1
C5:1.5 A4:0.5 A4:1 F4:1 G4:1.5 F4:0.5 G4:1 D5:1 C5:1.5 A4:0.5 A4:1 C5:1 D5:3 F5:1
C5:1.5 A4:0.5 A4:1 F4:1 G4:1.5 F4:0.5 G4:1 A4:1 F4:1.5 D4:0.5 D4:1 C4:1 F4:4""")
AULD_CHORDS = ("F", 4, ["C", "F", "C", "F", "Bb", "F", "C", "Dm", "F", "F", "C", "F", "Bb", "F", "C", "Dm", "F"])
GRACE = tune("""D4:1 G4:2 B4:0.5 G4:0.5 B4:2 A4:1 G4:2 E4:1 D4:2 D4:1 G4:2 B4:0.5 G4:0.5 B4:2 A4:1 D5:3 D5:2
B4:1 D5:1.5 B4:0.5 G4:1 D4:2 E4:0.5 G4:0.5 G4:2 E4:1 D4:2 D4:1 G4:2 B4:0.5 G4:0.5 B4:2 A4:1 G4:3 G4:2""")
GRACE_CHORDS = ("G", 3, ["D", "G", "G", "C", "G", "G", "G", "D", "D", "G", "G", "G", "C", "G", "G", "D", "G", "G"])
SAILOR = tune("""A4:1 A4:0.5 A4:0.5 A4:1 A4:0.5 A4:0.5 A4:1 D4:1 F4:1 A4:1
G4:1 G4:0.5 G4:0.5 G4:1 G4:0.5 G4:0.5 G4:1 C4:1 E4:1 G4:1
A4:1 A4:0.5 A4:0.5 A4:1 A4:0.5 A4:0.5 A4:1 B4:1 C5:1 D5:1 C5:1 A4:1 G4:1 E4:1 D4:2 r:1
A4:2 A4:1 A4:2 A4:1 A4:1 D4:1 F4:1 A4:3 G4:2 G4:1 G4:2 G4:1 G4:1 C4:1 E4:1 G4:3
A4:2 A4:1 A4:2 A4:1 A4:1 B4:1 C5:1 D5:3 C5:1 A4:1 G4:1 E4:1 D4:2 r:1""")
SAILOR_CHORDS = ("Dm", 3, ["Dm", "Dm", "Dm", "Dm", "C", "C", "C", "C", "Dm", "Dm", "Dm", "Dm", "C", "Dm", "Dm",
                           "Dm", "Dm", "Dm", "Dm", "C", "C", "C", "C", "Dm", "Dm", "Dm", "Dm", "C", "Dm", "Dm"])
CHORDS = {"Am": (57, 60, 64), "C": (48, 52, 55), "G": (55, 59, 62), "Em": (52, 55, 59), "E": (52, 56, 59), "F": (53, 57, 60),
          "Bb": (46, 50, 53), "Dm": (50, 53, 57), "D": (50, 54, 57)}


# ------------------------------------------------------------------ instruments
def env(n, a, r):
    e = np.ones(n)
    a, r = min(a, n // 2), min(r, n // 2)
    if a:
        e[:a] = np.linspace(0, 1, a)
    if r:
        e[-r:] *= np.linspace(1, 0, r)
    return e


def piano_note(m, dur, vel=1.0):
    n = int((dur + 1.2) * SR)
    t = np.arange(n) / SR
    f = hz(m)
    x = np.zeros(n)
    for k in range(1, 9):
        fk = f * k * (1 + 0.0004 * k * k)
        if fk > SR / 2:
            break
        x += np.sin(2 * np.pi * fk * t + rng.random()) * (1.0 / k ** 1.25) * np.exp(-t * (1.1 + 0.55 * k + f / 900))
    x += 0.15 * rng.standard_normal(n) * np.exp(-t * 90)                  # the hammer
    x *= env(n, 30, int(0.08 * SR))
    hold = int(dur * SR)
    x[hold:] *= np.exp(-np.arange(n - hold) / SR * 6)
    return x * vel


def bell_note(m, dur, vel=1.0):
    n = int((dur + 0.6) * SR)
    t = np.arange(n) / SR
    f = hz(m)
    x = (np.sin(2 * np.pi * f * t) + 0.45 * np.sin(2 * np.pi * f * 2.76 * t) * np.exp(-t * 9) + 0.2 * np.sin(2 * np.pi * f * 5.4 * t) * np.exp(-t * 16))
    return x * np.exp(-t * 4.5) * env(n, 20, 200) * vel


def voice_note(m, dur, vowel=0, vel=1.0):
    """A sung 'ah' / 'oh': a breathy harmonic source through three formants, with a late vibrato."""
    n = int((dur + 0.15) * SR)
    t = np.arange(n) / SR
    vib = 1 + 0.006 * np.sin(2 * np.pi * 5.3 * t) * np.clip((t - 0.25) * 3, 0, 1)
    phase = 2 * np.pi * np.cumsum(hz(m) * vib) / SR
    src = np.zeros(n)
    for k in range(1, 40):
        if hz(m) * k > SR / 2 - 500:
            break
        src += np.sin(k * phase) / k
    src += 0.04 * rng.standard_normal(n)
    forms = [(730, 1090, 2440), (570, 840, 2410), (440, 1020, 2240)][vowel % 3]
    out = np.zeros(n)
    for f0, g in zip(forms, (1.0, 0.6, 0.25)):
        sos = signal.butter(2, [f0 * 0.85, f0 * 1.15], btype="band", fs=SR, output="sos")
        out += signal.sosfilt(sos, src) * g
    return out * env(n, int(0.07 * SR), int(0.12 * SR)) * vel


def mix_into(buf, x, at):
    i = int(at * SR)
    if i >= len(buf):
        return
    j = min(len(buf), i + len(x))
    buf[i:j] += x[:j - i]


def arrangement(melody, chords, bpm, lead, repeats=2, swing=0.0):
    """Melody by `lead`, left hand of piano chords (bass on the first beat, chord on the others)."""
    beat = 60.0 / bpm
    key, per_bar, bars = chords
    total = sum(d for _, d in melody)
    length = total * repeats * beat + 3.0
    buf = np.zeros(int(length * SR))
    t = 0.0
    for r in range(repeats):
        for k, (m, d) in enumerate(melody):
            if m is not None:
                mix_into(buf, lead(m + (12 if r == 1 and lead is bell_note else 0), d * beat * 0.95, k), t)
            t += d * beat
    # the left hand
    nbars = int(np.ceil(total / per_bar))
    t = 0.0
    lead_in = melody[0][1] if total % per_bar else 0.0
    t = lead_in * beat if lead_in < per_bar else 0.0
    for r in range(repeats):
        for b in range(nbars):
            ch = CHORDS[bars[b % len(bars)]]
            mix_into(buf, piano_note(ch[0] - 12, beat * 0.9, 0.55), t)
            for q in range(1, per_bar):
                for m in ch:
                    mix_into(buf, piano_note(m, beat * 0.6, 0.18), t + q * beat)
            t += per_bar * beat
    return buf


def dance_track(seconds=30.0, bpm=112):
    """An original afro / zouk groove: syncopated kick, rim and claps, shakers, a deep bass line and a steel-pan riff."""
    beat = 60.0 / bpm
    step = beat / 4
    n = int(seconds * SR)
    buf = np.zeros(n)

    def kick():
        t = np.arange(int(0.35 * SR)) / SR
        f = 48 + 90 * np.exp(-t * 28)
        return np.sin(2 * np.pi * np.cumsum(f) / SR) * np.exp(-t * 9) * 1.1

    def noise_hit(length, lo, hi, decay, vel):
        x = rng.standard_normal(int(length * SR))
        x = signal.sosfilt(signal.butter(2, [lo, hi], btype="band", fs=SR, output="sos"), x)
        return x * np.exp(-np.arange(len(x)) / SR * decay) * vel

    def bass(m, d):
        t = np.arange(int(d * SR)) / SR
        f = hz(m)
        x = np.sin(2 * np.pi * f * t) + 0.3 * np.sin(4 * np.pi * f * t) + 0.12 * np.sign(np.sin(2 * np.pi * f * t))
        return x * env(len(t), 40, 400) * 0.55

    prog = [("Am", 45), ("F", 41), ("C", 48), ("G", 43)]
    kicks = (0, 6, 8, 14)
    rims = (3, 7, 10, 15)
    claps = (4, 12)
    bass_steps = ((0, 3), (3, 2), (6, 2), (8, 3), (11, 2), (14, 2))
    riff = (0, 2, 1, 2, 0, 1, 2, 1)
    bars = int(seconds / (beat * 4)) + 1
    for b in range(bars):
        t0 = b * 4 * beat
        chord, root = prog[b % 4]
        tones = CHORDS[chord]
        intro = b < 2
        for s in range(16):
            ts = t0 + s * step + (0.012 if s % 2 else 0.0)            # a little swing
            if s in kicks and not (intro and s != 0):
                mix_into(buf, kick(), ts)
            if s in rims and not intro:
                mix_into(buf, noise_hit(0.06, 1800, 4200, 60, 0.35), ts)
            if s in claps:
                mix_into(buf, noise_hit(0.18, 900, 3000, 22, 0.55), ts)
            mix_into(buf, noise_hit(0.05, 5000, 11000, 70, 0.16 if s % 2 else 0.08), ts)     # shaker
            if b >= 1:
                for (bs, ln) in bass_steps:
                    if s == bs:
                        mix_into(buf, bass(root - 12 + (7 if bs == 11 else 0), ln * step * 0.9), ts)
            if b >= 2 and s % 2 == 0:
                k = riff[(s // 2) % len(riff)]
                mix_into(buf, bell_note(tones[k] + 24, step * 1.6, 0.32), ts)
        # a hook on the last bars of each four
        if b % 4 == 3 and b >= 3:
            for k, (m, d) in enumerate(((76, 1), (79, 0.5), (81, 0.5), (79, 1), (76, 1))):
                mix_into(buf, bell_note(m, d * beat, 0.4), t0 + sum(x[1] for x in ((76, 1), (79, 0.5), (81, 0.5), (79, 1), (76, 1))[:k]) * beat)
    fade = int(1.5 * SR)
    buf[-fade:] *= np.linspace(1, 0, fade)
    return buf


# ------------------------------------------------------------------ slots
def piano_lead(m, d, k):
    return piano_note(m, d, 0.9)


def voice_lead(vowel):
    def lead(m, d, k):
        v = voice_note(m, d, vowel + (k // 6) % 2, 0.9)
        p = piano_note(m, d, 0.12)
        out = np.zeros(max(len(v), len(p)))
        out[:len(v)] += v
        out[:len(p)] += p
        return out
    return lead


PLACEHOLDERS = {
    "piano_1": ("Cabaret 1", lambda: arrangement(AULD, AULD_CHORDS, 84, piano_lead)),
    "piano_2": ("Cabaret 2", lambda: arrangement(GRACE, GRACE_CHORDS, 78, piano_lead)),
    "piano_3": ("Cabaret 3", lambda: arrangement(SAILOR, SAILOR_CHORDS, 150, piano_lead)),
    "piano_4": ("Greensleeves", lambda: arrangement(GREENSLEEVES, GREENSLEEVES_CHORDS, 112, piano_lead)),
    "singer_0": ("Greensleeves", lambda: arrangement(GREENSLEEVES, GREENSLEEVES_CHORDS, 100, voice_lead(0))),
    "singer_1": ("Auld Lang Syne", lambda: arrangement(AULD, AULD_CHORDS, 80, voice_lead(1))),
    "singer_2": ("Amazing Grace", lambda: arrangement(GRACE, GRACE_CHORDS, 74, voice_lead(0))),
    "singer_3": ("Drunken Sailor", lambda: arrangement(SAILOR, SAILOR_CHORDS, 140, voice_lead(1))),
    "singer_4": ("La Sirène (fredonnée)", lambda: arrangement(GREENSLEEVES[:22], GREENSLEEVES_CHORDS, 90, voice_lead(2), repeats=3)),
    "dance": ("Zouk de Tortuga", lambda: dance_track()),
}


def encode(wav_path, out):
    subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-i", wav_path, "-map_metadata", "-1", "-ac", "1", "-ar", "44100", "-c:a", "libvorbis", "-q:a", "3", out], check=True)
    check_ogg(out)


# The dance: 42 beats (seven figures of six) cut out of a longer recording, from a bar's first beat. Measured on
# Alexandre's track (83 bpm, a bar starting at 159.38 s); change both with another track.
DANCE_BPM = 83.0
DANCE_FROM = 159.382


def encode_given(path, out, slot):
    """A recording: mono, the loudness evened out between tracks (the dance cut to its 42 beats, faded at the end)."""
    af = "loudnorm=I=-16:TP=-1.5:LRA=11"
    cut = []
    if slot == "dance":
        length = 42 * 60.0 / DANCE_BPM
        cut = ["-ss", "%.3f" % DANCE_FROM, "-t", "%.3f" % length]
        af = "afade=t=in:d=0.15,afade=t=out:st=%.3f:d=1.2," % (length - 1.2) + af
    # only the sound: a cover picture in the mp3 would become a Theora video stream in the ogg, and Minecraft's
    # decoder then plays nothing at all (the tracks with a cover were silent in the jar U)
    subprocess.run(["ffmpeg", "-y", "-loglevel", "error"] + cut + ["-i", path, "-map", "0:a:0", "-vn", "-sn", "-dn", "-map_metadata", "-1",
                    "-af", af, "-ac", "1", "-ar", "44100", "-c:a", "libvorbis", "-q:a", "2", out], check=True)
    check_ogg(out)


def check_ogg(path):
    """Exactly one stream, Vorbis, mono, 44.1 kHz: what Minecraft can play."""
    r = subprocess.run(["ffprobe", "-v", "error", "-show_entries", "stream=codec_name,channels,sample_rate", "-of", "json", path],
                       capture_output=True, text=True, check=True)
    streams = json.loads(r.stdout)["streams"]
    if len(streams) != 1 or streams[0]["codec_name"] != "vorbis" or streams[0]["channels"] != 1:
        raise SystemExit("%s: Minecraft cannot play this (%s)" % (path, streams))


def duration(path):
    r = subprocess.run(["ffprobe", "-v", "error", "-show_entries", "format=duration", "-of", "json", path], capture_output=True, text=True, check=True)
    return float(json.loads(r.stdout)["format"]["duration"])


def main():
    os.makedirs(OUT, exist_ok=True)
    ticks = {}
    for slot, (title, make) in PLACEHOLDERS.items():
        out = os.path.join(OUT, slot + ".ogg")
        names = (slot + "_full", slot) if slot == "dance" else (slot,)
        given = next((os.path.join(SRC, n + ext) for n in names for ext in (".mp3", ".ogg", ".wav", ".flac", ".m4a") if os.path.exists(os.path.join(SRC, n + ext))), None)
        if given:
            encode_given(given, out, slot)
            src = "file"
        else:
            buf = make()
            buf = signal.sosfilt(signal.butter(2, 60, btype="high", fs=SR, output="sos"), buf)
            buf = buf / (np.max(np.abs(buf)) + 1e-9) * 0.7
            with tempfile.NamedTemporaryFile(suffix=".wav", delete=False) as f:
                wavfile.write(f.name, SR, (buf * 32767).astype(np.int16))
                encode(f.name, out)
                os.unlink(f.name)
            src = "placeholder"
        ticks[slot] = int(round(duration(out) * 20))
        print("%-9s %-24s %5.1fs %s" % (slot, title, ticks[slot] / 20.0, src))
    java = """package dev.thievestides;

/** Generated by tools/make_music.py: the length in ticks of each track of the cabaret. Do not edit by hand. */
public final class Songs {
    private Songs() {}

    /** The piano's tunes: 0 is played on note blocks by the piano itself (its length is one round of the tune). */
    public static final int[] PIANO = {512, %s};
    public static final int[] SINGER = {%s};
    public static final int DANCE = %d;
    /** The dance track's tempo: the dancers keep to it. */
    public static final float DANCE_BPM = %.2fF;
}
""" % (", ".join(str(ticks["piano_%d" % i]) for i in range(1, 5)), ", ".join(str(ticks["singer_%d" % i]) for i in range(5)), ticks["dance"],
       DANCE_BPM if any(os.path.exists(os.path.join(SRC, "dance_full" + e)) or os.path.exists(os.path.join(SRC, "dance" + e)) for e in (".mp3", ".ogg", ".wav")) else 112.0)
    with open(JAVA, "w") as f:
        f.write(java)
    print("music ok")


if __name__ == "__main__":
    main()
