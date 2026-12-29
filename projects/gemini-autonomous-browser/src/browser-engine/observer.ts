import type { Page } from "playwright-core";

export interface DomChangeSummary {
  changed: boolean;
  mutationCount: number;
  timestamp: number;
}

/**
 * Installs a lightweight MutationObserver in the page so the controller can
 * detect UI updates incrementally instead of repeatedly dumping the entire DOM.
 */
export class IncrementalObserver {
  public async install(page: Page): Promise<void> {
    await page.evaluate(() => {
      const win = window as unknown as {
        __geminiObserverInstalled?: boolean;
        __geminiMutationCount?: number;
        __geminiLastMutationAt?: number;
      };
      if (win.__geminiObserverInstalled) return;
      win.__geminiObserverInstalled = true;
      win.__geminiMutationCount = 0;
      win.__geminiLastMutationAt = Date.now();

      const observer = new MutationObserver((mutations) => {
        win.__geminiMutationCount = (win.__geminiMutationCount || 0) + mutations.length;
        win.__geminiLastMutationAt = Date.now();
      });

      observer.observe(document.body || document.documentElement, {
        childList: true,
        subtree: true,
        characterData: true
      });
    });
  }

  public async getStats(page: Page): Promise<DomChangeSummary> {
    return page.evaluate(() => {
      const win = window as unknown as {
        __geminiMutationCount?: number;
        __geminiLastMutationAt?: number;
      };
      const count = win.__geminiMutationCount || 0;
      const ts = win.__geminiLastMutationAt || 0;
      return {
        changed: count > 0,
        mutationCount: count,
        timestamp: ts
      };
    });
  }
}
