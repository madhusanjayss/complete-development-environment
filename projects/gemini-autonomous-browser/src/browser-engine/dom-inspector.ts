import type { Page } from "playwright-core";

export interface InteractiveElementSummary {
  tag: string;
  role?: string;
  label: string;
  type?: string;
  disabled: boolean;
}

export interface CompactDomSnapshot {
  url: string;
  title: string;
  visibleTextSample: string;
  buttons: InteractiveElementSummary[];
  inputs: InteractiveElementSummary[];
  fileInputs: number;
  dialogs: string[];
  loadingIndicators: number;
  errorMessages: string[];
}

export class DomInspector {
  public async inspect(page: Page): Promise<CompactDomSnapshot> {
    const url = page.url();
    const title = await page.title().catch(() => "");

    const data = await page.evaluate(() => {
      const text = (el: Element): string =>
        (
          el.getAttribute("aria-label") ||
          el.getAttribute("title") ||
          el.getAttribute("placeholder") ||
          el.textContent ||
          ""
        )
          .replace(/\s+/g, " ")
          .trim()
          .slice(0, 120);

      const isVisible = (el: Element): boolean => {
        const htmlEl = el as HTMLElement;
        const style = window.getComputedStyle(htmlEl);
        return style.display !== "none" && style.visibility !== "hidden" && htmlEl.offsetParent !== null;
      };

      const buttons = Array.from(document.querySelectorAll("button, [role='button']"))
        .filter(isVisible)
        .slice(0, 40)
        .map((el) => ({
          tag: el.tagName.toLowerCase(),
          role: el.getAttribute("role") || undefined,
          label: text(el),
          disabled: (el as HTMLButtonElement).disabled || el.getAttribute("aria-disabled") === "true"
        }))
        .filter((b) => b.label.length > 0);

      const inputs = Array.from(
        document.querySelectorAll("textarea, input[type='text'], input[type='search'], [contenteditable='true'], [role='textbox']")
      )
        .filter(isVisible)
        .slice(0, 20)
        .map((el) => ({
          tag: el.tagName.toLowerCase(),
          role: el.getAttribute("role") || undefined,
          label: text(el),
          type: el.getAttribute("type") || undefined,
          disabled: (el as HTMLInputElement).disabled || el.getAttribute("aria-disabled") === "true"
        }));

      const fileInputs = document.querySelectorAll("input[type='file']").length;

      const dialogs = Array.from(document.querySelectorAll("[role='dialog'], dialog[open]"))
        .filter(isVisible)
        .slice(0, 5)
        .map((d) => text(d));

      const loadingIndicators = Array.from(
        document.querySelectorAll("[role='progressbar'], .loading, [aria-busy='true'], mat-progress-spinner, mat-progress-bar")
      ).filter((el) => {
        const rect = el.getBoundingClientRect();
        if (rect.width <= 0 || rect.height <= 0) return false;
        const style = window.getComputedStyle(el);
        if (style.display === "none" || style.visibility === "hidden" || Number(style.opacity || "1") === 0) {
          return false;
        }
        const testId = (el.getAttribute("data-test-id") || "").toLowerCase();
        const label = (el.getAttribute("aria-label") || "").toLowerCase();
        return testId !== "loading-content-spinner" && !label.includes("loading gems");
      }).length;

      const errorMessages = Array.from(document.querySelectorAll("[role='alert'], .error-message, .error"))
        .filter(isVisible)
        .slice(0, 5)
        .map((e) => text(e))
        .filter((s) => s.length > 0);

      const visibleTextSample = (document.body?.innerText || "").replace(/\s+/g, " ").trim().slice(0, 1500);

      return { buttons, inputs, fileInputs, dialogs, loadingIndicators, errorMessages, visibleTextSample };
    });

    return {
      url,
      title,
      ...data
    };
  }
}
