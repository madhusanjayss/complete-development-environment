import { createRequire } from 'node:module';
import fs from 'node:fs';
import path from 'node:path';
const require = createRequire(import.meta.url);
const { chromium } = require('C:\\Users\\Madhu Sanjay\\.gemini\\antigravity\\scratch\\gemini-autonomous-browser\\node_modules\\playwright-core');

const BASE = 'C:\\Users\\Madhu Sanjay\\.gemini\\antigravity\\scratch\\YouTube_Audit\\Channels\\Ch01_The_Bottleneck_Ledger\\Ep01_Invisible_Glass_Monopoly\\script_v3_sadaltager';
const OUT_DIR = path.join(BASE, 'audio_sadaltager_chunks');
fs.mkdirSync(OUT_DIR, { recursive: true });
const data = JSON.parse(fs.readFileSync(path.join(BASE, '03_sadaltager_long_chunks_1p5_to_3min.json'), 'utf8'));
const c1 = data.chunks[0];
console.log(`TARGET: ${c1.chunk_id} | ${c1.word_count} words (~${c1.est_minutes_at_148wpm} min)`);

const browser = await chromium.connectOverCDP('http://127.0.0.1:9222');
const page = browser.contexts()[0].pages().find(p => p.url().includes('aistudio.google.com'));

const netLogs = [];
const capturedAudio = [];
page.on('response', async res => {
  const ct = (res.headers()['content-type'] || '').toLowerCase();
  if (ct.startsWith('audio/') && res.status() === 200) {
    const buf = await res.body().catch(() => null);
    if (buf && buf.length > 20_000) {
      capturedAudio.push({ ct, buf, url: res.url().slice(0, 100) });
      console.log(`AUDIO_NET_CAPTURED ct=${ct} bytes=${buf.length}`);
    }
  } else if (res.url().includes('alkali') || res.url().includes('generate')) {
    let snip = '';
    if (res.status() >= 400) snip = (await res.text().catch(() => '')).slice(0, 260);
    netLogs.push({ status: res.status(), ct, url: res.url().slice(0, 110), snip });
  }
});

// 1. Open Create new dialog if needed
let ta = page.locator('textarea[aria-label="Speech block text"]').first();
if (!(await ta.isVisible().catch(() => false))) {
  await page.getByText('Create new dialog').first().click({ timeout: 10000 });
  await page.waitForTimeout(2500);
}

// 2. Select Speaker 1 -> Sadaltager
const spkBtn = page.locator('button:has-text("Speaker 1")').first();
if (!((await spkBtn.innerText().catch(() => '')).includes('Sadaltager'))) {
  await spkBtn.click({ timeout: 10000 });
  await page.waitForTimeout(1200);
  const sInput = page.locator('.cdk-overlay-container input[placeholder*="Search"], .cdk-overlay-container input[type="search"], .cdk-overlay-container input').first();
  if (await sInput.isVisible().catch(() => false)) {
    await sInput.fill('Sadaltager');
    await page.waitForTimeout(900);
  }
  await page.locator('.cdk-overlay-container').getByText('Sadaltager', { exact: false }).first().click({ timeout: 10000 });
  await page.waitForTimeout(600);
  const closeDrawer = page.locator('.cdk-overlay-container button:has-text("close")').first();
  if (await closeDrawer.isVisible().catch(() => false)) await closeDrawer.click();
  else await page.keyboard.press('Escape').catch(() => {});
  await page.waitForTimeout(600);
}

// 3. Set Style -> Narration
const styleBtn = page.locator('button:has-text("Style")').first();
if (await styleBtn.isVisible().catch(() => false)) {
  await styleBtn.click();
  await page.waitForTimeout(600);
  const nar = page.locator('.cdk-overlay-container').getByText('Narration', { exact: true }).first();
  if (await nar.isVisible().catch(() => false)) await nar.click();
  else await page.keyboard.press('Escape').catch(() => {});
  await page.waitForTimeout(500);
}

// 4. Fill Expression / check how Expression button behaves
const exprBtn = page.locator('button:has-text("Expression")').first();
if (await exprBtn.isVisible().catch(() => false)) {
  await exprBtn.click();
  await page.waitForTimeout(600);
  const overlayNow = await page.evaluate(() => (document.querySelector('.cdk-overlay-container')?.innerText || '').slice(0, 400));
  console.log('EXPR_UI:', overlayNow.replace(/\n+/g, ' | '));
  const eInput = page.locator('.cdk-overlay-container textarea, .cdk-overlay-container input[type="text"], textarea[placeholder*="expression" i]').first();
  if (await eInput.isVisible().catch(() => false)) {
    await eInput.fill(c1.combined_expression);
    await page.waitForTimeout(400);
    const apply = page.locator('.cdk-overlay-container button:has-text("Apply"), .cdk-overlay-container button:has-text("Save"), .cdk-overlay-container button:has-text("Done")').first();
    if (await apply.isVisible().catch(() => false)) await apply.click();
    else await page.keyboard.press('Escape').catch(() => {});
  } else {
    await page.keyboard.press('Escape').catch(() => {});
  }
  await page.waitForTimeout(400);
}

// 5. Fill full 303-word (~2.05 min) chunk text
await ta.fill(c1.combined_gemini_text, { timeout: 15000 });
await page.waitForTimeout(600);
console.log('FILLED_LEN:', (await ta.inputValue()).length);

// 6. Click Run
const priorAudios = await page.locator('audio').count();
await page.locator('button:has-text("Run")').last().click({ timeout: 10000 });
console.log('RUN_CLICKED');

let status = 'TIMEOUT';
for (let i = 0; i < 36; i++) {
  await page.waitForTimeout(3000);
  if (capturedAudio.length > 0) { status = 'AUDIO_NET'; break; }
  const snap = await page.evaluate((prev) => {
    const audios = [...document.querySelectorAll('audio')];
    const ready = audios.length > prev && audios.some(a => !!(a.currentSrc || a.src));
    const alerts = [...document.querySelectorAll('[role="alert"], mat-snack-bar-container')].map(e => e.innerText.trim()).filter(Boolean);
    const stopVis = [...document.querySelectorAll('button')].some(b => (b.innerText || '').includes('Stop'));
    return { ready, alerts, stopVis, audioCount: audios.length, srcs: audios.map(a => (a.currentSrc || a.src || '').slice(0, 60)) };
  }, priorAudios);
  if (snap.ready) { status = 'AUDIO_DOM'; console.log('DOM_AUDIO:', JSON.stringify(snap)); break; }
  if (snap.alerts.some(a => /permission denied|failed|error|quota/i.test(a))) {
    status = 'ERROR'; console.log('UI_ERR:', JSON.stringify(snap)); break;
  }
  if (i % 5 === 0) console.log(`POLL_${i}:`, JSON.stringify(snap));
}

await page.screenshot({ path: 'C:\\Users\\Madhu Sanjay\\.gemini\\antigravity\\scratch\\YouTube_Audit\\Logs\\real_chrome_chunk01_result.png', fullPage: false });

if (status === 'AUDIO_NET' || status === 'AUDIO_DOM') {
  const biggest = capturedAudio.sort((a, b) => b.buf.length - a.buf.length)[0];
  if (biggest) {
    const ext = biggest.ct.includes('wav') ? 'wav' : (biggest.ct.includes('mpeg') || biggest.ct.includes('mp3') ? 'mp3' : 'wav');
    const outPath = path.join(OUT_DIR, `chunk_01_sadaltager.${ext}`);
    fs.writeFileSync(outPath, biggest.buf);
    console.log(`SAVED_NET: ${outPath} (${biggest.buf.length} bytes)`);
  } else {
    const blobInfo = await page.evaluate(async () => {
      const a = [...document.querySelectorAll('audio')].reverse().find(x => x.currentSrc || x.src);
      const src = a.currentSrc || a.src;
      if (src.startsWith('data:')) {
        const [meta, b64] = src.split(',');
        return { meta, b64, dur: a.duration || null };
      }
      const r = await fetch(src);
      const ab = await r.arrayBuffer();
      const u = new Uint8Array(ab);
      let s = '';
      for (let i = 0; i < u.length; i += 0x8000) s += String.fromCharCode(...u.subarray(i, i + 0x8000));
      return { ct: r.headers.get('content-type') || '', b64: btoa(s), dur: a.duration || null };
    });
    const ext = (blobInfo.meta || blobInfo.ct || '').includes('mp3') ? 'mp3' : 'wav';
    const outPath = path.join(OUT_DIR, `chunk_01_sadaltager.${ext}`);
    const buf = Buffer.from(blobInfo.b64, 'base64');
    fs.writeFileSync(outPath, buf);
    console.log(`SAVED_DOM: ${outPath} (${buf.length} bytes, dur=${blobInfo.dur}s)`);
  }
}
console.log('FINAL_STATUS:', status);
console.log('NET_LOGS:', JSON.stringify(netLogs.slice(-6), null, 2));
await browser.close();
