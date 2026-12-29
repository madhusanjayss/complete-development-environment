import { createRequire } from 'node:module';
const require = createRequire(import.meta.url);
const { chromium } = require('C:\\\\Users\\\\Madhu Sanjay\\\\.gemini\\\\antigravity\\\\scratch\\\\gemini-autonomous-browser\\\\node_modules\\\\playwright-core');
const browser = await chromium.connectOverCDP('http://127.0.0.1:9223');
const page = browser.contexts()[0].pages().find(p => p.url().includes('aistudio.google.com'));

// Open Speaker 1 drawer fresh
await page.locator('button:has-text("Speaker 1")').first().click();
await page.waitForTimeout(1500);
await page.screenshot({ path: 'C:\\\\Users\\\\Madhu Sanjay\\\\.gemini\\\\antigravity\\\\scratch\\\\YouTube_Audit\\\\Logs\\\\aistudio_voice_drawer.png' });

// Try clicking Gender chip & reading overlay menu items
const genderBtn = page.locator('.cdk-overlay-pane button:has-text("Gender")').first();
await genderBtn.click();
await page.waitForTimeout(800);
await page.screenshot({ path: 'C:\\\\Users\\\\Madhu Sanjay\\\\.gemini\\\\antigravity\\\\scratch\\\\YouTube_Audit\\\\Logs\\\\aistudio_gender_menu.png' });
const menuItems = await page.evaluate(() => {
  return Array.from(document.querySelectorAll('.cdk-overlay-pane')).map((p, i) => ({
    idx: i,
    cls: p.className.slice(0, 60),
    txt: (p.innerText||'').replace(/\n+/g, ' | ').slice(0, 400)
  }));
});
console.log(JSON.stringify(menuItems, null, 2));
await browser.close();
