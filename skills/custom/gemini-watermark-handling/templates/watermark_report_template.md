# Watermark Handling Report

**Date:** `<YYYY-MM-DD>`  
**Media Type:** `<Image / Video>`  
**Authorization Status:** `<Confirmed owned / authorized by user | Unconfirmed — inspect only>`

---

## 1. Watermark Type Identified
- **Visible Branding Element:** `<Describe visible logo/sparkle/text, color, approx. opacity, or "None observed">`
- **Invisible Provenance Marker (SynthID / C2PA / Metadata):** `<Summarize metadata tags found via ffprobe; explicitly state that pixel-level SynthID presence cannot be verified locally without Google's official detector>`

## 2. Watermark Location
- **Bounding Box (px):** `x=<X>, y=<Y>, w=<W>, h=<H>` (of `<IMG_W>x<IMG_H>`)
- **Normalized Position (%):** `x=<X%>%, y=<Y%>%, w=<W%>%, h=<H%>%` (`<e.g., bottom-right corner>`)
- **Motion Status (videos):** `<Stationary across full timeline | Moving / intermittent (list timestamps & boxes) | N/A (image)>`
- **Surrounding Visual Content:** `<Background complexity, nearby subjects/text/edges>`

## 3. Editing Method Selected
- **Selected Method:** `<Inspect Only | Cropping & Reframing | Localized Presentation Blur>`
- **Parameters Applied:** `<Exact crop coordinates or blur filter/sigma/feather/time range>`
- **Rationale:** `<Why this method best preserves quality, subjects, and transparency>`

## 4. Quality Comparison
| Metric | Original | Edited | Notes |
| :--- | :--- | :--- | :--- |
| Resolution | `<WxH>` | `<WxH>` | `<Exact / Reframed>` |
| Aspect Ratio | `<DAR>` | `<DAR>` | `<Preserved / Changed by X%>` |
| Codec / Format | `<codec>` | `<codec>` | `<Export preset / CRF>` |
| Duration / FPS (video) | `<dur / fps>` | `<dur / fps>` | `<Matched / Audio copied>` |
| File Size | `<bytes>` | `<bytes>` | `<% delta>` |
| PSNR / SSIM (same-size blur) | — | `<PSNR dB / SSIM>` | `<Overall frame fidelity>` |

- **Visual Inspection:** `<Findings from inspecting original vs. edited full frames and zoomed region>`
- **Temporal Consistency (videos):** `<Findings across start/mid/end/transition frames; flicker/artifact check>`

## 5. Any Remaining Visible Markings
- `<State honestly whether a blurred/softened region remains visible, any secondary markings left untouched, and explicitly note unverified invisible SynthID / cryptographic C2PA status>`

## 6. Final Export Location
- **Original File (Preserved Untouched):** `<full path>`
  - **SHA-256 Pre-Edit:** `<sha256>`
  - **SHA-256 Post-Edit:** `<sha256>` (`<MATCH — INTACT / MISMATCH>`)
- **Edited Export File:** `<full path>`
- **QC Artifacts / Comparison Images:** `<full path to inspect/qc dir if kept>`
