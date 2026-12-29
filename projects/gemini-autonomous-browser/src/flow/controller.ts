import * as fs from "node:fs";
import * as path from "node:path";
import type { Page } from "playwright-core";
import { AppError, ErrorCodes } from "../shared/errors";
import type { FlowGenerationResult, FlowStatus } from "../shared/types";

const CREDIT_LIMIT_PATTERNS = [
  /out of credits/i,
  /insufficient credits/i,
  /quota\s+exceeded/i,
  /rate\s+limit/i,
  /daily\s+limit/i,
  /not enough credits/i
];

export interface FlowGenerateRequest {
  type: "image" | "video";
  prompt: string;
  referenceFiles?: string[];
  aspectRatio?: string;
  outputCount?: number;
  outputDir?: string;
  newProject?: boolean;
  timeoutMs?: number;
}

export class GoogleFlowController {
  constructor(private readonly defaultUrl = "https://labs.google/fx/tools/flow") {}

  public isFlowUrl(url: string): boolean {
    return url.includes("labs.google/fx/tools/flow") || url.includes("flow.google");
  }

  public async getStatus(page: Page): Promise<FlowStatus> {
    try {
      const url = page.url();
      const onFlow = this.isFlowUrl(url);

      if (url.includes("accounts.google.com")) {
        return {
          url,
          onFlow: false,
          authenticated: false,
          ready: false,
          generating: false,
          creditLimitReached: false,
          lastCheckedAt: new Date().toISOString(),
          error: "Google Sign-In required for Google Flow."
        };
      }

      if (!onFlow) {
        return {
          url,
          onFlow: false,
          authenticated: false,
          ready: false,
          generating: false,
          creditLimitReached: false,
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

        const signInBtn = Array.from(document.querySelectorAll("a, button")).find((el) => {
          if (!isVisible(el)) return false;
          const txt = (el.textContent || "").trim().toLowerCase();
          return txt === "sign in" || txt.includes("sign in with google");
        });

        const hasPromptInput = Boolean(
          Array.from(
            document.querySelectorAll("textarea, [contenteditable='true'], [role='textbox']")
          ).find(isVisible)
        );
        const hasNewProjectBtn = Array.from(document.querySelectorAll("button, a")).some((el) => {
          if (!isVisible(el)) return false;
          return /new project|create with flow/i.test((el.textContent || el.getAttribute("aria-label") || "").trim());
        });

        const visibleSpinners = Array.from(
          document.querySelectorAll("[role='progressbar'], [aria-busy='true']")
        ).filter(isVisible).length;

        const alerts = Array.from(
          document.querySelectorAll("[role='alert'], .error, [data-sonner-toast]")
        )
          .filter(isVisible)
          .map((el) => (el.textContent || "").replace(/\s+/g, " ").trim())
          .filter(Boolean);

        const bodyText = document.body?.innerText || "";
        const generating =
          visibleSpinners > 0 ||
          /\b(generating|creating video|rendering|queued)\b/i.test(
            Array.from(document.querySelectorAll("[role='status'], .status, .progress"))
              .filter(isVisible)
              .map((el) => el.textContent || "")
              .join(" ")
          );

        return {
          hasSignIn: Boolean(signInBtn),
          authenticated: !signInBtn && (hasPromptInput || hasNewProjectBtn),
          ready: !signInBtn && (hasPromptInput || hasNewProjectBtn) && !generating,
          generating,
          alerts,
          bodySample: bodyText.slice(0, 2000)
        };
      });

      const creditWarning =
        info.alerts.find((a) => CREDIT_LIMIT_PATTERNS.some((p) => p.test(a))) ||
        CREDIT_LIMIT_PATTERNS.find((p) => p.test(info.bodySample))?.toString();

      return {
        url,
        onFlow: true,
        authenticated: info.authenticated,
        ready: info.ready && !creditWarning,
        generating: info.generating,
        creditLimitReached: Boolean(creditWarning),
        creditWarning: info.alerts.find((a) => CREDIT_LIMIT_PATTERNS.some((p) => p.test(a))),
        lastCheckedAt: new Date().toISOString()
      };
    } catch (err) {
      return {
        url: page.url(),
        onFlow: false,
        authenticated: false,
        ready: false,
        generating: false,
        creditLimitReached: false,
        lastCheckedAt: new Date().toISOString(),
        error: err instanceof Error ? err.message : String(err)
      };
    }
  }

  public async ensureOpen(page: Page, flowUrl = this.defaultUrl): Promise<void> {
    if (!this.isFlowUrl(page.url())) {
      await page.goto(flowUrl, { waitUntil: "domcontentloaded", timeout: 45_000 });
      await page.waitForTimeout(1500);
    }
  }

  public async openOrCreateProject(page: Page, forceNew = false): Promise<void> {
    const hasPromptBox = await page
      .locator("textarea, [contenteditable='true'], [role='textbox']")
      .first()
      .isVisible({ timeout: 1500 })
      .catch(() => false);

    if (hasPromptBox && !forceNew) return;

    const newBtnCandidates = [
      () => page.getByRole("button", { name: /new project/i }),
      () => page.getByRole("link", { name: /new project/i }),
      () => page.getByRole("button", { name: /create with flow/i }),
      () => page.getByRole("link", { name: /create with flow/i })
    ];

    for (const getLoc of newBtnCandidates) {
      const loc = getLoc().first();
      if (await loc.isVisible({ timeout: 2000 }).catch(() => false)) {
        await loc.click();
        await page.waitForTimeout(2000);
        return;
      }
    }
  }

  public async selectMode(page: Page, type: "image" | "video"): Promise<boolean> {
    const patterns =
      type === "image"
        ? [/text to image/i, /create image/i, /\bimages?\b/i]
        : [/text to video/i, /frames to video/i, /create video/i, /\bvideos?\b/i];

    for (const pattern of patterns) {
      const candidate = page
        .getByRole("tab", { name: pattern })
        .or(page.getByRole("button", { name: pattern }))
        .first();
      if (await candidate.isVisible({ timeout: 1500 }).catch(() => false)) {
        await candidate.click().catch(() => {});
        await page.waitForTimeout(400);
        return true;
      }
    }
    return false;
  }

  public async uploadReferenceFiles(page: Page, filePaths: string[]): Promise<void> {
    if (!filePaths.length) return;

    const directInput = page.locator("input[type='file']").first();
    if ((await directInput.count()) > 0) {
      await directInput.setInputFiles(filePaths);
      await page.waitForTimeout(1500);
      return;
    }

    const addCandidates = [
      () => page.getByRole("button", { name: /upload|add frame|add ingredient|reference|attach/i }),
      () => page.locator("button[aria-label*='upload' i], button[aria-label*='add' i]")
    ];

    for (const getLoc of addCandidates) {
      const btn = getLoc().first();
      if (!(await btn.isVisible({ timeout: 1500 }).catch(() => false))) continue;
      const chooserPromise = page.waitForEvent("filechooser", { timeout: 4000 }).catch(() => null);
      await btn.click();
      const chooser = await chooserPromise;
      if (chooser) {
        await chooser.setFiles(filePaths);
        await page.waitForTimeout(1500);
        return;
      }
    }

    throw new AppError(
      ErrorCodes.UPLOAD_FAILED,
      "Could not find a file upload control on Google Flow for the reference image(s).",
      true
    );
  }

  public async configureAspectRatio(page: Page, aspectRatio?: string): Promise<void> {
    if (!aspectRatio) return;
    const settingsBtn = page.getByRole("button", { name: /settings|tune|aspect|options/i }).first();
    if (await settingsBtn.isVisible({ timeout: 1200 }).catch(() => false)) {
      await settingsBtn.click().catch(() => {});
      await page.waitForTimeout(300);
    }
    const ratioBtn = page.getByRole("button", { name: new RegExp(aspectRatio.replace(":", "\\s*:\\s*")) }).first();
    if (await ratioBtn.isVisible({ timeout: 1200 }).catch(() => false)) {
      await ratioBtn.click().catch(() => {});
      await page.waitForTimeout(200);
    }
  }

  public async generate(page: Page, req: FlowGenerateRequest): Promise<FlowGenerationResult> {
    if (!req.prompt?.trim()) {
      throw new AppError(ErrorCodes.INVALID_INPUT, "A non-empty prompt is required for Google Flow generation.");
    }

    await this.ensureOpen(page);
    const status = await this.getStatus(page);
    if (!status.authenticated) {
      throw new AppError(
        ErrorCodes.AUTH_REQUIRED,
        "Please sign in manually to Google Flow (labs.google/fx/tools/flow) inside the browser window.",
        true
      );
    }
    if (status.creditLimitReached) {
      throw new AppError(
        ErrorCodes.TOKEN_LIMIT_REACHED,
        status.creditWarning || "Google Flow credits/rate limit reached.",
        true
      );
    }

    await this.openOrCreateProject(page, req.newProject);
    await this.selectMode(page, req.type);
    await this.configureAspectRatio(page, req.aspectRatio);

    if (req.referenceFiles && req.referenceFiles.length > 0) {
      await this.uploadReferenceFiles(page, req.referenceFiles);
    }

    // Snapshot existing media URLs so we only return newly generated assets
    const beforeUrls = await this.collectMediaUrls(page, req.type);

    const promptBox = page
      .locator("textarea, [contenteditable='true'], [role='textbox']")
      .first();
    if (!(await promptBox.isVisible({ timeout: 5000 }).catch(() => false))) {
      throw new AppError(
        ErrorCodes.ELEMENT_NOT_FOUND,
        "Could not locate Google Flow prompt input box.",
        true
      );
    }

    await promptBox.click();
    await page.keyboard.press("Control+A");
    await page.keyboard.insertText(req.prompt.trim());

    const submitCandidates = [
      () => page.getByRole("button", { name: /generate|create|send|submit/i }),
      () => page.locator("button[aria-label*='generate' i], button[aria-label*='create' i]")
    ];

    let submitted = false;
    for (const getBtn of submitCandidates) {
      const btn = getBtn().first();
      if ((await btn.isVisible({ timeout: 2000 }).catch(() => false)) && (await btn.isEnabled().catch(() => false))) {
        await btn.click();
        submitted = true;
        break;
      }
    }
    if (!submitted) {
      await page.keyboard.press("Enter");
    }

    const timeoutMs = req.timeoutMs ?? 300_000;
    const start = Date.now();
    let stableTicks = 0;
    let newUrls: string[] = [];

    while (Date.now() - start < timeoutMs) {
      const liveStatus = await this.getStatus(page);
      if (liveStatus.creditLimitReached) {
        throw new AppError(
          ErrorCodes.TOKEN_LIMIT_REACHED,
          liveStatus.creditWarning || "Google Flow credits/rate limit reached during generation.",
          true
        );
      }

      const currentUrls = await this.collectMediaUrls(page, req.type);
      newUrls = currentUrls.filter((u) => !beforeUrls.includes(u));

      if (newUrls.length > 0 && !liveStatus.generating) {
        stableTicks++;
        if (stableTicks >= 2) break;
      } else {
        stableTicks = 0;
      }

      await page.waitForTimeout(2000);
    }

    if (newUrls.length === 0) {
      throw new AppError(
        ErrorCodes.GENERATION_TIMEOUT,
        `Timed out waiting for Google Flow ${req.type} output (${Math.round(timeoutMs / 1000)}s). Check the Flow tab for progress or dialogs.`,
        true
      );
    }

    const downloadedFiles: string[] = [];
    if (req.outputDir) {
      fs.mkdirSync(req.outputDir, { recursive: true });
      for (let i = 0; i < newUrls.length; i++) {
        const mediaUrl = newUrls[i];
        if (!mediaUrl.startsWith("http")) continue;
        try {
          const resp = await page.request.get(mediaUrl);
          if (resp.ok()) {
            const ext = req.type === "video" ? ".mp4" : ".png";
            const filePath = path.join(req.outputDir, `flow-${req.type}-${Date.now()}-${i + 1}${ext}`);
            fs.writeFileSync(filePath, await resp.body());
            downloadedFiles.push(filePath);
          }
        } catch {
          // Keep URL even if direct authenticated download isn't supported for signed blob URLs
        }
      }
    }

    return {
      type: req.type,
      prompt: req.prompt.trim(),
      mediaUrls: newUrls,
      downloadedFiles,
      sourceUrl: page.url(),
      generatedAt: new Date().toISOString()
    };
  }

  private async collectMediaUrls(page: Page, type: "image" | "video"): Promise<string[]> {
    return page.evaluate((targetType) => {
      const selector = targetType === "video" ? "video, video source" : "img";
      const out = new Set<string>();
      for (const el of Array.from(document.querySelectorAll(selector))) {
        const rect = el.getBoundingClientRect();
        if (targetType === "image" && (rect.width < 120 || rect.height < 120)) continue;
        const src = el.getAttribute("src") || el.getAttribute("currentSrc") || "";
        if (src && (src.startsWith("http") || src.startsWith("blob:"))) {
          out.add(src);
        }
      }
      return Array.from(out);
    }, type);
  }
}
