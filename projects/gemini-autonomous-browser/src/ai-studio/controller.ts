import * as path from "node:path";
import type { Page } from "playwright-core";
import { AppError, ErrorCodes } from "../shared/errors";
import type { AiStudioStatus } from "../shared/types";
import { validateStructuredSchema } from "./schemas";

const LIMIT_ERROR_PATTERNS = [
  /quota\s+exceeded/i,
  /rate\s+limit/i,
  /too\s+many\s+requests/i,
  /resource\s+has\s+been\s+exhausted/i,
  /exceeds?\s+the\s+maximum\s+number\s+of\s+tokens/i,
  /token\s+limit/i,
  /daily\s+limit/i,
  /free\s+tier\s+limit/i,
  /\b429\b/
];

export interface AiStudioRunOptions {
  page: Page;
  aiStudioUrl?: string;
  filePath?: string;
  prompt: string;
  systemInstructions?: string;
  structuredSchema?: Record<string, unknown>;
  tokenLimitThreshold?: number;
  uploadTimeoutMs?: number;
  generationTimeoutMs?: number;
}

export interface AiStudioRunResult {
  response: string;
  structuredData?: unknown;
  tokensUsed?: number;
  sourceUrl: string;
}

export class AiStudioController {
  constructor(
    private readonly defaultUrl = "https://aistudio.google.com/prompts/new_chat",
    private readonly defaultTokenLimit = 900_000
  ) {}

  public async getStatus(page: Page, tokenLimitThreshold = this.defaultTokenLimit): Promise<AiStudioStatus> {
    try {
      const url = page.url();
      const onAiStudio = url.includes("aistudio.google.com");

      if (url.includes("accounts.google.com")) {
        return {
          url,
          onAiStudio: false,
          authenticated: false,
          ready: false,
          generating: false,
          limitReached: false,
          structuredOutputsEnabled: false,
          lastCheckedAt: new Date().toISOString(),
          error: "Google Sign-In required for AI Studio."
        };
      }

      if (!onAiStudio) {
        return {
          url,
          onAiStudio: false,
          authenticated: false,
          ready: false,
          generating: false,
          limitReached: false,
          structuredOutputsEnabled: false,
          lastCheckedAt: new Date().toISOString()
        };
      }

      const info = await page.evaluate(() => {
        const isVisible = (el: Element): boolean => {
          const r = el.getBoundingClientRect();
          if (r.width <= 0 || r.height <= 0) return false;
          const s = window.getComputedStyle(el);
          return s.display !== "none" && s.visibility !== "hidden" && Number(s.opacity || "1") > 0;
        };

        const hasComposer = Boolean(
          Array.from(
            document.querySelectorAll("textarea[placeholder*='prompt' i], textarea, [contenteditable='true']")
          ).find(isVisible)
        );

        const bodyText = document.body?.innerText || "";
        const tokenMatch = bodyText.match(/([\d,]+)\s+tokens?\b/i);
        const tokenCount = tokenMatch ? Number.parseInt(tokenMatch[1].replace(/,/g, ""), 10) : undefined;

        const stopBtn = Array.from(document.querySelectorAll("button")).find((b) => {
          if (!isVisible(b)) return false;
          const label = (b.getAttribute("aria-label") || b.textContent || "").trim().toLowerCase();
          return label === "stop" || label.includes("stop generating") || label.includes("cancel run");
        });

        const alerts = Array.from(
          document.querySelectorAll("[role='alert'], .error, .mat-mdc-snack-bar-label, .error-message")
        )
          .filter(isVisible)
          .map((e) => (e.textContent || "").replace(/\s+/g, " ").trim())
          .filter(Boolean);

        const structuredChip = Array.from(document.querySelectorAll("button, span, div")).some((el) => {
          if (!isVisible(el)) return false;
          return (el.textContent || "").trim().toLowerCase() === "structured outputs";
        });

        return {
          hasComposer,
          tokenCount: Number.isFinite(tokenCount) ? tokenCount : undefined,
          generating: Boolean(stopBtn),
          alerts,
          structuredChip
        };
      });

      const matchedAlert = info.alerts.find((msg) => LIMIT_ERROR_PATTERNS.some((p) => p.test(msg)));
      const tokenExceeded =
        typeof info.tokenCount === "number" && info.tokenCount >= tokenLimitThreshold;
      const limitReached = Boolean(matchedAlert) || tokenExceeded;
      const limitReason = matchedAlert
        ? matchedAlert
        : tokenExceeded
        ? `Token count (${info.tokenCount}) reached threshold (${tokenLimitThreshold}).`
        : undefined;

      return {
        url,
        onAiStudio: true,
        authenticated: info.hasComposer,
        ready: info.hasComposer && !info.generating && !limitReached,
        generating: info.generating,
        tokenCount: info.tokenCount,
        limitReached,
        limitReason,
        structuredOutputsEnabled: info.structuredChip,
        lastCheckedAt: new Date().toISOString()
      };
    } catch (err) {
      return {
        url: page.url(),
        onAiStudio: false,
        authenticated: false,
        ready: false,
        generating: false,
        limitReached: false,
        structuredOutputsEnabled: false,
        lastCheckedAt: new Date().toISOString(),
        error: err instanceof Error ? err.message : String(err)
      };
    }
  }

  public async ensureOpen(page: Page, aiStudioUrl = this.defaultUrl): Promise<void> {
    if (!page.url().includes("aistudio.google.com/prompts")) {
      await page.goto(aiStudioUrl, { waitUntil: "domcontentloaded", timeout: 45_000 });
      await page.waitForTimeout(1500);
    }
  }

  public async checkLimitError(page: Page, tokenLimitThreshold = this.defaultTokenLimit): Promise<string | null> {
    const status = await this.getStatus(page, tokenLimitThreshold);
    return status.limitReached ? status.limitReason || "AI Studio limit reached." : null;
  }

  public async setSystemInstructions(page: Page, text: string, title = "Video Analyst"): Promise<boolean> {
    if (!text.trim()) return false;
    try {
      // Open the System instructions card/drawer on the right sidebar
      const trigger = page
        .locator("button, [role='button'], div")
        .filter({ hasText: /System instructions/i })
        .first();
      if (await trigger.isVisible({ timeout: 2500 }).catch(() => false)) {
        await trigger.click();
        await page.waitForTimeout(400);
      }

      // Optional title input inside the drawer
      const titleInput = page.locator("input[placeholder*='Title' i]").first();
      if (await titleInput.isVisible({ timeout: 1000 }).catch(() => false)) {
        await titleInput.fill(title);
      }

      // System instructions textarea
      const bodyArea = page
        .locator("textarea[placeholder*='tone and style' i], textarea[aria-label*='System instructions' i]")
        .first();
      if (await bodyArea.isVisible({ timeout: 2500 }).catch(() => false)) {
        await bodyArea.fill(text);
        // Close drawer if a close button is visible
        const closeBtn = page.locator("button[aria-label*='Close' i]").first();
        if (await closeBtn.isVisible({ timeout: 1000 }).catch(() => false)) {
          await closeBtn.click().catch(() => {});
        }
        return true;
      }
      return false;
    } catch {
      return false;
    }
  }

  public async setStructuredOutputSchema(page: Page, schema: Record<string, unknown>): Promise<boolean> {
    const check = validateStructuredSchema(schema);
    if (!check.valid) {
      throw new AppError(ErrorCodes.INVALID_INPUT, `Invalid Structured Outputs schema: ${check.error}`);
    }

    try {
      // Enable Structured outputs toggle if not already active
      const toggleRow = page.locator("text=Structured outputs").first();
      if (await toggleRow.isVisible({ timeout: 2000 }).catch(() => false)) {
        const container = toggleRow.locator("xpath=ancestor::*[self::div or self::section][1]");
        const switchBtn = container.locator("button[role='switch'], mat-slide-toggle button, input[type='checkbox']").first();
        if (await switchBtn.isVisible({ timeout: 1000 }).catch(() => false)) {
          const checked = await switchBtn.getAttribute("aria-checked");
          if (checked !== "true") {
            await switchBtn.click();
            await page.waitForTimeout(300);
          }
        }

        // Click "Edit" button to open the OpenAPI schema modal
        const editBtn = container.getByRole("button", { name: /edit/i }).first();
        if (await editBtn.isVisible({ timeout: 1500 }).catch(() => false)) {
          await editBtn.click();
          await page.waitForTimeout(400);
        }
      }

      // Ensure Code Editor mode is selected
      const codeTab = page.getByRole("button", { name: /code editor/i }).first();
      if (await codeTab.isVisible({ timeout: 1500 }).catch(() => false)) {
        await codeTab.click();
        await page.waitForTimeout(250);
      }

      // Fill schema JSON into editor (textarea or CodeMirror/Monaco contenteditable)
      const jsonText = JSON.stringify(schema, null, 2);
      const editorTextarea = page.locator("[role='dialog'] textarea, .cdk-overlay-pane textarea").first();
      if (await editorTextarea.isVisible({ timeout: 2000 }).catch(() => false)) {
        await editorTextarea.fill(jsonText);
      } else {
        const codeEditor = page.locator("[role='dialog'] [contenteditable='true'], .cdk-overlay-pane .cm-content").first();
        if (await codeEditor.isVisible({ timeout: 2000 }).catch(() => false)) {
          await codeEditor.click();
          await page.keyboard.press("Control+A");
          await page.keyboard.insertText(jsonText);
        } else {
          return false;
        }
      }

      await page.waitForTimeout(250);
      const saveBtn = page.getByRole("button", { name: /^save$/i }).first();
      if (await saveBtn.isVisible({ timeout: 2000 }).catch(() => false)) {
        if (await saveBtn.isEnabled().catch(() => false)) {
          await saveBtn.click();
          await page.waitForTimeout(300);
          return true;
        }
        // Close invalid dialog cleanly so page isn't blocked
        const closeBtn = page.locator("[role='dialog'] button[aria-label*='Close' i]").first();
        await closeBtn.click().catch(() => {});
        return false;
      }
      return false;
    } catch {
      return false;
    }
  }

  public async uploadFile(page: Page, filePath: string): Promise<void> {
    const fileName = path.basename(filePath);

    // Strategy 1: Direct input[type='file']
    const directInput = page.locator("input[type='file']").first();
    if ((await directInput.count()) > 0) {
      await directInput.setInputFiles(filePath);
      return;
    }

    // Strategy 2: Click "+" / Insert media button and intercept filechooser
    const addCandidates = [
      () => page.getByRole("button", { name: /insert|add|upload/i }),
      () => page.locator("button[aria-label*='Insert' i], button[aria-label*='Upload' i], button[aria-label*='Add' i]")
    ];

    for (const getLoc of addCandidates) {
      try {
        const btn = getLoc().first();
        if (!(await btn.isVisible({ timeout: 2000 }))) continue;

        const chooserPromise = page.waitForEvent("filechooser", { timeout: 3000 }).catch(() => null);
        await btn.click();
        let chooser = await chooserPromise;

        if (!chooser) {
          const uploadMenuItem = page
            .getByRole("menuitem", { name: /upload\s*file|upload/i })
            .first();
          if (await uploadMenuItem.isVisible({ timeout: 2000 }).catch(() => false)) {
            const nestedPromise = page.waitForEvent("filechooser", { timeout: 5000 }).catch(() => null);
            await uploadMenuItem.click();
            chooser = await nestedPromise;
          }
        }

        if (chooser) {
          await chooser.setFiles(filePath);
          return;
        }

        const lateInput = page.locator("input[type='file']").first();
        if ((await lateInput.count()) > 0) {
          await lateInput.setInputFiles(filePath);
          return;
        }
      } catch {
        // Next candidate
      }
    }

    throw new AppError(
      ErrorCodes.UPLOAD_FAILED,
      `Could not find Google AI Studio file upload control for '${fileName}'.`,
      true
    );
  }

  public async waitForUploadAndProcessing(page: Page, fileName: string, timeoutMs = 300_000): Promise<void> {
    const start = Date.now();
    let seenMedia = false;
    let readyTicks = 0;

    while (Date.now() - start < timeoutMs) {
      const limitErr = await this.checkLimitError(page);
      if (limitErr) {
        throw new AppError(ErrorCodes.TOKEN_LIMIT_REACHED, limitErr, true);
      }

      const state = await page.evaluate((targetName: string) => {
        const isVisible = (el: Element): boolean => {
          const r = el.getBoundingClientRect();
          if (r.width <= 0 || r.height <= 0) return false;
          const s = window.getComputedStyle(el);
          return s.display !== "none" && s.visibility !== "hidden" && Number(s.opacity || "1") > 0;
        };

        const bodyLower = (document.body?.innerText || "").toLowerCase();
        const hasName = bodyLower.includes(targetName.toLowerCase());
        const mediaEl = document.querySelectorAll("ms-prompt-media, video, [data-test-id*='media'], .media-chip").length > 0;

        // Visible spinners ONLY inside the prompt input/media bar
        const promptArea = document.querySelector("ms-prompt-input-wrapper, .prompt-input-wrapper, form") || document.body;
        const visibleSpinners = Array.from(
          promptArea.querySelectorAll("[role='progressbar'], mat-progress-spinner, mat-progress-bar")
        ).filter(isVisible).length;

        const runBtn = Array.from(document.querySelectorAll("button")).find((b) => {
          if (!isVisible(b)) return false;
          const txt = (b.textContent || "").toLowerCase();
          return txt.includes("run");
        });
        const runReady = Boolean(runBtn) && !(runBtn as HTMLButtonElement).disabled && runBtn?.getAttribute("aria-disabled") !== "true";

        return { hasName, mediaEl, visibleSpinners, runReady };
      }, fileName);

      if (state.hasName || state.mediaEl) seenMedia = true;
      if (seenMedia && state.visibleSpinners === 0) {
        readyTicks++;
        if (readyTicks >= 2 || state.runReady) return;
      } else {
        readyTicks = 0;
      }

      await page.waitForTimeout(1000);
    }

    throw new AppError(
      ErrorCodes.PROCESSING_TIMEOUT,
      `Timed out waiting for '${fileName}' in Google AI Studio.`,
      true
    );
  }

  public async sendPromptAndWait(
    page: Page,
    prompt: string,
    generationTimeoutMs = 600_000,
    tokenLimitThreshold = this.defaultTokenLimit
  ): Promise<AiStudioRunResult> {
    const composer = page
      .locator("textarea[placeholder*='Start typing a prompt' i], textarea[placeholder*='prompt' i], textarea")
      .first();
    await composer.click({ timeout: 5000 });
    await composer.fill(prompt);

    const initialTurns = await page.locator("ms-chat-turn, .model-prompt-container").count();

    const runBtn = page.getByRole("button", { name: /run/i }).first();
    if (await runBtn.isVisible({ timeout: 2000 }).catch(() => false)) {
      await runBtn.click();
    } else {
      await page.keyboard.press("Control+Enter");
    }

    const start = Date.now();
    let stableIdleTicks = 0;
    let lastTextLen = 0;

    while (Date.now() - start < generationTimeoutMs) {
      const limitErr = await this.checkLimitError(page, tokenLimitThreshold);
      if (limitErr) {
        throw new AppError(ErrorCodes.TOKEN_LIMIT_REACHED, limitErr, true);
      }

      const snap = await page.evaluate(() => {
        const isVisible = (el: Element): boolean => {
          const r = el.getBoundingClientRect();
          if (r.width <= 0 || r.height <= 0) return false;
          const s = window.getComputedStyle(el);
          return s.display !== "none" && s.visibility !== "hidden" && Number(s.opacity || "1") > 0;
        };

        const stopBtn = Array.from(document.querySelectorAll("button")).find((b) => {
          if (!isVisible(b)) return false;
          const label = (b.getAttribute("aria-label") || b.textContent || "").trim().toLowerCase();
          return label === "stop" || label.includes("stop generating") || label.includes("cancel");
        });

        const turns = Array.from(
          document.querySelectorAll("ms-chat-turn[data-turn-role='Model'], ms-cmark-node, .model-prompt-container")
        );
        const last = turns.length > 0 ? turns[turns.length - 1] : null;
        const text = (last?.textContent || "").trim();

        const tokenMatch = (document.body?.innerText || "").match(/([\d,]+)\s+tokens?\b/i);
        const tokensUsed = tokenMatch ? Number.parseInt(tokenMatch[1].replace(/,/g, ""), 10) : undefined;

        return {
          generating: Boolean(stopBtn),
          turnCount: document.querySelectorAll("ms-chat-turn, .model-prompt-container").length,
          text,
          tokensUsed: Number.isFinite(tokensUsed) ? tokensUsed : undefined
        };
      });

      const hasNewOutput = snap.turnCount > initialTurns && snap.text.length > 0;
      const growing = snap.text.length > lastTextLen;
      lastTextLen = snap.text.length;

      if (snap.generating || growing) {
        stableIdleTicks = 0;
      } else if (hasNewOutput) {
        stableIdleTicks++;
        if (stableIdleTicks >= 3) {
          let structuredData: unknown;
          try {
            structuredData = JSON.parse(snap.text);
          } catch {
            // Leave undefined if prose/markdown
          }
          return {
            response: snap.text,
            structuredData,
            tokensUsed: snap.tokensUsed,
            sourceUrl: page.url()
          };
        }
      }

      await page.waitForTimeout(1000);
    }

    throw new AppError(
      ErrorCodes.GENERATION_TIMEOUT,
      `Google AI Studio response exceeded timeout (${Math.round(generationTimeoutMs / 1000)}s).`,
      true
    );
  }

  public async runFullAnalysis(opts: AiStudioRunOptions): Promise<AiStudioRunResult> {
    const { page, aiStudioUrl, filePath, prompt, systemInstructions, structuredSchema } = opts;
    await this.ensureOpen(page, aiStudioUrl);

    const status = await this.getStatus(page, opts.tokenLimitThreshold ?? this.defaultTokenLimit);
    if (!status.authenticated) {
      throw new AppError(ErrorCodes.AUTH_REQUIRED, "Google AI Studio login required. Please sign in manually.", true);
    }
    if (status.limitReached) {
      throw new AppError(ErrorCodes.TOKEN_LIMIT_REACHED, status.limitReason || "AI Studio token/quota limit reached.", true);
    }

    if (systemInstructions) {
      await this.setSystemInstructions(page, systemInstructions);
    }
    if (structuredSchema) {
      await this.setStructuredOutputSchema(page, structuredSchema);
    }
    if (filePath) {
      await this.uploadFile(page, filePath);
      await this.waitForUploadAndProcessing(page, path.basename(filePath), opts.uploadTimeoutMs ?? 300_000);
    }

    return this.sendPromptAndWait(
      page,
      prompt,
      opts.generationTimeoutMs ?? 600_000,
      opts.tokenLimitThreshold ?? this.defaultTokenLimit
    );
  }
}
