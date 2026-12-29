import fs from 'node:fs';
import path from 'node:path';
import { execFileSync } from 'node:child_process';
import { createRequire } from 'node:module';

const require = createRequire(import.meta.url);
const { chromium } = require('C:\\Users\\Madhu Sanjay\\.gemini\\antigravity\\scratch\\gemini-autonomous-browser\\node_modules\\playwright-core');

const EP = 'C:\\Users\\Madhu Sanjay\\.gemini\\antigravity\\scratch\\YouTube_Audit\\Channels\\Ch01_The_Bottleneck_Ledger\\Ep01_Invisible_Glass_Monopoly';
const OUT_DIR = path.join(EP, 'assets', 'flow_images');
fs.mkdirSync(OUT_DIR, { recursive: true });

// Locate FFmpeg for lossless WebP->PNG conversion
const winGetPkgs = path.join(process.env.LOCALAPPDATA || '', 'Microsoft', 'WinGet', 'Packages');
let FFMPEG = null;
if (fs.existsSync(winGetPkgs)) {
  for (const d of fs.readdirSync(winGetPkgs)) {
    if (d.startsWith('Gyan.FFmpeg')) {
      const sub = path.join(winGetPkgs, d);
      const inner = fs.readdirSync(sub).find((x) => x.startsWith('ffmpeg-'));
      if (inner) {
        const cand = path.join(sub, inner, 'bin', 'ffmpeg.exe');
        if (fs.existsSync(cand)) { FFMPEG = cand; break; }
      }
    }
  }
}

const PROMPTS = [
  { key: 'flow_02_glass_macro', prompt: 'Ultra-crisp editorial studio macro photograph on dark slate: three distinct engineered glass objects side by side — shimmering translucent woven fiberglass cloth, a crystal-clear cylindrical silica glass rod, and a delicate coiled glowing hollow optical fiber, deep navy shadows with warm amber and ice-cyan rim lighting, 16:9 widescreen, strictly no text, no words, no logos, no watermarks' },
  { key: 'flow_03_fukushima_mill', prompt: 'Atmospheric cinematic documentary photograph of a historic early 20th century Japanese brick and timber industrial textile and glass-fiber factory nestled in misty Fukushima mountains at twilight, warm amber light glowing from tall factory windows against deep slate navy sky, photoreal architectural film grain, 16:9 widescreen, strictly no text, no words, no logos, no watermarks' },
  { key: 'flow_04_glass_loom', prompt: 'Extreme macro documentary photograph of an ultra-precision modern industrial weaving loom spinning hundreds of shimmering translucent fiberglass threads into delicate silver-white cloth, illuminated by a single warm amber-copper side light against deep dark slate shadows, photoreal shallow depth of field, 16:9 widescreen, strictly no text, no words, no logos, no watermarks' },
  { key: 'flow_05_gpu_thermal', prompt: 'Dramatic dark studio macro photograph of a massive monolithic black silicon AI GPU processor package on a dark circuit board undergoing extreme thermal testing, subtle glowing amber-orange heat shimmer radiating along micro-edges, deep navy background, high-tech documentary lighting, 16:9 widescreen, strictly no text, no words, no logos, no watermarks' },
  { key: 'flow_06_substrate_cross', prompt: 'Photorealistic architectural macro cutaway cross-section of an advanced semiconductor multi-chip substrate: stacked dark silicon dies over gleaming layered copper circuit planes reinforced inside by a luminous translucent amber-gold woven fiberglass cloth mesh skeleton, deep slate navy backdrop, cyan accent light, 16:9 widescreen, strictly no text, no words, no logos, no watermarks' },
  { key: 'flow_07_glass_furnace', prompt: 'Cinematic industrial documentary photograph looking into a high-temperature molten specialty glass furnace inside an ultra-clean Japanese materials science factory, glowing incandescent amber-gold glass flowing down precision channels against cool dark steel and slate blue machinery, dramatic lighting, 16:9 widescreen, strictly no text, no words, no logos, no watermarks' },
  { key: 'flow_08_silicon_fab', prompt: 'Ultra-clean modern semiconductor advanced packaging cleanroom interior, sleek white and dark-steel robotic arms carefully transferring large dark multi-chip silicon wafer substrates under moody cyan and warm amber overhead precision lighting, photoreal wide documentary shot, 16:9 widescreen, strictly no text, no words, no logos, no watermarks' },
  { key: 'flow_09_cluster_fabric', prompt: 'Epic elevated wide-angle documentary photograph inside a massive hyperscale AI supercomputer hall, endless symmetrical rows of dark server racks linked overhead by glowing dense streams of ice-cyan and warm amber optical fiber cable trays forming an interconnected web, dark slate navy mood, 16:9 widescreen, strictly no text, no words, no logos, no watermarks' },
  { key: 'flow_10_ovd_tower', prompt: 'Monumental vertical interior documentary photograph of a multi-story optical fiber draw tower in a dark high-tech cleanroom: a thick crystal-clear silica glass preform rod glowing incandescent white-amber inside a cylindrical furnace tapering into a razor-thin luminous cyan strand descending straight down, 16:9 widescreen, strictly no text, no words, no logos, no watermarks' },
  { key: 'flow_11_corning_spools', prompt: 'Dramatic architectural documentary photograph inside a vast modern industrial cable manufacturing hall lined with towering precision spools of sleek dark optical fiber cable, warm copper-amber industrial skylights and cool cyan floor reflections, deep slate shadows, photoreal 16:9 widescreen, strictly no text, no words, no logos, no watermarks' },
  { key: 'flow_12_silica_laser', prompt: 'Crisp dark physics laboratory macro photograph of a brilliant ice-cyan laser beam traveling straight through a solid crystal-clear fused silica glass cylinder rod, revealing delicate microscopic light-scattering glow along its beam path, dark navy bench and moody rim light, 16:9 widescreen, strictly no text, no words, no logos, no watermarks' },
  { key: 'flow_13_dnanf_macro', prompt: 'Extreme scientific electron-microscope-inspired photoreal macro cross-section of a hollow-core optical fiber: a crisp dark glass outer circle enclosing five delicate symmetric nested double-loop emerald-cyan glass capillary petals arranged like a flower around a pure empty dark hollow air core containing a concentrated luminous cyan-white light beam, dark slate background, 16:9 widescreen, strictly no text, no words, no logos, no watermarks' },
  { key: 'flow_14_ledger_trio', prompt: 'Minimalist high-contrast editorial still life photograph on dark wet black slate: a neatly folded glowing translucent woven glass-cloth swatch, a small sparkling optical silica cylinder rod, and a coiled luminous hollow fiber ring arranged cleanly in a balanced row under warm amber and cool cyan studio lights, 16:9 widescreen, strictly no text, no words, no logos, no watermarks' },
  { key: 'flow_15_transformer', prompt: 'Moody cinematic twilight documentary photograph of a colossal industrial high-voltage electrical power grid transformer substation with massive steel radiators, copper windings glint, and ceramic insulators silhouetted against a deep slate navy dusk sky with warm amber sodium lights, 16:9 widescreen, strictly no text, no words, no logos, no watermarks' },
  { key: 'flow_thumb_bg', prompt: 'High-impact dramatic dark editorial photograph with wide empty pure dark slate navy negative space on the left half for future title overlay; on the right half sits a monumental monolithic black-and-copper AI microchip floating gracefully above a luminous glowing molten-amber sheet of woven translucent fiberglass cloth with bright ice-cyan edge highlights, photoreal ultra-sharp 16:9 widescreen, strictly no text, no words, no letters, no logos, no watermarks' }
];

async function downloadImgToPng(page, src, outPng) {
  const b64 = await page.evaluate(async (url) => {
    const r = await fetch(url, { credentials: 'include' });
    if (!r.ok) throw new Error('HTTP ' + r.status);
    const buf = new Uint8Array(await r.arrayBuffer());
    let bin = '';
    for (let i = 0; i < buf.length; i += 0x8000) {
      bin += String.fromCharCode(...buf.subarray(i, i + 0x8000));
    }
    return { ct: r.headers.get('content-type') || '', b64: btoa(bin) };
  }, src);
  const rawBuf = Buffer.from(b64.b64, 'base64');
  const tmpPath = outPng.replace(/\.png$/i, b64.ct.includes('png') ? '.tmp.png' : '.tmp.webp');
  fs.writeFileSync(tmpPath, rawBuf);
  if (FFMPEG && !b64.ct.includes('png')) {
    execFileSync(FFMPEG, ['-y', '-v', 'error', '-i', tmpPath, outPng]);
    fs.unlinkSync(tmpPath);
  } else {
    fs.renameSync(tmpPath, outPng);
  }
  return fs.statSync(outPng).size;
}

async function getFlowImgs(page) {
  return page.evaluate(() =>
    Array.from(document.querySelectorAll('img'))
      .filter((i) => i.naturalWidth >= 800 && (i.currentSrc || i.src).includes('flow.google.com/asb/'))
      .map((i) => ({ src: i.currentSrc || i.src, w: i.naturalWidth, h: i.naturalHeight }))
  );
}

const browser = await chromium.connectOverCDP('http://127.0.0.1:9223');
const page = browser.contexts()[0].pages().find((p) => p.url().includes('flow.google.com'));
if (!page) throw new Error('Google Flow page not open!');

console.log('Connected to Flow:', page.url(), '| FFmpeg:', FFMPEG || 'none');

// Save already-generated image #1
const initialImgs = await getFlowImgs(page);
const seen = new Set(initialImgs.map((x) => x.src));
if (initialImgs.length >= 1) {
  const f1 = path.join(OUT_DIR, 'flow_01_datacenter.png');
  if (!fs.existsSync(f1)) {
    const sz = await downloadImgToPng(page, initialImgs[0].src, f1);
    console.log(`[SAVED] flow_01_datacenter.png (${initialImgs[0].w}x${initialImgs[0].h}, ${(sz/1024).toFixed(1)} KB)`);
  }
}

for (const item of PROMPTS) {
  const outPng = path.join(OUT_DIR, `${item.key}.png`);
  if (fs.existsSync(outPng) && fs.statSync(outPng).size > 50000) {
    console.log(`[SKIP] ${item.key}.png already exists`);
    continue;
  }

  let ok = false;
  for (let attempt = 1; attempt <= 2 && !ok; attempt++) {
    try {
      const box = page.locator('[role="textbox"][aria-label*="What\'s next" i], [role="textbox"]').last();
      await box.waitFor({ state: 'visible', timeout: 15000 });
      await box.click();
      await page.keyboard.press('Control+A');
      await page.keyboard.press('Backspace');
      await page.keyboard.insertText(
        `Generate a new 16:9 widescreen image (ignore previous subject completely): ${item.prompt}`
      );
      await page.waitForTimeout(600);
      const sendBtn = page.locator('button[aria-label*="Start generation" i], button[aria-label*="Send" i], button:has-text("arrow_forward")').last();
      await sendBtn.click();
      console.log(`[SUBMITTED] ${item.key} (attempt ${attempt})...`);

      // Wait up to 90s for at least 1 NEW >=800px image URL to appear
      let newImgs = [];
      for (let t = 0; t < 30; t++) {
        await page.waitForTimeout(3000);
        const cur = await getFlowImgs(page);
        newImgs = cur.filter((x) => !seen.has(x.src));
        if (newImgs.length > 0) {
          // Give 2 more seconds so both tiles settle if 2x output
          await page.waitForTimeout(2000);
          const cur2 = await getFlowImgs(page);
          newImgs = cur2.filter((x) => !seen.has(x.src));
          cur2.forEach((x) => seen.add(x.src));
          break;
        }
      }
      if (!newImgs.length) throw new Error('Timed out waiting for new Flow image tile');
      const sz = await downloadImgToPng(page, newImgs[0].src, outPng);
      console.log(`[SAVED] ${item.key}.png (${newImgs[0].w}x${newImgs[0].h}, ${(sz/1024).toFixed(1)} KB) | batch tiles: ${newImgs.length}`);
      ok = true;
    } catch (err) {
      console.log(`[WARN] ${item.key} attempt ${attempt}: ${err.message}`);
      await page.waitForTimeout(3000);
    }
  }
}

const savedFiles = fs.readdirSync(OUT_DIR).filter((f) => f.endsWith('.png'));
console.log(`=== FLOW BATCH DONE: ${savedFiles.length} / 16 PNG images saved ===`);
await browser.close();
