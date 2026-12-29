# Verbal Explanation & Scriptwriting Specification

Write every narration script to be **heard aloud alongside moving diagrams**, never as a textbook essay read off a slide. Spoken phrasing is engineered to trigger visual state changes on exact keywords.

## 1. The 8-Beat Macro Narrative Architecture

| Beat | Typical Window | Structural Function | Observed Verbal Pattern |
| :--- | :--- | :--- | :--- |
| **1. Concrete Mystery Hook** | `15–30s` | Prove the concept works in the real world before naming it. | *"What I'm showing here looks like X, but it's actually Y."* Walk through concrete live actions (performs → adds → triggers → listens → receives → draws) before uttering the formal term. |
| **2. Paradox Thesis** | `10–15s` | Frame the session around one core tension. | *"Today we will talk about how X, which is [default constraint] by default, can [goal]."* |
| **3. Context Re-Definition** | `15–25s` | Upgrade the student's shallow mental model into an exact systems model. | *"X is more than just [naive definition]. It also includes [A, B, C]. Thus, X is not just [naive]. It's [true systems model]."* |
| **4. Deductive Problem Derivation** | `20–35s` | Make the topic feel inevitable, not arbitrary. | Name the drawback of the constraint → binary split (`A or B`) → state concrete payoffs (speed-up, modularity) → collapse both into one need (*"Notice that in both cases, they need..."*). |
| **5. Two-Pillar Roadmap** | `10s` | Anchor the audience with an explicit structural map. | *"There are two fundamental models: Model A and Model B."* |
| **6. Dual-Pillar Deep Dive** | Bulk of runtime | Teach each model via the repeatable 6-Step Micro-Loop below. | Reuse identical scaffolding for each pillar so cognitive effort stays on the concept, not on deciphering a new format. |
| **7. Quantitative Trade-Off + Nuance Guardrail** | `25–35s` | Compare mechanisms honestly and prevent dogmatic misconceptions. | Expose the concrete cost (*"Unfortunately, Model B does have drawbacks..."*) → contrast using the same metric → close with *"And just to clarify, I'm not saying [Model B] is slow—[Model A] is simply faster. In 99% of cases, [Model B] is more than sufficient."* |
| **8. Minimal Sign-Off** | `5s` | End cleanly without recapping what was already proven visually. | Short peer closing (*"See you in the next one."* or one crisp takeaway sentence). |

## 2. The Repeatable 6-Step Micro-Loop (Per Major Concept)

Run this exact verbal sequence inside every pillar (e.g., Shared Memory, then Message Passing):

1. **Self-Evident Naming:** *"Let's start with [Name]. As the name suggests, this mechanism allows..."*
2. **Baseline Rule + Dramatic Failure:** State the default rule, then narrate an immediate violation and penalty (*"If a process attempts to read or write to another process's address space, the operating system will immediately interrupt and terminate that process."*).
3. **Cooperative Setup Mechanism:** Walk through the proper protocol step-by-step using crisp causal transitions (*"So to allow... Typically... Any process wishing to... must attach..."*).
4. **The "Hidden Catch" Spotlight:** Interrupt the flow deliberately to surface the subtle detail beginners miss:
   - *"Here's an important detail: once [mediator] grants [resource], it no longer manages what [actors] do with it. What I mean is..."*
   - *"And notice that I just said **logical path**. What is actually happening is..."*
   - *"But some of you might have already noticed that there's something odd here."*
5. **Concrete Counterexample OR First-Person Roleplay:**
   - **Typed Bit-Level Failure:** *"For example, consider... Suppose... If [consumer] reads this as..., similarly if..., misinterpretations will occur. As you can see, there's a lot that can go wrong here."*
   - **Anthropomorphic First-Person Dialogue:** Voice the actor speaking politely to the mediator (*"I need to place this message in the mailbox shared with process B, but I cannot access it directly, so please handle this for me."*). This makes privilege boundaries memorable without heavy jargon.
6. **Real-World Bridge + Misconception Fix:**
   - **Curiosity Question:** *"Okay, but are there popular programs that use [mechanism]?"* → Map to everyday software (e.g., Chromium browser tabs).
   - **Historical / Conceptual Bridge:** *"Some of these concepts may have started to sound familiar. You see..."* (e.g., Mailbox → Mach Ports → Listening Ports → Network Sockets).
   - **Gentle Misconception Correction:** *"It is usually illustrated this way, although I'm not sure I completely agree. As it suggests that... in reality, they are simply..."*

## 3. Linguistic, Pacing & Sync Mechanics

- **Speaking Cadence:** Calm, peer-level documentary tone at **~145–155 words per minute** (~2.5 words/sec). No hype, no rhetorical fluff.
- **Target Word Count per Scene:** Aim for **28–55 words per 12–22s scene** (~145–155 WPM plus built-in visual breathing room).
- **Short-Medium Sentence Alternation:** Never exceed 26 words in a single spoken sentence. Pair one medium explanatory sentence (15–22 words) with one short punchy verdict (6–10 words), e.g., *"Thus, a process is not just a program. It's the entire context in which the program operates."*
- **Zero Slide-Reading:** Never read labels verbatim (*"On the left is P1, on the right is RAM."*). Describe **agency and causality** (*"When P1 writes 8-bit signed numbers into the shared region..."*) while the animation highlights those exact objects.
- **Action-Verb Triggering & Built-In Visual Breaths:** Fire visual cues on concrete verbs and nouns (`terminate`, `attach`, `8-bit signed`, `logical path`, `queue`, `ports`, `system calls`). Insert sentence-ending periods (or an explicit `[PAUSE:1200]` marker in `narration.json`) immediately after major spatial morphs, failures, or dual-view reveals so the viewer gets `1.0–2.5s` of stillness (`postHoldMs: 1500–3000` at scene end).
- **Exact Verbal Sync Hooks:** Every scene script must include unambiguous trigger words bound via `onWord()` in `references/voice-timestamp-sync.md`.

## 4. Expressive Human-Voice Prosody & Emotion Annotation (Mandatory)

Never ship a flat, unannotated narration script for voice generation. Every script intended for **`Sadaltager` (`gemini-3.8-flash-tts`)** (or `edge-tts` expressive fallback) MUST pair clean spoken text with:

1. **Per-Block `Expression` / `speech_metadata.style` Direction** (kept *outside* the spoken transcript so it is never read aloud): specify **emotion**, **pitch register (high / mid / low)**, **speaking pace**, **warmth/tension**, and **energy contour**.
2. **High-and-Low Dynamic Arc** across adjacent beats so viewers stay engaged over 20–25 minutes:
   - **Opening Hook:** Warm mid → bright upward curiosity lift → grounded low question pause.
   - **Context / Contrast:** Brisk factual mid → softened low drop on the hidden bottleneck.
   - **Suspense Beat:** Slow, lowered chest tone, deliberate silence (`<short pause>`), restrained tension (avoid theatrical whispers).
   - **Revelation / Breakthrough:** Lifted pitch peaks, energetic forward pace, crisp emphasis on key numbers (authentic wonder, zero shouting).
   - **Reflective / Payoff Close:** Gentle unhurried downward cadence, warm human finality (Peak-End resonance).
3. **Inline Vocal Event Tags (`< >`) — Sparingly & Natural:** Use `<breath>`, `<short pause>`, `<sigh>`, `<gasp>`, `<laugh>`, or `<throat-clearing>` only where a real human storyteller would breathe, pause, or react. Do NOT spam tags on every sentence.
