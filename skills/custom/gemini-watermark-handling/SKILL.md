---
name: gemini-watermark-handling
description: >-
  Non-destructive inspection, authorized visual editing (aspect-ratio-preserving
  cropping/reframing or localized presentation blur), temporal consistency checks,
  and quality-control reporting for Google Gemini AI-generated images and videos.
  Preserves original files and invisible SynthID/provenance metadata. Use when
  inspecting, reframing, applying localized presentation blur to visible Gemini
  branding, or auditing watermark edits on owned or authorized Gemini media.
metadata:
  version: "1.0.0"
  platform: "antigravity-windows-ps51"
  dependencies: "Windows PowerShell 5.1; ffmpeg and ffprobe (PATH or WinGet package)"
---

# Google Gemini AI Watermark Handling

A non-destructive, provenance-respecting workflow for inspecting and applying authorized visual presentation edits to Google Gemini AI-generated images and videos.

**Helper Scripts:** `./scripts/` (invoke with `powershell -NoProfile -ExecutionPolicy Bypass -File "<script>" ...`)  
**References:** [gemini-watermarks-and-synthid.md](references/gemini-watermarks-and-synthid.md) | [editing-and-qc-guide.md](references/editing-and-qc-guide.md)  
**Report Template:** [watermark_report_template.md](templates/watermark_report_template.md)

---

## Core Guardrails & Restrictions

1. **Authorization Required:** Only edit media the user owns or is authorized to modify. If ownership/authorization is unclear, inspect only and ask before editing.
2. **Never Remove or Conceal Provenance:** Do **not** strip, obscure, neutralize, or attempt to defeat invisible **SynthID**, C2PA Content Credentials, or other provenance/authenticity markers. Do not use aggressive inpainting/delogo or metadata-stripping flags (e.g., `-map_metadata -1`) to misrepresent AI origin.
3. **Preserve Originals:** Never overwrite, move, or delete the original file. Export edited media to a separate path (`Apply-WatermarkEdit.ps1` enforces non-overwrite and checks output ≠ input).
4. **Honest Claims Only:** Never claim media is "watermark-free", "human-made", or "authentic" unless independently verified. Localized blur or cropping affects only visible branding in the processed area—invisible provenance markers may remain intact (or, if cropping/re-encoding alters pixels, note that SynthID/C2PA durability is unverified without an official detector).

---

## 5-Stage Workflow

### 1. Media Inspection

Run `scripts/Inspect-Media.ps1` to probe technical properties, metadata/provenance tags, and extract inspection images (for videos: evenly spaced frames across the full timeline plus corner contact sheets):

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File "C:\Users\Madhu Sanjay\.gemini\config\skills\gemini-watermark-handling\scripts\Inspect-Media.ps1" -InputPath "<path\to\media>" -OutputDir "<scratch\inspect_dir>" -SampleCount 8
```

Then open the inspected image (or extracted frames + corner crops) with `read_file` and record:
- **Watermark type:** Visible branding element (e.g., Gemini four-point sparkle, corner text/badge), invisible provenance marker indicator (metadata tags/C2PA/XMP/SynthID note), or both. Note that the absence of metadata tags does **not** prove SynthID is absent.
- **Location & geometry:** Corner/region, pixel bounding box `(x, y, w, h)` and percentage of frame width/height.
- **Opacity & visual context:** Approximate transparency (opaque / semi-transparent), color contrast, and nearby important subjects, text, or fine details.
- **Video motion check:** Compare sampled frames across the full duration (start, middle, end, scene cuts) to determine whether the mark is **stationary** or **moving** (and record time ranges if it moves or changes opacity).

See [gemini-watermarks-and-synthid.md](references/gemini-watermarks-and-synthid.md) for classification details.

### 2. Select an Authorized Editing Method

Choose the least destructive method appropriate for the visible branding element (confirm with the user if the choice risks cutting subject matter or looks prominent):

| Method | When to Use | Key Rules |
| :--- | :--- | :--- |
| **Inspect Only (No Edit)** | Authorization unconfirmed, only invisible provenance exists, or editing would harm subjects/meaning. | Report findings and make no edits. |
| **Cropping & Reframing** | Visible mark sits cleanly in an edge/corner margin without important content nearby. | Keep original aspect ratio where possible (avoid distortion). Never cut off important subjects, faces, captions, or key visual elements. |
| **Localized Presentation Blur** | Visible mark cannot be cropped without losing key content, and user authorizes soft visual treatment. | Apply localized `gblur` or `boxblur` only over the visible mark region (small padding). Avoid damaging adjacent details; for videos, keep parameters identical across the whole timeline (or match verified motion path). |

See [editing-and-qc-guide.md](references/editing-and-qc-guide.md) for aspect-ratio crop math, blur radius selection, video timeline consistency, and export quality settings.

### 3. Execute Non-Destructive Edit

Use `scripts/Apply-WatermarkEdit.ps1` (refuses to overwrite existing files unless a fresh path is supplied; preserves container metadata with `-map_metadata 0` and streams audio with `-c:a copy` for video):

- **Crop example:**
  ```powershell
  powershell -NoProfile -ExecutionPolicy Bypass -File "C:\Users\Madhu Sanjay\.gemini\config\skills\gemini-watermark-handling\scripts\Apply-WatermarkEdit.ps1" -InputPath "<in>" -OutputPath "<out_new>" -Mode Crop -X 0 -Y 0 -Width 1800 -Height 1012
  ```
- **Localized Blur example (video or image):**
  ```powershell
  powershell -NoProfile -ExecutionPolicy Bypass -File "C:\Users\Madhu Sanjay\.gemini\config\skills\gemini-watermark-handling\scripts\Apply-WatermarkEdit.ps1" -InputPath "<in>" -OutputPath "<out_new>" -Mode Blur -X 1760 -Y 920 -Width 140 -Height 140 -BlurFilter gblur -BlurSigma 14
  ```
- **Optional timeline window / feathering:** Use `-StartTime` / `-EndTime` only when a visible mark genuinely appears for part of a video; prefer full-timeline consistency for stationary marks. Use `-FeatherPx` (if supported for smooth edges) or follow the manual feathered-mask recipe in [editing-and-qc-guide.md](references/editing-and-qc-guide.md).

### 4. Quality Control (QC)

Run `scripts/Verify-MediaQC.ps1` to compare the original and edited files:

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File "C:\Users\Madhu Sanjay\.gemini\config\skills\gemini-watermark-handling\scripts\Verify-MediaQC.ps1" -OriginalPath "<in>" -EditedPath "<out_new>" -OutputDir "<scratch\qc_dir>" -OriginalSha256 "<sha_from_inspect>" -SampleCount 6
```

Verify every check before presenting the result:
1. **Original intact:** SHA-256 hash matches pre-edit inspection hash; original path untouched.
2. **Resolution & aspect ratio:** Confirm expected dimensions; flag unintended aspect-ratio drift or scaling loss.
3. **Visual quality (open comparison outputs with `read_file`):** Inspect full-frame and zoomed region images for distortion, ringing, hard blur seams, banding, or subject clipping. Note PSNR/SSIM metrics for same-dimension blur edits.
4. **Temporal consistency (videos):** Inspect sampled frames across the full timeline (start, mid, end, transitions) for flickering, drifting boxes, popped frames, audio desync, or dropped duration/FPS.
5. **Export integrity:** Confirm codec, pixel format, bitrate/CRF, audio stream preservation, and file playability/non-zero size.

If any QC issue appears, adjust parameters and re-export to a new path—never patch over the original.

### 5. Final Report

Deliver the report using [watermark_report_template.md](templates/watermark_report_template.md), covering all six required items:
1. Watermark type identified (visible branding vs. invisible provenance markers/limitations).
2. Watermark location (coordinates, percentage, size, stationary vs. moving).
3. Editing method selected (and rationale; note authorization assumption).
4. Quality comparison (resolution, aspect ratio, codec/size, PSNR/SSIM if applicable, visual/temporal QC observations).
5. Any remaining visible markings (honestly state blurred/softened remnants, unedited marks, or unverified invisible provenance).
6. Final export location (both the untouched original path + hash verification and the new edited file path).

---

## Tooling Notes (Windows Host)

- Scripts auto-resolve `ffmpeg.exe` and `ffprobe.exe` from `PATH`, then fall back to WinGet package folders (`Gyan.FFmpeg` and `yt-dlp.FFmpeg`). No Python or Node.js installation is required.
- For rich visual inspection of long videos or semantic scene analysis alongside local frame inspection, you may optionally pair this workflow with `gemini-video-analysis` if the user wants deeper AI Studio video analysis—keep frame-level coordinate verification local via `Inspect-Media.ps1` + `read_file`.
