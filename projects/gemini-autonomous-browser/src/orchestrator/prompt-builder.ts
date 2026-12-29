import type { AnalysisMode, FileMetadata, ModalityType } from "../shared/types";

export function buildAnalysisPrompt(params: {
  modality: ModalityType;
  mode?: AnalysisMode;
  instructions: string;
  files?: FileMetadata[];
}): string {
  const { modality, mode = "comprehensive", instructions, files = [] } = params;

  if (modality === "text") {
    return instructions.trim();
  }

  const fileList =
    files.length > 0
      ? `Attached files: ${files
          .map((f) => `${f.fileName} (${f.sizeMb} MB${f.durationSeconds ? `, ${f.durationSeconds}s` : ""})`)
          .join(", ")}.`
      : "";

  const groundingRules = [
    "Do not invent information that is not supported by the uploaded content.",
    "Distinguish directly observed content from inference.",
    "If any section cannot be analysed, clearly state which part and why."
  ].join(" ");

  if (modality === "video") {
    const modeDirectives: Record<AnalysisMode, string> = {
      comprehensive: `Analyse the entire uploaded video, not just its opening or selected portions.
1. Explain the complete subject matter.
2. Identify all major concepts.
3. Explain the sequence of events.
4. Identify important demonstrations.
5. Explain visual elements and diagrams.
6. Describe relevant on-screen text.
7. Explain technical procedures.
8. Identify important examples.
9. Identify important timestamps wherever available.
10. Explain the relationship between different sections.
11. Identify errors or inconsistencies when supported by evidence.
12. Provide a comprehensive final summary.`,
      educational: `Analyse this educational video completely:
1. Explain all concepts clearly.
2. List definitions and formulas.
3. Explain worked examples.
4. Extract key lessons and revision notes.`,
      technical: `Perform a technical analysis of the entire video:
1. Identify all components, hardware, or software tools shown.
2. Explain circuits, architectures, diagrams, and technical procedures.
3. Analyse demonstrations step by step.
4. Identify any technical mistakes or inaccuracies supported by evidence.`,
      timeline: `Produce a chronological timeline analysis of the entire video with timestamps and concise descriptions of each important event.`,
      tutorial: `Extract a complete step-by-step tutorial from the video:
1. Required tools/prerequisites.
2. Each operation in exact order.
3. Warnings, common mistakes, and tips.`,
      critical: `Critically evaluate the claims made in the video. Identify contradictions, check internal consistency, and distinguish facts from opinions.`,
      qa: `Answer the user's specific questions directly and accurately based on the uploaded video.`,
      transcription: `Extract the available spoken content with timestamps where possible and explain the material clearly. Only claim a complete transcription if you actually observed the full speech.`
    };

    return [
      modeDirectives[mode],
      fileList,
      `User task: ${instructions}`,
      groundingRules
    ]
      .filter(Boolean)
      .join("\n\n");
  }

  return [
    `Analyse the uploaded ${modality} file(s) thoroughly.`,
    fileList,
    `User task: ${instructions}`,
    groundingRules
  ]
    .filter(Boolean)
    .join("\n\n");
}
