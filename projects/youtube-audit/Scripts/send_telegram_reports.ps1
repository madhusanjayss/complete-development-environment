# Secure Telegram Delivery Script (Windows PowerShell 5.1)
# Reads DPAPI-encrypted bot token from %LOCALAPPDATA%\YouTube_Audit\telegram.dpapi.json
# Never prints, logs, or stores plaintext credentials.
$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Net.Http

$base = 'C:\Users\Madhu Sanjay\.gemini\antigravity\scratch\YouTube_Audit'
$secFile = Join-Path $env:LOCALAPPDATA 'YouTube_Audit\telegram.dpapi.json'
if (-not (Test-Path $secFile)) { throw "Secure Telegram config missing at $secFile" }

$cfg = Get-Content $secFile -Raw | ConvertFrom-Json
$chatId = [string]$cfg.chatId
$secStr = ConvertTo-SecureString $cfg.encryptedToken
$bstr = [System.Runtime.InteropServices.Marshal]::SecureStringToBSTR($secStr)
$tgToken = [System.Runtime.InteropServices.Marshal]::PtrToStringAuto($bstr)
[System.Runtime.InteropServices.Marshal]::ZeroFreeBSTR($bstr)

$apiBase = "https://api.telegram.org/bot$tgToken"
$deliveryLog = @()

function Send-TgText([string]$text) {
    $payload = @{ chat_id = $chatId; text = $text; disable_web_page_preview = $true } | ConvertTo-Json -Depth 2
    $bytes = [System.Text.Encoding]::UTF8.GetBytes($payload)
    $res = Invoke-RestMethod -Method Post -Uri "$apiBase/sendMessage" -ContentType 'application/json; charset=utf-8' -Body $bytes -TimeoutSec 30
    return $res.result.message_id
}

function Send-TgDocument([string]$filePath, [string]$caption) {
    $client = New-Object System.Net.Http.HttpClient
    $client.Timeout = [TimeSpan]::FromSeconds(120)
    $form = New-Object System.Net.Http.MultipartFormDataContent
    $form.Add((New-Object System.Net.Http.StringContent($chatId)), 'chat_id')
    if ($caption) {
        $form.Add((New-Object System.Net.Http.StringContent($caption)), 'caption')
    }
    $fileBytes = [System.IO.File]::ReadAllBytes($filePath)
    $fileContent = New-Object System.Net.Http.ByteArrayContent -ArgumentList (,$fileBytes)
    $fileContent.Headers.ContentType = [System.Net.Http.Headers.MediaTypeHeaderValue]::Parse('application/octet-stream')
    $fileName = [System.IO.Path]::GetFileName($filePath)
    $form.Add($fileContent, 'document', $fileName)
    $resp = $client.PostAsync("$apiBase/sendDocument", $form).GetAwaiter().GetResult()
    $body = $resp.Content.ReadAsStringAsync().GetAwaiter().GetResult()
    $client.Dispose()
    $parsed = $body | ConvertFrom-Json
    if (-not $parsed.ok) { throw "Telegram sendDocument failed for ${fileName}: $($parsed.description)" }
    return $parsed.result.message_id
}

try {
    # 1. Completed research summary
    $summary = @"
✅ PHASE 1 COMPLETE — YouTube Channel Research & Content Selection
Date: 2026-12-29 | Videos Created: 0 (Stopped at Phase 1 Gate)

🔍 15-CHANNEL AUDIT (Weighted Score / 100):
#1 Asianometry — 90.50 (4.64M/30d, 4.74x subs, 23m avg)
#2 How Money Works — 88.00 (8.62M/30d, 4.79x subs, 20m avg)
#3 Modern MBA — 85.20 (812K/30d, +10K subs/mo, 40m avg)
#4 Astrum — 84.15 (10.69M/28d, 3.65x subs, 28m avg)
#5 IMPERIAL — 82.80 (917K/30d, 1.08M avg/vid, 20m avg)
#6 Plainly Difficult — 82.60 (3.53M/30d, 95/100 AI feas.)
#7 Core Dumped — 82.00 (518K subs, 98/100 AI feas.)

🎯 SHORTLISTED REFERENCES (Top 5 live-verified on YouTube):
• #1 Primary: Asianometry (@Asianometry) — 17–26m evergreen hits
• #2 Secondary: How Money Works (@HowMoneyWorks) — 15–29m high-RPM economics

📚 NOTEBOOKLM:
• Created live notebook & processed 11/11 sources (15-channel dossier + 10 verified YouTube videos).
• Note: Chat synthesis & Gemini Web run logged honestly as BLOCKED_RECOVERABLE (GAB tabCount: 0). Prompt packages saved for 1-click re-run.
"@
    $mid = Send-TgText $summary
    $deliveryLog += [ordered]@{ type = 'text'; item = 'phase1_summary'; ok = $true; message_id = $mid }
    Write-Output "Sent summary (msg_id=$mid)"

    # 2. Send PDF Reports
    $pdfs = @(
        @{ path = "$base\PDF_Reports\YouTube_Phase1_Master_Report.pdf"; cap = '📘 MASTER Phase 1 Report (All 7 Deliverables Combined)' },
        @{ path = "$base\PDF_Reports\02_Competitor_Audit_15_Channels.pdf"; cap = '📊 15-Channel Competitor & Growth Audit' },
        @{ path = "$base\PDF_Reports\04_Reference_Selection_Top5_Videos.pdf"; cap = '🎯 Reference Selection & Live-Verified Top 5 Videos' },
        @{ path = "$base\PDF_Reports\06_Three_Channel_Strategy_45_Topics.pdf"; cap = '🧭 Three-Channel Strategy & 45 Ranked Original Topics' },
        @{ path = "$base\PDF_Reports\07_Final_Recommendation_Report.pdf"; cap = '🏆 Final Recommendation & Phase 1 Gate Checklist' }
    )
    foreach ($p in $pdfs) {
        $mid = Send-TgDocument $p.path $p.cap
        $deliveryLog += [ordered]@{ type = 'pdf'; item = [System.IO.Path]::GetFileName($p.path); ok = $true; message_id = $mid }
        Write-Output "Sent $([System.IO.Path]::GetFileName($p.path)) (msg_id=$mid)"
        Start-Sleep -Milliseconds 600
    }

    # 3. Send Structured CSV & JSON Data Files
    $dataFiles = @(
        @{ path = "$base\Data\channels_15.csv"; cap = '📈 Structured Dataset: 15 Channels (CSV)' },
        @{ path = "$base\Data\channels_15.json"; cap = '🧾 Structured Dataset: 15 Channels (JSON)' },
        @{ path = "$base\Research\Channel_01\Metadata\top5_videos.json"; cap = '🎬 Asianometry Top 5 Verified Videos (JSON)' },
        @{ path = "$base\Research\Channel_02\Metadata\top5_videos.json"; cap = '💰 How Money Works Top 5 Verified Videos (JSON)' },
        @{ path = "$base\NotebookLM_Research\source_register.json"; cap = '📚 NotebookLM Source Register (11/11 Processed)' }
    )
    foreach ($df in $dataFiles) {
        $mid = Send-TgDocument $df.path $df.cap
        $deliveryLog += [ordered]@{ type = 'data'; item = [System.IO.Path]::GetFileName($df.path); ok = $true; message_id = $mid }
        Write-Output "Sent $([System.IO.Path]::GetFileName($df.path)) (msg_id=$mid)"
        Start-Sleep -Milliseconds 600
    }

    # 4. Final recommendation message
    $rec = @"
🏆 FINAL RECOMMENDATION — WHICH CHANNEL TO LAUNCH FIRST

1️⃣ Channel 1 (Reference-Based): THE BOTTLENECK LEDGER
• Ref: Asianometry | AI Feas: 94/100 | Very High B2B/Tech RPM
• Best for: Lowest-risk, fastest proof-of-pipeline & massive evergreen runway.

2️⃣ Channel 3 (Completely Original): NULL RESULT
• Niche: Forensic autopsies of failed science, retracted papers & broken standards
• AI Feas: 98/100 | Blue-Ocean Competition Moat (92+/100!)
• Best for: Maximum originality + Day-1 readiness via educational-animation-skill (#000000 SVG engine).

3️⃣ Channel 2 (Hybrid): MARGIN MECHANICS
• Blend: Asianometry + How Money Works + Core Dumped dual-view diagrams
• Best for: Highest long-term revenue ceiling (launch after pipeline is proven).

⏸️ STOPPED AT PHASE 1 GATE.
Reply to approve Phase 2, pick your pilot channel (#1 or #3 recommended), and authorize installing Python 3.12, FFmpeg & yt-dlp.
"@
    $mid = Send-TgText $rec
    $deliveryLog += [ordered]@{ type = 'text'; item = 'final_recommendation'; ok = $true; message_id = $mid }
    Write-Output "Sent final recommendation (msg_id=$mid)"
}
finally {
    $tgToken = $null
    $apiBase = $null
}

$logPath = "$base\Logs\telegram_delivery_log.json"
@{
    delivered_at = (Get-Date).ToString('o')
    bot_username = '@YTAIAnalyzerbot'
    total_items = $deliveryLog.Count
    deliveries = $deliveryLog
} | ConvertTo-Json -Depth 4 | Set-Content -Path $logPath -Encoding UTF8
Write-Output "Saved Telegram delivery log: $logPath ($($deliveryLog.Count) items delivered)"
