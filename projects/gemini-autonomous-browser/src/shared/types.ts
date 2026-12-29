export type TaskState =
  | "queued"
  | "preparing"
  | "validating_file"
  | "opening_gemini"
  | "uploading"
  | "processing"
  | "submitting_prompt"
  | "generating"
  | "extracting"
  | "verifying"
  | "completed"
  | "failed"
  | "cancelled";

export type AnalysisMode =
  | "comprehensive"
  | "educational"
  | "technical"
  | "timeline"
  | "tutorial"
  | "critical"
  | "qa"
  | "transcription";

export type ModalityType = "text" | "video" | "audio" | "image" | "pdf" | "document" | "multifile";

export type VideoProvider = "auto" | "ai_studio" | "gemini_web";

export interface AppConfig {
  geminiUrl: string;
  aiStudioUrl: string;
  flowUrl: string;
  notebookLmUrl: string;
  api: {
    host: string;
    port: number;
    maxRequestBodyBytes: number;
  };
  browser: {
    cdpPort: number;
    partition: string;
    defaultTimeoutMs: number;
    uploadTimeoutMs: number;
    processingTimeoutMs: number;
    generationTimeoutMs: number;
    maxParallelTabs: number;
  };
  aiStudio: {
    enabled: boolean;
    defaultSystemInstructions: string;
    useStructuredOutputsByDefault: boolean;
    tokenLimitThreshold: number;
    fallbackToGeminiWebOnLimit: boolean;
  };
  security: {
    allowedFileExtensions: string[];
    requireAuthToken: boolean;
    blockCookieExtraction: boolean;
  };
  multimodal: {
    video: {
      maxDirectUploadMb: number;
      segmentDurationSeconds: number;
    };
  };
}

export interface FileMetadata {
  filePath: string;
  fileName: string;
  extension: string;
  sizeBytes: number;
  sizeMb: number;
  modality: ModalityType;
  mimeType: string;
  accessible: boolean;
  durationSeconds?: number;
  width?: number;
  height?: number;
  codec?: string;
  hasAudio?: boolean;
  ffprobeAvailable?: boolean;
}

export interface SessionRecord {
  localSessionId: string;
  geminiConversationId?: string;
  geminiConversationUrl?: string;
  title: string;
  createdAt: string;
  lastActiveAt: string;
  archived: boolean;
  status: "active" | "idle" | "archived";
  attachedFiles: FileMetadata[];
  taskIds: string[];
}

export interface TaskEvent {
  timestamp: string;
  state: TaskState;
  message: string;
  progress?: number;
  meta?: Record<string, unknown>;
}

export interface TaskRecord {
  id: string;
  type: ModalityType;
  mode?: AnalysisMode;
  provider?: VideoProvider;
  providerUsed?: "ai_studio" | "gemini_web" | "cache";
  state: TaskState;
  sessionId?: string;
  conversationId?: string;
  instructions: string;
  constructedPrompt?: string;
  systemInstructions?: string;
  structuredSchema?: Record<string, unknown>;
  synthesizeWithGeminiWeb?: boolean;
  synthesisGoal?: string;
  files: string[];
  fileMetadata: FileMetadata[];
  progress: number;
  createdAt: string;
  updatedAt: string;
  startedAt?: string;
  completedAt?: string;
  result?: {
    response: string;
    structuredData?: unknown;
    synthesis?: string;
    tokensUsed?: number;
    providerUsed?: "ai_studio" | "gemini_web" | "cache";
    fallbackReason?: string;
    followUps?: string[];
    verified: boolean;
    missingRequirements?: string[];
    extractedAt: string;
    sourceUrl?: string;
  };
  error?: {
    code: string;
    message: string;
    recoverable: boolean;
    details?: unknown;
  };
  events: TaskEvent[];
}

export interface BrowserStatus {
  running: boolean;
  cdpConnected: boolean;
  currentUrl: string;
  pageTitle: string;
  tabCount: number;
  activeTabIndex: number;
  isLoading: boolean;
  canGoBack: boolean;
  canGoForward: boolean;
}

export interface GeminiStatus {
  url: string;
  onGemini: boolean;
  authenticated: boolean;
  ready: boolean;
  generating: boolean;
  uploading: boolean;
  processingAttachment: boolean;
  currentConversationId?: string;
  currentConversationTitle?: string;
  lastCheckedAt: string;
  error?: string;
}

export interface AiStudioStatus {
  url: string;
  onAiStudio: boolean;
  authenticated: boolean;
  ready: boolean;
  generating: boolean;
  tokenCount?: number;
  limitReached: boolean;
  limitReason?: string;
  structuredOutputsEnabled: boolean;
  lastCheckedAt: string;
  error?: string;
}

export interface FlowStatus {
  url: string;
  onFlow: boolean;
  authenticated: boolean;
  ready: boolean;
  generating: boolean;
  creditLimitReached: boolean;
  creditWarning?: string;
  lastCheckedAt: string;
  error?: string;
}

export interface FlowGenerationResult {
  type: "image" | "video";
  prompt: string;
  mediaUrls: string[];
  downloadedFiles: string[];
  sourceUrl: string;
  generatedAt: string;
}

export interface NotebookLmStatus {
  url: string;
  onNotebookLm: boolean;
  authenticated: boolean;
  ready: boolean;
  inNotebook: boolean;
  generating: boolean;
  lastCheckedAt: string;
  error?: string;
}

export interface NotebookLmNotebookSummary {
  id: string;
  title: string;
  url: string;
}

export interface AgentEvent {
  type:
    | "browser.status"
    | "gemini.status"
    | "aistudio.status"
    | "flow.status"
    | "notebooklm.status"
    | "task.updated"
    | "task.upload.completed"
    | "task.processing.completed"
    | "task.generation.started"
    | "task.generation.completed"
    | "task.fallback"
    | "task.synthesis.completed"
    | "task.error"
    | "log";
  timestamp: string;
  payload: Record<string, unknown>;
}

export interface AppErrorPayload {
  code: string;
  message: string;
  recoverable: boolean;
  details?: unknown;
}
