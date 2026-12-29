<#
.SYNOPSIS
    Backs up, lists, SHA-256 verifies, and restores user skills.
.DESCRIPTION
    Provides Git-free semantic-version snapshot control with SHA-256 manifests.
    Refuses to modify built-in or plugin skill directories. PS 5.1 compatible.
#>
[CmdletBinding()]
param(
    [Parameter(Mandatory = $true)]
    [ValidateSet('Backup', 'List', 'Verify', 'Restore')]
    [string]$Action,

    [Parameter(Mandatory = $true)]
    [ValidateNotNullOrEmpty()]
    [string]$SkillName,

    [string]$Version = '0.0.0',

    [string]$SnapshotName = '',

    [string]$SkillsRoot = (Join-Path $env:USERPROFILE '.gemini\config\skills'),

    [string]$BackupRoot = (Join-Path $env:USERPROFILE '.gemini\config\self-improving-system\backups\skill_versions')
)

Set-StrictMode -Version 2.0
$ErrorActionPreference = 'Stop'

function Assert-SafeSegment {
    param([string]$Value, [string]$Label)
    if ($Value -notmatch '^[A-Za-z0-9][A-Za-z0-9._-]*$' -or $Value.Contains('..')) {
        throw "Invalid $Label '$Value'. Use only alphanumeric characters, dot, underscore, or hyphen (no path separators or '..')."
    }
}

function Write-Utf8NoBom {
    param([string]$Path, [string]$Text)
    $parent = Split-Path -Parent $Path
    if ($parent -and -not (Test-Path -LiteralPath $parent)) {
        New-Item -ItemType Directory -Force -Path $parent | Out-Null
    }
    $enc = New-Object System.Text.UTF8Encoding($false)
    [System.IO.File]::WriteAllText($Path, $Text, $enc)
}

function Get-DirectoryManifest {
    param([string]$DirPath)
    $resolvedRoot = (Resolve-Path -LiteralPath $DirPath).Path.TrimEnd('\')
    $files = @(Get-ChildItem -LiteralPath $resolvedRoot -Recurse -File | Where-Object { $_.Name -ne 'manifest.json' -or $_.DirectoryName -ne $resolvedRoot } | Sort-Object FullName)
    $entries = New-Object System.Collections.Generic.List[object]
    foreach ($f in $files) {
        $rel = $f.FullName.Substring($resolvedRoot.Length).TrimStart('\')
        $hash = (Get-FileHash -Algorithm SHA256 -LiteralPath $f.FullName).Hash
        $entries.Add([pscustomobject]@{
            relativePath = $rel
            bytes = $f.Length
            sha256 = $hash
        })
    }
    return $entries.ToArray()
}

function New-Snapshot {
    param([string]$SrcDir, [string]$DestBase, [string]$Name, [string]$Ver)
    $stamp = (Get-Date).ToString('yyyyMMdd_HHmmss_fff')
    $snapDirName = "${Ver}_${stamp}"
    $snapDir = Join-Path $DestBase $snapDirName
    New-Item -ItemType Directory -Force -Path $snapDir | Out-Null
    $filesDir = Join-Path $snapDir 'files'
    New-Item -ItemType Directory -Force -Path $filesDir | Out-Null
    $items = @(Get-ChildItem -LiteralPath $SrcDir -Force -ErrorAction SilentlyContinue)
    foreach ($item in $items) {
        Copy-Item -LiteralPath $item.FullName -Destination $filesDir -Recurse -Force
    }
    $entries = @(Get-DirectoryManifest -DirPath $filesDir)
    $manifest = [pscustomobject]@{
        skillName = $Name
        version = $Ver
        snapshotName = $snapDirName
        createdAt = (Get-Date).ToString('o')
        sourcePath = (Resolve-Path -LiteralPath $SrcDir).Path
        fileCount = $entries.Count
        files = $entries
    }
    $manifestPath = Join-Path $snapDir 'manifest.json'
    Write-Utf8NoBom -Path $manifestPath -Text (ConvertTo-Json -InputObject $manifest -Depth 5)
    return [pscustomobject]@{ snapshotName = $snapDirName; snapshotPath = $snapDir; fileCount = $entries.Count }
}

function Test-SnapshotIntegrity {
    param([string]$SnapDir)
    $manifestPath = Join-Path $SnapDir 'manifest.json'
    $filesDir = Join-Path $SnapDir 'files'
    if (-not (Test-Path -LiteralPath $manifestPath)) { throw "Missing manifest.json in $SnapDir" }
    if (-not (Test-Path -LiteralPath $filesDir)) { throw "Missing files/ directory in $SnapDir" }
    $manifest = [System.IO.File]::ReadAllText($manifestPath, [System.Text.Encoding]::UTF8) | ConvertFrom-Json
    $expected = @($manifest.files)
    $actual = @(Get-DirectoryManifest -DirPath $filesDir)
    $errors = New-Object System.Collections.Generic.List[string]
    if ($expected.Count -ne $actual.Count) {
        $errors.Add("File count mismatch: expected=$($expected.Count), actual=$($actual.Count)")
    }
    $actualMap = @{}
    foreach ($a in $actual) { $actualMap[$a.relativePath] = $a.sha256 }
    foreach ($e in $expected) {
        if (-not $actualMap.ContainsKey($e.relativePath)) {
            $errors.Add("Missing file in snapshot: $($e.relativePath)")
        } elseif ($actualMap[$e.relativePath] -ne $e.sha256) {
            $errors.Add("SHA-256 mismatch: $($e.relativePath)")
        }
    }
    return [pscustomobject]@{
        ok = ($errors.Count -eq 0)
        fileCount = $expected.Count
        errors = $errors.ToArray()
        manifest = $manifest
    }
}

Assert-SafeSegment -Value $SkillName -Label 'SkillName'
Assert-SafeSegment -Value $Version -Label 'Version'

$resolvedSkillsRoot = if (Test-Path -LiteralPath $SkillsRoot) { (Resolve-Path -LiteralPath $SkillsRoot).Path } else { $SkillsRoot }
if ($resolvedSkillsRoot -match '\\builtin(\\|$)' -or $resolvedSkillsRoot -match '\\config\\plugins(\\|$)') {
    throw "Refusing operation: built-in and upstream plugin skill roots are read-only ($resolvedSkillsRoot)."
}

$skillDir = Join-Path $resolvedSkillsRoot $SkillName
$skillBackupBase = Join-Path $BackupRoot $SkillName

switch ($Action) {
    'Backup' {
        if (-not (Test-Path -LiteralPath $skillDir)) {
            throw "Skill directory not found: $skillDir"
        }
        $created = New-Snapshot -SrcDir $skillDir -DestBase $skillBackupBase -Name $SkillName -Ver $Version
        $check = Test-SnapshotIntegrity -SnapDir $created.snapshotPath
        if (-not $check.ok) {
            throw "Backup integrity verification FAILED: $($check.errors -join '; ')"
        }
        ConvertTo-Json -InputObject ([pscustomobject]@{
            ok = $true
            action = 'Backup'
            skillName = $SkillName
            version = $Version
            snapshotName = $created.snapshotName
            snapshotPath = $created.snapshotPath
            fileCount = $created.fileCount
            integrityVerified = $true
        }) -Depth 4
    }
    'List' {
        if (-not (Test-Path -LiteralPath $skillBackupBase)) {
            ConvertTo-Json -InputObject ([pscustomobject]@{ ok = $true; skillName = $SkillName; snapshots = @() }) -Depth 4
            exit 0
        }
        $snaps = @(Get-ChildItem -LiteralPath $skillBackupBase -Directory | Sort-Object Name -Descending | ForEach-Object {
            $mp = Join-Path $_.FullName 'manifest.json'
            $fc = 0; $ver = ''; $createdAt = ''
            if (Test-Path -LiteralPath $mp) {
                $m = [System.IO.File]::ReadAllText($mp, [System.Text.Encoding]::UTF8) | ConvertFrom-Json
                $fc = $m.fileCount; $ver = $m.version; $createdAt = $m.createdAt
            }
            [pscustomobject]@{ snapshotName = $_.Name; version = $ver; fileCount = $fc; createdAt = $createdAt }
        })
        ConvertTo-Json -InputObject ([pscustomobject]@{ ok = $true; skillName = $SkillName; snapshots = $snaps }) -Depth 4
    }
    'Verify' {
        if (-not $SnapshotName) { throw "-SnapshotName is required for -Action Verify." }
        Assert-SafeSegment -Value $SnapshotName -Label 'SnapshotName'
        $snapDir = Join-Path $skillBackupBase $SnapshotName
        $res = Test-SnapshotIntegrity -SnapDir $snapDir
        ConvertTo-Json -InputObject ([pscustomobject]@{
            ok = $res.ok
            action = 'Verify'
            skillName = $SkillName
            snapshotName = $SnapshotName
            fileCount = $res.fileCount
            errors = $res.errors
        }) -Depth 4
        if (-not $res.ok) { exit 1 }
    }
    'Restore' {
        if (-not $SnapshotName) { throw "-SnapshotName is required for -Action Restore." }
        Assert-SafeSegment -Value $SnapshotName -Label 'SnapshotName'
        $snapDir = Join-Path $skillBackupBase $SnapshotName
        $check = Test-SnapshotIntegrity -SnapDir $snapDir
        if (-not $check.ok) {
            throw "Refusing restore: snapshot failed SHA-256 verification: $($check.errors -join '; ')"
        }
        $safety = $null
        if (Test-Path -LiteralPath $skillDir) {
            $safety = New-Snapshot -SrcDir $skillDir -DestBase $skillBackupBase -Name $SkillName -Ver 'pre-restore'
            Remove-Item -LiteralPath $skillDir -Recurse -Force
        }
        New-Item -ItemType Directory -Force -Path $skillDir | Out-Null
        $filesDir = Join-Path $snapDir 'files'
        $filesItems = @(Get-ChildItem -LiteralPath $filesDir -Force -ErrorAction SilentlyContinue)
        foreach ($fi in $filesItems) {
            Copy-Item -LiteralPath $fi.FullName -Destination $skillDir -Recurse -Force
        }
        $restoredManifest = @(Get-DirectoryManifest -DirPath $skillDir)
        $origFiles = @($check.manifest.files)
        $origMap = @{}
        foreach ($of in $origFiles) { $origMap[$of.relativePath] = $of.sha256 }
        $mismatch = @()
        if ($restoredManifest.Count -ne $origFiles.Count) { $mismatch += "Count mismatch after restore" }
        foreach ($rm in $restoredManifest) {
            if (-not $origMap.ContainsKey($rm.relativePath) -or $origMap[$rm.relativePath] -ne $rm.sha256) {
                $mismatch += "Hash mismatch after restore: $($rm.relativePath)"
            }
        }
        if ($mismatch.Count -gt 0) {
            throw "Restore verification FAILED: $($mismatch -join '; ')"
        }
        ConvertTo-Json -InputObject ([pscustomobject]@{
            ok = $true
            action = 'Restore'
            skillName = $SkillName
            restoredFrom = $SnapshotName
            preRestoreSnapshot = if ($safety) { $safety.snapshotName } else { '' }
            fileCount = $restoredManifest.Count
            integrityVerified = $true
        }) -Depth 4
    }
}
