import { createRequire } from 'node:module';
const require = createRequire(import.meta.url);
const { chromium } = require('C:\\Users\\Madhu Sanjay\\.gemini\\antigravity\\scratch\\gemini-autonomous-browser\\node_modules\\playwright-core');
const browser = await chromium.connectOverCDP('http://127.0.0.1:9222');
const ctx = browser.contexts()[0];
const pages = ctx.pages();
const out = [];
for (const p of pages) {
  const info = await p.evaluate(() => ({
    url: location.href,
    title: document.title,
    hasKeyOff: document.body.innerText.includes('key_off'),
    hasProTrial: document.body.innerText.includes('PRO TRIAL'),
    speakers: [...document.querySelectorAll('button')].map(b => (b.innerText || '').replace(/\s+/g,' ').trim()).filter(t => t.includes('Speaker ')),
    styles: [...document.querySelectorAll('button')].map(b => (b.innerText || '').replace(/\s+/g,' ').trim()).filter(t => t.includes('Style') || t.includes('Narration')),
    hasTextarea: !!document.querySelector('textarea[aria-label="Speech block text"]'),
    bodyHead: document.body.innerText.slice(0, 600),
  })).catch(e => ({ url: p.url(), err: String(e) }));
  out.push(info);
}
console.log(JSON.stringify(out, null, 2));
await browser.close();
