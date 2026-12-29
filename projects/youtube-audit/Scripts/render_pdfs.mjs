import fs from 'node:fs';
import path from 'node:path';
import { execFileSync } from 'node:child_process';

const BASE = 'C:\\Users\\Madhu Sanjay\\.gemini\\antigravity\\scratch\\YouTube_Audit';
const PDF_DIR = path.join(BASE, 'PDF_Reports');
const HTML_DIR = path.join(BASE, 'Logs', 'html_tmp');
fs.mkdirSync(PDF_DIR, { recursive: true });
fs.mkdirSync(HTML_DIR, { recursive: true });

// Find Edge or Chrome
const browserCandidates = [
  'C:\\Program Files (x86)\\Microsoft\\Edge\\Application\\msedge.exe',
  'C:\\Program Files\\Microsoft\\Edge\\Application\\msedge.exe',
  'C:\\Program Files\\Google\\Chrome\\Application\\chrome.exe'
];
const BROWSER = browserCandidates.find((p) => fs.existsSync(p));
if (!BROWSER) throw new Error('Neither Edge nor Chrome found for headless PDF rendering.');

function escapeHtml(s) {
  return s.replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;');
}

function inlineMd(text) {
  let s = escapeHtml(text);
  // inline code
  s = s.replace(/`([^`]+)`/g, '<code>$1</code>');
  // bold+italic / bold / italic
  s = s.replace(/\*\*\*([^*]+)\*\*\*/g, '<strong><em>$1</em></strong>');
  s = s.replace(/\*\*([^*]+)\*\*/g, '<strong>$1</strong>');
  s = s.replace(/\*([^*]+)\*/g, '<em>$1</em>');
  // markdown links [text](url)
  s = s.replace(/\[([^\]]+)\]\((https?:\/\/[^\s)]+)\)/g, '<a href="$2">$1</a>');
  // bare URLs (avoid inside href/tags)
  s = s.replace(/(^|[\s(>])(https?:\/\/[^\s<)]+)/g, '$1<a href="$2">$2</a>');
  // escaped dollar signs \$ -> $
  s = s.replace(/\\\$/g, '$');
  // checkboxes
  s = s.replace(/\[x\]/gi, '&#9745;').replace(/\[ \]/g, '&#9744;');
  return s;
}

function mdToHtml(md) {
  const lines = md.replace(/\r\n/g, '\n').split('\n');
  let out = [];
  let i = 0;
  let inCode = false;
  let codeBuf = [];
  while (i < lines.length) {
    const line = lines[i];
    if (line.trim().startsWith('```')) {
      if (!inCode) {
        inCode = true; codeBuf = []; i++; continue;
      } else {
        out.push(`<pre><code>${escapeHtml(codeBuf.join('\n'))}</code></pre>`);
        inCode = false; i++; continue;
      }
    }
    if (inCode) { codeBuf.push(line); i++; continue; }

    if (!line.trim()) { i++; continue; }
    if (/^---+$/.test(line.trim())) { out.push('<hr>'); i++; continue; }

    // headings
    const hm = line.match(/^(#{1,4})\s+(.*)$/);
    if (hm) {
      const lvl = hm[1].length;
      out.push(`<h${lvl}>${inlineMd(hm[2])}</h${lvl}>`);
      i++; continue;
    }

    // blockquote
    if (line.startsWith('>')) {
      const bq = [];
      while (i < lines.length && lines[i].startsWith('>')) {
        bq.push(lines[i].replace(/^>\s?/, ''));
        i++;
      }
      out.push(`<blockquote>${bq.map((l) => `<p>${inlineMd(l)}</p>`).join('')}</blockquote>`);
      continue;
    }

    // markdown table
    if (line.includes('|') && i + 1 < lines.length && /^\s*\|?[\s:|-]+\|/.test(lines[i + 1])) {
      const parseRow = (r) => r.trim().replace(/^\|/, '').replace(/\|$/, '').split('|').map((c) => c.trim());
      const headers = parseRow(line);
      const aligns = parseRow(lines[i + 1]).map((c) => {
        if (c.startsWith(':') && c.endsWith(':')) return 'center';
        if (c.endsWith(':')) return 'right';
        return 'left';
      });
      i += 2;
      let t = '<div class="table-wrap"><table><thead><tr>';
      headers.forEach((h, idx) => { t += `<th style="text-align:${aligns[idx] || 'left'}">${inlineMd(h)}</th>`; });
      t += '</tr></thead><tbody>';
      while (i < lines.length && lines[i].includes('|') && lines[i].trim() !== '') {
        const cols = parseRow(lines[i]);
        t += '<tr>';
        headers.forEach((_, idx) => { t += `<td style="text-align:${aligns[idx] || 'left'}">${inlineMd(cols[idx] ?? '')}</td>`; });
        t += '</tr>';
        i++;
      }
      t += '</tbody></table></div>';
      out.push(t);
      continue;
    }

    // unordered list
    if (/^\s*[-*]\s+/.test(line)) {
      out.push('<ul>');
      while (i < lines.length && /^\s*[-*]\s+/.test(lines[i])) {
        out.push(`<li>${inlineMd(lines[i].replace(/^\s*[-*]\s+/, ''))}</li>`);
        i++;
      }
      out.push('</ul>');
      continue;
    }

    // ordered list
    if (/^\s*\d+\.\s+/.test(line)) {
      out.push('<ol>');
      while (i < lines.length && /^\s*\d+\.\s+/.test(lines[i])) {
        out.push(`<li>${inlineMd(lines[i].replace(/^\s*\d+\.\s+/, ''))}</li>`);
        i++;
      }
      out.push('</ol>');
      continue;
    }

    // paragraph
    const p = [];
    while (i < lines.length && lines[i].trim() && !lines[i].startsWith('#') && !lines[i].startsWith('>') && !lines[i].trim().startsWith('```') && !/^---+$/.test(lines[i].trim()) && !/^\s*[-*]\s+/.test(lines[i]) && !/^\s*\d+\.\s+/.test(lines[i])) {
      if (lines[i].includes('|') && i + 1 < lines.length && /^\s*\|?[\s:|-]+\|/.test(lines[i + 1])) break;
      p.push(lines[i]);
      i++;
    }
    out.push(`<p>${inlineMd(p.join(' '))}</p>`);
  }
  return out.join('\n');
}

function wrapHtml(title, bodyHtml) {
  return `<!doctype html>
<html lang="en">
<head>
<meta charset="utf-8">
<title>${escapeHtml(title)}</title>
<style>
  @page { size: A4; margin: 14mm 12mm 14mm 12mm; }
  body {
    font-family: "Segoe UI", -apple-system, BlinkMacSystemFont, Arial, sans-serif;
    font-size: 9.2pt; line-height: 1.45; color: #18202c; margin: 0;
  }
  .doc-banner {
    background: linear-gradient(135deg, #0f172a 0%, #1e293b 100%);
    color: #f8fafc; padding: 14px 18px; border-radius: 6px; margin-bottom: 14px;
    border-left: 5px solid #f59e0b;
  }
  .doc-banner .kicker { font-size: 7.5pt; letter-spacing: 1.2px; text-transform: uppercase; color: #fbbf24; font-weight: 700; }
  .doc-banner .btitle { font-size: 13pt; font-weight: 700; margin-top: 2px; }
  h1 { font-size: 15pt; color: #0f172a; border-bottom: 2px solid #0f172a; padding-bottom: 4px; margin: 14px 0 8px; }
  h2 { font-size: 11.5pt; color: #0f172a; border-bottom: 1px solid #cbd5e1; padding-bottom: 3px; margin: 14px 0 6px; page-break-after: avoid; }
  h3 { font-size: 9.8pt; color: #1e3a5f; margin: 10px 0 4px; page-break-after: avoid; }
  h4 { font-size: 9pt; color: #334155; margin: 8px 0 3px; }
  p { margin: 4px 0 6px; }
  ul, ol { margin: 3px 0 7px 18px; padding: 0; }
  li { margin: 2px 0; }
  hr { border: none; border-top: 1px solid #e2e8f0; margin: 12px 0; }
  blockquote {
    background: #fffbeb; border-left: 3.5px solid #f59e0b; padding: 7px 11px; margin: 8px 0;
    border-radius: 0 4px 4px 0; color: #3b2f13; page-break-inside: avoid;
  }
  code { font-family: Consolas, "Courier New", monospace; background: #f1f5f9; padding: 1px 4px; border-radius: 3px; font-size: 8.2pt; }
  pre { background: #0f172a; color: #e2e8f0; padding: 9px 11px; border-radius: 5px; font-size: 7.7pt; white-space: pre-wrap; word-break: break-word; page-break-inside: avoid; }
  pre code { background: transparent; color: inherit; padding: 0; }
  .table-wrap { margin: 7px 0 10px; }
  table { width: 100%; border-collapse: collapse; font-size: 7.4pt; table-layout: auto; }
  thead { display: table-header-group; }
  tr { page-break-inside: avoid; }
  th { background: #0f172a; color: #ffffff; font-weight: 600; padding: 4px 5px; border: 1px solid #0f172a; }
  td { padding: 3.5px 5px; border: 1px solid #cbd5e1; vertical-align: top; word-break: break-word; }
  tbody tr:nth-child(even) td { background: #f8fafc; }
  a { color: #1d4ed8; text-decoration: none; word-break: break-all; }
  .page-break { page-break-before: always; }
</style>
</head>
<body>
<div class="doc-banner">
  <div class="kicker">Autonomous YouTube Channel Research &amp; Content Selection &bull; Phase 1</div>
  <div class="btitle">${escapeHtml(title)}</div>
</div>
${bodyHtml}
</body>
</html>`;
}

const docs = [
  { name: '01_Environment_and_Skills_Audit', title: 'Environment & Skills Dependency Audit', src: path.join(BASE, 'Data', 'environment_audit.md') },
  { name: '02_Competitor_Audit_15_Channels', title: '15-Channel Competitor & Growth Audit', src: path.join(BASE, 'Comparison_Reports', 'competitor_audit_15_channels.md') },
  { name: '03_NotebookLM_and_Gemini_Research', title: 'NotebookLM & Gemini Research Extraction', src: [path.join(BASE, 'NotebookLM_Research', 'notebooklm_extraction.md'), path.join(BASE, 'Gemini_Research', 'gemini_synthesis.md')] },
  { name: '04_Reference_Selection_Top5_Videos', title: 'Shortlisted References & Verified Top-5 Videos', src: path.join(BASE, 'Final_Selection', 'reference_selection_and_top5.md') },
  { name: '05_AI_Production_Feasibility', title: 'AI Video Production Feasibility Report', src: path.join(BASE, 'Comparison_Reports', 'ai_production_feasibility.md') },
  { name: '06_Three_Channel_Strategy_45_Topics', title: 'Three-Channel Strategy & 45 Ranked Topics', src: path.join(BASE, 'Final_Selection', 'three_channel_strategy.md') },
  { name: '07_Final_Recommendation_Report', title: 'Final Phase 1 Recommendation Report', src: path.join(BASE, 'Final_Selection', 'final_recommendation_report.md') }
];

function renderPdf(htmlPath, pdfPath) {
  const fileUrl = 'file:///' + htmlPath.replace(/\\/g, '/').replace(/ /g, '%20');
  execFileSync(BROWSER, [
    '--headless=new',
    '--disable-gpu',
    '--no-pdf-header-footer',
    `--print-to-pdf=${pdfPath}`,
    fileUrl
  ], { stdio: 'ignore', timeout: 60000 });
}

const masterParts = [];
for (const d of docs) {
  const srcs = Array.isArray(d.src) ? d.src : [d.src];
  const combinedMd = srcs.map((p) => fs.readFileSync(p, 'utf8')).join('\n\n---\n\n');
  const body = mdToHtml(combinedMd);
  masterParts.push(body);
  const htmlPath = path.join(HTML_DIR, `${d.name}.html`);
  const pdfPath = path.join(PDF_DIR, `${d.name}.pdf`);
  fs.writeFileSync(htmlPath, wrapHtml(d.title, body), 'utf8');
  renderPdf(htmlPath, pdfPath);
  const sz = fs.statSync(pdfPath).size;
  console.log(`Generated PDF: ${d.name}.pdf (${(sz / 1024).toFixed(1)} KB)`);
}

// Master combined report
const masterHtml = wrapHtml(
  'Master Phase 1 Report — All Deliverables (2026-12-29)',
  masterParts.join('\n<div class="page-break"></div>\n')
);
const masterHtmlPath = path.join(HTML_DIR, 'YouTube_Phase1_Master_Report.html');
const masterPdfPath = path.join(PDF_DIR, 'YouTube_Phase1_Master_Report.pdf');
fs.writeFileSync(masterHtmlPath, masterHtml, 'utf8');
renderPdf(masterHtmlPath, masterPdfPath);
console.log(`Generated MASTER PDF: YouTube_Phase1_Master_Report.pdf (${(fs.statSync(masterPdfPath).size / 1024).toFixed(1)} KB)`);
console.log(`Rendered with browser: ${BROWSER}`);
