import { createRequire } from 'node:module';
const require = createRequire(import.meta.url);
const { chromium } = require('C:\\\\Users\\\\Madhu Sanjay\\\\.gemini\\\\antigravity\\\\scratch\\\\gemini-autonomous-browser\\\\node_modules\\\\playwright-core');
const browser = await chromium.connectOverCDP('http://127.0.0.1:9223');
const page = browser.contexts()[0].pages().find(p => p.url().includes('aistudio.google.com'));

// Click Audio category tab inside model selector (if still open, else reopen)
const audioTab = page.locator('button:has-text("Audio"), [role="tab"]:has-text("Audio")').first();
if (!(await audioTab.isVisible().catch(()=>false))) {
  await page.locator('text=Gemini 3.8 Flash TTS').first().click().catch(()=>{});
  await page.waitForTimeout(800);
}
if (await audioTab.isVisible().catch(()=>false)) {
  await audioTab.click();
  await page.waitForTimeout(800);
}
const audioModels = await page.evaluate(() => {
  const dlg = document.querySelector('[role="dialog"], .cdk-overlay-pane');
  return (dlg?.innerText || '').slice(0, 2200);
});
console.log('=== AUDIO MODELS ===\n' + audioModels);

// Close model selector & right panel cleanly
await page.keyboard.press('Escape');
await page.waitForTimeout(500);
const closePanel = page.locator('ms-right-side-panel button[aria-label*="close" i], ms-right-side-panel button:has-text("close")').first();
if (await closePanel.isVisible().catch(()=>false)) await closePanel.click().catch(()=>{});
await page.waitForTimeout(400);

// Check bottom 'No API key selected' button (redacted)
const keyBtns = page.locator('button.paid-api-key-button');
if (await keyBtns.last().isVisible().catch(()=>false)) {
  await keyBtns.last().click({ force: true });
  await page.waitForTimeout(1000);
  const ktxt = await page.evaluate(() => {
    const dlg = Array.from(document.querySelectorAll('.cdk-overlay-pane, [role="dialog"]')).pop();
    return (dlg?.innerText || '').replace(/AIza[A-Za-z0-9_-]+/g, '[REDACTED]');
  });
  console.log('=== KEY BUTTON INFO (REDACTED) ===\n' + ktxt.slice(0, 700));
  await page.keyboard.press('Escape');
}
await browser.close();
