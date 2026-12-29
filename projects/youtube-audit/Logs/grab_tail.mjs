import fs from 'node:fs';
import { execFileSync } from 'node:child_process';
import { createRequire } from 'node:module';
const require = createRequire(import.meta.url);
const { chromium } = require('C:\\\\Users\\\\Madhu Sanjay\\\\.gemini\\\\antigravity\\\\scratch\\\\gemini-autonomous-browser\\\\node_modules\\\\playwright-core');
const outDir = 'C:\\\\Users\\\\Madhu Sanjay\\\\.gemini\\\\antigravity\\\\scratch\\\\YouTube_Audit\\\\Channels\\\\Ch01_The_Bottleneck_Ledger\\\\Ep01_Invisible_Glass_Monopoly\\\\assets\\\\flow_images';
const winGetPkgs = process.env.LOCALAPPDATA + '\\\\Microsoft\\\\WinGet\\\\Packages';
let ff = null;
for (const d of fs.readdirSync(winGetPkgs)) {
  if (d.startsWith('Gyan.FFmpeg')) {
    const inner = fs.readdirSync(winGetPkgs + '\\\\' + d).find(x => x.startsWith('ffmpeg-'));
    if (inner) ff = winGetPkgs + '\\\\' + d + '\\\\' + inner + '\\\\bin\\\\ffmpeg.exe';
  }
}
const browser = await chromium.connectOverCDP('http://127.0.0.1:9223');
const page = browser.contexts()[0].pages().find(p => p.url().includes('flow.google.com'));
const imgs = await page.evaluate(() =>
  Array.from(document.querySelectorAll('img'))
    .filter(i => i.naturalWidth >= 800 && (i.currentSrc || i.src).includes('flow.google.com/asb/'))
    .map(i => ({ src: i.currentSrc || i.src, w: i.naturalWidth, h: i.naturalHeight }))
);
console.log('Total >=800px Flow tiles on page:', imgs.length);
// Save last 2 tiles (newest!)
for (let k = Math.max(0, imgs.length - 2); k < imgs.length; k++) {
  const b64 = await page.evaluate(async (url) => {
    const r = await fetch(url, { credentials: 'include' });
    const buf = new Uint8Array(await r.arrayBuffer());
    let bin = '';
    for (let i = 0; i < buf.length; i += 0x8000) bin += String.fromCharCode(...buf.subarray(i, i + 0x8000));
    return { ct: r.headers.get('content-type') || '', b64: btoa(bin) };
  }, imgs[k].src);
  const tmp = outDir + '\\\\_tail_' + k + '.webp';
  const out = outDir + '\\\\flow_thumb_real_' + k + '.png';
  fs.writeFileSync(tmp, Buffer.from(b64.b64, 'base64'));
  execFileSync(ff, ['-y', '-v', 'error', '-i', tmp, out]);
  fs.unlinkSync(tmp);
  console.log('Saved', out, fs.statSync(out).size);
}
await browser.close();
