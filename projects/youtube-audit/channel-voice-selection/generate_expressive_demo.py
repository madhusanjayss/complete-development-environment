import asyncio, os, shutil, subprocess, tempfile, wave
from pathlib import Path
import edge_tts

OUT_DIR = Path(r"C:\Users\Madhu Sanjay\.gemini\antigravity\scratch\YouTube_Audit\channel-voice-selection\audio_samples")
OUT_WAV = OUT_DIR / "sadaltager_style_expressive_demo_EDGE_FALLBACK_andrew.wav"

def find_ffmpeg():
    p = shutil.which("ffmpeg")
    if p: return p
    local = Path(os.environ.get("LOCALAPPDATA", "")) / "Microsoft" / "WinGet" / "Packages"
    for m in local.glob("Gyan.FFmpeg*/**/bin/ffmpeg.exe"):
        return str(m)
    raise FileNotFoundError("ffmpeg not found")

FFMPEG = find_ffmpeg()

# Demonstrates the exact HIGH/LOW pitch, pace, and pause dynamics designed for Sadaltager!
# Clearly labeled EDGE_FALLBACK_andrew (NOT genuine Sadaltager — AI Studio requires user Run/paid key).
BEATS = [
    ("Have you ever wondered why the most powerful AI chips on Earth depend on a factory almost nobody has ever heard of?", "+2%", "+4Hz", 450),
    ("Think about that for a second.", "-6%", "-4Hz", 650),
    ("Every keynote celebrates the silicon. The glowing wafers. The billion-dollar launch.", "-3%", "+0Hz", 500),
    ("Almost nobody mentions the woven glass sitting quietly underneath it.", "-7%", "-6Hz", 800),
    ("And then... everything snapped.", "-11%", "-9Hz", 900),
    ("Orders spiked tenfold! Delivery timelines stretched past a year! And suddenly, the biggest tech giants on the planet were waiting in line behind a handful of furnaces in Fukushima!", "+7%", "+8Hz", 650),
    ("That is the invisible rule of modern technology.", "-5%", "-3Hz", 450),
    ("The bottleneck is rarely the headline. It's the quiet layer holding everything flat.", "-8%", "-6Hz", 0),
]

async def synth_one(text, rate, pitch, mp3):
    for attempt in range(4):
        try:
            comm = edge_tts.Communicate(text=text, voice="en-US-AndrewNeural", rate=rate, pitch=pitch, volume="+0%")
            await comm.save(str(mp3))
            if mp3.exists() and mp3.stat().st_size > 800:
                return
        except Exception:
            if attempt == 3:
                raise
            await asyncio.sleep(1.2 * (attempt + 1))

async def main():
    with tempfile.TemporaryDirectory() as td:
        tdir = Path(td)
        parts = []
        for idx, (text, rate, pitch, pause_ms) in enumerate(BEATS, 1):
            mp3 = tdir / f"b{idx}.mp3"
            wav = tdir / f"b{idx}.wav"
            await synth_one(text, rate, pitch, mp3)
            subprocess.run(
                [FFMPEG, "-y", "-i", str(mp3), "-ac", "1", "-ar", "24000", "-c:a", "pcm_s16le", str(wav)],
                check=True, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL
            )
            with wave.open(str(wav), "rb") as w:
                parts.append(w.readframes(w.getnframes()))
            if pause_ms > 0:
                parts.append(b"\x00\x00" * int(24000 * pause_ms / 1000))
        with wave.open(str(OUT_WAV), "wb") as w:
            w.setnchannels(1)
            w.setsampwidth(2)
            w.setframerate(24000)
            w.writeframes(b"".join(parts))
    with wave.open(str(OUT_WAV), "rb") as w:
        dur = w.getnframes() / w.getframerate()
    print(f"OK: {OUT_WAV} | {dur:.2f}s | {OUT_WAV.stat().st_size/1024:.1f} KB")

asyncio.run(main())
