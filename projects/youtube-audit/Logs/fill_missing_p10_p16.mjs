import { createRequire } from 'node:module';
import fs from 'node:fs';
import path from 'node:path';
const require = createRequire(import.meta.url);
const { chromium } = require('C:\\Users\\Madhu Sanjay\\.gemini\\antigravity\\scratch\\gemini-autonomous-browser\\node_modules\\playwright-core');

const RAW_DIR = 'C:\\Users\\Madhu Sanjay\\.gemini\\antigravity\\scratch\\YouTube_Audit\\Channels\\Ch01_The_Bottleneck_Ledger\\Ep01_Invisible_Glass_Monopoly\\chunk_01_video\\images_raw';
const META_PATH = path.join(RAW_DIR, 'manifest.json');
let manifest = JSON.parse(fs.readFileSync(META_PATH, 'utf8'));
const seen = new Set(manifest.seenUrls);

const MISSING = [
  [10, "Minimalist museum-dark studio macro shot of a single crystal-clear strand of ultra-pure engineered silica glass suspended in dramatic spotlight beam, black background, photorealistic, no text"],
  [11, "Macro shot of translucent woven fiberglass fabric glowing softly under cold cyan and warm copper studio lighting, razor-sharp weave texture, shallow depth of field, no text"],
  [12, "Dramatic moody macro of an ultra-thin glass sheet resting across a dark silicon wafer reflecting gold circuit traces, stark minimalist cinema lighting, no text"],
  [13, "Atmospheric historical-toned cinematography of early 1920s Japanese wooden silk-spinning looms inside a misty Fukushima Prefecture factory, warm golden morning shafts of light, photorealistic, no text"],
  [14, "Close-up macro of delicate silken glass filaments pulling cleanly across brushed steel tension rollers inside a modern precision Japanese industrial weaving mill, crisp highlights, no text"],
  [15, "Overhead symmetrical shot of fine snow-white woven silica-alumina T-glass cloth unrolling perfectly flat across illuminated quality-inspection light table in a cleanroom, photorealistic, no text"],
  [16, "Incandescent molten high-purity silica glass glowing orange inside a continuous-melt semiconductor specialty furnace in northern Japan, dramatic heat shimmer, 35mm cinema still, no text"],
];

const browser = await chromium.connectOverCDP('http://127.0.0.1:9222');
const p = browser.contexts()[0].pages().find(x => x.url().includes('flow.google.com'));

const harvestNew = async (promptIdx, promptText) => {
  const imgs = await p.evaluate(() => {
    const out = []; const uniq = new Set();
    for (const i of document.querySelectorAll('img')) {
      const src = i.currentSrc || i.src || '';
      if (i.naturalWidth >= 400 && src.includes('/asb/') && !uniq.has(src)) { uniq.add(src); out.push({ w: i.naturalWidth, h: i.naturalHeight, src }); }
    }
    return out;
  });
  let added = 0;
  for (const im of imgs) {
    if (seen.has(im.src)) continue;
    const b64 = await p.evaluate(async (url) => {
      const r = await fetch(url); if (!r.ok) return null;
      const ab = await r.arrayBuffer(); const u = new Uint8Array(ab);
      let s = ''; for (let j = 0; j < u.length; j += 0x8000) s += String.fromCharCode(...u.subarray(j, j + 0x8000));
      return { ct: r.headers.get('content-type') || 'image/webp', b64: btoa(s) };
    }, im.src).catch(() => null);
    if (!b64 || !b64.b64) continue;
    const buf = Buffer.from(b64.b64, 'base64'); if (buf.length < 25_000) continue;
    const ext = b64.ct.includes('png') ? 'png' : (b64.ct.includes('jpeg') ? 'jpg' : 'webp');
    const idxNum = manifest.items.length + 1;
    // Save with semantic prompt order key so video beats line up cleanly!
    const fname = `c01_p${String(promptIdx).padStart(2,'0')}_${String(idxNum).padStart(3,'0')}.${ext}`;
    fs.writeFileSync(path.join(RAW_DIR, fname), buf);
    seen.add(im.src); manifest.seenUrls.push(im.src);
    manifest.items.push({ index: idxNum, file: fname, promptIdx, w: im.w, h: im.h, bytes: buf.length, ext, src: im.src, prompt: promptText });
    added++;
  }
  fs.writeFileSync(META_PATH, JSON.stringify(manifest, null, 2));
  return added;
};

// First sweep for any already-rendered images
const swept = await harvestNew(0, 'swept existing');
console.log(`SWEPT_EXISTING: +${swept} | TOTAL=${manifest.items.length}`);

for (const [pidx, ptxt] of MISSING) {
  if (manifest.items.filter(x => x.promptIdx === pidx).length >= 3) continue;
  console.log(`[RETRY P${pidx}] ${ptxt.slice(0, 68)}...`);
  const input = p.locator('[contenteditable="true"]').first();
  await input.click({ timeout: 8000 });
  await p.keyboard.press('Control+a');
  await p.keyboard.press('Backspace');
  await p.waitForTimeout(150);
  await p.keyboard.insertText(`Generate 4 distinct widescreen 16:9 images: ${ptxt}`);
  await p.waitForTimeout(300);
  await p.locator('button:has-text("arrow_forward")').last().click({ timeout: 8000 });
  const deadline = Date.now() + 90_000;
  let got = 0; let idle = 0;
  await p.waitForTimeout(8000);
  while (Date.now() < deadline) {
    await p.waitForTimeout(4000);
    got += await harvestNew(pidx, ptxt);
    const busy = await p.evaluate(() => {
      const stop = [...document.querySelectorAll('button')].some(b => /stop|cancel/i.test(b.innerText || b.getAttribute('aria-label') || ''));
      return stop || /\b\d{1,2}%/.test(document.body.innerText);
    });
    if (got >= 4 && !busy) break;
    if (!busy && got > 0) { idle++; if (idle >= 2) break; }
    else if (!busy) { idle++; if (idle >= 5) break; }
    else idle = 0;
  }
  console.log(`  GOT +${got} | TOTAL=${manifest.items.length}`);
}
console.log(`FINAL_UNIQUE_IMAGES=${manifest.items.length}`);
await browser.close();
