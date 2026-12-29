import { app, BrowserWindow, WebContentsView, ipcMain, dialog } from "electron";
import * as path from "node:path";
import { AiStudioController } from "../ai-studio/controller";
import { AgentHttpServer } from "../api/http-server";
import { ChromiumEngine } from "../browser-engine/chromium";
import { GoogleFlowController, type FlowGenerateRequest } from "../flow/controller";
import { GeminiController } from "../gemini/controller";
import { MultimodalFileInspector } from "../multimodal/file-inspector";
import { NotebookLmController } from "../notebooklm/controller";
import { HybridVideoPipeline, type BatchVideoRequest, type HybridVideoRequest } from "../orchestrator/pipeline";
import { TabPool } from "../orchestrator/tab-pool";
import { TaskManager } from "../orchestrator/task-manager";
import { loadConfig } from "../shared/config";
import type { ModalityType, AnalysisMode } from "../shared/types";
import { LocalDatabase } from "../storage/database";
import { SessionStore } from "../storage/sessions";
import { TaskHistoryStore } from "../storage/task-history";
import { SecurityManager } from "./security/security-manager";

const config = loadConfig();

// Expose Chromium CDP locally only so Playwright can attach to Electron's browser
app.commandLine.appendSwitch("remote-debugging-port", String(config.browser.cdpPort));
app.commandLine.appendSwitch("remote-debugging-address", "127.0.0.1");

let mainWindow: BrowserWindow | null = null;
let geminiView: WebContentsView | null = null;
let httpServer: AgentHttpServer | null = null;
const engine = new ChromiumEngine();

function layoutViews() {
  if (!mainWindow || !geminiView) return;
  const [width, height] = mainWindow.getContentSize();
  const leftSidebar = 240;
  const rightPanel = 310;
  const topBar = 52;
  const viewWidth = Math.max(320, width - leftSidebar - rightPanel);
  const viewHeight = Math.max(240, height - topBar);
  geminiView.setBounds({ x: leftSidebar, y: topBar, width: viewWidth, height: viewHeight });
}

async function bootstrap() {
  const dataDir = path.join(app.getPath("userData"), "agent-data");
  const security = new SecurityManager(config, dataDir);
  const db = new LocalDatabase(dataDir);
  const sessions = new SessionStore(db);
  const taskHistory = new TaskHistoryStore(db);
  const inspector = new MultimodalFileInspector(security);
  const gemini = new GeminiController(engine, config.geminiUrl);
  const aiStudio = new AiStudioController(config.aiStudioUrl, config.aiStudio.tokenLimitThreshold);
  const flow = new GoogleFlowController(config.flowUrl);
  const notebookLm = new NotebookLmController(config.notebookLmUrl);
  const tabPool = new TabPool(engine, config.browser.maxParallelTabs);
  const tasks = new TaskManager(config, gemini, inspector, taskHistory, sessions);
  const pipeline = new HybridVideoPipeline(config, aiStudio, gemini, tabPool, inspector, db, taskHistory);

  httpServer = new AgentHttpServer(config, security, engine, gemini, tasks, sessions, aiStudio, pipeline, tabPool, flow, notebookLm);
  await httpServer.start();

  mainWindow = new BrowserWindow({
    width: 1480,
    height: 920,
    minWidth: 1024,
    minHeight: 680,
    title: "Gemini Autonomous Browser",
    backgroundColor: "#0f1117",
    webPreferences: {
      preload: path.join(__dirname, "preload.js"),
      contextIsolation: true,
      nodeIntegration: false,
      sandbox: true
    }
  });

  geminiView = new WebContentsView({
    webPreferences: {
      partition: config.browser.partition,
      contextIsolation: true,
      nodeIntegration: false,
      sandbox: true
    }
  });

  mainWindow.contentView.addChildView(geminiView);
  layoutViews();
  mainWindow.on("resize", layoutViews);

  await mainWindow.loadFile(path.join(__dirname, "../../src/renderer/index.html"));
  await geminiView.webContents.loadURL(config.geminiUrl);

  // Connect Playwright to Electron's Chromium over localhost CDP
  void engine.connectOverCDP(config.browser.cdpPort).then(() => {
    void engine.selectGeminiPage();
    mainWindow?.webContents.send("agent:status", {
      apiUrl: `http://${config.api.host}:${config.api.port}`,
      cdpConnected: true
    });
  }).catch((err) => {
    mainWindow?.webContents.send("agent:log", `CDP connect warning: ${err instanceof Error ? err.message : String(err)}`);
  });

  tasks.on("agent-event", (evt) => {
    mainWindow?.webContents.send("agent:event", evt);
  });
  pipeline.on("agent-event", (evt) => {
    mainWindow?.webContents.send("agent:event", evt);
  });

  // ---- IPC handlers ----
  ipcMain.handle("browser:navigate", async (_e, url: string) => {
    if (!geminiView) return { ok: false };
    const normalized = url.startsWith("http://") || url.startsWith("https://") ? url : `https://${url}`;
    await geminiView.webContents.loadURL(normalized);
    return { ok: true, url: geminiView.webContents.getURL() };
  });

  ipcMain.handle("browser:back", () => {
    if (geminiView?.webContents.navigationHistory.canGoBack()) {
      geminiView.webContents.navigationHistory.goBack();
    }
    return { ok: true };
  });

  ipcMain.handle("browser:forward", () => {
    if (geminiView?.webContents.navigationHistory.canGoForward()) {
      geminiView.webContents.navigationHistory.goForward();
    }
    return { ok: true };
  });

  ipcMain.handle("browser:reload", () => {
    geminiView?.webContents.reload();
    return { ok: true };
  });

  ipcMain.handle("browser:getState", () => ({
    url: geminiView?.webContents.getURL() || "",
    title: geminiView?.webContents.getTitle() || "",
    cdpConnected: engine.isConnected(),
    apiUrl: `http://${config.api.host}:${config.api.port}`,
    tokenFile: security.getTokenFilePath()
  }));

  ipcMain.handle("gemini:status", async () => gemini.getStatus());
  ipcMain.handle("pool:status", () => tabPool.getStatus());
  ipcMain.handle("aistudio:status", async () => {
    const page = engine.getPages().find((p) => p.url().includes("aistudio.google.com")) ?? engine.getActivePageOrNull();
    if (!page) return { onAiStudio: false, authenticated: false, ready: false, generating: false, limitReached: false };
    return aiStudio.getStatus(page, config.aiStudio.tokenLimitThreshold);
  });
  ipcMain.handle("pipeline:analyze", async (_e, req: HybridVideoRequest) => pipeline.analyzeSingle(req));
  ipcMain.handle("pipeline:batch", async (_e, req: BatchVideoRequest) => pipeline.analyzeBatch(req));
  ipcMain.handle("flow:status", async () => {
    const page = engine.getPages().find((p) => flow.isFlowUrl(p.url())) ?? engine.getActivePageOrNull();
    if (!page) return { onFlow: false, authenticated: false, ready: false, generating: false, creditLimitReached: false };
    return flow.getStatus(page);
  });
  ipcMain.handle("flow:generate", async (_e, req: FlowGenerateRequest) => {
    const validatedRefs = (req.referenceFiles || []).map((f) => security.validateFilePath(f));
    return tabPool.withTab(config.flowUrl, (page) =>
      flow.generate(page, { ...req, referenceFiles: validatedRefs })
    );
  });
  ipcMain.handle("notebooklm:status", async () => {
    const page = engine.getPages().find((p) => notebookLm.isNotebookLmUrl(p.url())) ?? engine.getActivePageOrNull();
    if (!page) return { onNotebookLm: false, authenticated: false, ready: false, inNotebook: false, generating: false };
    return notebookLm.getStatus(page);
  });
  ipcMain.handle("notebooklm:ask", async (_e, input: { question: string; filePaths?: string[] }) => {
    const page = engine.getPages().find((p) => notebookLm.isNotebookLmUrl(p.url())) ?? engine.getActivePage();
    if (input.filePaths?.length) {
      await notebookLm.uploadSources(
        page,
        input.filePaths.map((f) => security.validateFilePath(f))
      );
    }
    return notebookLm.ask(page, input.question);
  });
  ipcMain.handle("sessions:list", () => sessions.list(false));
  ipcMain.handle("sessions:create", (_e, title: string) => sessions.create(title || "New Gemini Session"));
  ipcMain.handle("tasks:list", () => tasks.listTasks({ limit: 30 }));
  ipcMain.handle("tasks:create", (_e, input: { type: ModalityType; mode?: AnalysisMode; instructions: string; files?: string[]; sessionId?: string }) =>
    tasks.createTask(input)
  );
  ipcMain.handle("tasks:cancel", (_e, taskId: string) => tasks.cancelTask(taskId));

  ipcMain.handle("dialog:pickFiles", async () => {
    if (!mainWindow) return [];
    const result = await dialog.showOpenDialog(mainWindow, {
      properties: ["openFile", "multiSelections"]
    });
    return result.canceled ? [] : result.filePaths;
  });

  mainWindow.on("closed", () => {
    mainWindow = null;
    geminiView = null;
  });
}

app.whenReady().then(() => {
  void bootstrap();
});

app.on("window-all-closed", () => {
  void engine.disconnect();
  void httpServer?.stop();
  if (process.platform !== "darwin") {
    app.quit();
  }
});
