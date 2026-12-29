import type { Page } from "playwright-core";
import { AppError, ErrorCodes } from "../shared/errors";
import type { NotebookLmNotebookSummary, NotebookLmStatus } from "../shared/types";

export class NotebookLmController {
  constructor(private readonly defaultUrl = "https://notebooklm.google.com/") {}

  public isNotebookLmUrl(url: string): boolean {
    return url.includes("notebooklm.google.com");
  }

  public async getStatus(page: Page): Promise<NotebookLmStatus> {
    try {
      const url = page.url();
      const onNotebookLm = this.isNotebookLmUrl(url);

      if (url.includes("accounts.google.com")) {
        return {
          url,
          onNotebookLm: false,
          authenticated: false,
          ready: false,
          inNotebook: false,
          generating: false,
          lastCheckedAt: new Date().toISOString(),
          error: "Google Sign-In required for NotebookLM."
        };
      }

      if (!onNotebookLm) {
        return {
          url,
          onNotebookLm: false,
          authenticated: false,
          ready: false,
          inNotebook: false,
          generating: false,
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
          return txt === "sign in" || txt === "try notebooklm";
        });

        const hasCreateBtn = Array.from(document.querySelectorAll("button, a")).some((el) => {
          if (!isVisible(el)) return false;
          return /create\s*new|new\s*notebook/i.test(
            (el.textContent || el.getAttribute("aria-label") || "").trim()
          );
        });

        const hasChatBox = Boolean(
          Array.from(
            document.querySelectorAll("textarea[placeholder*='typing' i], textarea[placeholder*='ask' i], textarea, [contenteditable='true']")
          ).find(isVisible)
        );

        const visibleSpinners = Array.from(
          document.querySelectorAll("[role='progressbar'], mat-progress-spinner, mat-progress-bar, [aria-busy='true']")
        ).filter(isVisible).length;

        const inNotebook = location.pathname.includes("/notebook/") || hasChatBox;

        return {
          authenticated: !signInBtn && (hasCreateBtn || inNotebook),
          inNotebook,
          generating: visibleSpinners > 0
        };
      });

      return {
        url,
        onNotebookLm: true,
        authenticated: info.authenticated,
        ready: info.authenticated && !info.generating,
        inNotebook: info.inNotebook,
        generating: info.generating,
        lastCheckedAt: new Date().toISOString()
      };
    } catch (err) {
      return {
        url: page.url(),
        onNotebookLm: false,
        authenticated: false,
        ready: false,
        inNotebook: false,
        generating: false,
        lastCheckedAt: new Date().toISOString(),
        error: err instanceof Error ? err.message : String(err)
      };
    }
  }

  public async ensureOpen(page: Page, notebookLmUrl = this.defaultUrl): Promise<void> {
    if (!this.isNotebookLmUrl(page.url())) {
      await page.goto(notebookLmUrl, { waitUntil: "domcontentloaded", timeout: 45_000 });
      await page.waitForTimeout(1500);
    }
  }

  public async listNotebooks(page: Page): Promise<NotebookLmNotebookSummary[]> {
    await this.ensureOpen(page);
    return page.evaluate(() => {
      const links = Array.from(document.querySelectorAll("a[href*='/notebook/']"));
      const seen = new Set<string>();
      const out: Array<{ id: string; title: string; url: string }> = [];
      for (const link of links) {
        const href = link.getAttribute("href") || "";
        const match = href.match(/\/notebook\/([a-zA-Z0-9_-]+)/);
        if (!match) continue;
        const id = match[1];
        if (seen.has(id)) continue;
        seen.add(id);
        out.push({
          id,
          title: (link.textContent || link.getAttribute("aria-label") || "Untitled Notebook")
            .replace(/\s+/g, " ")
            .trim()
            .slice(0, 120),
          url: new URL(href, location.origin).href
        });
      }
      return out.slice(0, 50);
    });
  }

  public async createNotebook(page: Page): Promise<{ url: string; created: boolean }> {
    await this.ensureOpen(page);
    const status = await this.getStatus(page);
    if (!status.authenticated) {
      throw new AppError(ErrorCodes.AUTH_REQUIRED, "Please sign in manually to Google NotebookLM.", true);
    }

    const candidates = [
      () => page.getByRole("button", { name: /create\s*new|new\s*notebook/i }),
      () => page.locator("button[aria-label*='Create' i], button[aria-label*='New notebook' i]")
    ];

    for (const getLoc of candidates) {
      const btn = getLoc().first();
      if (await btn.isVisible({ timeout: 2500 }).catch(() => false)) {
        await btn.click();
        await page.waitForTimeout(2000);
        return { url: page.url(), created: true };
      }
    }

    throw new AppError(
      ErrorCodes.ELEMENT_NOT_FOUND,
      "Could not find 'Create new' / 'New notebook' button on NotebookLM.",
      true
    );
  }

  public async uploadSources(page: Page, filePaths: string[]): Promise<{ uploaded: number; url: string }> {
    if (!filePaths.length) {
      throw new AppError(ErrorCodes.INVALID_INPUT, "At least one source file path is required.");
    }
    await this.ensureOpen(page);

    // If not already inside a notebook, open/create one first
    const status = await this.getStatus(page);
    if (!status.authenticated) {
      throw new AppError(ErrorCodes.AUTH_REQUIRED, "Please sign in manually to Google NotebookLM.", true);
    }
    if (!status.inNotebook) {
      await this.createNotebook(page);
    }

    // Open "Add source" modal if file input isn't already visible
    let fileInput = page.locator("input[type='file']").first();
    if ((await fileInput.count()) === 0) {
      const addSourceBtn = page
        .getByRole("button", { name: /add\s*sources?|upload\s*sources?|\+\s*add/i })
        .first();
      if (await addSourceBtn.isVisible({ timeout: 2500 }).catch(() => false)) {
        await addSourceBtn.click();
        await page.waitForTimeout(600);
      }
    }

    fileInput = page.locator("input[type='file']").first();
    if ((await fileInput.count()) > 0) {
      await fileInput.setInputFiles(filePaths);
      await page.waitForTimeout(2500);
      return { uploaded: filePaths.length, url: page.url() };
    }

    const uploadBtn = page.getByRole("button", { name: /upload\s*sources?|choose\s*file|upload/i }).first();
    if (await uploadBtn.isVisible({ timeout: 2500 }).catch(() => false)) {
      const chooserPromise = page.waitForEvent("filechooser", { timeout: 5000 }).catch(() => null);
      await uploadBtn.click();
      const chooser = await chooserPromise;
      if (chooser) {
        await chooser.setFiles(filePaths);
        await page.waitForTimeout(2500);
        return { uploaded: filePaths.length, url: page.url() };
      }
    }

    throw new AppError(
      ErrorCodes.UPLOAD_FAILED,
      "Could not find NotebookLM source upload control.",
      true
    );
  }

  public async addUrlSource(page: Page, sourceUrl: string): Promise<{ added: boolean; url: string }> {
    await this.ensureOpen(page);
    const status = await this.getStatus(page);
    if (!status.authenticated) {
      throw new AppError(ErrorCodes.AUTH_REQUIRED, "Please sign in manually to Google NotebookLM.", true);
    }
    if (!status.inNotebook) {
      await this.createNotebook(page);
    }

    const addSourceBtn = page.getByRole("button", { name: /add\s*sources?|\+\s*add/i }).first();
    if (await addSourceBtn.isVisible({ timeout: 2000 }).catch(() => false)) {
      await addSourceBtn.click();
      await page.waitForTimeout(500);
    }

    const typeLabel = /youtu\.?be/i.test(sourceUrl) ? /youtube/i : /website|link/i;
    const typeBtn = page.getByRole("button", { name: typeLabel }).or(page.getByText(typeLabel)).first();
    if (await typeBtn.isVisible({ timeout: 2000 }).catch(() => false)) {
      await typeBtn.click();
      await page.waitForTimeout(400);
    }

    const urlInput = page.locator("input[type='url'], input[placeholder*='url' i], input[placeholder*='link' i], textarea[placeholder*='url' i]").first();
    if (!(await urlInput.isVisible({ timeout: 2500 }).catch(() => false))) {
      throw new AppError(ErrorCodes.ELEMENT_NOT_FOUND, "Could not locate NotebookLM URL source input field.", true);
    }

    await urlInput.fill(sourceUrl);
    const insertBtn = page.getByRole("button", { name: /insert|add/i }).first();
    if (await insertBtn.isVisible({ timeout: 2000 }).catch(() => false)) {
      await insertBtn.click();
    } else {
      await page.keyboard.press("Enter");
    }
    await page.waitForTimeout(1500);
    return { added: true, url: page.url() };
  }

  public async ask(page: Page, question: string, timeoutMs = 180_000): Promise<{ response: string; sourceUrl: string }> {
    if (!question.trim()) {
      throw new AppError(ErrorCodes.INVALID_INPUT, "A non-empty question is required.");
    }
    await this.ensureOpen(page);
    const status = await this.getStatus(page);
    if (!status.authenticated) {
      throw new AppError(ErrorCodes.AUTH_REQUIRED, "Please sign in manually to Google NotebookLM.", true);
    }

    const composer = page
      .locator("textarea[placeholder*='typing' i], textarea[placeholder*='ask' i], textarea, [contenteditable='true']")
      .first();
    if (!(await composer.isVisible({ timeout: 5000 }).catch(() => false))) {
      throw new AppError(ErrorCodes.ELEMENT_NOT_FOUND, "NotebookLM chat box not found. Open a notebook first.", true);
    }

    const getLastResponse = () =>
      page.evaluate(() => {
        const nodes = document.querySelectorAll(
          ".to-user-message-card-content, .chat-message-pair .message-text, [data-message-author='model'], message-content"
        );
        const last = nodes.length > 0 ? nodes[nodes.length - 1] : null;
        return {
          count: nodes.length,
          text: (last?.textContent || "").trim()
        };
      });

    const initial = await getLastResponse();
    await composer.click();
    await composer.fill(question.trim()).catch(async () => {
      await page.keyboard.insertText(question.trim());
    });

    const sendBtn = page.getByRole("button", { name: /send|submit/i }).first();
    if ((await sendBtn.isVisible({ timeout: 1500 }).catch(() => false)) && (await sendBtn.isEnabled().catch(() => false))) {
      await sendBtn.click();
    } else {
      await page.keyboard.press("Enter");
    }

    const start = Date.now();
    let stableTicks = 0;
    let lastLen = initial.text.length;

    while (Date.now() - start < timeoutMs) {
      const snap = await getLastResponse();
      const liveStatus = await this.getStatus(page);
      const hasNew = snap.count > initial.count || (snap.text.length > 0 && snap.text !== initial.text);
      const growing = snap.text.length > lastLen;
      lastLen = snap.text.length;

      if (liveStatus.generating || growing) {
        stableTicks = 0;
      } else if (hasNew) {
        stableTicks++;
        if (stableTicks >= 3) {
          return { response: snap.text, sourceUrl: page.url() };
        }
      }

      await page.waitForTimeout(1000);
    }

    throw new AppError(
      ErrorCodes.GENERATION_TIMEOUT,
      `Timed out waiting for NotebookLM answer (${Math.round(timeoutMs / 1000)}s).`,
      true
    );
  }

  public async generateAudioOverview(page: Page): Promise<{ triggered: boolean; url: string }> {
    await this.ensureOpen(page);
    const btn = page
      .getByRole("button", { name: /audio overview|generate/i })
      .first();
    if (await btn.isVisible({ timeout: 4000 }).catch(() => false)) {
      await btn.click();
      await page.waitForTimeout(1000);
      return { triggered: true, url: page.url() };
    }
    throw new AppError(
      ErrorCodes.ELEMENT_NOT_FOUND,
      "Could not find the Audio Overview / Generate button in the current NotebookLM notebook.",
      true
    );
  }
}
