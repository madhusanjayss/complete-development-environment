import { createRequire } from 'node:module';
const require = createRequire(import.meta.url);
const { chromium } = require('C:\\Users\\Madhu Sanjay\\.gemini\\antigravity\\scratch\\gemini-autonomous-browser\\node_modules\\playwright-core');
const browser = await chromium.connectOverCDP('http://127.0.0.1:9223');
const page = browser.contexts()[0].pages().find(p => p.url().includes('aistudio.google.com'));

const netLogs = [];
page.on('response', async res => {
  const ct = res.headers()['content-type'] || '';
  if (res.url().includes('generate') || res.url().includes('alkali') || res.url().includes('tts') || ct.includes('audio')) {
    netLogs.push({ status: res.status(), ct, url: res.url().slice(0, 120) });
  }
});

// 1. Select Speaker -> Sadaltager
await page.locator('button:has-text("Speaker 1")').first().click();
await page.waitForTimeout(1200);
const sadOpt = page.getByText('Sadaltager', { exact: false }).first();
await sadOpt.scrollIntoViewIfNeeded().catch(() => {});
if (await sadOpt.isVisible().catch(() => false)) {
  await sadOpt.click();
  await page.waitForTimeout(800);
} else {
  // Search input inside speaker menu if present
  const sInput = page.locator('input[placeholder*="Search"], input[aria-label*="Search"]').first();
  if (await sInput.isVisible().catch(() => false)) {
    await sInput.fill('Sadaltager');
    await page.waitForTimeout(1000);
    await page.getByText('Sadaltager', { exact: false }).first().click();
    await page.waitForTimeout(800);
  }
}

// 2. Check selected speaker & set Style -> Narration
await page.locator('button:has-text("Style")').first().click().catch(() => {});
await page.waitForTimeout(800);
const narOpt = page.getByText('Narration', { exact: true }).first();
if (await narOpt.isVisible().catch(() => false)) {
  await narOpt.click();
  await page.waitForTimeout(500);
} else {
  await page.keyboard.press('Escape').catch(() => {});
}

// 3. Fill canary text
const ta = page.locator('textarea[aria-label="Speech block text"]').first();
await ta.fill('<breath> When people talk about what\'s slowing down artificial intelligence, <short pause> they almost always point at the same three suspects.');
await page.waitForTimeout(600);

// 4. Click Expression button to inspect how Expression works
const exprBtn = page.locator('button:has-text("Expression")').first();
if (await exprBtn.isVisible().catch(() => false)) {
  await exprBtn.click();
  await page.waitForTimeout(800);
}
await page.screenshot({ path: 'C:\\Users\\Madhu Sanjay\\.gemini\\antigravity\\scratch\\YouTube_Audit\\Logs\\aistudio_canary_before_run.png', fullPage: false });
const exprUi = await page.evaluate(() => ({
  speakerBtn: document.querySelector('button')?.innerText || '',
  allInputs: [...document.querySelectorAll('textarea, input')].map(el => ({ tag: el.tagName, placeholder: el.getAttribute('placeholder') || '', aria: el.getAttribute('aria-label') || '', val: (el.value || '').slice(0, 80) })),
  overlayText: (document.querySelector('.cdk-overlay-container')?.innerText || '').slice(0, 500)
}));
console.log('BEFORE_RUN:', JSON.stringify(exprUi, null, 2));

await page.keyboard.press('Escape').catch(() => {});
await page.waitForTimeout(400);

// 5. Click Run!
const runBtn = page.locator('button:has-text("Run")').last();
await runBtn.click({ timeout: 10000 });
await page.waitForTimeout(12000);
await page.screenshot({ path: 'C:\\Users\\Madhu Sanjay\\.gemini\\antigravity\\scratch\\YouTube_Audit\\Logs\\aistudio_canary_after_run.png', fullPage: false });

const after = await page.evaluate(() => ({
  audios: [...document.querySelectorAll('audio')].map(a => ({ src: (a.src || '').slice(0, 80), dur: a.duration })),
  alerts: [...document.querySelectorAll('[role="alert"], mat-snack-bar-container, .error')].map(e => e.innerText.trim()).filter(Boolean),
  overlayText: (document.querySelector('.cdk-overlay-container')?.innerText || '').slice(0, 600),
  hasDownload: !!document.querySelector('button[aria-label*="Download"], a[download], button:has-text("download")'),
  bodyTail: document.body.innerText.slice(-1000)
}));
console.log('AFTER_RUN:', JSON.stringify(after, null, 2));
console.log('NET_LOGS:', JSON.stringify(netLogs, null, 2));
await browser.close();
