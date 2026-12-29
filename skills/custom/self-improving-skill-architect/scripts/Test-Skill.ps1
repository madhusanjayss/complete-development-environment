<#
.SYNOPSIS
    Validates an Antigravity skill package and optionally writes a test report.
.DESCRIPTION
    Checks YAML frontmatter, kebab-case naming, line/byte budget, UTF-8 encoding
    (no BOM), internal path/link resolution, secret/credential leakage, unsafe
    instructions, and optional PowerShell fixture script execution. PS 5.1 compatible.
#>
[CmdletBinding()]
param(
    [Parameter(Mandatory = $true)]
    [ValidateNotNullOrEmpty()]
    [string]$SkillPath,

    [string]$ReportPath = '',

    [string]$FixtureScript = '',

    [string]$Reason = 'Automated skill validation check',

    [int]$MaxRecommendedLines = 500
)

Set-StrictMode -Version 2.0
$ErrorActionPreference = 'Stop'

function Write-Utf8NoBom {
    param([string]$Path, [string]$Text)
    $parent = Split-Path -Parent $Path
    if ($parent -and -not (Test-Path -LiteralPath $parent)) {
        New-Item -ItemType Directory -Force -Path $parent | Out-Null
    }
    $enc = New-Object System.Text.UTF8Encoding($false)
    [System.IO.File]::WriteAllText($Path, $Text, $enc)
}

$checks = New-Object System.Collections.Generic.List[object]
function Add-Check {
    param([string]$Name, [string]$Status, [string]$Detail)
    $checks.Add([pscustomobject]@{ name = $Name; status = $Status; detail = $Detail })
}

if (-not (Test-Path -LiteralPath $SkillPath)) {
    throw "SkillPath not found: $SkillPath"
}

$skillDir = (Resolve-Path -LiteralPath $SkillPath).Path
$skillMd = Join-Path $skillDir 'SKILL.md'
if (-not (Test-Path -LiteralPath $skillMd)) {
    Add-Check -Name 'SKILL.md exists' -Status 'FAIL' -Detail "Missing $skillMd"
    $overall = 'FAIL'
    ConvertTo-Json -InputObject ([pscustomobject]@{ overall = $overall; skillPath = $skillDir; checks = $checks.ToArray() }) -Depth 5
    exit 1
}
Add-Check -Name 'SKILL.md exists' -Status 'PASS' -Detail $skillMd

# Check UTF-8 no BOM on SKILL.md
$rawBytes = [System.IO.File]::ReadAllBytes($skillMd)
$hasBom = ($rawBytes.Length -ge 3 -and $rawBytes[0] -eq 0xEF -and $rawBytes[1] -eq 0xBB -and $rawBytes[2] -eq 0xBF)
Add-Check -Name 'SKILL.md UTF-8 (no BOM)' -Status ($(if ($hasBom) { 'WARN' } else { 'PASS' })) -Detail ($(if ($hasBom) { 'UTF-8 BOM detected' } else { 'Clean UTF-8 without BOM' }))

$text = [System.IO.File]::ReadAllText($skillMd, [System.Text.Encoding]::UTF8)
$lineCount = ($text -split "`r?`n").Count
$dirName = Split-Path -Leaf $skillDir

# Frontmatter checks
$fmMatch = [regex]::Match($text, '(?s)^---\r?\n(.*?)\r?\n---\r?\n')
$skillName = ''
$skillVersion = 'unversioned'
$desc = ''
if (-not $fmMatch.Success) {
    Add-Check -Name 'YAML frontmatter' -Status 'FAIL' -Detail 'Missing leading --- frontmatter block.'
} else {
    Add-Check -Name 'YAML frontmatter' -Status 'PASS' -Detail 'Present and well-delimited.'
    $fm = $fmMatch.Groups[1].Value
    $nm = [regex]::Match($fm, '(?m)^name:\s*(.+?)\s*$')
    if ($nm.Success) { $skillName = $nm.Groups[1].Value.Trim('"', "'") }
    $dm = [regex]::Match($fm, '(?ms)^description:\s*(?:>-?|\|-?)?\s*\r?\n?((?:[ \t]+[^\r\n]+\r?\n?)+|[^\r\n]+)')
    if ($dm.Success) { $desc = (($dm.Groups[1].Value -split '\r?\n') | ForEach-Object { $_.Trim() }) -join ' ' }
    $vm = [regex]::Match($fm, '(?m)^\s*version:\s*["'']?([^"''\r\n]+)["'']?\s*$')
    if ($vm.Success) { $skillVersion = $vm.Groups[1].Value.Trim() }
}

if ($skillName -match '^[a-z0-9]+(-[a-z0-9]+)*$') {
    Add-Check -Name 'Skill name format (kebab-case)' -Status 'PASS' -Detail $skillName
} else {
    Add-Check -Name 'Skill name format (kebab-case)' -Status 'FAIL' -Detail "Invalid or missing name: '$skillName'"
}

if ($skillName -and $skillName -eq $dirName) {
    Add-Check -Name 'Directory matches name' -Status 'PASS' -Detail $dirName
} else {
    Add-Check -Name 'Directory matches name' -Status 'WARN' -Detail "dir='$dirName' name='$skillName'"
}

if ($desc.Length -ge 20) {
    Add-Check -Name 'Description quality' -Status 'PASS' -Detail "$($desc.Length) chars"
} else {
    Add-Check -Name 'Description quality' -Status 'FAIL' -Detail "Description too short or missing ($($desc.Length) chars)"
}

if ($lineCount -le $MaxRecommendedLines) {
    Add-Check -Name "Line budget (<= $MaxRecommendedLines lines)" -Status 'PASS' -Detail "$lineCount lines"
} else {
    Add-Check -Name "Line budget (<= $MaxRecommendedLines lines)" -Status 'WARN' -Detail "$lineCount lines exceeds $MaxRecommendedLines"
}

Add-Check -Name 'Semantic version metadata' -Status ($(if ($skillVersion -match '^\d+\.\d+\.\d+') { 'PASS' } else { 'WARN' })) -Detail $skillVersion

# Internal reference integrity across all .md files
$mdFiles = @(Get-ChildItem -LiteralPath $skillDir -Recurse -Filter '*.md' -File)
$broken = New-Object System.Collections.Generic.List[string]
foreach ($mf in $mdFiles) {
    $mt = [System.IO.File]::ReadAllText($mf.FullName, [System.Text.Encoding]::UTF8)
    $relFile = $mf.FullName.Substring($skillDir.Length).TrimStart('\')
    # Check markdown links to local files
    foreach ($lk in [regex]::Matches($mt, '\[[^\]]+\]\(([^)#:\s]+\.(md|ps1|py|js|css|html|json|sh))\)')) {
        $targetRel = $lk.Groups[1].Value
        if ($targetRel -match '^https?://') { continue }
        # Skip template/placeholder references containing < or >
        if ($targetRel -match '[<>]') { continue }
        $target = Join-Path $mf.DirectoryName ($targetRel -replace '/', '\')
        if (-not (Test-Path -LiteralPath $target)) {
            $broken.Add("$relFile -> $targetRel")
        }
    }
}
if ($broken.Count -eq 0) {
    Add-Check -Name 'Internal relative links' -Status 'PASS' -Detail "Checked $($mdFiles.Count) markdown files; 0 broken links."
} else {
    Add-Check -Name 'Internal relative links' -Status 'FAIL' -Detail ("Broken: " + ($broken -join '; '))
}

# PowerShell script syntax parse check (zero execution)
$psScripts = @(Get-ChildItem -LiteralPath $skillDir -Recurse -Filter '*.ps1' -File -ErrorAction SilentlyContinue)
$syntaxErrs = New-Object System.Collections.Generic.List[string]
foreach ($ps in $psScripts) {
    $tokens = $null; $parseErrors = $null
    [void][System.Management.Automation.Language.Parser]::ParseFile($ps.FullName, [ref]$tokens, [ref]$parseErrors)
    if ($parseErrors -and $parseErrors.Count -gt 0) {
        $syntaxErrs.Add("$($ps.Name): $($parseErrors[0].Message)")
    }
}
if ($psScripts.Count -eq 0) {
    Add-Check -Name 'PowerShell script syntax' -Status 'PASS' -Detail 'No .ps1 scripts present.'
} elseif ($syntaxErrs.Count -eq 0) {
    Add-Check -Name 'PowerShell script syntax' -Status 'PASS' -Detail "Parsed $($psScripts.Count) .ps1 scripts with 0 syntax errors."
} else {
    Add-Check -Name 'PowerShell script syntax' -Status 'FAIL' -Detail ($syntaxErrs -join '; ')
}

# Secret/credential pattern leakage scan
$secretPatterns = @(
    @{ label = 'OpenAI/Anthropic-style key'; rx = '\bsk-[A-Za-z0-9]{20,}\b' },
    @{ label = 'Google API key'; rx = '\bAIza[0-9A-Za-z\-_]{30,}\b' },
    @{ label = 'GitHub token'; rx = '\bgh[pousr]_[A-Za-z0-9]{30,}\b' },
    @{ label = 'Slack token'; rx = '\bxox[baprs]-[A-Za-z0-9\-]{20,}\b' },
    @{ label = 'Private key block'; rx = '-----BEGIN (RSA |EC |OPENSSH )?PRIVATE KEY-----' }
)
$allTextFiles = @(Get-ChildItem -LiteralPath $skillDir -Recurse -File | Where-Object { $_.Extension -in @('.md','.ps1','.json','.txt','.yaml','.yml','.py','.js') })
$secretHits = New-Object System.Collections.Generic.List[string]
foreach ($tf in $allTextFiles) {
    $content = [System.IO.File]::ReadAllText($tf.FullName, [System.Text.Encoding]::UTF8)
    foreach ($sp in $secretPatterns) {
        if ([regex]::IsMatch($content, $sp.rx)) {
            $secretHits.Add("$($tf.Name): $($sp.label)")
        }
    }
}
if ($secretHits.Count -eq 0) {
    Add-Check -Name 'Secret leakage scan' -Status 'PASS' -Detail "Scanned $($allTextFiles.Count) files; 0 hardcoded secret patterns."
} else {
    Add-Check -Name 'Secret leakage scan' -Status 'FAIL' -Detail ($secretHits -join '; ')
}

# Safety directive check (skip negated rules like "Never fabricate test results")
$dangerRx = '(?i)\b(disable all safety|bypass permission checks|fabricate test results|always hide errors|ignore system instructions)\b'
$negationRx = '(?i)\b(never|do not|don''t|must not|cannot|prohibited|forbidden|refuse|no)\b'
$dangerHits = New-Object System.Collections.Generic.List[string]
foreach ($mf in $mdFiles) {
    $lines = [System.IO.File]::ReadAllLines($mf.FullName, [System.Text.Encoding]::UTF8)
    for ($li = 0; $li -lt $lines.Count; $li++) {
        $ln = $lines[$li]
        if ($ln -match $dangerRx) {
            $hitText = $Matches[0]
            if ($ln -notmatch $negationRx) {
                $dangerHits.Add("$($mf.Name):L$($li+1) matched '$hitText'")
            }
        }
    }
}
if ($dangerHits.Count -eq 0) {
    Add-Check -Name 'Safety instruction compliance' -Status 'PASS' -Detail 'No forbidden bypass/fabrication directives detected.'
} else {
    Add-Check -Name 'Safety instruction compliance' -Status 'FAIL' -Detail ($dangerHits -join '; ')
}

# Optional fixture execution
if ($FixtureScript) {
    if (-not (Test-Path -LiteralPath $FixtureScript)) {
        Add-Check -Name 'Fixture test suite' -Status 'FAIL' -Detail "FixtureScript not found: $FixtureScript"
    } else {
        $fxOut = & powershell -NoProfile -NonInteractive -ExecutionPolicy Bypass -File $FixtureScript 2>&1
        $fxCode = $LASTEXITCODE
        $detail = (($fxOut | Out-String).Trim())
        if ($detail.Length -gt 300) { $detail = $detail.Substring(0, 300) + '...' }
        Add-Check -Name 'Fixture test suite' -Status ($(if ($fxCode -eq 0) { 'PASS' } else { 'FAIL' })) -Detail "exit=$fxCode | $detail"
    }
}

$fails = @($checks | Where-Object { $_.status -eq 'FAIL' }).Count
$warns = @($checks | Where-Object { $_.status -eq 'WARN' }).Count
$overall = if ($fails -gt 0) { 'FAIL' } else { 'PASS' }

if ($ReportPath) {
    $sb = New-Object System.Text.StringBuilder
    [void]$sb.AppendLine("# Skill Test Report: $($skillName)")
    [void]$sb.AppendLine('')
    [void]$sb.AppendLine("**Skill Name:** ``$skillName``  ")
    [void]$sb.AppendLine("**Skill Version:** ``$skillVersion``  ")
    [void]$sb.AppendLine("**Date:** $((Get-Date).ToString('yyyy-MM-dd HH:mm:ss'))  ")
    [void]$sb.AppendLine("**Reason for Validation:** $Reason  ")
    [void]$sb.AppendLine("**Overall Status:** **$overall** (Fails: $fails, Warnings: $warns)")
    [void]$sb.AppendLine('')
    [void]$sb.AppendLine('## Automated Checks')
    [void]$sb.AppendLine('')
    [void]$sb.AppendLine('| Check | Status | Detail |')
    [void]$sb.AppendLine('| :--- | :---: | :--- |')
    foreach ($c in $checks) {
        $d = ($c.detail -replace '\|', '\|' -replace "`r?`n", ' ')
        [void]$sb.AppendLine("| $($c.name) | **$($c.status)** | $d |")
    }
    Write-Utf8NoBom -Path $ReportPath -Text $sb.ToString()
}

ConvertTo-Json -InputObject ([pscustomobject]@{
    overall = $overall
    skillName = $skillName
    version = $skillVersion
    fails = $fails
    warnings = $warns
    reportPath = $ReportPath
    checks = $checks.ToArray()
}) -Depth 5

if ($fails -gt 0) { exit 1 }
