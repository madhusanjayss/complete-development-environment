import * as fs from "node:fs";
import * as path from "node:path";
import type { SessionRecord, TaskRecord } from "../shared/types";

interface PersistedState {
  version: number;
  sessions: Record<string, SessionRecord>;
  tasks: Record<string, TaskRecord>;
  cache: Record<string, { value: unknown; updatedAt: string }>;
}

const INITIAL_STATE: PersistedState = {
  version: 1,
  sessions: {},
  tasks: {},
  cache: {}
};

/**
 * Atomic file-backed transactional database.
 * Uses temp-file + rename so crashes never corrupt session or task history.
 */
export class LocalDatabase {
  private readonly filePath: string;
  private state: PersistedState;

  constructor(dataDir: string, fileName = "agent-state.json") {
    fs.mkdirSync(dataDir, { recursive: true });
    this.filePath = path.join(dataDir, fileName);
    this.state = this.load();
  }

  private load(): PersistedState {
    if (!fs.existsSync(this.filePath)) {
      return structuredClone(INITIAL_STATE);
    }
    try {
      const raw = fs.readFileSync(this.filePath, "utf8");
      const parsed = JSON.parse(raw) as Partial<PersistedState>;
      return {
        version: parsed.version ?? 1,
        sessions: parsed.sessions ?? {},
        tasks: parsed.tasks ?? {},
        cache: parsed.cache ?? {}
      };
    } catch {
      const backupPath = `${this.filePath}.corrupt-${Date.now()}`;
      try {
        fs.copyFileSync(this.filePath, backupPath);
      } catch {
        // Ignore backup errors
      }
      return structuredClone(INITIAL_STATE);
    }
  }

  private flush(): void {
    const tmpPath = `${this.filePath}.tmp`;
    fs.writeFileSync(tmpPath, JSON.stringify(this.state, null, 2), "utf8");
    fs.renameSync(tmpPath, this.filePath);
  }

  public getSessions(): Record<string, SessionRecord> {
    return this.state.sessions;
  }

  public upsertSession(session: SessionRecord): void {
    this.state.sessions[session.localSessionId] = session;
    this.flush();
  }

  public deleteSession(localSessionId: string): boolean {
    if (!(localSessionId in this.state.sessions)) {
      return false;
    }
    delete this.state.sessions[localSessionId];
    this.flush();
    return true;
  }

  public getTasks(): Record<string, TaskRecord> {
    return this.state.tasks;
  }

  public upsertTask(task: TaskRecord): void {
    this.state.tasks[task.id] = task;
    this.flush();
  }

  public getCache<T>(key: string): T | undefined {
    const entry = this.state.cache[key];
    return entry ? (entry.value as T) : undefined;
  }

  public setCache(key: string, value: unknown): void {
    this.state.cache[key] = { value, updatedAt: new Date().toISOString() };
    this.flush();
  }

  public getDatabasePath(): string {
    return this.filePath;
  }
}
