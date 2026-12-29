import hashlib, json, os, shutil, subprocess
from concurrent.futures import ThreadPoolExecutor, as_completed
from pathlib import Path

BASE = Path(r"C:\Users\Madhu Sanjay\.gemini\antigravity\scratch\YouTube_Audit\Channels\Ch01_The_Bottleneck_Ledger\Ep01_Invisible_Glass_Monopoly\chunk_01_video")
RAW_DIR = BASE / "images_raw"
BLUR_DIR = BASE / "images_blurred"
BLUR_DIR.mkdir(parents=True, exist_ok=True)
LOG_PATH = BASE / "watermark_blur_manifest.json"

def find_tool(name):
    p = shutil.which(name)
    if p: return p
    local = Path(os.environ.get("LOCALAPPDATA", "")) / "Microsoft" / "WinGet" / "Packages"
    for m in local.glob(f"Gyan.FFmpeg*/**/bin/{name}.exe"):
        return str(m)
    raise FileNotFoundError(name)

FFMPEG = find_tool("ffmpeg")
FFPROBE = find_tool("ffprobe")

def sha256_file(path: Path) -> str:
    h = hashlib.sha256()
    with open(path, "rb") as f:
        for chunk in iter(lambda: f.read(1 << 20), b""):
            h.update(chunk)
    return h.hexdigest().upper()

def probe_dims(path: Path):
    out = subprocess.check_output([
        FFPROBE, "-v", "error", "-select_streams", "v:0",
        "-show_entries", "stream=width,height", "-of", "json", str(path)
    ], text=True)
    st = json.loads(out)["streams"][0]
    return int(st["width"]), int(st["height"])

def blur_one(src: Path):
    dst = BLUR_DIR / (src.stem + ".png")
    orig_hash = sha256_file(src)
    w, h = probe_dims(src)
    # Verified gemini-watermark-handling ratio matching flow_01_datacenter.png (1600x900 -> x=1408, y=708, w=120, h=120)
    bx = round(w * (1408 / 1600))
    by = round(h * (708 / 900))
    bw = round(w * (120 / 1600))
    bh = round(h * (120 / 900))
    feather = max(8, round(min(bw, bh) * 0.15))
    sigma = max(14, round(min(bw, bh) * 0.18))

    # Feathered Gaussian blur preserving container metadata (-map_metadata 0) — NEVER modifies original!
    alpha_expr = (
        f"255*min(1,min(X/{feather},(W-1-X)/{feather}))*min(1,min(Y/{feather},(H-1-Y)/{feather}))"
    )
    vf = (
        f"[0:v]split=2[base][tmp];"
        f"[tmp]crop={bw}:{bh}:{bx}:{by},gblur=sigma={sigma}:steps=2,format=rgba,"
        f"geq=r='r(X,Y)':g='g(X,Y)':b='b(X,Y)':a='{alpha_expr}'[blurred];"
        f"[base][blurred]overlay={bx}:{by}:format=auto[out]"
    )
    subprocess.run([
        FFMPEG, "-y", "-i", str(src),
        "-filter_complex", vf, "-map", "[out]",
        "-map_metadata", "0", "-frames:v", "1", str(dst)
    ], check=True, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
    return {
        "file": src.name,
        "blurred_file": dst.name,
        "dims": f"{w}x{h}",
        "region": {"x": bx, "y": by, "w": bw, "h": bh},
        "sigma": sigma,
        "feather_px": feather,
        "original_sha256": orig_hash,
        "blurred_size_bytes": dst.stat().st_size,
    }

def main():
    files = sorted([p for p in RAW_DIR.iterdir() if p.suffix.lower() in (".png", ".webp", ".jpg", ".jpeg")])
    print(f"Found {len(files)} raw Flow images to blur (non-destructive, feathered gblur)...")
    results = []
    with ThreadPoolExecutor(max_workers=4) as ex:
        futs = {ex.submit(blur_one, f): f for f in files}
        done = 0
        for fut in as_completed(futs):
            r = fut.result()
            results.append(r)
            done += 1
            if done % 20 == 0 or done == len(files):
                print(f"  BLURRED {done}/{len(files)}")
    results.sort(key=lambda x: x["blurred_file"])
    LOG_PATH.write_text(json.dumps({
        "skill": "gemini-watermark-handling v1.0.0",
        "method": "Localized feathered Gaussian blur (non-destructive, -map_metadata 0, originals untouched)",
        "total_images": len(results),
        "synthid_note": "Localized blur treats visible bottom-right Gemini sparkle only; invisible SynthID/provenance markers remain unverified locally.",
        "images": results,
    }, indent=2), encoding="utf-8")
    print(f"DONE: {len(results)} blurred PNGs saved to {BLUR_DIR}")

if __name__ == "__main__":
    main()
