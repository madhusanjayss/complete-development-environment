import * as http from "node:http";
import type { AiStudioController } from "../ai-studio/controller";
import type { ChromiumEngine } from "../browser-engine/chromium";
import { DomInspector } from "../browser-engine/dom-inspector";
import { InteractionEngine, type BrowserActionRequest } from "../browser-engine/interaction";
import { NavigationEngine } from "../browser-engine/navigation";
import type { FlowGenerateRequest, GoogleFlowController } from "../flow/controller";
import type { GeminiController } from "../gemini/controller";
import type { SecurityManager } from "../main/security/security-manager";
import type { NotebookLmController } from "../notebooklm/controller";
import type { BatchVideoRequest, HybridVideoPipeline, HybridVideoRequest } from "../orchestrator/pipeline";
import type { TabPool } from "../orchestrator/tab-pool";
import type { CreateTaskInput, TaskManager } from "../orchestrator/task-manager";
import { AppError, ErrorCodes } from "../shared/errors";
import type { AppConfig, TaskState } from "../shared/types";
import type { SessionStore } from "../storage/sessions";
import { AgentWebSocketServer } from "./websocket";

export class AgentHttpServer {
  private server: http.Server | null = null;
  private readonly ws: AgentWebSocketServer;
  private readonly dom = new DomInspector();
  private readonly nav = new NavigationEngine();
  private readonly interact = new InteractionEngine();

  constructor(
    private readonly config: AppConfig,
    private readonly security: SecurityManager,
    private readonly engine: ChromiumEngine,
    private readonly gemini: GeminiController,
    private readonly tasks: TaskManager,
    private readonly sessions: SessionStore,
    private readonly aiStudio?: AiStudioController,
    private readonly pipeline?: HybridVideoPipeline,
    private readonly tabPool?: TabPool,
    private readonly flow?: GoogleFlowController,
    private readonly notebookLm?: NotebookLmController
  ) {
    this.ws = new AgentWebSocketServer(security);
    this.tasks.on("agent-event", (evt) => this.ws.broadcast(evt));
    this.pipeline?.on("agent-event", (evt) => this.ws.broadcast(evt));
  }

  public start(): Promise<void> {
    return new Promise((resolve, reject) => {
      this.server = http.createServer((req, res) => {
        void this.handleRequest(req, res);
      });
      this.ws.attach(this.server);
      this.server.on("error", reject);
      this.server.listen(this.config.api.port, this.config.api.host, () => {
        resolve();
      });
    });
  }

  public stop(): Promise<void> {
    return new Promise((resolve) => {
      this.ws.close();
      if (!this.server) {
        resolve();
        return;
      }
      this.server.close(() => resolve());
      this.server = null;
    });
  }

  private sendJson(res: http.ServerResponse, status: number, body: unknown): void {
    const payload = JSON.stringify(body);
    res.writeHead(status, {
      "Content-Type": "application/json; charset=utf-8",
      "Content-Length": Buffer.byteLength(payload)
    });
    res.end(payload);
  }

  private async readJsonBody(req: http.IncomingMessage): Promise<Record<string, unknown>> {
    return new Promise((resolve, reject) => {
      const chunks: Buffer[] = [];
      let total = 0;
      req.on("data", (chunk: Buffer) => {
        total += chunk.length;
        if (total > this.config.api.maxRequestBodyBytes) {
          reject(new AppError(ErrorCodes.INVALID_INPUT, "Request body exceeds size limit."));
          req.destroy();
          return;
        }
        chunks.push(chunk);
      });
      req.on("end", () => {
        const raw = Buffer.concat(chunks).toString("utf8").trim();
        if (!raw) {
          resolve({});
          return;
        }
        try {
          resolve(JSON.parse(raw) as Record<string, unknown>);
        } catch {
          reject(new AppError(ErrorCodes.INVALID_INPUT, "Invalid JSON body."));
        }
      });
      req.on("error", reject);
    });
  }

  private async handleRequest(req: http.IncomingMessage, res: http.ServerResponse): Promise<void> {
    try {
      const method = req.method || "GET";
      const parsedUrl = new URL(req.url || "/", `http://${this.config.api.host}:${this.config.api.port}`);
      const pathname = parsedUrl.pathname;

      if (pathname === "/health") {
        this.sendJson(res, 200, { ok: true, service: "gemini-autonomous-browser" });
        return;
      }

      if (pathname === "/api/openapi.json") {
        this.sendJson(res, 200, this.getOpenApiSpec());
        return;
      }

      if (!this.security.verifyApiRequest(req.headers.authorization, parsedUrl.searchParams.get("token"))) {
        this.sendJson(res, 401, { ok: false, error: { code: ErrorCodes.UNAUTHORIZED, message: "Invalid API token." } });
        return;
      }

      // ---- Browser routes ----
      if (method === "GET" && pathname === "/api/browser/status") {
        const tabs = await this.engine.listTabs();
        const active = tabs.find((t) => t.active);
        this.sendJson(res, 200, {
          running: true,
          cdpConnected: this.engine.isConnected(),
          currentUrl: active?.url || "",
          pageTitle: active?.title || "",
          tabCount: tabs.length,
          activeTabIndex: active?.index ?? 0
        });
        return;
      }

      if (method === "GET" && pathname === "/api/browser/page") {
        const page = this.engine.getActivePage();
        this.sendJson(res, 200, { url: page.url(), title: await page.title().catch(() => "") });
        return;
      }

      if (method === "GET" && pathname === "/api/browser/dom") {
        const page = this.engine.getActivePage();
        this.sendJson(res, 200, await this.dom.inspect(page));
        return;
      }

      if (method === "POST" && pathname === "/api/browser/navigate") {
        const body = await this.readJsonBody(req);
        const targetUrl = String(body.url || "");
        if (!targetUrl) throw new AppError(ErrorCodes.INVALID_INPUT, "Field 'url' is required.");
        const result = await this.nav.navigate(this.engine.getActivePage(), targetUrl);
        this.sendJson(res, 200, { ok: true, ...result });
        return;
      }

      if (method === "POST" && pathname === "/api/browser/action") {
        const body = (await this.readJsonBody(req)) as unknown as BrowserActionRequest;
        const result = await this.interact.perform(this.engine.getActivePage(), body);
        this.sendJson(res, 200, result);
        return;
      }

      if (method === "POST" && pathname === "/api/browser/screenshot") {
        const buf = await this.engine.takeScreenshot(false);
        this.sendJson(res, 200, { ok: true, format: "png", base64: buf.toString("base64") });
        return;
      }

      // ---- Gemini routes ----
      if (method === "GET" && pathname === "/api/gemini/status") {
        this.sendJson(res, 200, await this.gemini.getStatus());
        return;
      }

      if (method === "GET" && pathname === "/api/gemini/conversations") {
        this.sendJson(res, 200, { conversations: await this.gemini.listConversations() });
        return;
      }

      if (method === "POST" && pathname === "/api/gemini/new-conversation") {
        this.sendJson(res, 200, await this.gemini.createConversation());
        return;
      }

      if (method === "POST" && pathname === "/api/gemini/select-conversation") {
        const body = await this.readJsonBody(req);
        const id = String(body.id || "");
        if (!id) throw new AppError(ErrorCodes.INVALID_INPUT, "Field 'id' is required.");
        this.sendJson(res, 200, await this.gemini.selectConversation(id));
        return;
      }

      if (method === "POST" && pathname === "/api/gemini/send-message") {
        const body = await this.readJsonBody(req);
        const text = String(body.text || "");
        if (!text) throw new AppError(ErrorCodes.INVALID_INPUT, "Field 'text' is required.");
        if (this.security.isSensitiveAction(text)) {
          throw new AppError(ErrorCodes.FORBIDDEN_ACTION, "Sensitive account action requires manual user approval.");
        }
        this.sendJson(res, 200, await this.gemini.sendMessage(text));
        return;
      }

      if (method === "POST" && pathname === "/api/gemini/upload-file") {
        const body = await this.readJsonBody(req);
        const filePath = this.security.validateFilePath(String(body.filePath || ""));
        const uploaded = await this.gemini.uploadFile(filePath);
        this.sendJson(res, 200, uploaded);
        return;
      }

      if (method === "GET" && pathname === "/api/gemini/latest-response") {
        const response = await this.gemini.getLatestResponse();
        this.sendJson(res, 200, { ok: true, response });
        return;
      }

      if (method === "POST" && pathname === "/api/gemini/stop-generation") {
        const stopped = await this.gemini.stopGeneration();
        this.sendJson(res, 200, { ok: true, stopped });
        return;
      }

      // ---- Google AI Studio & Hybrid Pipeline routes ----
      if (method === "GET" && pathname === "/api/pool/status") {
        this.sendJson(res, 200, this.tabPool?.getStatus() ?? { maxParallelTabs: 4, activeTabs: 0, queued: 0 });
        return;
      }

      if (method === "GET" && pathname === "/api/aistudio/status") {
        if (!this.aiStudio) {
          throw new AppError(ErrorCodes.GEMINI_UNAVAILABLE, "Google AI Studio controller is not initialized.");
        }
        const pages = this.engine.getPages();
        const studioPage = pages.find((p) => p.url().includes("aistudio.google.com")) ?? this.engine.getActivePageOrNull();
        if (!studioPage) {
          this.sendJson(res, 200, { onAiStudio: false, authenticated: false, ready: false, generating: false, limitReached: false });
          return;
        }
        this.sendJson(res, 200, await this.aiStudio.getStatus(studioPage, this.config.aiStudio.tokenLimitThreshold));
        return;
      }

      if (method === "POST" && pathname === "/api/aistudio/analyze") {
        if (!this.pipeline) {
          throw new AppError(ErrorCodes.INTERNAL_ERROR, "HybridVideoPipeline is not initialized.");
        }
        const body = (await this.readJsonBody(req)) as unknown as HybridVideoRequest;
        if (!body.filePath || !body.instructions) {
          throw new AppError(ErrorCodes.INVALID_INPUT, "Fields 'filePath' and 'instructions' are required.");
        }
        const task = await this.pipeline.analyzeSingle({
          ...body,
          provider: body.provider ?? "auto"
        });
        this.sendJson(res, 200, { ok: task.state === "completed", task });
        return;
      }

      if (method === "POST" && pathname === "/api/pipeline/analyze-and-synthesize") {
        if (!this.pipeline) {
          throw new AppError(ErrorCodes.INTERNAL_ERROR, "HybridVideoPipeline is not initialized.");
        }
        const body = (await this.readJsonBody(req)) as unknown as HybridVideoRequest;
        if (!body.filePath || !body.instructions) {
          throw new AppError(ErrorCodes.INVALID_INPUT, "Fields 'filePath' and 'instructions' are required.");
        }
        const task = await this.pipeline.analyzeSingle({
          ...body,
          provider: body.provider ?? "auto",
          synthesizeWithGeminiWeb: true
        });
        this.sendJson(res, 200, { ok: task.state === "completed", task });
        return;
      }

      if (method === "POST" && pathname === "/api/tasks/batch") {
        if (!this.pipeline) {
          throw new AppError(ErrorCodes.INTERNAL_ERROR, "HybridVideoPipeline is not initialized.");
        }
        const body = (await this.readJsonBody(req)) as unknown as BatchVideoRequest;
        if (!Array.isArray(body.videos) || body.videos.length === 0) {
          throw new AppError(ErrorCodes.INVALID_INPUT, "Field 'videos' must be a non-empty array.");
        }
        const batchResult = await this.pipeline.analyzeBatch(body);
        this.sendJson(res, 200, { ok: true, ...batchResult });
        return;
      }

      // ---- Google Flow routes (image & video creation) ----
      if (method === "GET" && pathname === "/api/flow/status") {
        if (!this.flow) {
          throw new AppError(ErrorCodes.GEMINI_UNAVAILABLE, "Google Flow controller is not initialized.");
        }
        const flowPage =
          this.engine.getPages().find((p) => this.flow!.isFlowUrl(p.url())) ?? this.engine.getActivePageOrNull();
        if (!flowPage) {
          this.sendJson(res, 200, { onFlow: false, authenticated: false, ready: false, generating: false, creditLimitReached: false });
          return;
        }
        this.sendJson(res, 200, await this.flow.getStatus(flowPage));
        return;
      }

      if (method === "POST" && (pathname === "/api/flow/generate-image" || pathname === "/api/flow/generate-video")) {
        if (!this.flow || !this.tabPool) {
          throw new AppError(ErrorCodes.INTERNAL_ERROR, "Google Flow controller or TabPool is not initialized.");
        }
        const body = (await this.readJsonBody(req)) as unknown as Omit<FlowGenerateRequest, "type">;
        if (!body.prompt) {
          throw new AppError(ErrorCodes.INVALID_INPUT, "Field 'prompt' is required.");
        }
        const validatedRefs = (body.referenceFiles || []).map((f) => this.security.validateFilePath(f));
        const type = pathname.endsWith("generate-image") ? "image" : "video";
        const result = await this.tabPool.withTab(this.config.flowUrl, (page) =>
          this.flow!.generate(page, { ...body, type, referenceFiles: validatedRefs })
        );
        this.sendJson(res, 200, { ok: true, result });
        return;
      }

      if (method === "POST" && pathname === "/api/flow/generate-batch") {
        if (!this.flow || !this.tabPool) {
          throw new AppError(ErrorCodes.INTERNAL_ERROR, "Google Flow controller or TabPool is not initialized.");
        }
        const body = (await this.readJsonBody(req)) as { items?: FlowGenerateRequest[] };
        if (!Array.isArray(body.items) || body.items.length === 0) {
          throw new AppError(ErrorCodes.INVALID_INPUT, "Field 'items' must be a non-empty array.");
        }
        const safeItems = body.items.map((item) => ({
          ...item,
          referenceFiles: (item.referenceFiles || []).map((f) => this.security.validateFilePath(f))
        }));
        const results = await this.tabPool.runBatch(safeItems, this.config.flowUrl, (item, page) =>
          this.flow!.generate(page, item)
        );
        this.sendJson(res, 200, {
          ok: true,
          pool: { maxParallelTabs: this.config.browser.maxParallelTabs, totalItems: safeItems.length },
          results
        });
        return;
      }

      // ---- Google NotebookLM routes ----
      if (method === "GET" && pathname === "/api/notebooklm/status") {
        if (!this.notebookLm) {
          throw new AppError(ErrorCodes.GEMINI_UNAVAILABLE, "NotebookLM controller is not initialized.");
        }
        const page =
          this.engine.getPages().find((p) => this.notebookLm!.isNotebookLmUrl(p.url())) ??
          this.engine.getActivePageOrNull();
        if (!page) {
          this.sendJson(res, 200, { onNotebookLm: false, authenticated: false, ready: false, inNotebook: false, generating: false });
          return;
        }
        this.sendJson(res, 200, await this.notebookLm.getStatus(page));
        return;
      }

      if (method === "GET" && pathname === "/api/notebooklm/notebooks") {
        if (!this.notebookLm) {
          throw new AppError(ErrorCodes.GEMINI_UNAVAILABLE, "NotebookLM controller is not initialized.");
        }
        const page =
          this.engine.getPages().find((p) => this.notebookLm!.isNotebookLmUrl(p.url())) ?? this.engine.getActivePage();
        this.sendJson(res, 200, { ok: true, notebooks: await this.notebookLm.listNotebooks(page) });
        return;
      }

      if (method === "POST" && pathname === "/api/notebooklm/create-notebook") {
        if (!this.notebookLm) {
          throw new AppError(ErrorCodes.GEMINI_UNAVAILABLE, "NotebookLM controller is not initialized.");
        }
        const page =
          this.engine.getPages().find((p) => this.notebookLm!.isNotebookLmUrl(p.url())) ?? this.engine.getActivePage();
        this.sendJson(res, 200, { ok: true, ...(await this.notebookLm.createNotebook(page)) });
        return;
      }

      if (method === "POST" && pathname === "/api/notebooklm/add-sources") {
        if (!this.notebookLm) {
          throw new AppError(ErrorCodes.GEMINI_UNAVAILABLE, "NotebookLM controller is not initialized.");
        }
        const body = (await this.readJsonBody(req)) as { filePaths?: string[]; urls?: string[] };
        const page =
          this.engine.getPages().find((p) => this.notebookLm!.isNotebookLmUrl(p.url())) ?? this.engine.getActivePage();
        const uploadedFiles = body.filePaths?.length
          ? await this.notebookLm.uploadSources(
              page,
              body.filePaths.map((f) => this.security.validateFilePath(f))
            )
          : undefined;
        let urlsAdded = 0;
        if (Array.isArray(body.urls)) {
          for (const u of body.urls) {
            if (typeof u === "string" && /^https?:\/\//i.test(u)) {
              await this.notebookLm.addUrlSource(page, u);
              urlsAdded++;
            }
          }
        }
        this.sendJson(res, 200, { ok: true, uploadedFiles, urlsAdded });
        return;
      }

      if (method === "POST" && pathname === "/api/notebooklm/ask") {
        if (!this.notebookLm) {
          throw new AppError(ErrorCodes.GEMINI_UNAVAILABLE, "NotebookLM controller is not initialized.");
        }
        const body = await this.readJsonBody(req);
        const question = String(body.question || "");
        if (!question) throw new AppError(ErrorCodes.INVALID_INPUT, "Field 'question' is required.");
        const page =
          this.engine.getPages().find((p) => this.notebookLm!.isNotebookLmUrl(p.url())) ?? this.engine.getActivePage();
        const result = await this.notebookLm.ask(page, question);
        this.sendJson(res, 200, { ok: true, ...result });
        return;
      }

      if (method === "POST" && pathname === "/api/notebooklm/audio-overview") {
        if (!this.notebookLm) {
          throw new AppError(ErrorCodes.GEMINI_UNAVAILABLE, "NotebookLM controller is not initialized.");
        }
        const page =
          this.engine.getPages().find((p) => this.notebookLm!.isNotebookLmUrl(p.url())) ?? this.engine.getActivePage();
        this.sendJson(res, 200, { ok: true, ...(await this.notebookLm.generateAudioOverview(page)) });
        return;
      }

      // ---- Task routes ----
      if (method === "POST" && pathname === "/api/tasks/create") {
        const body = (await this.readJsonBody(req)) as unknown as CreateTaskInput;
        if (!body.instructions) {
          throw new AppError(ErrorCodes.INVALID_INPUT, "Field 'instructions' is required.");
        }
        const task = this.tasks.createTask({
          type: body.type || "text",
          mode: body.mode,
          instructions: body.instructions,
          files: body.files || [],
          sessionId: body.sessionId,
          conversationId: body.conversationId
        });
        this.sendJson(res, 201, { ok: true, task });
        return;
      }

      if (method === "GET" && pathname === "/api/tasks") {
        const state = parsedUrl.searchParams.get("state") as TaskState | null;
        const limitRaw = parsedUrl.searchParams.get("limit");
        const limit = limitRaw ? Number.parseInt(limitRaw, 10) : undefined;
        this.sendJson(res, 200, { tasks: this.tasks.listTasks({ state: state ?? undefined, limit }) });
        return;
      }

      const taskMatch = pathname.match(/^\/api\/tasks\/([^/]+)(\/result|\/cancel)?$/);
      if (taskMatch) {
        const taskId = decodeURIComponent(taskMatch[1]);
        const sub = taskMatch[2];
        const task = this.tasks.getTask(taskId);
        if (!task) throw new AppError(ErrorCodes.TASK_NOT_FOUND, `Task '${taskId}' not found.`);

        if (method === "GET" && !sub) {
          this.sendJson(res, 200, { ok: true, task });
          return;
        }
        if (method === "GET" && sub === "/result") {
          this.sendJson(res, 200, { ok: true, id: task.id, state: task.state, result: task.result, error: task.error });
          return;
        }
        if (method === "POST" && sub === "/cancel") {
          const cancelled = await this.tasks.cancelTask(taskId);
          this.sendJson(res, 200, { ok: cancelled, id: taskId });
          return;
        }
      }

      // ---- Session routes ----
      if (method === "GET" && pathname === "/api/sessions") {
        this.sendJson(res, 200, { sessions: this.sessions.list(false) });
        return;
      }

      if (method === "POST" && pathname === "/api/sessions") {
        const body = await this.readJsonBody(req);
        const session = this.sessions.create(String(body.title || "New Gemini Session"));
        this.sendJson(res, 201, { ok: true, session });
        return;
      }

      this.sendJson(res, 404, { ok: false, error: { code: "NOT_FOUND", message: `Route not found: ${method} ${pathname}` } });
    } catch (err) {
      if (err instanceof AppError) {
        const status = err.code === ErrorCodes.UNAUTHORIZED ? 401 : err.code === ErrorCodes.TASK_NOT_FOUND ? 404 : 400;
        this.sendJson(res, status, { ok: false, error: err.toJSON() });
        return;
      }
      this.sendJson(res, 500, {
        ok: false,
        error: {
          code: ErrorCodes.INTERNAL_ERROR,
          message: err instanceof Error ? err.message : String(err)
        }
      });
    }
  }

  private getOpenApiSpec() {
    return {
      openapi: "3.0.3",
      info: {
        title: "Gemini Autonomous Browser Agent API",
        version: "1.0.0",
        description: "Local authenticated HTTP + WebSocket API for operating Gemini Web via Chromium & Playwright."
      },
      servers: [{ url: `http://${this.config.api.host}:${this.config.api.port}` }],
      paths: {
        "/health": { get: { summary: "Health check" } },
        "/api/browser/status": { get: { summary: "Get browser and tab status" } },
        "/api/browser/page": { get: { summary: "Get active page URL and title" } },
        "/api/browser/dom": { get: { summary: "Get compact DOM snapshot" } },
        "/api/browser/navigate": { post: { summary: "Navigate active tab to URL" } },
        "/api/browser/action": { post: { summary: "Execute locator-first browser action" } },
        "/api/browser/screenshot": { post: { summary: "Capture active page screenshot (base64 PNG)" } },
        "/api/gemini/status": { get: { summary: "Get Gemini auth and generation status" } },
        "/api/gemini/conversations": { get: { summary: "List visible Gemini conversations" } },
        "/api/gemini/new-conversation": { post: { summary: "Start a new Gemini conversation" } },
        "/api/gemini/select-conversation": { post: { summary: "Switch to a Gemini conversation" } },
        "/api/gemini/send-message": { post: { summary: "Send a prompt to Gemini Web" } },
        "/api/gemini/upload-file": { post: { summary: "Upload a validated local file to Gemini Web" } },
        "/api/gemini/latest-response": { get: { summary: "Extract only the latest Gemini response" } },
        "/api/gemini/stop-generation": { post: { summary: "Stop active Gemini generation" } },
        "/api/pool/status": { get: { summary: "Get 4-tab parallel worker pool status" } },
        "/api/aistudio/status": { get: { summary: "Get Google AI Studio auth, token count, and limit status" } },
        "/api/aistudio/analyze": { post: { summary: "Analyse video via Google AI Studio (auto-fallback to Gemini Web on limit)" } },
        "/api/pipeline/analyze-and-synthesize": { post: { summary: "Analyse video in Google AI Studio then feed compact output to Gemini Web for narrative/guidance" } },
        "/api/tasks/batch": { post: { summary: "Analyse up to 4 videos in parallel using 4 browser tabs" } },
        "/api/flow/status": { get: { summary: "Get Google Flow auth, generation, and credit status" } },
        "/api/flow/generate-image": { post: { summary: "Generate image(s) using Google Flow" } },
        "/api/flow/generate-video": { post: { summary: "Generate video(s) using Google Flow" } },
        "/api/flow/generate-batch": { post: { summary: "Generate up to 4 images/videos in parallel via Google Flow" } },
        "/api/notebooklm/status": { get: { summary: "Get Google NotebookLM auth and notebook status" } },
        "/api/notebooklm/notebooks": { get: { summary: "List visible NotebookLM notebooks" } },
        "/api/notebooklm/create-notebook": { post: { summary: "Create a new NotebookLM notebook" } },
        "/api/notebooklm/add-sources": { post: { summary: "Upload local files or URL/YouTube sources to NotebookLM" } },
        "/api/notebooklm/ask": { post: { summary: "Ask a grounded question inside NotebookLM" } },
        "/api/notebooklm/audio-overview": { post: { summary: "Trigger Audio Overview generation in NotebookLM" } },
        "/api/tasks/create": { post: { summary: "Create an autonomous multimodal analysis task" } },
        "/api/tasks": { get: { summary: "List persisted tasks" } },
        "/api/tasks/{id}": { get: { summary: "Get task status and events" } },
        "/api/tasks/{id}/result": { get: { summary: "Get task result" } },
        "/api/tasks/{id}/cancel": { post: { summary: "Cancel a running task" } }
      }
    };
  }
}
