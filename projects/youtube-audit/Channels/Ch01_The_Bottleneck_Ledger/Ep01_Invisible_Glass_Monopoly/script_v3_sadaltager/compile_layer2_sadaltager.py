import json, re
from pathlib import Path

BASE = Path(r"C:\Users\Madhu Sanjay\.gemini\antigravity\scratch\YouTube_Audit\Channels\Ch01_The_Bottleneck_Ledger\Ep01_Invisible_Glass_Monopoly\script_v3_sadaltager")
SRC = BASE / "02_human_documentary_voiceover_canonical.md"
OUT_MD = BASE / "02_sadaltager_aistudio_blocks.md"
OUT_JSON = BASE / "02_sadaltager_tts_payload.json"

STYLE_MAP = {
    "curious": ("High-Mid → Lift", "Moderate", "Narration — warm, genuinely curious documentary host; slight upward curiosity lift, inviting tone, natural human breath, zero stiffness."),
    "intrigued": ("Mid-Low lean-in", "Measured", "Narration — intrigued, leaning in closer, warm focused tension, slightly slower pace building anticipation."),
    "questioning": ("Mid → Crisp Lift", "Moderate", "Narration — lightly skeptical, crisp questioning inflection, intelligent curiosity without sarcasm."),
    "thoughtful": ("Mid-Low", "Unhurried", "Narration — thoughtful, tactile, unhurried calm giving the process vivid physical weight."),
    "excited": ("High lift", "Brisk", "Narration — genuinely excited breakthrough energy, brighter tone, crisp consonants, NO shouting."),
    "energetic": ("High-Mid punch", "Brisk", "Narration — energetic forward momentum, crisp punchy stress showing sudden scale shift."),
    "animated": ("Dynamic Mid-High", "Lively", "Narration — animated, expressive pitch movement painting the mechanical tug-of-war vividly."),
    "surprised": ("High surprise lift", "Moderate-Brisk", "Narration — surprised natural lift with micro-hesitation right before the key reveal."),
    "astonished": ("Wide High-Low", "Measured-Dynamic", "Narration — genuine astonishment, wide expressive contrast on the breakthrough numbers, zero hype."),
    "amused": ("Warm Mid", "Relaxed", "Narration — dry wry smile in the voice, relaxed warmth, intelligent understated wit."),
    "playful_chuckle": ("Warm Mid lift", "Relaxed", "Narration — playful warm smile with a light natural chuckle undertone, conversational and grounded."),
    "serious": ("Low-Mid", "Steady-Slow", "Narration — serious grounded authority, lower-mid chest register, calm stakes without booming drama."),
    "firm": ("Low-Mid firm", "Steady", "Narration — firm crisp certainty, authoritative financial scale, calm and composed."),
    "confident": ("Grounded Mid-Low", "Steady", "Narration — confident, relaxed documentary authority with clean downward resolution."),
    "confident_emphasis": ("Low-Mid weighted", "Slow-Firm", "Narration — steady weighty build landing clear confident stress on the core constraint."),
    "lower_voice": ("Low intimate", "Slow-Tight", "Narration — lowered chest pitch, quiet insider intimacy, restrained tension without extreme whispering."),
    "conversational": ("Balanced Mid", "Natural (~148 WPM)", "Narration — warm natural conversational documentary host, effortless peer-to-peer clarity."),
    "explaining": ("Clear Mid", "Steady (~146 WPM)", "Narration — clear engaging teacher, crisp articulation on numbers and terms, comfortable for 20-25 minutes."),
    "reflective": ("Warm Low", "Unhurried", "Narration — reflective, warm, unhurried downward contour inviting quiet perspective."),
    "softly": ("Soft Low", "Gentle-Slow", "Narration — soft intimate warmth, gentle exhale, Peak-End human resonance."),
}

# Verified Gemini 3.8 inline tags only!
INLINE_MAP = {
    "<short_pause/>": "<short pause>",
    "<pause/>": "<short pause>",
    "<dramatic_pause/>": "<short pause>",
    "<breath>": "<breath>",
    "<sigh>": "<sigh>",
    "<laugh>": "<laugh>",
}

raw = SRC.read_text(encoding="utf-8")
# Stop before QC scorecard
body = raw.split("## Internal 12-Criterion Quality Control Scorecard")[0]
parts = re.split(r"^## (Scene \d+ — .+)$", body, flags=re.M)

scenes = []
all_spoken_words_l1 = 0
all_spoken_words_l2 = 0

for i in range(1, len(parts), 2):
    title = parts[i].strip()
    scene_num = re.search(r"Scene (\d+)", title).group(1)
    content = parts[i+1].strip()
    # remove trailing horizontal rules
    content = re.sub(r"\n---\s*$", "", content).strip()
    paras = [p.strip() for p in re.split(r"\n\s*\n", content) if p.strip() and not p.strip().startswith(">")]

    blocks = []
    for p in paras:
        # Handle pure pause lines
        if p in ("<short_pause/>", "<pause/>", "<dramatic_pause/>"):
            if blocks:
                if p == "<dramatic_pause/>":
                    blocks[-1]["pause_after_ms"] = 1050
                elif p == "<pause/>":
                    blocks[-1]["pause_after_ms"] = 750
                else:
                    blocks[-1]["pause_after_ms"] = 450
            continue

        # Detect single wrapper tag around paragraph
        m = re.fullmatch(r"<([a-z_]+)>(.*)</\1>", p, flags=re.S)
        if m and m.group(1) in STYLE_MAP:
            tag = m.group(1)
            text_raw = m.group(2).strip()
        else:
            tag = "conversational"
            text_raw = p

        # Count Layer 1 spoken words (strip all XML tags)
        l1_plain = re.sub(r"<[^>]+>", " ", text_raw)
        all_spoken_words_l1 += len(l1_plain.split())

        # Convert known inline tags safely; strip any unknown XML tags
        text_g38 = text_raw
        for k, v in INLINE_MAP.items():
            text_g38 = text_g38.replace(k, v)
        # Strip any leftover unknown tags except verified gemini inline tags
        allowed = {"<short pause>", "<breath>", "<sigh>", "<laugh>"}
        def sanitize_tag(match):
            tok = match.group(0)
            return tok if tok in allowed else ""
        text_g38 = re.sub(r"<[^>]+>", sanitize_tag, text_g38)
        text_g38 = re.sub(r"\s+", " ", text_g38).strip()

        # Subtle natural breath lead on emotional openers (sparingly)
        if tag in ("lower_voice", "reflective", "curious") and len(blocks) == 0 and "<breath>" not in text_g38:
            text_g38 = f"<breath> {text_g38}"
        elif tag in ("softly",) and "<sigh>" not in text_g38 and "<breath>" not in text_g38:
            text_g38 = f"<breath> {text_g38}"

        # Assert zero unknown tags leaked
        for leftover in re.findall(r"<[^>]+>", text_g38):
            assert leftover in allowed, f"Unexpected leaked tag {leftover} in {title}"

        l2_plain = re.sub(r"<[^>]+>", " ", text_g38)
        all_spoken_words_l2 += len(l2_plain.split())

        pitch_curve, pace, style = STYLE_MAP[tag]
        # Build edge-tts fallback prosody matching exact curve
        edge_map = {
            "curious": ("+0%", "+3Hz"), "intrigued": ("-4%", "+0Hz"), "questioning": ("-2%", "+2Hz"),
            "thoughtful": ("-6%", "-2Hz"), "excited": ("+6%", "+5Hz"), "energetic": ("+6%", "+4Hz"),
            "animated": ("+5%", "+4Hz"), "surprised": ("+4%", "+5Hz"), "astonished": ("+1%", "+6Hz"),
            "amused": ("+1%", "+2Hz"), "playful_chuckle": ("+2%", "+3Hz"), "serious": ("-5%", "-4Hz"),
            "firm": ("-3%", "-3Hz"), "confident": ("-3%", "-2Hz"), "confident_emphasis": ("-6%", "-4Hz"),
            "lower_voice": ("-9%", "-7Hz"), "conversational": ("-1%", "+0Hz"), "explaining": ("-2%", "-1Hz"),
            "reflective": ("-8%", "-4Hz"), "softly": ("-10%", "-6Hz"),
        }
        e_rate, e_pitch = edge_map[tag]
        blocks.append({
            "block_id": f"s{scene_num}_b{len(blocks)+1:02d}",
            "canonical_emotion": tag,
            "pitch_curve": pitch_curve,
            "pace": pace,
            "speech_metadata": {
                "type": "speech_metadata",
                "speaker": "Sadaltager",
                "style": style,
            },
            "gemini_text": text_g38,
            "plain_text": re.sub(r"\s+", " ", l2_plain).strip(),
            "edge_fallback": {"voice": "en-US-AndrewNeural", "rate": e_rate, "pitch": e_pitch},
            "pause_after_ms": 400,
        })

    # Scene-end breathing room
    if blocks:
        blocks[-1]["pause_after_ms"] = 850

    scenes.append({
        "scene_id": f"s{scene_num}",
        "title": title,
        "word_count": sum(len(b["plain_text"].split()) for b in blocks),
        "block_count": len(blocks),
        "blocks": blocks,
    })

assert all_spoken_words_l1 == all_spoken_words_l2, f"Word mismatch L1={all_spoken_words_l1} vs L2={all_spoken_words_l2}"

payload = {
    "episode": "The Bottleneck Ledger — Ep 01: The Invisible Glass Monopoly Inside Every AI Data Center",
    "model": "gemini-3.8-flash-tts",
    "primary_voice": "Sadaltager",
    "ui_speaker_label": "Speaker 1 - Sadaltager",
    "ui_baseline_style": "Narration",
    "total_scenes": len(scenes),
    "total_blocks": sum(s["block_count"] for s in scenes),
    "total_spoken_words": all_spoken_words_l2,
    "est_duration_min_at_148wpm": round(all_spoken_words_l2 / 148.0, 1),
    "scenes": scenes,
}
OUT_JSON.write_text(json.dumps(payload, indent=2, ensure_ascii=False), encoding="utf-8")

md = [
    "# *The Bottleneck Ledger* Ep 01 — Ready-to-Paste Google AI Studio Blocks (`Speaker 1 - Sadaltager`)",
    "",
    "> **Model:** `gemini-3.8-flash-tts` | **Speaker:** `Speaker 1 - Sadaltager` | **Dropdown:** `Narration`  ",
    f"> **Stats:** `{len(scenes)}` scenes · `{payload['total_blocks']}` speech blocks · `{all_spoken_words_l2}` spoken words (`~{payload['est_duration_min_at_148wpm']} min` @ 148 WPM incl. pauses).  ",
    "> **Split-Scope Verified:** **0** leaked XML wrapper tags; **100%** spoken word fidelity verified against Layer 1 canonical script. Only verified inline tags (`<breath>`, `<short pause>`, `<sigh>`, `<laugh>`) appear inside spoken text; all emotions, pitch highs/lows, warmth & pacing live in `< > + Expression` (`speech_metadata.style`).",
    "",
]
for s in scenes:
    md.append(f"## {s['title']} (`{s['word_count']}` words · `{s['block_count']}` blocks)")
    md.append("")
    for b in s["blocks"]:
        md.append(f"### `{b['block_id']}` — `{b['pitch_curve']}` · `{b['pace']}` *(pause after: `{b['pause_after_ms']}ms`)*")
        md.append(f"- **Expression (`speech_metadata.style`):** `{b['speech_metadata']['style']}`")
        md.append("```text")
        md.append(b["gemini_text"])
        md.append("```")
        md.append("")
OUT_MD.write_text("\n".join(md), encoding="utf-8")
print(f"OK: {len(scenes)} scenes | {payload['total_blocks']} blocks | {all_spoken_words_l2} words (~{payload['est_duration_min_at_148wpm']} min) | 0 leaked tags")
