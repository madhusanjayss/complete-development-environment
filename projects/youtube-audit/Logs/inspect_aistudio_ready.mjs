import { createRequire } from 'node:module';
const require = createRequire(import.meta.url);
const { chromium } = require('C:\\Users\\Madhu Sanjay\\.gemini\\antigravity\\scratch\\gemini-autonomous-browser\\node_modules\\playwright-core');
const browser = await chromium.connectOverCDP('http://127.0.0.1:9223');
const pages = browser.contexts()[0].pages();
const page = pages.find(p => p.url().includes('aistudio.google.com')) || pages[0];
console.log('ALL_URLS:', pages.map(p => p.url()));
if (!page.url().includes('generate-speech') && page.url().includes('aistudio.google.com')) {
  await page.goto('https://aistudio.google.com/generate-speech', { waitUntil: 'domcontentloaded', timeout: 30000 });
  await page.waitForTimeout(4000);
}
const info = await page.evaluate(() => ({
  url: location.href,
  title: document.title,
  buttons: [...document.querySelectorAll('button')].map(b => (b.innerText || b.getAttribute('aria-label') || '').replace(/\s+/g,' ').trim()).filter(Boolean).slice(0, 60),
  inputs: [...document.querySelectorAll('textarea, [contenteditable="true"], input[type="text"]')].map(el => ({
    tag: el.tagName,
    placeholder: el.getAttribute('placeholder') || el.getAttribute('data-placeholder') || '',
    aria: el.getAttribute('aria-label') || '',
    text: (el.value || el.innerText || '').slice(0, 120)
  })),
  alerts: [...document.querySelectorAll('[role="alert"], mat-snack-bar-container')].map(e => e.innerText.trim()).filter(Boolean),
  bodySample: document.body.innerText.slice(0, 1400)
}));
console.log(JSON.stringify(info, null, 2));
await browser.close();
