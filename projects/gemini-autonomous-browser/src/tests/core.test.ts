import assert from "node:assert/strict";
import * as fs from "node:fs";
import * as os from "node:os";
import * as path from "node:path";
import { describe, it } from "node:test";
import { getSchemaForMode, validateStructuredSchema } from "../ai-studio/schemas";
import { GoogleFlowController } from "../flow/controller";
import { SecurityManager } from "../main/security/security-manager";
import { NotebookLmController } from "../notebooklm/controller";
import { inferModality, MultimodalFileInspector } from "../multimodal/file-inspector";
import { buildAnalysisPrompt } from "../orchestrator/prompt-builder";
import { TabPool } from "../orchestrator/tab-pool";
import { verifyAnalysisCompleteness } from "../orchestrator/verifier";
import { loadConfig } from "../shared/config";
import { LocalDatabase } from "../storage/database";
import { SessionStore } from "../storage/sessions";
import { TaskHistoryStore } from "../storage/task-history";

function makeTempDir(prefix: string): string {
  return fs.mkdtempSync(path.join(os.tmpdir(), prefix));
}

describe("SecurityManager", () => {
  it("generates and verifies bearer API tokens", () => {
    const dir = makeTempDir("gemini-sec-");
    const cfg = loadConfig();
    const sec = new SecurityManager(cfg, dir);
    const token = sec.getApiToken();
    assert.ok(token.length >= 32);
    assert.equal(sec.verifyApiRequest(`Bearer ${token}`), true);
    assert.equal(sec.verifyApiRequest("Bearer wrong-token"), false);
    assert.equal(sec.verifyApiRequest(undefined), false);
    fs.rmSync(dir, { recursive: true, force: true });
  });

  it("blocks sensitive account actions and redacts tokens", () => {
    const dir = makeTempDir("gemini-sec2-");
    const cfg = loadConfig();
    const sec = new SecurityManager(cfg, dir);
    assert.equal(sec.isSensitiveAction("delete my google account"), true);
    assert.equal(sec.isSensitiveAction("export cookies from chrome"), true);
    assert.equal(sec.isSensitiveAction("analyse this electronics lecture video"), false);
    assert.equal(
      sec.redactSensitive(`Authorization: Bearer ${sec.getApiToken()}`).includes(sec.getApiToken()),
      false
    );
    fs.rmSync(dir, { recursive: true, force: true });
  });
});

describe("MultimodalFileInspector", () => {
  it("infers modalities accurately", () => {
    assert.equal(inferModality(".mp4"), "video");
    assert.equal(inferModality(".mov"), "video");
    assert.equal(inferModality(".mp3"), "audio");
    assert.equal(inferModality(".png"), "image");
    assert.equal(inferModality(".pdf"), "pdf");
    assert.equal(inferModality(".docx"), "document");
  });

  it("validates existing files and rejects unsupported extensions", async () => {
    const dir = makeTempDir("gemini-file-");
    const cfg = loadConfig();
    const sec = new SecurityManager(cfg, dir);
    const inspector = new MultimodalFileInspector(sec);

    const validFile = path.join(dir, "sample.txt");
    fs.writeFileSync(validFile, "hello multimodal");
    const meta = await inspector.inspect(validFile);
    assert.equal(meta.fileName, "sample.txt");
    assert.equal(meta.accessible, true);

    const badFile = path.join(dir, "script.exe");
    fs.writeFileSync(badFile, "nope");
    await assert.rejects(() => inspector.inspect(badFile));

    fs.rmSync(dir, { recursive: true, force: true });
  });
});

describe("PromptBuilder & Verifier", () => {
  it("constructs comprehensive video analysis prompts with grounding rules", () => {
    const prompt = buildAnalysisPrompt({
      modality: "video",
      mode: "technical",
      instructions: "Identify all circuit components and explain the demonstration."
    });
    assert.match(prompt, /technical analysis/i);
    assert.match(prompt, /components/i);
    assert.match(prompt, /Do not invent information/i);
  });

  it("verifies completeness and flags missing summary or timestamps", () => {
    const shortRes = verifyAnalysisCompleteness("Too short.", "comprehensive");
    assert.equal(shortRes.verified, false);

    const missingTimeline = verifyAnalysisCompleteness(
      "This is a long enough response describing the video events without any numeric markers.",
      "timeline"
    );
    assert.equal(missingTimeline.verified, false);

    const validTimeline = verifyAnalysisCompleteness(
      "00:00 Introduction to the electronics circuit.\n01:25 Component overview and resistor values.\n03:10 Live demonstration and summary.",
      "timeline"
    );
    assert.equal(validTimeline.verified, true);
  });
});

describe("Storage (Sessions & Tasks)", () => {
  it("persists sessions and tasks atomically across instances", () => {
    const dir = makeTempDir("gemini-db-");
    const db1 = new LocalDatabase(dir);
    const sessions1 = new SessionStore(db1);
    const tasks1 = new TaskHistoryStore(db1);

    const session = sessions1.create("Electronics Lecture");
    tasks1.save({
      id: "task-1",
      type: "video",
      mode: "technical",
      state: "queued",
      sessionId: session.localSessionId,
      instructions: "Analyse video",
      files: [],
      fileMetadata: [],
      progress: 0,
      createdAt: new Date().toISOString(),
      updatedAt: new Date().toISOString(),
      events: []
    });

    const db2 = new LocalDatabase(dir);
    const sessions2 = new SessionStore(db2);
    const tasks2 = new TaskHistoryStore(db2);
    assert.equal(sessions2.get(session.localSessionId)?.title, "Electronics Lecture");
    assert.equal(tasks2.get("task-1")?.state, "queued");

    fs.rmSync(dir, { recursive: true, force: true });
  });
});

describe("Google AI Studio Schemas & 4-Tab Pool", () => {
  it("provides valid OpenAPI structured schemas for all analysis modes", () => {
    for (const mode of ["comprehensive", "educational", "technical", "timeline", "tutorial", "critical", "qa", "transcription"] as const) {
      const schema = getSchemaForMode(mode);
      const check = validateStructuredSchema(schema);
      assert.equal(check.valid, true, `Schema for mode '${mode}' should be valid`);
      assert.ok(Array.isArray(schema.propertyOrdering), `Schema for '${mode}' should include propertyOrdering`);
    }
    assert.equal(validateStructuredSchema({ type: "string" }).valid, false);
  });

  it("caps parallel execution strictly at 4 concurrent tabs", async () => {
    let inFlight = 0;
    let peak = 0;
    const mockEngine = {
      async newIsolatedPage() {
        return {
          isClosed: () => false,
          close: async () => {}
        };
      }
    } as unknown as import("../browser-engine/chromium").ChromiumEngine;

    const pool = new TabPool(mockEngine, 4);
    const items = [1, 2, 3, 4, 5, 6, 7, 8];
    const results = await pool.runBatch(items, undefined, async (n) => {
      inFlight++;
      peak = Math.max(peak, inFlight);
      await new Promise((r) => setTimeout(r, 25));
      inFlight--;
      return n * 2;
    });

    assert.equal(results.length, 8);
    assert.equal(results.every((r) => r.ok), true);
    assert.equal(peak, 4, `Expected max 4 parallel tabs, got ${peak}`);
    assert.equal(pool.getStatus().activeTabs, 0);
  });
});

describe("Google Flow Controller", () => {
  it("recognizes Google Flow URLs and exposes default flowUrl in config", () => {
    const cfg = loadConfig();
    assert.ok(cfg.flowUrl.includes("labs.google/fx/tools/flow"));
    const flow = new GoogleFlowController(cfg.flowUrl);
    assert.equal(flow.isFlowUrl("https://labs.google/fx/tools/flow"), true);
    assert.equal(flow.isFlowUrl("https://labs.google/fx/tools/flow/project/123"), true);
    assert.equal(flow.isFlowUrl("https://gemini.google.com/app"), false);
  });
});

describe("Google NotebookLM Controller", () => {
  it("recognizes NotebookLM URLs and exposes default notebookLmUrl in config", () => {
    const cfg = loadConfig();
    assert.ok(cfg.notebookLmUrl.includes("notebooklm.google.com"));
    const nlm = new NotebookLmController(cfg.notebookLmUrl);
    assert.equal(nlm.isNotebookLmUrl("https://notebooklm.google.com/"), true);
    assert.equal(nlm.isNotebookLmUrl("https://notebooklm.google.com/notebook/abc123"), true);
    assert.equal(nlm.isNotebookLmUrl("https://aistudio.google.com/prompts/new_chat"), false);
  });
});
