import type { GeminiController } from "../gemini/controller";
import type { TaskManager } from "../orchestrator/task-manager";
import type { AnalysisMode } from "../shared/types";

export interface GeminiAgentTools {
  askGemini(input: { prompt: string; conversationId?: string }): Promise<object>;
  analyzeVideo(input: { filePath: string; instructions: string; mode?: AnalysisMode }): Promise<object>;
  analyzeAudio(input: { filePath: string; instructions: string }): Promise<object>;
  analyzeImage(input: { filePaths: string[]; instructions: string }): Promise<object>;
  analyzePDF(input: { filePaths: string[]; instructions: string }): Promise<object>;
  analyzeMultipleFiles(input: { filePaths: string[]; instructions: string }): Promise<object>;
  getTaskStatus(taskId: string): Promise<object>;
  getTaskResult(taskId: string): Promise<object>;
  cancelTask(taskId: string): Promise<object>;
}

export function createAgentTools(
  gemini: GeminiController,
  tasks: TaskManager
): GeminiAgentTools {
  return {
    async askGemini({ prompt, conversationId }) {
      if (conversationId) {
        await gemini.selectConversation(conversationId);
      }
      await gemini.sendMessage(prompt);
      const response = await gemini.getCompleteResponse();
      return { ok: true, response };
    },
    async analyzeVideo({ filePath, instructions, mode }) {
      const task = tasks.createTask({
        type: "video",
        mode: mode ?? "comprehensive",
        instructions,
        files: [filePath]
      });
      return { ok: true, taskId: task.id, state: task.state };
    },
    async analyzeAudio({ filePath, instructions }) {
      const task = tasks.createTask({
        type: "audio",
        instructions,
        files: [filePath]
      });
      return { ok: true, taskId: task.id, state: task.state };
    },
    async analyzeImage({ filePaths, instructions }) {
      const task = tasks.createTask({
        type: "image",
        instructions,
        files: filePaths
      });
      return { ok: true, taskId: task.id, state: task.state };
    },
    async analyzePDF({ filePaths, instructions }) {
      const task = tasks.createTask({
        type: "pdf",
        instructions,
        files: filePaths
      });
      return { ok: true, taskId: task.id, state: task.state };
    },
    async analyzeMultipleFiles({ filePaths, instructions }) {
      const task = tasks.createTask({
        type: "multifile",
        instructions,
        files: filePaths
      });
      return { ok: true, taskId: task.id, state: task.state };
    },
    async getTaskStatus(taskId) {
      const task = tasks.getTask(taskId);
      if (!task) return { ok: false, error: "TASK_NOT_FOUND" };
      return {
        ok: true,
        id: task.id,
        state: task.state,
        progress: task.progress,
        updatedAt: task.updatedAt,
        error: task.error
      };
    },
    async getTaskResult(taskId) {
      const task = tasks.getTask(taskId);
      if (!task) return { ok: false, error: "TASK_NOT_FOUND" };
      return {
        ok: true,
        id: task.id,
        state: task.state,
        result: task.result,
        error: task.error
      };
    },
    async cancelTask(taskId) {
      const cancelled = await tasks.cancelTask(taskId);
      return { ok: cancelled, taskId };
    }
  };
}
