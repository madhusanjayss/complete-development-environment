import { createRequire } from 'node:module';
import fs from 'node:fs';
const require = createRequire(import.meta.url);
const { chromium } = require('C:\\Users\\Madhu Sanjay\\.gemini\\antigravity\\scratch\\gemini-autonomous-browser\\node_modules\\playwright-core');
const browser = await chromium.connectOverCDP('http://127.0.0.1:9222');
const p = browser.contexts()[0].pages().find(x => x.url().includes('flow.google.com'));

// Grab the 2 already-generated images
const imgs = await p.evaluate(() => [...document.querySelectorAll('img')].filter(i => i.naturalWidth >= 400 && (i.currentSrc || i.src).includes('/asb/')).map(i => ({ w: i.naturalWidth, h: i.naturalHeight, src: i.currentSrc || i.src })));
console.log('EXISTING_COUNT:', imgs.length, imgs.map(i => `${i.w}x${i.h}`));
if (imgs.length > 0) {
  const b64 = await p.evaluate(async (url) => {
    const r = await fetch(url);
    const ab = await r.arrayBuffer();
    const u = new Uint8Array(ab);
    let s = '';
    for (let i = 0; i < u.length; i += 0x8000) s += String.fromCharCode(...u.subarray(i, i + 0x8000));
    return btoa(s);
  }, imgs[0].src);
  const out = 'C:\\Users\\Madhu Sanjay\\.gemini\\antigravity\\scratch\\YouTube_Audit\\Channels\\Ch01_The_Bottleneck_Ledger\\Ep01_Invisible_Glass_Monopoly\\chunk_01_video\\wm_inspect\\fresh_flow_sample.png';
  fs.writeFileSync(out, Buffer.from(b64, 'base64'));
  console.log('SAVED_SAMPLE:', fs.statSync(out).size, 'bytes');
}

// Open session settings (settings_2 inside right panel) to see 2x -> 4x toggle
const sBtns = p.locator('button:has-text("settings_2")');
await sBtns.last().click({ timeout: 5000 }).catch(() => {});
await p.waitForTimeout(800);
const st = await p.evaluate(() => (document.querySelector('[role="menu"], [role="dialog"], .cdk-overlay-container')?.innerText || document.body.innerText.slice(-800)).slice(0, 600));
console.log('SETTINGS_TEXT:', st);
await p.screenshot({ path: 'C:\\Users\\Madhu Sanjay\\.gemini\\antigravity\\scratch\\YouTube_Audit\\Logs\\flow_4x_settings.png', fullPage: false });
await browser.close();
