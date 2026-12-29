import { createRequire } from 'node:module';
const require = createRequire(import.meta.url);
const { chromium } = require('C:\\Users\\Madhu Sanjay\\.gemini\\antigravity\\scratch\\gemini-autonomous-browser\\node_modules\\playwright-core');
const browser = await chromium.connectOverCDP('http://127.0.0.1:9223');
const ctx = browser.contexts()[0];
const pages = ctx.pages();
const page = pages[0];
await page.goto('https://aistudio.google.com/generate-speech', { waitUntil: 'domcontentloaded', timeout: 30000 });
await page.waitForTimeout(5000);
const info = await page.evaluate(() => ({
  url: location.href,
  title: document.title,
  hasKeyOff: document.body.innerText.includes('No API key') || document.body.innerText.includes('Link a paid API key') || document.body.innerText.includes('Get API key'),
  textHead: document.body.innerText.slice(0, 1200)
}));
console.log(JSON.stringify(info, null, 2));
await browser.close();
