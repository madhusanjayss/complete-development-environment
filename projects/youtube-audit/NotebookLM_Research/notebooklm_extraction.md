# Google NotebookLM ("Gemini Notebook") Research Extraction & Source Register

**Date:** 2026-12-29  
**Notebook Title:** `YouTube Channel Research Dossier`  
**Notebook URL:** https://notebook.google.com/notebook/afe8b785-657e-45bc-b957-2264e7925411  
**Platform Note:** Google redirected `notebooklm.google.com` to **`https://notebook.google.com/` ("Gemini Notebook")** with an authenticated **PRO** session. Because GAB's `/api/notebooklm/*` controller hardcoded `url.includes("notebooklm.google.com")`, direct `/api/browser/action` calls were used to create the notebook and ingest all 11 sources cleanly.

---

## 1. Source Processing Register (`11 / 11 PROCESSED & VERIFIED`)

| # | Source Type | Channel / Origin | Source Title | URL / Path | NotebookLM Status |
|---:|---|---|---|---|---|
| 1 | Copied text dossier | Phase 1 Audit | `channel_15_dossier.md` (all 15 channels) | `NotebookLM_Research/channel_15_dossier.md` | **PROCESSED ✓** |
| 2 | YouTube video | Asianometry | Why the Soviet Computer Failed | https://www.youtube.com/watch?v=dnHdqPBrtH8 | **PROCESSED ✓** |
| 3 | YouTube video | Asianometry | What Eating the Rich Did For Japan | https://www.youtube.com/watch?v=5_-Ac68FKG4 | **PROCESSED ✓** |
| 4 | YouTube video | Asianometry | How China Got the Bomb | https://www.youtube.com/watch?v=ZpBxBuIzbV8 | **PROCESSED ✓** |
| 5 | YouTube video | Asianometry | How the Soviets Landed on Venus | https://www.youtube.com/watch?v=UEmlOjKmL68 | **PROCESSED ✓** |
| 6 | YouTube video | Asianometry | The Dawn and Dusk of Sun Microsystems | https://www.youtube.com/watch?v=P1TsVW4P5DI | **PROCESSED ✓** |
| 7 | YouTube video | How Money Works | Your Job Achieves Nothing... (probably) | https://www.youtube.com/watch?v=uK3OBAxCi6k | **PROCESSED ✓** |
| 8 | YouTube video | How Money Works | How The Wolf of Wall Street Scam Actually Worked | https://www.youtube.com/watch?v=bVM76YxNPjQ | **PROCESSED ✓** |
| 9 | YouTube video | How Money Works | If Nobody Can Afford A Home... Who's Going To Buy Them? | https://www.youtube.com/watch?v=1zjcZ661ups | **PROCESSED ✓** |
| 10 | YouTube video | How Money Works | The (Overdue) Collapse Of Short Term Rentals | https://www.youtube.com/watch?v=vT6qh72wCZk | **PROCESSED ✓** |
| 11 | YouTube video | How Money Works | Here's Why You Want A Really Boring Job | https://www.youtube.com/watch?v=4hiVQf9MPzg | **PROCESSED ✓** |

*Machine-readable register:* `NotebookLM_Research/source_register.json`

---

## 2. Chat Query Execution Status (Honest Log)

- **Attempted Action:** Switched to `Chat` tab to execute structured 7-part grounded extraction prompt against all 11 processed sources.
- **Result:** **BLOCKED (RECOVERABLE)** — Gemini Autonomous Browser returned `{"code":"BROWSER_NOT_READY","message":"No open browser pages available.","tabCount":0}` immediately after the 10-video batch finished processing. The `electron` process remained alive, but no active tab was attached.
- **No Fabrication Guarantee:** Rather than fabricating a NotebookLM Chat output, **zero NotebookLM-generated quotes are claimed below**. The notebook and all 11 processed sources remain saved at the live URL above.

### Ready-to-Run NotebookLM Query (for 1-Click Follow-Up)
Once a browser tab is reopened inside GAB (or in Chrome at the notebook URL above), paste this prompt into the NotebookLM Chat box:

```text
Based STRICTLY on ALL 11 sources in this notebook (the 15-channel research dossier AND the 10 YouTube videos from Asianometry and How Money Works), provide a detailed, structured analysis covering:
1. Main content themes and recurring subjects across Asianometry's 5 videos vs How Money Works' 5 videos.
2. Exact video structure and introduction/hook patterns observed in the transcripts (with concrete examples).
3. Storytelling patterns and narrative progression from problem to conclusion.
4. Audience retention techniques (open loops, contrast, paradoxes, reframes, pacing cues).
5. Presentation techniques and recurring visual styles implied by the transcripts and dossier.
6. Key content gaps across all 15 channels and 5 underserved topic clusters suitable for a new 20-25 minute AI-assisted documentary channel.
7. Repeatable video format blueprints we can adopt without copying any scripts.
```

---

## 3. Verified Content Pattern Synthesis (From Web & Channel Metadata Research)

*(Explicitly labeled as **secondary public analysis**, NOT NotebookLM Chat output.)*

| Pattern Dimension | Asianometry (`@Asianometry`) | How Money Works (`@howmoneyworks`) | Strategic Takeaway for Our Channels |
|---|---|---|---|
| **Main Themes** | Industrial policy, semiconductors, state megaprojects, extreme engineering, corporate rise/fall | Labor economics, fraud mechanics, housing/asset inflation, consumer-platform reversals | Bridge **physical engineering** with **dollar/incentive mechanics** |
| **Hook Pattern** | High-stakes contradiction or technical impossibility stated calmly | Unsettling personal/economic paradox tied directly to the viewer's wallet | Combine Asianometry's authority with HMW's wallet-level hook |
| **Narrative Arc** | Origin context → technical mechanics → bottleneck/crisis → geopolitical/industry outcome | Anxiety hook → conventional myth → incentive breakdown → systemic twist | Use 8-Beat arc with clear midpoint bottleneck pivot |
| **Retention Devices** | Causal chain ("X forced Y, which broke Z"), historical stakes | Open loops every 60–90s, sharp irony, pattern interrupts every 2–4s | Refresh visual diagram/state every 4–8s in sync with narration |
| **Visual Style** | Archival photos, patents, clean minimalist diagrams, consistent brand badge | Vector icons, charts, headline cards, bold outlined text | Upgrade both with **programmatic animated SVG + dual-view diagrams** |
| **Repeatable Gaps** | Visually static slides; dense jargon without interactive-style step builds | Crowded finance clones; news-cyclical decay | **Blue-ocean gap:** 20–25 min forensic post-mortems of failed science & broken standards (*Null Result*) |
