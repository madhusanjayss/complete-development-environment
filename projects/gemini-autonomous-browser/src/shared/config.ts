import * as fs from "node:fs";
import * as path from "node:path";
import type { AppConfig } from "./types";

const DEFAULT_CONFIG: AppConfig = {
  geminiUrl: "https://gemini.google.com/",
  aiStudioUrl: "https://aistudio.google.com/prompts/new_chat",
  flowUrl: "https://labs.google/fx/tools/flow",
  notebookLmUrl: "https://notebooklm.google.com/",
  api: {
    host: "127.0.0.1",
    port: 47891,
    maxRequestBodyBytes: 10 * 1024 * 1024
  },
  browser: {
    cdpPort: 9223,
    partition: "persist:gemini-autonomous-browser",
    defaultTimeoutMs: 30_000,
    uploadTimeoutMs: 300_000,
    processingTimeoutMs: 600_000,
    generationTimeoutMs: 600_000,
    maxParallelTabs: 4
  },
  aiStudio: {
    enabled: true,
    defaultSystemInstructions:
      "You are a concise, evidence-grounded multimodal video analyst. Report only directly observed video/audio content with MM:SS timestamps. Distinguish observation from inference. Keep output compact and structured to minimize token consumption.",
    useStructuredOutputsByDefault: true,
    tokenLimitThreshold: 900_000,
    fallbackToGeminiWebOnLimit: true
  },
  security: {
    allowedFileExtensions: [
      ".mp4", ".mov", ".webm", ".mkv", ".avi",
      ".mp3", ".wav", ".m4a", ".ogg", ".flac",
      ".png", ".jpg", ".jpeg", ".webp", ".gif",
      ".pdf", ".txt", ".md", ".csv", ".doc", ".docx"
    ],
    requireAuthToken: true,
    blockCookieExtraction: true
  },
  multimodal: {
    video: {
      maxDirectUploadMb: 2048,
      segmentDurationSeconds: 600
    }
  }
};

export function loadConfig(configPath?: string): AppConfig {
  const target = configPath ?? path.resolve(process.cwd(), "config", "default.json");
  if (!fs.existsSync(target)) {
    return DEFAULT_CONFIG;
  }
  try {
    const raw = fs.readFileSync(target, "utf8");
    const parsed = JSON.parse(raw) as Partial<AppConfig>;
    return {
      ...DEFAULT_CONFIG,
      ...parsed,
      api: { ...DEFAULT_CONFIG.api, ...parsed.api },
      browser: { ...DEFAULT_CONFIG.browser, ...parsed.browser },
      aiStudio: { ...DEFAULT_CONFIG.aiStudio, ...parsed.aiStudio },
      security: { ...DEFAULT_CONFIG.security, ...parsed.security },
      multimodal: {
        ...DEFAULT_CONFIG.multimodal,
        video: {
          ...DEFAULT_CONFIG.multimodal.video,
          ...parsed.multimodal?.video
        }
      }
    };
  } catch {
    return DEFAULT_CONFIG;
  }
}
