import * as path from "node:path";
import type { Page } from "playwright-core";
import { AppError, ErrorCodes } from "../shared/errors";

export interface UploadStatusResult {
  uploaded: boolean;
  processing: boolean;
  fileName: string;
  details: string;
}

export class GeminiUploadManager {
  public async uploadFile(page: Page, filePath: string): Promise<UploadStatusResult> {
    const fileName = path.basename(filePath);

    // Strategy 1: Direct input[type='file'] if present in DOM
    const directFileInput = page.locator("input[type='file']").first();
    if ((await directFileInput.count()) > 0) {
      await directFileInput.setInputFiles(filePath);
      return {
        uploaded: true,
        processing: true,
        fileName,
        details: "Attached via discovered file input element."
      };
    }

    // Strategy 2: Open Gemini's upload/plus menu and intercept filechooser
    const uploadButtonCandidates = [
      () => page.getByRole("button", { name: /upload|attach|add files/i }),
      () => page.locator("button[aria-label*='Upload' i], button[aria-label*='Add' i], button[aria-label*='Attach' i]"),
      () => page.getByRole("button", { name: /\+/ })
    ];

    for (const getBtn of uploadButtonCandidates) {
      try {
        const btn = getBtn().first();
        if (!(await btn.isVisible({ timeout: 2000 }))) continue;

        const fileChooserPromise = page.waitForEvent("filechooser", { timeout: 4000 }).catch(() => null);
        await btn.click();
        let chooser = await fileChooserPromise;

        if (!chooser) {
          // Some Gemini UIs open a menu first ("Upload files")
          const menuOption = page.getByRole("menuitem", { name: /upload|file/i }).first();
          if (await menuOption.isVisible({ timeout: 2000 }).catch(() => false)) {
            const nestedChooserPromise = page.waitForEvent("filechooser", { timeout: 5000 }).catch(() => null);
            await menuOption.click();
            chooser = await nestedChooserPromise;
          }
        }

        if (chooser) {
          await chooser.setFiles(filePath);
          return {
            uploaded: true,
            processing: true,
            fileName,
            details: "Attached via intercepted file chooser."
          };
        }

        // Re-check if clicking opened a file input in DOM
        const lateInput = page.locator("input[type='file']").first();
        if ((await lateInput.count()) > 0) {
          await lateInput.setInputFiles(filePath);
          return {
            uploaded: true,
            processing: true,
            fileName,
            details: "Attached via menu-revealed file input."
          };
        }
      } catch {
        // Try next candidate
      }
    }

    throw new AppError(
      ErrorCodes.UPLOAD_FAILED,
      `Could not locate Gemini file upload control for '${fileName}'. Make sure you are signed in and the composer is visible.`,
      true
    );
  }

  public async waitForUploadAndProcessing(
    page: Page,
    fileName: string,
    timeoutMs = 300_000
  ): Promise<UploadStatusResult> {
    const start = Date.now();
    let seenAttachment = false;
    let stableReadyTicks = 0;

    while (Date.now() - start < timeoutMs) {
      const state = await page.evaluate((targetName: string) => {
        const isVisible = (el: Element): boolean => {
          const rect = el.getBoundingClientRect();
          if (rect.width <= 0 || rect.height <= 0) return false;
          const style = window.getComputedStyle(el);
          return style.display !== "none" && style.visibility !== "hidden" && Number(style.opacity || "1") > 0;
        };

        const previewSelectors = [
          "uploader-file-preview",
          "gem-media-attachment",
          ".attachment-preview-wrapper",
          ".file-preview-chip",
          ".file-preview-container"
        ].join(", ");

        const previewNodes = Array.from(document.querySelectorAll(previewSelectors)).filter(isVisible);
        const removeButtons = Array.from(document.querySelectorAll("button[aria-label*='Remove attachment' i], button[aria-label*='Remove file' i]")).filter(isVisible);

        const bodyText = previewNodes.map((n) => n.textContent || "").join(" ");
        const hasFileName =
          bodyText.toLowerCase().includes(targetName.toLowerCase()) ||
          (document.body?.innerText || "").toLowerCase().includes(targetName.toLowerCase());

        // Only count VISIBLE spinners/progress bars INSIDE the attachment preview area or composer
        // (never hidden 0x0 sidebar spinners like "Loading Gems and Recent conversations").
        const composerRoot = document.querySelector(".text-input-field, .input-area-container, form") || document.body;
        const visibleComposerSpinners = Array.from(
          composerRoot.querySelectorAll("[role='progressbar'], mat-progress-spinner, mat-progress-bar, [aria-busy='true']")
        ).filter((el) => {
          if (!isVisible(el)) return false;
          const label = (el.getAttribute("aria-label") || "").toLowerCase();
          const testId = (el.getAttribute("data-test-id") || "").toLowerCase();
          if (testId === "loading-content-spinner" || label.includes("loading gems") || label.includes("recent conversations")) {
            return false;
          }
          return true;
        }).length;

        const hasProcessingText = previewNodes.some((el) =>
          /\b(uploading|processing|analyzing video|preparing|loading)\b/i.test((el.textContent || "").trim())
        );

        const sendBtn = Array.from(document.querySelectorAll("button")).find((btn) => {
          if (!isVisible(btn)) return false;
          const label = (btn.getAttribute("aria-label") || "").toLowerCase();
          return label.includes("send message") || label === "send" || label.includes("submit");
        });
        const sendReady = Boolean(sendBtn) && !(sendBtn as HTMLButtonElement).disabled && sendBtn?.getAttribute("aria-disabled") !== "true";

        return {
          hasAttachmentPreview: previewNodes.length > 0 || removeButtons.length > 0,
          hasFileName,
          visibleComposerSpinners,
          hasProcessingText,
          sendReady,
          previewText: bodyText.replace(/\s+/g, " ").trim().slice(0, 80)
        };
      }, fileName);

      if (state.hasAttachmentPreview || state.hasFileName) {
        seenAttachment = true;
      }

      const busy = state.visibleComposerSpinners > 0 || state.hasProcessingText;
      if (!busy && seenAttachment) {
        stableReadyTicks++;
        if (stableReadyTicks >= 2 || (state.sendReady && stableReadyTicks >= 1)) {
          return {
            uploaded: true,
            processing: false,
            fileName,
            details: state.hasFileName
              ? `Attachment '${fileName}' verified and ready.`
              : `Attachment preview verified and ready (${state.previewText || "media thumbnail"}).`
          };
        }
      } else {
        stableReadyTicks = 0;
      }

      await page.waitForTimeout(800);
    }

    throw new AppError(
      ErrorCodes.PROCESSING_TIMEOUT,
      `Timed out waiting for '${fileName}' upload/processing after ${Math.round(timeoutMs / 1000)}s.`,
      true
    );
  }
}
