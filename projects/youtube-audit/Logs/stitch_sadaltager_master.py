import os, shutil, subprocess, wave
from pathlib import Path

OUT_DIR = Path(r"C:\Users\Madhu Sanjay\.gemini\antigravity\scratch\YouTube_Audit\Channels\Ch01_The_Bottleneck_Ledger\Ep01_Invisible_Glass_Monopoly\script_v3_sadaltager\audio_sadaltager_v4")
MASTER_WAV = OUT_DIR / "Ep01_Sadaltager_Master_21min.wav"
MASTER_MP3 = OUT_DIR / "Ep01_Sadaltager_Master_21min_norm.mp3"

def find_ffmpeg():
    p = shutil.which("ffmpeg")
    if p: return p
    local = Path(os.environ.get("LOCALAPPDATA", "")) / "Microsoft" / "WinGet" / "Packages"
    for m in local.glob("Gyan.FFmpeg*/**/bin/ffmpeg.exe"):
        return str(m)
    raise FileNotFoundError("ffmpeg")

FFMPEG = find_ffmpeg()
GAP_FRAMES = b"\x00\x00" * int(24000 * 0.65)  # 650ms clean breath between chapters

with wave.open(str(MASTER_WAV), "wb") as out:
    out.setnchannels(1)
    out.setsampwidth(2)
    out.setframerate(24000)
    for i in range(1, 10):
        f = OUT_DIR / f"chunk_{i:02d}_sadaltager.wav"
        with wave.open(str(f), "rb") as w:
            assert w.getframerate() == 24000 and w.getnchannels() == 1 and w.getsampwidth() == 2, f"Mismatch on {f}"
            out.writeframes(w.readframes(w.getnframes()))
        if i < 9:
            out.writeframes(GAP_FRAMES)

with wave.open(str(MASTER_WAV), "rb") as w:
    dur = w.getnframes() / w.getframerate()
print(f"MASTER_WAV_OK dur={dur:.2f}s ({dur/60:.2f} min) size={MASTER_WAV.stat().st_size/1024/1024:.2f} MB")

# Normalize gently to YouTube standard -14 LUFS, export 192k MP3 for Telegram/preview (< 50 MB)
subprocess.run([
    FFMPEG, "-y", "-i", str(MASTER_WAV),
    "-af", "loudnorm=I=-14:TP=-1.5:LRA=11",
    "-ar", "48000", "-ac", "1", "-c:a", "libmp3lame", "-b:a", "192k",
    str(MASTER_MP3)
], check=True, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
print(f"MASTER_MP3_OK size={MASTER_MP3.stat().st_size/1024/1024:.2f} MB")
