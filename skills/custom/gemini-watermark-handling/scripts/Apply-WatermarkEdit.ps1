<#
.SYNOPSIS
Applies a non-destructive authorized visual edit (Crop or Localized Presentation Blur) to a Gemini image or video.

.DESCRIPTION
Never overwrites the original file or any existing file. Preserves container metadata (-map_metadata 0)
and copies audio streams (-c:a copy) for videos. Uses high-quality export presets and verifies the
original file SHA-256 remains unchanged.
#>
[CmdletBinding()]
param(
    [Parameter(Mandatory = $true)][string]$InputPath,
    [Parameter(Mandatory = $true)][string]$OutputPath,
    [Parameter(Mandatory = $true)][ValidateSet('Crop', 'Blur')][string]$Mode,
    [Parameter(Mandatory = $true)][ValidateRange(0, 100000)][int]$X,
    [Parameter(Mandatory = $true)][ValidateRange(0, 100000)][int]$Y,
    [Parameter(Mandatory = $true)][ValidateRange(2, 100000)][int]$Width,
    [Parameter(Mandatory = $true)][ValidateRange(2, 100000)][int]$Height,
    [ValidateSet('gblur', 'boxblur')][string]$BlurFilter = 'gblur',
    [ValidateRange(0.5, 100.0)][double]$BlurSigma = 14.0,
    [ValidateRange(1, 100)][int]$BoxRadius = 12,
    [ValidateRange(1, 5)][int]$BoxPower = 2,
    [ValidateRange(0, 64)][int]$FeatherPx = 0,
    [double]$StartTime = -1,
    [double]$EndTime = -1,
    [ValidateRange(0, 51)][int]$Crf = -1,
    [string]$Preset = 'slow',
    [string]$FFmpegPath,
    [string]$FFprobePath
)

$ErrorActionPreference = 'Stop'
. (Join-Path $PSScriptRoot 'Resolve-MediaTools.ps1')

if (-not (Test-Path -LiteralPath $InputPath -PathType Leaf)) {
    throw "Input file not found: $InputPath"
}

$inFull = (Resolve-Path -LiteralPath $InputPath).Path
$outFull = [System.IO.Path]::GetFullPath($OutputPath)

if ([string]::Equals($inFull, $outFull, [System.StringComparison]::OrdinalIgnoreCase)) {
    throw "Safety refusal: OutputPath cannot equal InputPath. Originals must never be overwritten."
}
if (Test-Path -LiteralPath $outFull) {
    throw "Safety refusal: OutputPath already exists ('$outFull'). Choose a new filename to avoid overwriting."
}

$outParent = Split-Path -Path $outFull -Parent
if ($outParent -and -not (Test-Path -LiteralPath $outParent)) {
    New-Item -ItemType Directory -Path $outParent -Force | Out-Null
}

$tools = Resolve-FFmpegTools -FFmpegPath $FFmpegPath -FFprobePath $FFprobePath
$probe = Get-MediaProbe -FFprobePath $tools.FFprobe -MediaPath $inFull
$preHash = (Get-FileHash -LiteralPath $inFull -Algorithm SHA256).Hash

# Validate bounds
if ($X -ge $probe.Width -or $Y -ge $probe.Height) {
    throw "Region origin ($X, $Y) is outside media bounds ($($probe.Width)x$($probe.Height))."
}
$effW = [Math]::Min($Width, $probe.Width - $X)
$effH = [Math]::Min($Height, $probe.Height - $Y)
$outExt = ([System.IO.Path]::GetExtension($outFull)).ToLowerInvariant()

$isVideoOut = ($probe.MediaKind -eq 'video' -or ($outExt -in @('.mp4', '.mov', '.mkv', '.webm', '.avi', '.m4v')))
$notes = @()

if ($effW -ne $Width -or $effH -ne $Height) {
    $notes += "Clamped region size from ${Width}x${Height} to ${effW}x${effH} to stay within source bounds."
}

if ($Mode -eq 'Crop') {
    if ($isVideoOut -or $outExt -in @('.jpg', '.jpeg', '.webp')) {
        $evenW = Get-EvenFloor -Value $effW
        $evenH = Get-EvenFloor -Value $effH
        if ($evenW -ne $effW -or $evenH -ne $effH) {
            $notes += "Adjusted crop dimensions from ${effW}x${effH} to even ${evenW}x${evenH} for YUV 4:2:0 codec compatibility."
            $effW = $evenW
            $effH = $evenH
        }
    }
    if ($effW -lt 16 -or $effH -lt 16) {
        throw "Resulting crop dimensions (${effW}x${effH}) are too small."
    }
    $newAr = $effW / [double]$effH
    $arDeltaPct = [Math]::Round((($newAr - $probe.AspectRatioFloat) / $probe.AspectRatioFloat) * 100.0, 2)
    if ([Math]::Abs($arDeltaPct) -gt 1.5) {
        $notes += "Aspect ratio changed by ${arDeltaPct}% (from $($probe.AspectRatioFloat) to $([Math]::Round($newAr, 5)))."
    }
}

# Build FFmpeg filtergraph
$filterArgs = @()
if ($Mode -eq 'Crop') {
    $filterArgs = @('-vf', "crop=${effW}:${effH}:${X}:${Y}")
}
else {
    # Localized presentation blur
    if ($BlurFilter -eq 'gblur') {
        $sigmaStr = $BlurSigma.ToString([System.Globalization.CultureInfo]::InvariantCulture)
        $blurExpr = "gblur=sigma=${sigmaStr}"
    }
    else {
        # Ensure boxblur radius does not exceed half of the smallest cropped dimension (FFmpeg constraint)
        $maxRad = [Math]::Max(1, [int][Math]::Floor([Math]::Min($effW, $effH) / 2.0) - 1)
        $useRad = [Math]::Min($BoxRadius, $maxRad)
        if ($useRad -ne $BoxRadius) {
            $notes += "Clamped boxblur radius from $BoxRadius to $useRad for region size ${effW}x${effH}."
        }
        $blurExpr = "boxblur=luma_radius=${useRad}:luma_power=${BoxPower}"
    }

    $enableExpr = ''
    if ($StartTime -ge 0 -or $EndTime -ge 0) {
        $s = if ($StartTime -ge 0) { $StartTime.ToString([System.Globalization.CultureInfo]::InvariantCulture) } else { '0' }
        $e = if ($EndTime -ge 0) { $EndTime.ToString([System.Globalization.CultureInfo]::InvariantCulture) } else {
            if ($probe.DurationSec) { ($probe.DurationSec + 1).ToString([System.Globalization.CultureInfo]::InvariantCulture) } else { '999999' }
        }
        $enableExpr = ":enable='between(t,${s},${e})'"
        $notes += "Applied localized blur only between ${s}s and ${e}s."
    }

    if ($FeatherPx -gt 0) {
        $maxF = [Math]::Max(1, [int][Math]::Floor([Math]::Min($effW, $effH) / 2.0))
        $f = [Math]::Min($FeatherPx, $maxF)
        if ($f -ne $FeatherPx) {
            $notes += "Clamped FeatherPx from $FeatherPx to $f for region size ${effW}x${effH}."
        }
        # Smooth linear ramp alpha feather along all four edges (commas escaped for FFmpeg filtergraph)
        $alphaExpr = "255*min(1\,min(min(X\,W-1-X)\,min(Y\,H-1-Y))/${f})"
        $fc = "[0:v]split=2[base][src];" +
              "[src]crop=${effW}:${effH}:${X}:${Y},${blurExpr},format=rgba,geq=r='r(X,Y)':g='g(X,Y)':b='b(X,Y)':a='${alphaExpr}'[breg];" +
              "[base][breg]overlay=${X}:${Y}:format=auto${enableExpr}[out]"
    }
    else {
        $fc = "[0:v]split=2[base][src];" +
              "[src]crop=${effW}:${effH}:${X}:${Y},${blurExpr}[breg];" +
              "[base][breg]overlay=${X}:${Y}:format=auto${enableExpr}[out]"
    }
    $filterArgs = @('-filter_complex', $fc, '-map', '[out]')
}

# Build output encoding args (high quality, preserving metadata & audio)
$ffArgs = @('-n', '-v', 'error', '-i', $inFull) + $filterArgs + @('-map_metadata', '0')

if ($probe.MediaKind -eq 'image' -and -not $isVideoOut) {
    switch ($outExt) {
        '.png'  { $ffArgs += @('-compression_level', '6', '-frames:v', '1') }
        '.jpg'  { $ffArgs += @('-q:v', '2', '-frames:v', '1') }
        '.jpeg' { $ffArgs += @('-q:v', '2', '-frames:v', '1') }
        '.webp' { $ffArgs += @('-quality', '95', '-frames:v', '1') }
        default { $ffArgs += @('-frames:v', '1') }
    }
}
else {
    # Map original audio streams if present, preserving codecs
    if ($probe.AudioStreamCount -gt 0) {
        $ffArgs += @('-map', '0:a?', '-c:a', 'copy')
    }
    switch ($outExt) {
        '.webm' {
            $useCrf = if ($Crf -ge 0) { $Crf } else { 24 }
            $ffArgs += @('-c:v', 'libvpx-vp9', '-crf', "$useCrf", '-b:v', '0', '-pix_fmt', 'yuv420p')
        }
        default {
            if ($probe.CodecName -eq 'hevc') {
                $useCrf = if ($Crf -ge 0) { $Crf } else { 18 }
                $ffArgs += @('-c:v', 'libx265', '-crf', "$useCrf", '-preset', $Preset, '-pix_fmt', 'yuv420p')
            }
            else {
                $useCrf = if ($Crf -ge 0) { $Crf } else { 17 }
                $ffArgs += @('-c:v', 'libx264', '-crf', "$useCrf", '-preset', $Preset, '-pix_fmt', 'yuv420p')
            }
            if ($outExt -in @('.mp4', '.m4v', '.mov')) {
                $ffArgs += @('-movflags', '+faststart')
            }
        }
    }
}

$ffArgs += $outFull

Invoke-FFmpegChecked -FFmpegPath $tools.FFmpeg -Context "Apply $Mode edit" -Arguments $ffArgs | Out-Null

# Verify original file remained untouched and edited file probes cleanly
$postHash = (Get-FileHash -LiteralPath $inFull -Algorithm SHA256).Hash
if ($preHash -ne $postHash) {
    throw "CRITICAL: Original file SHA-256 changed during operation!"
}
$outProbe = Get-MediaProbe -FFprobePath $tools.FFprobe -MediaPath $outFull

$result = [PSCustomObject]@{
    Status            = 'OK'
    Mode              = $Mode
    OriginalPath      = $inFull
    OriginalSha256    = $preHash
    OriginalIntact    = ($preHash -eq $postHash)
    EditedPath        = $outFull
    EditedSizeBytes   = $outProbe.SizeBytes
    RegionPx          = [PSCustomObject]@{ X = $X; Y = $Y; Width = $effW; Height = $effH }
    BlurSettings      = if ($Mode -eq 'Blur') { [PSCustomObject]@{ Filter = $BlurFilter; Sigma = $BlurSigma; BoxRadius = $BoxRadius; BoxPower = $BoxPower; FeatherPx = $FeatherPx; StartTime = $StartTime; EndTime = $EndTime } } else { $null }
    OriginalDims      = "$($probe.Width)x$($probe.Height)"
    EditedDims        = "$($outProbe.Width)x$($outProbe.Height)"
    OriginalAspect    = $probe.DisplayAspect
    EditedAspect      = $outProbe.DisplayAspect
    EditedCodec       = $outProbe.CodecName
    MetadataPreserved = 'Requested via -map_metadata 0 (cryptographic C2PA re-signing not supported by FFmpeg).'
    Notes             = $notes
}

Write-Output ($result | ConvertTo-Json -Depth 6)
