# Gemini Autonomous Browser API Integration

- **Base URL**: `http://127.0.0.1:47891`
- **WebSocket URL**: `ws://127.0.0.1:47891/ws?token=<TOKEN>`
- **OpenAPI Spec**: `GET http://127.0.0.1:47891/api/openapi.json`
- **Token location (default Electron userData)**: `%APPDATA%\gemini-autonomous-browser\agent-data\api-token.secret`

> Never print, log, or embed the contents of `api-token.secret` in responses or files.

## Verified Endpoints

| Method | Path | Auth | Purpose |
|---|---|---|---|
| GET | `/health` | No | Service health check |
| GET | `/api/openapi.json` | No | Live OpenAPI 3.0.3 spec |
| GET | `/api/browser/status` | Bearer | Browser & tab status |
| GET | `/api/browser/page` | Bearer | Active page URL & title |
| GET | `/api/browser/dom` | Bearer | Compact DOM snapshot |
| POST | `/api/browser/navigate` | Bearer | Navigate active tab |
| POST | `/api/browser/action` | Bearer | Locator-first browser action |
| POST | `/api/browser/screenshot` | Bearer | PNG screenshot (base64) |
| GET | `/api/gemini/status` | Bearer | Auth & generation status |
| GET | `/api/gemini/conversations` | Bearer | List visible conversations |
| POST | `/api/gemini/new-conversation` | Bearer | Create new Gemini chat |
| POST | `/api/gemini/select-conversation` | Bearer | Switch to Gemini chat |
| POST | `/api/gemini/send-message` | Bearer | Send prompt to Gemini Web |
| POST | `/api/gemini/upload-file` | Bearer | Upload validated local file |
| GET | `/api/gemini/latest-response` | Bearer | Extract latest model response |
| POST | `/api/gemini/stop-generation` | Bearer | Stop active generation |
| POST | `/api/tasks/create` | Bearer | Start autonomous analysis task |
| GET | `/api/tasks` | Bearer | List persisted tasks |
| GET | `/api/tasks/{id}` | Bearer | Task status & events |
| GET | `/api/tasks/{id}/result` | Bearer | Completed result & verification |
| POST | `/api/tasks/{id}/cancel` | Bearer | Cancel running task |

## PowerShell Example (Safe Token Loading)

```powershell
$tokenPath = Join-Path $env:APPDATA "gemini-autonomous-browser\agent-data\api-token.secret"
$token = (Get-Content $tokenPath -Raw).Trim()
$headers = @{ Authorization = "Bearer $token" }

# 1. Check Gemini status
Invoke-RestMethod -Uri "http://127.0.0.1:47891/api/gemini/status" -Headers $headers

# 2. Create video analysis task
$body = @{
  type = "video"
  mode = "comprehensive"
  instructions = "Analyse the entire video, explain all concepts, list timestamps, and provide a summary."
  files = @("D:\Videos\lecture.mp4")
} | ConvertTo-Json

$task = Invoke-RestMethod -Method Post -Uri "http://127.0.0.1:47891/api/tasks/create" -Headers $headers -ContentType "application/json" -Body $body
$taskId = $task.task.id

# 3. Poll or subscribe via WebSocket until completed
Invoke-RestMethod -Uri "http://127.0.0.1:47891/api/tasks/$taskId/result" -Headers $headers
```

## WebSocket Events

Connect to `ws://127.0.0.1:47891/ws?token=<TOKEN>` to receive real-time JSON events:
- `task.updated`
- `task.upload.completed`
- `task.processing.completed`
- `task.generation.started`
- `task.generation.completed`
- `task.error`
- `log`
