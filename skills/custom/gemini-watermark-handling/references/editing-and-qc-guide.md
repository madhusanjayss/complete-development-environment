# Editing, Temporal Consistency & Quality Control Guide

## 1. Cropping & Reframing

Use cropping when the visible branding element sits in an outer margin and removing that strip does not cut off important subjects, faces, hands, text, or compositional anchors.

### Preserving Aspect Ratio
If the original dimensions are $W \times H$ and removing a bottom/right margin of height $m_y$ leaves usable height $H' = H - m_y$:
- Compute matching width:
  $$W' = \text{round}\left(H' \times \frac{W}{H}\right)$$
- Ensure even dimensions for YUV 4:2:0 video codecs (`H.264` / `H.265` / `VP9`): round $W'$ and $H'$ down to the nearest even integer.
- Choose anchor `(x, y)` to keep the main subject balanced (e.g., center-crop horizontally if both edges have expendable margin, or keep `x = 0` when the right margin holds the logo).

### Example Calculation (1920x1080, 16:9)
- Visible mark occupies `x=1760..1900, y=940..1060` (bottom-right margin `140 px` tall).
- Keeping `y=0..930` gives `H' = 930` (even).
- Aspect-ratio-locked width: $W' = 930 \times (1920 / 1080) = 1653.3 \rightarrow 1652$ (even).
- Crop region: `x=0, y=0, w=1652, h=930` (or `x=54` to center horizontally if subject benefits).
- Note: Do **not** upscale blindly after cropping unless the user explicitly asks; upscaling invents pixels without adding real detail.

## 2. Localized Presentation Blur

Use localized blur when cropping would remove important content or distort framing.

### Filter Choices
- **`gblur` (Gaussian blur, recommended default):** Smooth, natural falloff with minimal boxy ringing. Typical `sigma`:
  - Small icon (`32–64 px`): `sigma = 6–10`
  - Medium icon (`64–160 px`): `sigma = 10–18`
  - Large badge (`>160 px`): `sigma = 16–28`
- **`boxblur` (Box blur):** Uniform soft block smoothing; fast and predictable. Use `luma_radius = 8–20`, `luma_power = 2`.
- **Padding:** Add only `4–12 px` around the visible mark so adjacent crisp details are not degraded.

### Optional Feathered Edge Mask (Advanced FFmpeg Recipe)
Hard-edged blur rectangles can look distracting against sharp textures. When needed on static marks, apply a soft alpha border using `geq` or an external radial/rounded PNG mask with `alphamerge` + `overlay`:
```text
[0:v]split[base][src];
[src]crop=W:H:X:Y,gblur=sigma=14,format=rgba,
     colorchannelmixer=aa=1[blurred];
[base][blurred]overlay=X:Y:format=auto
```
(In `Apply-WatermarkEdit.ps1`, `-FeatherPx` softens the transition edge using an alpha ramp built directly inside the FFmpeg filtergraph—no extra Python/PIL required.)

## 3. Video Temporal Consistency

- **Always inspect the full video timeline** before editing—never rely solely on frame 0.
- For **stationary** marks: apply one fixed crop or blur rectangle across the entire timeline so edges never jitter or flicker.
- For **moving or intermittent** marks:
  - Do **not** leave a static box running across empty frames where no mark is present.
  - Break the edit into verified time segments (or `enable='between(t,start,end)'` windows) and re-check transition frames (1 frame before and after each boundary) for pops or flicker.
  - For smoothly drifting marks, confirm whether cropping a safe outer margin is cleaner than a stepped blur region; if tracked keyframes are required and manual segment boxes would visibly jump, disclose that limitation to the user and recommend a dedicated NLE/motion-tracking workflow.
- **Audio & timing:** Always pass `-c:a copy` (stream copy audio without re-encoding) and verify final duration and frame rate match the original.

## 4. High-Quality Export Defaults

| Media Type | Default Export | Quality Setting | Why |
| :--- | :--- | :--- | :--- |
| **PNG** | Lossless PNG | `-compression_level 6` | Zero generation loss. |
| **JPEG** | High-quality JPEG | `-q:v 2` | Near-lossless visual quality; avoids heavy chroma artifacts. |
| **WebP** | High-quality WebP | `-quality 95` (or lossless if source is lossless) | Preserves fine textures cleanly. |
| **MP4 / MOV (H.264)** | `libx264` | `-crf 17 -preset slow -pix_fmt yuv420p -movflags +faststart` | Visually transparent re-encode with broad player compatibility. |
| **MKV / MP4 (H.265)** | `libx265` | `-crf 18 -preset slow` | When source is HEVC / 10-bit; preserves high efficiency. |
| **WebM (VP9)** | `libvpx-vp9` | `-crf 24 -b:v 0` | Balanced quality when source is WebM. |

Always pass `-map_metadata 0` and never pass `-map_metadata -1`.

## 5. Quality Control Checklist

After running `Verify-MediaQC.ps1`:
1. Original file SHA-256 equals pre-edit SHA-256.
2. Output file exists, is non-zero size, and decodes cleanly with `ffprobe`.
3. Resolution and aspect ratio match plan (for blur: exact match to original; for crop: aspect ratio delta reported explicitly).
4. Same-dimension blur edits report PSNR and SSIM (high overall scores indicate minimal collateral degradation outside the small blur region).
5. Visual inspection of original vs. edited full frames **and** zoomed ROI shows no unintended clipping, color shift, haloing, or hard artifacts.
6. Video edits preserve duration, FPS, and audio stream (no dropped frames, flicker, or sync drift).
