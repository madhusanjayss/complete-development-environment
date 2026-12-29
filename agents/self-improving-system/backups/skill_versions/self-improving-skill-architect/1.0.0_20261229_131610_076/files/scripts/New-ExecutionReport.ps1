<#
.SYNOPSIS
    Scaffolds sequentially numbered execution, error, or improvement reports.
.DESCRIPTION
    Reads templates from ../templates/, computes the next NNN ID safely, redacts
    common secret patterns, and writes UTF-8 without BOM. PS 5.1 compatible.
#>
[CmdletBinding()]
param(
    [Parameter(Mandatory = $true)]
    [ValidateSet('execution', 'error', 'improvement')]
    [string]$Kind,

    [Parameter(Mandatory = $true)]
    [ValidateNotNullOrEmpty()]
    [string]$Task,

    [string]$Skill = 'self-improving-skill-architect',
    [string]$Version = '1.0.0',
    [ValidateSet('SUCCESS', 'PARTIAL', 'FAILED', 'OPEN', 'PROPOSED')]
    [string]$Status = 'SUCCESS',
    [string]$Category = 'TBD',
    [string]$Severity = 'Medium',
    [string]$ExecutionId = 'TBD',
    [string]$Trigger = 'Manual / execution observation',
    [string]$VersionChange = 'TBD',
    [string]$SystemRoot = (Join-Path $env:USERPROFILE '.gemini\config\self-improving-system')
)

Set-StrictMode -Version 2.0
$ErrorActionPreference = 'Stop'

function Protect-Secrets {
    param([string]$InputText)
    $s = $InputText
    $s = [regex]::Replace($s, '(?i)(Bearer\s+)[A-Za-z0-9._\-+/=]+', '$1[REDACTED]')
    $s = [regex]::Replace($s, '\bsk-[A-Za-z0-9]{20,}\b', '[REDACTED_KEY]')
    $s = [regex]::Replace($s, '\bAIza[0-9A-Za-z\-_]{30,}\b', '[REDACTED_KEY]')
    $s = [regex]::Replace($s, '\bgh[pousr]_[A-Za-z0-9]{30,}\b', '[REDACTED_TOKEN]')
    $s = [regex]::Replace($s, '(?i)((api[_-]?key|token|secret|password)\s*[:=]\s*["'']?)[^\s"'',;&]+', '$1[REDACTED]')
    return $s
}

$scriptDir = Split-Path -Parent $MyInvocation.MyCommand.Path
$templateDir = Join-Path (Split-Path -Parent $scriptDir) 'templates'

$meta = switch ($Kind) {
    'execution'   { @{ folder = 'reports\executions';   prefix = 'execution_';   idPrefix = 'EXEC-'; tpl = 'execution_report.md' } }
    'error'       { @{ folder = 'reports\errors';       prefix = 'error_';       idPrefix = 'ERR-';  tpl = 'error_report.md' } }
    'improvement' { @{ folder = 'reports\improvements'; prefix = 'improvement_'; idPrefix = 'IMP-';  tpl = 'improvement_report.md' } }
}

$targetDir = Join-Path $SystemRoot $meta.folder
New-Item -ItemType Directory -Force -Path $targetDir | Out-Null

$maxNum = 0
Get-ChildItem -LiteralPath $targetDir -Filter "$($meta.prefix)*.md" -File -ErrorAction SilentlyContinue | ForEach-Object {
    if ($_.BaseName -match "^$([regex]::Escape($meta.prefix))(\d+)$") {
        $n = [int]$Matches[1]
        if ($n -gt $maxNum) { $maxNum = $n }
    }
}
$nextNum = $maxNum + 1
$numStr = $nextNum.ToString('000')
$id = "$($meta.idPrefix)$numStr"
$outFile = Join-Path $targetDir "$($meta.prefix)$numStr.md"

$tplPath = Join-Path $templateDir $meta.tpl
if (-not (Test-Path -LiteralPath $tplPath)) {
    throw "Template not found: $tplPath"
}

$body = [System.IO.File]::ReadAllText($tplPath, [System.Text.Encoding]::UTF8)
$today = (Get-Date).ToString('yyyy-MM-dd')
$replacements = @{
    '{{ID}}' = $id
    '{{DATE}}' = $today
    '{{TASK}}' = (Protect-Secrets $Task)
    '{{SKILL}}' = (Protect-Secrets $Skill)
    '{{VERSION}}' = $Version
    '{{STATUS}}' = $Status
    '{{CATEGORY}}' = $Category
    '{{SEVERITY}}' = $Severity
    '{{EXECUTION_ID}}' = $ExecutionId
    '{{TRIGGER}}' = (Protect-Secrets $Trigger)
    '{{VERSION_CHANGE}}' = $VersionChange
}
foreach ($k in $replacements.Keys) {
    $body = $body.Replace($k, [string]$replacements[$k])
}

$enc = New-Object System.Text.UTF8Encoding($false)
[System.IO.File]::WriteAllText($outFile, $body, $enc)

ConvertTo-Json -InputObject ([pscustomobject]@{
    ok = $true
    kind = $Kind
    id = $id
    path = $outFile
}) -Depth 3
