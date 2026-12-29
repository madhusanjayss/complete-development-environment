import type { Page } from "playwright-core";

export class NavigationEngine {
  public async navigate(page: Page, url: string, timeoutMs = 30_000): Promise<{ url: string; title: string }> {
    await page.goto(url, { waitUntil: "domcontentloaded", timeout: timeoutMs });
    const title = await page.title().catch(() => "");
    return { url: page.url(), title };
  }

  public async reload(page: Page, timeoutMs = 30_000): Promise<{ url: string; title: string }> {
    await page.reload({ waitUntil: "domcontentloaded", timeout: timeoutMs });
    const title = await page.title().catch(() => "");
    return { url: page.url(), title };
  }

  public async goBack(page: Page): Promise<{ url: string; title: string }> {
    await page.goBack({ waitUntil: "domcontentloaded" }).catch(() => {});
    return { url: page.url(), title: await page.title().catch(() => "") };
  }

  public async goForward(page: Page): Promise<{ url: string; title: string }> {
    await page.goForward({ waitUntil: "domcontentloaded" }).catch(() => {});
    return { url: page.url(), title: await page.title().catch(() => "") };
  }

  public async waitForUrlChange(page: Page, previousUrl: string, timeoutMs = 15_000): Promise<string> {
    const start = Date.now();
    while (Date.now() - start < timeoutMs) {
      const current = page.url();
      if (current !== previousUrl) return current;
      await page.waitForTimeout(250);
    }
    return page.url();
  }
}
