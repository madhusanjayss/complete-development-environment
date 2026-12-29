# Gemini Watermarks & Provenance Markers Reference

## 1. Visible Branding vs. Invisible Provenance

Google Gemini AI-generated media can carry two distinct classes of markers:

| Marker Type | Typical Appearance / Storage | Purpose | Policy in This Skill |
| :--- | :--- | :--- | :--- |
| **Visible branding element** | Semi-transparent or opaque Gemini four-point sparkle icon, corner logo, or "AI generated" / model badge (commonly lower-right corner, though placement varies by product surface and export ratio). | Immediate visual disclosure to viewers. | May be reframed (cropped) or given a localized presentation blur **only** on media the user owns or is authorized to modify. |
| **Invisible provenance marker (SynthID)** | Imperceptible statistical perturbations embedded directly into image pixels or video frames (and/or audio tracks). | Robust AI-origin identification surviving common transformations. | **Never** attempt to remove, neutralize, wash out, or conceal SynthID. |
| **Container metadata / Content Credentials (C2PA / XMP / EXIF)** | Structured provenance assertions, generator software tags, or cryptographic manifests inside file containers. | Verifiable origin and edit history. | Preserve metadata (`-map_metadata 0`) where supported; never strip or forge authenticity/ownership tags. |

## 2. Important Technical Limitations

- **Absence of visible marks does not prove absence of SynthID.** Local `ffprobe` inspection cannot detect pixel-level SynthID watermarks—only Google's official SynthID detector/verification tooling can confirm SynthID presence or absence.
- **Metadata preservation vs. cryptographic signatures.** Standard FFmpeg re-encoding with `-map_metadata 0` copies standard container tags (e.g., creation info, title, comment, encoder tags where the output format permits), but **cannot re-sign** cryptographic C2PA/JUMBF manifests and some container-specific chunks (e.g., certain PNG `caBX` / JPEG APP11 segments) may not survive transcoding or pixel edits. Always disclose this honestly in Section 5 of the Final Report instead of claiming full cryptographic provenance survival or "watermark-free" status.
- **Never claim authenticity.** Do not write statements such as "no watermark remains", "verified original", or "AI origin removed". Use precise phrasing such as: *"Visible corner branding softened via localized Gaussian blur; invisible SynthID status is unverified locally."*

## 3. What to Record During Inspection

When opening the output of `Inspect-Media.ps1`:

1. **Product/branding description:** Shape (e.g., 4-point sparkle), text label (if any), color, estimated opacity (`~20%`–`100%`).
2. **Coordinates:** Top-left `(x, y)` and size `(width x height)` in pixels, plus normalized percentage of the frame (e.g., `x=92%, y=86%, w=6%, h=10%`).
3. **Surrounding content:** Flat background, gradient, textured scenery, human subject, UI/text, or high-frequency edge. This determines whether cropping is safe or blur will look noticeable.
4. **Motion status (videos):**
   - **Stationary:** Same pixel bounding box in every sampled frame (`start`, `25%`, `50%`, `75%`, `end`).
   - **Moving / changing:** Coordinates, scale, or opacity shift over time, or the mark only appears during certain segments (e.g., intro/outro). List exact observed timestamps and boxes.
5. **Metadata tags observed:** Summarize `format_tags`, `stream_tags`, or hints like `c2pa`, `jumbf`, `synthid`, `google`, `gemini`, `imagen`, `veo`, `encoder`, `software`, or `ai`.
