import { execFile } from "node:child_process";
import * as fs from "node:fs";
import * as path from "node:path";
import { promisify } from "node:util";
import type { FileMetadata, ModalityType } from "../shared/types";
import { SecurityManager } from "../main/security/security-manager";

const execFileAsync = promisify(execFile);

const MIME_MAP: Record<string, string> = {
  ".mp4": "video/mp4",
  ".mov": "video/quicktime",
  ".webm": "video/webm",
  ".mkv": "video/x-matroska",
  ".avi": "video/x-msvideo",
  ".mp3": "audio/mpeg",
  ".wav": "audio/wav",
  ".m4a": "audio/mp4",
  ".ogg": "audio/ogg",
  ".flac": "audio/flac",
  ".png": "image/png",
  ".jpg": "image/jpeg",
  ".jpeg": "image/jpeg",
  ".webp": "image/webp",
  ".gif": "image/gif",
  ".pdf": "application/pdf",
  ".txt": "text/plain",
  ".md": "text/markdown",
  ".csv": "text/csv",
  ".doc": "application/msword",
  ".docx": "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
};

export function inferModality(extension: string): ModalityType {
  const ext = extension.toLowerCase();
  if ([".mp4", ".mov", ".webm", ".mkv", ".avi"].includes(ext)) return "video";
  if ([".mp3", ".wav", ".m4a", ".ogg", ".flac"].includes(ext)) return "audio";
  if ([".png", ".jpg", ".jpeg", ".webp", ".gif"].includes(ext)) return "image";
  if (ext === ".pdf") return "pdf";
  return "document";
}

export class MultimodalFileInspector {
  constructor(private readonly security: SecurityManager) {}

  public async inspect(filePath: string): Promise<FileMetadata> {
    const resolved = this.security.validateFilePath(filePath);
    const stat = fs.statSync(resolved);
    const extension = path.extname(resolved).toLowerCase();
    const modality = inferModality(extension);

    const metadata: FileMetadata = {
      filePath: resolved,
      fileName: path.basename(resolved),
      extension,
      sizeBytes: stat.size,
      sizeMb: Number((stat.size / (1024 * 1024)).toFixed(2)),
      modality,
      mimeType: MIME_MAP[extension] || "application/octet-stream",
      accessible: true
    };

    if (modality === "video" || modality === "audio") {
      const probe = await this.probeMedia(resolved);
      Object.assign(metadata, probe);
    }

    return metadata;
  }

  private async probeMedia(filePath: string): Promise<Partial<FileMetadata>> {
    try {
      const { stdout } = await execFileAsync(
        "ffprobe",
        ["-v", "quiet", "-print_format", "json", "-show_format", "-show_streams", filePath],
        { timeout: 15_000 }
      );
      const parsed = JSON.parse(stdout) as {
        format?: { duration?: string };
        streams?: Array<{
          codec_type?: string;
          codec_name?: string;
          width?: number;
          height?: number;
        }>;
      };
      const videoStream = parsed.streams?.find((s) => s.codec_type === "video");
      const audioStream = parsed.streams?.find((s) => s.codec_type === "audio");
      const duration = parsed.format?.duration ? Number.parseFloat(parsed.format.duration) : undefined;

      return {
        ffprobeAvailable: true,
        durationSeconds: Number.isFinite(duration) ? Number(duration!.toFixed(2)) : undefined,
        width: videoStream?.width,
        height: videoStream?.height,
        codec: videoStream?.codec_name ?? audioStream?.codec_name,
        hasAudio: Boolean(audioStream)
      };
    } catch {
      return { ffprobeAvailable: false };
    }
  }
}
