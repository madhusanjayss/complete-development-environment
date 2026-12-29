#!/usr/bin/env python3
"""
Free Neural Voice + Exact Word-Timestamp Generator for educational-animation-skill (v2.0)
Uses Microsoft Edge free neural TTS via `edge-tts` (7.x+) with `boundary="WordBoundary"`.

Install:
    pip install -U edge-tts

Run:
    python scripts/generate_voice_sync.py narration.json --out audio
"""

import argparse
import asyncio
import json
import re
from pathlib import Path
import edge_tts

TICKS_PER_MS = 10_000  # edge-tts emits 100-nanosecond ticks (10,000 ticks = 1 ms)


def normalize_token(word: str) -> str:
    return re.sub(r"[^a-zA-Z0-9\u0B80-\u0BFF]+", "", word).lower()


async def synthesize_scene(
    scene_id: str,
    text: str,
    voice: str,
    rate: str,
    pitch: str,
    out_mp3: Path,
    max_retries: int = 3,
) -> dict:
    """Generates MP3 audio and collects exact word-level timestamps in ms."""
    last_err = None
    for attempt in range(1, max_retries + 1):
        try:
            communicate = edge_tts.Communicate(
                text=text,
                voice=voice,
                rate=rate,
                pitch=pitch,
                boundary="WordBoundary",  # Required in edge-tts 7.x+ for per-word timing
            )

            audio_chunks = bytearray()
            words = []

            async for chunk in communicate.stream():
                ctype = chunk.get("type")
                if ctype == "audio":
                    audio_chunks.extend(chunk["data"])
                elif ctype == "WordBoundary":
                    start_ms = round(chunk["offset"] / TICKS_PER_MS, 2)
                    dur_ms = round(chunk["duration"] / TICKS_PER_MS, 2)
                    raw_word = chunk["text"]
                    words.append({
                        "word": raw_word,
                        "norm": normalize_token(raw_word),
                        "startMs": start_ms,
                        "endMs": round(start_ms + dur_ms, 2),
                    })

            if not audio_chunks:
                raise RuntimeError(f"No audio bytes received for scene '{scene_id}'.")

            out_mp3.write_bytes(bytes(audio_chunks))
            speech_end_ms = words[-1]["endMs"] if words else 0.0

            return {
                "id": scene_id,
                "audioFile": f"audio/{out_mp3.name}",
                "text": text,
                "speechDurationMs": speech_end_ms,
                "words": words,
            }

        except Exception as exc:
            last_err = exc
            wait_s = attempt * 1.5
            print(f"[retry {attempt}/{max_retries}] {scene_id}: {exc} — waiting {wait_s}s...")
            await asyncio.sleep(wait_s)

    raise RuntimeError(f"Failed to synthesize '{scene_id}' after {max_retries} attempts: {last_err}")


async def build_manifest(narration_path: Path, out_dir: Path) -> None:
    spec = json.loads(narration_path.read_text(encoding="utf-8"))
    voice = spec.get("voice", "en-US-AndrewMultilingualNeural")
    rate = spec.get("rate", "-4%")
    pitch = spec.get("pitch", "+0Hz")

    out_dir.mkdir(parents=True, exist_ok=True)
    manifest = {
        "project": spec.get("project", "educational-animation"),
        "voice": voice,
        "rate": rate,
        "scenes": {},
    }

    for scene in spec["scenes"]:
        sid = scene["id"]
        text = scene["text"].strip()
        post_hold_ms = int(scene.get("postHoldMs", 1800))
        mp3_path = out_dir / f"{sid}.mp3"

        print(f"Synthesizing {sid} ({voice})...")
        result = await synthesize_scene(sid, text, voice, rate, pitch, mp3_path)
        result["postHoldMs"] = post_hold_ms
        result["totalDurationMs"] = round(result["speechDurationMs"] + post_hold_ms, 2)
        manifest["scenes"][sid] = result
        print(f"  -> {mp3_path.name}: {len(result['words'])} word timestamps ({result['speechDurationMs']/1000:.2f}s)")

    manifest_path = out_dir / "sync-manifest.json"
    manifest_path.write_text(json.dumps(manifest, indent=2, ensure_ascii=False), encoding="utf-8")
    print(f"\nSaved word-timestamp manifest -> {manifest_path}")


def main() -> None:
    parser = argparse.ArgumentParser(description="Generate free edge-tts MP3 + word timestamps.")
    parser.add_argument("narration_json", type=Path, help="Path to narration.json")
    parser.add_argument("--out", type=Path, default=Path("audio"), help="Output directory for MP3s & manifest")
    args = parser.parse_args()
    asyncio.run(build_manifest(args.narration_json, args.out))


if __name__ == "__main__":
    main()
