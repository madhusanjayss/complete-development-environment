import { createRequire } from 'node:module';
const require = createRequire(import.meta.url);
const { chromium } = require('C:\\\\Users\\\\Madhu Sanjay\\\\.gemini\\\\antigravity\\\\scratch\\\\gemini-autonomous-browser\\\\node_modules\\\\playwright-core');
const browser = await chromium.connectOverCDP('http://127.0.0.1:9223');
const pages = browser.contexts()[0].pages();
console.log('Initial pages:', pages.map(p => p.url()));
const page = pages.find(p => !p.url().startsWith('file:')) || pages[0];
await page.goto('https://aistudio.google.com/generate-speech', { waitUntil: 'domcontentloaded', timeout: 45000 });
await page.waitForTimeout(6000);
const info = await page.evaluate(() => {
  const btns = Array.from(document.querySelectorAll('button, [role="button"], [role="combobox"], [role="option"]'))
    .map(b => ({ tag: b.tagName, role: b.getAttribute('role'), aria: (b.getAttribute('aria-label')||'').slice(0,80), txt: (b.textContent||'').replace(/\s+/g,' ').trim().slice(0,80) }))
    .filter(x => x.aria || x.txt);
  const inputs = Array.from(document.querySelectorAll('textarea, input, [contenteditable="true"], [role="textbox"]'))
    .map(i => ({ tag: i.tagName, type: i.getAttribute('type'), aria: (i.getAttribute('aria-label')||'').slice(0,60), ph: (i.getAttribute('placeholder')||'').slice(0,60) }));
  return {
    url: location.href,
    title: document.title,
    btns: btns.slice(0, 60),
    inputs: inputs.slice(0, 20),
    bodySample: (document.body?.innerText || '').slice(0, 1800)
  };
});
console.log(JSON.stringify(info, null, 2));
await browser.close();
