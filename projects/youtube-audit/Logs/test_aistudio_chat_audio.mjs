import { createRequire } from 'node:module';
const require = createRequire(import.meta.url);
const { chromium } = require('C:\\\\Users\\\\Madhu Sanjay\\\\.gemini\\\\antigravity\\\\scratch\\\\gemini-autonomous-browser\\\\node_modules\\\\playwright-core');
const browser = await chromium.connectOverCDP('http://127.0.0.1:9223');
const page = browser.contexts()[0].pages().find(p => p.url().includes('aistudio.google.com'));
const fInput = page.locator('input[type="file"]').first();
await fInput.setInputFiles('C:\\\\Users\\\\Madhu Sanjay\\\\.gemini\\\\antigravity\\\\scratch\\\\YouTube_Audit\\\\channel-voice-selection\\\\audio_samples\\\\round_1\\\\voice_A_christopher.wav');
await page.waitForTimeout(4000);
const ta = page.locator('textarea').first();
await ta.fill('Can you hear the actual audio waveform? In 3 sentences, describe the speaker pitch, gender, warmth, and whether there is any robotic artifact.');
await page.waitForTimeout(600);
await page.locator('button:has-text("Run")').last().click();
await page.waitForTimeout(15000);
const out = await page.evaluate(() => ({
  alerts: Array.from(document.querySelectorAll('[role="alert"], .error, mat-snack-bar-container')).map(e => e.innerText.trim()).filter(Boolean),
  body: document.body.innerText.slice(-1200)
}));
console.log(JSON.stringify(out, null, 2));
await browser.close();
