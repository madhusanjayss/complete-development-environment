import { createRequire } from 'node:module';
const require = createRequire(import.meta.url);
const { chromium } = require('C:\\\\Users\\\\Madhu Sanjay\\\\.gemini\\\\antigravity\\\\scratch\\\\gemini-autonomous-browser\\\\node_modules\\\\playwright-core');
const browser = await chromium.connectOverCDP('http://127.0.0.1:9223');
const page = browser.contexts()[0].pages().find(p => p.url().includes('aistudio.google.com'));

// Inspect exact text of overlay / voice dropdowns
await page.locator('button:has-text("Gender")').first().click({ force: true });
await page.waitForTimeout(800);
const overlays = await page.evaluate(() => {
  return Array.from(document.querySelectorAll('.cdk-overlay-pane, [role="listbox"], [role="menu"]')).map(el => ({
    cls: el.className,
    role: el.getAttribute('role'),
    txt: (el.innerText || '').replace(/\n+/g, ' | ').slice(0, 600)
  }));
});
console.log('Overlays:', JSON.stringify(overlays, null, 2));

// Close overlay
await page.keyboard.press('Escape');
await page.waitForTimeout(500);

// Search for classic prebuilt candidates!
const inp = page.locator('input[aria-label="Search voices"]').first();
if (await inp.isVisible().catch(()=>false)) {
  for (const name of ['Charon','Algenib','Fenrir','Orus','Rasalgethi','Sadaltager','Achird','Gacrux','Algieba','Alnilam']) {
    await inp.fill(name);
    await page.waitForTimeout(900);
    const res = await page.evaluate((n) => {
      const cards = Array.from(document.querySelectorAll('ms-voice-card, [class*="voice-item"], [class*="voice-card"], button, mat-card'))
        .map(c => (c.textContent||'').replace(/\s+/g,' ').trim())
        .filter(t => t.toLowerCase().includes(n.toLowerCase()) && t.length < 180);
      return cards.slice(0, 3);
    }, name);
    console.log(name + ' => ' + JSON.stringify(res));
  }
  await inp.fill('');
}
await browser.close();
