import { createRequire } from 'node:module';
const require = createRequire(import.meta.url);
const { chromium } = require('C:\\\\Users\\\\Madhu Sanjay\\\\.gemini\\\\antigravity\\\\scratch\\\\gemini-autonomous-browser\\\\node_modules\\\\playwright-core');
const browser = await chromium.connectOverCDP('http://127.0.0.1:9223');
const page = browser.contexts()[0].pages().find(p => p.url().includes('gemini.google.com'));
await page.screenshot({ path: 'C:\\\\Users\\\\Madhu Sanjay\\\\.gemini\\\\antigravity\\\\scratch\\\\YouTube_Audit\\\\Logs\\\\gemini_eval_debug.png' });
const dbg = await page.evaluate(() => ({
  url: location.href,
  bodyLen: document.body.innerText.length,
  bodyTail: document.body.innerText.slice(-1500),
  respTags: Array.from(document.querySelectorAll('[class*="response"], [class*="message"], message-content, model-response, .markdown')).map(e => ({ tag: e.tagName, cls: (e.className||'').toString().slice(0,50), len: e.innerText.length })).filter(x => x.len > 100).slice(0, 10)
}));
console.log(JSON.stringify(dbg, null, 2));
await browser.close();
