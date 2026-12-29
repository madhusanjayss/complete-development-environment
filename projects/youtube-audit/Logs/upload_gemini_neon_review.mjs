import { createRequire } from 'node:module';
import fs from 'node:fs';
const require = createRequire(import.meta.url);
const { chromium } = require('C:\\Users\\Madhu Sanjay\\.gemini\\antigravity\\scratch\\gemini-autonomous-browser\\node_modules\\playwright-core');

const VIDEO_PATH = 'C:\\Users\\Madhu Sanjay\\.gemini\\antigravity\\scratch\\YouTube_Audit\\Channels\\Ch01_The_Bottleneck_Ledger\\Ep01_Invisible_Glass_Monopoly\\chunk_01_video\\Ep01_Chunk01_Sadaltager_720p_TG.mp4';
const OUT_MD = 'C:\\Users\\Madhu Sanjay\\.gemini\\antigravity\\scratch\\YouTube_Audit\\Channels\\Ch01_The_Bottleneck_Ledger\\Ep01_Invisible_Glass_Monopoly\\chunk_01_video\\GEMINI_NEON_HIGH_REVIEW.md';

const PROMPT = `Act as a brutally honest senior YouTube documentary director, audience-retention psychologist, film editor, motion-graphics art director, and script doctor.

Watch the ENTIRE attached 2:11 video carefully — frames, cuts, motion, lower-thirds, corner watermark blurs, pacing, narration, audio mix, and structure. DO NOT sugarcoat anything. Do NOT give encouraging filler scores.

Answer every section below with SPECIFIC TIMESTAMPED observations from the actual video:

1. PSYCHOLOGICAL RETENTION AUDIT (Were the rules actually applied?)
Evaluate strictly whether each principle worked or failed:
- 00:00–00:30 opening hook, click confirmation & abandonment risk
- Curiosity gap / information gap & open loops
- Adaptive editing rhythm (is the cut pace intelligent and story-driven, or blindly repetitive/hyperactive?)
- Cognitive-mode switches & stillness/comprehension holds (Mayer multimedia principles)
- Peak-End / emotional arc across 00:00–02:11
- Visual hierarchy, signaling, and extraneous cognitive load
Give a blunt Pass / Partial / Fail verdict for each.

2. WHAT IS THE WORST? & "AI SLOP" FORENSIC AUDIT
Call out EVERYTHING that looks or feels cheap, robotic, repetitive, or unmistakably "AI slop":
- Weakest/ugliest/off-topic/inconsistent shots (exact timestamps!)
- Repetitive Ken Burns / uniform shot duration problems
- Visible bottom-right watermark blur smudges (where they distract most!)
- Cheap/dated/clunky lower-thirds, drawbox bars, fonts, timing, or layout
- Any jarring mismatch between what the narrator says and what's shown on screen
- Anything that would make a smart viewer click away in the first 30–60 seconds.

3. WHAT THE EDIT SHOULD ACTUALLY LOOK LIKE
Redesign this 2:11 opening concretely:
- Shot-duration pacing blueprint (when to cut fast vs when to hold 3–6s!)
- Exact visual mix: photoreal B-roll vs clean motion graphics/diagrams vs archival/maps vs minimalist text holds
- Sound design & music bed plan (exact moments for silence, risers, subtle hits, ambient beds — what's missing right now!)
- Color grading, typography, lower-third redesign, and transition choreography.

4. HOW TO ORGANIZE 100–150 AI IMAGES PROPERLY (Instead of dumping them evenly!)
Explain a real editorial workflow for organizing 100–150 generated images for a 2-minute chunk:
- Folder/taxonomy structure by narrative beat & shot type (Establishing / Medium / Macro / Detail / Cutaway / Diagram-Base / Hero)
- Selection & culling criteria (what to DELETE immediately — duplicate angles, weird geometry, off-palette, redundant filler!)
- How to sequence shots visually (eye-trace continuity, screen direction, shot-size progression, match cuts)
- Whether 110 shots in 131 seconds (~1.2s each) is TOO FAST for a documentary and what the optimal unique-image count + shot-length distribution should be.

5. SCRIPT, SADALTAGER VOICEOVER & AUDIO MIX CRITIQUE
- Critique the script wording, hook strength, hype vs substance, transitions, and AI-sounding phrasing.
- Critique the Sadaltager vocal performance (pitch, emotion, naturalness, pacing, overly dramatic moments, pronunciation).
- Critique the raw voice-only mix (missing music, SFX, room tone, dynamic breathing).

6. PRIORITIZED FIX LIST (P0 / P1 / P2)
Output a crisp, actionable table: Priority | Timestamp / Area | Exact Problem | Exact Fix | Expected Impact.

Be ruthlessly specific. Every critique must tie directly to what you actually see and hear in the video.`;

const browser = await chromium.connectOverCDP('http://127.0.0.1:9222');
const gPage = browser.contexts()[0].pages().find(p => p.url().includes('gemini.google.com'));

// 1. Switch model from Helium Medium -> Neon High
await gPage.locator('button:has-text("Helium"), button:has-text("Medium"), button:has-text("High"), button:has-text("Neon")').first().click({ timeout: 8000 });
await gPage.waitForTimeout(900);
const menuText = await gPage.evaluate(() => (document.querySelector('[role="menu"], [role="listbox"], .cdk-overlay-container')?.innerText || '').trim());
console.log('MODEL_MENU:\n' + menuText);

// Click Neon
const neonOpt = gPage.locator('.cdk-overlay-container, [role="menu"]').getByText('Neon', { exact: false }).first();
if (await neonOpt.isVisible().catch(() => false)) {
  await neonOpt.click();
  await gPage.waitForTimeout(800);
}
// Re-open if needed to check reasoning level High
const curPill = await gPage.evaluate(() => [...document.querySelectorAll('button')].map(b => (b.innerText || '').replace(/\s+/g,' ').trim()).filter(t => /Neon|Helium|Hydrogen|Carbon|High|Medium|Low/i.test(t)));
console.log('PILL_AFTER_NEON:', curPill);

if (!curPill.some(t => /High/i.test(t))) {
  await gPage.locator('button:has-text("Neon"), button:has-text("Medium"), button:has-text("Low")').first().click({ timeout: 6000 }).catch(() => {});
  await gPage.waitForTimeout(600);
  const highOpt = gPage.locator('.cdk-overlay-container, [role="menu"]').getByText('High', { exact: false }).first();
  if (await highOpt.isVisible().catch(() => false)) {
    await highOpt.click();
    await gPage.waitForTimeout(600);
  } else {
    await gPage.keyboard.press('Escape').catch(() => {});
  }
}
const finalPill = await gPage.evaluate(() => [...document.querySelectorAll('button')].map(b => (b.innerText || '').replace(/\s+/g,' ').trim()).filter(t => /Neon|Helium|Hydrogen|Carbon|High|Medium|Low/i.test(t)));
console.log('FINAL_MODEL_PILL:', finalPill);

// 2. Upload MP4 via file input (prefer video/accept=* input)
const fInput = gPage.locator('input[type="file"]').last();
await fInput.setInputFiles(VIDEO_PATH, { timeout: 20000 });
console.log('FILE_SET_WAITING_UPLOAD...');
await gPage.waitForTimeout(10000);

// Wait up to 90s for upload spinner to finish and Send button to be ready
for (let i = 0; i < 16; i++) {
  const up = await gPage.evaluate(() => ({
    txt: document.body.innerText.includes('Ep01_Chunk01') || document.body.innerText.includes('MP4') || document.body.innerText.includes('mp4'),
    chips: [...document.querySelectorAll('uploader-file-preview, .file-preview, [data-test-id*="file"], mat-chip')].map(e => (e.innerText || '').replace(/\s+/g,' ').trim()).filter(Boolean)
  }));
  console.log(`UPLOAD_POLL_${i}:`, JSON.stringify(up));
  if (up.txt && up.chips.length > 0 && !up.chips.some(c => /uploading|processing/i.test(c))) break;
  await gPage.waitForTimeout(5000);
}

// 3. Enter prompt
const composer = gPage.locator('[contenteditable="true"], textarea').first();
await composer.click();
await gPage.keyboard.insertText(PROMPT);
await gPage.waitForTimeout(1000);
await gPage.screenshot({ path: 'C:\\Users\\Madhu Sanjay\\.gemini\\antigravity\\scratch\\YouTube_Audit\\Logs\\gemini_neon_before_send.png', fullPage: false });

// 4. Send!
const sendBtn = gPage.locator('button[aria-label*="Send" i], button:has-text("Send")').last();
await sendBtn.click({ timeout: 10000 });
console.log('SEND_CLICKED — waiting for Gemini Neon High full review...');

// 5. Wait up to 6 minutes for streaming response to finish cleanly
const deadline = Date.now() + 360_000;
let lastLen = 0;
let stableHits = 0;
let finalResp = '';
await gPage.waitForTimeout(10000);
while (Date.now() < deadline) {
  await gPage.waitForTimeout(6000);
  const snap = await gPage.evaluate(() => {
    const stopVis = [...document.querySelectorAll('button')].some(b => /stop response|stop generating|^stop$/i.test((b.getAttribute('aria-label') || b.innerText || '').trim()));
    const msgs = [...document.querySelectorAll('model-response, message-content, .model-response-text')];
    const txt = msgs.length ? msgs[msgs.length - 1].innerText : '';
    return { stopVis, len: txt.length, txt };
  });
  console.log(`RESP_POLL stop=${snap.stopVis} len=${snap.len}`);
  if (!snap.stopVis && snap.len > 400) {
    if (snap.len === lastLen) {
      stableHits++;
      if (stableHits >= 2) { finalResp = snap.txt; break; }
    } else {
      lastLen = snap.len;
      stableHits = 1;
    }
  } else {
    lastLen = snap.len;
    stableHits = 0;
  }
}

await gPage.screenshot({ path: 'C:\\Users\\Madhu Sanjay\\.gemini\\antigravity\\scratch\\YouTube_Audit\\Logs\\gemini_neon_after_reply.png', fullPage: false });
if (finalResp) {
  const header = `# Gemini Neon High — Brutal Video, Retention & Anti-AI-Slop Review\n\n- **Video Reviewed:** \`Ep01_Chunk01_Sadaltager_720p_TG.mp4\` (\`2:11\`, \`110\` shots, \`Sadaltager v4\`)\n- **Model Pill Detected:** \`${finalPill.join(' | ')}\`\n- **Reviewed At:** ${new Date().toISOString()}\n- **Gemini URL:** ${gPage.url()}\n\n---\n\n`;
  fs.writeFileSync(OUT_MD, header + finalResp, 'utf8');
  console.log(`SAVED_REVIEW: ${OUT_MD} (${finalResp.length} chars)`);
} else {
  console.log('NO_FINAL_RESP_CAPTURED');
}
await browser.close();
