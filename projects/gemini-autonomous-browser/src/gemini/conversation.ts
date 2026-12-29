import type { Page } from "playwright-core";
import { AppError, ErrorCodes } from "../shared/errors";

export interface GeminiConversationSummary {
  id: string;
  title: string;
  url?: string;
}

export class GeminiConversationManager {
  public extractConversationId(url: string): string | undefined {
    const match = url.match(/\/app\/([a-zA-Z0-9_-]+)/);
    return match ? match[1] : undefined;
  }

  public async getCurrent(page: Page): Promise<{ id?: string; url: string; title: string }> {
    const url = page.url();
    return {
      id: this.extractConversationId(url),
      url,
      title: await page.title().catch(() => "")
    };
  }

  public async list(page: Page): Promise<GeminiConversationSummary[]> {
    return page.evaluate(() => {
      const links = Array.from(document.querySelectorAll("a[href*='/app/']"));
      const seen = new Set<string>();
      const out: Array<{ id: string; title: string; url?: string }> = [];
      for (const link of links) {
        const href = link.getAttribute("href") || "";
        const match = href.match(/\/app\/([a-zA-Z0-9_-]+)/);
        if (!match) continue;
        const id = match[1];
        if (seen.has(id)) continue;
        seen.add(id);
        const title = (link.textContent || link.getAttribute("aria-label") || "Untitled Conversation")
          .replace(/\s+/g, " ")
          .trim()
          .slice(0, 120);
        out.push({ id, title, url: new URL(href, location.origin).href });
      }
      return out.slice(0, 50);
    });
  }

  public async createNew(page: Page): Promise<{ id?: string; url: string; created: boolean }> {
    const newChatCandidates = [
      () => page.getByRole("button", { name: /new chat/i }),
      () => page.getByRole("link", { name: /new chat/i }),
      () => page.locator("button[aria-label*='New chat' i], a[aria-label*='New chat' i]")
    ];

    for (const getLocator of newChatCandidates) {
      try {
        const loc = getLocator().first();
        if (await loc.isVisible({ timeout: 2000 })) {
          await loc.click();
          await page.waitForTimeout(800);
          return {
            id: this.extractConversationId(page.url()),
            url: page.url(),
            created: true
          };
        }
      } catch {
        // Try next candidate
      }
    }

    await page.goto("https://gemini.google.com/app", { waitUntil: "domcontentloaded" });
    await page.waitForTimeout(1000);
    return {
      id: this.extractConversationId(page.url()),
      url: page.url(),
      created: true
    };
  }

  public async select(page: Page, conversationId: string): Promise<{ id: string; url: string }> {
    const conversations = await this.list(page);
    const match = conversations.find((c) => c.id === conversationId);
    if (match?.url) {
      await page.goto(match.url, { waitUntil: "domcontentloaded" });
      await page.waitForTimeout(800);
      return { id: conversationId, url: page.url() };
    }
    const directUrl = `https://gemini.google.com/app/${encodeURIComponent(conversationId)}`;
    await page.goto(directUrl, { waitUntil: "domcontentloaded" });
    await page.waitForTimeout(800);
    if (!page.url().includes(conversationId)) {
      throw new AppError(
        ErrorCodes.CONVERSATION_NOT_FOUND,
        `Could not open Gemini conversation '${conversationId}'.`,
        true
      );
    }
    return { id: conversationId, url: page.url() };
  }
}
