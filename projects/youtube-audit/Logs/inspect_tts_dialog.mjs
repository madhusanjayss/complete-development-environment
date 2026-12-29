import { createRequire } from 'node:module';
const require = createRequire(import.meta.url);
const { chromium } = require('C:\\\\Users\\\\Madhu Sanjay\\\\.gemini\\\\antigravity\\\\scratch\\\\gemini-autonomous-browser\\\\node_modules\\\\playwright-core');
const browser = await chromium.connectOverCDP('http://127.0.0.1:9223');
const page = browser.contexts()[0].pages().find(p => p.url().includes('aistudio.google.com'));
if (!page) throw new Error('AI Studio page not found');
await page.getByText('Create new dialog').first().click();
await page.waitForTimeout(3000);
// Try opening Run Settings if collapsed
const tuneBtn = page.locator('button[aria-label*="run settings" i]').first();
if (await tuneBtn.isVisible().catch(()=>false)) {
  const expanded = await tuneBtn.getAttribute('aria-expanded');
  if (expanded === 'false') { await tuneBtn.click(); await page.waitForTimeout(1000); }
}
const info = await page.evaluate(() => {
  const btns = Array.from(document.querySelectorAll('button, [role="button"], [role="combobox"], [role="tab"]'))
    .map(b => ({ tag: b.tagName, role: b.getAttribute('role'), aria: (b.getAttribute('aria-label')||'').slice(0,70), txt: (b.textContent||'').replace(/\s+/g,' ').trim().slice(0,70) }))
    .filter(x => x.aria || x.txt);
  const inputs = Array.from(document.querySelectorAll('textarea, input, [contenteditable="true"], [role="textbox"]'))
    .map(i => ({ tag: i.tagName, type: i.getAttribute('type'), aria: (i.getAttribute('aria-label')||'').slice(0,60), ph: (i.getAttribute('placeholder')||'').slice(0,60) }));
  return { url: location.href, btns: btns.slice(0, 65), inputs: inputs.slice(0, 20), body: (document.body?.innerText||'').slice(0, 2200) };
});
console.log(JSON.stringify(info, null, 2));
await browser.close();
