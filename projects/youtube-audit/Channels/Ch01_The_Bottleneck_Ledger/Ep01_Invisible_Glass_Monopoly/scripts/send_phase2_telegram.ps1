# Phase 2 Telegram Delivery Script — The Bottleneck Ledger Ep 01
$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Net.Http

$ep = 'C:\Users\Madhu Sanjay\.gemini\antigravity\scratch\YouTube_Audit\Channels\Ch01_The_Bottleneck_Ledger\Ep01_Invisible_Glass_Monopoly'
$secFile = Join-Path $env:LOCALAPPDATA 'YouTube_Audit\telegram.dpapi.json'
$cfg = Get-Content $secFile -Raw | ConvertFrom-Json
$chatId = [string]$cfg.chatId
$secStr = ConvertTo-SecureString $cfg.encryptedToken
$bstr = [System.Runtime.InteropServices.Marshal]::SecureStringToBSTR($secStr)
$tgToken = [System.Runtime.InteropServices.Marshal]::PtrToStringAuto($bstr)
[System.Runtime.InteropServices.Marshal]::ZeroFreeBSTR($bstr)
$apiBase = "https://api.telegram.org/bot$tgToken"
$log = @()

function Send-TgText([string]$text) {
    $payload = @{ chat_id = $chatId; text = $text; disable_web_page_preview = $true } | ConvertTo-Json -Depth 2
    $bytes = [System.Text.Encoding]::UTF8.GetBytes($payload)
    $res = Invoke-RestMethod -Method Post -Uri "$apiBase/sendMessage" -ContentType 'application/json; charset=utf-8' -Body $bytes -TimeoutSec 30
    return $res.result.message_id
}

function Send-TgFile([string]$endpoint, [string]$fieldName, [string]$filePath, [string]$caption) {
    $client = New-Object System.Net.Http.HttpClient
    $client.Timeout = [TimeSpan]::FromSeconds(120)
    $form = New-Object System.Net.Http.MultipartFormDataContent
    $form.Add((New-Object System.Net.Http.StringContent($chatId)), 'chat_id')
    if ($caption) { $form.Add((New-Object System.Net.Http.StringContent($caption)), 'caption') }
    $fileBytes = [System.IO.File]::ReadAllBytes($filePath)
    $fc = New-Object System.Net.Http.ByteArrayContent -ArgumentList (,$fileBytes)
    $fc.Headers.ContentType = [System.Net.Http.Headers.MediaTypeHeaderValue]::Parse('application/octet-stream')
    $form.Add($fc, $fieldName, [System.IO.Path]::GetFileName($filePath))
    $resp = $client.PostAsync("$apiBase/$endpoint", $form).GetAwaiter().GetResult()
    $body = $resp.Content.ReadAsStringAsync().GetAwaiter().GetResult()
    $client.Dispose()
    $parsed = $body | ConvertFrom-Json
    if (-not $parsed.ok) { throw "Telegram $endpoint failed for $filePath : $($parsed.description)" }
    return $parsed.result.message_id
}

try {
    $chapters = [System.IO.File]::ReadAllText("$ep\output\ep01_youtube_chapters.txt", [System.Text.Encoding]::UTF8)
    $summary = @"
🎬 PHASE 2 COMPLETE — EPISODE #1 RENDERED & QA VERIFIED

Channel: THE BOTTLENECK LEDGER (Ch 01 — Ref: Asianometry)
Title: The Invisible Glass Monopoly Inside Every AI Data Center

⚙️ INSTALLED TOOLS (all exit 0):
• Python 3.12.10 + edge-tts 7.4.3 (WordBoundary)
• FFmpeg 9.1 + ffprobe
• yt-dlp 2026.12.12 + Deno 2.9.10

🎥 MASTER MP4 VERIFIED (ffprobe):
• Resolution: 1920x1080 (Full HD) @ 30fps H.264
• Duration: 20:28 (1,228.46s) — inside 20–25m target!
• Audio: AAC 48kHz stereo, -14 LUFS loudnorm (en-US-ChristopherNeural, 2,726 words)
• Subtitles: 277 synced cues (embedded mov_text + standalone SRT)
• File Size: 72.02 MB (local master; 3.97 MB Ch01 720p preview attached below!)

📑 CHAPTERS:
$chapters
"@
    $mid = Send-TgText $summary
    $log += [ordered]@{ item='phase2_summary'; ok=$true; message_id=$mid }
    Write-Output "Sent summary (msg_id=$mid)"

    $mid = Send-TgFile 'sendPhoto' 'photo' "$ep\thumbnail\ep01_thumbnail_1280x720.png" '🖼️ Ep 01 Thumbnail (1280x720) — AI Runs on Glass'
    $log += [ordered]@{ item='ep01_thumbnail_1280x720.png'; ok=$true; message_id=$mid }
    Write-Output "Sent thumbnail (msg_id=$mid)"

    $mid = Send-TgFile 'sendVideo' 'video' "$ep\output\Ep01_Ch01_Telegram_Preview_720p.mp4" '▶️ Ep 01 Preview — Complete Chapter 01 (2:04, 720p, 3.97 MB). Full 20:28 1080p master saved locally.'
    $log += [ordered]@{ item='Ep01_Ch01_Telegram_Preview_720p.mp4'; ok=$true; message_id=$mid }
    Write-Output "Sent preview MP4 (msg_id=$mid)"

    $docs = @(
        @{ path="$ep\script\ep01_full_script.md"; cap='📝 Full Original 20:28 Script (Primary-Source Cited)' },
        @{ path="$ep\output\ep01_captions.srt"; cap='💬 Synced SRT Captions (277 WordBoundary Cues)' },
        @{ path="$ep\output\ep01_youtube_chapters.txt"; cap='📑 Exact YouTube Chapter Timestamps' },
        @{ path="$ep\output\qa_report.json"; cap='✅ ffprobe Automated QA Report' },
        @{ path="$ep\youtube_packaging.md"; cap='🏷️ YouTube SEO Titles, Description & Tags Kit' }
    )
    foreach ($d in $docs) {
        $mid = Send-TgFile 'sendDocument' 'document' $d.path $d.cap
        $log += [ordered]@{ item=[System.IO.Path]::GetFileName($d.path); ok=$true; message_id=$mid }
        Write-Output "Sent $([System.IO.Path]::GetFileName($d.path)) (msg_id=$mid)"
        Start-Sleep -Milliseconds 500
    }
} finally {
    $tgToken = $null; $apiBase = $null
}

$logPath = "$ep\output\telegram_phase2_delivery.json"
@{ delivered_at=(Get-Date).ToString('o'); bot='@YTAIAnalyzerbot'; items=$log.Count; deliveries=$log } | ConvertTo-Json -Depth 4 | Set-Content -Path $logPath -Encoding UTF8
Write-Output "Phase 2 Telegram delivery complete! ($($log.Count) items)"
