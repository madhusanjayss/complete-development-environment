import { createRequire } from 'node:module';
const require = createRequire(import.meta.url);
const { chromium } = require('C:\\\\Users\\\\Madhu Sanjay\\\\.gemini\\\\antigravity\\\\scratch\\\\gemini-autonomous-browser\\\\node_modules\\\\playwright-core');
const browser = await chromium.connectOverCDP('http://127.0.0.1:9223');
const page = browser.contexts()[0].pages().find(p => p.url().includes('aistudio.google.com'));

// Click Masculine in the open gender dropdown!
await page.locator('.cdk-overlay-pane >> text=Masculine').first().click();
await page.waitForTimeout(1500);

// Filter Language -> check English option if available
const langBtn = page.locator('.cdk-overlay-pane button:has-text("Language")').first();
if (await langBtn.isVisible().catch(()=>false)) {
  await langBtn.click();
  await page.waitForTimeout(800);
  const lText = await page.evaluate(() => {
    const panes = Array.from(document.querySelectorAll('.cdk-overlay-pane'));
    return panes[panes.length - 1]?.innerText?.slice(0, 600) || '';
  });
  console.log('=== LANGUAGES SAMPLE ===\n' + lText);
  // Select English if present
  const en = page.locator('.cdk-overlay-pane:last-child >> text=/^English/i').first();
  if (await en.isVisible().catch(()=>false)) {
    await en.click();
    await page.waitForTimeout(1500);
  } else {
    await page.keyboard.press('Escape');
    await page.waitForTimeout(400);
  }
}

// Read ALL visible Masculine voices metadata!
const voices = await page.evaluate(() => {
  const dlg = document.querySelector('.cdk-overlay-pane');
  return (dlg?.innerText || '').slice(0, 6000);
});
console.log('=== VERIFIED MASCULINE VOICES ===\n' + voices);

// Also check search for classic prebuilt male candidates
const inp = page.locator('.cdk-overlay-pane input[aria-label="Search voices"]').first();
if (await inp.isVisible().catch(()=>false)) {
  for (const name of ['Charon','Algenib','Fenrir','Orus','Gacrux','Rasalgethi','Sadaltager','Achird']) {
    await inp.fill(name);
    await page.waitForTimeout(600);
    const res = await page.evaluate((n) => {
      const dlg = document.querySelector('.cdk-overlay-pane');
      const lines = (dlg?.innerText || '').split('\n').map(s=>s.trim()).filter(Boolean);
      const idx = lines.findIndex(l => l.toLowerCase() === n.toLowerCase());
      return idx >= 0 ? lines.slice(idx, idx + 2).join(' — ') : 'NOT_FOUND_IN_MASCULINE_FILTER';
    }, name);
    console.log('CLASSIC ' + name + ': ' + res);
  }
  await inp.fill('');
}
await browser.close();
