import { createRequire } from 'node:module';
const require = createRequire(import.meta.url);
const { chromium } = require('C:\\Users\\Madhu Sanjay\\.gemini\\antigravity\\scratch\\gemini-autonomous-browser\\node_modules\\playwright-core');
const browser = await chromium.connectOverCDP('http://127.0.0.1:9222');
const flowPage = browser.contexts()[0].pages().find(p => p.url().includes('flow.google.com'));
// Set Aspect Ratio -> 16:9
await flowPage.locator('button:has-text("Aspect ratio"), button:has-text("Auto")').first().click().catch(() => {});
await flowPage.waitForTimeout(500);
await flowPage.getByText('16:9', { exact: true }).first().click({ timeout: 5000 }).catch(() => {});
await flowPage.waitForTimeout(400);
// Focus ProseMirror prompt box and enter prompt 1
const box = flowPage.locator('[contenteditable="true"]').first();
await box.click();
await box.fill('Dark atmospheric AI data center aisle glowing with amber and cyan server racks, ultra-detailed photorealistic cinema still, shallow depth of field, 35mm lens, no text');
await flowPage.waitForTimeout(400);
// Submit via arrow_forward button
await flowPage.locator('button:has-text("arrow_forward")').first().click({ timeout: 8000 });
console.log('SUBMITTED_TEST_PROMPT');
await flowPage.waitForTimeout(22000);
const info = await flowPage.evaluate(() => ({
  url: location.href,
  imgs: [...document.querySelectorAll('img')].filter(i => i.naturalWidth >= 400).map(i => ({ w: i.naturalWidth, h: i.naturalHeight, src: (i.currentSrc || i.src || '').slice(0, 100) }))
}));
console.log(JSON.stringify(info, null, 2));
await flowPage.screenshot({ path: 'C:\\Users\\Madhu Sanjay\\.gemini\\antigravity\\scratch\\YouTube_Audit\\Logs\\chrome_flow_after_p1.png', fullPage: false });
await browser.close();
