"""
Round 1 Voice Audition Generator — 8 verified Male English neural voices
Identical verbatim 7-section script (~100-115s raw WAV, 24kHz PCM, ZERO music/SFX/EQ/compression).
"""
import asyncio
import json
import os
import shutil
import subprocess
from pathlib import Path
import edge_tts

ROOT = Path(r"C:\Users\Madhu Sanjay\.gemini\antigravity\scratch\YouTube_Audit\channel-voice-selection")
OUT_DIR = ROOT / "audio_samples" / "round_1"
PROF_DIR = ROOT / "candidate_profiles"
OUT_DIR.mkdir(parents=True, exist_ok=True)
PROF_DIR.mkdir(parents=True, exist_ok=True)

def find_ffmpeg(name="ffmpeg"):
    p = shutil.which(name)
    if p: return p
    local = Path(os.environ.get("LOCALAPPDATA", "")) / "Microsoft" / "WinGet" / "Packages"
    for m in local.glob(f"Gyan.FFmpeg*/**/bin/{name}.exe"):
        return str(m)
    raise FileNotFoundError(name)

FFMPEG = find_ffmpeg("ffmpeg")
FFPROBE = find_ffmpeg("ffprobe")

# Exact verbatim Round 1 script from VOICE_AUDITION_MASTER_SCRIPT.md
SECTIONS = [
    ("01_intro", "Have you ever wondered why some of the most important discoveries in human history happened completely by accident? Sometimes, the greatest breakthroughs don't begin with a brilliant plan. They begin with a simple mistake, a late-night curiosity, or a machine that wasn't supposed to work that way.", 600),
    ("02_curiosity", "But there's something unusual about this particular discovery. The engineers in that quiet laboratory had no idea that what they were about to uncover would change every rule they had relied on for decades.", 650),
    ("03_suspense", "Then, suddenly... everything stopped. The gauges froze. The room went completely silent. Nobody moved. And what appeared on that amber screen was something none of them had ever expected to see.", 700),
    ("04_excitement", "Here's where the story becomes unbelievable! Against every calculation in the textbook, the results were ten times cleaner than anyone had predicted. In a single afternoon, an impossible theory had just become undeniable fact!", 600),
    ("05_serious", "To understand why this matters, we need to look beyond the headline itself. We need to examine the underlying mechanism, the fragile supply chains, the hard physical constraints, and the long-term consequences that followed across an entire global industry.", 650),
    ("06_emotional", "Imagine spending your entire career believing a problem was permanently solved, only to realize that every assumption you built upon was incomplete. For the people who live through a moment like that, it changes more than their work. It changes the way they see the world.", 700),
    ("07_conclusion", "And that is the extraordinary part of this story. What began as a tiny, almost invisible anomaly eventually became a discovery that nobody could ignore.", 0),
]

CANDIDATES = [
    {"slot": "A", "name": "Christopher", "voice_id": "en-US-ChristopherNeural", "locale": "en-US", "gender": "Male", "archetype": "Deep / Authority Cinematic", "metadata": "News, Novel | Reliable, Authority"},
    {"slot": "B", "name": "Andrew", "voice_id": "en-US-AndrewNeural", "locale": "en-US", "gender": "Male", "archetype": "Warm Documentary Narrator", "metadata": "Conversation, Copilot | Warm, Confident, Authentic, Honest"},
    {"slot": "C", "name": "Brian", "voice_id": "en-US-BrianNeural", "locale": "en-US", "gender": "Male", "archetype": "Natural Conversational Narrator", "metadata": "Conversation, Copilot | Approachable, Casual, Sincere"},
    {"slot": "D", "name": "Roger", "voice_id": "en-US-RogerNeural", "locale": "en-US", "gender": "Male", "archetype": "Energetic Storyteller", "metadata": "News, Novel | Lively"},
    {"slot": "E", "name": "Steffan", "voice_id": "en-US-SteffanNeural", "locale": "en-US", "gender": "Male", "archetype": "Mature Authoritative Narrator", "metadata": "News, Novel | Rational"},
    {"slot": "F", "name": "Guy", "voice_id": "en-US-GuyNeural", "locale": "en-US", "gender": "Male", "archetype": "Balanced Passionate Storyteller", "metadata": "News, Novel | Passion"},
    {"slot": "G", "name": "Eric", "voice_id": "en-US-EricNeural", "locale": "en-US", "gender": "Male", "archetype": "Crisp Rational Narrator", "metadata": "News, Novel | Rational"},
    {"slot": "H", "name": "Oliver", "voice_id": "en-GB-OliverNeural", "locale": "en-GB", "gender": "Male", "archetype": "British Documentary Narrator", "metadata": "General | Friendly, Positive"},
]

async def synth_to_mp3(text: str, voice_id: str, out_mp3: Path, retries: int = 4):
    last_err = None
    for a in range(1, retries + 1):
        try:
            comm = edge_tts.Communicate(text=text, voice=voice_id, rate="-2%")
            await comm.save(str(out_mp3))
            if out_mp3.stat().st_size > 1000:
                return
            raise RuntimeError("Empty audio")
        except Exception as e:
            last_err = e
            print(f"  [retry {a}/{retries}] {voice_id}: {e}")
            await asyncio.sleep(1.5 * a)
    raise last_err

def make_silence_wav(ms: int, out_wav: Path):
    subprocess.check_call([
        FFMPEG, "-y", "-v", "error",
        "-f", "lavfi", "-i", "anullsrc=r=24000:cl=mono",
        "-t", f"{ms/1000.0:.3f}", "-c:a", "pcm_s16le", str(out_wav)
    ])

async def generate_candidate(c):
    slot = c["slot"]
    cname = c["name"].lower()
    final_wav = OUT_DIR / f"voice_{slot}_{cname}.wav"
    if final_wav.exists() and final_wav.stat().st_size > 50000:
        print(f"[SKIP] {final_wav.name} already exists")
        return
    tmp = OUT_DIR / f"_tmp_{slot}"
    tmp.mkdir(parents=True, exist_ok=True)
    parts = []
    for sec_id, text, pause_ms in SECTIONS:
        mp3 = tmp / f"{sec_id}.mp3"
        wav = tmp / f"{sec_id}.wav"
        await synth_to_mp3(text, c["voice_id"], mp3)
        # Pure format conversion to raw PCM WAV — ZERO EQ, ZERO compression, ZERO FX!
        subprocess.check_call([
            FFMPEG, "-y", "-v", "error", "-i", str(mp3),
            "-ar", "24000", "-ac", "1", "-c:a", "pcm_s16le", str(wav)
        ])
        parts.append(wav)
        if pause_ms > 0:
            sil = tmp / f"{sec_id}_pause.wav"
            make_silence_wav(pause_ms, sil)
            parts.append(sil)

    lst = tmp / "concat.txt"
    lst.write_text("\n".join(f"file '{p.as_posix()}'" for p in parts), encoding="utf-8")
    subprocess.check_call([
        FFMPEG, "-y", "-v", "error", "-f", "concat", "-safe", "0",
        "-i", str(lst), "-c", "copy", str(final_wav)
    ])
    shutil.rmtree(tmp, ignore_errors=True)

    dur_s = float(subprocess.check_output([
        FFPROBE, "-v", "error", "-show_entries", "format=duration",
        "-of", "default=noprint_wrappers=1:nokey=1", str(final_wav)
    ], text=True).strip())
    sz_mb = final_wav.stat().st_size / (1024 * 1024)
    profile = {
        **c,
        "engine": "edge-tts 7.4.3 (Microsoft Neural TTS — Free Fallback while AI Studio requires paid API key)",
        "rate": "-2%",
        "audio_format": "WAV PCM 24kHz mono 16-bit (raw, zero EQ/compression/music)",
        "round1_file": str(final_wav),
        "round1_duration_sec": round(dur_s, 2),
        "round1_size_mb": round(sz_mb, 2),
    }
    (PROF_DIR / f"voice_{slot}_{cname}.json").write_text(json.dumps(profile, indent=2), encoding="utf-8")
    print(f"[R1 OK] voice_{slot}_{cname}.wav | {dur_s:.1f}s | {sz_mb:.2f} MB | {c['voice_id']}")

async def main():
    for c in CANDIDATES:
        await generate_candidate(c)
    print("=== ROUND 1 GENERATION COMPLETE (8 / 8 MALE CANDIDATES) ===")

if __name__ == "__main__":
    asyncio.run(main())
