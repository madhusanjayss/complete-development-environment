import { spawn } from 'node:child_process';
import fs from 'node:fs';
const proc = spawn('C:\\Program Files\\nodejs\\node.exe', ['C:\\Users\\Madhu Sanjay\\.gemini\\antigravity\\scratch\\chrome-aistudio-mcp\\server.mjs'], { stdio: ['pipe', 'pipe', 'pipe'] });
let out = '';
proc.stdout.on('data', d => { out += d.toString(); });
const send = obj => proc.stdin.write(JSON.stringify(obj) + '\n');
send({ jsonrpc: '2.0', id: 1, method: 'initialize', params: { protocolVersion: '2024-11-05', capabilities: {}, clientInfo: { name: 'check', version: '1.0' } } });
send({ jsonrpc: '2.0', id: 2, method: 'tools/call', params: { name: 'chrome_launch', arguments: {} } });
send({ jsonrpc: '2.0', id: 3, method: 'tools/call', params: { name: 'chrome_status', arguments: {} } });
await new Promise(r => setTimeout(r, 8000));
proc.kill();
for (const l of out.trim().split('\n')) {
  const j = JSON.parse(l);
  if (j.id >= 2) console.log(`ID=${j.id}:`, j.result?.content?.[0]?.text || j.error);
}
