import { createRequire } from 'node:module';
const require = createRequire(import.meta.url);
const { chromium } = require('C:\\Users\\Madhu Sanjay\\.gemini\\antigravity\\scratch\\gemini-autonomous-browser\\node_modules\\playwright-core');
const browser = await chromium.connectOverCDP('http://127.0.0.1:9222');
const page = browser.contexts()[0].pages().find(p => p.url().includes('aistudio.google.com'));
const info = await page.evaluate(() => ({
  url: location.href,
  stopVis: [...document.querySelectorAll('button')].some(b => (b.innerText || '').includes('Stop')),
  audios: [...document.querySelectorAll('audio')].map(a => ({
    srcPrefix: (a.currentSrc || a.src || '').slice(0, 120),
    srcLen: (a.currentSrc || a.src || '').length,
    duration: a.duration,
    readyState: a.readyState
  })),
  dlBtns: [...document.querySelectorAll('button, a')].filter(el => {
    const t = (el.innerText || el.getAttribute('aria-label') || el.getAttribute('download') || '').toLowerCase();
    return t.includes('download') || t.includes('more_vert') || t.includes('export');
  }).map(el => ({ tag: el.tagName, text: (el.innerText || '').replace(/\s+/g,' ').trim(), aria: el.getAttribute('aria-label') || '' })),
  bodyTail: document.body.innerText.slice(-800)
}));
console.log(JSON.stringify(info, null, 2));
await page.screenshot({ path: 'C:\\Users\\Madhu Sanjay\\.gemini\\antigravity\\scratch\\YouTube_Audit\\Logs\\real_chrome_chunk01_after.png', fullPage: false });
await browser.close();
