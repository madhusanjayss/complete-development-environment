import { createRequire } from 'node:module';
import fs from 'node:fs';
import path from 'node:path';
const require = createRequire(import.meta.url);
const { chromium } = require('C:\\Users\\Madhu Sanjay\\.gemini\\antigravity\\scratch\\gemini-autonomous-browser\\node_modules\\playwright-core');

const OUT_DIR = 'C:\\Users\\Madhu Sanjay\\.gemini\\antigravity\\scratch\\YouTube_Audit\\Channels\\Ch01_The_Bottleneck_Ledger\\Ep01_Invisible_Glass_Monopoly\\script_v3_sadaltager\\audio_sadaltager_chunks';
fs.mkdirSync(OUT_DIR, { recursive: true });

const browser = await chromium.connectOverCDP('http://127.0.0.1:9222');
const page = browser.contexts()[0].pages().find(p => p.url().includes('aistudio.google.com'));

// 1. Download the REAL 2:42 Sadaltager audio!
const dlBtn = page.locator('button[aria-label="Download"]').first();
const [download] = await Promise.all([
  page.waitForEvent('download', { timeout: 20000 }),
  dlBtn.click()
]);
const suggested = download.suggestedFilename();
const ext = path.extname(suggested) || '.wav';
const target = path.join(OUT_DIR, `chunk_01_sadaltager_v1_initial${ext}`);
await download.saveAs(target);
const stat = fs.statSync(target);
console.log(`DOWNLOADED_OK file=${target} suggested=${suggested} bytes=${stat.size}`);

// 2. Inspect ALL built-in Style dropdown options
await page.locator('button:has-text("Narration")').first().click({ timeout: 5000 }).catch(() => {});
await page.waitForTimeout(700);
const styleOpts = await page.evaluate(() => (document.querySelector('.cdk-overlay-container')?.innerText || '').trim());
console.log('STYLE_OPTIONS:\n' + styleOpts);
await page.keyboard.press('Escape').catch(() => {});
await page.waitForTimeout(400);

// 3. Inspect ALL built-in < > + Expression / inline tag menu options
const exprBtn = page.locator('button:has-text("Expression")').first();
if (await exprBtn.isVisible().catch(() => false)) {
  await exprBtn.click();
  await page.waitForTimeout(700);
  const exprMenu = await page.evaluate(() => (document.querySelector('.cdk-overlay-container')?.innerText || '').trim());
  console.log('EXPRESSION_OPTIONS:\n' + exprMenu);
  await page.keyboard.press('Escape').catch(() => {});
}

// 4. Also check what happens when typing '<' inside a speech block textarea? (Skip mutating text, just read menu if shown)
await browser.close();
