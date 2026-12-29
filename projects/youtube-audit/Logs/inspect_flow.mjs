import { createRequire } from 'node:module';
const require = createRequire(import.meta.url);
const { chromium } = require('C:\\\\Users\\\\Madhu Sanjay\\\\.gemini\\\\antigravity\\\\scratch\\\\gemini-autonomous-browser\\\\node_modules\\\\playwright-core');
const browser = await chromium.connectOverCDP('http://127.0.0.1:9223');
const pages = browser.contexts()[0].pages();
console.log('Pages:', pages.map(p => p.url()));
const page = pages.find(p => p.url().includes('flow.google.com'));
if (!page) throw new Error('Flow page not found');
await page.waitForTimeout(18000);
const info = await page.evaluate(() => {
  const imgs = Array.from(document.querySelectorAll('img')).map(i => ({
    src: i.currentSrc || i.src, w: i.naturalWidth, h: i.naturalHeight, alt: (i.alt || '').slice(0, 60)
  })).filter(x => x.w >= 300 || x.src.includes('lh3.google') || x.src.includes('flow') || x.src.startsWith('blob:') || x.src.includes('media'));
  const inputs = Array.from(document.querySelectorAll('textarea, [contenteditable="true"], [role="textbox"]')).map(el => ({
    tag: el.tagName, role: el.getAttribute('role'), aria: el.getAttribute('aria-label'), ph: el.getAttribute('placeholder'),
    rect: el.getBoundingClientRect()
  })).filter(x => x.rect.width > 50);
  const btns = Array.from(document.querySelectorAll('button')).map(b => ({
    label: (b.getAttribute('aria-label') || b.textContent || '').replace(/\s+/g,' ').trim().slice(0, 50),
    disabled: b.disabled
  })).filter(x => /generate|create|send|download|arrow|start|aspect|ratio|16:9/i.test(x.label));
  return { imgs: imgs.slice(0, 12), inputs, btns: btns.slice(0, 20), body: document.body.innerText.slice(0, 400) };
});
console.log(JSON.stringify(info, null, 2));
await browser.close();
