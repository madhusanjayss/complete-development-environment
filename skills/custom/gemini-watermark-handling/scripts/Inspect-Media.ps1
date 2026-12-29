<#
.SYNOPSIS
Inspects an image or video for Gemini visible watermark locations, metadata/provenance tags, and frame consistency.

.DESCRIPTION
Read-only with respect to the source file. Computes SHA-256, probes streams/tags via ffprobe,
and writes preview images, corner crop sheets, and (for videos) evenly spaced timeline frames
plus a bottom-right corner strip to OutputDir for visual inspection.
#>
[CmdletBinding()]
param(
    [Parameter(Mandatory = $true)][string]$InputPath,
    [Parameter(Mandatory = $true)][string]$OutputDir,
    [ValidateRange(2, 24)][int]$SampleCount = 8,
    [ValidateRange(0.08, 0.45)][double]$CornerFraction = 0.22,
    [string]$FFmpegPath,
    [string]$FFprobePath
)

$ErrorActionPreference = 'Stop'
. (Join-Path $PSScriptRoot 'Resolve-MediaTools.ps1')

if (-not (Test-Path -LiteralPath $InputPath -PathType Leaf)) {
    throw "Input media file not found: $InputPath"
}

$tools = Resolve-FFmpegTools -FFmpegPath $FFmpegPath -FFprobePath $FFprobePath
$probe = Get-MediaProbe -FFprobePath $tools.FFprobe -MediaPath $InputPath
$sha256 = (Get-FileHash -LiteralPath $probe.Path -Algorithm SHA256).Hash

if (-not (Test-Path -LiteralPath $OutputDir)) {
    New-Item -ItemType Directory -Path $OutputDir -Force | Out-Null
}
$outRoot = (Resolve-Path -LiteralPath $OutputDir).Path

$artifacts = @()
$sampleTimestamps = @()

$cornerW = [Math]::Max(32, [Math]::Min($probe.Width, [int][Math]::Round($probe.Width * $CornerFraction)))
$cornerH = [Math]::Max(32, [Math]::Min($probe.Height, [int][Math]::Round($probe.Height * $CornerFraction)))
$cornerXRight = $probe.Width - $cornerW
$cornerYBottom = $probe.Height - $cornerH

if ($probe.MediaKind -eq 'image') {
    $previewPath = Join-Path $outRoot 'preview_full.png'
    Invoke-FFmpegChecked -FFmpegPath $tools.FFmpeg -Context 'Export image preview' -Arguments @(
        '-y', '-v', 'error', '-i', $probe.Path, '-frames:v', '1', $previewPath
    ) | Out-Null
    $artifacts += $previewPath

    # 2x2 corner contact sheet: TL | TR / BL | BR (each corner scaled to 480 px wide for easy visual review)
    $tileW = 480
    $tileH = [Math]::Max(64, (Get-EvenFloor -Value ([int][Math]::Round($tileW * ($cornerH / [double]$cornerW)))))
    $cornersPath = Join-Path $outRoot 'corners_sheet_TL_TR_BL_BR.png'
    $fc = "[0:v]split=4[c1][c2][c3][c4];" +
          "[c1]crop=${cornerW}:${cornerH}:0:0,scale=${tileW}:${tileH}:flags=lanczos,pad=$($tileW+4):$($tileH+4):2:2:color=0x333333[tl];" +
          "[c2]crop=${cornerW}:${cornerH}:${cornerXRight}:0,scale=${tileW}:${tileH}:flags=lanczos,pad=$($tileW+4):$($tileH+4):2:2:color=0x333333[tr];" +
          "[c3]crop=${cornerW}:${cornerH}:0:${cornerYBottom},scale=${tileW}:${tileH}:flags=lanczos,pad=$($tileW+4):$($tileH+4):2:2:color=0x333333[bl];" +
          "[c4]crop=${cornerW}:${cornerH}:${cornerXRight}:${cornerYBottom},scale=${tileW}:${tileH}:flags=lanczos,pad=$($tileW+4):$($tileH+4):2:2:color=0x333333[br];" +
          "[tl][tr]hstack=inputs=2[top];[bl][br]hstack=inputs=2[bot];[top][bot]vstack=inputs=2[out]"
    Invoke-FFmpegChecked -FFmpegPath $tools.FFmpeg -Context 'Create image corner sheet' -Arguments @(
        '-y', '-v', 'error', '-i', $probe.Path, '-filter_complex', $fc, '-map', '[out]', '-frames:v', '1', $cornersPath
    ) | Out-Null
    $artifacts += $cornersPath
}
else {
    $framesDir = Join-Path $outRoot 'frames'
    if (-not (Test-Path -LiteralPath $framesDir)) {
        New-Item -ItemType Directory -Path $framesDir -Force | Out-Null
    }

    $dur = if ($probe.DurationSec -and $probe.DurationSec -gt 0) { $probe.DurationSec } else { 1.0 }
    $maxSeek = [Math]::Max(0.0, $dur - 0.15)
    $brList = @()
    $framePaths = @()

    for ($i = 0; $i -lt $SampleCount; $i++) {
        $frac = if ($SampleCount -eq 1) { 0.0 } else { $i / [double]($SampleCount - 1) }
        $ts = [Math]::Round($maxSeek * $frac, 3)
        $tsStr = $ts.ToString([System.Globalization.CultureInfo]::InvariantCulture)
        $sampleTimestamps += $ts

        $fPath = Join-Path $framesDir ("frame_{0:D2}_{1:F2}s.png" -f ($i + 1), $ts)
        Invoke-FFmpegChecked -FFmpegPath $tools.FFmpeg -Context "Extract sample frame $($i + 1)" -Arguments @(
            '-y', '-v', 'error', '-ss', $tsStr, '-i', $probe.Path, '-frames:v', '1', $fPath
        ) | Out-Null
        $framePaths += $fPath
        $artifacts += $fPath

        $brPath = Join-Path $framesDir ("br_corner_{0:D2}.png" -f ($i + 1))
        $brCrop = "crop=${cornerW}:${cornerH}:${cornerXRight}:${cornerYBottom},scale=320:-2:flags=lanczos,pad=iw+4:ih+4:2:2:color=0x333333"
        Invoke-FFmpegChecked -FFmpegPath $tools.FFmpeg -Context "Extract bottom-right corner $($i + 1)" -Arguments @(
            '-y', '-v', 'error', '-i', $fPath, '-vf', $brCrop, '-frames:v', '1', $brPath
        ) | Out-Null
        $brList += $brPath
    }

    # Build timeline grid of full sampled frames (2 rows x ceil(N/2) cols)
    $cols = [Math]::Ceiling($framePaths.Count / 2.0)
    $rows = 2
    if ($framePaths.Count -le 3) { $cols = $framePaths.Count; $rows = 1 }

    $tileArgs = @('-y', '-v', 'error')
    foreach ($fp in $framePaths) { $tileArgs += @('-i', $fp) }
    $prepParts = @()
    $stackInputs = @()
    for ($i = 0; $i -lt $framePaths.Count; $i++) {
        $prepParts += "[$i`:v]scale=480:-2:flags=lanczos,pad=iw+4:ih+4:2:2:color=0x333333[s$i]"
        $stackInputs += "[s$i]"
    }
    $layout = @()
    $xExpr = '0'
    for ($c = 0; $c -lt $cols; $c++) {
        for ($r = 0; $r -lt $rows; $r++) {
            $idx = $r * $cols + $c
            if ($idx -lt $framePaths.Count) {
                $px = if ($c -eq 0) { '0' } else { ($c..1 | ForEach-Object { 'w0' }) -join '+' }
                $py = if ($r -eq 0) { '0' } else { ($r..1 | ForEach-Object { 'h0' }) -join '+' }
                $layout += "${px}_${py}"
            }
        }
    }
    # Use sequential row-major ordering matching xstack indices
    $rowMajor = @()
    for ($i = 0; $i -lt $framePaths.Count; $i++) {
        $r = [Math]::Floor($i / $cols)
        $c = $i % $cols
        $px = if ($c -eq 0) { '0' } else { ((1..$c) | ForEach-Object { 'w0' }) -join '+' }
        $py = if ($r -eq 0) { '0' } else { ((1..$r) | ForEach-Object { 'h0' }) -join '+' }
        $rowMajor += "${px}_${py}"
    }

    $gridPath = Join-Path $outRoot 'timeline_frames_grid.png'
    $gridFc = ($prepParts -join ';') + ';' + ($stackInputs -join '') + "xstack=inputs=$($framePaths.Count):layout=$($rowMajor -join '|'):fill=black[out]"
    $tileArgs += @('-filter_complex', $gridFc, '-map', '[out]', '-frames:v', '1', $gridPath)
    Invoke-FFmpegChecked -FFmpegPath $tools.FFmpeg -Context 'Build timeline grid' -Arguments $tileArgs | Out-Null
    $artifacts += $gridPath

    # Build bottom-right corner strip across sampled frames to check stationary vs moving mark
    $brStripPath = Join-Path $outRoot 'bottom_right_timeline_strip.png'
    $brArgs = @('-y', '-v', 'error')
    foreach ($bp in $brList) { $brArgs += @('-i', $bp) }
    $brRefs = (0..($brList.Count - 1) | ForEach-Object { "[$_`:v]" }) -join ''
    $brFc = "${brRefs}hstack=inputs=$($brList.Count)[out]"
    $brArgs += @('-filter_complex', $brFc, '-map', '[out]', '-frames:v', '1', $brStripPath)
    Invoke-FFmpegChecked -FFmpegPath $tools.FFmpeg -Context 'Build bottom-right strip' -Arguments $brArgs | Out-Null
    $artifacts += $brStripPath

    # Also build 2x2 corner sheet from first frame (TL, TR, BL, BR)
    $firstFrame = $framePaths[0]
    $tileW = 480
    $tileH = [Math]::Max(64, (Get-EvenFloor -Value ([int][Math]::Round($tileW * ($cornerH / [double]$cornerW)))))
    $cornersPath = Join-Path $outRoot 'frame01_corners_TL_TR_BL_BR.png'
    $cfc = "[0:v]split=4[c1][c2][c3][c4];" +
           "[c1]crop=${cornerW}:${cornerH}:0:0,scale=${tileW}:${tileH}:flags=lanczos,pad=$($tileW+4):$($tileH+4):2:2:color=0x333333[tl];" +
           "[c2]crop=${cornerW}:${cornerH}:${cornerXRight}:0,scale=${tileW}:${tileH}:flags=lanczos,pad=$($tileW+4):$($tileH+4):2:2:color=0x333333[tr];" +
           "[c3]crop=${cornerW}:${cornerH}:0:${cornerYBottom},scale=${tileW}:${tileH}:flags=lanczos,pad=$($tileW+4):$($tileH+4):2:2:color=0x333333[bl];" +
           "[c4]crop=${cornerW}:${cornerH}:${cornerXRight}:${cornerYBottom},scale=${tileW}:${tileH}:flags=lanczos,pad=$($tileW+4):$($tileH+4):2:2:color=0x333333[br];" +
           "[tl][tr]hstack=inputs=2[top];[bl][br]hstack=inputs=2[bot];[top][bot]vstack=inputs=2[out]"
    Invoke-FFmpegChecked -FFmpegPath $tools.FFmpeg -Context 'Create frame 1 corner sheet' -Arguments @(
        '-y', '-v', 'error', '-i', $firstFrame, '-filter_complex', $cfc, '-map', '[out]', '-frames:v', '1', $cornersPath
    ) | Out-Null
    $artifacts += $cornersPath
}

$summary = [PSCustomObject]@{
    InspectedAt       = (Get-Date).ToString('o')
    SourcePath        = $probe.Path
    SourceSha256      = $sha256
    MediaKind         = $probe.MediaKind
    FormatName        = $probe.FormatName
    CodecName         = $probe.CodecName
    PixelFormat       = $probe.PixelFormat
    Width             = $probe.Width
    Height            = $probe.Height
    DisplayAspect     = $probe.DisplayAspect
    AspectRatioFloat  = $probe.AspectRatioFloat
    DurationSec       = $probe.DurationSec
    Fps               = $probe.Fps
    FrameCount        = $probe.FrameCount
    AudioStreamCount  = $probe.AudioStreamCount
    AudioCodecs       = $probe.AudioCodecs
    SizeBytes         = $probe.SizeBytes
    CornerCropBoxPx   = [PSCustomObject]@{ Width = $cornerW; Height = $cornerH; RightX = $cornerXRight; BottomY = $cornerYBottom }
    SampleTimestamps  = $sampleTimestamps
    ProvenanceTags    = $probe.ProvenanceTags
    SynthIDNote       = 'Pixel-level SynthID presence cannot be verified locally by ffprobe; absence of metadata tags does not prove media is unmarked.'
    InspectionFiles   = $artifacts
    FFmpegUsed        = $tools.FFmpeg
    FFprobeUsed       = $tools.FFprobe
}

$summaryPath = Join-Path $outRoot 'inspection_summary.json'
$summary | ConvertTo-Json -Depth 6 | Set-Content -LiteralPath $summaryPath -Encoding UTF8

Write-Output ($summary | ConvertTo-Json -Depth 6)
