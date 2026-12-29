import { createRequire } from 'node:module';
const require = createRequire(import.meta.url);
const { chromium } = require('C:\\Users\\Madhu Sanjay\\.gemini\\antigravity\\scratch\\gemini-autonomous-browser\\node_modules\\playwright-core');
const browser = await chromium.connectOverCDP('http://127.0.0.1:9223');
const page = browser.contexts()[0].pages().find(p => p.url().includes('aistudio.google.com'));
// Click Create new dialog card
const createBtn = page.locator('button:has-text("Create new dialog"), div:has-text("Create new dialog")').last();
await createBtn.click({ timeout: 10000 }).catch(async () => {
  await page.getByText('Create new dialog').first().click({ timeout: 10000 });
});
await page.waitForTimeout(2500);
await page.screenshot({ path: 'C:\\Users\\Madhu Sanjay\\.gemini\\antigravity\\scratch\\YouTube_Audit\\Logs\\aistudio_dialog_ui.png', fullPage: false });
const ui = await page.evaluate(() => ({
  url: location.href,
  buttons: [...document.querySelectorAll('button')].map(b => (b.innerText || b.getAttribute('aria-label') || '').replace(/\s+/g,' ').trim()).filter(Boolean).slice(0, 60),
  inputs: [...document.querySelectorAll('textarea, [contenteditable="true"], input[type="text"]')].map(el => ({
    tag: el.tagName,
    cls: el.className?.toString()?.slice(0, 60) || '',
    placeholder: el.getAttribute('placeholder') || el.getAttribute('data-placeholder') || '',
    aria: el.getAttribute('aria-label') || '',
    text: (el.value || el.innerText || '').slice(0, 100)
  }))
}));
console.log(JSON.stringify(ui, null, 2));
await browser.close();
