<#
.SYNOPSIS
    Searches persistent self-improving skill memory before executing a task.
.DESCRIPTION
    Queries knowledge/*.md, reports/errors/*.md, reports/improvements/*.md, and
    reports/auto_captured_failures.jsonl for keyword matches. Windows PowerShell 5.1 compatible.
#>
[CmdletBinding()]
param(
    [Parameter(Mandatory = $true)]
    [ValidateNotNullOrEmpty()]
    [string]$Query,

    [string]$SystemRoot = (Join-Path $env:USERPROFILE '.gemini\config\self-improving-system'),

    [int]$MaxMatches = 25,

    [switch]$AsJson
)

Set-StrictMode -Version 2.0
$ErrorActionPreference = 'Stop'

if (-not (Test-Path -LiteralPath $SystemRoot)) {
    throw "SystemRoot not found: $SystemRoot"
}

$terms = @($Query -split '\s+' | Where-Object { $_.Trim() -ne '' } | ForEach-Object { $_.Trim().ToLowerInvariant() })
if ($terms.Count -eq 0) {
    throw "Query must contain at least one non-empty search term."
}

$targets = New-Object System.Collections.Generic.List[string]
foreach ($sub in @('knowledge', 'reports\errors', 'reports\improvements')) {
    $dir = Join-Path $SystemRoot $sub
    if (Test-Path -LiteralPath $dir) {
        Get-ChildItem -LiteralPath $dir -Filter '*.md' -File -ErrorAction SilentlyContinue |
            Sort-Object Name |
            ForEach-Object { $targets.Add($_.FullName) }
    }
}
$autoLog = Join-Path $SystemRoot 'reports\auto_captured_failures.jsonl'
if (Test-Path -LiteralPath $autoLog) {
    $targets.Add($autoLog)
}

$results = New-Object System.Collections.Generic.List[object]

foreach ($filePath in $targets) {
    $rel = $filePath.Substring($SystemRoot.Length).TrimStart('\')
    $lines = [System.IO.File]::ReadAllLines($filePath, [System.Text.Encoding]::UTF8)
    for ($i = 0; $i -lt $lines.Count; $i++) {
        $line = $lines[$i]
        $low = $line.ToLowerInvariant()
        $score = 0
        $matchedTerms = New-Object System.Collections.Generic.List[string]
        foreach ($t in $terms) {
            if ($low.Contains($t)) {
                $score++
                $matchedTerms.Add($t)
            }
        }
        if ($score -gt 0) {
            $snippet = $line.Trim()
            if ($snippet.Length -gt 220) {
                $snippet = $snippet.Substring(0, 220) + '...'
            }
            $results.Add([pscustomobject]@{
                file = $rel
                line = ($i + 1)
                score = $score
                matched = $matchedTerms.ToArray()
                snippet = $snippet
            })
        }
    }
}

$ordered = @($results | Sort-Object @{ Expression = 'score'; Descending = $true }, 'file', 'line' | Select-Object -First $MaxMatches)

if ($AsJson) {
    $payload = [pscustomobject]@{
        query = $Query
        filesScanned = $targets.Count
        totalMatches = $results.Count
        returned = $ordered.Count
        matches = $ordered
    }
    ConvertTo-Json -InputObject $payload -Depth 5
    exit 0
}

Write-Output "=== Skill Memory Search: '$Query' ==="
Write-Output "Files scanned: $($targets.Count) | Total matching lines: $($results.Count) | Showing: $($ordered.Count)"
if ($ordered.Count -eq 0) {
    Write-Output "No matching historical lessons, recurring errors, or captured failures found."
    exit 0
}
foreach ($m in $ordered) {
    Write-Output "[$($m.score)/$($terms.Count)] $($m.file):L$($m.line) -> $($m.snippet)"
}
