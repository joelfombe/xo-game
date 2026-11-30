"""Synthesizes the game's sound effects as small mono WAV files.

Run from the repository root: python3 tools/generate_sounds.py
"""

import math
import os
import random
import struct
import wave

RATE = 22050
OUT = "app/shared/src/commonMain/composeResources/files/sounds"


def tone(freq, duration, volume=0.5, attack=0.004, decay=8.0, glide=0.0, harmonics=((1, 1.0),), noise=0.0):
    samples = []
    phase = [0.0] * len(harmonics)
    rng = random.Random(7)
    count = int(duration * RATE)
    for i in range(count):
        t = i / RATE
        f = freq * (1 + glide * t / duration)
        env = min(1.0, t / attack) * math.exp(-decay * t)
        fade = min(1.0, (count - i) / (0.004 * RATE))
        value = 0.0
        for k, (mult, amp) in enumerate(harmonics):
            phase[k] += 2 * math.pi * f * mult / RATE
            value += amp * math.sin(phase[k])
        if noise:
            value += noise * (rng.random() * 2 - 1) * math.exp(-60 * t)
        samples.append(volume * env * fade * value)
    return samples


def silence(duration):
    return [0.0] * int(duration * RATE)


def mix(*tracks):
    length = max(start + len(track) for start, track in tracks)
    out = [0.0] * length
    for start, track in tracks:
        for i, value in enumerate(track):
            out[start + i] += value
    return out


def at(seconds):
    return int(seconds * RATE)


def note(name):
    names = {"C": -9, "D": -7, "E": -5, "F": -4, "G": -2, "A": 0, "B": 2}
    semis = names[name[0]] + (1 if "#" in name else 0) + 12 * (int(name[-1]) - 4)
    return 440 * 2 ** (semis / 12)


BELL = ((1, 1.0), (2, 0.35), (3, 0.12))
SOFT = ((1, 1.0), (2, 0.15))


def chord(notes, step, length, volume, decay):
    return mix(*[(at(i * step), tone(note(n), length, volume, decay=decay, harmonics=BELL)) for i, n in enumerate(notes)])


SOUNDS = {
    "move_x": tone(880, 0.09, 0.45, decay=38, glide=-0.25, harmonics=SOFT, noise=0.25),
    "move_o": tone(587, 0.11, 0.5, decay=30, glide=-0.2, harmonics=SOFT, noise=0.2),
    "win": chord(["C5", "E5", "G5", "C6"], 0.09, 0.55, 0.32, 6),
    "lose": chord(["E4", "C4"], 0.16, 0.5, 0.35, 7),
    "draw": chord(["G4", "G4"], 0.14, 0.35, 0.3, 9),
    "tick": tone(1500, 0.035, 0.3, attack=0.001, decay=120, harmonics=((1, 1.0), (2.7, 0.4)), noise=0.3),
    "low_time": mix((0, tone(1500, 0.035, 0.35, attack=0.001, decay=120, harmonics=((1, 1.0), (2.7, 0.4)), noise=0.3)),
                    (at(0.11), tone(1200, 0.045, 0.35, attack=0.001, decay=100, harmonics=((1, 1.0), (2.7, 0.4)), noise=0.3))),
    "rematch": chord(["A5", "E6"], 0.1, 0.4, 0.3, 8),
}


def write(name, samples):
    peak = max(abs(s) for s in samples) or 1.0
    scale = min(1.0, 0.9 / peak)
    with wave.open(os.path.join(OUT, f"{name}.wav"), "wb") as f:
        f.setnchannels(1)
        f.setsampwidth(2)
        f.setframerate(RATE)
        f.writeframes(b"".join(struct.pack("<h", int(s * scale * 32767)) for s in samples))


if __name__ == "__main__":
    os.makedirs(OUT, exist_ok=True)
    for name, samples in SOUNDS.items():
        write(name, samples)
        print(f"{name}.wav  {len(samples) / RATE:.2f} s")
