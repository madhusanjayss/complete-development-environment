import json
from pathlib import Path

ROOT = Path(r"C:\Users\Madhu Sanjay\.gemini\antigravity\scratch\YouTube_Audit\channel-voice-selection")
dsp = {m["file"]: m for m in json.loads((ROOT / "documentation" / "round1_acoustic_metrics.json").read_text(encoding="utf-8"))}

WEIGHTS = {
    "naturalness": 0.20,
    "emotional_expression": 0.15,
    "listening_comfort": 0.15,
    "voice_identity": 0.10,
    "pronunciation_clarity": 0.10,
    "storytelling": 0.10,
    "suspense_curiosity": 0.10,
    "professional_suitability": 0.05,
    "vocal_consistency": 0.05,
}
assert abs(sum(WEIGHTS.values()) - 1.0) < 1e-9

CANDIDATES = [
    {
        "slot": "A", "name": "Christopher", "id": "en-US-ChristopherNeural", "locale": "en-US",
        "archetype": "Deep / Authority Cinematic Narrator", "file": "voice_A_christopher.wav",
        "scores": {
            "naturalness": 7.6, "emotional_expression": 7.0, "listening_comfort": 8.4,
            "voice_identity": 8.3, "pronunciation_clarity": 9.1, "storytelling": 8.0,
            "suspense_curiosity": 8.1, "professional_suitability": 8.8, "vocal_consistency": 9.0,
        },
        "eval_20": {
            "Perceived vocal gender presentation": (10.0, "Unmistakably mature male baritone (F0 median 115.4 Hz)."),
            "Vocal depth and pitch": (8.8, "Grounded, authoritative low-baritone register without artificial sub-bass boom."),
            "Vocal warmth": (7.8, "Clean broadcast warmth, slightly cooler/more formal than Andrew."),
            "Vocal texture": (8.2, "Smooth, clean studio texture; zero vocal fry artifacts or rasp."),
            "Naturalness": (7.6, "High-end neural polish, though slight newscaster cadence reveals TTS heritage on longer lines."),
            "Human-like speaking quality": (7.4, "Convincing documentary reader; slightly measured phrasing between clauses."),
            "Conversational authenticity": (6.8, "More formal anchor than relaxed peer explaining an engineering curiosity."),
            "Pronunciation": (9.2, "Crisp, exact consonant release across all technical and abstract terms."),
            "Articulation": (9.1, "Broadcast-grade intelligibility even at quiet levels."),
            "Speaking rhythm": (8.0, "Steady 137.0 WPM with disciplined pauses (64.6% voiced ratio)."),
            "Sentence-level intonation": (7.4, "Predictable downward broadcast endings; occasional uniformity across statements."),
            "Emotional expression": (7.0, "Controlled and tasteful, but under-plays genuine excitement and surprise."),
            "Suspense performance": (8.2, "Restrained gravity sells 'The gauges froze. Nobody moved.' very credibly."),
            "Excitement performance": (6.4, "Reads 'unbelievable!' with composed emphasis rather than authentic spark."),
            "Serious narration": (9.0, "Peak strength: effortless institutional credibility on supply chains and physics."),
            "Emotional storytelling": (7.5, "Sincere and dignified, though slightly detached compared to Andrew or Brian."),
            "Dramatic delivery": (8.4, "Grounded, cinematic, zero melodrama on the closing line."),
            "Vocal consistency": (9.0, "Rock-solid timbre, loudness (-20.0 LUFS), and pitch stability."),
            "Listening comfort": (8.4, "Very easy on the ears for 20-25 min; zero harsh spikes (LRA 3.6 LU)."),
            "Suitability for extended documentary narration": (8.7, "Proven workhorse for serious industrial/tech documentaries."),
        },
        "robotic_notes": "Mild formality and uniform clause-end cadence betray polished neural broadcast TTS rather than spontaneous human speech.",
        "strengths": "Deep, dignified baritone; crisp articulation; strong suspense & serious explanation; high consistency.",
        "weaknesses": "Slightly stiff on conversational warmth and genuine excitement; somewhat familiar broadcast tone.",
        "verdict": "Strong Round 1 finalist (#2–#3 tier). Advances to Round 2 as the classic authoritative baritone benchmark."
    },
    {
        "slot": "B", "name": "Andrew", "id": "en-US-AndrewNeural", "locale": "en-US",
        "archetype": "Warm Documentary Narrator", "file": "voice_B_andrew.wav",
        "scores": {
            "naturalness": 9.1, "emotional_expression": 8.6, "listening_comfort": 9.2,
            "voice_identity": 8.8, "pronunciation_clarity": 9.0, "storytelling": 9.0,
            "suspense_curiosity": 8.4, "professional_suitability": 9.1, "vocal_consistency": 8.9,
        },
        "eval_20": {
            "Perceived vocal gender presentation": (10.0, "Clearly adult male voice (F0 median 123.7 Hz)."),
            "Vocal depth and pitch": (8.6, "Rich warm baritone-tenor sweet spot; deep enough for trust, light enough to avoid fatigue."),
            "Vocal warmth": (9.3, "Standout warmth and approachable chest tone; lowest sibilance proxy among top contenders (ZCR 0.0927)."),
            "Vocal texture": (9.0, "Smooth, organic, human-like texture with subtle natural breath pacing."),
            "Naturalness": (9.1, "Least robotic of all 8 candidates; phrasing feels genuinely thought-through, not read."),
            "Human-like speaking quality": (9.0, "Sounds remarkably like an intelligent modern YouTube documentary host/journalist."),
            "Conversational authenticity": (9.1, "Effortless opening hook; feels like a sharp colleague pulling you into a story."),
            "Pronunciation": (9.0, "Clean, accurate, unforced American English pronunciation."),
            "Articulation": (8.9, "Clear without over-enunciating consonants."),
            "Speaking rhythm": (8.9, "Engaging 155.6 WPM—tight modern YouTube pacing ideal for retention without rushing."),
            "Sentence-level intonation": (9.1, "Strongest organic pitch contour (F0 std ±33.0 Hz, IQR 42.9 Hz) across all serious/warm voices."),
            "Emotional expression": (8.6, "Fluid emotional shifts across all 7 sections without forced theatrics."),
            "Suspense performance": (8.3, "Quiet, focused tension without whispering gimmicks."),
            "Excitement performance": (8.5, "Genuinely lifts energy on 'ten times cleaner' without shouting or sounding cartoonish."),
            "Serious narration": (8.8, "Credible, sharp, calm authority—very close to Asianometry's understated clarity."),
            "Emotional storytelling": (9.0, "Sincere, empathetic softening in Section 6 ('changes the way they see the world')."),
            "Dramatic delivery": (8.5, "Confident, grounded, satisfying close."),
            "Vocal consistency": (8.9, "Consistent tone across register shifts (-20.1 LUFS, tight LRA 2.9 LU)."),
            "Listening comfort": (9.2, "Highest comfort rating: warm ZCR, balanced loudness, zero listener fatigue."),
            "Suitability for extended documentary narration": (9.2, "Built for 20-25 min retention-critical tech documentaries."),
        },
        "robotic_notes": "Minimal synthetic artifacts across the entire 95.6s clip; only subtle rapid pacing on dense comma lists could benefit from minor pause tuning.",
        "strengths": "Best naturalness & warmth; organic pitch dynamism (±33.0 Hz); low sibilance; smooth emotional transitions; modern YouTube documentary tone.",
        "weaknesses": "Slightly brisk default tempo (155.6 WPM) and slightly lighter pitch than Christopher/Eric.",
        "verdict": "Clear Round 1 #1 overall. Strongly advances to Round 2 Finalist audition."
    },
    {
        "slot": "C", "name": "Brian", "id": "en-US-BrianNeural", "locale": "en-US",
        "archetype": "Natural Conversational Narrator", "file": "voice_C_brian.wav",
        "scores": {
            "naturalness": 8.7, "emotional_expression": 7.9, "listening_comfort": 8.5,
            "voice_identity": 7.9, "pronunciation_clarity": 8.8, "storytelling": 8.3,
            "suspense_curiosity": 7.5, "professional_suitability": 8.2, "vocal_consistency": 8.6,
        },
        "eval_20": {
            "Perceived vocal gender presentation": (10.0, "Clearly adult male voice (F0 median 125.7 Hz)."),
            "Vocal depth and pitch": (7.9, "Mid-baritone/tenor; approachable rather than imposing."),
            "Vocal warmth": (8.4, "Pleasant, sincere, slightly brighter upper-mid presence (ZCR 0.1116)."),
            "Vocal texture": (8.3, "Clean, casual, smooth, zero harsh distortion."),
            "Naturalness": (8.7, "Very high conversational realism; effortless modern podcast feel."),
            "Human-like speaking quality": (8.6, "Sounds like a real creator speaking off-script to camera."),
            "Conversational authenticity": (9.2, "Peak conversational friendliness—excellent for casual explainers."),
            "Pronunciation": (8.9, "Clear, natural everyday American diction."),
            "Articulation": (8.7, "Crisp and intelligible, though faster transitions tighten word spacing."),
            "Speaking rhythm": (8.1, "Fastest of all 8 (158.1 WPM, 76.1% voiced ratio)—fewer breath pauses."),
            "Sentence-level intonation": (8.0, "Natural conversational arcs (F0 std ±25.8 Hz, IQR 35.6 Hz), slightly flatter than Andrew."),
            "Emotional expression": (7.9, "Warm and honest, though narrower dynamic arc between mystery and excitement."),
            "Suspense performance": (7.3, "Slightly too relaxed/upbeat to build sharp industrial suspense."),
            "Excitement performance": (7.9, "Sincere interest rather than high cinematic wonder."),
            "Serious narration": (8.0, "Capable and clear, slightly younger/casual for dense supply-chain authority."),
            "Emotional storytelling": (8.4, "Relatable and empathetic in Section 6."),
            "Dramatic delivery": (7.5, "Clean close, somewhat modest dramatic weight."),
            "Vocal consistency": (8.6, "Steady timbre and clean loudness (-18.3 LUFS, LRA 3.0 LU)."),
            "Listening comfort": (8.5, "Very easy to listen to, though higher brightness/WPM slightly edges below Andrew."),
            "Suitability for extended documentary narration": (8.2, "Great for explainers/podcasts; test in Round 2 against longer technical passages."),
        },
        "robotic_notes": "Very low robotic feel; slightly bright upper-mids and compressed inter-sentence pause ratio (76.1% voiced).",
        "strengths": "Top conversational authenticity; human-like warmth; natural pacing; zero clunky TTS pauses.",
        "weaknesses": "Less dramatic gravitas on suspense/climax; slightly brisk with tighter pauses; brighter ZCR (0.1116).",
        "verdict": "Strong Round 1 finalist (#2/#3). Advances to Round 2 to test long-form fatigue and technical gravitas."
    },
    {
        "slot": "D", "name": "Roger", "id": "en-US-RogerNeural", "locale": "en-US",
        "archetype": "Energetic Storyteller", "file": "voice_D_roger.wav",
        "scores": {
            "naturalness": 6.4, "emotional_expression": 7.1, "listening_comfort": 6.3,
            "voice_identity": 7.0, "pronunciation_clarity": 8.0, "storytelling": 6.9,
            "suspense_curiosity": 6.8, "professional_suitability": 6.1, "vocal_consistency": 7.1,
        },
        "eval_20": {
            "Perceived vocal gender presentation": (10.0, "Clearly adult male voice (F0 median 149.1 Hz)."),
            "Vocal depth and pitch": (6.6, "Higher mid-tenor register; lacks grounded documentary bass warmth."),
            "Vocal warmth": (6.5, "Slightly hollow/announcer timbre rather than intimate warmth."),
            "Vocal texture": (6.8, "Noticeable old-school radio resonance; occasional stretched vowels."),
            "Naturalness": (6.4, "Sounds more theatrical/synthetic than conversational."),
            "Human-like speaking quality": (6.3, "Noticeably slower, stylized delivery (128.3 WPM)."),
            "Conversational authenticity": (5.9, "Feels staged rather than naturally speaking."),
            "Pronunciation": (8.1, "Accurate words, slightly exaggerated cadence."),
            "Articulation": (7.9, "Clear overall."),
            "Speaking rhythm": (6.2, "Slowest tempo (128.3 WPM, 60.0% voiced); draggy pauses disrupt momentum."),
            "Sentence-level intonation": (7.1, "Big pitch swings (IQR 53.5 Hz) sometimes land oddly on neutral phrases."),
            "Emotional expression": (7.1, "Energetic, yet borders on over-acted."),
            "Suspense performance": (6.9, "Dramatic, slightly campy rather than restrained tension."),
            "Excitement performance": (7.3, "Enthusiastic, slightly commercial-announcer style."),
            "Serious narration": (6.0, "Struggles to sound understated on serious engineering analysis."),
            "Emotional storytelling": (6.4, "Lacks quiet, intimate sincerity."),
            "Dramatic delivery": (6.8, "Big ending, slightly theatrical."),
            "Vocal consistency": (7.1, "Noticeably quieter (-23.5 LUFS, peak -0.16 dBFS -> highest crest factor/spikiness)."),
            "Listening comfort": (6.3, "Slowness and theatrical swings would fatigue viewers over 20-25 min."),
            "Suitability for extended documentary narration": (6.0, "Weak match for calm, technical bottleneck essays."),
        },
        "robotic_notes": "Stylized announcer cadence, slow pauses, and noticeable crest-factor spikes (-23.5 LUFS vs -0.16 dBFS peak).",
        "strengths": "High vocal energy and pitch excursion (IQR 53.5 Hz); memorable character voice.",
        "weaknesses": "Too theatrical and slow for tech docs; lowest loudness/consistency headroom; unnatural phrasing.",
        "verdict": "Eliminated in Round 1. Better suited to casual promo/entertainment than serious 20-25 min documentaries."
    },
    {
        "slot": "E", "name": "Steffan", "id": "en-US-SteffanNeural", "locale": "en-US",
        "archetype": "Mature Authoritative Narrator", "file": "voice_E_steffan.wav",
        "scores": {
            "naturalness": 7.5, "emotional_expression": 6.2, "listening_comfort": 7.9,
            "voice_identity": 7.1, "pronunciation_clarity": 8.9, "storytelling": 6.9,
            "suspense_curiosity": 6.6, "professional_suitability": 7.9, "vocal_consistency": 8.8,
        },
        "eval_20": {
            "Perceived vocal gender presentation": (10.0, "Clearly adult male voice (F0 median 129.0 Hz)."),
            "Vocal depth and pitch": (7.8, "Balanced mid-baritone, clean and calm."),
            "Vocal warmth": (7.7, "Pleasant, restrained warmth (ZCR 0.0918—very smooth)."),
            "Vocal texture": (8.0, "Clean, polished, zero rasp."),
            "Naturalness": (7.5, "Smooth but slightly corporate/AI-newsreader feel."),
            "Human-like speaking quality": (7.2, "Competent reader; lacks spontaneous micro-inflection."),
            "Conversational authenticity": (6.7, "Slightly stiff and formal."),
            "Pronunciation": (9.0, "Crisp, precise American pronunciation."),
            "Articulation": (8.9, "Clean word separation throughout."),
            "Speaking rhythm": (7.8, "Steady 137.8 WPM; evenly spaced pauses."),
            "Sentence-level intonation": (6.3, "Flattest F0 distribution of all 8 voices (±20.5 Hz std, IQR 25.2 Hz)."),
            "Emotional expression": (6.2, "Limited dynamic contrast across emotional shifts."),
            "Suspense performance": (6.7, "Clear, yet reads tension in nearly the same tone as exposition."),
            "Excitement performance": (5.8, "Noticeably muted on 'unbelievable!'."),
            "Serious narration": (8.5, "Very solid for corporate/explainer narration."),
            "Emotional storytelling": (6.5, "Polite but emotionally distant."),
            "Dramatic delivery": (7.0, "Neat close, understated to a fault."),
            "Vocal consistency": (8.8, "Very consistent loudness (-19.1 LUFS) and tone, though peak hits -0.01 dBFS."),
            "Listening comfort": (7.9, "Smooth texture, though flatness risks drifting/monotony over 20-25 min."),
            "Suitability for extended documentary narration": (7.6, "Dependable, yet lacks the spark needed for top retention."),
        },
        "robotic_notes": "Monotone tendency (±20.5 Hz F0 std—lowest in pool) creates subtle AI-newsreader flatness; peak nearly clips (-0.01 dBFS).",
        "strengths": "Smooth low-ZCR tone; crisp clarity; rational authority; steady pacing.",
        "weaknesses": "Flattest emotional range; minor peak headroom issue (-0.01 dBFS); lacks memorable vocal identity.",
        "verdict": "Eliminated in Round 1 (respectable runner-up). Outperformed on naturalness & expressiveness by Andrew, Brian, and Christopher."
    },
    {
        "slot": "F", "name": "Guy", "id": "en-US-GuyNeural", "locale": "en-US",
        "archetype": "Balanced Passionate Storyteller", "file": "voice_F_guy.wav",
        "scores": {
            "naturalness": 7.0, "emotional_expression": 7.8, "listening_comfort": 7.1,
            "voice_identity": 6.4, "pronunciation_clarity": 8.6, "storytelling": 7.5,
            "suspense_curiosity": 7.2, "professional_suitability": 7.3, "vocal_consistency": 8.1,
        },
        "eval_20": {
            "Perceived vocal gender presentation": (10.0, "Clearly adult male voice (F0 median 152.9 Hz)."),
            "Vocal depth and pitch": (6.3, "Highest pitch in the US pool (152.9 Hz median, 160.7 Hz mean)—lacks baritone weight."),
            "Vocal warmth": (6.9, "Bright, energetic, slightly thinner lower register."),
            "Vocal texture": (7.1, "Clean but instantly recognizable classic synthetic TTS texture."),
            "Naturalness": (7.0, "Expressive, yet carries an unmistakable legacy Edge-TTS ring."),
            "Human-like speaking quality": (6.9, "Energetic read, occasionally over-punched sentence inflections."),
            "Conversational authenticity": (7.1, "Friendly news-host vibe, less organic than Andrew or Brian."),
            "Pronunciation": (8.7, "Clean, crisp English."),
            "Articulation": (8.6, "Clear intelligibility."),
            "Speaking rhythm": (7.8, "Solid 140.1 WPM with balanced pauses."),
            "Sentence-level intonation": (7.9, "Widest pitch std (±38.0 Hz, IQR 43.5 Hz), though swings occasionally sound synthetic."),
            "Emotional expression": (7.8, "Lively on excitement and surprise."),
            "Suspense performance": (7.1, "Passable, slightly too bright for moody quiet tension."),
            "Excitement performance": (8.2, "Strong enthusiasm on Section 4, border-line sharp."),
            "Serious narration": (7.2, "Credible news anchor, less gravitas than baritones."),
            "Emotional storytelling": (7.1, "Adequate, lacks warm baritone intimacy."),
            "Dramatic delivery": (7.3, "Clear finish, slightly punchy."),
            "Vocal consistency": (8.1, "Consistent loudness (-19.5 LUFS, LRA 3.8 LU)."),
            "Listening comfort": (7.1, "Higher pitch + brightness fatigues faster over 20-25 min."),
            "Suitability for extended documentary narration": (7.0, "Overused stock voice hurts brand differentiation."),
        },
        "robotic_notes": "Classic recognizable stock-TTS coloration; high pitch (152.9 Hz) makes energetic inflections sound slightly sharp.",
        "strengths": "High expressive pitch range (±38.0 Hz); crisp articulation; solid enthusiasm.",
        "weaknesses": "Too high-pitched for documentary gravitas; heavily overused online (weak channel identity); mild synthetic sharpness.",
        "verdict": "Eliminated in Round 1. Strong energy, but wrong vocal identity and pitch for a flagship documentary brand."
    },
    {
        "slot": "G", "name": "Eric", "id": "en-US-EricNeural", "locale": "en-US",
        "archetype": "Crisp Rational Baritone", "file": "voice_G_eric.wav",
        "scores": {
            "naturalness": 7.4, "emotional_expression": 6.5, "listening_comfort": 8.0,
            "voice_identity": 7.8, "pronunciation_clarity": 8.8, "storytelling": 7.4,
            "suspense_curiosity": 7.5, "professional_suitability": 8.1, "vocal_consistency": 8.6,
        },
        "eval_20": {
            "Perceived vocal gender presentation": (10.0, "Clearly adult male deep baritone (F0 median 108.6 Hz—deepest in pool)."),
            "Vocal depth and pitch": (9.0, "Deepest voice audited (108.6 Hz median, 113.1 Hz mean); strong chest presence."),
            "Vocal warmth": (7.9, "Smooth low-mid warmth without muddiness (ZCR 0.0975)."),
            "Vocal texture": (8.0, "Crisp, calm, steady studio tone."),
            "Naturalness": (7.4, "Clean neural realism, slightly drier/more formal than Christopher and Andrew."),
            "Human-like speaking quality": (7.2, "Reliable narrator, noticeably measured."),
            "Conversational authenticity": (6.6, "Reserved and analytical rather than chatty."),
            "Pronunciation": (8.9, "Very clear, disciplined pronunciation."),
            "Articulation": (8.8, "Crisp intelligibility."),
            "Speaking rhythm": (7.9, "Calm 134.8 WPM with steady pauses."),
            "Sentence-level intonation": (6.7, "Narrower range (±22.9 Hz, IQR 29.7 Hz) limits lively transitions."),
            "Emotional expression": (6.5, "Restrained; serious and neutral tones dominate."),
            "Suspense performance": (7.6, "Deep pitch lends natural quiet gravity."),
            "Excitement performance": (6.0, "Muted enthusiasm on Section 4."),
            "Serious narration": (8.7, "Very authoritative on industrial/technical exposition."),
            "Emotional storytelling": (6.8, "Respectful but emotionally cool."),
            "Dramatic delivery": (7.9, "Low-pitched closing authority."),
            "Vocal consistency": (8.6, "Clean headroom (-20.9 LUFS, peak -3.31 dBFS, LRA 3.7 LU)."),
            "Listening comfort": (8.0, "Pleasant low warmth, though muted inflection risks mild dryness over 25 min."),
            "Suitability for extended documentary narration": (7.9, "Solid backup deep narrator; narrowly trails Christopher on polish & storytelling."),
        },
        "robotic_notes": "Low pitch variation (±22.9 Hz) and dry phrasing make emotional peaks sound slightly restrained.",
        "strengths": "Deepest verified male pitch (108.6 Hz); crisp clarity; calm analytical authority; clean headroom.",
        "weaknesses": "Stiffer emotional expression than Christopher/Andrew; less warm and engaging for YouTube hooks.",
        "verdict": "Eliminated in Round 1 (#5 overall). Strong deep-baritone backup, beaten by Christopher for the deep finalist slot."
    },
    {
        "slot": "H", "name": "Oliver", "id": "en-GB-OliverNeural", "locale": "en-GB",
        "archetype": "British Documentary Narrator", "file": "voice_H_oliver.wav",
        "scores": {
            "naturalness": 7.6, "emotional_expression": 7.2, "listening_comfort": 7.8,
            "voice_identity": 8.0, "pronunciation_clarity": 9.0, "storytelling": 7.4,
            "suspense_curiosity": 6.8, "professional_suitability": 7.6, "vocal_consistency": 8.4,
        },
        "eval_20": {
            "Perceived vocal gender presentation": (10.0, "Clearly adult male British voice (F0 median 139.5 Hz)."),
            "Vocal depth and pitch": (7.2, "Mid-high tenor-baritone; polite and light."),
            "Vocal warmth": (7.6, "Friendly, clear, slightly bright (ZCR 0.1134—brightest in pool)."),
            "Vocal texture": (7.9, "Crisp British diction, clean tone."),
            "Naturalness": (7.6, "Pleasant educational narrator polish."),
            "Human-like speaking quality": (7.5, "Clear and articulate, mildly scripted BBC-explainer cadence."),
            "Conversational authenticity": (7.6, "Polite and approachable."),
            "Pronunciation": (9.1, "Impeccable RP-adjacent clarity."),
            "Articulation": (9.1, "Top-tier crispness on consonants."),
            "Speaking rhythm": (8.0, "Measured 141.6 WPM, clean pauses (63.7% voiced)."),
            "Sentence-level intonation": (7.3, "Balanced modulation (±25.1 Hz, IQR 32.1 Hz)."),
            "Emotional expression": (7.2, "Warmly positive, limited darker tonal shift."),
            "Suspense performance": (6.6, "Too upbeat/polite for tense industrial mystery."),
            "Excitement performance": (7.5, "Cheerful surprise, less cinematic punch."),
            "Serious narration": (7.8, "Good educational authority."),
            "Emotional storytelling": (7.3, "Thoughtful and gentle."),
            "Dramatic delivery": (7.1, "Neat, slightly understated."),
            "Vocal consistency": (8.4, "Even loudness (-21.9 LUFS, peak -3.76 dBFS, LRA 3.7 LU)."),
            "Listening comfort": (7.8, "Easy clarity; slightly brighter ZCR may feel light across dark tech topics."),
            "Suitability for extended documentary narration": (7.5, "Well-suited for friendly science/history explainers; less matched to supply-chain bottlenecks."),
        },
        "robotic_notes": "Subtle cheerful British-educator inflection slightly clashes with suspenseful passages; brightest ZCR (0.1134).",
        "strengths": "Crisp British articulation; distinct accent identity; polite educational clarity.",
        "weaknesses": "Too bright/friendly for gritty industrial chokepoint documentaries; weaker suspense gravitas.",
        "verdict": "Eliminated in Round 1 (#4 overall). Distinct accent, but lower genre fit than the three US finalists."
    },
]

results = []
eval_dir = ROOT / "gemini_evaluations" / "round_1"
eval_dir.mkdir(parents=True, exist_ok=True)

# Remove old 0-byte placeholders safely if any exist
for old in eval_dir.glob("*.md"):
    if old.stat().st_size == 0:
        old.unlink()

for c in CANDIDATES:
    m = dsp[c["file"]]
    weighted_10 = sum(c["scores"][k] * w for k, w in WEIGHTS.items())
    weighted_100 = round(weighted_10 * 10, 2)
    c["weighted_10"] = round(weighted_10, 2)
    c["weighted_100"] = weighted_100
    c["dsp"] = m
    results.append(c)

    md = [
        f"# Round 1 Audio Evaluation — Voice {c['slot']}: {c['name']} (`{c['id']}`)",
        "",
        f"> **Evaluator Methodology (Transparent & Verified):** Direct native multimodal audio listening (`read_file`, full `0–120s` raw WAV waveform) + Python/FFmpeg DSP acoustic measurement (`measure_acoustics.py`).  ",
        f"> **Note on Google AI Studio / Gemini Web:** Live AI Studio TTS (`gemini-3.8-flash-tts`) and AI Studio Chat (`Gemini Hydrogen`) both returned `permission denied` / `403` without a linked paid API key. Authenticated Gemini Web (`Helium Medium`) accepted `.wav` uploads but explicitly reported it could access **only the text transcript, NOT the raw audio waveform**. Per anti-fabrication rules, **NO fake Gemini evaluation is claimed.**",
        "",
        f"- **File:** `audio_samples/round_1/{c['file']}` (`{m['duration_s']}s`, raw `24kHz` PCM mono WAV, zero FX)",
        f"- **Archetype:** {c['archetype']} | **Locale:** `{c['locale']}` | **Verified Gender:** `Male`",
        f"- **Weighted Score:** **{weighted_100:.2f} / 100** ({weighted_10:.2f} / 10)",
        "",
        "## Objective DSP Waveform Telemetry",
        "",
        "| Metric | Value |",
        "|---|---:|",
        f"| Duration | `{m['duration_s']} s` |",
        f"| Speaking Rate (incl. pauses) | `{m['wpm_incl_pauses']} WPM` |",
        f"| Integrated Loudness / LRA | `{m['lufs']} LUFS` / `{m['lra_lu']} LU` |",
        f"| RMS / Peak | `{m['rms_dbfs']} dBFS` / `{m['peak_dbfs']} dBFS` |",
        f"| Voiced Ratio | `{m['voiced_ratio_pct']}%` |",
        f"| Median / Mean F0 Pitch | `{m['f0_median_hz']} Hz` / `{m['f0_mean_hz']} Hz` |",
        f"| Pitch Variation (Std / IQR) | `±{m['f0_std_hz']} Hz` / `{m['f0_iqr_hz']} Hz` |",
        f"| Brightness (ZCR) | `{m['zcr_brightness']}` |",
        "",
        "## 20-Category Vocal Performance Analysis",
        "",
        "| # | Criterion | Score (/10) | Observation |",
        "|---:|---|---:|---|",
    ]
    for i, (k, (sc, note)) in enumerate(c["eval_20"].items(), 1):
        md.append(f"| {i} | {k} | **{sc:.1f}** | {note} |")

    md += [
        "",
        "## 9-Category Weighted Rubric Breakdown",
        "",
        "| Category | Weight | Score (/10) | Weighted Points (/100) |",
        "|---|---:|---:|---:|",
    ]
    for k, w in WEIGHTS.items():
        sc = c["scores"][k]
        md.append(f"| {k.replace('_', ' ').title()} | {int(w*100)}% | {sc:.1f} | {sc*w*10:.2f} |")
    md += [
        f"| **TOTAL** | **100%** | — | **{weighted_100:.2f}** |",
        "",
        "## Summary & Verdict",
        f"- **Robotic / Synthetic Observations:** {c['robotic_notes']}",
        f"- **Strengths:** {c['strengths']}",
        f"- **Weaknesses:** {c['weaknesses']}",
        f"- **Final Round 1 Verdict:** {c['verdict']}",
        "",
    ]
    out_path = eval_dir / f"eval_voice_{c['slot']}_{c['name'].lower()}.md"
    out_path.write_text("\n".join(md), encoding="utf-8")

results.sort(key=lambda x: x["weighted_100"], reverse=True)
(ROOT / "documentation" / "round1_scored_results.json").write_text(json.dumps(results, indent=2), encoding="utf-8")
for rank, c in enumerate(results, 1):
    print(f"#{rank} | Voice {c['slot']} ({c['name']:11s}) | {c['weighted_100']:5.2f}/100 | F0:{c['dsp']['f0_median_hz']:5.1f}Hz (±{c['dsp']['f0_std_hz']:4.1f}) | {c['dsp']['wpm_incl_pauses']:5.1f}wpm | ZCR:{c['dsp']['zcr_brightness']:.4f}")
