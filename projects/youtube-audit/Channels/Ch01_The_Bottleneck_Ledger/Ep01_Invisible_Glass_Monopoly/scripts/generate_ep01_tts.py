"""
Generate neural voiceover MP3s + exact WordBoundary timestamps for The Bottleneck Ledger Ep 01.
Splits each chapter into sentence chunks (~110 words) for zero websocket drops, retries on transient
disconnects, concatenates via FFmpeg (or raw MP3 fallback), and offsets WordBoundary timestamps cleanly.
"""
import asyncio
import json
import os
import re
import shutil
import subprocess
from pathlib import Path
import edge_tts

EP = Path(r"C:\Users\Madhu Sanjay\.gemini\antigravity\scratch\YouTube_Audit\Channels\Ch01_The_Bottleneck_Ledger\Ep01_Invisible_Glass_Monopoly")
AUDIO_DIR = EP / "audio"
CHUNK_DIR = AUDIO_DIR / "chunks"
AUDIO_DIR.mkdir(parents=True, exist_ok=True)
CHUNK_DIR.mkdir(parents=True, exist_ok=True)

VOICE = "en-US-ChristopherNeural"
RATE = "-4%"

def find_tool(name: str) -> str | None:
    p = shutil.which(name)
    if p:
        return p
    # Check winget Gyan.FFmpeg install path directly
    local = Path(os.environ.get("LOCALAPPDATA", "")) / "Microsoft" / "WinGet" / "Packages"
    if local.exists():
        matches = list(local.glob(f"Gyan.FFmpeg*/**/bin/{name}.exe"))
        if matches:
            return str(matches[0])
    return None

FFMPEG = find_tool("ffmpeg")
FFPROBE = find_tool("ffprobe")

def chunk_text(text: str, max_words: int = 110) -> list[str]:
    sentences = re.split(r'(?<=[.!?])\s+', text.strip())
    chunks, buf, count = [], [], 0
    for s in sentences:
        wc = len(s.split())
        if buf and count + wc > max_words:
            chunks.append(" ".join(buf))
            buf, count = [s], wc
        else:
            buf.append(s)
            count += wc
    if buf:
        chunks.append(" ".join(buf))
    return chunks

def probe_ms(path: Path) -> float:
    if not FFPROBE:
        return 0.0
    out = subprocess.check_output([
        FFPROBE, "-v", "error", "-show_entries", "format=duration",
        "-of", "default=noprint_wrappers=1:nokey=1", str(path)
    ], text=True).strip()
    return float(out) * 1000.0

async def synth_chunk(text: str, out_mp3: Path, voice: str, rate: str, retries: int = 4):
    last_err = None
    for attempt in range(1, retries + 1):
        try:
            comm = edge_tts.Communicate(text=text, voice=voice, rate=rate, boundary="WordBoundary")
            words = []
            with open(out_mp3, "wb") as f:
                async for ch in comm.stream():
                    if ch["type"] == "audio":
                        f.write(ch["data"])
                    elif ch["type"] == "WordBoundary":
                        st = ch["offset"] / 10_000.0
                        du = ch["duration"] / 10_000.0
                        words.append({"text": ch["text"], "startMs": st, "endMs": st + du})
            if out_mp3.stat().st_size > 1000 and words:
                return words
            raise RuntimeError("Empty audio or zero word boundaries")
        except Exception as e:
            last_err = e
            print(f"  [retry {attempt}/{retries}] {out_mp3.name}: {type(e).__name__}: {e}")
            await asyncio.sleep(1.5 * attempt)
    raise last_err

async def synth_scene(scene):
    sid = scene["id"]
    chunks = chunk_text(scene["text"], max_words=110)
    all_words = []
    chunk_files = []
    offset_ms = 0.0

    for idx, ctext in enumerate(chunks):
        cfile = CHUNK_DIR / f"{sid}_c{idx:02d}.mp3"
        words = await synth_chunk(ctext, cfile, VOICE, RATE)
        for w in words:
            all_words.append({
                "text": w["text"],
                "startMs": round(offset_ms + w["startMs"], 1),
                "endMs": round(offset_ms + w["endMs"], 1),
            })
        dur_ms = probe_ms(cfile)
        if dur_ms <= 0:
            dur_ms = (words[-1]["endMs"] + 250.0) if words else 0.0
        offset_ms += dur_ms
        chunk_files.append(cfile)

    mp3_path = AUDIO_DIR / f"{sid}.mp3"
    if FFMPEG and len(chunk_files) > 1:
        lst = CHUNK_DIR / f"{sid}_list.txt"
        lst.write_text("\n".join(f"file '{p.as_posix()}'" for p in chunk_files), encoding="utf-8")
        subprocess.check_call([
            FFMPEG, "-y", "-v", "warning", "-f", "concat", "-safe", "0",
            "-i", str(lst), "-c", "copy", str(mp3_path)
        ])
    elif len(chunk_files) == 1:
        shutil.copy2(chunk_files[0], mp3_path)
    else:
        with open(mp3_path, "wb") as out_f:
            for p in chunk_files:
                out_f.write(p.read_bytes())

    final_dur_ms = probe_ms(mp3_path) or offset_ms
    print(f"[TTS OK] {sid}: {final_dur_ms/1000.0:.1f}s | {len(all_words)} words | {len(chunks)} chunks | {mp3_path.stat().st_size/1024:.1f} KB")
    return {
        "id": sid,
        "chapter": scene["chapter"],
        "title": scene["title"],
        "audioFile": f"{sid}.mp3",
        "durationMs": round(final_dur_ms, 1),
        "sizeBytes": mp3_path.stat().st_size,
        "wordCount": len(all_words),
        "lastWordEndMs": all_words[-1]["endMs"] if all_words else 0.0,
        "words": all_words,
    }

async def main():
    print(f"FFmpeg: {FFMPEG or 'NOT FOUND'} | FFprobe: {FFPROBE or 'NOT FOUND'}")
    narration = json.loads((EP / "script" / "narration.json").read_text(encoding="utf-8"))
    results = []
    for sc in narration["scenes"]:
        results.append(await synth_scene(sc))
    total_words = sum(r["wordCount"] for r in results)
    total_min = sum(r["durationMs"] for r in results) / 60000.0
    manifest = {
        "channel": narration["channel"],
        "episode": narration["episode"],
        "title": narration["title"],
        "voice": VOICE,
        "rate": RATE,
        "totalWords": total_words,
        "totalDurationMinutes": round(total_min, 2),
        "scenes": results,
    }
    (AUDIO_DIR / "sync-manifest.json").write_text(json.dumps(manifest, indent=2), encoding="utf-8")
    print(f"=== TTS COMPLETE: {total_words} words | {total_min:.2f} min exact audio ===")

if __name__ == "__main__":
    asyncio.run(main())
