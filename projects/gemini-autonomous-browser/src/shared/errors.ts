export const ErrorCodes = {
  INVALID_INPUT: "INVALID_INPUT",
  UNAUTHORIZED: "UNAUTHORIZED",
  FORBIDDEN_ACTION: "FORBIDDEN_ACTION",
  FILE_NOT_FOUND: "FILE_NOT_FOUND",
  FILE_NOT_ACCESSIBLE: "FILE_NOT_ACCESSIBLE",
  UNSUPPORTED_FILE_FORMAT: "UNSUPPORTED_FILE_FORMAT",
  FILE_TOO_LARGE: "FILE_TOO_LARGE",
  BROWSER_NOT_READY: "BROWSER_NOT_READY",
  CDP_CONNECTION_FAILED: "CDP_CONNECTION_FAILED",
  AUTH_REQUIRED: "AUTH_REQUIRED",
  GEMINI_UNAVAILABLE: "GEMINI_UNAVAILABLE",
  ELEMENT_NOT_FOUND: "ELEMENT_NOT_FOUND",
  UPLOAD_FAILED: "UPLOAD_FAILED",
  PROCESSING_TIMEOUT: "PROCESSING_TIMEOUT",
  GENERATION_TIMEOUT: "GENERATION_TIMEOUT",
  TOKEN_LIMIT_REACHED: "TOKEN_LIMIT_REACHED",
  EMPTY_RESPONSE: "EMPTY_RESPONSE",
  INCOMPLETE_RESPONSE: "INCOMPLETE_RESPONSE",
  CONVERSATION_NOT_FOUND: "CONVERSATION_NOT_FOUND",
  TASK_NOT_FOUND: "TASK_NOT_FOUND",
  TASK_CANCELLED: "TASK_CANCELLED",
  INTERNAL_ERROR: "INTERNAL_ERROR"
} as const;

export type ErrorCode = (typeof ErrorCodes)[keyof typeof ErrorCodes];

export class AppError extends Error {
  public readonly code: ErrorCode;
  public readonly recoverable: boolean;
  public readonly details?: unknown;

  constructor(code: ErrorCode, message: string, recoverable = false, details?: unknown) {
    super(message);
    this.name = "AppError";
    this.code = code;
    this.recoverable = recoverable;
    this.details = details;
  }

  toJSON() {
    return {
      code: this.code,
      message: this.message,
      recoverable: this.recoverable,
      details: this.details
    };
  }
}
