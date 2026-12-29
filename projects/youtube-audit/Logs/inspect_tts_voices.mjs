import { createRequire } from 'node:module';
const require = createRequire(import.meta.url);
const { chromium } = require('C:\\\\Users\\\\Madhu Sanjay\\\\.gemini\\\\antigravity\\\\scratch\\\\gemini-autonomous-browser\\\\node_modules\\\\playwright-core');
const browser = await chromium.connectOverCDP('http://127.0.0.1:9223');
const page = browser.contexts()[0].pages().find(p => p.url().includes('aistudio.google.com'));

// 1. Click 'tune' to see model & settings
await page.locator('button[aria-label="Toggle run settings panel"]').click();
await page.waitForTimeout(1000);
const settingsText = await page.evaluate(() => {
  const drawer = document.querySelector('ms-right-side-panel, [class*="right-side"], [class*="settings"], aside') || document.body;
  return drawer.innerText.slice(0, 1500);
});
console.log('=== RUN SETTINGS ===\n' + settingsText);

// Close settings if modal overlays, then open Speaker dropdown
await page.locator('button:has-text("Speaker 1")').first().click();
await page.waitForTimeout(2000);
const voicePanel = await page.evaluate(() => {
  const dlg = document.querySelector('[role="dialog"], .cdk-overlay-pane, [class*="voice-picker"]') || document.body;
  const btns = Array.from(dlg.querySelectorAll('button, [role="option"], [role="chip"], mat-chip-option'))
    .map(b => (b.getAttribute('aria-label') || b.textContent || '').replace(/\s+/g,' ').trim())
    .filter(t => t && t.length < 120);
  return {
    inputs: Array.from(dlg.querySelectorAll('input')).map(i => i.getAttribute('placeholder') || i.getAttribute('aria-label')),
    textSample: dlg.innerText.slice(0, 2600),
    sampleBtns: btns.slice(0, 45)
  };
});
console.log('=== VOICE PICKER ===\n' + JSON.stringify(voicePanel, null, 2));
await browser.close();
