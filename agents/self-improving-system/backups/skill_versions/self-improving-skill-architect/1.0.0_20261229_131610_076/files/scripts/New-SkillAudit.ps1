<#
.SYNOPSIS
    Audits installed Antigravity skills across discovery roots.
.DESCRIPTION
    Scans SKILL.md files, checks YAML frontmatter, computes SHA-256 hashes for
    duplicate detection, checks internal path references in user skills, and
    outputs Markdown and/or JSON. Windows PowerShell 5.1 compatible.
#>
[CmdletBinding()]
param(
    [string]$OutputPath = '',
    [string]$JsonOutputPath = '',
    [string[]]$UserSkillRoots = @((Join-Path $env:USERPROFILE '.gemini\config\skills')),
    [switch]$IncludePlugins = $true,
    [switch]$IncludeBuiltins = $true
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

$roots = New-Object System.Collections.Generic.List[object]
foreach ($ur in $UserSkillRoots) {
    if ($ur -and (Test-Path -LiteralPath $ur)) {
        $roots.Add([pscustomobject]@{ kind = 'user_skill'; path = $ur })
    }
}
if ($IncludePlugins) {
    $pr = Join-Path $env:USERPROFILE '.gemini\config\plugins'
    if (Test-Path -LiteralPath $pr) { $roots.Add([pscustomobject]@{ kind = 'plugin_skill'; path = $pr }) }
}
if ($IncludeBuiltins) {
    $br = Join-Path $env:USERPROFILE '.gemini\antigravity\builtin\skills'
    if (Test-Path -LiteralPath $br) { $roots.Add([pscustomobject]@{ kind = 'builtin_skill'; path = $br }) }
    $bpr = Join-Path $env:USERPROFILE '.gemini\antigravity\builtin\plugins'
    if (Test-Path -LiteralPath $bpr) { $roots.Add([pscustomobject]@{ kind = 'builtin_plugin'; path = $bpr }) }
}

$skills = New-Object System.Collections.Generic.List[object]
foreach ($r in $roots) {
    $files = @(Get-ChildItem -LiteralPath $r.path -Recurse -Filter 'SKILL.md' -File -ErrorAction SilentlyContinue | Sort-Object FullName)
    foreach ($f in $files) {
        $text = [System.IO.File]::ReadAllText($f.FullName, [System.Text.Encoding]::UTF8)
        $lines = ($text -split "`r?`n").Count
        $bytes = [System.Text.Encoding]::UTF8.GetByteCount($text)
        $sha = (Get-FileHash -Algorithm SHA256 -LiteralPath $f.FullName).Hash.Substring(0, 12)
        $fmOk = $false; $name = ''; $desc = ''; $version = ''
        $fmMatch = [regex]::Match($text, '(?s)^---\r?\n(.*?)\r?\n---\r?\n')
        if ($fmMatch.Success) {
            $fmOk = $true
            $fm = $fmMatch.Groups[1].Value
            $nm = [regex]::Match($fm, '(?m)^name:\s*(.+?)\s*$')
            if ($nm.Success) { $name = $nm.Groups[1].Value.Trim('"', "'") }
            $dm = [regex]::Match($fm, '(?ms)^description:\s*(?:>-?|\|-?)?\s*\r?\n?((?:[ \t]+[^\r\n]+\r?\n?)+|[^\r\n]+)')
            if ($dm.Success) { $desc = (($dm.Groups[1].Value -split '\r?\n') | ForEach-Object { $_.Trim() }) -join ' ' }
            $vm = [regex]::Match($fm, '(?m)^\s*version:\s*["'']?([^"''\r\n]+)["'']?\s*$')
            if ($vm.Success) { $version = $vm.Groups[1].Value.Trim() }
        }
        $rel = $f.FullName.Substring($r.path.Length).TrimStart('\')
        $parts = $rel -split '\\'
        $pluginName = if ($r.kind -in @('plugin_skill', 'builtin_plugin')) { $parts[0] } else { '' }
        $low = $text.ToLowerInvariant()
        $brokenRefs = 0
        if ($r.kind -eq 'user_skill') {
            $refs = @([regex]::Matches($text, '(references|templates|scripts|examples)/[A-Za-z0-9._/-]+') |
                ForEach-Object { $_.Value.TrimEnd('.', ',', ';', ')', ']', '`') } |
                Sort-Object -Unique)
            foreach ($rf in $refs) {
                if ($rf -match '/$') { continue }
                $full = Join-Path $f.DirectoryName ($rf -replace '/', '\')
                if (-not (Test-Path -LiteralPath $full)) { $brokenRefs++ }
            }
        }
        $skills.Add([pscustomobject]@{
            kind = $r.kind
            plugin = $pluginName
            dirName = $f.Directory.Name
            name = $name
            version = $version
            descLen = $desc.Length
            path = $f.FullName
            lines = $lines
            bytes = $bytes
            sha256Prefix = $sha
            frontmatterOk = $fmOk
            hasErrorHandling = ($low -match 'error.?handl|troubleshoot|fallback|fail|recover|retry')
            hasVerification = ($low -match 'verif|validat|\btest\b|\bcheck\b')
            hasReporting = ($low -match '\breport\b|audit trail|changelog')
            hasVersion = ($version -ne '' -or ($low -match '\bversion\b|v\d+\.\d+\.\d+'))
            brokenRefs = $brokenRefs
        })
    }
}

$dupes = @($skills | Where-Object { $_.name -ne '' } | Group-Object -Property name | Where-Object { $_.Count -gt 1 } | ForEach-Object {
    [pscustomobject]@{
        name = $_.Name
        count = $_.Count
        hashes = @($_.Group | Select-Object -ExpandProperty sha256Prefix -Unique)
        locations = @($_.Group | ForEach-Object { "$($_.kind):$($_.plugin)/$($_.dirName)[$($_.sha256Prefix)]" })
    }
})

$uniqueNames = @($skills | Where-Object { $_.name -ne '' } | Select-Object -ExpandProperty name -Unique).Count
$sumBroken = ($skills.ToArray() | Measure-Object -Property brokenRefs -Sum).Sum
if ($null -eq $sumBroken) { $sumBroken = 0 }
$summary = [pscustomobject]@{
    auditDate = (Get-Date).ToString('yyyy-MM-dd HH:mm:ss')
    totalSkillFiles = $skills.Count
    uniqueNames = $uniqueNames
    userSkills = @($skills.ToArray() | Where-Object { $_.kind -eq 'user_skill' }).Count
    pluginSkills = @($skills.ToArray() | Where-Object { $_.kind -eq 'plugin_skill' }).Count
    builtinSkills = @($skills.ToArray() | Where-Object { $_.kind -eq 'builtin_skill' }).Count
    missingFrontmatter = @($skills.ToArray() | Where-Object { -not $_.frontmatterOk }).Count
    missingName = @($skills.ToArray() | Where-Object { $_.name -eq '' }).Count
    missingDesc = @($skills.ToArray() | Where-Object { $_.descLen -eq 0 }).Count
    noErrorHandling = @($skills.ToArray() | Where-Object { -not $_.hasErrorHandling }).Count
    noVerification = @($skills.ToArray() | Where-Object { -not $_.hasVerification }).Count
    noReporting = @($skills.ToArray() | Where-Object { -not $_.hasReporting }).Count
    over500Lines = @($skills.ToArray() | Where-Object { $_.lines -gt 500 }).Count
    userBrokenRefs = $sumBroken
    duplicates = $dupes
}

if ($JsonOutputPath) {
    $jsonObj = [pscustomobject]@{ summary = $summary; skills = $skills.ToArray() }
    Write-Utf8NoBom -Path $JsonOutputPath -Text (ConvertTo-Json -InputObject $jsonObj -Depth 6)
}

$sb = New-Object System.Text.StringBuilder
[void]$sb.AppendLine('# Skill Environment Audit Report')
[void]$sb.AppendLine('')
[void]$sb.AppendLine("**Generated:** $($summary.auditDate)")
[void]$sb.AppendLine("**Total SKILL.md:** $($summary.totalSkillFiles) | **Unique Names:** $($summary.uniqueNames) | **User:** $($summary.userSkills) | **Plugin:** $($summary.pluginSkills) | **Built-in:** $($summary.builtinSkills)")
[void]$sb.AppendLine("**Missing Frontmatter/Name/Desc:** $($summary.missingFrontmatter)/$($summary.missingName)/$($summary.missingDesc) | **User Broken Refs:** $($summary.userBrokenRefs) | **>500 Lines:** $($summary.over500Lines)")
[void]$sb.AppendLine("**No Error-Handling Keyword:** $($summary.noErrorHandling) | **No Verification Keyword:** $($summary.noVerification) | **No Reporting Keyword:** $($summary.noReporting)")
[void]$sb.AppendLine('')
[void]$sb.AppendLine('## Duplicate Skill Names')
[void]$sb.AppendLine('')
if ($dupes.Count -eq 0) {
    [void]$sb.AppendLine('None.')
} else {
    foreach ($d in $dupes) {
        [void]$sb.AppendLine("- ``$($d.name)`` (x$($d.count)): $($d.locations -join ', ')")
    }
}
[void]$sb.AppendLine('')
[void]$sb.AppendLine('## All Discovered Skills')
[void]$sb.AppendLine('')
[void]$sb.AppendLine('| Kind | Plugin | Name | Version | Lines | Err | Ver | Rep | BrokenRefs |')
[void]$sb.AppendLine('| :--- | :--- | :--- | :--- | ---: | :---: | :---: | :---: | ---: |')
foreach ($s in ($skills | Sort-Object kind, plugin, name)) {
    $pl = if ($s.plugin) { $s.plugin } else { '-' }
    $vr = if ($s.version) { $s.version } else { '-' }
    $e = if ($s.hasErrorHandling) { 'Y' } else { 'N' }
    $v = if ($s.hasVerification) { 'Y' } else { 'N' }
    $rp = if ($s.hasReporting) { 'Y' } else { 'N' }
    [void]$sb.AppendLine("| $($s.kind) | $pl | ``$($s.name)`` | $vr | $($s.lines) | $e | $v | $rp | $($s.brokenRefs) |")
}

$mdText = $sb.ToString()
if ($OutputPath) {
    Write-Utf8NoBom -Path $OutputPath -Text $mdText
    Write-Output "Audit saved to: $OutputPath (total=$($summary.totalSkillFiles), unique=$($summary.uniqueNames), dupes=$($dupes.Count))"
} else {
    Write-Output (ConvertTo-Json -InputObject $summary -Depth 5)
}
