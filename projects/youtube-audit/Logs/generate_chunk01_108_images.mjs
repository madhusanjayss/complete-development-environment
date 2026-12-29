import { createRequire } from 'node:module';
import fs from 'node:fs';
import path from 'node:path';
const require = createRequire(import.meta.url);
const { chromium } = require('C:\\Users\\Madhu Sanjay\\.gemini\\antigravity\\scratch\\gemini-autonomous-browser\\node_modules\\playwright-core');

const RAW_DIR = 'C:\\Users\\Madhu Sanjay\\.gemini\\antigravity\\scratch\\YouTube_Audit\\Channels\\Ch01_The_Bottleneck_Ledger\\Ep01_Invisible_Glass_Monopoly\\chunk_01_video\\images_raw';
fs.mkdirSync(RAW_DIR, { recursive: true });
const META_PATH = path.join(RAW_DIR, 'manifest.json');

// 27 beat-synced photoreal prompts covering chunk_01_sadaltager.wav (0:00 -> 2:11.49)
// 27 x 4 = 108 unique 1600x900 16:9 images (plus 2 already in session = 110 total!)
const PROMPTS = [
  // 00:00-00:18 — Hook: AI boom & three usual suspects
  "Photorealistic close-up of a glowing liquid-cooled AI GPU blade server inside a dark hyperscale facility, warm amber rim lighting, shallow depth of field, 35mm film still, no text",
  "Aerial twilight cinematography of a massive modern semiconductor fabrication plant in Taiwan, glowing cleanroom glass facade, sleek industrial geometry, 35mm cinema still, no text",
  "Dramatic wide shot of high-voltage electrical transmission towers feeding a giant illuminated AI data center campus at dusk, storm clouds, photorealistic cinema, no text",
  "Inside an ultra-clean robotic silicon wafer fabrication aisle, yellow lithography lighting, glowing robotic arms carrying silicon wafers, photorealistic documentary still, no text",
  // 00:18-00:40 — Photograph from orbit / hum of substation / earnings call / rack underside
  "High-altitude orbital satellite-style photorealistic view of an enormous industrial semiconductor campus glowing at night beside a coastal bay, sharp atmospheric realism, no text",
  "Close-up moody photography of giant oil-filled electrical power substation transformers and porcelain insulators illuminated by sodium dusk light, photorealistic cinema still, no text",
  "Dark modern financial trading desk overlooking a night skyline, glowing subtle abstract hardware shipment chart reflections on glass monitor, cinematic bokeh, no text or readable words",
  "Low-angle camera crawling underneath dark steel AI server racks revealing dense glowing fiber optic trunk cables along the raised perforated floor, atmospheric haze, 35mm film, no text",
  // 00:40-01:02 — Something older, quieter: woven dark board -> GLASS reveal
  "Extreme macro photography of the dark emerald-black multi-layer edge of an AI accelerator circuit board revealing gleaming microscopic glass fibers woven inside the core, amber backlight, no text",
  "Minimalist museum-dark studio macro shot of a single crystal-clear strand of ultra-pure engineered silica glass suspended in dramatic spotlight beam, black background, photorealistic, no text",
  "Macro shot of translucent woven fiberglass fabric glowing softly under cold cyan and warm copper studio lighting, razor-sharp weave texture, shallow depth of field, no text",
  "Dramatic moody macro of an ultra-thin glass sheet resting across a dark silicon wafer reflecting gold circuit traces, stark minimalist cinema lighting, no text",
  // 01:02-01:28 — Nittobo, Fukushima silk looms -> ~90% woven fiberglass armor
  "Atmospheric historical-toned cinematography of early 1920s Japanese wooden silk-spinning looms inside a misty Fukushima Prefecture factory, warm golden morning shafts of light, photorealistic, no text",
  "Close-up macro of delicate silken glass filaments pulling cleanly across brushed steel tension rollers inside a modern precision Japanese industrial weaving mill, crisp highlights, no text",
  "Overhead symmetrical shot of fine snow-white woven silica-alumina T-glass cloth unrolling perfectly flat across illuminated quality-inspection light table in a cleanroom, photorealistic, no text",
  "Incandescent molten high-purity silica glass glowing orange inside a continuous-melt semiconductor specialty furnace in northern Japan, dramatic heat shimmer, 35mm cinema still, no text",
  "Cutaway photorealistic industrial render of a massive multi-chip AI GPU substrate stack showing golden silicon dies resting flat on an ultra-thin translucent glass reinforcement layer, dark studio, no text",
  "Dramatic macro shot of a warped overheated dark circuit board beside a perfectly flat glass-reinforced substrate under subtle infrared amber glow, moody cinema contrast, no text",
  // 01:28-01:52 — Corning 1970, optical fiber, $6B Meta x Corning deal, AI clusters
  "Bright blue-cyan laser beam pulsing sharply down the core of a crystal-clear optical glass strand in a dark physics laboratory, subtle volumetric haze, photorealistic cinema, no text",
  "Nostalgic 1970s industrial glass optics laboratory workbench with brass optical mounts, glowing quartz glass cylinder preform, tungsten desk lamp, authentic Kodak film grain, no text",
  "Towering three-story optical fiber glass draw tower glowing incandescent white at the furnace tip as a hair-thin glass filament drops through laser gauges, dramatic wide cinema shot, no text",
  "Massive rows of gleaming giant blue-jacketed optical fiber cable spools inside a cavernous modern American manufacturing plant in North Carolina, clean industrial lighting, no text",
  "Endless symmetrical perspective of an AI hyperscale data center hall bathed in deep cyan and warm copper reflections with thousands of fiber optic cables arching overhead, photorealistic, no text",
  // 01:52-02:11 — Physics wall of solid glass -> hollow air-core tubes -> invisible monopoly close
  "Macro physics visual of a laser beam scattering tiny shimmering sparks inside dense solid frosted silica glass block, dark obsidian studio background, crisp optical realism, no text",
  "Extreme macro electron-microscope-inspired photorealistic glass cross-section showing five delicate glowing translucent glass petals ringing a hollow empty black air core, cyan rim light, no text",
  "Long glowing hollow-core optical glass tube suspended in dark studio with a sharp bright white-cyan laser pulse shooting effortlessly straight through the empty center air channel, no text",
  "Sweeping cinematic pullback wide shot of a monumental dark hyperscale AI data center floating over translucent woven glass threads glowing softly amber and cyan, epic documentary finale still, no text"
];

const browser = await chromium.connectOverCDP('http://127.0.0.1:9222');
const p = browser.contexts()[0].pages().find(x => x.url().includes('flow.google.com'));
if (!p) throw new Error('No Google Flow tab open on CDP 9222');

// Ensure Image defaults set to x4 and 16:9
const ensureX4 = async () => {
  const txt = await p.evaluate(() => document.body.innerText);
  if (txt.includes('Image defaults') && txt.includes('x4')) {
    await p.locator('button:has-text("x4"), div[role="button"]:has-text("x4"), span:text-is("x4")').first().click({ timeout: 4000 }).catch(() => {});
    await p.waitForTimeout(400);
    // Navigate back to prompt panel
    for (let k = 0; k < 2; k++) {
      const back = p.locator('button:has-text("arrow_back")').first();
      if (await back.isVisible().catch(() => false)) { await back.click(); await p.waitForTimeout(400); }
    }
  }
};
await ensureX4();

// Load existing manifest if resuming
let manifest = fs.existsSync(META_PATH) ? JSON.parse(fs.readFileSync(META_PATH, 'utf8')) : { seenUrls: [], items: [] };
const seen = new Set(manifest.seenUrls);

// Capture any existing 1600x900 /asb/ images already rendered in this project
const harvestNew = async (promptIdx, promptText) => {
  const imgs = await p.evaluate(() => {
    const out = [];
    const uniq = new Set();
    for (const i of document.querySelectorAll('img')) {
      const src = i.currentSrc || i.src || '';
      if (i.naturalWidth >= 400 && src.includes('/asb/') && !uniq.has(src)) {
        uniq.add(src);
        out.push({ w: i.naturalWidth, h: i.naturalHeight, src });
      }
    }
    return out;
  });
  let added = 0;
  for (const im of imgs) {
    if (seen.has(im.src)) continue;
    const b64 = await p.evaluate(async (url) => {
      const r = await fetch(url);
      if (!r.ok) return null;
      const ab = await r.arrayBuffer();
      const u = new Uint8Array(ab);
      let s = '';
      for (let j = 0; j < u.length; j += 0x8000) s += String.fromCharCode(...u.subarray(j, j + 0x8000));
      return { ct: r.headers.get('content-type') || 'image/webp', b64: btoa(s) };
    }, im.src).catch(() => null);
    if (!b64 || !b64.b64) continue;
    const buf = Buffer.from(b64.b64, 'base64');
    if (buf.length < 25_000) continue;
    const ext = b64.ct.includes('png') ? 'png' : (b64.ct.includes('jpeg') ? 'jpg' : 'webp');
    const idxNum = manifest.items.length + 1;
    const fname = `c01_${String(idxNum).padStart(3, '0')}.${ext}`;
    const outFile = path.join(RAW_DIR, fname);
    fs.writeFileSync(outFile, buf);
    seen.add(im.src);
    manifest.seenUrls.push(im.src);
    manifest.items.push({ index: idxNum, file: fname, promptIdx, w: im.w, h: im.h, bytes: buf.length, ext, src: im.src, prompt: promptText });
    added++;
  }
  fs.writeFileSync(META_PATH, JSON.stringify(manifest, null, 2));
  return added;
};

// Harvest the 2 images already generated from our first test!
const initialAdded = await harvestNew(0, 'Initial test: dark atmospheric AI data center aisle');
console.log(`INITIAL_HARVESTED: ${initialAdded} | TOTAL=${manifest.items.length}`);

// Generate each prompt cleanly!
for (let i = 0; i < PROMPTS.length; i++) {
  if (manifest.items.length >= 112) {
    console.log(`TARGET_REACHED: ${manifest.items.length} unique images!`);
    break;
  }
  const promptText = PROMPTS[i];
  const beforeCount = manifest.items.length;
  console.log(`\n[P${String(i+1).padStart(2,'0')}/${PROMPTS.length}] Submitting (total=${beforeCount}): ${promptText.slice(0, 72)}...`);
  try {
    const input = p.locator('[contenteditable="true"]').first();
    await input.click({ timeout: 8000 });
    await p.keyboard.press('Control+a');
    await p.keyboard.press('Backspace');
    await p.waitForTimeout(150);
    await p.keyboard.insertText(`Generate 4 distinct widescreen 16:9 images: ${promptText}`);
    await p.waitForTimeout(300);
    const sendBtn = p.locator('button:has-text("arrow_forward")').last();
    await sendBtn.click({ timeout: 8000 });

    // Wait until at least 3-4 new images appear OR stop button disappears (up to 95s per prompt)
    const deadline = Date.now() + 95_000;
    let totalNewHere = 0;
    let idleTicks = 0;
    await p.waitForTimeout(8000);
    while (Date.now() < deadline) {
      await p.waitForTimeout(4000);
      const got = await harvestNew(i + 1, promptText);
      totalNewHere += got;
      const busy = await p.evaluate(() => {
        const stopBtn = [...document.querySelectorAll('button')].some(b => {
          const t = (b.innerText || b.getAttribute('aria-label') || '').toLowerCase();
          return t.includes('stop') || t.includes('cancel');
        });
        const pct = /\b\d{1,2}%/.test(document.body.innerText);
        return stopBtn || pct;
      });
      if (totalNewHere >= 4 && !busy) break;
      if (!busy && totalNewHere > 0) {
        idleTicks++;
        if (idleTicks >= 2) break;
      } else if (!busy && totalNewHere === 0) {
        idleTicks++;
        if (idleTicks >= 5) break;
      } else {
        idleTicks = 0;
      }
    }
    console.log(`  GOT +${totalNewHere} images | TOTAL=${manifest.items.length}`);
  } catch (err) {
    console.log(`  P${i+1}_ERR:`, String(err.message || err).slice(0, 180));
    await p.waitForTimeout(3000);
  }
}

console.log(`\nBATCH_COMPLETE: TOTAL_UNIQUE_IMAGES=${manifest.items.length}`);
await browser.close();
