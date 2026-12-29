import type { Page } from "playwright-core";
import { AppError, ErrorCodes } from "../shared/errors";

export interface BrowserActionRequest {
  action: "click" | "type" | "fill" | "scroll" | "select" | "press" | "wait";
  role?: string;
  name?: string;
  label?: string;
  placeholder?: string;
  selector?: string;
  text?: string;
  key?: string;
  x?: number;
  y?: number;
  timeoutMs?: number;
}

export class InteractionEngine {
  public async perform(page: Page, req: BrowserActionRequest): Promise<{ ok: true; action: string }> {
    const timeout = req.timeoutMs ?? 15_000;

    if (req.action === "scroll") {
      await page.mouse.wheel(req.x ?? 0, req.y ?? 500);
      return { ok: true, action: req.action };
    }

    if (req.action === "press") {
      await page.keyboard.press(req.key || "Enter");
      return { ok: true, action: req.action };
    }

    if (req.action === "wait") {
      await page.waitForTimeout(Math.min(timeout, 30_000));
      return { ok: true, action: req.action };
    }

    const locator = this.resolveLocator(page, req);
    if (!locator) {
      if (req.action === "click" && typeof req.x === "number" && typeof req.y === "number") {
        await page.mouse.click(req.x, req.y);
        return { ok: true, action: "click_coordinates" };
      }
      throw new AppError(
        ErrorCodes.ELEMENT_NOT_FOUND,
        `Could not resolve element for action '${req.action}'.`,
        true,
        req
      );
    }

    switch (req.action) {
      case "click":
        await locator.first().click({ timeout });
        break;
      case "fill":
        await locator.first().fill(req.text ?? "", { timeout });
        break;
      case "type":
        await locator.first().click({ timeout });
        await page.keyboard.type(req.text ?? "");
        break;
      case "select":
        await locator.first().selectOption(req.text ?? "", { timeout });
        break;
    }

    return { ok: true, action: req.action };
  }

  private resolveLocator(page: Page, req: BrowserActionRequest) {
    if (req.role) {
      return page.getByRole(req.role as Parameters<Page["getByRole"]>[0], req.name ? { name: req.name } : undefined);
    }
    if (req.label) {
      return page.getByLabel(req.label);
    }
    if (req.placeholder) {
      return page.getByPlaceholder(req.placeholder);
    }
    if (req.selector) {
      return page.locator(req.selector);
    }
    return null;
  }
}
