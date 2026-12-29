# Prompt Templates for Gemini Video Analysis

Always customize prompts to the user's specific task and include grounding rules:
- Do not invent information not supported by the video.
- Distinguish directly observed content from inference.
- Explicitly note any section that could not be analysed.

## Comprehensive Analysis
Analyse the entire uploaded video, not just its opening or selected portions:
1. Complete subject matter and major concepts.
2. Sequence of events and demonstrations.
3. Visual elements, diagrams, and on-screen text.
4. Technical procedures and important examples.
5. Important timestamps wherever available.
6. Relationships between sections.
7. Errors or inconsistencies supported by evidence.
8. Final summary.

## Technical Analysis
Perform a thorough technical analysis of the entire video:
1. Identify every component, tool, or software element shown.
2. Explain circuits, architectures, diagrams, and procedures.
3. Analyse each demonstration step by step.
4. Identify technical mistakes or inaccuracies supported by evidence.
5. Note safety warnings where relevant.

## Educational Analysis
Analyse this educational video completely:
1. Explain all concepts clearly.
2. List definitions and formulas.
3. Explain worked examples.
4. Produce concise study/revision notes.

## Timeline Analysis
Produce a chronological timeline of the entire video with `MM:SS` timestamps and concise descriptions of each important event and transition.
