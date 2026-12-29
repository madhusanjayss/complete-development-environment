# Gemini Autonomous Browser API Integration

- **Base URL**: `http://127.0.0.1:47891`
- **WebSocket URL**: `ws://127.0.0.1:47891/ws?token=<TOKEN>`
- **OpenAPI Spec**: `GET http://127.0.0.1:47891/api/openapi.json`
- **Token location**: `%APPDATA%\gemini-autonomous-browser\agent-data\api-token.secret`

> Never print, log, or embed the contents of `api-token.secret` in responses or files.

## Verified Endpoints

| Method | Path | Auth | Purpose |
|---|---|---|---|
| GET | `/health` | No | Service health check |
| GET | `/api/openapi.json` | No | Live OpenAPI 3.0.3 spec |
| GET | `/api/pool/status` | Bearer | 4-tab parallel worker pool status |
| GET | `/api/aistudio/status` | Bearer | AI Studio auth, live token count, quota limit flag |
| POST | `/api/aistudio/analyze` | Bearer | Primary video analysis in AI Studio (auto-fallback to Gemini Web on limit) |
| POST | `/api/pipeline/analyze-and-synthesize` | Bearer | Stage 1 AI Studio structured analysis → Stage 2 Gemini Web story/guidance |
| POST | `/api/tasks/batch` | Bearer | Parallel analysis of up to 4 videos across 4 tabs + optional combined Gemini Web synthesis |
| GET | `/api/gemini/status` | Bearer | Gemini Web auth & generation status |
| POST | `/api/gemini/send-message` | Bearer | Send prompt to Gemini Web |
| GET | `/api/gemini/latest-response` | Bearer | Extract latest Gemini Web response |
| POST | `/api/tasks/create` | Bearer | Legacy/direct Gemini Web task |
| GET | `/api/tasks` | Bearer | List persisted tasks |
| GET | `/api/tasks/{id}` | Bearer | Task status & events |
| GET | `/api/tasks/{id}/result` | Bearer | Task result & verification |
| POST | `/api/tasks/{id}/cancel` | Bearer | Cancel running task |

## PowerShell Examples (Safe Token Loading)

```powershell
$tokenPath = Join-Path $env:APPDATA "gemini-autonomous-browser\agent-data\api-token.secret"
$token = (Get-Content $tokenPath -Raw).Trim()
$headers = @{ Authorization = "Bearer $token" }

# 1. Single video: AI Studio (Structured Outputs + System Instructions) → Gemini Web story/guidance
$singleBody = @{
  filePath = "D:\Videos\lecture.mp4"
  mode = "comprehensive"
  provider = "auto"
  instructions = "Explain everything, list components and timestamps, and summarize."
  useStructuredOutput = $true
  synthesizeWithGeminiWeb = $true
  synthesisGoal = "Turn the findings into a clear story and actionable work plan."
} | ConvertTo-Json
Invoke-RestMethod -Method Post -Uri "http://127.0.0.1:47891/api/pipeline/analyze-and-synthesize" -Headers $headers -ContentType "application/json" -Body $singleBody

# 2. Parallel batch: up to 4 videos simultaneously across 4 tabs
$batchBody = @{
  videos = @(
    @{ filePath = "D:\Videos\v1.mp4"; mode = "comprehensive"; instructions = "Summarize v1" },
    @{ filePath = "D:\Videos\v2.mp4"; mode = "comprehensive"; instructions = "Summarize v2" },
    @{ filePath = "D:\Videos\v3.mp4"; mode = "comprehensive"; instructions = "Summarize v3" },
    @{ filePath = "D:\Videos\v4.mp4"; mode = "comprehensive"; instructions = "Summarize v4" }
  )
  synthesizeCombinedInGeminiWeb = $true
  synthesisGoal = "Combine all 4 videos into one unified guide."
} | ConvertTo-Json -Depth 5
Invoke-RestMethod -Method Post -Uri "http://127.0.0.1:47891/api/tasks/batch" -Headers $headers -ContentType "application/json" -Body $batchBody
```
