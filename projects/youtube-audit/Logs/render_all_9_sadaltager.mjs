import { createRequire } from 'node:module';
import { execFileSync } from 'node:child_process';
import fs from 'node:fs';
import path from 'node:path';
const require = createRequire(import.meta.url);
const { chromium } = require('C:\\Users\\Madhu Sanjay\\.gemini\\antigravity\\scratch\\gemini-autonomous-browser\\node_modules\\playwright-core');

const BASE = 'C:\\Users\\Madhu Sanjay\\.gemini\\antigravity\\scratch\\YouTube_Audit\\Channels\\Ch01_The_Bottleneck_Ledger\\Ep01_Invisible_Glass_Monopoly\\script_v3_sadaltager';
const OUT_DIR = path.join(BASE, 'audio_sadaltager_v4');
fs.mkdirSync(OUT_DIR, { recursive: true });
const DATA = JSON.parse(fs.readFileSync(path.join(BASE, '04_ep01_ultra_expressive_sadaltager_chunks.json'), 'utf8'));
const TG_PS = 'C:\\Users\\Madhu Sanjay\\.gemini\\antigravity\\scratch\\YouTube_Audit\\Logs\\send_tg_safe.ps1';

// Find ffprobe
let FFPROBE = 'ffprobe';
const winget = path.join(process.env.LOCALAPPDATA || '', 'Microsoft', 'WinGet', 'Packages');
if (fs.existsSync(winget)) {
  for (const d of fs.readdirSync(winget)) {
    if (d.startsWith('Gyan.FFmpeg')) {
      const sub = path.join(winget, d);
      for (const inner of fs.readdirSync(sub)) {
        const cand = path.join(sub, inner, 'bin', 'ffprobe.exe');
        if (fs.existsSync(cand)) FFPROBE = cand;
      }
    }
  }
}

function probeDuration(file) {
  try {
    const out = execFileSync(FFPROBE, ['-v', 'error', '-show_entries', 'format=duration', '-of', 'default=noprint_wrappers=1:nokey=1', file], { encoding: 'utf8' }).trim();
    return Number(out) || 0;
  } catch { return 0; }
}

function sendTelegram(filePath, caption) {
  try {
    const res = execFileSync('powershell', ['-NoProfile', '-ExecutionPolicy', 'Bypass', '-File', TG_PS, '-FilePath', filePath, '-Caption', caption], { encoding: 'utf8', timeout: 90000 });
    console.log('  TG:', res.trim());
  } catch (e) {
    console.log('  TG_ERR:', String(e.message || e).slice(0, 200));
  }
}

function sendTelegramMsg(msg) {
  try {
    const res = execFileSync('powershell', ['-NoProfile', '-ExecutionPolicy', 'Bypass', '-File', TG_PS, '-Message', msg], { encoding: 'utf8', timeout: 30000 });
    console.log('  TG_MSG:', res.trim());
  } catch {}
}

const browser = await chromium.connectOverCDP('http://127.0.0.1:9222');
const page = browser.contexts()[0].pages().find(p => p.url().includes('aistudio.google.com'));
if (!page) throw new Error('No AI Studio tab found on CDP 9222');

const report = [];

for (const chunk of DATA.chunks) {
  const outWav = path.join(OUT_DIR, `${chunk.chunk_id}_sadaltager.wav`);
  if (fs.existsSync(outWav) && fs.statSync(outWav).size > 2_000_000) {
    const dur = probeDuration(outWav);
    if (dur > 60) {
      console.log(`SKIP_EXISTING ${chunk.chunk_id} (${dur.toFixed(1)}s)`);
      report.push({ chunk_id: chunk.chunk_id, file: outWav, dur, status: 'EXISTING' });
      continue;
    }
  }

  console.log(`\n=== GENERATING ${chunk.chunk_id} | ${chunk.word_count} words (~${chunk.est_minutes} min) ===`);
  let ok = false;
  for (let attempt = 1; attempt <= 2 && !ok; attempt++) {
    try {
      // Ensure editor open
      let ta = page.locator('textarea[aria-label="Speech block text"]').first();
      if (!(await ta.isVisible().catch(() => false))) {
        await page.getByText('Create new dialog').first().click({ timeout: 10000 });
        await page.waitForTimeout(2000);
      }
      // Close any stray overlays
      await page.keyboard.press('Escape').catch(() => {});
      await page.waitForTimeout(300);

      // Verify Speaker 1 - Sadaltager
      const spkBtn = page.locator('button:has-text("Speaker 1")').first();
      if (!((await spkBtn.innerText().catch(() => '')).includes('Sadaltager'))) {
        await spkBtn.click({ timeout: 10000 });
        await page.waitForTimeout(900);
        const sIn = page.locator('.cdk-overlay-container input').first();
        if (await sIn.isVisible().catch(() => false)) { await sIn.fill('Sadaltager'); await page.waitForTimeout(700); }
        await page.locator('.cdk-overlay-container').getByText('Sadaltager', { exact: false }).first().click({ timeout: 10000 });
        await page.waitForTimeout(500);
        const closeD = page.locator('.cdk-overlay-container button:has-text("close")').first();
        if (await closeD.isVisible().catch(() => false)) await closeD.click();
        else await page.keyboard.press('Escape').catch(() => {});
        await page.waitForTimeout(400);
      }

      // Verify Narration style
      const narBtn = page.locator('button:has-text("Narration")').first();
      if (!(await narBtn.isVisible().catch(() => false))) {
        const sBtn = page.locator('button:has-text("Style"), button:has-text("Friendly"), button:has-text("Podcast"), button:has-text("Whisper"), button:has-text("Promote")').first();
        if (await sBtn.isVisible().catch(() => false)) {
          await sBtn.click();
          await page.waitForTimeout(500);
          await page.locator('.cdk-overlay-container').getByText('Narration', { exact: true }).first().click({ timeout: 6000 });
          await page.waitForTimeout(400);
        }
      }

      // Capture previous duration readout text so we detect fresh render
      const prevPlayerText = await page.evaluate(() => {
        const dl = document.querySelector('button[aria-label="Download"]');
        return dl ? (dl.parentElement?.innerText || '').trim() : '';
      });

      // Clear & fill textarea cleanly
      await ta.click();
      await page.keyboard.press('Control+a');
      await page.keyboard.press('Backspace');
      await page.waitForTimeout(200);
      await ta.fill(chunk.text, { timeout: 15000 });
      await page.waitForTimeout(500);

      // Click Run (wait if still stopping)
      await page.locator('button:has-text("Run")').last().click({ timeout: 12000 });
      console.log(`  RUN_CLICKED (attempt ${attempt})`);

      // Phase A: wait for generation to START (Stop visible or wait 6s)
      let sawStop = false;
      for (let w = 0; w < 10; w++) {
        await page.waitForTimeout(1000);
        const stopVis = await page.evaluate(() => [...document.querySelectorAll('button')].some(b => /Stop|Cancel/i.test(b.innerText || b.getAttribute('aria-label') || '')));
        if (stopVis) { sawStop = true; break; }
        const err = await page.evaluate(() => [...document.querySelectorAll('[role="alert"], mat-snack-bar-container')].map(e => e.innerText.trim()).filter(Boolean).join(' | '));
        if (/permission denied|error|failed|quota/i.test(err)) throw new Error(`UI_ALERT: ${err}`);
      }
      console.log(`  STARTED sawStop=${sawStop}`);

      // Phase B: wait up to 4.5 min for Stop to DISAPPEAR and Download button to appear!
      const deadline = Date.now() + 270_000;
      let ready = false;
      while (Date.now() < deadline) {
        await page.waitForTimeout(3000);
        const snap = await page.evaluate(() => {
          const stopVis = [...document.querySelectorAll('button')].some(b => /^Stop$/i.test((b.innerText || '').replace(/\s+/g,' ').trim()) || /Cancel generation/i.test(b.getAttribute('aria-label') || ''));
          const dl = document.querySelector('button[aria-label="Download"]');
          const dlVis = !!(dl && dl.offsetParent !== null && !dl.disabled);
          const alerts = [...document.querySelectorAll('[role="alert"], mat-snack-bar-container')].map(e => e.innerText.trim()).filter(Boolean).join(' | ');
          return { stopVis, dlVis, alerts };
        });
        if (/permission denied|failed|quota|error/i.test(snap.alerts) && !snap.stopVis) {
          throw new Error(`UI_ALERT: ${snap.alerts}`);
        }
        if (!snap.stopVis && snap.dlVis) {
          ready = true;
          break;
        }
      }
      if (!ready) throw new Error('Timed out waiting for Download button');
      await page.waitForTimeout(1500);

      // Click Download & save WAV
      const dlBtn = page.locator('button[aria-label="Download"]').first();
      const [download] = await Promise.all([
        page.waitForEvent('download', { timeout: 25000 }),
        dlBtn.click()
      ]);
      await download.saveAs(outWav);
      const size = fs.statSync(outWav).size;
      const dur = probeDuration(outWav);
      console.log(`  DOWNLOADED: ${chunk.chunk_id} | ${dur.toFixed(2)}s (${(dur/60).toFixed(2)} min) | ${(size/1024/1024).toFixed(2)} MB`);
      if (size < 500_000 || dur < 45) {
        throw new Error(`Downloaded file too short: size=${size} dur=${dur}s`);
      }

      // Immediately deliver to Telegram!
      sendTelegram(outWav, `Sadaltager v4 ${chunk.chunk_id}: ${chunk.title} (${(dur/60).toFixed(2)} min, ${(size/1024/1024).toFixed(2)} MB)`);
      report.push({ chunk_id: chunk.chunk_id, title: chunk.title, file: outWav, dur: Number(dur.toFixed(2)), size_mb: Number((size/1024/1024).toFixed(2)), status: 'OK' });
      ok = true;
      await page.waitForTimeout(3500);
    } catch (err) {
      console.log(`  ATTEMPT_${attempt}_ERR:`, String(err.message || err).slice(0, 250));
      if (attempt === 2) {
        report.push({ chunk_id: chunk.chunk_id, status: 'FAILED', error: String(err.message || err) });
        sendTelegramMsg(`FAILED ${chunk.chunk_id}: ${String(err.message || err).slice(0, 200)}`);
      }
      await page.waitForTimeout(4000);
    }
  }
}

const repPath = path.join(OUT_DIR, 'render_manifest.json');
fs.writeFileSync(repPath, JSON.stringify(report, null, 2));
const okCount = report.filter(r => r.status === 'OK' || r.status === 'EXISTING').length;
const totalSec = report.reduce((s, r) => s + (r.dur || 0), 0);
console.log(`\nDONE: ${okCount}/${DATA.chunks.length} chunks | total ${(totalSec/60).toFixed(2)} min`);
sendTelegramMsg(`ALL CHUNKS COMPLETE: ${okCount}/${DATA.chunks.length} genuine Sadaltager v4 WAVs | Total duration: ${(totalSec/60).toFixed(2)} min`);
await browser.close();
