import type { AnalysisMode } from "../shared/types";

export interface VerificationResult {
  verified: boolean;
  missingRequirements: string[];
  followUps: string[];
}

export function verifyAnalysisCompleteness(
  response: string,
  mode?: AnalysisMode
): VerificationResult {
  const trimmed = response.trim();
  if (trimmed.length < 40) {
    return {
      verified: false,
      missingRequirements: ["Response is too short to be a complete analysis."],
      followUps: ["Please provide the complete detailed analysis covering all requested points."]
    };
  }

  const missing: string[] = [];
  const lower = trimmed.toLowerCase();

  if (mode === "comprehensive" && !lower.includes("summary")) {
    missing.push("Final summary section");
  }
  if (mode === "timeline" && !/\b\d{1,2}:\d{2}\b/.test(trimmed)) {
    missing.push("Timestamp markers (MM:SS)");
  }

  const followUps =
    missing.length > 0
      ? [`Please also include the following missing elements from the uploaded content: ${missing.join(", ")}.`]
      : [];

  return {
    verified: missing.length === 0,
    missingRequirements: missing,
    followUps
  };
}
