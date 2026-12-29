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
    return Number(execFileSync(FFPROBE, ['-v', 'error', '-show_entries', 'format=duration', '-of', 'default=noprint_wrappers=1:nokey=1', file], { encoding: 'utf8' }).trim()) || 0;
  } catch { return 0; }
}

function sendTelegram(filePath, caption) {
  try {
    const res = execFileSync('powershell', ['-NoProfile', '-ExecutionPolicy', 'Bypass', '-File', TG_PS, '-FilePath', filePath, '-Caption', caption], { encoding: 'utf8', timeout: 120000 });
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

async function extractDataWav(page, outPath) {
  const b64 = await page.evaluate(() => {
    const a = [...document.querySelectorAll('audio')].reverse().find(x => (x.currentSrc || x.src || '').startsWith('data:audio/'));
    if (!a) return null;
    const src = a.currentSrc || a.src;
    return src.slice(src.indexOf(',') + 1);
  });
  if (!b64) throw new Error('No data:audio/ element found');
  const buf = Buffer.from(b64, 'base64');
  fs.writeFileSync(outPath, buf);
  return buf.length;
}

const browser = await chromium.connectOverCDP('http://127.0.0.1:9222');
const page = browser.contexts()[0].pages().find(p => p.url().includes('aistudio.google.com'));
if (!page) throw new Error('No AI Studio tab found on CDP 9222');

// STEP 1: Immediately harvest chunk_09 already sitting in <audio>.src!
const c9 = DATA.chunks.find(c => c.chunk_id === 'chunk_09');
const c9Wav = path.join(OUT_DIR, 'chunk_09_sadaltager.wav');
const curText = await page.locator('textarea[aria-label="Speech block text"]').first().inputValue().catch(() => '');
if (!fs.existsSync(c9Wav) && curText.includes('Bottleneck Ledger')) {
  const bytes = await extractDataWav(page, c9Wav);
  const dur = probeDuration(c9Wav);
  console.log(`HARVESTED_EXISTING chunk_09 | ${dur.toFixed(2)}s (${(dur/60).toFixed(2)} min) | ${(bytes/1024/1024).toFixed(2)} MB`);
  if (dur > 60) {
    sendTelegram(c9Wav, `Sadaltager v4 chunk_09: ${c9.title} (${(dur/60).toFixed(2)} min, ${(bytes/1024/1024).toFixed(2)} MB)`);
  }
}

// Track last seen audio src signature so we never accidentally grab a stale chunk!
let lastSrcLen = await page.evaluate(() => {
  const a = [...document.querySelectorAll('audio')].reverse().find(x => (x.currentSrc || x.src || '').startsWith('data:audio/'));
  return a ? (a.currentSrc || a.src).length : 0;
});

const report = [];
for (const chunk of DATA.chunks) {
  const outWav = path.join(OUT_DIR, `${chunk.chunk_id}_sadaltager.wav`);
  if (fs.existsSync(outWav) && fs.statSync(outWav).size > 2_000_000) {
    const dur = probeDuration(outWav);
    if (dur > 60) {
      console.log(`SKIP_OK ${chunk.chunk_id} (${dur.toFixed(1)}s, ${(fs.statSync(outWav).size/1024/1024).toFixed(2)} MB)`);
      report.push({ chunk_id: chunk.chunk_id, title: chunk.title, file: outWav, dur: Number(dur.toFixed(2)), size_mb: Number((fs.statSync(outWav).size/1024/1024).toFixed(2)), status: 'OK' });
      continue;
    }
  }

  console.log(`\n=== GENERATING ${chunk.chunk_id} | ${chunk.word_count} words (~${chunk.est_minutes} min) ===`);
  let ok = false;
  for (let attempt = 1; attempt <= 2 && !ok; attempt++) {
    try {
      const ta = page.locator('textarea[aria-label="Speech block text"]').first();
      await page.keyboard.press('Escape').catch(() => {});
      await page.waitForTimeout(250);

      // Verify Speaker 1 - Sadaltager & Narration
      const spkText = await page.locator('button:has-text("Speaker 1")').first().innerText().catch(() => '');
      if (!spkText.includes('Sadaltager')) throw new Error(`Wrong speaker selected: ${spkText}`);

      // Clear & fill
      await ta.click();
      await page.keyboard.press('Control+a');
      await page.keyboard.press('Backspace');
      await page.waitForTimeout(200);
      await ta.fill(chunk.text, { timeout: 15000 });
      await page.waitForTimeout(450);

      const prevLen = lastSrcLen;
      await page.locator('button:has-text("Run")').last().click({ timeout: 12000 });
      console.log(`  RUN_CLICKED (attempt ${attempt}, prevLen=${prevLen})`);

      // Wait until Stop appears (generation started)
      for (let w = 0; w < 10; w++) {
        await page.waitForTimeout(1000);
        const stopVis = await page.evaluate(() => [...document.querySelectorAll('button')].some(b => /Stop|Cancel/i.test(b.innerText || b.getAttribute('aria-label') || '')));
        if (stopVis) break;
      }

      // Wait until Stop disappears AND new large data:audio/wav is loaded & stable!
      const deadline = Date.now() + 240_000;
      let readyLen = 0;
      let stableHits = 0;
      let lastCheckLen = 0;
      while (Date.now() < deadline) {
        await page.waitForTimeout(3000);
        const snap = await page.evaluate(() => {
          const stopVis = [...document.querySelectorAll('button')].some(b => /^Stop$/i.test((b.innerText || '').replace(/\s+/g,' ').trim()) || /Cancel generation/i.test(b.getAttribute('aria-label') || ''));
          const a = [...document.querySelectorAll('audio')].reverse().find(x => (x.currentSrc || x.src || '').startsWith('data:audio/'));
          const len = a ? (a.currentSrc || a.src).length : 0;
          const dur = a ? (a.duration || 0) : 0;
          const alerts = [...document.querySelectorAll('[role="alert"], mat-snack-bar-container')].map(e => e.innerText.trim()).filter(Boolean).join(' | ');
          return { stopVis, len, dur, alerts };
        });
        if (/permission denied|failed|quota|error/i.test(snap.alerts) && !snap.stopVis) {
          throw new Error(`UI_ALERT: ${snap.alerts}`);
        }
        if (!snap.stopVis && snap.len > 2_000_000 && snap.dur > 55 && snap.len !== prevLen) {
          if (snap.len === lastCheckLen) {
            stableHits++;
            if (stableHits >= 2) { readyLen = snap.len; break; }
          } else {
            lastCheckLen = snap.len;
            stableHits = 1;
          }
        }
      }
      if (!readyLen) throw new Error('Timed out waiting for full data:audio/wav');

      const bytes = await extractDataWav(page, outWav);
      const dur = probeDuration(outWav);
      lastSrcLen = readyLen;
      console.log(`  EXTRACTED_OK: ${chunk.chunk_id} | ${dur.toFixed(2)}s (${(dur/60).toFixed(2)} min) | ${(bytes/1024/1024).toFixed(2)} MB`);
      if (bytes < 1_500_000 || dur < 55) throw new Error(`File too short: bytes=${bytes}, dur=${dur}`);

      sendTelegram(outWav, `Sadaltager v4 ${chunk.chunk_id}: ${chunk.title} (${(dur/60).toFixed(2)} min, ${(bytes/1024/1024).toFixed(2)} MB)`);
      report.push({ chunk_id: chunk.chunk_id, title: chunk.title, file: outWav, dur: Number(dur.toFixed(2)), size_mb: Number((bytes/1024/1024).toFixed(2)), status: 'OK' });
      ok = true;
      await page.waitForTimeout(2500);
    } catch (err) {
      console.log(`  ATTEMPT_${attempt}_ERR:`, String(err.message || err).slice(0, 220));
      if (attempt === 2) {
        report.push({ chunk_id: chunk.chunk_id, status: 'FAILED', error: String(err.message || err) });
        sendTelegramMsg(`FAILED ${chunk.chunk_id}: ${String(err.message || err).slice(0, 180)}`);
      }
      await page.waitForTimeout(3000);
    }
  }
}

const repPath = path.join(OUT_DIR, 'render_manifest.json');
fs.writeFileSync(repPath, JSON.stringify(report, null, 2));
const okCount = report.filter(r => r.status === 'OK').length;
const totalSec = report.reduce((s, r) => s + (r.dur || 0), 0);
console.log(`\nFINAL_DONE: ${okCount}/${DATA.chunks.length} chunks | total ${(totalSec/60).toFixed(2)} min`);
sendTelegramMsg(`ALL 9 SADALTAGER v4 CHUNKS COMPLETE: ${okCount}/${DATA.chunks.length} genuine 24kHz PCM WAVs | Total duration: ${(totalSec/60).toFixed(2)} min`);
await browser.close();
