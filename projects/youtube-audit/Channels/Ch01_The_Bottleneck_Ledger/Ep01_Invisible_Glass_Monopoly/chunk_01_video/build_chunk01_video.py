import json, os, shutil, subprocess, tempfile
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path

EP_DIR = Path(r"C:\Users\Madhu Sanjay\.gemini\antigravity\scratch\YouTube_Audit\Channels\Ch01_The_Bottleneck_Ledger\Ep01_Invisible_Glass_Monopoly")
BASE = EP_DIR / "chunk_01_video"
BLUR_DIR = BASE / "images_blurred"
SEG_DIR = BASE / "segments"
SEG_DIR.mkdir(parents=True, exist_ok=True)
AUDIO = EP_DIR / "script_v3_sadaltager" / "audio_sadaltager_v4" / "chunk_01_sadaltager.wav"
OUT_1080 = BASE / "Ep01_Chunk01_Sadaltager_1080p.mp4"
OUT_TG = BASE / "Ep01_Chunk01_Sadaltager_720p_TG.mp4"
SRT_PATH = BASE / "Ep01_Chunk01_captions.srt"

def find_tool(name):
    p = shutil.which(name)
    if p: return p
    local = Path(os.environ.get("LOCALAPPDATA", "")) / "Microsoft" / "WinGet" / "Packages"
    for m in local.glob(f"Gyan.FFmpeg*/**/bin/{name}.exe"):
        return str(m)
    raise FileNotFoundError(name)

FFMPEG = find_tool("ffmpeg")
FFPROBE = find_tool("ffprobe")
FONT = "C\\:/Windows/Fonts/segoeui.ttf"
FONT_BOLD = "C\\:/Windows/Fonts/segoeuib.ttf"

def get_duration(p: Path) -> float:
    return float(subprocess.check_output([
        FFPROBE, "-v", "error", "-show_entries", "format=duration",
        "-of", "default=noprint_wrappers=1:nokey=1", str(p)
    ], text=True).strip())

# SRT cues aligned directly to our verified listening timestamps of chunk_01_sadaltager.wav (131.49s)
SRT_CUES = [
    ("00:00:00,000", "00:00:11,200", "Okay... but seriously, when people talk about what's slowing down AI, have you ever noticed they point at the exact same three suspects?"),
    ("00:00:11,200", "00:00:22,500", "Nvidia's chips. TSMC's nanometer fabs in Taiwan. And giant power grids struggling to feed gigawatt data centers."),
    ("00:00:22,500", "00:00:35,000", "Fair enough! Those bottlenecks are very real. You can photograph a chip fab from orbit. You can hear a transformer hum. You can track GPU shipments on an earnings call."),
    ("00:00:35,000", "00:00:54,000", "Yet sitting right underneath every multi-million-dollar server rack—woven inside the dark board that holds the silicon flat, and stretched for thousands of miles between every cluster—is something far older. And way quieter."),
    ("00:00:54,000", "00:01:01,500", "Glass. Not the glass in your windows. Definitely not the screen you're watching this on."),
    ("00:01:01,500", "00:01:18,000", "We're talking about two wildly specialized forms of engineered glass. The first is a paper-thin woven cloth spun from silica and alumina in Fukushima Prefecture, Japan, by a former silk-spinning company called Nittobo."),
    ("00:01:18,000", "00:01:29,000", "By industry estimates, roughly ninety percent of the global market for the exact fiberglass stopping modern AI chips from warping apart runs through them."),
    ("00:01:29,000", "00:01:38,500", "And the second? Optical glass so freakishly pure that a laser pulse travels for kilometers inside it without vanishing!"),
    ("00:01:38,500", "00:01:52,500", "That world has been anchored since 1970 by Corning—who signed a multiyear deal worth up to six billion dollars with Meta in January 2026 just to keep its AI clusters talking!"),
    ("00:01:52,500", "00:02:05,000", "And right when engineers thought solid glass had hit the hard wall of physics, they started pulling tubes filled with empty air instead—cutting signal delay by roughly a third!"),
    ("00:02:05,000", "00:02:11,490", "Today, we're tracing the invisible glass monopoly inside every AI data center."),
]

def write_srt():
    lines = []
    for i, (s, e, txt) in enumerate(SRT_CUES, 1):
        lines += [str(i), f"{s} --> {e}", txt, ""]
    SRT_PATH.write_text("\n".join(lines), encoding="utf-8")

def render_shot(args):
    idx, img_path, dur_s, frames, motion = args
    seg_mp4 = SEG_DIR / f"seg_{idx:03d}.mp4"
    # Pre-scale to 2240x1260 so subtle Ken Burns zoom/pan stays razor crisp at 1920x1080!
    if motion == 0:  # gentle push-in
        z_expr = f"1.0+0.09*on/{frames}"
        x_expr = "iw/2-(iw/zoom/2)"
        y_expr = "ih/2-(ih/zoom/2)"
    elif motion == 1:  # gentle pull-out
        z_expr = f"1.09-0.09*on/{frames}"
        x_expr = "iw/2-(iw/zoom/2)"
        y_expr = "ih/2-(ih/zoom/2)"
    elif motion == 2:  # slow pan left -> right
        z_expr = "1.07"
        x_expr = f"(iw-iw/zoom)*on/{frames}"
        y_expr = "ih/2-(ih/zoom/2)"
    else:  # slow pan right -> left
        z_expr = "1.07"
        x_expr = f"(iw-iw/zoom)*(1-on/{frames})"
        y_expr = "ih/2-(ih/zoom/2)"

    vf = (
        f"scale=2240:1260:force_original_aspect_ratio=increase,crop=2240:1260,"
        f"zoompan=z='{z_expr}':x='{x_expr}':y='{y_expr}':d={frames}:s=1920x1080:fps=30,"
        f"format=yuv420p"
    )
    subprocess.run([
        FFMPEG, "-y", "-i", str(img_path),
        "-vf", vf, "-frames:v", str(frames),
        "-c:v", "libx264", "-preset", "veryfast", "-crf", "20", "-r", "30",
        "-an", str(seg_mp4)
    ], check=True, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
    return seg_mp4

def main():
    write_srt()
    total_dur = get_duration(AUDIO)
    # Sort strictly by narrative promptIdx from images_raw/manifest.json so every beat matches Sadaltager's narration!
    raw_manifest = json.loads((BASE / "images_raw" / "manifest.json").read_text(encoding="utf-8"))
    ordered_items = sorted(raw_manifest["items"], key=lambda x: (x.get("promptIdx", 0), x.get("index", 0)))
    imgs = []
    for it in ordered_items:
        cand = BLUR_DIR / (Path(it["file"]).stem + ".png")
        if cand.exists():
            imgs.append(cand)
    n = len(imgs)
    assert n >= 90, f"Expected >= 90 blurred images, found {n}"
    print(f"Building Chunk 1 video: {n} unique blurred Flow images across {total_dur:.2f}s ({total_dur/n:.2f}s avg/shot)...")

    # Allocate exact frame count summing precisely to round(total_dur * 30) so audio stays frame-locked!
    total_frames = round(total_dur * 30)
    base_f = total_frames // n
    rem_f = total_frames % n
    jobs = []
    for i, img in enumerate(imgs):
        frames = base_f + (1 if i < rem_f else 0)
        jobs.append((i, img, frames / 30.0, frames, i % 4))

    # Render shot segments in parallel (fast on 10C/16T i7-13620H!)
    with ThreadPoolExecutor(max_workers=6) as ex:
        seg_files = list(ex.map(render_shot, jobs))

    concat_txt = BASE / "concat_list.txt"
    concat_txt.write_text("\n".join(f"file '{p.as_posix()}'" for p in seg_files), encoding="utf-8")
    raw_vid = BASE / "_chunk01_visual_raw.mp4"
    subprocess.run([
        FFMPEG, "-y", "-f", "concat", "-safe", "0", "-i", str(concat_txt),
        "-c", "copy", str(raw_vid)
    ], check=True, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)

    # Apply subtle vignette + crisp documentary editorial overlays synced to Sadaltager timestamps + master -14 LUFS audio + mov_text captions!
    ov = ",".join([
        "eq=contrast=1.04:saturation=1.06",
        # 00:11 - 00:22: 3 usual suspects lower-third
        f"drawbox=x=60:y=920:w=1120:h=86:color=0x0B1120@0.78:t=fill:enable='between(t,11.2,22.0)'",
        f"drawbox=x=60:y=920:w=6:h=86:color=0xF59E0B@1.0:t=fill:enable='between(t,11.2,22.0)'",
        f"drawtext=fontfile='{FONT_BOLD}':expansion=none:text='01  NVIDIA GPUS   |   02  TSMC FABS   |   03  GIGAWATT POWER':fontcolor=white:fontsize=30:x=90:y=948:enable='between(t,11.2,22.0)'",
        # 00:54 - 00:57.5: GLASS. stark center drop
        f"drawbox=x=660:y=440:w=600:h=190:color=0x000000@0.62:t=fill:enable='between(t,53.9,57.4)'",
        f"drawtext=fontfile='{FONT_BOLD}':expansion=none:text='GLASS.':fontcolor=0xF59E0B:fontsize=126:x=(w-text_w)/2:y=470:enable='between(t,53.9,57.4)'",
        # 01:18 - 01:28: ~90% Nittobo T-glass
        f"drawbox=x=60:y=900:w=1180:h=108:color=0x0B1120@0.80:t=fill:enable='between(t,78.0,88.5)'",
        f"drawbox=x=60:y=900:w=6:h=108:color=0xF59E0B@1.0:t=fill:enable='between(t,78.0,88.5)'",
        f"drawtext=fontfile='{FONT_BOLD}':expansion=none:text='~90% GLOBAL T-GLASS SHARE':fontcolor=0xF59E0B:fontsize=38:x=90:y=918:enable='between(t,78.0,88.5)'",
        f"drawtext=fontfile='{FONT}':expansion=none:text='NITTOBO  -  FUKUSHIMA PREFECTURE, JAPAN  (EST. TRENDFORCE / YOLE)':fontcolor=white:fontsize=22:x=90:y=968:enable='between(t,78.0,88.5)'",
        # 01:42 - 01:52: $6B Meta x Corning
        f"drawbox=x=60:y=900:w=1120:h=108:color=0x0B1120@0.80:t=fill:enable='between(t,102.0,112.0)'",
        f"drawbox=x=60:y=900:w=6:h=108:color=0x38BDF8@1.0:t=fill:enable='between(t,102.0,112.0)'",
        f"drawtext=fontfile='{FONT_BOLD}':expansion=none:text='UP TO $6 BILLION  -  META x CORNING':fontcolor=0x38BDF8:fontsize=38:x=90:y=918:enable='between(t,102.0,112.0)'",
        f"drawtext=fontfile='{FONT}':expansion=none:text='MULTIYEAR AI OPTICAL FIBER AGREEMENT  -  ANNOUNCED JANUARY 2026':fontcolor=white:fontsize=22:x=90:y=968:enable='between(t,102.0,112.0)'",
        # 01:57 - 02:04.5: Empty Air / -33% latency
        f"drawbox=x=60:y=900:w=1080:h=108:color=0x0B1120@0.80:t=fill:enable='between(t,117.0,124.5)'",
        f"drawbox=x=60:y=900:w=6:h=108:color=0x38BDF8@1.0:t=fill:enable='between(t,117.0,124.5)'",
        f"drawtext=fontfile='{FONT_BOLD}':expansion=none:text='HOLLOW AIR-CORE FIBER':fontcolor=0x38BDF8:fontsize=38:x=90:y=918:enable='between(t,117.0,124.5)'",
        f"drawtext=fontfile='{FONT}':expansion=none:text='LIGHT THROUGH AIR  -  ROUGHLY 33% LOWER SIGNAL DELAY':fontcolor=white:fontsize=22:x=90:y=968:enable='between(t,117.0,124.5)'",
        # 02:05 - 02:11.4: Series title card
        f"drawbox=x=0:y=0:w=1920:h=1080:color=0x000000@0.48:t=fill:enable='gte(t,125.0)'",
        f"drawtext=fontfile='{FONT_BOLD}':expansion=none:text='THE BOTTLENECK LEDGER':fontcolor=white:fontsize=64:x=(w-text_w)/2:y=460:enable='gte(t,125.0)'",
        f"drawtext=fontfile='{FONT}':expansion=none:text='EPISODE 01  -  THE INVISIBLE GLASS MONOPOLY':fontcolor=0xF59E0B:fontsize=28:x=(w-text_w)/2:y=550:enable='gte(t,125.0)'",
    ])

    subprocess.run([
        FFMPEG, "-y",
        "-i", str(raw_vid),
        "-i", str(AUDIO),
        "-i", str(SRT_PATH),
        "-vf", ov,
        "-af", "loudnorm=I=-14:TP=-1.5:LRA=11,aresample=48000,pan=stereo|c0=c0|c1=c0",
        "-c:v", "libx264", "-preset", "medium", "-crf", "20", "-pix_fmt", "yuv420p",
        "-c:a", "aac", "-b:a", "192k",
        "-c:s", "mov_text", "-metadata:s:s:0", "language=eng",
        "-shortest", "-movflags", "+faststart",
        str(OUT_1080)
    ], check=True, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)

    mb_1080 = OUT_1080.stat().st_size / 1024 / 1024
    print(f"OUT_1080_OK: {OUT_1080} | {mb_1080:.2f} MB | {get_duration(OUT_1080):.2f}s")

    # Export crisp 720p Telegram copy if 1080p > 45 MB (Telegram bot limit = 50 MB)
    subprocess.run([
        FFMPEG, "-y", "-i", str(OUT_1080),
        "-vf", "scale=1280:720",
        "-c:v", "libx264", "-preset", "medium", "-crf", "25", "-pix_fmt", "yuv420p",
        "-c:a", "aac", "-b:a", "128k",
        "-movflags", "+faststart",
        str(OUT_TG)
    ], check=True, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
    mb_tg = OUT_TG.stat().st_size / 1024 / 1024
    print(f"OUT_TG_OK: {OUT_TG} | {mb_tg:.2f} MB")

if __name__ == "__main__":
    main()
