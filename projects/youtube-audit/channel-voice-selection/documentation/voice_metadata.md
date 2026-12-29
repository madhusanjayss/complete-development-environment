# Verified Voice Metadata & AI Studio Availability Audit

**Audit Date:** 2026-12-29  
**Channel:** *The Bottleneck Ledger* (`20–25 min` long-form documentaries)

---

## 1. Google AI Studio (`aistudio.google.com/generate-speech`) Live Findings

- **Account State:** Authenticated (`Pro Trial`), `No API key selected` (`key_off`).
- **Active TTS Model Listed:** **`Gemini 3.8 Flash TTS`** (`gemini-3.8-flash-tts`, released Sep 23, 2026; pricing listed: Input \$0.50 / Output \$9.00).
- **Other Audio Models Visible:** `Gemini Transcribe 1`, `Gemini 3.5 Transcribe` (STT only — not TTS), `Gemini Live 1`, `Gemini 4 Live`, `Gemini Live Duplex 1` (real-time dialogue — not script-reading TTS).
- **Voice Library Capabilities:** `2,000+ voices`, explicit filters for `Language`, `Gender` (`All genders | Masculine | Feminine | Neutral`), `Pitch`, `Style`, `Use case`, plus `New voice` (Custom Voice Design) and `Remix`.
- **Verified `Gender = Masculine` English (US) Count:** **36 voices** confirmed directly inside the live picker:
  - Extended Library: `Arlo`, `Bodi`, `Brio`, `Cruz`, `Daro`, `Elio`, `Enzo`, `Finn`, `Gero`, `Jett`, `Knox`, `Koda`, `Ludo`, `Mako`, `Milo`, `Neno`, `Rami`, `Riko`, `Varo`, `Zeno`
  - Classic Prebuilt: `Achird`, `Algenib`, `Algieba`, `Alnilam`, `Charon`, `Enceladus`, `Fenrir`, `Iapetus`, `Orus`, `Puck`, `Rasalgethi`, `Sadachbia`, `Sadaltager`, `Schedar`, `Umbriel`, `Zubenelgenubi`
  - **Explicit Exclusion Caught:** **`Gacrux`** did **NOT** appear under `Gender = Masculine` (excluded from male casting!).
- **Execution Blocker Logged:** Clicking `Run` on `gemini-3.8-flash-tts` returned **HTTP `403 permission denied`** (`"Link a paid API key"` modal on `button.paid-api-key-button`). Per rules, no paid billing key was created or billed without authorization.

---

## 2. Active Audition Pool — Free Neural Male TTS Fallback (`edge-tts 7.4.3`)

*(12 explicitly `Gender=Male` English voices discovered via `edge_tts.list_voices()`; **8 diverse candidates** selected for Round 1)*

| Slot | Name | Exact Voice ID | Gender | Locale | Archetype | Official Metadata Tags |
|---|---|---|---|---|---|---|
| **A** | Christopher | `en-US-ChristopherNeural` | Male | `en-US` | Deep / Authority Cinematic | `News, Novel` · `Reliable, Authority` |
| **B** | Andrew | `en-US-AndrewNeural` | Male | `en-US` | Warm Documentary Narrator | `Conversation, Copilot` · `Warm, Confident, Authentic, Honest` |
| **C** | Brian | `en-US-BrianNeural` | Male | `en-US` | Natural Conversational | `Conversation, Copilot` · `Approachable, Casual, Sincere` |
| **D** | Roger | `en-US-RogerNeural` | Male | `en-US` | Energetic Storyteller | `News, Novel` · `Lively` |
| **E** | Steffan | `en-US-SteffanNeural` | Male | `en-US` | Mature Authoritative | `News, Novel` · `Rational` |
| **F** | Guy | `en-US-GuyNeural` | Male | `en-US` | Balanced Passionate | `News, Novel` · `Passion` |
| **G** | Eric | `en-US-EricNeural` | Male | `en-US` | Crisp Rational | `News, Novel` · `Rational` |
| **H** | Oliver | `en-GB-OliverNeural` | Male | `en-GB` | British Documentary | `General` · `Friendly, Positive` |

*Independent Audio Evaluation Engine:* **Authenticated Gemini Web (`https://gemini.google.com/app`, Pro Trial)** — direct `.wav` file upload + multimodal audio analysis (zero transcripts supplied!).
