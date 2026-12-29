import { createRequire } from 'node:module';
const require = createRequire(import.meta.url);
const { chromium } = require('C:\\Users\\Madhu Sanjay\\.gemini\\antigravity\\scratch\\gemini-autonomous-browser\\node_modules\\playwright-core');
const browser = await chromium.connectOverCDP('http://127.0.0.1:9222');
const ctx = browser.contexts()[0];
let gPage = ctx.pages().find(p => p.url().includes('gemini.google.com'));
if (!gPage) {
  gPage = await ctx.newPage();
  await gPage.goto('https://gemini.google.com/app', { waitUntil: 'domcontentloaded', timeout: 30000 });
  await gPage.waitForTimeout(5000);
}
const info = await gPage.evaluate(() => ({
  url: location.href,
  title: document.title,
  signedOut: location.href.includes('accounts.google.com'),
  btns: [...document.querySelectorAll('button')].map(b => (b.innerText || b.getAttribute('aria-label') || '').replace(/\s+/g,' ').trim()).filter(Boolean).slice(0, 40),
  fileInputs: [...document.querySelectorAll('input[type="file"]')].length,
  bodyHead: document.body.innerText.slice(0, 700)
}));
console.log(JSON.stringify(info, null, 2));
await gPage.screenshot({ path: 'C:\\Users\\Madhu Sanjay\\.gemini\\antigravity\\scratch\\YouTube_Audit\\Logs\\gemini_neon_home.png', fullPage: false });
await browser.close();
