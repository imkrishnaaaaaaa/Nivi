"""Makes the app's feedback sounds into app/src/main/res/raw.

Run: python3 tools/make_sounds.py (from android-native). Plain Python, no packages.
The sounds are made here from sine waves, so the app owns them and no licence applies.
Soft glass like tones: a fast start, a smooth fade, quiet on purpose so they never startle.
"""
import math
import os
import struct
import wave

RATE = 44100
OUT = os.path.join(os.path.dirname(__file__), "..", "app", "src", "main", "res", "raw")


def tone(freq, start, length, gain, total, out, decay=18.0, glide_to=None):
    """Adds one note to out: a sine with a soft overtone, a 4 ms fade in and an exponential fade out."""
    first = int(start * RATE)
    n = int(length * RATE)
    phase = 0.0
    for i in range(n):
        t = i / RATE
        f = freq if glide_to is None else freq + (glide_to - freq) * (i / n)
        phase += 2 * math.pi * f / RATE
        attack = min(1.0, t / 0.004)
        env = attack * math.exp(-decay * t)
        sample = math.sin(phase) + 0.25 * math.sin(2 * phase) + 0.08 * math.sin(3 * phase)
        j = first + i
        if j < total:
            out[j] += gain * env * sample


def save(name, length, notes):
    total = int(length * RATE)
    out = [0.0] * total
    for n in notes:
        tone(total=total, out=out, **n)
    # Gentle fade on the last 20 ms so no sound ends with a click.
    tail = int(0.02 * RATE)
    for i in range(tail):
        out[total - 1 - i] *= i / tail
    peak = max(abs(x) for x in out) or 1.0
    scale = 0.5 / peak
    with wave.open(os.path.join(OUT, name), "wb") as w:
        w.setnchannels(1)
        w.setsampwidth(2)
        w.setframerate(RATE)
        w.writeframes(b"".join(struct.pack("<h", int(x * scale * 32767)) for x in out))


os.makedirs(OUT, exist_ok=True)
# Saved: two quick rising notes, a soft "done".
save("feel_success.wav", 0.32, [
    dict(freq=1318.5, start=0.0, length=0.25, gain=0.8, decay=22),
    dict(freq=1975.5, start=0.07, length=0.25, gain=0.7, decay=20),
])
# Deleted: one low note that slides down, so it reads as "gone" without sounding like an error.
save("feel_warning.wav", 0.26, [
    dict(freq=660.0, start=0.0, length=0.24, gain=0.9, decay=16, glide_to=392.0),
])
# Achievement: a rising four note chord, the notes ring together at the end.
save("feel_celebrate.wav", 0.9, [
    dict(freq=1046.5, start=0.0, length=0.85, gain=0.6, decay=5),
    dict(freq=1318.5, start=0.08, length=0.8, gain=0.55, decay=5),
    dict(freq=1568.0, start=0.16, length=0.72, gain=0.5, decay=5),
    dict(freq=2093.0, start=0.24, length=0.64, gain=0.45, decay=5),
])
