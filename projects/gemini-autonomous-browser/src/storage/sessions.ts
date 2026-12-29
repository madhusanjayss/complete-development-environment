import * as crypto from "node:crypto";
import type { FileMetadata, SessionRecord } from "../shared/types";
import { LocalDatabase } from "./database";

export class SessionStore {
  constructor(private readonly db: LocalDatabase) {}

  public create(title = "New Gemini Session", geminiConversationUrl?: string, geminiConversationId?: string): SessionRecord {
    const now = new Date().toISOString();
    const record: SessionRecord = {
      localSessionId: crypto.randomUUID(),
      geminiConversationId,
      geminiConversationUrl,
      title,
      createdAt: now,
      lastActiveAt: now,
      archived: false,
      status: "active",
      attachedFiles: [],
      taskIds: []
    };
    this.db.upsertSession(record);
    return record;
  }

  public get(localSessionId: string): SessionRecord | undefined {
    return this.db.getSessions()[localSessionId];
  }

  public list(includeArchived = false): SessionRecord[] {
    return Object.values(this.db.getSessions())
      .filter((s) => includeArchived || !s.archived)
      .sort((a, b) => b.lastActiveAt.localeCompare(a.lastActiveAt));
  }

  public rename(localSessionId: string, title: string): SessionRecord | undefined {
    const existing = this.get(localSessionId);
    if (!existing) return undefined;
    existing.title = title;
    existing.lastActiveAt = new Date().toISOString();
    this.db.upsertSession(existing);
    return existing;
  }

  public updateGeminiLink(localSessionId: string, url?: string, conversationId?: string): SessionRecord | undefined {
    const existing = this.get(localSessionId);
    if (!existing) return undefined;
    existing.geminiConversationUrl = url;
    existing.geminiConversationId = conversationId;
    existing.lastActiveAt = new Date().toISOString();
    this.db.upsertSession(existing);
    return existing;
  }

  public attachFile(localSessionId: string, file: FileMetadata): void {
    const existing = this.get(localSessionId);
    if (!existing) return;
    if (!existing.attachedFiles.some((f) => f.filePath === file.filePath)) {
      existing.attachedFiles.push(file);
    }
    existing.lastActiveAt = new Date().toISOString();
    this.db.upsertSession(existing);
  }

  public linkTask(localSessionId: string, taskId: string): void {
    const existing = this.get(localSessionId);
    if (!existing) return;
    if (!existing.taskIds.includes(taskId)) {
      existing.taskIds.push(taskId);
    }
    existing.lastActiveAt = new Date().toISOString();
    this.db.upsertSession(existing);
  }

  public archive(localSessionId: string): boolean {
    const existing = this.get(localSessionId);
    if (!existing) return false;
    existing.archived = true;
    existing.status = "archived";
    existing.lastActiveAt = new Date().toISOString();
    this.db.upsertSession(existing);
    return true;
  }

  public remove(localSessionId: string): boolean {
    return this.db.deleteSession(localSessionId);
  }
}
