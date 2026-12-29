import * as crypto from "node:crypto";
import { EventEmitter } from "node:events";
import type { GeminiController } from "../gemini/controller";
import type { MultimodalFileInspector } from "../multimodal/file-inspector";
import { AppError, ErrorCodes } from "../shared/errors";
import type {
  AgentEvent,
  AnalysisMode,
  AppConfig,
  ModalityType,
  TaskRecord,
  TaskState
} from "../shared/types";
import type { SessionStore } from "../storage/sessions";
import type { TaskHistoryStore } from "../storage/task-history";
import { buildAnalysisPrompt } from "./prompt-builder";
import { verifyAnalysisCompleteness } from "./verifier";

export interface CreateTaskInput {
  type: ModalityType;
  mode?: AnalysisMode;
  instructions: string;
  files?: string[];
  sessionId?: string;
  conversationId?: string;
}

export class TaskManager extends EventEmitter {
  private readonly cancelledTasks = new Set<string>();

  constructor(
    private readonly config: AppConfig,
    private readonly gemini: GeminiController,
    private readonly inspector: MultimodalFileInspector,
    private readonly history: TaskHistoryStore,
    private readonly sessions: SessionStore
  ) {
    super();
  }

  private emitAgentEvent(type: AgentEvent["type"], payload: Record<string, unknown>): void {
    const evt: AgentEvent = {
      type,
      timestamp: new Date().toISOString(),
      payload
    };
    this.emit("agent-event", evt);
  }

  private transition(task: TaskRecord, state: TaskState, message: string, progress?: number): void {
    task.state = state;
    if (typeof progress === "number") {
      task.progress = progress;
    }
    task.events.push({
      timestamp: new Date().toISOString(),
      state,
      message,
      progress: task.progress
    });
    this.history.save(task);
    this.emitAgentEvent("task.updated", {
      taskId: task.id,
      state: task.state,
      progress: task.progress,
      message
    });
  }

  private assertNotCancelled(taskId: string): void {
    if (this.cancelledTasks.has(taskId)) {
      throw new AppError(ErrorCodes.TASK_CANCELLED, `Task '${taskId}' was cancelled.`);
    }
  }

  public createTask(input: CreateTaskInput): TaskRecord {
    const now = new Date().toISOString();
    const task: TaskRecord = {
      id: crypto.randomUUID(),
      type: input.type,
      mode: input.mode,
      state: "queued",
      sessionId: input.sessionId,
      conversationId: input.conversationId,
      instructions: input.instructions,
      files: input.files ?? [],
      fileMetadata: [],
      progress: 0,
      createdAt: now,
      updatedAt: now,
      events: [
        {
          timestamp: now,
          state: "queued",
          message: "Task queued for execution.",
          progress: 0
        }
      ]
    };

    this.history.save(task);
    if (input.sessionId) {
      this.sessions.linkTask(input.sessionId, task.id);
    }

    // Run asynchronously without blocking HTTP response
    void this.executeTask(task.id).catch(() => {});
    return task;
  }

  public getTask(taskId: string): TaskRecord | undefined {
    return this.history.get(taskId);
  }

  public listTasks(filter?: { state?: TaskState; limit?: number }): TaskRecord[] {
    return this.history.list(filter);
  }

  public async cancelTask(taskId: string): Promise<boolean> {
    const task = this.history.get(taskId);
    if (!task) return false;
    this.cancelledTasks.add(taskId);
    await this.gemini.stopGeneration().catch(() => {});
    this.transition(task, "cancelled", "Task cancelled by user/agent.");
    return true;
  }

  private async executeTask(taskId: string): Promise<void> {
    const task = this.history.get(taskId);
    if (!task) return;

    task.startedAt = new Date().toISOString();

    try {
      this.assertNotCancelled(taskId);
      this.transition(task, "preparing", "Preparing analysis task.", 5);

      // 1. Validate files
      if (task.files.length > 0) {
        this.transition(task, "validating_file", `Validating ${task.files.length} file(s).`, 15);
        for (const filePath of task.files) {
          this.assertNotCancelled(taskId);
          const meta = await this.inspector.inspect(filePath);
          if (meta.modality === "video" && meta.sizeMb > this.config.multimodal.video.maxDirectUploadMb) {
            throw new AppError(
              ErrorCodes.FILE_TOO_LARGE,
              `Video '${meta.fileName}' (${meta.sizeMb} MB) exceeds configured direct upload limit (${this.config.multimodal.video.maxDirectUploadMb} MB). Split the video into segments before uploading.`,
              false,
              meta
            );
          }
          task.fileMetadata.push(meta);
          if (task.sessionId) {
            this.sessions.attachFile(task.sessionId, meta);
          }
        }
      }

      // 2. Open Gemini & verify auth
      this.assertNotCancelled(taskId);
      this.transition(task, "opening_gemini", "Opening Gemini and verifying authentication.", 25);
      await this.gemini.ensureOpen();
      const auth = await this.gemini.checkAuthentication();
      if (!auth.authenticated) {
        throw new AppError(ErrorCodes.AUTH_REQUIRED, auth.reason, true);
      }

      if (task.conversationId) {
        await this.gemini.selectConversation(task.conversationId);
      } else {
        const created = await this.gemini.createConversation();
        task.conversationId = created.id;
        if (task.sessionId) {
          this.sessions.updateGeminiLink(task.sessionId, created.url, created.id);
        }
      }

      // 3. Upload files
      if (task.fileMetadata.length > 0) {
        this.assertNotCancelled(taskId);
        this.transition(task, "uploading", "Uploading file(s) to Gemini Web.", 40);
        for (const meta of task.fileMetadata) {
          this.assertNotCancelled(taskId);
          await this.gemini.uploadFile(meta.filePath);
          this.transition(task, "processing", `Waiting for '${meta.fileName}' processing.`, 55);
          await this.gemini.waitForUpload(meta.fileName, this.config.browser.uploadTimeoutMs);
        }
        this.emitAgentEvent("task.upload.completed", { taskId: task.id, files: task.files });
        this.emitAgentEvent("task.processing.completed", { taskId: task.id, files: task.files });
      }

      // 4. Build & submit prompt
      this.assertNotCancelled(taskId);
      this.transition(task, "submitting_prompt", "Constructing and submitting analysis prompt.", 65);
      task.constructedPrompt = buildAnalysisPrompt({
        modality: task.type,
        mode: task.mode,
        instructions: task.instructions,
        files: task.fileMetadata
      });
      await this.gemini.sendMessage(task.constructedPrompt);

      // 5. Monitor generation
      this.assertNotCancelled(taskId);
      this.transition(task, "generating", "Monitoring Gemini response generation.", 75);
      this.emitAgentEvent("task.generation.started", { taskId: task.id });
      const responseText = await this.gemini.getCompleteResponse(this.config.browser.generationTimeoutMs);

      // 6. Extract & verify
      this.assertNotCancelled(taskId);
      this.transition(task, "extracting", "Extracting Gemini response.", 90);
      this.transition(task, "verifying", "Verifying completeness against requirements.", 95);
      const verification = verifyAnalysisCompleteness(responseText, task.mode);
      const current = await this.gemini.getCurrentConversation();

      task.result = {
        response: responseText,
        verified: verification.verified,
        missingRequirements: verification.missingRequirements,
        followUps: verification.followUps,
        extractedAt: new Date().toISOString(),
        sourceUrl: current.url
      };
      task.completedAt = new Date().toISOString();

      this.transition(task, "completed", "Analysis task completed.", 100);
      this.emitAgentEvent("task.generation.completed", {
        taskId: task.id,
        verified: verification.verified
      });
    } catch (err) {
      if (err instanceof AppError && err.code === ErrorCodes.TASK_CANCELLED) {
        this.transition(task, "cancelled", err.message);
        return;
      }
      const appErr =
        err instanceof AppError
          ? err
          : new AppError(
              ErrorCodes.INTERNAL_ERROR,
              err instanceof Error ? err.message : String(err),
              false
            );
      task.error = appErr.toJSON();
      this.transition(task, "failed", appErr.message);
      this.emitAgentEvent("task.error", {
        taskId: task.id,
        error: task.error
      });
    } finally {
      this.cancelledTasks.delete(taskId);
    }
  }
}
