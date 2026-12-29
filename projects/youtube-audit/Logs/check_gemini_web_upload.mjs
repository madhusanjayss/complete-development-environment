import { createRequire } from 'node:module';
const require = createRequire(import.meta.url);
const { chromium } = require('C:\\\\Users\\\\Madhu Sanjay\\\\.gemini\\\\antigravity\\\\scratch\\\\gemini-autonomous-browser\\\\node_modules\\\\playwright-core');
const browser = await chromium.connectOverCDP('http://127.0.0.1:9223');
const page = browser.contexts()[0].pages().find(p => p.url().includes('aistudio.google.com')) || browser.contexts()[0].pages()[0];
await page.goto('https://gemini.google.com/app', { waitUntil: 'domcontentloaded', timeout: 45000 });
await page.waitForTimeout(4000);
const info = await page.evaluate(() => ({
  url: location.href,
  title: document.title,
  fileInputs: document.querySelectorAll('input[type=\"file\"]').length,
  uploadBtns: Array.from(document.querySelectorAll('button')).map(b => (b.getAttribute('aria-label')||b.textContent||'').replace(/\s+/g,' ').trim()).filter(t => /upload|attach|add|file|plus|tools/i.test(t)).slice(0, 15),
  inputs: Array.from(document.querySelectorAll('[contenteditable=\"true\"], textarea')).map(i => i.getAttribute('aria-label') || i.getAttribute('placeholder') || i.tagName).slice(0, 5)
}));
console.log(JSON.stringify(info, null, 2));
await browser.close();
