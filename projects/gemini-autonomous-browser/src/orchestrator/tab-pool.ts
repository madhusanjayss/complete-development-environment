import type { Page } from "playwright-core";
import type { ChromiumEngine } from "../browser-engine/chromium";

/**
 * Bounded parallel browser tab pool (default: 4 tabs).
 * Runs up to `maxParallelTabs` video analyses simultaneously while queueing extras safely.
 */
export class TabPool {
  private activeCount = 0;
  private readonly waiters: Array<() => void> = [];

  constructor(
    private readonly engine: ChromiumEngine,
    private readonly maxParallelTabs = 4
  ) {}

  public getStatus(): { maxParallelTabs: number; activeTabs: number; queued: number } {
    return {
      maxParallelTabs: this.maxParallelTabs,
      activeTabs: this.activeCount,
      queued: this.waiters.length
    };
  }

  private async acquireSlot(): Promise<void> {
    if (this.activeCount < this.maxParallelTabs) {
      this.activeCount++;
      return;
    }
    await new Promise<void>((resolve) => this.waiters.push(resolve));
    this.activeCount++;
  }

  private releaseSlot(): void {
    this.activeCount = Math.max(0, this.activeCount - 1);
    const next = this.waiters.shift();
    if (next) next();
  }

  public async withTab<T>(initialUrl: string | undefined, fn: (page: Page) => Promise<T>): Promise<T> {
    await this.acquireSlot();
    let page: Page | null = null;
    try {
      page = await this.engine.newIsolatedPage(initialUrl);
      return await fn(page);
    } finally {
      if (page && !page.isClosed()) {
        await page.close().catch(() => {});
      }
      this.releaseSlot();
    }
  }

  public async runBatch<TItem, TResult>(
    items: TItem[],
    initialUrl: string | undefined,
    worker: (item: TItem, page: Page, index: number) => Promise<TResult>
  ): Promise<Array<{ index: number; ok: boolean; value?: TResult; error?: string }>> {
    const promises = items.map((item, index) =>
      this.withTab(initialUrl, (page) => worker(item, page, index))
        .then((value) => ({ index, ok: true as const, value }))
        .catch((err) => ({
          index,
          ok: false as const,
          error: err instanceof Error ? err.message : String(err)
        }))
    );
    return Promise.all(promises);
  }
}
