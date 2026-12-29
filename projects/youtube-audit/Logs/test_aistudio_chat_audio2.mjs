import { createRequire } from 'node:module';
const require = createRequire(import.meta.url);
const { chromium } = require('C:\\Users\\Madhu Sanjay\\.gemini\\antigravity\\scratch\\gemini-autonomous-browser\\node_modules\\playwright-core');
const browser = await chromium.connectOverCDP('http://127.0.0.1:9223');
const pages = browser.contexts()[0].pages();
const page = pages.find(p => p.url().includes('aistudio.google.com')) || pages[0];
await page.goto('https://aistudio.google.com/prompts/new_chat', { waitUntil: 'domcontentloaded', timeout: 30000 });
await page.waitForTimeout(3000);
await page.keyboard.press('Escape').catch(() => {});
const fInput = page.locator('input[type="file"]').first();
await fInput.setInputFiles('C:\\Users\\Madhu Sanjay\\.gemini\\antigravity\\scratch\\YouTube_Audit\\channel-voice-selection\\audio_samples\\round_1\\voice_A_christopher.wav', { timeout: 10000 });
await page.waitForTimeout(4500);
const overlayText = await page.locator('.cdk-overlay-container').innerText({ timeout: 2000 }).catch(() => '');
console.log('OVERLAY_AFTER_UPLOAD:', overlayText.slice(0, 500));
if (overlayText.trim()) {
  const btns = await page.locator('.cdk-overlay-container button').allInnerTexts().catch(() => []);
  console.log('OVERLAY_BTNS:', btns);
  // try clicking Agree / Acknowledge / Close / Dismiss if it's a copyright/upload ack
  const ack = page.locator('.cdk-overlay-container button:has-text("Acknowledge"), .cdk-overlay-container button:has-text("Continue"), .cdk-overlay-container button:has-text("Accept"), .cdk-overlay-container button:has-text("Got it"), .cdk-overlay-container button:has-text("OK"), .cdk-overlay-container button:has-text("Agree")').first();
  if (await ack.isVisible().catch(() => false)) {
    await ack.click();
    await page.waitForTimeout(1000);
  } else {
    await page.keyboard.press('Escape').catch(() => {});
    await page.waitForTimeout(800);
  }
}
const chips = await page.evaluate(() => document.body.innerText.includes('voice_A_christopher'));
console.log('ATTACHMENT_VISIBLE:', chips);
const ta = page.locator('textarea').first();
await ta.fill('Can you hear the actual audio waveform (NOT just a transcript)? In 4 sentences, describe: (1) speaker pitch & gender, (2) warmth & timbre, (3) speaking pace & emotional transitions, and (4) any robotic/synthetic artifacts. If you can only see a transcript, say TRANSCRIPT_ONLY.', { timeout: 10000 });
await page.waitForTimeout(800);
const runBtn = page.locator('button:has-text("Run")').last();
await runBtn.click({ timeout: 10000 });
console.log('RUN_CLICKED');
for (let i = 0; i < 12; i++) {
  await page.waitForTimeout(5000);
  const txt = await page.evaluate(() => ({
    len: document.body.innerText.length,
    stopVisible: !!document.querySelector('button:has-text("Stop")'),
    tail: document.body.innerText.slice(-1500)
  })).catch(() => ({ len: 0, tail: '' }));
  const alerts = await page.locator('[role="alert"], mat-snack-bar-container').allInnerTexts().catch(() => []);
  if (alerts.length) console.log('ALERTS:', alerts);
  if (txt.tail.includes('403') || txt.tail.includes('permission denied') || txt.tail.includes('Link a paid') || txt.tail.includes('quota')) {
    console.log('BLOCKED_OR_ERROR:', txt.tail.slice(-800));
    break;
  }
  if (i >= 2 && !txt.tail.includes('Thinking') && (txt.tail.includes('TRANSCRIPT_ONLY') || txt.tail.includes('pitch') || txt.tail.includes('robotic') || txt.tail.includes('warmth'))) {
    console.log('RESPONSE_TAIL:', txt.tail);
    break;
  }
  if (i === 11) console.log('TIMEOUT_TAIL:', txt.tail);
}
await browser.close();
