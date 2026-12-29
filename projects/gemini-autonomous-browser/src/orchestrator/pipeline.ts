import * as crypto from "node:crypto";
import { EventEmitter } from "node:events";
import * as fs from "node:fs";
import type { AiStudioController } from "../ai-studio/controller";
import { getSchemaForMode } from "../ai-studio/schemas";
import type { GeminiController } from "../gemini/controller";
import type { MultimodalFileInspector } from "../multimodal/file-inspector";
import { AppError, ErrorCodes } from "../shared/errors";
import type {
  AgentEvent,
  AnalysisMode,
  AppConfig,
  TaskRecord,
  VideoProvider
} from "../shared/types";
import type { LocalDatabase } from "../storage/database";
import type { TaskHistoryStore } from "../storage/task-history";
import { buildAnalysisPrompt } from "./prompt-builder";
import type { TabPool } from "./tab-pool";
import { verifyAnalysisCompleteness } from "./verifier";

export interface HybridVideoRequest {
  filePath: string;
  instructions: string;
  mode?: AnalysisMode;
  provider?: VideoProvider;
  systemInstructions?: string;
  structuredSchema?: Record<string, unknown>;
  useStructuredOutput?: boolean;
  synthesizeWithGeminiWeb?: boolean;
  synthesisGoal?: string;
  skipCache?: boolean;
}

export interface BatchVideoRequest {
  videos: HybridVideoRequest[];
  synthesizeCombinedInGeminiWeb?: boolean;
  synthesisGoal?: string;
}

/**
 * Primary engine: Google AI Studio (with optional System Instructions & Structured Outputs JSON schema).
 * Fallback engine: Gemini Web (automatically triggered on AI Studio token/quota/rate limit errors).
 * Parallelism: Up to 4 videos concurrently via TabPool.
 * Stage 2: Optionally feeds compact AI Studio structured output into Gemini Web for narrative/story guidance.
 */
export class HybridVideoPipeline extends EventEmitter {
  constructor(
    private readonly config: AppConfig,
    private readonly aiStudio: AiStudioController,
    private readonly gemini: GeminiController,
    private readonly tabPool: TabPool,
    private readonly inspector: MultimodalFileInspector,
    private readonly db: LocalDatabase,
    private readonly history: TaskHistoryStore
  ) {
    super();
  }

  private emitAgentEvent(type: AgentEvent["type"], payload: Record<string, unknown>): void {
    this.emit("agent-event", {
      type,
      timestamp: new Date().toISOString(),
      payload
    } satisfies AgentEvent);
  }

  public computeCacheKey(req: HybridVideoRequest): string | null {
    try {
      const stat = fs.statSync(req.filePath);
      const schemaKey = req.structuredSchema
        ? JSON.stringify(req.structuredSchema)
        : req.useStructuredOutput !== false
        ? req.mode || "comprehensive"
        : "plain";
      const raw = [
        req.filePath,
        stat.size,
        Math.round(stat.mtimeMs),
        req.mode || "comprehensive",
        req.instructions.trim(),
        schemaKey
      ].join("|");
      return `video_cache:${crypto.createHash("sha256").update(raw).digest("hex")}`;
    } catch {
      return null;
    }
  }

  public async analyzeSingle(req: HybridVideoRequest): Promise<TaskRecord> {
    const mode = req.mode ?? "comprehensive";
    const provider: VideoProvider = req.provider ?? (this.config.aiStudio.enabled ? "auto" : "gemini_web");
    const now = new Date().toISOString();

    const task: TaskRecord = {
      id: crypto.randomUUID(),
      type: "video",
      mode,
      provider,
      state: "queued",
      instructions: req.instructions,
      systemInstructions: req.systemInstructions ?? this.config.aiStudio.defaultSystemInstructions,
      structuredSchema:
        req.useStructuredOutput !== false && this.config.aiStudio.useStructuredOutputsByDefault
          ? getSchemaForMode(mode, req.structuredSchema)
          : undefined,
      synthesizeWithGeminiWeb: req.synthesizeWithGeminiWeb,
      synthesisGoal: req.synthesisGoal,
      files: [req.filePath],
      fileMetadata: [],
      progress: 0,
      createdAt: now,
      updatedAt: now,
      events: [{ timestamp: now, state: "queued", message: "Queued for hybrid video pipeline.", progress: 0 }]
    };

    const setState = (state: TaskRecord["state"], message: string, progress: number) => {
      task.state = state;
      task.progress = progress;
      task.events.push({ timestamp: new Date().toISOString(), state, message, progress });
      this.history.save(task);
      this.emitAgentEvent("task.updated", { taskId: task.id, state, progress, message });
    };

    this.history.save(task);
    task.startedAt = new Date().toISOString();

    try {
      // 1. Validate local file
      setState("validating_file", `Inspecting ${req.filePath}`, 10);
      const meta = await this.inspector.inspect(req.filePath);
      task.fileMetadata = [meta];

      // 2. Cache check (0 tokens!)
      const cacheKey = req.skipCache ? null : this.computeCacheKey(req);
      if (cacheKey) {
        const cached = this.db.getCache<{ response: string; structuredData?: unknown; tokensUsed?: number; sourceUrl?: string }>(cacheKey);
        if (cached) {
          task.providerUsed = "cache";
          task.result = {
            ...cached,
            providerUsed: "cache",
            verified: true,
            extractedAt: new Date().toISOString()
          };
          if (req.synthesizeWithGeminiWeb) {
            task.result.synthesis = await this.synthesizeInGeminiWeb(
              [{ fileName: meta.fileName, output: cached.response }],
              req.synthesisGoal || req.instructions
            );
          }
          task.completedAt = new Date().toISOString();
          setState("completed", "Served from local video analysis cache (0 tokens used).", 100);
          return task;
        }
      }

      const prompt = buildAnalysisPrompt({
        modality: "video",
        mode,
        instructions: req.instructions,
        files: [meta]
      });
      task.constructedPrompt = prompt;

      let responseText = "";
      let structuredData: unknown;
      let tokensUsed: number | undefined;
      let sourceUrl: string | undefined;
      let providerUsed: "ai_studio" | "gemini_web" = "ai_studio";
      let fallbackReason: string | undefined;

      // 3. Stage 1: Primary = Google AI Studio (in its own pooled tab)
      if (provider === "ai_studio" || provider === "auto") {
        setState("opening_gemini", "Opening Google AI Studio worker tab...", 25);
        try {
          const studioResult = await this.tabPool.withTab(this.config.aiStudioUrl, async (page) => {
            setState("uploading", `Uploading '${meta.fileName}' to Google AI Studio...`, 40);
            const result = await this.aiStudio.runFullAnalysis({
              page,
              aiStudioUrl: this.config.aiStudioUrl,
              filePath: meta.filePath,
              prompt,
              systemInstructions: task.systemInstructions,
              structuredSchema: task.structuredSchema,
              tokenLimitThreshold: this.config.aiStudio.tokenLimitThreshold,
              uploadTimeoutMs: this.config.browser.uploadTimeoutMs,
              generationTimeoutMs: this.config.browser.generationTimeoutMs
            });
            return result;
          });

          responseText = studioResult.response;
          structuredData = studioResult.structuredData;
          tokensUsed = studioResult.tokensUsed;
          sourceUrl = studioResult.sourceUrl;
          providerUsed = "ai_studio";
        } catch (err) {
          const isLimitError = err instanceof AppError && err.code === ErrorCodes.TOKEN_LIMIT_REACHED;
          const canFallback =
            provider === "auto" &&
            this.config.aiStudio.fallbackToGeminiWebOnLimit &&
            (isLimitError || err instanceof AppError);

          if (!canFallback) {
            throw err;
          }

          fallbackReason = err instanceof Error ? err.message : String(err);
          this.emitAgentEvent("task.fallback", {
            taskId: task.id,
            from: "ai_studio",
            to: "gemini_web",
            reason: fallbackReason
          });
          setState("opening_gemini", `AI Studio limit/error — falling back to Gemini Web (${fallbackReason})`, 35);
          providerUsed = "gemini_web";
        }
      } else {
        providerUsed = "gemini_web";
      }

      // 4. Fallback (or explicit Gemini Web provider)
      if (providerUsed === "gemini_web" && !responseText) {
        setState("uploading", `Uploading '${meta.fileName}' to Gemini Web...`, 45);
        await this.gemini.ensureOpen();
        const auth = await this.gemini.checkAuthentication();
        if (!auth.authenticated) {
          throw new AppError(ErrorCodes.AUTH_REQUIRED, auth.reason, true);
        }
        await this.gemini.createConversation();
        await this.gemini.uploadFile(meta.filePath);
        setState("processing", `Waiting for '${meta.fileName}' processing in Gemini Web...`, 60);
        await this.gemini.waitForUpload(meta.fileName, this.config.browser.uploadTimeoutMs);
        setState("submitting_prompt", "Submitting analysis prompt to Gemini Web...", 70);
        await this.gemini.sendMessage(prompt);
        setState("generating", "Waiting for Gemini Web response...", 80);
        responseText = await this.gemini.getCompleteResponse(this.config.browser.generationTimeoutMs);
        sourceUrl = (await this.gemini.getCurrentConversation()).url;
      }

      // 5. Save to local cache for future 0-token reuse
      if (cacheKey && responseText.trim().length > 0) {
        this.db.setCache(cacheKey, { response: responseText, structuredData, tokensUsed, sourceUrl });
      }

      // 6. Optional Stage 2: Feed compact AI Studio output into Gemini Web for narrative / guidance
      let synthesis: string | undefined;
      if (req.synthesizeWithGeminiWeb && responseText.trim().length > 0) {
        setState("generating", "Feeding compact analysis output to Gemini Web for narrative/guidance...", 90);
        synthesis = await this.synthesizeInGeminiWeb(
          [{ fileName: meta.fileName, output: responseText }],
          req.synthesisGoal || req.instructions
        );
        this.emitAgentEvent("task.synthesis.completed", { taskId: task.id });
      }

      // 7. Verify & finalize
      setState("verifying", "Verifying analysis completeness...", 95);
      const verification = verifyAnalysisCompleteness(responseText, mode);
      task.providerUsed = providerUsed;
      task.result = {
        response: responseText,
        structuredData,
        synthesis,
        tokensUsed,
        providerUsed,
        fallbackReason,
        verified: verification.verified,
        missingRequirements: verification.missingRequirements,
        followUps: verification.followUps,
        extractedAt: new Date().toISOString(),
        sourceUrl
      };
      task.completedAt = new Date().toISOString();
      setState("completed", `Completed via ${providerUsed}.`, 100);
      this.emitAgentEvent("task.generation.completed", {
        taskId: task.id,
        providerUsed,
        tokensUsed,
        verified: verification.verified
      });
      return task;
    } catch (err) {
      const appErr =
        err instanceof AppError
          ? err
          : new AppError(ErrorCodes.INTERNAL_ERROR, err instanceof Error ? err.message : String(err));
      task.error = appErr.toJSON();
      setState("failed", appErr.message, task.progress);
      this.emitAgentEvent("task.error", { taskId: task.id, error: task.error });
      return task;
    }
  }

  /**
   * Processes up to 4 videos in parallel across 4 dedicated browser tabs,
   * then optionally feeds all compact structured outputs into Gemini Web to produce
   * one unified story, summary, or actionable execution guide.
   */
  public async analyzeBatch(batch: BatchVideoRequest): Promise<{
    pool: { maxParallelTabs: number; totalVideos: number };
    results: TaskRecord[];
    combinedSynthesis?: string;
  }> {
    const tasks = await Promise.all(batch.videos.map((v) => this.analyzeSingle(v)));

    let combinedSynthesis: string | undefined;
    if (batch.synthesizeCombinedInGeminiWeb) {
      const compactInputs = tasks
        .filter((t) => t.state === "completed" && t.result?.response)
        .map((t) => ({
          fileName: t.fileMetadata[0]?.fileName || t.files[0],
          output: t.result!.response
        }));
      if (compactInputs.length > 0) {
        combinedSynthesis = await this.synthesizeInGeminiWeb(
          compactInputs,
          batch.synthesisGoal ||
            "Combine these structured video analyses into a clear, engaging story and step-by-step actionable guide."
        );
      }
    }

    return {
      pool: { maxParallelTabs: this.config.browser.maxParallelTabs, totalVideos: batch.videos.length },
      results: tasks,
      combinedSynthesis
    };
  }

  public async synthesizeInGeminiWeb(
    items: Array<{ fileName: string; output: string }>,
    goal: string
  ): Promise<string> {
    await this.gemini.ensureOpen();
    const auth = await this.gemini.checkAuthentication();
    if (!auth.authenticated) {
      throw new AppError(ErrorCodes.AUTH_REQUIRED, auth.reason, true);
    }

    const digest = items
      .map((item, idx) => `### Video ${idx + 1}: ${item.fileName}\n${item.output.slice(0, 12000)}`)
      .join("\n\n");

    const synthesisPrompt = [
      "You are given compact structured video analysis output(s) produced by Google AI Studio.",
      `Goal: ${goal}`,
      "Using ONLY the facts below, produce a cohesive narrative/story and clear actionable guidance for completing the work. Do not invent facts not present in the structured data.",
      digest
    ].join("\n\n");

    await this.gemini.createConversation();
    await this.gemini.sendMessage(synthesisPrompt);
    return this.gemini.getCompleteResponse(this.config.browser.generationTimeoutMs);
  }
}
