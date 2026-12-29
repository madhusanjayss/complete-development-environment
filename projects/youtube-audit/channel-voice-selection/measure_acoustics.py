import json, math, os, shutil, struct, subprocess, wave
from pathlib import Path

ROOT = Path(r"C:\Users\Madhu Sanjay\.gemini\antigravity\scratch\YouTube_Audit\channel-voice-selection")
R1 = ROOT / "audio_samples" / "round_1"

def find_ffmpeg():
    p = shutil.which("ffmpeg")
    if p: return p
    local = Path(os.environ.get("LOCALAPPDATA", "")) / "Microsoft" / "WinGet" / "Packages"
    for m in local.glob("Gyan.FFmpeg*/**/bin/ffmpeg.exe"):
        return str(m)
    raise FileNotFoundError("ffmpeg")

FFMPEG = find_ffmpeg()

def analyze_wav(path: Path):
    with wave.open(str(path), "rb") as w:
        sr = w.getframerate()
        n = w.getnframes()
        raw = w.readframes(n)
    samples = struct.unpack(f"<{n}h", raw)
    dur = n / sr
    # RMS & peak in dBFS
    norm = [s / 32768.0 for s in samples]
    rms = math.sqrt(sum(x*x for x in norm) / max(1, len(norm)))
    peak = max(abs(x) for x in norm)
    rms_db = 20 * math.log10(max(rms, 1e-9))
    peak_db = 20 * math.log10(max(peak, 1e-9))
    # Active speech frames (25ms window) & silence ratio
    win = int(sr * 0.025)
    frame_rms = []
    f0s = []
    for i in range(0, len(norm) - win, win):
        seg = norm[i:i+win]
        fr = math.sqrt(sum(x*x for x in seg) / win)
        frame_rms.append(fr)
        # Autocorrelation F0 estimate on voiced frames (70Hz - 260Hz male range)
        if fr > 0.04 and len(f0s) < 1200:
            min_lag = int(sr / 260)
            max_lag = int(sr / 70)
            best_lag, best_val = 0, 0.0
            e0 = sum(x*x for x in seg)
            if e0 > 1e-6:
                for lag in range(min_lag, min(max_lag, win - 1)):
                    corr = sum(seg[j] * seg[j+lag] for j in range(win - lag)) / e0
                    if corr > best_val:
                        best_val = corr
                        best_lag = lag
                if best_val > 0.45 and best_lag > 0:
                    f0s.append(sr / best_lag)
    thresh = 0.015
    voiced_ratio = sum(1 for r in frame_rms if r > thresh) / max(1, len(frame_rms))
    # FFmpeg ebur128 loudness range (LRA) & integrated LUFS
    ebur = subprocess.run([FFMPEG, "-nostats", "-i", str(path), "-filter_complex", "ebur128=peak=true", "-f", "null", "-"], capture_output=True, text=True).stderr
    lufs, lra = None, None
    for line in ebur.splitlines():
        if "I:" in line and "LUFS" in line:
            try: lufs = float(line.split("I:")[1].split("LUFS")[0].strip())
            except: pass
        if "LRA:" in line and "LU" in line:
            try: lra = float(line.split("LRA:")[1].split("LU")[0].strip())
            except: pass
    # F0 stats
    f0s_sorted = sorted(f0s)
    f0_med = f0s_sorted[len(f0s_sorted)//2] if f0s_sorted else 0.0
    f0_mean = sum(f0s) / len(f0s) if f0s else 0.0
    f0_std = math.sqrt(sum((x - f0_mean)**2 for x in f0s) / max(1, len(f0s))) if f0s else 0.0
    f0_iqr = (f0s_sorted[int(len(f0s_sorted)*0.75)] - f0s_sorted[int(len(f0s_sorted)*0.25)]) if len(f0s_sorted) > 10 else 0.0
    # Zero-crossing rate (rough brightness / sibilance proxy)
    zcr = sum(1 for i in range(1, len(norm)) if (norm[i-1] >= 0) != (norm[i] >= 0)) / max(1, len(norm))
    wpm = 248.0 / (dur / 60.0)
    return {
        "file": path.name,
        "duration_s": round(dur, 2),
        "wpm_incl_pauses": round(wpm, 1),
        "rms_dbfs": round(rms_db, 2),
        "peak_dbfs": round(peak_db, 2),
        "lufs": lufs,
        "lra_lu": lra,
        "voiced_ratio_pct": round(voiced_ratio * 100, 1),
        "f0_median_hz": round(f0_med, 1),
        "f0_mean_hz": round(f0_mean, 1),
        "f0_std_hz": round(f0_std, 1),
        "f0_iqr_hz": round(f0_iqr, 1),
        "voiced_frames_measured": len(f0s),
        "zcr_brightness": round(zcr, 4),
    }

out = []
for f in sorted(R1.glob("voice_*.wav")):
    m = analyze_wav(f)
    out.append(m)
    print(f"{m['file']:26s} | {m['duration_s']:5.1f}s | {m['wpm_incl_pauses']:5.1f}wpm | F0:{m['f0_median_hz']:5.1f}Hz (±{m['f0_std_hz']:4.1f}, IQR:{m['f0_iqr_hz']:4.1f}) | LRA:{m['lra_lu']}LU | LUFS:{m['lufs']} | ZCR:{m['zcr_brightness']:.4f}")
(ROOT / "documentation" / "round1_acoustic_metrics.json").write_text(json.dumps(out, indent=2), encoding="utf-8")
