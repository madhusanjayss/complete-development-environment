# Verify backup repository integrity, custom skills links, large files, and secrets.
# Pure ASCII, Windows PowerShell 5.1 compatible.
param(
    [string]$RepoRoot = ""
)

$ErrorActionPreference = 'Stop'
if (-not $RepoRoot) {
    $scriptDir = if ($PSScriptRoot) { $PSScriptRoot } else { Split-Path -Parent $MyInvocation.MyCommand.Path }
    $RepoRoot = (Resolve-Path (Join-Path $scriptDir "..\..")).Path
}
$failures = 0

Write-Host "=== Backup Integrity Check ==="
Write-Host "RepoRoot: $RepoRoot"

# 1. Check required top-level docs
$requiredFiles = @(
    "README.md",
    "BACKUP_INVENTORY.md",
    "RESTORATION_STATUS.md",
    "CHANGELOG.md",
    ".gitignore",
    ".env.example",
    "skills\SKILLS_INDEX.md",
    "restoration\windows\restore.ps1"
)
foreach ($rf in $requiredFiles) {
    $p = Join-Path $RepoRoot $rf
    if (-not (Test-Path -LiteralPath $p)) {
        Write-Host "[FAIL] Missing required file: $rf"
        $failures++
    } else {
        Write-Host "[OK]   $rf"
    }
}

# 2. Check all custom skills have SKILL.md and valid relative markdown links
$skillsDir = Join-Path $RepoRoot "skills\custom"
if (Test-Path -LiteralPath $skillsDir) {
    Get-ChildItem -LiteralPath $skillsDir -Directory | Sort-Object Name | ForEach-Object {
        $skillMd = Join-Path $_.FullName "SKILL.md"
        if (-not (Test-Path -LiteralPath $skillMd)) {
            Write-Host "[FAIL] Missing SKILL.md in $($_.Name)"
            $failures++
        } else {
            $raw = Get-Content -LiteralPath $skillMd -Raw
            $links = [regex]::Matches($raw, '\]\((?!https?:|mailto:|file:|#|customization:)([^)#\s]+)\)')
            $broken = @()
            foreach ($m in $links) {
                $target = $m.Groups[1].Value -replace '/', '\'
                if (-not (Test-Path -LiteralPath (Join-Path $_.FullName $target))) {
                    $broken += $m.Groups[1].Value
                }
            }
            if ($broken.Count -gt 0) {
                Write-Host "[FAIL] Skill $($_.Name) has broken links: $($broken -join ', ')"
                $failures++
            } else {
                Write-Host "[OK]   Skill $($_.Name) (SKILL.md + $($links.Count) relative links verified)"
            }
        }
    }
} else {
    Write-Host "[FAIL] Missing skills\custom directory"
    $failures++
}

# 3. Check sensitive filenames
$badFiles = Get-ChildItem -LiteralPath $RepoRoot -Recurse -File -Force | Where-Object {
    $_.FullName -notmatch '\\\.git\\' -and
    $_.Name -match '^\.env$|\.pem$|\.key$|\.p12$|\.pfx$|\.jks$|\.keystore$|\.secret$|\.dpapi\.json$|^local\.properties$|^Cookies|^Login Data|^Web Data|^id_rsa|^id_ed25519'
}
if ($badFiles) {
    Write-Host "[FAIL] Sensitive filenames detected:"
    $badFiles | ForEach-Object { Write-Host "       $($_.FullName)" }
    $failures++
} else {
    Write-Host "[OK]   No sensitive filenames detected"
}

# 4. Scan text files for secret patterns
$patterns = @(
    @{ Name = 'GoogleAPIKey'; Rx = 'AIza[0-9A-Za-z\-_]{35}' },
    @{ Name = 'GitHubClassicPAT'; Rx = 'ghp_[0-9A-Za-z]{36}' },
    @{ Name = 'GitHubFinePAT'; Rx = 'github_pat_[0-9A-Za-z_]{20,}' },
    @{ Name = 'OpenAIKey'; Rx = 'sk-[0-9A-Za-z]{20,}' },
    @{ Name = 'TelegramBotToken'; Rx = '\b\d{8,12}:[A-Za-z0-9_-]{30,}\b' },
    @{ Name = 'PrivateKeyHeader'; Rx = '-----BEGIN (RSA |OPENSSH |EC |DSA |ENCRYPTED )?PRIVATE KEY-----' },
    @{ Name = 'SlackToken'; Rx = 'xox[baprs]-[0-9A-Za-z-]{10,}' },
    @{ Name = 'GoogleOAuthToken'; Rx = 'ya29\.[0-9A-Za-z\-_]{20,}' },
    @{ Name = 'AWSAccessKey'; Rx = 'AKIA[0-9A-Z]{16}' },
    @{ Name = 'BearerLiteral'; Rx = 'Bearer\s+[A-Za-z0-9\._\-]{25,}' },
    @{ Name = 'HardcodedSecretAssign'; Rx = '(?i)(api[_-]?key|client[_-]?secret|bot[_-]?token|auth[_-]?token|password)\s*[:=]\s*["''](?!YOUR_|MY_|<|\$)[A-Za-z0-9\-_/\+=]{16,}["'']' }
)
$textExts = @('.md','.txt','.json','.js','.mjs','.ts','.tsx','.py','.ps1','.sh','.html','.css','.kts','.gradle','.xml','.properties','.example','.yaml','.yml','.csv','.srt')
$scanFiles = Get-ChildItem -LiteralPath $RepoRoot -Recurse -File -Force | Where-Object {
    $_.FullName -notmatch '\\\.git\\' -and ($textExts -contains $_.Extension.ToLower() -or $_.Name -match '^\.(env|gitignore)')
}
$secretHits = 0
foreach ($p in $patterns) {
    $hits = $scanFiles | Select-String -Pattern $p.Rx -ErrorAction SilentlyContinue
    if ($hits) {
        Write-Host "[FAIL] Secret pattern hit [$($p.Name)]: $($hits.Count) match(es)"
        $hits | Select-Object -First 5 | ForEach-Object {
            Write-Host "       $($_.Path.Substring($RepoRoot.Length + 1)):$($_.LineNumber)"
        }
        $secretHits += $hits.Count
    }
}
if ($secretHits -eq 0) {
    Write-Host "[OK]   Secret scan clean ($($scanFiles.Count) text files, $($patterns.Count) patterns)"
} else {
    $failures++
}

# 5. Check files > 50 MB
$large = @(Get-ChildItem -LiteralPath $RepoRoot -Recurse -File -Force | Where-Object { $_.FullName -notmatch '\\\.git\\' -and $_.Length -gt 50MB })
if ($large.Count -gt 0) {
    Write-Host "[WARN] Files over 50 MB found: $($large.Count)"
    $large | ForEach-Object { Write-Host "       $($_.FullName) ($([math]::Round($_.Length/1MB,2)) MB)" }
} else {
    Write-Host "[OK]   No files over 50 MB"
}

Write-Host ""
if ($failures -gt 0) {
    Write-Host "RESULT: FAILED ($failures issue(s))"
    exit 1
} else {
    Write-Host "RESULT: PASSED (0 failures)"
    exit 0
}
