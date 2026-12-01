"""Bake the musical cue table for the Luna doll encounter.

Decodes the track LunaBossBattle actually plays ("Luna Phase 1.mp3"), estimates
tempo from the onset envelope, and writes the strong onsets the encounter
choreographs its eye openings and attacks to.

Usage: python tools/luna_doll_cues.py
Output: assets/Charts/luna_doll_cues.csv
"""
import os
import subprocess

import numpy as np

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SONG = os.path.join(ROOT, "assets", "Audio", "Music", "Luna Phase 1.mp3")
CHART = os.path.join(ROOT, "assets", "Charts", "luna_phase1.csv")
OUT = os.path.join(ROOT, "assets", "Charts", "luna_doll_cues.csv")

SAMPLE_RATE = 44100
FPS = 100
HOP = SAMPLE_RATE // FPS
FFT_SIZE = 2048


def ffmpeg():
    import imageio_ffmpeg
    return imageio_ffmpeg.get_ffmpeg_exe()


def decode(path):
    result = subprocess.run(
        [ffmpeg(), "-v", "error", "-i", path, "-ac", "1", "-ar", str(SAMPLE_RATE),
         "-f", "f32le", "-"],
        check=True, capture_output=True,
    )
    return np.frombuffer(result.stdout, dtype=np.float32)


def flux_band(spec, freqs, low, high):
    energy = np.log1p(spec[:, (freqs >= low) & (freqs < high)].sum(axis=1) * 1e-3)
    flux = np.maximum(0.0, np.diff(energy, prepend=energy[:1]))
    return flux / (np.percentile(flux, 99) + 1e-9)


def onset_envelopes(samples):
    frames = (len(samples) - FFT_SIZE) // HOP
    idx = np.arange(frames)[:, None] * HOP + np.arange(FFT_SIZE)[None, :]
    window = np.hanning(FFT_SIZE).astype(np.float32)
    spec = np.abs(np.fft.rfft(samples[idx] * window, axis=1))
    freqs = np.fft.rfftfreq(FFT_SIZE, 1.0 / SAMPLE_RATE)
    kick = flux_band(spec, freqs, 30, 160)
    body = flux_band(spec, freqs, 160, 2400)
    air = flux_band(spec, freqs, 2400, 12000)
    full = np.clip(kick + 0.7 * body + 0.3 * air, 0, 3.0)
    return full, kick


def estimate_tempo(env):
    signal = env - env.mean()
    lags = np.arange(int(0.30 * FPS), int(1.05 * FPS))
    scores = []
    for lag in lags:
        a = signal[:-lag]
        b = signal[lag:]
        scores.append(float(np.dot(a, b) / (np.linalg.norm(a) * np.linalg.norm(b) + 1e-9)))
    scores = np.array(scores)
    best = lags[int(np.argmax(scores))]
    return best / float(FPS), float(scores.max())


def pick_peaks(env, min_gap, floor, prominence):
    """Local maxima that stand out from the running mean, thinned by min_gap."""
    kernel = np.ones(int(0.30 * FPS)) / float(int(0.30 * FPS))
    local = np.convolve(env, kernel, mode="same")
    peaks = []
    for i in range(2, len(env) - 2):
        if env[i] < floor or env[i] < local[i] * prominence:
            continue
        if env[i] < env[i - 2:i + 3].max():
            continue
        peaks.append(i)
    peaks.sort(key=lambda i: env[i], reverse=True)
    mask = np.zeros(len(env), dtype=bool)
    span = int(min_gap * FPS)
    for i in peaks:
        if mask[max(0, i - span):i + span].any():
            continue
        mask[i] = True
    times = np.nonzero(mask)[0] / float(FPS)
    strengths = env[mask]
    return times, strengths / (strengths.max() + 1e-9)


def chart_notes():
    times = []
    for line in open(CHART, encoding="utf-8"):
        line = line.strip()
        if not line or line.startswith("#"):
            continue
        times.append(int(line.split(",")[0]) / 1000.0)
    return np.array(sorted(times))


def alignment(notes, onsets):
    onsets = np.asarray(onsets)
    if len(onsets) == 0 or len(notes) == 0:
        return 0.0
    idx = np.searchsorted(onsets, notes)
    best = np.full(len(notes), 1e9)
    for shift in (-1, 0):
        pos = np.clip(idx + shift, 0, len(onsets) - 1)
        best = np.minimum(best, np.abs(onsets[pos] - notes))
    return float(np.mean(best <= 0.09))


def main():
    samples = decode(SONG)
    duration = len(samples) / float(SAMPLE_RATE)
    full, kick = onset_envelopes(samples)
    beat, weight = estimate_tempo(full)
    print("track %.3f s, tempo %.2f BPM (confidence %.2f)" % (duration, 60.0 / beat, weight))

    times, strengths = pick_peaks(full, 0.24, 0.20, 1.30)
    print("attack cues: %d (%.2f/s)" % (len(times), len(times) / duration))
    accents, accent_strength = pick_peaks(kick, 0.42, 0.25, 1.45)
    print("accent cues: %d" % len(accents))

    notes = chart_notes()
    print("luna_phase1.csv notes within 90 ms of a Phase 1 attack cue: %.1f%%"
          % (100.0 * alignment(notes, times)))
    print("chart span %.2f..%.2f s, track %.2f s" % (notes[0], notes[-1], duration))

    with open(OUT, "w", encoding="utf-8") as handle:
        handle.write("# Luna doll encounter cues, baked from %s\n" % os.path.basename(SONG))
        handle.write("# duration_s=%.3f tempo_bpm=%.2f beat_s=%.4f fps=%d\n"
                     % (duration, 60.0 / beat, beat, FPS))
        handle.write("# generation: python tools/luna_doll_cues.py (onset flux 30-12000 Hz)\n")
        handle.write("# accent=1 marks a low-band hit (kick/bass) used for entrances and eye openings\n")
        handle.write("# time_s,strength,accent\n")
        for t, s in zip(times, strengths):
            is_accent = int(np.any(np.abs(accents - t) <= 0.06))
            handle.write("%.3f,%.3f,%d\n" % (t, s, is_accent))
    print("wrote", OUT)

    for label, lo, hi in (("entrance 60s+", 60.0, 72.0), ("final minute", duration - 60, duration)):
        n = int(np.sum((times >= lo) & (times <= hi)))
        a = int(np.sum((accents >= lo) & (accents <= hi)))
        print("%-14s %6.1f..%6.1f  attacks=%d (%.2f/s) accents=%d"
              % (label, lo, hi, n, n / (hi - lo), a))


if __name__ == "__main__":
    main()
