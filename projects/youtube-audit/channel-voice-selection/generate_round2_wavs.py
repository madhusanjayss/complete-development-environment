import asyncio, json, math, os, shutil, struct, subprocess, tempfile, wave
from pathlib import Path
import edge_tts

ROOT = Path(r"C:\Users\Madhu Sanjay\.gemini\antigravity\scratch\YouTube_Audit\channel-voice-selection")
OUT = ROOT / "audio_samples" / "round_2_finalists"
OUT.mkdir(parents=True, exist_ok=True)

def find_ffmpeg():
    p = shutil.which("ffmpeg")
    if p: return p
    local = Path(os.environ.get("LOCALAPPDATA", "")) / "Microsoft" / "WinGet" / "Packages"
    for m in local.glob("Gyan.FFmpeg*/**/bin/ffmpeg.exe"):
        return str(m)
    raise FileNotFoundError("ffmpeg not found")

FFMPEG = find_ffmpeg()

SEGMENTS = [
    (
        "In late nineteen eighty-four, inside a modest materials laboratory outside Koriyama, Japan, an engineering team was trying to solve a problem almost nobody outside circuit-board factories cared about. Printed circuit boards were warping in solder ovens. Ordinary fiberglass cloth worked fine for radios and desktop calculators—but the moment chip packages started growing wider and running hotter, resin and copper pulled against silicon like two teams in a tug-of-war.",
        650,
    ),
    (
        "Engineers measure that stubborn mismatch using the Coefficient of Thermal Expansion, or C-T-E. Silicon expands barely a few parts per million per degree Celsius. Organic build-up substrates, laminated with layers of copper traces and insulating film, expand several times faster. On a small consumer processor, the bending is microscopic. On a massive modern artificial-intelligence accelerator—combining stacked high-bandwidth memory, silicon interposers, and dozens of power layers—even a few microns of bowing can shear solder balls, crack interconnects, or ruin an entire module before it ever leaves the factory floor. To keep those skyscrapers level, substrate makers bury ultra-thin woven sheets of specialty glass right inside the core. And for decades, the undisputed benchmark came from Nitto Boseki's T-glass formulation: a high-silica, alumina-rich yarn engineered for exceptionally low thermal expansion and extreme stiffness.",
        700,
    ),
    (
        "For thirty years, it stayed quietly in the background. Factories ordered rolls of glass cloth. Furnaces ran steadily around the clock. Nobody in Silicon Valley talked about Fukushima textiles during a keynote. Then... the demand curve snapped vertical. Within eighteen months, cluster sizes jumped from thousands of accelerators to tens of thousands. Substrates doubled in area. Layer counts climbed. Suddenly, procurement teams across Taiwan, Japan, and California stopped asking how much specialty glass cloth cost—and started asking a far more uncomfortable question. How many furnaces on Earth can actually make it? The room went quiet when the answer came back. Nearly ninety percent of the world's high-grade T-glass ran through one specialist.",
        750,
    ),
    (
        "Think about what that feels like for the engineers who spent careers perfecting a single invisible material. Years of failed furnace melts, microscopic bubbles rejected at dawn, relentless qualification cycles nobody ever applauded—and overnight, the fate of billion-dollar supercomputers depends on whether a filament thinner than a human hair survives tension without snapping. Progress in technology often celebrates the flashiest announcement on stage. Rarely does it pause for the quiet craftsmanship holding the entire stage flat.",
        650,
    ),
    (
        "And here's the twist that stunned the entire industry! While analysts assumed solid glass had hit its final frontier inside data center cables, researchers at Microsoft and optical specialists in Britain tried something audacious: they pulled a glass fiber filled with five microscopic petals surrounding pure empty air! The result shattered a fifty-year physics barrier—dropping signal loss to zero point zero nine one decibels per kilometer and pushing light roughly a third faster than solid glass!",
        700,
    ),
    (
        "Yet even that breakthrough still runs through the exact same industrial bottleneck. Because whether you are pinning an AI processor flat or caging a laser beam inside an empty corridor of air, you still need a handful of obsessive glassmakers to build the future first. In the next chapter, we follow that fiber straight out of the cleanroom—and into the six-billion-dollar contract reshaping North Carolina.",
        0,
    ),
]

FINALISTS = [
    ("finalist_1_andrew", "Andrew", "en-US-AndrewNeural"),
    ("finalist_2_brian", "Brian", "en-US-BrianNeural"),
    ("finalist_3_christopher", "Christopher", "en-US-ChristopherNeural"),
]

TOTAL_WORDS = sum(len(s.split()) for s, _ in SEGMENTS)

async def synth_chunk(text: str, voice: str, mp3_path: Path):
    for attempt in range(4):
        try:
            comm = edge_tts.Communicate(text=text, voice=voice, rate="-2%", pitch="+0Hz", volume="+0%")
            await comm.save(str(mp3_path))
            if mp3_path.exists() and mp3_path.stat().st_size > 1000:
                return
        except Exception as e:
            if attempt == 3:
                raise
            await asyncio.sleep(1.5 * (attempt + 1))

def mp3_to_pcm24k(mp3_path: Path, wav_path: Path):
    subprocess.run(
        [FFMPEG, "-y", "-i", str(mp3_path), "-ac", "1", "-ar", "24000", "-c:a", "pcm_s16le", str(wav_path)],
        check=True, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL
    )

def read_frames(wav_path: Path):
    with wave.open(str(wav_path), "rb") as w:
        assert w.getframerate() == 24000 and w.getnchannels() == 1 and w.getsampwidth() == 2
        return w.readframes(w.getnframes())

def analyze_wav(path: Path):
    with wave.open(str(path), "rb") as w:
        sr = w.getframerate()
        n = w.getnframes()
        raw = w.readframes(n)
    samples = struct.unpack(f"<{n}h", raw)
    norm = [s / 32768.0 for s in samples]
    dur = n / sr
    def seg_stats(arr, max_f0=900):
        rms = math.sqrt(sum(x*x for x in arr) / max(1, len(arr)))
        peak = max(abs(x) for x in arr)
        win = int(sr * 0.025)
        frame_rms, f0s = [], []
        for i in range(0, len(arr) - win, win):
            seg = arr[i:i+win]
            fr = math.sqrt(sum(x*x for x in seg) / win)
            frame_rms.append(fr)
            if fr > 0.04 and len(f0s) < max_f0:
                min_lag, max_lag = int(sr / 260), int(sr / 70)
                e0 = sum(x*x for x in seg)
                if e0 > 1e-6:
                    best_lag, best_val = 0, 0.0
                    for lag in range(min_lag, min(max_lag, win - 1)):
                        corr = sum(seg[j]*seg[j+lag] for j in range(win - lag)) / e0
                        if corr > best_val:
                            best_val, best_lag = corr, lag
                    if best_val > 0.45 and best_lag > 0:
                        f0s.append(sr / best_lag)
        voiced = sum(1 for r in frame_rms if r > 0.015) / max(1, len(frame_rms))
        f0s.sort()
        med = f0s[len(f0s)//2] if f0s else 0.0
        mean = sum(f0s)/len(f0s) if f0s else 0.0
        std = math.sqrt(sum((x-mean)**2 for x in f0s)/max(1, len(f0s))) if f0s else 0.0
        iqr = (f0s[int(len(f0s)*0.75)] - f0s[int(len(f0s)*0.25)]) if len(f0s) > 10 else 0.0
        zcr = sum(1 for i in range(1, len(arr)) if (arr[i-1] >= 0) != (arr[i] >= 0)) / max(1, len(arr))
        return rms, peak, voiced, med, mean, std, iqr, zcr

    rms, peak, voiced, med, mean, std, iqr, zcr = seg_stats(norm, max_f0=1800)
    mid = len(norm) // 2
    rms1, _, _, med1, _, std1, _, zcr1 = seg_stats(norm[:mid], max_f0=700)
    rms2, _, _, med2, _, std2, _, zcr2 = seg_stats(norm[mid:], max_f0=700)
    drift_db = round(20*math.log10(max(rms2, 1e-9)) - 20*math.log10(max(rms1, 1e-9)), 2)
    drift_hz = round(med2 - med1, 1)

    ebur = subprocess.run([FFMPEG, "-nostats", "-i", str(path), "-filter_complex", "ebur128=peak=true", "-f", "null", "-"], capture_output=True, text=True).stderr
    lufs, lra = None, None
    for line in ebur.splitlines():
        if "I:" in line and "LUFS" in line:
            try: lufs = float(line.split("I:")[1].split("LUFS")[0].strip())
            except: pass
        if "LRA:" in line and "LU" in line:
            try: lra = float(line.split("LRA:")[1].split("LU")[0].strip())
            except: pass

    return {
        "file": path.name,
        "duration_s": round(dur, 2),
        "word_count": TOTAL_WORDS,
        "wpm_incl_pauses": round(TOTAL_WORDS / (dur / 60.0), 1),
        "rms_dbfs": round(20*math.log10(max(rms, 1e-9)), 2),
        "peak_dbfs": round(20*math.log10(max(peak, 1e-9)), 2),
        "lufs": lufs,
        "lra_lu": lra,
        "voiced_ratio_pct": round(voiced * 100, 1),
        "f0_median_hz": round(med, 1),
        "f0_mean_hz": round(mean, 1),
        "f0_std_hz": round(std, 1),
        "f0_iqr_hz": round(iqr, 1),
        "zcr_brightness": round(zcr, 4),
        "first_half_f0_hz": round(med1, 1),
        "second_half_f0_hz": round(med2, 1),
        "pitch_drift_hz": drift_hz,
        "loudness_drift_db": drift_db,
        "first_half_zcr": round(zcr1, 4),
        "second_half_zcr": round(zcr2, 4),
    }

async def main():
    metrics = []
    for stem, name, voice_id in FINALISTS:
        out_wav = OUT / f"{stem}.wav"
        if out_wav.exists() and out_wav.stat().st_size > 100000:
            print(f"SKIP existing (preserve rule): {out_wav.name}")
        else:
            with tempfile.TemporaryDirectory() as td:
                tdir = Path(td)
                pcm_parts = []
                for idx, (text, pause_ms) in enumerate(SEGMENTS, 1):
                    mp3 = tdir / f"s{idx}.mp3"
                    wav = tdir / f"s{idx}.wav"
                    await synth_chunk(text, voice_id, mp3)
                    mp3_to_pcm24k(mp3, wav)
                    pcm_parts.append(read_frames(wav))
                    if pause_ms > 0:
                        n_zero = int(24000 * pause_ms / 1000)
                        pcm_parts.append(b"\x00\x00" * n_zero)
                with wave.open(str(out_wav), "wb") as w:
                    w.setnchannels(1)
                    w.setsampwidth(2)
                    w.setframerate(24000)
                    w.writeframes(b"".join(pcm_parts))
            print(f"GENERATED: {out_wav.name} ({out_wav.stat().st_size/1024/1024:.2f} MB)")

        m = analyze_wav(out_wav)
        m["name"] = name
        m["voice_id"] = voice_id
        metrics.append(m)
        print(f"METRICS {name:11s} | {m['duration_s']:5.1f}s | {m['wpm_incl_pauses']:5.1f}wpm | F0:{m['f0_median_hz']:5.1f}Hz (±{m['f0_std_hz']:4.1f}, IQR:{m['f0_iqr_hz']:4.1f}) | drift:{m['pitch_drift_hz']:+4.1f}Hz / {m['loudness_drift_db']:+4.2f}dB | LUFS:{m['lufs']} | LRA:{m['lra_lu']}LU | ZCR:{m['zcr_brightness']:.4f}")

    (ROOT / "documentation" / "round2_acoustic_metrics.json").write_text(json.dumps(metrics, indent=2), encoding="utf-8")

asyncio.run(main())
