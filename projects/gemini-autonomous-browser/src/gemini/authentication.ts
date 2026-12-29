import type { Page } from "playwright-core";

export interface AuthCheckResult {
  onGemini: boolean;
  authenticated: boolean;
  url: string;
  reason: string;
}

export class GeminiAuthentication {
  public async check(page: Page): Promise<AuthCheckResult> {
    const url = page.url();
    const onGemini = url.includes("gemini.google.com");

    if (url.includes("accounts.google.com")) {
      return {
        onGemini: false,
        authenticated: false,
        url,
        reason: "Redirected to Google Sign-In. Please complete manual login in the browser window."
      };
    }

    if (!onGemini) {
      return {
        onGemini: false,
        authenticated: false,
        url,
        reason: "Browser is not currently on gemini.google.com."
      };
    }

    const result = await page.evaluate(() => {
      const signInBtn = Array.from(document.querySelectorAll("a, button")).find((el) => {
        const text = (el.textContent || "").trim().toLowerCase();
        return text === "sign in" || text === "log in";
      });
      const hasComposer = Boolean(
        document.querySelector("[contenteditable='true'], textarea[aria-label], [role='textbox']")
      );
      const hasAccountAvatar = Boolean(
        document.querySelector("a[aria-label*='Google Account'], button[aria-label*='Google Account'], img[alt*='Google Account']")
      );
      return {
        hasSignInBtn: Boolean(signInBtn),
        hasComposer,
        hasAccountAvatar
      };
    });

    if (result.hasAccountAvatar || (result.hasComposer && !result.hasSignInBtn)) {
      return {
        onGemini: true,
        authenticated: true,
        url,
        reason: "Authenticated Gemini session detected."
      };
    }

    return {
      onGemini: true,
      authenticated: false,
      url,
      reason: result.hasSignInBtn
        ? "Sign-in button is visible on Gemini. Please sign in manually."
        : "Gemini composer not yet ready or login required."
    };
  }
}
