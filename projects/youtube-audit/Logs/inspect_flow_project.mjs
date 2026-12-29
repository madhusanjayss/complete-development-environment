import { createRequire } from 'node:module';
const require = createRequire(import.meta.url);
const { chromium } = require('C:\\Users\\Madhu Sanjay\\.gemini\\antigravity\\scratch\\gemini-autonomous-browser\\node_modules\\playwright-core');
const browser = await chromium.connectOverCDP('http://127.0.0.1:9222');
const p = browser.contexts()[0].pages().find(x => x.url().includes('flow.google.com'));
const info = await p.evaluate(() => ({
  url: location.href,
  imgs: [...document.querySelectorAll('img')].filter(i => i.naturalWidth >= 200).map(i => ({ w: i.naturalWidth, h: i.naturalHeight, src: (i.currentSrc || i.src || '').slice(0, 120) })),
  inputs: [...document.querySelectorAll('[contenteditable="true"], textarea')].map(e => ({ tag: e.tagName, aria: e.getAttribute('aria-label') || '' })),
  btns: [...document.querySelectorAll('button')].map(b => (b.innerText || b.getAttribute('aria-label') || '').replace(/\s+/g,' ').trim()).filter(Boolean).slice(0, 40)
}));
console.log(JSON.stringify(info, null, 2));
await p.screenshot({ path: 'C:\\Users\\Madhu Sanjay\\.gemini\\antigravity\\scratch\\YouTube_Audit\\Logs\\chrome_flow_project_now.png', fullPage: false });
await browser.close();
