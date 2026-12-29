import { createRequire } from 'node:module';
const require = createRequire(import.meta.url);
const { chromium } = require('C:\\\\Users\\\\Madhu Sanjay\\\\.gemini\\\\antigravity\\\\scratch\\\\gemini-autonomous-browser\\\\node_modules\\\\playwright-core');
const browser = await chromium.connectOverCDP('http://127.0.0.1:9223');
const page = browser.contexts()[0].pages().find(p => p.url().includes('aistudio.google.com'));

// 1. Check available TTS models in Run Settings!
await page.locator('button[aria-label="Toggle run settings panel"]').click();
await page.waitForTimeout(1000);
await page.locator('text=Gemini 3.8 Flash TTS').first().click().catch(()=>{});
await page.waitForTimeout(1200);
const modelsTxt = await page.evaluate(() => {
  return Array.from(document.querySelectorAll('[role="dialog"], .cdk-overlay-pane, [class*="model-selector"]'))
    .map(e => (e.innerText||'').replace(/\n+/g,' | ').slice(0, 1000));
});
console.log('=== AVAILABLE TTS MODELS ===\n' + JSON.stringify(modelsTxt, null, 2));
await page.keyboard.press('Escape');
await page.waitForTimeout(400);

// 2. Check if 'key_off' button shows existing API keys (DO NOT PRINT ANY KEY STRING!)
const keyBtn = page.locator('button[aria-label="No API key selected"]').first();
if (await keyBtn.isVisible().catch(()=>false)) {
  await keyBtn.click();
  await page.waitForTimeout(1200);
  const keyDlg = await page.evaluate(() => {
    const d = document.querySelector('[role="dialog"], .cdk-overlay-pane');
    const txt = (d?.innerText || '').replace(/AIza[A-Za-z0-9_-]+/g, '[REDACTED_KEY]');
    return txt.slice(0, 800);
  });
  console.log('=== API KEY DIALOG (REDACTED) ===\n' + keyDlg);
  await page.keyboard.press('Escape');
}
await browser.close();
