import { createRequire } from 'node:module';
const require = createRequire(import.meta.url);
const { chromium } = require('C:\\Users\\Madhu Sanjay\\.gemini\\antigravity\\scratch\\gemini-autonomous-browser\\node_modules\\playwright-core');
const browser = await chromium.connectOverCDP('http://127.0.0.1:9222');
const gPage = browser.contexts()[0].pages().find(p => p.url().includes('gemini.google.com'));
// Inspect bottom/composer buttons to find model picker
const btns = await gPage.evaluate(() => [...document.querySelectorAll('button')].map(b => (b.innerText || b.getAttribute('aria-label') || '').replace(/\s+/g,' ').trim()).filter(t => /argon|helium|hydrogen|neon|carbon|pro|flash|model|think|high|medium|low|fast/i.test(t)));
console.log('MODEL_BTNS:', btns);
await gPage.screenshot({ path: 'C:\\Users\\Madhu Sanjay\\.gemini\\antigravity\\scratch\\YouTube_Audit\\Logs\\gemini_model_picker_before.png', fullPage: false });
await browser.close();
