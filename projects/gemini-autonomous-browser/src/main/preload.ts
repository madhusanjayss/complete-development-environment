import { contextBridge, ipcRenderer } from "electron";

contextBridge.exposeInMainWorld("geminiAgent", {
  navigate: (url: string) => ipcRenderer.invoke("browser:navigate", url),
  goBack: () => ipcRenderer.invoke("browser:back"),
  goForward: () => ipcRenderer.invoke("browser:forward"),
  reload: () => ipcRenderer.invoke("browser:reload"),
  getBrowserState: () => ipcRenderer.invoke("browser:getState"),
  getGeminiStatus: () => ipcRenderer.invoke("gemini:status"),
  getAiStudioStatus: () => ipcRenderer.invoke("aistudio:status"),
  getPoolStatus: () => ipcRenderer.invoke("pool:status"),
  analyzeHybrid: (input: { filePath: string; instructions: string; mode?: string; provider?: string; synthesizeWithGeminiWeb?: boolean }) =>
    ipcRenderer.invoke("pipeline:analyze", input),
  analyzeBatch: (input: { videos: Array<{ filePath: string; instructions: string; mode?: string; provider?: string }>; synthesizeCombinedInGeminiWeb?: boolean; synthesisGoal?: string }) =>
    ipcRenderer.invoke("pipeline:batch", input),
  getFlowStatus: () => ipcRenderer.invoke("flow:status"),
  generateWithFlow: (input: { type: "image" | "video"; prompt: string; referenceFiles?: string[]; aspectRatio?: string; outputDir?: string }) =>
    ipcRenderer.invoke("flow:generate", input),
  getNotebookLmStatus: () => ipcRenderer.invoke("notebooklm:status"),
  askNotebookLm: (input: { question: string; filePaths?: string[] }) =>
    ipcRenderer.invoke("notebooklm:ask", input),
  listSessions: () => ipcRenderer.invoke("sessions:list"),
  createSession: (title: string) => ipcRenderer.invoke("sessions:create", title),
  listTasks: () => ipcRenderer.invoke("tasks:list"),
  createTask: (input: { type: string; mode?: string; instructions: string; files?: string[]; sessionId?: string }) =>
    ipcRenderer.invoke("tasks:create", input),
  cancelTask: (taskId: string) => ipcRenderer.invoke("tasks:cancel", taskId),
  pickFiles: () => ipcRenderer.invoke("dialog:pickFiles"),
  onEvent: (cb: (event: unknown) => void) => {
    ipcRenderer.on("agent:event", (_e, data) => cb(data));
  },
  onStatus: (cb: (status: unknown) => void) => {
    ipcRenderer.on("agent:status", (_e, data) => cb(data));
  },
  onLog: (cb: (msg: string) => void) => {
    ipcRenderer.on("agent:log", (_e, data) => cb(data));
  }
});
