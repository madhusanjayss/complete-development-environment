# Retention Audit & Risk Scoring Protocol

Use this module to diagnose an existing edit, finished video, rough cut, or proposed editing plan.

> **Honesty Rule:** **Never invent or promise exact audience-retention percentages** (e.g., *"This edit will achieve 64% AVD"*) without actual YouTube Studio viewer analytics data. Express risk qualitatively (`Low / Medium / High / Critical`) with explicit confidence (`Low / Medium / High`).

---

## 1. Six Core Retention-Risk Categories

| Risk Code | Category | Typical Warning Signal | Primary Fix |
| :--- | :--- | :--- | :--- |
| `RR-HOOK` | **Hook / Expectation Gap** | Opening delays title/thumbnail subject past 5–10s, uses logo bumper, or opens with generic greeting | Cut fluff; place concrete visual + central question in `00:00–00:10`. |
| `RR-FLAT` | **Information Plateau** | 30–60+ seconds with zero new fact, twist, micro-question, or narrative escalation | Tighten narration; split into Reveal + Evidence; add forward bridge. |
| `RR-VIS` | **Visual Stagnation** | Same shot/angle/slide held past meaning with no framing, graphic, or B-roll evolution | Apply Adaptive Rhythm Engine intervention (Level 1–3). |
| `RR-LOAD` | **Cognitive Overload** | Dense jargon + rapid cuts + full verbatim text + busy animation + lyrical music simultaneously | Strip decorative effects; hold key diagram 1.5–2.5s; simplify text. |
| `RR-LOOP` | **Loop / Payoff Mismatch** | Unanswered open loop, bloated teaser delay, or weak ending below promised value | Close or cut dead loops; move decisive proof earlier; compress outro. |
| `RR-AUDIO` | **Audio Friction** | Monotone unvaried bed, harsh/constant SFX spam, drowned voice, or abrupt unmotivated track cut | Carve voice EQ; strip excess SFX; align stem changes to act turns. |

---

## 2. Retention-Risk Report Schema (Mandatory)

| Timestamp | Potential problem | Why viewers might lose interest | Recommended solution | Priority | Confidence level |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `00:00–00:12` | `[RR-HOOK]` Title object missing until 00:28 | Cold viewers suspect mismatch and bounce early | Move visual proof frame to 00:02; cut greeting | Critical | High |

**Priority Scale:** `Critical` (likely immediate abandonment) · `High` (strong dip/skip risk) · `Medium` (gradual fatigue/attention leak) · `Low` (polish opportunity).  
**Confidence Scale:** `High` (direct match to established evidence/YouTube docs or real analytics) · `Medium` (strong craft convention) · `Low` (plausible hypothesis needing analytics test).
