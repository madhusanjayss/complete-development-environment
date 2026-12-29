import { createRequire } from 'node:module';
const require = createRequire(import.meta.url);
const { chromium } = require('C:\\Users\\Madhu Sanjay\\.gemini\\antigravity\\scratch\\gemini-autonomous-browser\\node_modules\\playwright-core');
const browser = await chromium.connectOverCDP('http://127.0.0.1:9222');
const p = browser.contexts()[0].pages().find(x => x.url().includes('flow.google.com'));
await p.getByText('Image defaults', { exact: false }).first().click({ timeout: 5000 }).catch(() => {});
await p.waitForTimeout(800);
console.log('DEFAULTS_UI:', await p.evaluate(() => document.body.innerText.slice(-700)));
await p.getByText('4 outputs', { exact: false }).first().click({ timeout: 4000 }).catch(async () => {
  const b4 = p.locator('button:has-text("4")').last();
  if (await b4.isVisible().catch(() => false)) await b4.click();
});
await p.waitForTimeout(600);
console.log('AFTER_4:', await p.evaluate(() => document.body.innerText.slice(-500)));
// Go back to chat input
await p.locator('button:has-text("arrow_back")').first().click({ timeout: 4000 }).catch(() => {});
await p.waitForTimeout(500);
await p.locator('button:has-text("arrow_back")').first().click({ timeout: 3000 }).catch(() => {});
await p.waitForTimeout(500);
await browser.close();
