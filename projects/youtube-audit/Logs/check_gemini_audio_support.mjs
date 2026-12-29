import { createRequire } from 'node:module';
const require = createRequire(import.meta.url);
const { chromium } = require('C:\\\\Users\\\\Madhu Sanjay\\\\.gemini\\\\antigravity\\\\scratch\\\\gemini-autonomous-browser\\\\node_modules\\\\playwright-core');
const browser = await chromium.connectOverCDP('http://127.0.0.1:9223');
const page = browser.contexts()[0].pages().find(p => p.url().includes('gemini.google.com'));

// 1. Check Gemini Web model selector options!
await page.locator('button:has-text("Medium"), button:has-text("Helium"), button:has-text("Fast"), button:has-text("Pro")').first().click().catch(()=>{});
await page.waitForTimeout(800);
const models = await page.evaluate(() => Array.from(document.querySelectorAll('.cdk-overlay-pane, [role="menu"]')).map(p => (p.innerText||'').replace(/\n+/g,' | ').slice(0, 600)));
console.log('=== GEMINI WEB MODELS ===\n' + JSON.stringify(models, null, 2));

// 2. Test Google AI Studio new_chat auth & free/paid audio understanding!
await page.goto('https://aistudio.google.com/prompts/new_chat', { waitUntil: 'domcontentloaded', timeout: 45000 });
await page.waitForTimeout(5000);
const ais = await page.evaluate(() => ({
  url: location.href,
  model: document.querySelector('[class*="model-selector"], ms-model-selector')?.innerText?.replace(/\s+/g,' ').trim()?.slice(0, 120) || '',
  hasKeyOff: Boolean(document.querySelector('button[aria-label="No API key selected"]')),
  fileInputs: document.querySelectorAll('input[type="file"]').length,
  bodyHead: (document.body.innerText||'').slice(0, 500)
}));
console.log('=== AI STUDIO NEW CHAT ===\n' + JSON.stringify(ais, null, 2));
await browser.close();
