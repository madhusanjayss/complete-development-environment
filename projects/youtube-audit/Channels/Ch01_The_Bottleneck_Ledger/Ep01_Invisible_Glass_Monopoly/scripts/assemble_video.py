"""
Phase 2 Video Assembler — The Bottleneck Ledger Ep 01
Combines:
  - Per-scene neural MP3 narration (audio/s01.mp3 .. s10.mp3) + WordBoundary sync-manifest.json
  - Crisp 1920x1080 Full HD editorial vector slides (assets/slides/*.png)
  - Smooth Ken Burns slow push-in + clean crossfades between slides
  - Loudness-normalized audio (-14 LUFS target, stereo 48kHz AAC)
  - Embedded + standalone SRT captions synced directly to WordBoundary timestamps
  - Dynamic YouTube chapter timestamps file matching exact rendered MP4 timings
  - Automatic ffprobe QA report
"""
import json
import os
import shutil
import subprocess
import sys
from pathlib import Path

def find_tool(name: str) -> str:
    p = shutil.which(name)
    if p:
        return p
    local = Path(os.environ.get("LOCALAPPDATA", "")) / "Microsoft" / "WinGet" / "Packages"
    if local.exists():
        matches = list(local.glob(f"Gyan.FFmpeg*/**/bin/{name}.exe"))
        if matches:
            return str(matches[0])
    raise FileNotFoundError(f"Tool not found: {name}")

FFMPEG = find_tool("ffmpeg")
FFPROBE = find_tool("ffprobe")

EP = Path(r"C:\Users\Madhu Sanjay\.gemini\antigravity\scratch\YouTube_Audit\Channels\Ch01_The_Bottleneck_Ledger\Ep01_Invisible_Glass_Monopoly")
SLIDES = EP / "assets" / "slides"
AUDIO = EP / "audio"
OUT = EP / "output"
TMP = OUT / "tmp_segments"
OUT.mkdir(parents=True, exist_ok=True)
TMP.mkdir(parents=True, exist_ok=True)

SLIDE_MAP = {
    "s01": ["s01_a.png", "s01_b.png"],
    "s02": ["s02_a.png", "s02_b.png"],
    "s03": ["s03_a.png", "s03_b.png"],
    "s04": ["s04_a.png", "s04_b.png"],
    "s05": ["s05_a.png"],
    "s06": ["s06_a.png"],
    "s07": ["s07_a.png"],
    "s08": ["s08_a.png", "s08_b.png"],
    "s09": ["s09_a.png"],
    "s10": ["s10_a.png"],
}

def fmt_srt_time(ms: float) -> str:
    ms = max(0, int(round(ms)))
    h = ms // 3_600_000; ms %= 3_600_000
    m = ms // 60_000; ms %= 60_000
    s = ms // 1_000; ms %= 1_000
    return f"{h:02d}:{m:02d}:{s:02d},{ms:03d}"

def fmt_yt_time(sec: float) -> str:
    sec = max(0, int(sec))
    m, s = divmod(sec, 60)
    h, m = divmod(m, 60)
    return f"{h:d}:{m:02d}:{s:02d}" if h else f"{m:02d}:{s:02d}"

def ffprobe_duration(path: Path) -> float:
    out = subprocess.check_output([
        FFPROBE, "-v", "error", "-show_entries", "format=duration",
        "-of", "default=noprint_wrappers=1:nokey=1", str(path)
    ], text=True).strip()
    return float(out)

def main():
    narration = json.loads((EP / "script" / "narration.json").read_text(encoding="utf-8"))
    manifest = json.loads((AUDIO / "sync-manifest.json").read_text(encoding="utf-8"))
    scenes_meta = {s["id"]: s for s in manifest["scenes"]}

    # 1. Build standalone SRT synced to exact WordBoundary timestamps
    srt_lines = []
    cue_idx = 1
    yt_chapters = []
    running_ms = 0.0
    seg_files = []

    for sc in narration["scenes"]:
        sid = sc["id"]
        audio_path = AUDIO / f"{sid}.mp3"
        if not audio_path.exists():
            raise FileNotFoundError(f"Missing audio file: {audio_path}")
        dur_s = ffprobe_duration(audio_path)
        post_hold_s = sc.get("postHoldMs", 2000) / 1000.0
        total_s = dur_s + post_hold_s
        yt_chapters.append(f"{fmt_yt_time(running_ms / 1000.0)} Chapter {sc['chapter']} — {sc['title']}")

        # Group WordBoundary tokens into readable ~8-11 word caption cues
        words = scenes_meta.get(sid, {}).get("words", [])
        if words:
            chunk = []
            for w in words:
                chunk.append(w)
                if len(chunk) >= 10 or w["text"].endswith((".", "?", "!", ":")):
                    st = running_ms + chunk[0]["startMs"]
                    en = running_ms + max(chunk[-1]["endMs"], chunk[-1]["startMs"] + 250)
                    txt = " ".join(x["text"] for x in chunk)
                    srt_lines.append(f"{cue_idx}\n{fmt_srt_time(st)} --> {fmt_srt_time(en)}\n{txt}\n")
                    cue_idx += 1
                    chunk = []
            if chunk:
                st = running_ms + chunk[0]["startMs"]
                en = running_ms + max(chunk[-1]["endMs"], chunk[-1]["startMs"] + 250)
                txt = " ".join(x["text"] for x in chunk)
                srt_lines.append(f"{cue_idx}\n{fmt_srt_time(st)} --> {fmt_srt_time(en)}\n{txt}\n")
                cue_idx += 1

        # 2. Render per-scene video segment with crisp static->gentle zoompan + padded silence hold
        slide_names = SLIDE_MAP[sid]
        per_slide_s = total_s / len(slide_names)
        slide_segs = []
        for idx, sname in enumerate(slide_names):
            spng = SLIDES / sname
            s_out = TMP / f"{sid}_part{idx}.mp4"
            frames = max(1, int(round(per_slide_s * 30)))
            fade_out_st = max(0.1, per_slide_s - 0.35)
            # Subtle ultra-clean documentary drift (1.00 -> 1.035) at 1920x1080 30fps
            vf = (
                f"scale=2016:1134,"
                f"zoompan=z='min(1.0+0.035*on/{frames},1.035)':x='iw/2-(iw/zoom/2)':y='ih/2-(ih/zoom/2)':d={frames}:s=1920x1080:fps=30,"
                f"fade=t=in:st=0:d=0.35,fade=t=out:st={fade_out_st:.2f}:d=0.35,format=yuv420p"
            )
            subprocess.check_call([
                FFMPEG, "-y", "-v", "warning",
                "-loop", "1", "-i", str(spng),
                "-t", f"{per_slide_s:.3f}",
                "-vf", vf,
                "-c:v", "libx264", "-preset", "veryfast", "-crf", "21", "-r", "30",
                "-an", str(s_out)
            ])
            slide_segs.append(s_out)

        # Concat slide parts if >1
        if len(slide_segs) > 1:
            clist = TMP / f"{sid}_slides.txt"
            clist.write_text("\n".join(f"file '{p.as_posix()}'" for p in slide_segs), encoding="utf-8")
            vid_only = TMP / f"{sid}_vid.mp4"
            subprocess.check_call([
                FFMPEG, "-y", "-v", "warning", "-f", "concat", "-safe", "0",
                "-i", str(clist), "-c", "copy", str(vid_only)
            ])
        else:
            vid_only = slide_segs[0]

        # Mux with normalized narration audio + trailing silence hold
        seg_mux = TMP / f"{sid}_final.mp4"
        subprocess.check_call([
            FFMPEG, "-y", "-v", "warning",
            "-i", str(vid_only),
            "-i", str(audio_path),
            "-af", f"apad=pad_dur={post_hold_s:.3f},aresample=48000",
            "-t", f"{total_s:.3f}",
            "-c:v", "copy",
            "-c:a", "aac", "-b:a", "192k", "-ac", "2",
            str(seg_mux)
        ])
        seg_files.append(seg_mux)
        running_ms += total_s * 1000.0
        print(f"[SEG OK] {sid}: {total_s:.1f}s ({len(slide_names)} slides)")

    # Write SRT & Chapters
    srt_path = OUT / "ep01_captions.srt"
    srt_path.write_text("\n".join(srt_lines), encoding="utf-8")
    chapters_path = OUT / "ep01_youtube_chapters.txt"
    chapters_path.write_text("\n".join(yt_chapters) + "\n", encoding="utf-8")

    # 3. Concat all chapters into master 1080p MP4 with loudnorm pass + mov_text soft subtitles
    master_list = TMP / "all_segments.txt"
    master_list.write_text("\n".join(f"file '{p.as_posix()}'" for p in seg_files), encoding="utf-8")
    raw_master = TMP / "ep01_concat_raw.mp4"
    subprocess.check_call([
        FFMPEG, "-y", "-v", "warning", "-f", "concat", "-safe", "0",
        "-i", str(master_list), "-c", "copy", str(raw_master)
    ])

    final_mp4 = OUT / "The_Bottleneck_Ledger_Ep01_1080p.mp4"
    subprocess.check_call([
        FFMPEG, "-y", "-v", "warning",
        "-i", str(raw_master),
        "-i", str(srt_path),
        "-map", "0:v", "-map", "0:a", "-map", "1:s",
        "-c:v", "copy",
        "-af", "loudnorm=I=-14:TP=-1.5:LRA=11",
        "-c:a", "aac", "-b:a", "192k", "-ar", "48000", "-ac", "2",
        "-c:s", "mov_text", "-metadata:s:s:0", "language=eng",
        "-movflags", "+faststart",
        str(final_mp4)
    ])

    # 4. Run ffprobe QA report
    probe_json = subprocess.check_output([
        FFPROBE, "-v", "error", "-show_format", "-show_streams", "-of", "json", str(final_mp4)
    ], text=True)
    probe = json.loads(probe_json)
    size_mb = final_mp4.stat().st_size / (1024 * 1024)
    dur_total = float(probe["format"]["duration"])
    qa = {
        "file": str(final_mp4),
        "size_mb": round(size_mb, 2),
        "duration_sec": round(dur_total, 2),
        "duration_mmss": fmt_yt_time(dur_total),
        "streams": [
            {
                "codec_type": s.get("codec_type"),
                "codec_name": s.get("codec_name"),
                "width": s.get("width"),
                "height": s.get("height"),
                "r_frame_rate": s.get("r_frame_rate"),
                "sample_rate": s.get("sample_rate"),
                "channels": s.get("channels"),
            }
            for s in probe["streams"]
        ],
        "captions_srt": str(srt_path),
        "chapters_file": str(chapters_path),
        "chapter_count": len(yt_chapters),
        "cue_count": cue_idx - 1,
    }
    (OUT / "qa_report.json").write_text(json.dumps(qa, indent=2), encoding="utf-8")
    print(f"=== MASTER RENDER COMPLETE ===")
    print(json.dumps(qa, indent=2))

if __name__ == "__main__":
    main()
