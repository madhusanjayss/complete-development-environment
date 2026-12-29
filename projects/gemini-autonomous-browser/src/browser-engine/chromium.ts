import { chromium, type Browser, type BrowserContext, type Page } from "playwright-core";
import { AppError, ErrorCodes } from "../shared/errors";

export interface TabInfo {
  index: number;
  url: string;
  title: string;
  active: boolean;
}

export class ChromiumEngine {
  private browser: Browser | null = null;
  private context: BrowserContext | null = null;
  private activePageIndex = 0;
  private connected = false;
  private consoleLogs: Array<{ type: string; text: string; timestamp: string }> = [];

  public async connectOverCDP(port: number, retries = 10, delayMs = 500): Promise<void> {
    const endpoint = `http://127.0.0.1:${port}`;
    let lastError: unknown;
    for (let i = 0; i < retries; i++) {
      try {
        this.browser = await chromium.connectOverCDP(endpoint);
        const contexts = this.browser.contexts();
        this.context = contexts[0] ?? (await this.browser.newContext());
        this.connected = true;
        this.attachPageListeners();
        return;
      } catch (err) {
        lastError = err;
        await new Promise((r) => setTimeout(r, delayMs));
      }
    }
    throw new AppError(
      ErrorCodes.CDP_CONNECTION_FAILED,
      `Failed to connect Playwright to Chromium CDP at ${endpoint}`,
      true,
      String(lastError)
    );
  }

  public isConnected(): boolean {
    return this.connected && this.browser !== null;
  }

  public getContext(): BrowserContext {
    if (!this.context) {
      throw new AppError(ErrorCodes.BROWSER_NOT_READY, "Browser context is not initialized.", true);
    }
    return this.context;
  }

  public async newIsolatedPage(url?: string): Promise<Page> {
    const ctx = this.getContext();
    const page = await ctx.newPage();
    this.attachListenersToPage(page);
    if (url) {
      await page.goto(url, { waitUntil: "domcontentloaded", timeout: 45_000 });
    }
    return page;
  }

  public getPages(): Page[] {
    if (!this.context) return [];
    return this.context.pages().filter((p) => !p.isClosed());
  }

  public getActivePage(): Page {
    const pages = this.getPages();
    if (pages.length === 0) {
      throw new AppError(ErrorCodes.BROWSER_NOT_READY, "No open browser pages available.", true);
    }
    if (this.activePageIndex >= pages.length) {
      this.activePageIndex = pages.length - 1;
    }
    return pages[this.activePageIndex];
  }

  public getActivePageOrNull(): Page | null {
    const pages = this.getPages();
    if (pages.length === 0) return null;
    if (this.activePageIndex >= pages.length) {
      this.activePageIndex = pages.length - 1;
    }
    return pages[this.activePageIndex];
  }

  public async selectGeminiPage(): Promise<Page | null> {
    const pages = this.getPages();
    const geminiIdx = pages.findIndex((p) => p.url().includes("gemini.google.com"));
    if (geminiIdx >= 0) {
      this.activePageIndex = geminiIdx;
      return pages[geminiIdx];
    }
    return pages[0] ?? null;
  }

  public async listTabs(): Promise<TabInfo[]> {
    const pages = this.getPages();
    const result: TabInfo[] = [];
    for (let i = 0; i < pages.length; i++) {
      const p = pages[i];
      let title = "";
      try {
        title = await p.title();
      } catch {
        title = "";
      }
      result.push({
        index: i,
        url: p.url(),
        title,
        active: i === this.activePageIndex
      });
    }
    return result;
  }

  public async openTab(url = "https://gemini.google.com/"): Promise<TabInfo> {
    if (!this.context) {
      throw new AppError(ErrorCodes.BROWSER_NOT_READY, "Browser context is not initialized.", true);
    }
    const page = await this.context.newPage();
    this.attachListenersToPage(page);
    if (url) {
      await page.goto(url, { waitUntil: "domcontentloaded" });
    }
    const pages = this.getPages();
    this.activePageIndex = pages.length - 1;
    return {
      index: this.activePageIndex,
      url: page.url(),
      title: await page.title().catch(() => ""),
      active: true
    };
  }

  public async switchTab(index: number): Promise<TabInfo> {
    const pages = this.getPages();
    if (index < 0 || index >= pages.length) {
      throw new AppError(ErrorCodes.INVALID_INPUT, `Tab index ${index} out of range (0..${pages.length - 1}).`);
    }
    this.activePageIndex = index;
    const page = pages[index];
    await page.bringToFront().catch(() => {});
    return {
      index,
      url: page.url(),
      title: await page.title().catch(() => ""),
      active: true
    };
  }

  public async closeTab(index: number): Promise<void> {
    const pages = this.getPages();
    if (index < 0 || index >= pages.length) {
      throw new AppError(ErrorCodes.INVALID_INPUT, `Tab index ${index} out of range.`);
    }
    await pages[index].close();
    const remaining = this.getPages();
    if (this.activePageIndex >= remaining.length) {
      this.activePageIndex = Math.max(0, remaining.length - 1);
    }
  }

  public async takeScreenshot(fullPage = false): Promise<Buffer> {
    const page = this.getActivePage();
    return page.screenshot({ fullPage, type: "png" });
  }

  public getConsoleLogs(limit = 50): Array<{ type: string; text: string; timestamp: string }> {
    return this.consoleLogs.slice(-limit);
  }

  private attachPageListeners(): void {
    for (const page of this.getPages()) {
      this.attachListenersToPage(page);
    }
    this.context?.on("page", (page) => {
      this.attachListenersToPage(page);
    });
  }

  private attachListenersToPage(page: Page): void {
    page.on("console", (msg) => {
      this.consoleLogs.push({
        type: msg.type(),
        text: msg.text().slice(0, 500),
        timestamp: new Date().toISOString()
      });
      if (this.consoleLogs.length > 200) {
        this.consoleLogs.shift();
      }
    });
  }

  public async disconnect(): Promise<void> {
    this.connected = false;
    try {
      await this.browser?.close();
    } catch {
      // Ignore disconnect errors on shutdown
    }
    this.browser = null;
    this.context = null;
  }
}
