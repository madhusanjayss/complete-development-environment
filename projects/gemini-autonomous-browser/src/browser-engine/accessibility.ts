import type { Page } from "playwright-core";

export interface AccessibilityNode {
  role: string;
  name: string;
  disabled?: boolean;
  children?: AccessibilityNode[];
}

export class AccessibilityInspector {
  public async getCompactTree(page: Page): Promise<string | null> {
    try {
      return await page.locator("body").ariaSnapshot();
    } catch {
      return null;
    }
  }
}
