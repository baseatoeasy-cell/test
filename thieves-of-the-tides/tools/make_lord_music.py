"""
"The Drowned Crown": the dark sea music round the Lord of the Seas' flagship (an original tune, written here, D minor,
6/8, 96 seconds, looping: it ends where it begins). Played by a General MIDI orchestra (GeneralUser GS, free for any
music made with it) through TinySoundFont, with a hall's reverb, mono (a positional sound, heard around the ship).

    pip install tinysoundfont
    python tools/make_lord_music.py          # the bank is fetched into tools/music_src/ the first time

Writes: assets/thieves_tides/sounds/music/sea_lord_ship.ogg
"""
import os
import subprocess

import numpy as np
from scipy.signal import fftconvolve
from scipy.io import wavfile
import tinysoundfont

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRC = os.path.join(ROOT, "tools", "music_src")
BANK = os.path.join(SRC, "GeneralUser-GS.sf2")
OUT = os.path.join(ROOT, "src", "main", "resources", "assets", "thieves_tides", "sounds", "music", "sea_lord_ship.ogg")
SR = 44100
BAR = 2.0            # 6/8, a dotted crotchet a second
E8 = BAR / 6         # a quaver
BARS = 48

NOTE = {"C": 0, "D": 2, "E": 4, "F": 5, "G": 7, "A": 9, "B": 11}


def midi(n):
    k, i = NOTE[n[0]], 1
    if n[1] == "#":
        k, i = k + 1, 2
    elif n[1] == "b":
        k, i = k - 1, 2
    return 12 * (int(n[i:]) + 1) + k


def bars(text):
    """'A4:2 D5:1 | ...' (quavers) -> list of bars of [(midi or None, quavers)]."""
    out = []
    for b in text.split("|"):
        notes = []
        for tok in b.split():
            n, d = tok.split(":")
            notes.append((None if n == "r" else midi(n), float(d)))
        assert abs(sum(d for _, d in notes) - 6) < 1e-6, b
        out.append(notes)
    return out


# ------------------------------------------------------------------ the tune (original)
TUNE_A = bars("""A4:2 D5:1 D5:2 E5:1 | F5:3 E5:2 D5:1 | D5:2 C5:1 Bb4:2 A4:1 | G4:2 A4:1 C#5:3 |
D5:2 F5:1 A5:2 G5:1 | F5:2 E5:1 D5:2 Bb4:1 | A4:2 C#5:1 E5:2 G5:1 | F5:2 E5:1 D5:3""")
TUNE_B = bars("""F5:2 Bb5:1 A5:2 G5:1 | A5:3 F5:3 | G5:2 Bb5:1 A5:2 G5:1 | E5:3 C#5:3 |
D5:2 F5:1 A5:2 D6:1 | C6:2 Bb5:1 A5:2 G5:1 | A5:2 G5:1 F5:2 E5:1 | D5:6""")
# a low answer under the tune the second time (the horns)
ANSWER_A = bars("""D4:6 | A3:6 | Bb3:6 | A3:3 E4:3 | F4:6 | G4:3 D4:3 | E4:3 C#4:3 | D4:6""")
PROG_A = ["Dm", "Dm", "Bb", "A", "Dm", "Gm", "A", "Dm"]
PROG_B = ["Bb", "F", "Gm", "A", "Dm", "C", "A", "Dm"]
CHORD = {"Dm": (38, 41, 45), "Bb": (34, 38, 41), "A": (33, 37, 40), "Gm": (31, 34, 38), "F": (29, 33, 36), "C": (36, 40, 43)}

# the shape of the 48 bars: intro, tune (fiddle), tune (oboe + horns), the storm (horns, strings, drums), tune again
# (fiddle, quieter), outro (as the intro: the loop goes on into it)
SECTIONS = [("intro", PROG_A), ("a1", PROG_A), ("a2", PROG_A), ("storm", PROG_B), ("a3", PROG_A), ("outro", PROG_A)]

# General MIDI programs, one channel each
CH = {"bass": (0, 43), "cello": (1, 42), "strings": (2, 49), "choir": (3, 52), "fiddle": (4, 40), "oboe": (5, 68),
      "horn": (6, 60), "bell": (7, 14), "timp": (8, 47), "sea": (10, 122), "harp": (11, 46), "pad": (12, 89),
      "trombone": (13, 57)}
# mixer (channel volume): the tune in front, the bed behind it
VOLUME = {"bass": 104, "cello": 98, "strings": 96, "choir": 108, "fiddle": 127, "oboe": 127, "horn": 127, "bell": 112,
          "timp": 92, "sea": 100, "harp": 110, "pad": 100, "trombone": 120}


def events():
    ev = []   # (time, on?, chan, key, vel)

    def note(ch, key, t, dur, vel):
        c = CH[ch][0]
        ev.append((t, True, c, key, int(np.clip(vel, 1, 127))))
        ev.append((t + dur, False, c, key, 0))

    bar = 0
    for name, prog in SECTIONS:
        for i, chord in enumerate(prog):
            t0 = bar * BAR
            root, third, fifth = CHORD[chord]
            soft = name in ("intro", "outro")
            storm = name == "storm"
            fade = 1.0 - (i / 8.0) * 0.35 if name == "outro" else 1.0
            # the deep drone: double bass on the root, all bar long
            note("bass", root, t0, BAR * 0.98, (70 if not storm else 92) * fade)
            # the cellos' rocking ostinato (the swell under the ship)
            pat = [root + 12, fifth + 12, root + 24, fifth + 12, third + 12, fifth + 12]
            for k, key in enumerate(pat):
                v = (46 if soft else 58 if not storm else 74) + (10 if k in (0, 3) else 0)
                note("cello", key, t0 + k * E8, E8 * 0.95, v * fade)
            # the slow strings and the choir: the chord, held
            for key in (root + 12, third + 12, fifth + 12, root + 24):
                note("strings", key, t0, BAR, (40 if soft else 52 if not storm else 72) * fade)
            if i % 2 == 0:
                for key in (third + 24, fifth + 24, root + 36):
                    note("choir", key, t0, BAR * 2 - 0.05, (48 if soft else 40 if not storm else 66) * fade)
            # a cold pad under the intro and outro
            if soft:
                note("pad", root + 24, t0, BAR, 34 * fade)
            # the ship's bell, far away, every four bars
            if i % 4 == 0 and name in ("intro", "a1", "a3", "outro"):
                note("bell", 62, t0, BAR * 1.5, 54 * fade)
                note("bell", 57, t0 + BAR * 0.5, BAR * 1.5, 40 * fade)
            # harp ripples in the intro
            if name == "intro" and i % 2 == 1:
                for k, key in enumerate((root + 24, third + 24, fifth + 24, root + 36, fifth + 24, third + 24)):
                    note("harp", key, t0 + k * E8, E8 * 3, 44)
            # the tune
            if name in ("a1", "a2", "a3", "storm"):
                tune = (TUNE_B if storm else TUNE_A)[i]
                voice = "fiddle" if name in ("a1", "a3") else "oboe" if name == "a2" else "horn"
                vel = {"a1": 100, "a2": 100, "a3": 88, "storm": 118}[name]
                t = t0
                for key, d in tune:
                    if key is not None:
                        note(voice, key, t, d * E8 * 0.97, vel)
                        if storm:
                            note("fiddle", key, t, d * E8 * 0.97, 92)
                            note("trombone", key - 12, t, d * E8 * 0.97, 84)
                    t += d * E8
            if name == "a2":
                t = t0
                for key, d in ANSWER_A[i]:
                    note("horn", key, t, d * E8 * 0.97, 92)
                    t += d * E8
            # the storm's drums: a timpani stroke on each beat, a roll into the last bar
            if storm:
                note("timp", root + 12 if root + 12 >= 40 else root + 24, t0, E8 * 2, 84)
                note("timp", fifth if fifth >= 40 else fifth + 12, t0 + 3 * E8, E8 * 2, 68)
                if i == 7:
                    for k in range(12):
                        note("timp", 38 + 12, t0 + k * E8 / 2, E8 / 2, 48 + k * 3)
            elif name == "a3" and i == 0:
                note("timp", 50, t0, E8 * 3, 70)
            bar += 1
    # the sea, washing under everything (two long waves overlapping)
    for k in range(0, BARS, 4):
        note("sea", 60, k * BAR, BAR * 4.2, 58)
    return sorted(ev, key=lambda e: (e[0], e[1]))


def render(ev, length):
    synth = tinysoundfont.Synth(samplerate=SR, gain=-6.0)
    sf = synth.sfload(BANK)
    for name, (c, prog) in CH.items():
        synth.program_select(c, sf, 0, prog)
        synth.control_change(c, 7, VOLUME[name])
        synth.control_change(c, 10, 64)
    out = []
    t = 0.0
    for when, on, c, key, vel in ev + [(length, False, 0, 0, 0)]:
        n = int(round((when - t) * SR))
        if n > 0:
            out.append(np.frombuffer(synth.generate(n), dtype=np.float32).copy())
            t += n / SR
        if on:
            synth.noteon(c, key, vel)
        elif key:
            synth.noteoff(c, key)
    st = np.concatenate(out).reshape(-1, 2)
    return st.mean(axis=1)


def hall(x):
    """A large, dark hall: 3 s of decaying noise, its highs fading faster."""
    n = int(3.0 * SR)
    t = np.arange(n) / SR
    rng = np.random.default_rng(3)
    ir = rng.standard_normal(n) * np.exp(-t * 2.3)
    # darker as it decays: a running low-pass whose cut drops with time
    ir = fftconvolve(ir, np.ones(6) / 6, mode="same") * 0.6 + ir * 0.4 * np.exp(-t * 4.0)
    ir[: int(0.025 * SR)] *= np.linspace(0, 1, int(0.025 * SR))
    ir /= np.sqrt(np.sum(ir ** 2))
    wet = fftconvolve(x, ir)
    dry = np.concatenate([x, np.zeros(len(wet) - len(x))])
    return dry * 0.7 + wet * 0.45


def main():
    if not os.path.exists(BANK):
        os.makedirs(SRC, exist_ok=True)
        subprocess.run(["git", "clone", "--depth", "1", "-q", "https://github.com/mrbumpy409/GeneralUser-GS.git", "/tmp/gugs"], check=False)
        os.replace("/tmp/gugs/GeneralUser-GS.sf2", BANK)
    length = BARS * BAR
    ev = events()
    x = render(ev, length + 4.0)
    x = hall(x)
    # a loop: what rings on past the last bar is laid over the first ones
    n = int(length * SR)
    loop = x[:n].copy()
    tail = x[n:]
    loop[: len(tail)] += tail[: n]
    loop /= np.max(np.abs(loop)) * 1.12
    wav = "/tmp/sea_lord_ship.wav"
    wavfile.write(wav, SR, (loop * 32767).astype(np.int16))
    os.makedirs(os.path.dirname(OUT), exist_ok=True)
    subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-i", wav, "-ac", "1", "-ar", "44100",
                    "-c:a", "libvorbis", "-q:a", "3", OUT], check=True)
    print(OUT, os.path.getsize(OUT) // 1024, "KB,", length, "s")


if __name__ == "__main__":
    main()
