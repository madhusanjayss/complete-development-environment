import fs from 'node:fs';
import { createRequire } from 'node:module';
const require = createRequire(import.meta.url);
const { chromium } = require('C:\\\\Users\\\\Madhu Sanjay\\\\.gemini\\\\antigravity\\\\scratch\\\\gemini-autonomous-browser\\\\node_modules\\\\playwright-core');
const browser = await chromium.connectOverCDP('http://127.0.0.1:9223');
const page = browser.contexts()[0].pages().find(p => p.url().includes('aistudio.google.com'));

// Pick Charon from open Masculine list
const inp = page.locator('.cdk-overlay-pane input[aria-label="Search voices"]').first();
if (await inp.isVisible().catch(()=>false)) {
  await inp.fill('Charon');
  await page.waitForTimeout(800);
}
await page.locator('.cdk-overlay-pane >> text=Charon').first().click();
await page.waitForTimeout(1000);
// Close drawer
const closeBtn = page.locator('.cdk-overlay-pane button[aria-label="Close panel"]').first();
if (await closeBtn.isVisible().catch(()=>false)) await closeBtn.click();
await page.waitForTimeout(600);

// Type 1 short test sentence into Speech block text
const ta = page.locator('textarea[aria-label="Speech block text"]').first();
await ta.fill('Have you ever wondered why some of the most important discoveries in human history happened completely by accident?');
await page.waitForTimeout(400);

// Intercept audio responses or downloads
const audioHits = [];
page.on('response', async (res) => {
  const ct = res.headers()['content-type'] || '';
  if (ct.includes('audio') || res.url().includes('GenerateContent') || res.url().includes('generate')) {
    audioHits.push({ url: res.url().slice(0, 120), status: res.status(), ct });
  }
});

// Click Run
await page.locator('button:has-text("Run")').last().click();
console.log('Clicked Run, waiting up to 35s...');
for (let i = 0; i < 12; i++) {
  await page.waitForTimeout(3000);
  const st = await page.evaluate(() => {
    const audios = Array.from(document.querySelectorAll('audio')).map(a => ({ src: (a.currentSrc||a.src||'').slice(0,120), dur: a.duration, ready: a.readyState }));
    const btns = Array.from(document.querySelectorAll('button')).map(b => (b.getAttribute('aria-label')||b.textContent||'').replace(/\s+/g,' ').trim()).filter(t => /download|stop|cancel|wav|export/i.test(t));
    const alerts = Array.from(document.querySelectorAll('[role="alert"], .error, mat-snack-bar-container')).map(e => e.innerText.trim()).filter(Boolean);
    const dlg = Array.from(document.querySelectorAll('[role="dialog"]')).map(d => d.innerText.trim().slice(0, 300));
    return { audios, btns, alerts, dlg, speaker: document.querySelector('button.voice-chip')?.innerText?.replace(/\s+/g,' ').trim() };
  });
  if (st.audios.length > 0 || st.alerts.length > 0 || st.dlg.length > 0) {
    console.log('POLL ' + i + ':', JSON.stringify(st, null, 2));
    if (st.audios.length > 0 && st.audios[0].ready >= 1) break;
    if (st.alerts.length > 0 || st.dlg.length > 0) break;
  }
}
console.log('Network hits:', JSON.stringify(audioHits.slice(0, 10), null, 2));
await page.screenshot({ path: 'C:\\\\Users\\\\Madhu Sanjay\\\\.gemini\\\\antigravity\\\\scratch\\\\YouTube_Audit\\\\Logs\\\\aistudio_tts_after_run.png' });
await browser.close();
