import type { AnalysisMode } from "../shared/types";

/**
 * Valid OpenAPI 3.0 schema objects accepted by Google AI Studio's
 * "Structured outputs" Code Editor (includes propertyOrdering for compact, deterministic output).
 */
export const VIDEO_STRUCTURED_SCHEMAS: Record<AnalysisMode, Record<string, unknown>> = {
  comprehensive: {
    type: "object",
    properties: {
      summary: { type: "string" },
      key_concepts: { type: "array", items: { type: "string" } },
      timeline: {
        type: "array",
        items: {
          type: "object",
          properties: {
            timestamp: { type: "string" },
            event: { type: "string" }
          },
          propertyOrdering: ["timestamp", "event"]
        }
      },
      visuals_and_text: { type: "array", items: { type: "string" } },
      issues_or_limitations: { type: "array", items: { type: "string" } }
    },
    propertyOrdering: ["summary", "key_concepts", "timeline", "visuals_and_text", "issues_or_limitations"]
  },
  educational: {
    type: "object",
    properties: {
      topic: { type: "string" },
      concepts: { type: "array", items: { type: "string" } },
      definitions_and_formulas: { type: "array", items: { type: "string" } },
      examples: { type: "array", items: { type: "string" } },
      revision_notes: { type: "array", items: { type: "string" } }
    },
    propertyOrdering: ["topic", "concepts", "definitions_and_formulas", "examples", "revision_notes"]
  },
  technical: {
    type: "object",
    properties: {
      summary: { type: "string" },
      components_and_tools: { type: "array", items: { type: "string" } },
      procedures: { type: "array", items: { type: "string" } },
      technical_mistakes: { type: "array", items: { type: "string" } },
      safety_warnings: { type: "array", items: { type: "string" } }
    },
    propertyOrdering: ["summary", "components_and_tools", "procedures", "technical_mistakes", "safety_warnings"]
  },
  timeline: {
    type: "object",
    properties: {
      events: {
        type: "array",
        items: {
          type: "object",
          properties: {
            timestamp: { type: "string" },
            description: { type: "string" }
          },
          propertyOrdering: ["timestamp", "description"]
        }
      }
    },
    propertyOrdering: ["events"]
  },
  tutorial: {
    type: "object",
    properties: {
      goal: { type: "string" },
      prerequisites: { type: "array", items: { type: "string" } },
      steps: { type: "array", items: { type: "string" } },
      warnings_and_mistakes: { type: "array", items: { type: "string" } }
    },
    propertyOrdering: ["goal", "prerequisites", "steps", "warnings_and_mistakes"]
  },
  critical: {
    type: "object",
    properties: {
      claims: { type: "array", items: { type: "string" } },
      evidence_observed: { type: "array", items: { type: "string" } },
      contradictions_or_errors: { type: "array", items: { type: "string" } },
      verdict: { type: "string" }
    },
    propertyOrdering: ["claims", "evidence_observed", "contradictions_or_errors", "verdict"]
  },
  qa: {
    type: "object",
    properties: {
      answer: { type: "string" },
      supporting_timestamps: { type: "array", items: { type: "string" } },
      limitations: { type: "string" }
    },
    propertyOrdering: ["answer", "supporting_timestamps", "limitations"]
  },
  transcription: {
    type: "object",
    properties: {
      complete: { type: "boolean" },
      segments: {
        type: "array",
        items: {
          type: "object",
          properties: {
            timestamp: { type: "string" },
            text: { type: "string" }
          },
          propertyOrdering: ["timestamp", "text"]
        }
      },
      explanation: { type: "string" }
    },
    propertyOrdering: ["complete", "segments", "explanation"]
  }
};

export function getSchemaForMode(
  mode: AnalysisMode = "comprehensive",
  customSchema?: Record<string, unknown>
): Record<string, unknown> {
  if (customSchema && typeof customSchema === "object") {
    return customSchema;
  }
  return VIDEO_STRUCTURED_SCHEMAS[mode] ?? VIDEO_STRUCTURED_SCHEMAS.comprehensive;
}

export function validateStructuredSchema(schema: unknown): { valid: boolean; error?: string } {
  if (!schema || typeof schema !== "object" || Array.isArray(schema)) {
    return { valid: false, error: "Schema must be a JSON object." };
  }
  const obj = schema as Record<string, unknown>;
  if (obj.type !== "object" || !obj.properties || typeof obj.properties !== "object") {
    return { valid: false, error: 'Schema must include "type": "object" and a "properties" object.' };
  }
  return { valid: true };
}
