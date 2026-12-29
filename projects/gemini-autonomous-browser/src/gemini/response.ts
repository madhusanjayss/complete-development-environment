import type { Page } from "playwright-core";
import { AppError, ErrorCodes } from "../shared/errors";

export interface ConversationMessage {
  role: "user" | "model";
  text: string;
}

export class GeminiResponseExtractor {
  public async getConversationHistory(page: Page): Promise<ConversationMessage[]> {
    return page.evaluate(() => {
      const messages: Array<{ role: "user" | "model"; text: string }> = [];
      const responseNodes = document.querySelectorAll(
        "model-response, [data-message-author-role='model'], message-content"
      );
      const userNodes = document.querySelectorAll("user-query, [data-message-author-role='user']");

      const maxLen = Math.max(userNodes.length, responseNodes.length);
      for (let i = 0; i < maxLen; i++) {
        if (userNodes[i]) {
          const text = (userNodes[i].textContent || "").trim();
          if (text) messages.push({ role: "user", text });
        }
        if (responseNodes[i]) {
          const text = (responseNodes[i].textContent || "").trim();
          if (text) messages.push({ role: "model", text });
        }
      }
      return messages;
    });
  }

  public async getLatestResponse(page: Page): Promise<string> {
    const text = await page.evaluate(() => {
      const selectors = [
        "model-response message-content",
        "model-response",
        "[data-message-author-role='model']",
        "message-content"
      ];
      for (const selector of selectors) {
        const nodes = document.querySelectorAll(selector);
        if (nodes.length > 0) {
          const last = nodes[nodes.length - 1];
          const content = (last.textContent || "").trim();
          if (content.length > 0) return content;
        }
      }
      return "";
    });

    if (!text) {
      throw new AppError(
        ErrorCodes.EMPTY_RESPONSE,
        "No Gemini model response text was found on the current page.",
        true
      );
    }

    return text;
  }
}
