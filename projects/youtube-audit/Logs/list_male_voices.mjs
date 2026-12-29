import { createRequire } from 'node:module';
const require = createRequire(import.meta.url);
const { chromium } = require('C:\\\\Users\\\\Madhu Sanjay\\\\.gemini\\\\antigravity\\\\scratch\\\\gemini-autonomous-browser\\\\node_modules\\\\playwright-core');
const browser = await chromium.connectOverCDP('http://127.0.0.1:9223');
const page = browser.contexts()[0].pages().find(p => p.url().includes('aistudio.google.com'));

// Filter Gender -> inspect options
await page.locator('button:has-text("Gender")').first().click();
await page.waitForTimeout(800);
const gOpts = await page.evaluate(() => {
  const menu = document.querySelector('[role="menu"], .cdk-overlay-pane:last-child') || document.body;
  return Array.from(menu.querySelectorAll('[role="menuitem"], [role="option"], [role="menuitemcheckbox"], [role="menuitemradio"], button'))
    .map(x => (x.textContent||'').replace(/\s+/g,' ').trim()).filter(Boolean).slice(0,20);
});
console.log('Gender options:', gOpts);

// Click Male explicitly!
await page.locator('[role="menuitem"]:has-text("Male"), [role="option"]:has-text("Male"), [role="menuitemcheckbox"]:has-text("Male"), [role="menuitemradio"]:has-text("Male"), button:has-text("Male")').filter({ hasNotText: 'Female' }).first().click();
await page.waitForTimeout(1500);
await page.keyboard.press('Escape');
await page.waitForTimeout(600);

// Re-open voice picker if Escape closed it
const searchVisible = await page.locator('input[placeholder*="Search" i]').first().isVisible().catch(()=>false);
if (!searchVisible) {
  await page.locator('button:has-text("Speaker 1")').first().click();
  await page.waitForTimeout(1200);
}

// Read filtered MALE voices list!
const maleList = await page.evaluate(() => {
  const dlg = document.querySelector('[role="dialog"], .cdk-overlay-pane, [class*="voice"]') || document.body;
  return (dlg.innerText || '').slice(0, 6000);
});
console.log('=== VERIFIED MALE VOICES ===\n' + maleList);

// Also check search for classic prebuilt male candidates
for (const name of ['Charon','Algenib','Fenrir','Orus','Gacrux','Rasalgethi','Sadaltager','Achird']) {
  const inp = page.locator('input[aria-label="Search voices"]').first();
  if (await inp.isVisible().catch(()=>false)) {
    await inp.fill(name);
    await page.waitForTimeout(700);
    const hit = await page.evaluate(() => {
      const dlg = document.querySelector('[role="dialog"], .cdk-overlay-pane') || document.body;
      return (dlg.innerText || '').replace(/\s+/g,' ').slice(0, 320);
    });
    console.log('SEARCH ' + name + ': ' + hit);
  }
}
await page.locator('input[aria-label="Search voices"]').first().fill('').catch(()=>{});
await browser.close();
