import { createRequire } from 'node:module';
const require = createRequire(import.meta.url);
const { chromium } = require('C:\\Users\\Madhu Sanjay\\.gemini\\antigravity\\scratch\\gemini-autonomous-browser\\node_modules\\playwright-core');
const browser = await chromium.connectOverCDP('http://127.0.0.1:9223');
const page = browser.contexts()[0].pages().find(p => p.url().includes('aistudio.google.com'));
await page.screenshot({ path: 'C:\\Users\\Madhu Sanjay\\.gemini\\antigravity\\scratch\\YouTube_Audit\\Logs\\aistudio_overlay_now.png', fullPage: false });
const info = await page.evaluate(() => ({
  overlay: (document.querySelector('.cdk-overlay-container')?.innerText || '').slice(0, 800),
  speakerBtn: [...document.querySelectorAll('button')].filter(b => b.innerText.includes('Speaker 1')).map(b => b.innerText.replace(/\s+/g,' ').trim()),
  styleBtn: [...document.querySelectorAll('button')].filter(b => b.innerText.includes('Style') || b.innerText.includes('Narration')).map(b => b.innerText.replace(/\s+/g,' ').trim()),
}));
console.log(JSON.stringify(info, null, 2));
await browser.close();
