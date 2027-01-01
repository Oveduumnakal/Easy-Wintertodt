#!/usr/bin/env python3
"""Writes the plugin's four alert sounds as 16-bit mono PCM WAV files.

The sounds are synthesised from sine waves, so they are original to this plugin and can be regenerated at any
time with `python3 scripts/make-sounds.py`. Each one has its own rhythm and direction so they are told apart
without looking:

  click-again  two identical soft knocks
  step-done    three notes rising (C, E, G)
  goal         four notes rising (C, E, G, C), the last one held
  danger       two falling two-note calls
"""

import array
import math
import os
import sys
import wave

RATE = 22050
PEAK = 0.7
ATTACK = 0.006
RELEASE = 0.030
OUTPUT = os.path.join(
    os.path.dirname(os.path.dirname(os.path.abspath(__file__))),
    'src', 'main', 'resources', 'com', 'oveduumnakal', 'easywintertodt')

# (start seconds, length seconds, frequency in Hz, decay per second, partials as (multiple, level))
SOFT = ((1, 1.0), (2, 0.22), (3, 0.06))
BELL = ((1, 1.0), (2, 0.30), (3, 0.12), (4.2, 0.05))
HORN = ((1, 1.0), (2, 0.45), (3, 0.28), (4, 0.12))

SOUNDS = {
    'click-again.wav': (
        (0.000, 0.090, 784.0, 34.0, SOFT),
        (0.130, 0.130, 784.0, 26.0, SOFT),
    ),
    'step-done.wav': (
        (0.000, 0.220, 523.25, 14.0, BELL),
        (0.095, 0.240, 659.25, 13.0, BELL),
        (0.190, 0.420, 783.99, 8.0, BELL),
    ),
    'goal.wav': (
        (0.000, 0.200, 523.25, 14.0, BELL),
        (0.080, 0.200, 659.25, 13.0, BELL),
        (0.160, 0.220, 783.99, 12.0, BELL),
        (0.260, 0.600, 1046.50, 6.0, BELL),
    ),
    'danger.wav': (
        (0.000, 0.140, 587.33, 5.0, HORN),
        (0.140, 0.160, 415.30, 5.0, HORN),
        (0.370, 0.140, 587.33, 5.0, HORN),
        (0.510, 0.220, 415.30, 6.0, HORN),
    ),
}


def envelope(t, length, decay):
    """Fades in over ATTACK, decays, and reaches silence at the note's end."""
    level = math.exp(-decay * t)
    if t < ATTACK:
        level *= 0.5 - 0.5 * math.cos(math.pi * t / ATTACK)
    left = length - t
    if left < RELEASE:
        level *= 0.5 - 0.5 * math.cos(math.pi * max(0.0, left) / RELEASE)
    return level


def render(notes):
    """Mixes the notes and scales the result so its loudest sample is at PEAK of full scale."""
    total = max(start + length for start, length, _, _, _ in notes)
    mix = [0.0] * (int(math.ceil(total * RATE)) + 1)
    for start, length, frequency, decay, partials in notes:
        first = int(round(start * RATE))
        count = int(round(length * RATE))
        for i in range(count):
            t = i / RATE
            wave_sum = sum(level * math.sin(2 * math.pi * frequency * multiple * t)
                           for multiple, level in partials)
            mix[first + i] += wave_sum * envelope(t, (count - 1) / RATE, decay)
    loudest = max(abs(value) for value in mix)
    return array.array('h', (int(round(value / loudest * PEAK * 32767)) for value in mix))


def write(path, samples):
    if sys.byteorder == 'big':
        samples.byteswap()
    with wave.open(path, 'wb') as out:
        out.setnchannels(1)
        out.setsampwidth(2)
        out.setframerate(RATE)
        out.writeframes(samples.tobytes())


def main():
    os.makedirs(OUTPUT, exist_ok=True)
    for name, notes in SOUNDS.items():
        samples = render(notes)
        peak = max(abs(value) for value in samples)
        print('%-16s %.2f s  peak %d of 32767  first %d  last %d'
              % (name, len(samples) / RATE, peak, samples[0], samples[-1]))
        write(os.path.join(OUTPUT, name), samples)


if __name__ == '__main__':
    main()
