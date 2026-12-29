import type { TaskRecord, TaskState } from "../shared/types";
import { LocalDatabase } from "./database";

export class TaskHistoryStore {
  constructor(private readonly db: LocalDatabase) {}

  public save(task: TaskRecord): void {
    task.updatedAt = new Date().toISOString();
    this.db.upsertTask(task);
  }

  public get(taskId: string): TaskRecord | undefined {
    return this.db.getTasks()[taskId];
  }

  public list(filter?: { state?: TaskState; limit?: number }): TaskRecord[] {
    let items = Object.values(this.db.getTasks()).sort((a, b) =>
      b.createdAt.localeCompare(a.createdAt)
    );
    if (filter?.state) {
      items = items.filter((t) => t.state === filter.state);
    }
    if (filter?.limit && filter.limit > 0) {
      items = items.slice(0, filter.limit);
    }
    return items;
  }
}
