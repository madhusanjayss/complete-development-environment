import { createRequire } from 'node:module';
const require = createRequire(import.meta.url);
const { chromium } = require('C:\\Users\\Madhu Sanjay\\.gemini\\antigravity\\scratch\\gemini-autonomous-browser\\node_modules\\playwright-core');
const browser = await chromium.connectOverCDP('http://127.0.0.1:9222');
const flowPage = browser.contexts()[0].pages().find(p => p.url().includes('flow.google.com'));
// Inspect Aspect ratio dropdown & Settings trigger options
await flowPage.locator('button:has-text("Aspect ratio")').first().click().catch(() => {});
await flowPage.waitForTimeout(600);
const arOpts = await flowPage.evaluate(() => (document.querySelector('[role="menu"], [role="listbox"], .cdk-overlay-container')?.innerText || '').slice(0, 400));
console.log('AR_OPTS:', arOpts);
await flowPage.keyboard.press('Escape').catch(() => {});
await flowPage.waitForTimeout(300);
await flowPage.locator('button[aria-label="Settings trigger"]').first().click().catch(() => {});
await flowPage.waitForTimeout(600);
const setOpts = await flowPage.evaluate(() => (document.querySelector('[role="menu"], [role="dialog"], .cdk-overlay-container')?.innerText || '').slice(0, 600));
console.log('SETTINGS_OPTS:', setOpts);
await flowPage.screenshot({ path: 'C:\\Users\\Madhu Sanjay\\.gemini\\antigravity\\scratch\\YouTube_Audit\\Logs\\chrome_flow_settings.png', fullPage: false });
await flowPage.keyboard.press('Escape').catch(() => {});
await browser.close();
