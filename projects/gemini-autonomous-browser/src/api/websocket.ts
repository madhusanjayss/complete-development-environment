import type { Server as HttpServer } from "node:http";
import { WebSocketServer, WebSocket } from "ws";
import type { SecurityManager } from "../main/security/security-manager";
import type { AgentEvent } from "../shared/types";

export class AgentWebSocketServer {
  private wss: WebSocketServer | null = null;

  constructor(private readonly security: SecurityManager) {}

  public attach(server: HttpServer): void {
    this.wss = new WebSocketServer({ server, path: "/ws" });

    this.wss.on("connection", (ws, req) => {
      const url = new URL(req.url || "/", "http://127.0.0.1");
      const queryToken = url.searchParams.get("token");
      const authHeader = req.headers["authorization"];

      if (!this.security.verifyApiRequest(typeof authHeader === "string" ? authHeader : undefined, queryToken)) {
        ws.close(1008, "Unauthorized");
        return;
      }

      ws.send(
        JSON.stringify({
          type: "log",
          timestamp: new Date().toISOString(),
          payload: { message: "Connected to Gemini Autonomous Browser WebSocket." }
        } satisfies AgentEvent)
      );
    });
  }

  public broadcast(event: AgentEvent): void {
    if (!this.wss) return;
    const serialized = JSON.stringify(event);
    for (const client of this.wss.clients) {
      if (client.readyState === WebSocket.OPEN) {
        client.send(serialized);
      }
    }
  }

  public close(): void {
    this.wss?.close();
    this.wss = null;
  }
}
