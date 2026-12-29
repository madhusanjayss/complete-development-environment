# Watermark Handling & QC Report — Episode 01 Chunk 01 (`110` Google Flow Images)

**Skill:** `gemini-watermark-handling` (`v1.0.0`)  
**Date:** 2026-12-29  
**Authorization:** User-owned Google Flow (`Nano Banana 3`) generations explicitly authorized for localized presentation blur.

---

## 1. Watermark Type Identified
- **Visible branding:** Gemini four-point sparkle emblem in the bottom-right corner of every `1600×900` (`16:9`) Google Flow image.
- **Invisible provenance markers:** Container metadata preserved via `-map_metadata 0`. Pixel-level **SynthID** durability cannot be verified locally without Google's official detector; absence of metadata tags does **not** prove media is unmarked.

## 2. Watermark Location & Geometry
- **Region (`1600×900` `16:9`):** Bottom-right corner — bounding box **`(x=1408, y=708, w=120, h=120)`** (`88.0%` X, `78.7%` Y; `7.5%` width × `13.3%` height), scaled proportionally if any image differs in size.
- **Temporal status (video):** Applied identically to all `110` static source frames prior to Ken Burns assembly so no sparkle pops or flickers.

## 3. Editing Method Selected
- **Localized Feathered Presentation Blur** (`gblur=sigma=22:steps=2` + `geq` `18 px` linear feather mask) via FFmpeg `9.1`.
- **Originals preserved untouched:** All `110` raw downloads remain intact in `chunk_01_video/images_raw/` with SHA-256 hashes logged in `chunk_01_video/watermark_blur_manifest.json`.
- **Edited outputs:** `chunk_01_video/images_blurred/c01_001.png` .. `c01_p16_110.png` (`110 / 110` processed).

## 4. Quality Comparison (`Verify-MediaQC.ps1` Verified Sample `c01_001`)
- **Original SHA-256 Integrity:** `MATCH - INTACT` (`3576B4B872A7AD587EF83F6B880D28C66E914AF42685FBB45DD07D1AF777CAD8`)
- **Dimensions / Aspect:** `1600×900` (`16:9`) → `1600×900` (`16:9`) — **`0%` aspect drift**
- **PSNR / SSIM (full frame):** **`44.89 dB`** / **`0.996643`**
- **Visual inspection (`read_file` on `c01_001.png`, `c01_055.png`):** Sparkle smoothly softened with zero hard square seam; zero distortion outside the corner mask.

## 5. Remaining Visible Markings & Honesty Disclosure
- The bottom-right corner retains a soft, natural defocused region corresponding strictly to the localized presentation blur.
- **Not claimed "watermark-free" or "human-made."** All images remain AI-generated Google Flow (`Nano Banana 3`) imagery; invisible SynthID provenance markers were not targeted for removal.

## 6. Export Locations
- **Untouched Raw Originals (`110` files):** `chunk_01_video/images_raw/`
- **Localized-Blur PNGs (`110` files):** `chunk_01_video/images_blurred/`
- **Batch Manifest & Hashes:** `chunk_01_video/watermark_blur_manifest.json`
- **Final Video (`1080p` Master, `54.13 MB`, `131.49s`):** `chunk_01_video/Ep01_Chunk01_Sadaltager_1080p.mp4`
- **Telegram Copy (`720p`, `20.70 MB`):** `chunk_01_video/Ep01_Chunk01_Sadaltager_720p_TG.mp4`
