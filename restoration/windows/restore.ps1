# Complete Development Environment Restoration Script (Windows PowerShell 5.1)
# Pure ASCII, BOM-free, idempotent, safe to run multiple times.
# Never restores credentials, cookies, keystores, or logged-in browser sessions.
[CmdletBinding(SupportsShouldProcess = $true)]
param(
    [string]$RepoRoot = "",
    [string]$EnvDir = "C:\Env Antigravity",
    [switch]$SkipDeps,
    [switch]$NoBackup
)

$ErrorActionPreference = 'Stop'
if (-not $RepoRoot) {
    $scriptDir = if ($PSScriptRoot) { $PSScriptRoot } else { Split-Path -Parent $MyInvocation.MyCommand.Path }
    $RepoRoot = (Resolve-Path (Join-Path $scriptDir "..\..")).Path
}
$timestamp = Get-Date -Format "yyyyMMdd_HHmmss"
$backupBase = Join-Path $env:USERPROFILE ".gemini\restore_backups\$timestamp"

function Test-RealCommand([string]$Name, [string[]]$VersionArgs = @("--version")) {
    $cmd = Get-Command $Name -ErrorAction SilentlyContinue
    if (-not $cmd) { return $null }
    try {
        $prev = $ErrorActionPreference
        $ErrorActionPreference = 'Continue'
        $out = (& $cmd.Source @VersionArgs 2>&1) -join " "
        $code = $LASTEXITCODE
        $ErrorActionPreference = $prev
        if ($code -eq 0 -and $out -notmatch "Python was not found") {
            return "$($cmd.Source) ($($out.Trim().Split([char]10)[0]))"
        }
    } catch { }
    return $null
}

function Backup-IfExists([string]$TargetPath, [string]$Label) {
    if ($NoBackup) { return }
    if (Test-Path -LiteralPath $TargetPath) {
        $dest = Join-Path $backupBase $Label
        if ($PSCmdlet.ShouldProcess($TargetPath, "Backup existing to $dest")) {
            New-Item -ItemType Directory -Force -Path (Split-Path $dest -Parent) | Out-Null
            Copy-Item -LiteralPath $TargetPath -Destination $dest -Recurse -Force
            Write-Host "  [BACKUP] Saved existing $Label -> $dest"
        }
    }
}

function Restore-Directory([string]$Source, [string]$Target, [string]$Label) {
    if (-not (Test-Path -LiteralPath $Source)) {
        Write-Warning "Missing backup source: $Source"
        return
    }
    Backup-IfExists -TargetPath $Target -Label $Label
    if ($PSCmdlet.ShouldProcess($Target, "Restore $Label from $Source")) {
        New-Item -ItemType Directory -Force -Path $Target | Out-Null
        Copy-Item -Path (Join-Path $Source "*") -Destination $Target -Recurse -Force
        Write-Host "  [OK] Restored $Label -> $Target"
    }
}

Write-Host "=============================================================="
Write-Host " Complete Development Environment Restore (Windows)"
Write-Host " RepoRoot : $RepoRoot"
Write-Host " EnvDir   : $EnvDir"
Write-Host "=============================================================="

# 1. Check required software
Write-Host "`n[1/7] Checking installed runtimes and tools..."
$tools = @(
    @{ Name = "git";     Args = @("--version") },
    @{ Name = "gh";      Args = @("--version") },
    @{ Name = "python";  Args = @("--version") },
    @{ Name = "node";    Args = @("--version") },
    @{ Name = "npm";     Args = @("--version") },
    @{ Name = "java";    Args = @("-version") },
    @{ Name = "ffmpeg";  Args = @("-version") },
    @{ Name = "android"; Args = @("--version") }
)
$missingTools = @()
foreach ($t in $tools) {
    $res = Test-RealCommand -Name $t.Name -VersionArgs $t.Args
    if ($res) {
        Write-Host "  [FOUND]   $($t.Name): $res"
    } else {
        Write-Host "  [MISSING] $($t.Name)"
        $missingTools += $t.Name
    }
}
if (Test-Path "C:\Program Files\nodejs\node.exe") {
    Write-Host "  [NOTE]    Node.js binary exists at C:\Program Files\nodejs\node.exe"
}

# 2. Ensure core directories exist
Write-Host "`n[2/7] Creating required directories..."
$geminiConfig = Join-Path $env:USERPROFILE ".gemini\config"
$scratchDir   = Join-Path $env:USERPROFILE ".gemini\antigravity\scratch"
foreach ($d in @(
    (Join-Path $geminiConfig "skills"),
    (Join-Path $geminiConfig "self-improving-system"),
    $scratchDir,
    $EnvDir
)) {
    if ($PSCmdlet.ShouldProcess($d, "Ensure directory exists")) {
        New-Item -ItemType Directory -Force -Path $d | Out-Null
    }
}

# 3. Restore custom skills
Write-Host "`n[3/7] Restoring custom AI agent skills..."
$skillsSrc = Join-Path $RepoRoot "skills\custom"
Get-ChildItem -LiteralPath $skillsSrc -Directory | Sort-Object Name | ForEach-Object {
    $targetSkill = Join-Path $geminiConfig "skills\$($_.Name)"
    Restore-Directory -Source $_.FullName -Target $targetSkill -Label "skills\$($_.Name)"
}

# 4. Restore agent hooks and self-improving system
Write-Host "`n[4/7] Restoring hooks and self-improving-system..."
$hooksSrc = Join-Path $RepoRoot "agents\hooks\hooks.json"
$hooksDst = Join-Path $geminiConfig "hooks.json"
if (Test-Path -LiteralPath $hooksSrc) {
    Backup-IfExists -TargetPath $hooksDst -Label "config\hooks.json"
    if ($PSCmdlet.ShouldProcess($hooksDst, "Restore hooks.json")) {
        Copy-Item -LiteralPath $hooksSrc -Destination $hooksDst -Force
        Write-Host "  [OK] Restored hooks.json -> $hooksDst"
    }
}
Restore-Directory -Source (Join-Path $RepoRoot "agents\self-improving-system") `
    -Target (Join-Path $geminiConfig "self-improving-system") `
    -Label "self-improving-system"

# 5. Restore projects
Write-Host "`n[5/7] Restoring development projects..."
$projectMap = @(
    @{ Src = "projects\chrome-aistudio-mcp";       Dst = (Join-Path $scratchDir "chrome-aistudio-mcp");       Label = "projects\chrome-aistudio-mcp" },
    @{ Src = "projects\gemini-autonomous-browser"; Dst = (Join-Path $scratchDir "gemini-autonomous-browser"); Label = "projects\gemini-autonomous-browser" },
    @{ Src = "projects\ipc-models-animation";      Dst = (Join-Path $scratchDir "ipc-models-animation");      Label = "projects\ipc-models-animation" },
    @{ Src = "projects\youtube-audit";             Dst = (Join-Path $scratchDir "YouTube_Audit");             Label = "projects\YouTube_Audit" },
    @{ Src = "projects\tab-vault";                 Dst = (Join-Path $EnvDir "tab-vault");                     Label = "projects\tab-vault" },
    @{ Src = "projects\life-progress-v1";          Dst = (Join-Path $EnvDir "life-progress");                 Label = "projects\life-progress" },
    @{ Src = "projects\life-progress-gsp";         Dst = (Join-Path $EnvDir "Google Studio projects\life-progress (1)"); Label = "projects\life-progress-gsp" },
    @{ Src = "projects\life-progress-v3";          Dst = (Join-Path $EnvDir "life-progress-3");               Label = "projects\life-progress-3" },
    @{ Src = "projects\standalone-html-apps";      Dst = (Join-Path $EnvDir "standalone-html-apps");          Label = "projects\standalone-html-apps" }
)
foreach ($pm in $projectMap) {
    Restore-Directory -Source (Join-Path $RepoRoot $pm.Src) -Target $pm.Dst -Label $pm.Label
}

# 6. Create missing sanitized config templates (never overwrite existing real configs)
Write-Host "`n[6/7] Ensuring configuration templates exist..."
$mcpDst = Join-Path $geminiConfig "mcp_config.json"
$mcpTpl = Join-Path $RepoRoot "configurations\mcp\mcp_config.json.example"
if (-not (Test-Path -LiteralPath $mcpDst) -and (Test-Path -LiteralPath $mcpTpl)) {
    if ($PSCmdlet.ShouldProcess($mcpDst, "Create mcp_config.json from template")) {
        $username = Split-Path $env:USERPROFILE -Leaf
        $content = (Get-Content -LiteralPath $mcpTpl -Raw).Replace("<YOUR_USERNAME>", $username)
        Set-Content -LiteralPath $mcpDst -Value $content -Encoding UTF8
        Write-Host "  [OK] Created $mcpDst from template (verify node.exe path)."
    }
} else {
    Write-Host "  [SKIP] $mcpDst already exists (not overwritten)."
}

# 7. Optional dependency installation
Write-Host "`n[7/7] Dependency restoration..."
if ($SkipDeps) {
    Write-Host "  [SKIP] -SkipDeps specified."
} else {
    $pipFile = Join-Path $RepoRoot "dependencies\pip-freeze.txt"
    $pyOk = Test-RealCommand -Name "python" -VersionArgs @("--version")
    if ($pyOk -and (Test-Path -LiteralPath $pipFile)) {
        if ($PSCmdlet.ShouldProcess("Python pip", "Install packages from dependencies\pip-freeze.txt")) {
            & python -m pip install -r $pipFile
        }
    } else {
        Write-Host "  [SKIP] Python not available; install Python 3.12 and run: python -m pip install -r dependencies\pip-freeze.txt"
    }

    $gabDir = Join-Path $scratchDir "gemini-autonomous-browser"
    $npmBin = if (Test-Path "C:\Program Files\nodejs\npm.cmd") { "C:\Program Files\nodejs\npm.cmd" } else { "npm" }
    if ((Test-RealCommand -Name "node" -VersionArgs @("--version")) -or (Test-Path "C:\Program Files\nodejs\node.exe")) {
        if ((Test-Path -LiteralPath (Join-Path $gabDir "package-lock.json")) -and $PSCmdlet.ShouldProcess($gabDir, "Run npm ci && npm run build")) {
            Push-Location $gabDir
            try {
                & $npmBin ci
                & $npmBin run build
            } finally {
                Pop-Location
            }
        }
    } else {
        Write-Host "  [SKIP] Node.js not available; install Node LTS and run npm ci && npm run build in $gabDir"
    }
}

Write-Host "`n=============================================================="
Write-Host " RESTORE COMPLETE (Review Manual Steps Below)"
Write-Host "=============================================================="
if ($missingTools.Count -gt 0) {
    Write-Host "Missing tools: $($missingTools -join ', ')"
    Write-Host "See: dependencies\winget-packages.md"
}
if (Test-Path -LiteralPath $backupBase) {
    Write-Host "Previous overwritten items backed up to: $backupBase"
}
Write-Host "Manual authentication required (credentials are NEVER stored in Git):"
Write-Host "  1. Sign in to Antigravity app"
Write-Host "  2. Reinstall Marketplace plugins from agents\configurations\installed-plugins.json"
Write-Host "  3. Reconnect Google Drive plugin OAuth in Plugins Manager"
Write-Host "  4. Launch Chrome AI Studio profile and sign in to aistudio.google.com"
Write-Host "  5. Recreate %LOCALAPPDATA%\YouTube_Audit\telegram.dpapi.json if using Telegram notifications"
Write-Host "  6. Create local.properties (sdk.dir=...) in life-progress* Android projects"
Write-Host "  7. Load C:\Env Antigravity\tab-vault unpacked at chrome://extensions"
Write-Host "Full guide: documentation\setup\MANUAL_AUTH_AND_SECRETS.md"
