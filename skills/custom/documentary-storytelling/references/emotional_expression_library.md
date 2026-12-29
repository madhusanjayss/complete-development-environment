# Emotional Expression Library & Performance Direction

These tags are **canonical descriptive narration annotations** — they capture *intent and vocal performance* during scriptwriting. **Never assume a TTS engine accepts them verbatim.** Translate them via [tts_annotation_compatibility.md](tts_annotation_compatibility.md) before audio generation.

---

## 1. Configurable Tag Dictionary

### Curiosity Family
| Tag | Vocal Mechanics | Use When... | Avoid When... |
| :--- | :--- | :--- | :--- |
| `<curious>` | Slight upward inflection, light forward energy, inviting tone | Opening a genuine question or inviting the viewer to wonder | Asking rhetorical filler that adds no intrigue |
| `<intrigued>` | Slightly slower, warm focus, subtle eyebrow-raise energy | Encountering an odd clue, weird pattern, or surprising correlation | Introducing routine background facts |
| `<questioning>` | Crisp, skeptical lift at the end of the clause | Challenging an assumption or testing a "wait, is that true?" claim | Back-to-back sentences (sounds sarcastic or nagging) |
| `<thoughtful>` | Measured pace, grounded pitch, slight reflective drop | Sitting with a puzzle or weighing an open question | Fast-paced action or reveal moments |

### Excitement Family
| Tag | Vocal Mechanics | Use When... | Avoid When... |
| :--- | :--- | :--- | :--- |
| `<excited>` | Brighter tone, brisker cadence, crisp consonants | Revealing a real breakthrough, clever trick, or big payoff | Every paragraph (causes listener fatigue fast) |
| `<enthusiastic>` | Warm, energetic forward momentum, clear smile | Sharing genuine passion for a neat engineering/science idea | Sad, cautionary, or ambiguous topics |
| `<energetic>` | Punchy tempo, firm breath support, crisp emphasis | Listing escalating momentum, rapid shifts, or industry races | Dense technical definitions |
| `<animated>` | Expressive pitch swings, lively storytelling pace | Recounting a vivid anecdote, tug-of-war, or quirky turn | Solemn or deeply reflective endings |

### Surprise Family
| Tag | Vocal Mechanics | Use When... | Avoid When... |
| :--- | :--- | :--- | :--- |
| `<surprised>` | Quick lift + micro-hesitation before key phrase | Flipping an assumption the listener likely held | Information the viewer could already guess |
| `<astonished>` | Wider pitch contrast, held syllable on peak word | Delivering a genuinely mind-bending fact or scale jump | Ordinary statistics or minor milestones |
| `<amazed>` | Warm, slightly airy lift; wonder over shock | Appreciating an elegant discovery or improbable outcome | Disaster, failure, or cynical irony |
| `<gasp>` | Audible brief intake of air (point-in-time event) | *Rare* — sudden shocking turn or startling contrast | Casual facts (sounds theatrical/goofy if overused) |

### Humour Family
| Tag | Vocal Mechanics | Use When... | Avoid When... |
| :--- | :--- | :--- | :--- |
| `<amused>` | Subtle smile in voice, relaxed cadence, dry warmth | Pointing out an irony, accidental origin, or human quirk | Tragedy, failure causing harm, or serious ethics beats |
| `<chuckle>` | Brief soft laugh (point-in-time event) | Reacting naturally to an earned absurd fact | Forcing a laugh on a flat line |
| `<laugh>` | Clear brief natural laugh (point-in-time event) | *Very rare* — genuinely funny, self-aware moment | Replacing actual wit in the script |
| `<playful_chuckle>` | Warm, light conversational grin + soft breathy laugh | Gently teasing a misconception or acknowledging "come on..." | More than 1–2 times per 5–8 minutes |
| `<teasing>` | Light sly inflection, half-beat pause before punch | Friendly nudge at predictable human or corporate behavior | Mean-spirited mocking or punching down |

### Seriousness Family
| Tag | Vocal Mechanics | Use When... | Avoid When... |
| :--- | :--- | :--- | :--- |
| `<serious>` | Lower-mid pitch, steadier rhythm, reduced pitch bounce | Signaling stakes, warnings, trade-offs, or turning points | Ordinary setup lines |
| `<firm>` | Clear, crisp stops, zero wobble, grounded certainty | Correcting a myth or stating a non-negotiable limit | Speculative theories |
| `<confident>` | Even, relaxed authority, calm downward close | Delivering core verified insight without rushing | Tentative hypotheses |
| `<confident_emphasis>` | Steady build + weighted stress on thesis phrase | Landing the central argument or strategic stake | Stacking back-to-back with `<emphatic>` |
| `<authoritative>` | Calm, unhurried weight, clean diction | Historical reckoning, fundamental laws, major verdicts | Casual anecdotes (turns stiff/booming) |

### Suspense & Intimacy Family
| Tag | Vocal Mechanics | Use When... | Avoid When... |
| :--- | :--- | :--- | :--- |
| `<whisper>` | Breathy, very quiet, close-mic intimacy | *Rare* — single secret/eerie beat with real payoff | Routine explanations (hard to listen to long-term) |
| `<lower_voice>` | Drop volume and pitch slightly; intimate, lean-in feel | "Here's what's actually going on beneath the surface..." | Long multi-paragraph blocks |
| `<low_intense>` | Tight, focused, quiet pressure before a major reveal | Building tension right before a core thesis or climax | Unimportant transitions |
| `<dramatic_pause/>` | Extended deliberate beat (`~0.8–1.4s`) | Immediately before or after a paradigm-shifting line | Every second paragraph (drags momentum) |

### Explanation & Emphasis Family
| Tag | Vocal Mechanics | Use When... | Avoid When... |
| :--- | :--- | :--- | :--- |
| `<conversational>` | Natural baseline talking voice, relaxed rhythm | Bridges, setups, everyday examples, resets | Major emotional peaks |
| `<explaining>` | Clear articulation, slightly measured, helpful cadence | Unpacking cause-and-effect, architecture, or mechanisms | Reading dry bullet lists aloud |
| `<emphasis>` / `<emphatic>` | Noticeable volume + pitch + slight elongation on target words | 1–4 pivotal words or a delayed noun drop | Full long sentences (loses impact) |
| `<slight_emphasis>` | Gentle nudge on one contrasting word inside a thought | Clarifying *"what is **actually** happening"* without shouting | Major climaxes needing full weight |

### Reflection Family
| Tag | Vocal Mechanics | Use When... | Avoid When... |
| :--- | :--- | :--- | :--- |
| `<reflective>` | Unhurried, warm, slightly downward contour | Zooming out, connecting dots, contemplating meaning | Mid-explanation housekeeping |
| `<softly>` | Gentle volume, warm exhale, intimate stillness | Final lingering insight or quiet human consequence | Technical specs or hype |
| `<inspired>` | Quietly lifted, hopeful warmth, open cadence | Closing on human ingenuity or future possibility | Unfounded utopian promises |

### Situational Expressive & Vocal-Event Tags
| Tag | Vocal Mechanics | Use When... | Avoid When... |
| :--- | :--- | :--- | :--- |
| `<strained>` | Slightly tight, effortful rhythm, dragging cadence | Roleplaying tedious/painful repetitive effort | Neutral factual summaries |
| `<frustrated>` | Short, exasperated human push | Voicing the listener's reaction to a clumsy bottleneck | Actual anger or yelling at the audience |
| `<sigh>` | Soft audible release of air (point-in-time event) | Resigned realization, heavy tradeoff, or exhausted scale | Decorative filler |
| `<breath>` | Subtle natural inhale (point-in-time event) | Resetting before a big shift or weighty sentence | Every sentence boundary |
| `<short_pause/>` | Brief beat (`~0.35–0.65s`) | Resetting thought, setting up contrast, tiny reveal hold | Breaking natural mid-clause grammar |
| `<pause/>` | Standard beat (`~0.65–0.9s`) | Section pivot or giving an insight a moment to land | Rapid-fire list building |

> **Self-Closing vs. Wrapper Syntax:**
> - **Event / Pause tags** mark a single moment: `<short_pause/>`, `<pause/>`, `<dramatic_pause/>`, `<breath>`, `<sigh>`, `<gasp>`, `<chuckle>`, `<laugh>`.
> - **Delivery tags** wrap a phrase or sentence: `<curious>...</curious>`, `<explaining>...</explaining>`, `<softly>...</softly>`. Note that `<playful_chuckle>...</playful_chuckle>` may also wrap a brief lighthearted line delivered with a light smile/chuckle (matching the reference style) or stand as a momentary cue.
> - In legacy/freeform notes, `<short_pause>` and `<dramatic_pause>` without `/` are equivalent to `<short_pause/>` and `<dramatic_pause/>`. Standardize on `/` for pause events inside new scripts for clean parsing.

---

## 2. Core Emotional Transition Rules

1. **Untagged Sentences Are Essential:** Roughly **20–40% of sentences should stay untagged** (or inherit natural baseline `<conversational>` delivery). If every line has a dramatic tag, *nothing* sounds expressive.
2. **Meaning Drives Emotion, Never Variety-for-Variety's-Sake:** Pick a tag only when the content *earns* that feeling. Never inject `<surprised>` on a predictable setup or `<laugh>` where nothing is genuinely funny.
3. **Contrast Creates Retention:** Adjacent sections should feel different in energy, tempo, or intimacy — e.g., playful warmth → crisp `<serious>` pivot; busy `<explaining>` → brief `<short_pause/>` → `<low_intense>` reveal.
4. **Ramp Smoothly When Needed:** Don't whip from `<laugh>` straight into grief without a brief grounding bridge or pause. Use `<short_pause/>` or an untagged reset sentence between extreme opposites.
5. **Respect Restraint Budgets (Typical Per 10 Minutes):**
   - `<excited>` / `<astonished>` / `<amazed>`: reserve for **2–4 true peaks**
   - `<playful_chuckle>` / `<chuckle>` / `<laugh>`: **1–3 earned moments**
   - `<whisper>` / `<gasp>`: **0–1 rare moments**
   - `<dramatic_pause/>`: **1–3 major pivot points**
   - `<emphatic>` / `<confident_emphasis>`: **3–5 thesis or reveal hits**

---

## 3. Sample Emotional Journeys (Vary by Topic — Never Copy Blindly)

Notice how each subject builds a **distinct emotional arc** while preserving the same narrator personality:

| Domain | Example Emotional Journey |
| :--- | :--- |
| **Technology / Engineering** | Curiosity → light surprise → grounded playfulness → empathetic frustration (bottleneck) → crisp explanation → origin astonishment → sober catch → strategic confidence → quiet reflection |
| **Deep Science / Physics** | Quiet wonder → gentle myth-busting → curious questioning → scale awe → eerie stillness (`<lower_voice>`) → careful clarity → physical dread/respect → cosmic humility |
| **Business / History** | Warm wry irony → relatable consumer friction → playful disbelief → tense boardroom stakes → crisp cause-and-effect → sober setback → calculated gamble → sharp reflection |
| **Mystery / Investigation** | Intrigued calm → contradictory clue → skeptical questioning → low-voice tension → unexpected reveal → methodical explanation → unresolved nuance → thoughtful landing |

---

## 4. Tag-Selection Quick Check

Before locking a tag onto any sentence, ask:
1. **If I read this sentence aloud to a smart friend across a table, would my face and voice actually shift here?** If no → remove the tag.
2. **Does the sentence *itself* carry the emotion even if the tag were deleted?** If not, rewrite the sentence first — never use a tag as a crutch for flat prose.
3. **Did I use this exact tag in the previous two paragraphs?** If yes, check if the beat genuinely stays in that mood (fine for extended `<explaining>`), or if it's habit.
