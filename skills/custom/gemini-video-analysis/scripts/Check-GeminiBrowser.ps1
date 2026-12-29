<#
.SYNOPSIS
    Read-only preflight checker for gemini-video-analysis (v1.1.0).
.DESCRIPTION
    Checks Node.js/npm (both PATH and C:\Program Files\nodejs\), ffprobe/ffmpeg,
    optional local video validation (exists, readable, allowed extension, <= 2048 MB),
    live /health and /api/openapi.json, and api-token.secret existence.
    Never prints, logs, or exposes the API token. Windows PowerShell 5.1 compatible.
#>
[CmdletBinding()]
param(
    [string]$BaseUrl = 'http://127.0.0.1:47891',
    [string]$VideoPath = '',
    [int]$MaxDirectUploadMb = 2048,
    [switch]$CheckAuthStatus,
    [switch]$CheckSessions
)

Set-StrictMode -Version 2.0
$ErrorActionPreference = 'Continue'

$allowedVideoExts = @('.mp4', '.mov', '.webm', '.mkv', '.avi')
$result = [ordered]@{
    timestamp = (Get-Date).ToString('o')
    baseUrl = $BaseUrl
    runtimes = [ordered]@{}
    api = [ordered]@{}
    video = $null
    authStatus = $null
    sessions = $null
    issues = New-Object System.Collections.Generic.List[string]
}

# 1. Runtime discovery (PATH + standard Windows Node path)
$nodePath = $null
$cmdNode = Get-Command node.exe -ErrorAction SilentlyContinue
if ($cmdNode) { $nodePath = $cmdNode.Source }
elseif (Test-Path -LiteralPath 'C:\Program Files\nodejs\node.exe') { $nodePath = 'C:\Program Files\nodejs\node.exe' }

$npmPath = $null
$cmdNpm = Get-Command npm.cmd -ErrorAction SilentlyContinue
if ($cmdNpm) { $npmPath = $cmdNpm.Source }
elseif (Test-Path -LiteralPath 'C:\Program Files\nodejs\npm.cmd') { $npmPath = 'C:\Program Files\nodejs\npm.cmd' }

$nodeVer = if ($nodePath) { ((& $nodePath --version 2>&1) | Out-String).Trim() } else { '' }
$npmVer = if ($npmPath) { ((& $npmPath --version 2>&1) | Out-String).Trim() } else { '' }
$result.runtimes['node'] = [ordered]@{ available = [bool]$nodePath; onPath = [bool]$cmdNode; path = $nodePath; version = $nodeVer }
$result.runtimes['npm']  = [ordered]@{ available = [bool]$npmPath;  onPath = [bool]$cmdNpm;  path = $npmPath;  version = $npmVer }
if ($nodePath -and -not $cmdNode) {
    $result.issues.Add('Node.js/npm exist at C:\Program Files\nodejs\ but are NOT on default PATH; prepend it before running npm.cmd start.')
}

foreach ($tool in @('ffprobe', 'ffmpeg')) {
    $g = Get-Command $tool -ErrorAction SilentlyContinue
    $result.runtimes[$tool] = [ordered]@{ available = [bool]$g; path = $(if ($g) { $g.Source } else { $null }) }
}

# 2. Optional video validation
if ($VideoPath) {
    $vInfo = [ordered]@{ path = $VideoPath; exists = $false; readable = $false; extension = ''; extensionOk = $false; sizeMb = $null; withinLimit = $false }
    if (Test-Path -LiteralPath $VideoPath -PathType Leaf) {
        $vInfo.exists = $true
        $item = Get-Item -LiteralPath $VideoPath
        $ext = $item.Extension.ToLowerInvariant()
        $vInfo.extension = $ext
        $vInfo.extensionOk = ($allowedVideoExts -contains $ext)
        $vInfo.sizeMb = [math]::Round(($item.Length / 1MB), 2)
        $vInfo.withinLimit = ($vInfo.sizeMb -le $MaxDirectUploadMb)
        try {
            $fs = [System.IO.File]::Open($VideoPath, [System.IO.FileMode]::Open, [System.IO.FileAccess]::Read, [System.IO.FileShare]::ReadWrite)
            $fs.Close()
            $vInfo.readable = $true
        } catch {
            $result.issues.Add("Video file is not readable: $VideoPath")
        }
        if (-not $vInfo.extensionOk) { $result.issues.Add("Unsupported video extension '$ext'. Allowed: $($allowedVideoExts -join ', ')") }
        if (-not $vInfo.withinLimit) { $result.issues.Add("Video size $($vInfo.sizeMb) MB exceeds limit ${MaxDirectUploadMb} MB.") }
    } else {
        $result.issues.Add("Video file not found: $VideoPath")
    }
    $result.video = $vInfo
}

# 3. API health & OpenAPI (unauthenticated)
$healthOk = $false
try {
    $h = Invoke-RestMethod -Uri "$BaseUrl/health" -TimeoutSec 3 -ErrorAction Stop
    $healthOk = [bool]$h.ok
    $result.api['health'] = [ordered]@{ reachable = $true; ok = $healthOk; service = [string]$h.service }
} catch {
    $result.api['health'] = [ordered]@{ reachable = $false; ok = $false; error = $_.Exception.Message }
    $result.issues.Add("Gemini Autonomous Browser is not reachable at $BaseUrl/health.")
}

if ($healthOk) {
    try {
        $oa = Invoke-RestMethod -Uri "$BaseUrl/api/openapi.json" -TimeoutSec 3 -ErrorAction Stop
        $paths = @($oa.paths.PSObject.Properties.Name)
        $result.api['openApiRouteCount'] = $paths.Count
        $result.api['openApiHasSessions'] = ($paths -contains '/api/sessions')
    } catch {
        $result.api['openApiRouteCount'] = $null
    }
}

# 4. Token file existence check (NEVER reads/prints token unless -CheckAuthStatus/-CheckSessions requested, and NEVER outputs token!)
$tokenPath = Join-Path $env:APPDATA 'gemini-autonomous-browser\agent-data\api-token.secret'
$tokenExists = Test-Path -LiteralPath $tokenPath -PathType Leaf
$result.api['tokenFileExists'] = $tokenExists
if (-not $tokenExists) {
    $result.issues.Add("Token file not found at $tokenPath")
}

if (($CheckAuthStatus -or $CheckSessions) -and $healthOk -and $tokenExists) {
    $token = ''
    try {
        $token = ([System.IO.File]::ReadAllText($tokenPath, [System.Text.Encoding]::UTF8)).Trim()
        $headers = @{ Authorization = "Bearer $token" }
        if ($CheckAuthStatus) {
            $st = Invoke-RestMethod -Uri "$BaseUrl/api/gemini/status" -Headers $headers -TimeoutSec 5 -ErrorAction Stop
            $result.authStatus = [ordered]@{
                onGemini = [bool]$st.onGemini
                authenticated = [bool]$st.authenticated
                ready = [bool]$st.ready
                generating = [bool]$st.generating
                hasCurrentConversation = [bool]$st.currentConversationId
                note = 'uploading/processingAttachment flags from /api/gemini/status are ignored (hardcoded false in controller.ts).'
            }
            if (-not $st.authenticated) { $result.issues.Add('Gemini Web is not signed in (authenticated: false). Ask user to sign in manually.') }
        }
        if ($CheckSessions) {
            $ss = Invoke-RestMethod -Uri "$BaseUrl/api/sessions" -Headers $headers -TimeoutSec 5 -ErrorAction Stop
            $sessList = @($ss.sessions)
            $result.sessions = [ordered]@{ endpointOk = $true; activeSessionCount = $sessList.Count }
        }
    } catch {
        $result.issues.Add("Authenticated check failed: $($_.Exception.Message)")
    } finally {
        $token = ''
    }
}

$outputObj = [pscustomobject]@{
    timestamp = $result.timestamp
    baseUrl = $result.baseUrl
    runtimes = $result.runtimes
    api = $result.api
    video = $result.video
    authStatus = $result.authStatus
    sessions = $result.sessions
    issues = $result.issues.ToArray()
}
ConvertTo-Json -InputObject $outputObj -Depth 6
