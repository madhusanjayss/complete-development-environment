<#
.SYNOPSIS
Performs Quality Control (QC) comparison between original and edited media files.

.DESCRIPTION
Verifies original file SHA-256 integrity, compares resolution/aspect ratio/codec/duration/FPS/audio/size,
computes PSNR and SSIM when dimensions match, and renders visual side-by-side comparison artifacts
(plus multi-timestamp pairs for videos) to OutputDir.
#>
[CmdletBinding()]
param(
    [Parameter(Mandatory = $true)][string]$OriginalPath,
    [Parameter(Mandatory = $true)][string]$EditedPath,
    [Parameter(Mandatory = $true)][string]$OutputDir,
    [string]$OriginalSha256,
    [int]$RoiX = -1,
    [int]$RoiY = -1,
    [int]$RoiW = -1,
    [int]$RoiH = -1,
    [ValidateRange(2, 16)][int]$SampleCount = 6,
    [string]$FFmpegPath,
    [string]$FFprobePath
)

$ErrorActionPreference = 'Stop'
. (Join-Path $PSScriptRoot 'Resolve-MediaTools.ps1')

$tools = Resolve-FFmpegTools -FFmpegPath $FFmpegPath -FFprobePath $FFprobePath
$orig = Get-MediaProbe -FFprobePath $tools.FFprobe -MediaPath $OriginalPath
$edit = Get-MediaProbe -FFprobePath $tools.FFprobe -MediaPath $EditedPath

if (-not (Test-Path -LiteralPath $OutputDir)) {
    New-Item -ItemType Directory -Path $OutputDir -Force | Out-Null
}
$outRoot = (Resolve-Path -LiteralPath $OutputDir).Path

$actualOrigHash = (Get-FileHash -LiteralPath $orig.Path -Algorithm SHA256).Hash
$hashStatus = if ([string]::IsNullOrWhiteSpace($OriginalSha256)) {
    'UNVERIFIED (no pre-edit SHA-256 supplied)'
} elseif ([string]::Equals($actualOrigHash, $OriginalSha256.Trim(), [System.StringComparison]::OrdinalIgnoreCase)) {
    'MATCH - INTACT'
} else {
    'MISMATCH - ORIGINAL CHANGED'
}

$sameDims = ($orig.Width -eq $edit.Width -and $orig.Height -eq $edit.Height)
$arDeltaPct = if ($orig.AspectRatioFloat -and $edit.AspectRatioFloat -and $orig.AspectRatioFloat -ne 0) {
    [Math]::Round((($edit.AspectRatioFloat - $orig.AspectRatioFloat) / $orig.AspectRatioFloat) * 100.0, 2)
} else { $null }
$sizeDeltaPct = if ($orig.SizeBytes -gt 0) {
    [Math]::Round((($edit.SizeBytes - $orig.SizeBytes) / [double]$orig.SizeBytes) * 100.0, 2)
} else { $null }

$psnrAvg = $null
$ssimAll = $null
if ($sameDims) {
    $metricText = Invoke-FFmpegChecked -FFmpegPath $tools.FFmpeg -Context 'Compute PSNR/SSIM metrics' -Arguments @(
        '-v', 'info', '-i', $edit.Path, '-i', $orig.Path,
        '-lavfi', '[0:v][1:v]psnr;[0:v][1:v]ssim', '-f', 'null', '-'
    )
    if ($metricText -match 'average:([^\s]+)') {
        $psnrAvg = $Matches[1]
    }
    if ($metricText -match 'All:([0-9.]+)') {
        $ssimAll = $Matches[1]
    }
}

$qcFiles = @()

if ($orig.MediaKind -eq 'image' -and $edit.MediaKind -eq 'image') {
    $sbsPath = Join-Path $outRoot 'qc_side_by_side_full.png'
    $targetH = [Math]::Min(720, [Math]::Max($orig.Height, $edit.Height))
    $targetH = Get-EvenFloor -Value $targetH
    $fc = "[0:v]scale=-2:${targetH}:flags=lanczos,pad=iw+6:${targetH}:3:0:color=0x444444[l];" +
          "[1:v]scale=-2:${targetH}:flags=lanczos,pad=iw+6:${targetH}:3:0:color=0x444444[r];" +
          "[l][r]hstack=inputs=2[out]"
    Invoke-FFmpegChecked -FFmpegPath $tools.FFmpeg -Context 'Create image side-by-side QC' -Arguments @(
        '-y', '-v', 'error', '-i', $orig.Path, '-i', $edit.Path, '-filter_complex', $fc, '-map', '[out]', '-frames:v', '1', $sbsPath
    ) | Out-Null
    $qcFiles += $sbsPath

    if ($sameDims -and $RoiX -ge 0 -and $RoiY -ge 0 -and $RoiW -gt 0 -and $RoiH -gt 0) {
        $cw = [Math]::Min($RoiW, $orig.Width - $RoiX)
        $ch = [Math]::Min($RoiH, $orig.Height - $RoiY)
        $roiPath = Join-Path $outRoot 'qc_side_by_side_roi.png'
        $rfc = "[0:v]crop=${cw}:${ch}:${RoiX}:${RoiY},scale=480:-2:flags=lanczos,pad=iw+6:ih+6:3:3:color=0x00AA88[l];" +
               "[1:v]crop=${cw}:${ch}:${RoiX}:${RoiY},scale=480:-2:flags=lanczos,pad=iw+6:ih+6:3:3:color=0xFF8800[r];" +
               "[l][r]hstack=inputs=2[out]"
        Invoke-FFmpegChecked -FFmpegPath $tools.FFmpeg -Context 'Create ROI side-by-side QC' -Arguments @(
            '-y', '-v', 'error', '-i', $orig.Path, '-i', $edit.Path, '-filter_complex', $rfc, '-map', '[out]', '-frames:v', '1', $roiPath
        ) | Out-Null
        $qcFiles += $roiPath
    }
}
else {
    $dur = if ($orig.DurationSec -and $orig.DurationSec -gt 0) { $orig.DurationSec } else { 1.0 }
    $maxSeek = [Math]::Max(0.0, $dur - 0.15)
    $pairsDir = Join-Path $outRoot 'pairs'
    if (-not (Test-Path -LiteralPath $pairsDir)) {
        New-Item -ItemType Directory -Path $pairsDir -Force | Out-Null
    }
    $pairPaths = @()
    $targetH = [Math]::Min(360, [Math]::Max($orig.Height, $edit.Height))
    $targetH = Get-EvenFloor -Value $targetH

    for ($i = 0; $i -lt $SampleCount; $i++) {
        $frac = if ($SampleCount -eq 1) { 0.0 } else { $i / [double]($SampleCount - 1) }
        $ts = [Math]::Round($maxSeek * $frac, 3)
        $tsStr = $ts.ToString([System.Globalization.CultureInfo]::InvariantCulture)
        $pPath = Join-Path $pairsDir ("pair_{0:D2}_{1:F2}s.png" -f ($i + 1), $ts)
        $pfc = "[0:v]scale=-2:${targetH}:flags=lanczos,pad=iw+4:${targetH}:2:0:color=0x00AA88[l];" +
               "[1:v]scale=-2:${targetH}:flags=lanczos,pad=iw+4:${targetH}:2:0:color=0xFF8800[r];" +
               "[l][r]hstack=inputs=2,pad=iw:ih+4:0:2:color=0x222222[out]"
        Invoke-FFmpegChecked -FFmpegPath $tools.FFmpeg -Context "Create video QC pair $($i + 1)" -Arguments @(
            '-y', '-v', 'error', '-ss', $tsStr, '-i', $orig.Path, '-ss', $tsStr, '-i', $edit.Path,
            '-filter_complex', $pfc, '-map', '[out]', '-frames:v', '1', $pPath
        ) | Out-Null
        $pairPaths += $pPath
    }

    $stripPath = Join-Path $outRoot 'qc_video_timeline_pairs.png'
    $sArgs = @('-y', '-v', 'error')
    foreach ($pp in $pairPaths) { $sArgs += @('-i', $pp) }
    $refs = (0..($pairPaths.Count - 1) | ForEach-Object { "[$_`:v]" }) -join ''
    $sArgs += @('-filter_complex', "${refs}vstack=inputs=$($pairPaths.Count)[out]", '-map', '[out]', '-frames:v', '1', $stripPath)
    Invoke-FFmpegChecked -FFmpegPath $tools.FFmpeg -Context 'Build video QC vertical strip' -Arguments $sArgs | Out-Null
    $qcFiles += $stripPath

    if ($sameDims -and $RoiX -ge 0 -and $RoiY -ge 0 -and $RoiW -gt 0 -and $RoiH -gt 0) {
        $cw = [Math]::Min($RoiW, $orig.Width - $RoiX)
        $ch = [Math]::Min($RoiH, $orig.Height - $RoiY)
        $roiStrips = @()
        for ($i = 0; $i -lt $SampleCount; $i++) {
            $frac = if ($SampleCount -eq 1) { 0.0 } else { $i / [double]($SampleCount - 1) }
            $ts = [Math]::Round($maxSeek * $frac, 3)
            $tsStr = $ts.ToString([System.Globalization.CultureInfo]::InvariantCulture)
            $rp = Join-Path $pairsDir ("roi_{0:D2}.png" -f ($i + 1))
            $rfc = "[0:v]crop=${cw}:${ch}:${RoiX}:${RoiY},scale=280:-2:flags=lanczos,pad=iw+4:ih+4:2:2:color=0x00AA88[l];" +
                   "[1:v]crop=${cw}:${ch}:${RoiX}:${RoiY},scale=280:-2:flags=lanczos,pad=iw+4:ih+4:2:2:color=0xFF8800[r];" +
                   "[l][r]hstack=inputs=2[out]"
            Invoke-FFmpegChecked -FFmpegPath $tools.FFmpeg -Context "Create ROI video QC pair $($i + 1)" -Arguments @(
                '-y', '-v', 'error', '-ss', $tsStr, '-i', $orig.Path, '-ss', $tsStr, '-i', $edit.Path,
                '-filter_complex', $rfc, '-map', '[out]', '-frames:v', '1', $rp
            ) | Out-Null
            $roiStrips += $rp
        }
        $roiOut = Join-Path $outRoot 'qc_video_roi_timeline.png'
        $rArgs = @('-y', '-v', 'error')
        foreach ($rp in $roiStrips) { $rArgs += @('-i', $rp) }
        $rRefs = (0..($roiStrips.Count - 1) | ForEach-Object { "[$_`:v]" }) -join ''
        $rArgs += @('-filter_complex', "${rRefs}vstack=inputs=$($roiStrips.Count)[out]", '-map', '[out]', '-frames:v', '1', $roiOut)
        Invoke-FFmpegChecked -FFmpegPath $tools.FFmpeg -Context 'Build video ROI QC strip' -Arguments $rArgs | Out-Null
        $qcFiles += $roiOut
    }
}

$durDelta = if ($null -ne $orig.DurationSec -and $null -ne $edit.DurationSec) { [Math]::Round($edit.DurationSec - $orig.DurationSec, 4) } else { $null }

$report = [PSCustomObject]@{
    VerifiedAt         = (Get-Date).ToString('o')
    OriginalPath       = $orig.Path
    EditedPath         = $edit.Path
    OriginalSha256     = $actualOrigHash
    OriginalIntegrity  = $hashStatus
    SameDimensions     = $sameDims
    OriginalDims       = "$($orig.Width)x$($orig.Height)"
    EditedDims         = "$($edit.Width)x$($edit.Height)"
    OriginalAspect     = $orig.DisplayAspect
    EditedAspect       = $edit.DisplayAspect
    AspectDeltaPct     = $arDeltaPct
    OriginalCodec      = $orig.CodecName
    EditedCodec        = $edit.CodecName
    OriginalPixFmt     = $orig.PixelFormat
    EditedPixFmt       = $edit.PixelFormat
    OriginalDuration   = $orig.DurationSec
    EditedDuration     = $edit.DurationSec
    DurationDeltaSec   = $durDelta
    OriginalFps        = $orig.Fps
    EditedFps          = $edit.Fps
    OriginalAudioCount = $orig.AudioStreamCount
    EditedAudioCount   = $edit.AudioStreamCount
    OriginalSizeBytes  = $orig.SizeBytes
    EditedSizeBytes    = $edit.SizeBytes
    SizeDeltaPct       = $sizeDeltaPct
    PsnrAverageDb      = $psnrAvg
    SsimAll            = $ssimAll
    QcArtifacts        = $qcFiles
    SynthIDNote        = 'Local QC verifies pixel/container metrics only. Invisible SynthID or cryptographic C2PA provenance requires official verification tools.'
}

$reportPath = Join-Path $outRoot 'qc_report.json'
$report | ConvertTo-Json -Depth 6 | Set-Content -LiteralPath $reportPath -Encoding UTF8

Write-Output ($report | ConvertTo-Json -Depth 6)
