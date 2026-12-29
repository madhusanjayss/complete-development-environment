import fs from 'node:fs';
import path from 'node:path';
import { createRequire } from 'node:module';

const require = createRequire(import.meta.url);
const { chromium } = require('C:\\Users\\Madhu Sanjay\\.gemini\\antigravity\\scratch\\gemini-autonomous-browser\\node_modules\\playwright-core');

const ROOT = 'C:\\Users\\Madhu Sanjay\\.gemini\\antigravity\\scratch\\YouTube_Audit\\channel-voice-selection';
const ROUND = process.argv[2] || 'round_1'; // 'round_1' or 'round_2'
const WAV_DIR = path.join(ROOT, 'audio_samples', ROUND === 'round_1' ? 'round_1' : 'round_2_finalists');
const EVAL_DIR = path.join(ROOT, 'gemini_evaluations', ROUND);
fs.mkdirSync(EVAL_DIR, { recursive: true });

const PROMPT_R1 = `Act as an independent professional voice casting director, speech-performance analyst, audio-quality evaluator and YouTube documentary narration specialist.

Analyse the attached audio directly. Do not evaluate it merely from its transcript.
Our objective is to select one permanent male narrator voice for a long-form YouTube channel producing approximately 20-25 minute deep-tech, science, and industrial-history documentary videos.

Evaluate the actual vocal performance on these 20 items (give a numeric score out of 10 for each relevant category):
1. Perceived vocal gender presentation
2. Vocal depth and pitch
3. Vocal warmth
4. Vocal texture
5. Naturalness
6. Human-like speaking quality
7. Conversational authenticity
8. Pronunciation
9. Articulation
10. Speaking rhythm
11. Sentence-level intonation
12. Emotional expression
13. Suspense performance
14. Excitement performance
15. Serious narration
16. Emotional storytelling
17. Dramatic delivery
18. Vocal consistency
19. Listening comfort
20. Suitability for extended documentary narration

Identify any robotic, synthetic, repetitive, unnatural or exaggerated characteristics.
Finally answer concisely:
- Would you select this voice for a professional YouTube channel?
- What type of channel is this voice best suited for?
- Is it suitable for 20-25 minute narration?
- Does it have enough emotional flexibility?
- What problems might become noticeable after extended listening?
- Would you recommend this voice as a permanent channel narrator?

Be objective and critical — do NOT inflate scores just to be encouraging. Provide a clear verdict and end with a compact JSON summary block containing numeric scores for: naturalness, emotional_expression, listening_comfort, voice_identity, pronunciation_clarity, storytelling_ability, suspense_curiosity, professional_suitability, vocal_consistency (each 0-10).`;

const PROMPT_R2 = `Act as an independent professional voice casting director and long-form YouTube documentary specialist.

This is a ROUND 2 FINALIST AUDITION (3-5 minute realistic documentary excerpt from a 20-25 minute episode). Analyse the attached audio directly — do NOT guess from any transcript.

Evaluate critically for LONG-FORM listener fatigue, pacing discipline, chapter-transition smoothness, emotional range across intro / technical facts / suspense / emotional moment / exciting revelation / chapter handoff, and overall human authenticity.

Give scores out of 10 for: naturalness, emotional_expression, listening_comfort, voice_identity, pronunciation_clarity, storytelling_ability, suspense_curiosity, professional_suitability, vocal_consistency. Note any subtle synthetic artifacts or monotony that appear over 3+ minutes, give strengths/weaknesses, and end with a compact JSON summary block containing those 9 numeric fields (0-10) plus "overall_verdict".`;

const PROMPT = ROUND === 'round_1' ? PROMPT_R1 : PROMPT_R2;
const files = fs.readdirSync(WAV_DIR).filter((f) => f.endsWith('.wav') && !f.startsWith('_')).sort();
console.log(`Found ${files.length} WAV files in ${WAV_DIR}`);

const browser = await chromium.connectOverCDP('http://127.0.0.1:9223');
const page = browser.contexts()[0].pages().find((p) => !p.url().startsWith('file:')) || browser.contexts()[0].pages()[0];

for (const file of files) {
  const stem = file.replace(/\.wav$/i, '');
  const outMd = path.join(EVAL_DIR, `eval_${stem}.md`);
  if (fs.existsSync(outMd) && fs.statSync(outMd).size > 800) {
    console.log(`[SKIP] ${stem} already evaluated`);
    continue;
  }

  const fullPath = path.join(WAV_DIR, file);
  console.log(`\n=== EVALUATING ${file} (${(fs.statSync(fullPath).size/1024/1024).toFixed(2)} MB) ===`);
  await page.goto('https://gemini.google.com/app', { waitUntil: 'domcontentloaded', timeout: 45000 });
  await page.waitForTimeout(3500);

  // Upload WAV via hidden input[type=file] OR Upload button chooser
  let attached = false;
  const fInputs = page.locator('input[type="file"]');
  const fCount = await fInputs.count();
  for (let i = 0; i < fCount; i++) {
    try {
      await fInputs.nth(i).setInputFiles(fullPath);
      await page.waitForTimeout(3000);
      attached = true;
      break;
    } catch {}
  }
  if (!attached) {
    const upBtn = page.locator('button[aria-label*="Upload" i], button:has-text("Upload")').first();
    await upBtn.click();
    await page.waitForTimeout(700);
    const chooserPromise = page.waitForEvent('filechooser', { timeout: 8000 });
    await page.locator('text=/Upload files|Files/i').first().click();
    const chooser = await chooserPromise;
    await chooser.setFiles(fullPath);
    await page.waitForTimeout(3000);
  }

  // VERIFY the file actually appeared as an attachment chip!
  let verifiedAttach = false;
  let attachNote = '';
  for (let t = 0; t < 20; t++) {
    const check = await page.evaluate((fname) => {
      const chips = Array.from(document.querySelectorAll('[class*="file"], [class*="attach"], [class*="chip"], [data-test-id*="file"], mat-chip, uploader-file-preview'))
        .map(e => (e.innerText || e.getAttribute('aria-label') || '').replace(/\s+/g,' ').trim())
        .filter(Boolean);
      const bodyHas = document.body.innerText.includes(fname.replace(/\.wav$/,''));
      const spinners = Array.from(document.querySelectorAll('[role="progressbar"], mat-progress-spinner, .loading')).filter(e => e.offsetParent !== null).length;
      return { chips: chips.slice(0, 8), bodyHas, spinners };
    }, file);
    if ((check.bodyHas || check.chips.some(c => /wav|audio|voice_/i.test(c))) && check.spinners === 0) {
      verifiedAttach = true;
      attachNote = `chips=${JSON.stringify(check.chips)} bodyHas=${check.bodyHas}`;
      break;
    }
    await page.waitForTimeout(2000);
  }
  console.log(`[ATTACH CHECK] verified=${verifiedAttach} | ${attachNote}`);
  await page.screenshot({ path: path.join(EVAL_DIR, `_attach_${stem}.png`) });
  if (!verifiedAttach) {
    console.log(`[ERROR] Upload NOT verified for ${file} — skipping send to avoid fake evaluation!`);
    fs.writeFileSync(outMd, `# EVALUATION FAILED — ${file}\n\nReason: File attachment could not be verified in Gemini Web UI before sending.\n`, 'utf8');
    continue;
  }

  // Fill prompt and send
  const editor = page.locator('[contenteditable="true"], textarea').first();
  await editor.click();
  await page.keyboard.insertText(PROMPT);
  await page.waitForTimeout(800);
  const sendBtn = page.locator('button[aria-label*="Send" i], button.send-button').first();
  await sendBtn.click();
  console.log(`[SENT] Waiting for Gemini Web audio analysis...`);

  // Wait for response completion (up to 120s)
  let lastText = '';
  let stableCount = 0;
  for (let w = 0; w < 30; w++) {
    await page.waitForTimeout(4000);
    const st = await page.evaluate(() => {
      const stopVis = Array.from(document.querySelectorAll('button')).some(b => /stop/i.test(b.getAttribute('aria-label')||'') && b.offsetParent !== null);
      const resps = Array.from(document.querySelectorAll('message-content, model-response, .model-response-text'));
      const txt = resps.length ? resps[resps.length - 1].innerText.trim() : '';
      return { stopVis, txtLen: txt.length, txt };
    });
    if (!st.stopVis && st.txtLen > 250) {
      if (st.txt === lastText) { stableCount++; if (stableCount >= 2) break; }
      else { lastText = st.txt; stableCount = 0; }
    } else {
      lastText = st.txt;
      stableCount = 0;
    }
  }

  if (lastText.length < 100) {
    console.log(`[WARN] Short/empty Gemini response (${lastText.length} chars) for ${file}`);
  }
  const md = `# Gemini Web Independent Audio Evaluation — \`${file}\`\n\n- **Round:** ${ROUND}\n- **Upload Verified:** YES (${attachNote})\n- **Attachment Screenshot:** \`_attach_${stem}.png\`\n- **Evaluated Date:** 2026-12-29\n\n---\n\n${lastText}\n`;
  fs.writeFileSync(outMd, md, 'utf8');
  console.log(`[SAVED] ${outMd} (${lastText.length} chars)`);
}

await browser.close();
console.log(`=== GEMINI WEB ${ROUND.toUpperCase()} EVALUATIONS COMPLETE ===`);
