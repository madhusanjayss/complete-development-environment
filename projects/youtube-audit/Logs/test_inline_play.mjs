import { createRequire } from 'node:module';
const require = createRequire(import.meta.url);
const { chromium } = require('C:\\Users\\Madhu Sanjay\\.gemini\\antigravity\\scratch\\gemini-autonomous-browser\\node_modules\\playwright-core');
const browser = await chromium.connectOverCDP('http://127.0.0.1:9223');
const page = browser.contexts()[0].pages().find(p => p.url().includes('aistudio.google.com'));
const netLogs = [];
page.on('response', async res => {
  const ct = res.headers()['content-type'] || '';
  if (res.url().includes('alkali') || res.url().includes('generate') || ct.includes('audio')) {
    let body = res.status() >= 400 ? (await res.text().catch(() => '')).slice(0, 200) : '';
    netLogs.push({ status: res.status(), ct, url: res.url().slice(0, 110), body });
  }
});
// Close alert snackbar
const closeErr = page.locator('mat-snack-bar-container button:has-text("close"), [role="alert"] button').first();
if (await closeErr.isVisible().catch(() => false)) await closeErr.click();
await page.waitForTimeout(500);
// Click the inline block play_arrow button!
const playBtn = page.locator('button:has-text("play_arrow")').last();
await playBtn.click({ timeout: 8000 });
await page.waitForTimeout(8000);
const state = await page.evaluate(() => ({
  audios: [...document.querySelectorAll('audio')].map(a => ({ src: (a.src || '').slice(0, 100), dur: a.duration })),
  alerts: [...document.querySelectorAll('[role="alert"], mat-snack-bar-container')].map(e => e.innerText.trim()).filter(Boolean),
  overlay: (document.querySelector('.cdk-overlay-container')?.innerText || '').slice(0, 300)
}));
console.log('INLINE_PLAY:', JSON.stringify({ state, netLogs }, null, 2));
await browser.close();
