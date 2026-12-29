import { createRequire } from 'node:module';
const require = createRequire(import.meta.url);
const { chromium } = require('C:\\Users\\Madhu Sanjay\\.gemini\\antigravity\\scratch\\gemini-autonomous-browser\\node_modules\\playwright-core');
const browser = await chromium.connectOverCDP('http://127.0.0.1:9223');
const page = browser.contexts()[0].pages().find(p => p.url().includes('aistudio.google.com'));
const overlay = await page.evaluate(() => (document.querySelector('.cdk-overlay-container')?.innerText || '').slice(0, 1200));
console.log('OVERLAY_NOW:', overlay);
await page.screenshot({ path: 'C:\\Users\\Madhu Sanjay\\.gemini\\antigravity\\scratch\\YouTube_Audit\\Logs\\aistudio_key_overlay.png', fullPage: false });
await browser.close();
