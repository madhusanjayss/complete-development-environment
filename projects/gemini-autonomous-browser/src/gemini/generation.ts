import type { Page } from "playwright-core";
import { AppError, ErrorCodes } from "../shared/errors";

export interface GenerationStatus {
  generating: boolean;
  hasStopButton: boolean;
  progressCount: number;
}

export class GeminiGenerationMonitor {
  public async getStatus(page: Page): Promise<GenerationStatus> {
    return page.evaluate(() => {
      const isVisible = (el: Element): boolean => {
        const rect = el.getBoundingClientRect();
        if (rect.width <= 0 || rect.height <= 0) return false;
        const style = window.getComputedStyle(el);
        return style.display !== "none" && style.visibility !== "hidden" && Number(style.opacity || "1") > 0;
      };

      const stopBtn = Array.from(document.querySelectorAll("button")).find((btn) => {
        if (!isVisible(btn)) return false;
        const label = (btn.getAttribute("aria-label") || btn.textContent || "").trim().toLowerCase();
        return label.includes("stop response") || label.includes("stop generating") || label === "stop";
      });

      const progressCount = Array.from(
        document.querySelectorAll("mat-progress-bar, mat-progress-spinner, [role='progressbar'], [aria-busy='true']")
      ).filter((el) => {
        if (!isVisible(el)) return false;
        const label = (el.getAttribute("aria-label") || "").toLowerCase();
        const testId = (el.getAttribute("data-test-id") || "").toLowerCase();
        if (testId === "loading-content-spinner" || label.includes("loading gems") || label.includes("recent conversations")) {
          return false;
        }
        // Only count spinners inside active response/chat generation containers
        return Boolean(el.closest("model-response, response-container, pending-request, .response-container, main"));
      }).length;

      return {
        generating: Boolean(stopBtn) || progressCount > 0,
        hasStopButton: Boolean(stopBtn),
        progressCount
      };
    });
  }

  public async waitForCompletion(page: Page, timeoutMs = 600_000): Promise<void> {
    const start = Date.now();
    let sawGenerating = false;
    let stableIdleTicks = 0;

    // Track response text snapshot so we also wait cleanly if generation starts rapidly or finishes before first poll
    const getSnapshot = () =>
      page.evaluate(() => {
        const nodes = document.querySelectorAll(
          "model-response message-content, model-response, [data-message-author-role='model'], message-content"
        );
        const last = nodes.length > 0 ? nodes[nodes.length - 1] : null;
        return {
          count: nodes.length,
          textLen: (last?.textContent || "").trim().length
        };
      });

    const initial = await getSnapshot().catch(() => ({ count: 0, textLen: 0 }));
    let lastTextLen = initial.textLen;
    let lastCount = initial.count;

    while (Date.now() - start < timeoutMs) {
      const status = await this.getStatus(page);
      const snap = await getSnapshot().catch(() => ({ count: lastCount, textLen: lastTextLen }));
      const hasNewResponse = snap.count > initial.count || (snap.count > 0 && snap.textLen > initial.textLen);
      const textGrowing = snap.textLen > lastTextLen;
      lastTextLen = snap.textLen;
      lastCount = snap.count;

      const dialogInfo = await page.evaluate(() => {
        const dlg = document.querySelector(".consent-dialog-container, [role='dialog']");
        if (!dlg) return null;
        const rect = dlg.getBoundingClientRect();
        if (rect.width <= 0 || rect.height <= 0) return null;
        const style = window.getComputedStyle(dlg);
        if (style.display === "none" || style.visibility === "hidden") return null;
        return (dlg.textContent || "").replace(/\s+/g, " ").trim().slice(0, 220);
      }).catch(() => null);

      if (dialogInfo && !status.generating && !hasNewResponse) {
        throw new AppError(
          ErrorCodes.FORBIDDEN_ACTION,
          `Gemini is displaying a dialog that requires your manual confirmation before proceeding: "${dialogInfo}"`,
          true
        );
      }

      if (status.generating || textGrowing) {
        sawGenerating = true;
        stableIdleTicks = 0;
      } else if (hasNewResponse || (sawGenerating && snap.textLen > 0)) {
        stableIdleTicks++;
        if (stableIdleTicks >= 3) {
          return;
        }
      } else if (Date.now() - start > 15_000 && !status.generating && snap.count === 0) {
        // Nothing appeared after 15s and nothing is generating — let caller inspect/report EMPTY_RESPONSE
        return;
      }

      await page.waitForTimeout(1000);
    }

    throw new AppError(
      ErrorCodes.GENERATION_TIMEOUT,
      `Gemini response generation exceeded timeout (${Math.round(timeoutMs / 1000)}s).`,
      true
    );
  }

  public async stop(page: Page): Promise<boolean> {
    const stopBtn = page.getByRole("button", { name: /stop/i }).first();
    if (await stopBtn.isVisible({ timeout: 2000 }).catch(() => false)) {
      await stopBtn.click();
      return true;
    }
    return false;
  }
}
