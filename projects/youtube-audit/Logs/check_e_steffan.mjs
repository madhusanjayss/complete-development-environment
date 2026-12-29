import { createRequire } from 'node:module';
const require = createRequire(import.meta.url);
const { chromium } = require('C:\\\\Users\\\\Madhu Sanjay\\\\.gemini\\\\antigravity\\\\scratch\\\\gemini-autonomous-browser\\\\node_modules\\\\playwright-core');
const browser = await chromium.connectOverCDP('http://127.0.0.1:9223');
const page = browser.contexts()[0].pages().find(p => p.url().includes('gemini.google.com'));

for (let i = 0; i < 20; i++) {
  const st = await page.evaluate(() => {
    const stopVis = Array.from(document.querySelectorAll('button')).some(b => /stop/i.test(b.getAttribute('aria-label')||'') && b.offsetParent !== null);
    const body = document.body.innerText;
    const mc = Array.from(document.querySelectorAll('message-content, model-response, .markdown')).map(e => e.innerText.trim()).filter(Boolean);
    return { stopVis, url: location.href, bodyLen: body.length, mcCount: mc.length, mcLastLen: mc.length ? mc[mc.length-1].length : 0, mcSample: mc.length ? mc[mc.length-1].slice(0, 600) : '' };
  });
  console.log('POLL ' + i + ':', JSON.stringify({ stopVis: st.stopVis, bodyLen: st.bodyLen, mcCount: st.mcCount, mcLastLen: st.mcLastLen }));
  if (!st.stopVis && st.mcLastLen > 200) {
    console.log('=== SAMPLE ===\n' + st.mcSample);
    break;
  }
  await page.waitForTimeout(4000);
}
// Open sidebar to see if A-D already exist in history!
const sideBtn = page.locator('button[aria-label*="menu" i], button[aria-label*="sidebar" i]').first();
if (await sideBtn.isVisible().catch(()=>false)) {
  await sideBtn.click();
  await page.waitForTimeout(1000);
  const hist = await page.evaluate(() => Array.from(document.querySelectorAll('a[href*="/app/"], [class*="conversation"]')).map(a => (a.innerText||'').replace(/\s+/g,' ').trim()).filter(Boolean).slice(0, 12));
  console.log('RECENT CHATS:', JSON.stringify(hist));
}
await browser.close();
