import { createRequire } from 'node:module';
const require = createRequire(import.meta.url);
const { chromium } = require('C:\\\\Users\\\\Madhu Sanjay\\\\.gemini\\\\antigravity\\\\scratch\\\\gemini-autonomous-browser\\\\node_modules\\\\playwright-core');
const browser = await chromium.connectOverCDP('http://127.0.0.1:9223');
const page = browser.contexts()[0].pages().find(p => p.url().includes('aistudio.google.com'));

// 1. Read Run Settings drawer currently open
const rs = await page.evaluate(() => {
  const el = document.querySelector('ms-run-settings, ms-right-side-panel, [class*="right-side-panel"], .settings-panel') || document.body;
  return {
    fullBody: (document.body.innerText || '').slice(0, 2600),
    drawer: (el.innerText || '').slice(0, 1500)
  };
});
console.log('=== CURRENT OPEN SETTINGS ===\n' + rs.fullBody);

// 2. Dismiss overlay (click Escape or sidebar-overlay)
await page.keyboard.press('Escape');
await page.waitForTimeout(500);
const overlay = page.locator('.sidebar-overlay').first();
if (await overlay.isVisible().catch(()=>false)) {
  await overlay.click({ position: { x: 10, y: 10 }, force: true });
  await page.waitForTimeout(500);
}

// 3. Open Speaker dropdown
await page.locator('button:has-text("Speaker 1")').first().click();
await page.waitForTimeout(2000);
const vp = await page.evaluate(() => {
  const dlg = document.querySelector('[role="dialog"], .cdk-overlay-pane, [class*="drawer"], [class*="voice"]') || document.body;
  return {
    inputs: Array.from(dlg.querySelectorAll('input')).map(i => ({ ph: i.getAttribute('placeholder'), aria: i.getAttribute('aria-label') })),
    text: (dlg.innerText || '').slice(0, 4500),
    btns: Array.from(dlg.querySelectorAll('button')).map(b => (b.getAttribute('aria-label') || b.textContent || '').replace(/\s+/g,' ').trim()).filter(t => t && t.length < 90).slice(0, 60)
  };
});
console.log('=== VOICE PICKER ===\n' + JSON.stringify(vp, null, 2));
await browser.close();
