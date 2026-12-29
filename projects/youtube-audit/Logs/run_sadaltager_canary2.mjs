import { createRequire } from 'node:module';
const require = createRequire(import.meta.url);
const { chromium } = require('C:\\Users\\Madhu Sanjay\\.gemini\\antigravity\\scratch\\gemini-autonomous-browser\\node_modules\\playwright-core');
const browser = await chromium.connectOverCDP('http://127.0.0.1:9223');
const page = browser.contexts()[0].pages().find(p => p.url().includes('aistudio.google.com'));

const netLogs = [];
page.on('response', async res => {
  const ct = res.headers()['content-type'] || '';
  if (res.url().includes('alkali') || res.url().includes('generate') || res.url().includes('tts') || ct.includes('audio')) {
    let bodySnippet = '';
    if (res.status() >= 400) {
      bodySnippet = (await res.text().catch(() => '')).slice(0, 300);
    }
    netLogs.push({ status: res.status(), ct, url: res.url().slice(0, 120), bodySnippet });
  }
});

// Close Speaker settings drawer
const closeBtn = page.locator('.cdk-overlay-container button:has-text("close")').first();
if (await closeBtn.isVisible().catch(() => false)) {
  await closeBtn.click();
  await page.waitForTimeout(800);
} else {
  await page.keyboard.press('Escape').catch(() => {});
  await page.waitForTimeout(800);
}

// Check Style button -> Narration
const styleBtn = page.locator('button:has-text("Style")').first();
if (await styleBtn.isVisible().catch(() => false)) {
  await styleBtn.click();
  await page.waitForTimeout(600);
  const nar = page.getByText('Narration', { exact: true }).first();
  if (await nar.isVisible().catch(() => false)) {
    await nar.click();
    await page.waitForTimeout(500);
  } else {
    await page.keyboard.press('Escape').catch(() => {});
  }
}

// Confirm canary text is filled
const ta = page.locator('textarea[aria-label="Speech block text"]').first();
const curVal = await ta.inputValue();
if (!curVal.trim()) {
  await ta.fill("<breath> When people talk about what's slowing down artificial intelligence, <short pause> they almost always point at the same three suspects.");
  await page.waitForTimeout(500);
}
console.log('TEXT:', await ta.inputValue());

// Click Run
await page.locator('button:has-text("Run")').last().click({ timeout: 10000 });
console.log('RUN_CLICKED');

for (let i = 0; i < 6; i++) {
  await page.waitForTimeout(3000);
  const snap = await page.evaluate(() => ({
    audios: [...document.querySelectorAll('audio')].map(a => ({ src: (a.src || '').slice(0, 90), dur: a.duration })),
    alerts: [...document.querySelectorAll('[role="alert"], mat-snack-bar-container')].map(e => e.innerText.trim()).filter(Boolean),
    overlay: (document.querySelector('.cdk-overlay-container')?.innerText || '').slice(0, 400),
  }));
  if (snap.audios.length > 0 && snap.audios[0].src) {
    console.log('AUDIO_READY:', JSON.stringify(snap));
    break;
  }
  if (snap.alerts.length || snap.overlay.includes('paid') || snap.overlay.includes('API key') || snap.overlay.includes('denied') || snap.overlay.includes('error')) {
    console.log('BLOCK_OR_ERR:', JSON.stringify(snap));
    break;
  }
  console.log(`POLL_${i}:`, JSON.stringify(snap));
}
await page.screenshot({ path: 'C:\\Users\\Madhu Sanjay\\.gemini\\antigravity\\scratch\\YouTube_Audit\\Logs\\aistudio_canary_result.png', fullPage: false });
console.log('NET_LOGS:', JSON.stringify(netLogs, null, 2));
await browser.close();
