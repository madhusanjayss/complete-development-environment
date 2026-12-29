import * as crypto from "node:crypto";
import * as fs from "node:fs";
import * as path from "node:path";
import type { AppConfig } from "../../shared/types";
import { AppError, ErrorCodes } from "../../shared/errors";

const SENSITIVE_ACTION_PATTERNS = [
  /delete\s+(my\s+)?google\s+account/i,
  /change\s+(account\s+)?password/i,
  /disable\s+(2fa|two-factor|mfa)/i,
  /security\s+settings/i,
  /export\s+cookies/i,
  /extract\s+(session\s+)?token/i
];

export class SecurityManager {
  private readonly apiToken: string;
  private readonly config: AppConfig;
  private readonly tokenFilePath: string;

  constructor(config: AppConfig, dataDir: string) {
    this.config = config;
    fs.mkdirSync(dataDir, { recursive: true });
    this.tokenFilePath = path.join(dataDir, "api-token.secret");
    this.apiToken = this.loadOrCreateToken();
  }

  private loadOrCreateToken(): string {
    if (fs.existsSync(this.tokenFilePath)) {
      const existing = fs.readFileSync(this.tokenFilePath, "utf8").trim();
      if (existing.length >= 32) {
        return existing;
      }
    }
    const token = crypto.randomBytes(32).toString("hex");
    fs.writeFileSync(this.tokenFilePath, token, { mode: 0o600, encoding: "utf8" });
    return token;
  }

  public getApiToken(): string {
    return this.apiToken;
  }

  public getTokenFilePath(): string {
    return this.tokenFilePath;
  }

  public verifyApiRequest(authHeader: string | undefined, queryToken?: string | null): boolean {
    if (!this.config.security.requireAuthToken) {
      return true;
    }
    const bearer = authHeader?.startsWith("Bearer ") ? authHeader.slice(7).trim() : undefined;
    const candidate = bearer || queryToken || "";
    if (!candidate) {
      return false;
    }
    const expectedBuf = Buffer.from(this.apiToken, "utf8");
    const candidateBuf = Buffer.from(candidate, "utf8");
    if (expectedBuf.length !== candidateBuf.length) {
      return false;
    }
    return crypto.timingSafeEqual(expectedBuf, candidateBuf);
  }

  public validateFilePath(filePath: string): string {
    if (!filePath || typeof filePath !== "string") {
      throw new AppError(ErrorCodes.INVALID_INPUT, "A valid file path string is required.");
    }
    const resolved = path.resolve(filePath);
    if (!fs.existsSync(resolved)) {
      throw new AppError(ErrorCodes.FILE_NOT_FOUND, `File not found: ${resolved}`);
    }
    const stat = fs.statSync(resolved);
    if (!stat.isFile()) {
      throw new AppError(ErrorCodes.INVALID_INPUT, `Path is not a file: ${resolved}`);
    }
    const ext = path.extname(resolved).toLowerCase();
    if (!this.config.security.allowedFileExtensions.includes(ext)) {
      throw new AppError(
        ErrorCodes.UNSUPPORTED_FILE_FORMAT,
        `File extension '${ext || "(none)"}' is not in the allowed list.`,
        false,
        { allowedExtensions: this.config.security.allowedFileExtensions }
      );
    }
    try {
      fs.accessSync(resolved, fs.constants.R_OK);
    } catch {
      throw new AppError(ErrorCodes.FILE_NOT_ACCESSIBLE, `File is not readable: ${resolved}`);
    }
    return resolved;
  }

  public isSensitiveAction(text: string): boolean {
    return SENSITIVE_ACTION_PATTERNS.some((pattern) => pattern.test(text));
  }

  public redactSensitive(message: string): string {
    return message
      .replace(/Bearer\s+[A-Za-z0-9._-]+/gi, "Bearer [REDACTED]")
      .replace(new RegExp(this.apiToken, "g"), "[REDACTED_TOKEN]");
  }

  public isAllowedOriginHost(host: string): boolean {
    const normalized = host.toLowerCase();
    return normalized === "127.0.0.1" || normalized === "localhost" || normalized === "::1";
  }
}
