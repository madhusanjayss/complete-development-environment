import json
from pathlib import Path

BASE = Path(r"C:\Users\Madhu Sanjay\.gemini\antigravity\scratch\YouTube_Audit\Channels\Ch01_The_Bottleneck_Ledger\Ep01_Invisible_Glass_Monopoly\script_v3_sadaltager")
PAYLOAD = json.loads((BASE / "02_sadaltager_tts_payload.json").read_text(encoding="utf-8"))

# Group the 12 scenes cleanly into 1.5 - 3.0 min chunks (target ~220 - 445 words @ 148 WPM => 1.5 - 3.0 min!)
GROUPS = [
    ("chunk_01", "Hook, Dual Monopoly & Fukushima Silk Origin", ["s01", "s02", "s03"]),  # ~100 + ~170 + ~160? Let's measure first!
]

# Print exact word counts per scene so grouping hits 220-445 words (1.5-3.0 min) accurately!
scene_map = {}
for s in PAYLOAD["scenes"]:
    scene_map[s["scene_id"]] = s
    print(f"{s['scene_id']} | {s['word_count']:3d} words (~{s['word_count']/148:.2f} min) | {s['title']}")
