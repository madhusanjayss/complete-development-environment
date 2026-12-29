import { createRequire } from 'node:module';
const require = createRequire(import.meta.url);
const { chromium } = require('C:\\Users\\Madhu Sanjay\\.gemini\\antigravity\\scratch\\gemini-autonomous-browser\\node_modules\\playwright-core');
const browser = await chromium.connectOverCDP('http://127.0.0.1:9223');
const pages = browser.contexts()[0].pages();
console.log('PAGES:', pages.map(p => ({ url: p.url().slice(0, 100), title: '' })));
await browser.close();
