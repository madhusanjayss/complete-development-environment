import { createRequire } from 'node:module';
const require = createRequire(import.meta.url);
const { chromium } = require('C:\\Users\\Madhu Sanjay\\.gemini\\antigravity\\scratch\\gemini-autonomous-browser\\node_modules\\playwright-core');
const browser = await chromium.connectOverCDP('http://127.0.0.1:9222');
const page = browser.contexts()[0].pages().find(p => p.url().includes('aistudio.google.com'));
const info = await page.evaluate(() => {
  const btns = [...document.querySelectorAll('button')].filter(b => {
    const t = (b.innerText + ' ' + (b.getAttribute('aria-label') || '')).toLowerCase();
    return t.includes('download') || t.includes('stop') || t.includes('cancel') || t.includes('run');
  }).map(b => ({ text: b.innerText.replace(/\s+/g,' ').trim(), aria: b.getAttribute('aria-label') || '', disabled: b.disabled, vis: b.offsetParent !== null }));
  const audios = [...document.querySelectorAll('audio')].map(a => ({ srcPrefix: (a.currentSrc || a.src || '').slice(0, 60), len: (a.currentSrc || a.src || '').length, dur: a.duration }));
  const playerTxt = [...document.querySelectorAll('div, span')].map(e => e.innerText).find(t => /^\d+:\d+\s+\d+:\d+$/.test((t || '').trim().replace(/\s+/g,' ')));
  return { url: location.href, btns, audios, playerTxt, alerts: [...document.querySelectorAll('[role="alert"], mat-snack-bar-container')].map(e => e.innerText.trim()).filter(Boolean) };
});
console.log(JSON.stringify(info, null, 2));
await browser.close();
