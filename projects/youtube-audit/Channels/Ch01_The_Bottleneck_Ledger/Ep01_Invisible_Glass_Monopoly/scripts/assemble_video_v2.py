"""
Phase 2 v2 Video Assembler — The Bottleneck Ledger Ep 01 (Google Flow Upgraded Edition!)
Uses 26 photoreal Google Flow + glassmorphic SVG 1920x1080 beats, smooth Ken Burns drift,
crossfades, existing neural WordBoundary audio (-14 LUFS), soft mov_text + SRT captions.
"""
import json
import os
import shutil
import subprocess
from pathlib import Path

def find_tool(name: str) -> str:
    p = shutil.which(name)
    if p: return p
    local = Path(os.environ.get("LOCALAPPDATA", "")) / "Microsoft" / "WinGet" / "Packages"
    for m in local.glob(f"Gyan.FFmpeg*/**/bin/{name}.exe"):
        return str(m)
    raise FileNotFoundError(name)

FFMPEG = find_tool("ffmpeg")
FFPROBE = find_tool("ffprobe")

EP = Path(r"C:\Users\Madhu Sanjay\.gemini\antigravity\scratch\YouTube_Audit\Channels\Ch01_The_Bottleneck_Ledger\Ep01_Invisible_Glass_Monopoly")
SLIDES = EP / "assets" / "slides_v2"
AUDIO = EP / "audio"
OUT = EP / "output"
TMP = OUT / "tmp_v2"
TMP.mkdir(parents=True, exist_ok=True)

def dur(path: Path) -> float:
    return float(subprocess.check_output([
        FFPROBE, "-v", "error", "-show_entries", "format=duration",
        "-of", "default=noprint_wrappers=1:nokey=1", str(path)
    ], text=True).strip())

def main():
    narration = json.loads((EP / "script" / "narration.json").read_text(encoding="utf-8"))
    beat_map = json.loads((SLIDES / "beat_map.json").read_text(encoding="utf-8"))
    srt_path = OUT / "ep01_captions.srt"

    seg_files = []
    for sc in narration["scenes"]:
        sid = sc["id"]
        audio_path = AUDIO / f"{sid}.mp3"
        post_hold_s = sc.get("postHoldMs", 2000) / 1000.0
        total_s = dur(audio_path) + post_hold_s
        slide_names = beat_map[sid]
        per_slide_s = total_s / len(slide_names)

        slide_segs = []
        for idx, sname in enumerate(slide_names):
            spng = SLIDES / sname
            s_out = TMP / f"{sid}_v2_{idx}.mp4"
            frames = max(1, int(round(per_slide_s * 30)))
            fade_out_st = max(0.1, per_slide_s - 0.35)
            # Alternate subtle push-in / pull-out for genuine documentary camera motion!
            if idx % 2 == 0:
                z_expr = f"min(1.0+0.045*on/{frames},1.045)"
            else:
                z_expr = f"max(1.045-0.045*on/{frames},1.0)"
            vf = (
                f"scale=2048:1152,"
                f"zoompan=z='{z_expr}':x='iw/2-(iw/zoom/2)':y='ih/2-(ih/zoom/2)':d={frames}:s=1920x1080:fps=30,"
                f"fade=t=in:st=0:d=0.35,fade=t=out:st={fade_out_st:.2f}:d=0.35,format=yuv420p"
            )
            subprocess.check_call([
                FFMPEG, "-y", "-v", "warning",
                "-loop", "1", "-i", str(spng),
                "-t", f"{per_slide_s:.3f}",
                "-vf", vf,
                "-c:v", "libx264", "-preset", "veryfast", "-crf", "20", "-r", "30",
                "-an", str(s_out)
            ])
            slide_segs.append(s_out)

        clist = TMP / f"{sid}_v2_list.txt"
        clist.write_text("\n".join(f"file '{p.as_posix()}'" for p in slide_segs), encoding="utf-8")
        vid_only = TMP / f"{sid}_v2_vid.mp4"
        subprocess.check_call([FFMPEG, "-y", "-v", "warning", "-f", "concat", "-safe", "0", "-i", str(clist), "-c", "copy", str(vid_only)])

        seg_mux = TMP / f"{sid}_v2_final.mp4"
        subprocess.check_call([
            FFMPEG, "-y", "-v", "warning",
            "-i", str(vid_only), "-i", str(audio_path),
            "-af", f"apad=pad_dur={post_hold_s:.3f},aresample=48000",
            "-t", f"{total_s:.3f}",
            "-c:v", "copy", "-c:a", "aac", "-b:a", "192k", "-ac", "2",
            str(seg_mux)
        ])
        seg_files.append(seg_mux)
        print(f"[v2 SEG OK] {sid}: {total_s:.1f}s ({len(slide_names)} beats)")

    mlist = TMP / "all_v2.txt"
    mlist.write_text("\n".join(f"file '{p.as_posix()}'" for p in seg_files), encoding="utf-8")
    raw = TMP / "concat_v2_raw.mp4"
    subprocess.check_call([FFMPEG, "-y", "-v", "warning", "-f", "concat", "-safe", "0", "-i", str(mlist), "-c", "copy", str(raw)])

    final_mp4 = OUT / "The_Bottleneck_Ledger_Ep01_v2_Flow_1080p.mp4"
    subprocess.check_call([
        FFMPEG, "-y", "-v", "warning",
        "-i", str(raw), "-i", str(srt_path),
        "-map", "0:v", "-map", "0:a", "-map", "1:s",
        "-c:v", "copy",
        "-af", "loudnorm=I=-14:TP=-1.5:LRA=11",
        "-c:a", "aac", "-b:a", "192k", "-ar", "48000", "-ac", "2",
        "-c:s", "mov_text", "-metadata:s:s:0", "language=eng",
        "-movflags", "+faststart",
        str(final_mp4)
    ])

    probe = json.loads(subprocess.check_output([
        FFPROBE, "-v", "error", "-show_format", "-show_streams", "-of", "json", str(final_mp4)
    ], text=True))
    qa = {
        "file": str(final_mp4),
        "version": "v2_google_flow_upgraded",
        "size_mb": round(final_mp4.stat().st_size / (1024 * 1024), 2),
        "duration_sec": round(float(probe["format"]["duration"]), 2),
        "total_visual_beats": sum(len(v) for v in beat_map.values()),
        "streams": [
            {k: s.get(k) for k in ("codec_type", "codec_name", "width", "height", "r_frame_rate", "sample_rate", "channels")}
            for s in probe["streams"]
        ],
    }
    (OUT / "qa_report_v2_flow.json").write_text(json.dumps(qa, indent=2), encoding="utf-8")
    print("=== v2 MASTER RENDER COMPLETE ===")
    print(json.dumps(qa, indent=2))

if __name__ == "__main__":
    main()
