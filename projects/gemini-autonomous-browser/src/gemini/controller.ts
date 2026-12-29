import type { ChromiumEngine } from "../browser-engine/chromium";
import { AppError, ErrorCodes } from "../shared/errors";
import type { GeminiStatus } from "../shared/types";
import { GeminiAuthentication } from "./authentication";
import { GeminiConversationManager } from "./conversation";
import { GeminiGenerationMonitor } from "./generation";
import { GeminiResponseExtractor } from "./response";
import { GeminiUploadManager } from "./upload";

export class GeminiController {
  private readonly auth = new GeminiAuthentication();
  private readonly conversations = new GeminiConversationManager();
  private readonly uploader = new GeminiUploadManager();
  private readonly generation = new GeminiGenerationMonitor();
  private readonly extractor = new GeminiResponseExtractor();

  constructor(
    private readonly engine: ChromiumEngine,
    private readonly geminiUrl = "https://gemini.google.com/"
  ) {}

  private getPage() {
    return this.engine.getActivePage();
  }

  public async getStatus(): Promise<GeminiStatus> {
    try {
      const page = this.engine.getActivePageOrNull();
      if (!page) {
        return {
          url: "",
          onGemini: false,
          authenticated: false,
          ready: false,
          generating: false,
          uploading: false,
          processingAttachment: false,
          lastCheckedAt: new Date().toISOString(),
          error: "Browser page not ready"
        };
      }
      const authResult = await this.auth.check(page);
      const genStatus = await this.generation.getStatus(page).catch(() => ({ generating: false }));
      const current = await this.conversations.getCurrent(page);

      return {
        url: authResult.url,
        onGemini: authResult.onGemini,
        authenticated: authResult.authenticated,
        ready: authResult.onGemini && authResult.authenticated && !genStatus.generating,
        generating: genStatus.generating,
        uploading: false,
        processingAttachment: false,
        currentConversationId: current.id,
        currentConversationTitle: current.title,
        lastCheckedAt: new Date().toISOString()
      };
    } catch (err) {
      return {
        url: "",
        onGemini: false,
        authenticated: false,
        ready: false,
        generating: false,
        uploading: false,
        processingAttachment: false,
        lastCheckedAt: new Date().toISOString(),
        error: err instanceof Error ? err.message : String(err)
      };
    }
  }

  public async ensureOpen(): Promise<void> {
    const page = this.getPage();
    if (!page.url().includes("gemini.google.com")) {
      await page.goto(this.geminiUrl, { waitUntil: "domcontentloaded" });
      await page.waitForTimeout(1000);
    }
  }

  public async checkAuthentication() {
    return this.auth.check(this.getPage());
  }

  public async getCurrentConversation() {
    return this.conversations.getCurrent(this.getPage());
  }

  public async listConversations() {
    return this.conversations.list(this.getPage());
  }

  public async createConversation() {
    await this.ensureOpen();
    return this.conversations.createNew(this.getPage());
  }

  public async selectConversation(id: string) {
    await this.ensureOpen();
    return this.conversations.select(this.getPage(), id);
  }

  public async getConversationHistory() {
    return this.extractor.getConversationHistory(this.getPage());
  }

  public async sendMessage(text: string): Promise<{ sent: true; timestamp: string }> {
    const page = this.getPage();
    const auth = await this.auth.check(page);
    if (!auth.authenticated) {
      throw new AppError(ErrorCodes.AUTH_REQUIRED, auth.reason, true);
    }

    const composerCandidates = [
      () => page.getByRole("textbox"),
      () => page.locator("[contenteditable='true'][role='textbox']"),
      () => page.locator("rich-textarea [contenteditable='true']"),
      () => page.locator("textarea")
    ];

    let composerFound = false;
    for (const getLoc of composerCandidates) {
      try {
        const loc = getLoc().first();
        if (await loc.isVisible({ timeout: 2500 })) {
          await loc.click();
          await page.keyboard.insertText(text);
          composerFound = true;
          break;
        }
      } catch {
        // Next candidate
      }
    }

    if (!composerFound) {
      throw new AppError(
        ErrorCodes.ELEMENT_NOT_FOUND,
        "Could not locate Gemini prompt input box on the current page.",
        true
      );
    }

    // Try clicking Send button (exact aria-label match first), fallback to Enter
    const sendBtnCandidates = [
      () => page.getByRole("button", { name: /send message/i }),
      () => page.locator("button[aria-label*='Send message' i], button[aria-label='Send' i]"),
      () => page.getByRole("button", { name: /^send$/i })
    ];

    let sentByButton = false;
    for (const getBtn of sendBtnCandidates) {
      const sendBtn = getBtn().first();
      if (await sendBtn.isVisible({ timeout: 1500 }).catch(() => false)) {
        await sendBtn.click();
        sentByButton = true;
        break;
      }
    }
    if (!sentByButton) {
      await page.keyboard.press("Enter");
    }

    return { sent: true, timestamp: new Date().toISOString() };
  }

  public async uploadFile(filePath: string) {
    await this.ensureOpen();
    return this.uploader.uploadFile(this.getPage(), filePath);
  }

  public async waitForUpload(fileName: string, timeoutMs = 300_000) {
    return this.uploader.waitForUploadAndProcessing(this.getPage(), fileName, timeoutMs);
  }

  public async waitForResponse(timeoutMs = 600_000) {
    await this.generation.waitForCompletion(this.getPage(), timeoutMs);
    return this.getLatestResponse();
  }

  public async getLatestResponse(): Promise<string> {
    return this.extractor.getLatestResponse(this.getPage());
  }

  public async getCompleteResponse(timeoutMs = 600_000): Promise<string> {
    await this.generation.waitForCompletion(this.getPage(), timeoutMs);
    return this.extractor.getLatestResponse(this.getPage());
  }

  public async stopGeneration(): Promise<boolean> {
    return this.generation.stop(this.getPage());
  }

  public async getGenerationStatus() {
    return this.generation.getStatus(this.getPage());
  }
}
