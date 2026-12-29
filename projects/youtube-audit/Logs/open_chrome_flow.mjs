import { createRequire } from 'node:module';
const require = createRequire(import.meta.url);
const { chromium } = require('C:\\Users\\Madhu Sanjay\\.gemini\\antigravity\\scratch\\gemini-autonomous-browser\\node_modules\\playwright-core');
const browser = await chromium.connectOverCDP('http://127.0.0.1:9222');
const ctx = browser.contexts()[0];
let flowPage = ctx.pages().find(p => p.url().includes('labs.google') || p.url().includes('flow'));
if (!flowPage) {
  flowPage = await ctx.newPage();
  await flowPage.goto('https://labs.google/fx/tools/flow', { waitUntil: 'domcontentloaded', timeout: 30000 });
  await flowPage.waitForTimeout(5000);
}
const info = await flowPage.evaluate(() => ({
  url: location.href,
  title: document.title,
  signedOut: location.href.includes('accounts.google.com'),
  buttons: [...document.querySelectorAll('button, a')].map(b => (b.innerText || b.getAttribute('aria-label') || '').replace(/\s+/g,' ').trim()).filter(Boolean).slice(0, 40),
  bodyHead: document.body.innerText.slice(0, 800)
}));
console.log(JSON.stringify(info, null, 2));
await flowPage.screenshot({ path: 'C:\\Users\\Madhu Sanjay\\.gemini\\antigravity\\scratch\\YouTube_Audit\\Logs\\chrome_flow_home.png', fullPage: false });
await browser.close();
