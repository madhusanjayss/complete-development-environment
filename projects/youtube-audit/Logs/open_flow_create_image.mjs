import { createRequire } from 'node:module';
const require = createRequire(import.meta.url);
const { chromium } = require('C:\\Users\\Madhu Sanjay\\.gemini\\antigravity\\scratch\\gemini-autonomous-browser\\node_modules\\playwright-core');
const browser = await chromium.connectOverCDP('http://127.0.0.1:9222');
const flowPage = browser.contexts()[0].pages().find(p => p.url().includes('labs.google') || p.url().includes('flow'));
await flowPage.getByText('Create image', { exact: true }).first().click({ timeout: 10000 });
await flowPage.waitForTimeout(4000);
await flowPage.screenshot({ path: 'C:\\Users\\Madhu Sanjay\\.gemini\\antigravity\\scratch\\YouTube_Audit\\Logs\\chrome_flow_editor.png', fullPage: false });
const info = await flowPage.evaluate(() => ({
  url: location.href,
  buttons: [...document.querySelectorAll('button')].map(b => (b.innerText || b.getAttribute('aria-label') || '').replace(/\s+/g,' ').trim()).filter(Boolean).slice(0, 50),
  inputs: [...document.querySelectorAll('textarea, [contenteditable="true"], input[type="text"]')].map(e => ({
    tag: e.tagName, placeholder: e.getAttribute('placeholder') || '', aria: e.getAttribute('aria-label') || '', cls: String(e.className || '').slice(0, 60)
  }))
}));
console.log(JSON.stringify(info, null, 2));
await browser.close();
