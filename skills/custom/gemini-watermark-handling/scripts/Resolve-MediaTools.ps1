<#
.SYNOPSIS
Shared helper library for locating ffmpeg/ffprobe and probing media on Windows PowerShell 5.1.
#>

function Resolve-FFmpegTools {
    [CmdletBinding()]
    param(
        [string]$FFmpegPath,
        [string]$FFprobePath
    )

    $resolvedFFmpeg = $null
    $resolvedFFprobe = $null

    if ($FFmpegPath -and (Test-Path -LiteralPath $FFmpegPath -PathType Leaf)) {
        $resolvedFFmpeg = (Resolve-Path -LiteralPath $FFmpegPath).Path
    }
    if ($FFprobePath -and (Test-Path -LiteralPath $FFprobePath -PathType Leaf)) {
        $resolvedFFprobe = (Resolve-Path -LiteralPath $FFprobePath).Path
    }

    if (-not $resolvedFFmpeg) {
        $cmd = Get-Command 'ffmpeg' -ErrorAction SilentlyContinue
        if ($cmd -and $cmd.Source) { $resolvedFFmpeg = $cmd.Source }
    }
    if (-not $resolvedFFprobe) {
        $cmd = Get-Command 'ffprobe' -ErrorAction SilentlyContinue
        if ($cmd -and $cmd.Source) { $resolvedFFprobe = $cmd.Source }
    }

    if (-not $resolvedFFmpeg -or -not $resolvedFFprobe) {
        $searchRoots = @()
        if ($env:LOCALAPPDATA) {
            $searchRoots += (Join-Path $env:LOCALAPPDATA 'Microsoft\WinGet\Packages')
            $searchRoots += (Join-Path $env:LOCALAPPDATA 'Microsoft\WinGet\Links')
        }
        $searchRoots += @('C:\ffmpeg\bin', 'C:\Program Files\ffmpeg\bin')

        foreach ($root in $searchRoots) {
            if (-not (Test-Path -LiteralPath $root)) { continue }
            if (-not $resolvedFFmpeg) {
                $hit = Get-ChildItem -LiteralPath $root -Filter 'ffmpeg.exe' -Recurse -ErrorAction SilentlyContinue |
                    Sort-Object @{ Expression = { if ($_.FullName -match 'Gyan\.FFmpeg') { 0 } elseif ($_.FullName -match 'full_build') { 1 } else { 2 } } }, FullName |
                    Select-Object -First 1
                if ($hit) { $resolvedFFmpeg = $hit.FullName }
            }
            if (-not $resolvedFFprobe) {
                $hit = Get-ChildItem -LiteralPath $root -Filter 'ffprobe.exe' -Recurse -ErrorAction SilentlyContinue |
                    Sort-Object @{ Expression = { if ($_.FullName -match 'Gyan\.FFmpeg') { 0 } elseif ($_.FullName -match 'full_build') { 1 } else { 2 } } }, FullName |
                    Select-Object -First 1
                if ($hit) { $resolvedFFprobe = $hit.FullName }
            }
            if ($resolvedFFmpeg -and $resolvedFFprobe) { break }
        }
    }

    if (-not $resolvedFFmpeg) {
        throw "ffmpeg.exe not found in PATH or standard WinGet/install locations. Install FFmpeg (e.g., winget install Gyan.FFmpeg) or pass -FFmpegPath."
    }
    if (-not $resolvedFFprobe) {
        throw "ffprobe.exe not found in PATH or standard WinGet/install locations. Install FFmpeg (e.g., winget install Gyan.FFmpeg) or pass -FFprobePath."
    }

    return [PSCustomObject]@{
        FFmpeg  = $resolvedFFmpeg
        FFprobe = $resolvedFFprobe
    }
}

function Test-IsImageExtension {
    param([Parameter(Mandatory = $true)][string]$Path)
    $ext = ([System.IO.Path]::GetExtension($Path)).ToLowerInvariant()
    return ($ext -in @('.png', '.jpg', '.jpeg', '.webp', '.bmp', '.tif', '.tiff', '.avif'))
}

function Test-IsVideoExtension {
    param([Parameter(Mandatory = $true)][string]$Path)
    $ext = ([System.IO.Path]::GetExtension($Path)).ToLowerInvariant()
    return ($ext -in @('.mp4', '.mov', '.mkv', '.webm', '.avi', '.m4v', '.wmv', '.flv', '.gif'))
}

function ConvertTo-NumericRate {
    param([string]$RateText)
    if ([string]::IsNullOrWhiteSpace($RateText)) { return $null }
    if ($RateText -match '^(\d+(?:\.\d+)?)/(\d+(?:\.\d+)?)$') {
        $num = [double]$Matches[1]
        $den = [double]$Matches[2]
        if ($den -ne 0) { return [Math]::Round($num / $den, 4) }
        return $null
    }
    $val = 0.0
    if ([double]::TryParse($RateText, [System.Globalization.NumberStyles]::Float, [System.Globalization.CultureInfo]::InvariantCulture, [ref]$val)) {
        return [Math]::Round($val, 4)
    }
    return $null
}

function Get-MediaProbe {
    param(
        [Parameter(Mandatory = $true)][string]$FFprobePath,
        [Parameter(Mandatory = $true)][string]$MediaPath
    )

    if (-not (Test-Path -LiteralPath $MediaPath -PathType Leaf)) {
        throw "Media file not found: $MediaPath"
    }

    $args = @(
        '-v', 'error',
        '-print_format', 'json',
        '-show_format',
        '-show_streams',
        $MediaPath
    )
    $prevEap = $ErrorActionPreference
    try {
        $ErrorActionPreference = 'Continue'
        $raw = & $FFprobePath @args 2>&1
        $exit = $LASTEXITCODE
    }
    finally {
        $ErrorActionPreference = $prevEap
    }
    if ($exit -ne 0) {
        throw "ffprobe failed on '$MediaPath' (exit $exit): $(($raw | ForEach-Object { [string]$_ }) -join ' ')"
    }

    $json = (($raw | ForEach-Object { [string]$_ }) -join "`n") | ConvertFrom-Json
    $videoStream = $json.streams | Where-Object { $_.codec_type -eq 'video' } | Select-Object -First 1
    $audioStreams = @($json.streams | Where-Object { $_.codec_type -eq 'audio' })

    if (-not $videoStream) {
        throw "No image/video stream detected in '$MediaPath'."
    }

    $width = [int]$videoStream.width
    $height = [int]$videoStream.height
    $duration = $null
    if ($json.format.duration) {
        $tmp = 0.0
        if ([double]::TryParse([string]$json.format.duration, [System.Globalization.NumberStyles]::Float, [System.Globalization.CultureInfo]::InvariantCulture, [ref]$tmp)) {
            $duration = [Math]::Round($tmp, 4)
        }
    } elseif ($videoStream.duration) {
        $tmp = 0.0
        if ([double]::TryParse([string]$videoStream.duration, [System.Globalization.NumberStyles]::Float, [System.Globalization.CultureInfo]::InvariantCulture, [ref]$tmp)) {
            $duration = [Math]::Round($tmp, 4)
        }
    }

    $isImage = (Test-IsImageExtension -Path $MediaPath)
    if (-not $isImage -and $videoStream.nb_frames -eq '1' -and ($null -eq $duration -or $duration -le 0.1)) {
        $isImage = $true
    }

    $arNumeric = $null
    if ($height -gt 0) { $arNumeric = [Math]::Round($width / [double]$height, 5) }

    $dar = $videoStream.display_aspect_ratio
    if ([string]::IsNullOrWhiteSpace($dar) -or $dar -eq '0:1') {
        $gcd = Get-Gcd -A $width -B $height
        if ($gcd -gt 0) {
            $dar = "$([int]($width / $gcd)):$([int]($height / $gcd))"
        }
    }

    $fps = ConvertTo-NumericRate -RateText ([string]$videoStream.avg_frame_rate)
    if ($null -eq $fps -or $fps -eq 0) {
        $fps = ConvertTo-NumericRate -RateText ([string]$videoStream.r_frame_rate)
    }

    $provenanceTags = @{}
    $pattern = '(c2pa|jumbf|synthid|google|gemini|imagen|veo|watermark|provenance|creator|author|copyright|software|encoder|ai|comment|description|title)'
    if ($json.format.tags) {
        foreach ($prop in $json.format.tags.PSObject.Properties) {
            if ($prop.Name -match $pattern -or ([string]$prop.Value) -match $pattern) {
                $provenanceTags["format.$($prop.Name)"] = [string]$prop.Value
            }
        }
    }
    foreach ($s in $json.streams) {
        if ($s.tags) {
            foreach ($prop in $s.tags.PSObject.Properties) {
                if ($prop.Name -match $pattern -or ([string]$prop.Value) -match $pattern) {
                    $provenanceTags["stream$($s.index).$($prop.Name)"] = [string]$prop.Value
                }
            }
        }
    }

    $fileItem = Get-Item -LiteralPath $MediaPath

    return [PSCustomObject]@{
        Path             = $fileItem.FullName
        FileName         = $fileItem.Name
        Extension        = $fileItem.Extension.ToLowerInvariant()
        MediaKind        = if ($isImage) { 'image' } else { 'video' }
        SizeBytes        = [int64]$fileItem.Length
        FormatName       = [string]$json.format.format_name
        CodecName        = [string]$videoStream.codec_name
        PixelFormat      = [string]$videoStream.pix_fmt
        Width            = $width
        Height           = $height
        DisplayAspect    = [string]$dar
        AspectRatioFloat = $arNumeric
        DurationSec      = $duration
        Fps              = $fps
        FrameCount       = if ($videoStream.nb_frames -and $videoStream.nb_frames -match '^\d+$') { [int64]$videoStream.nb_frames } else { $null }
        AudioStreamCount = $audioStreams.Count
        AudioCodecs      = @($audioStreams | ForEach-Object { [string]$_.codec_name })
        ProvenanceTags   = $provenanceTags
        AllFormatTags    = $json.format.tags
    }
}

function Get-Gcd {
    param([int]$A, [int]$B)
    $x = [Math]::Abs($A)
    $y = [Math]::Abs($B)
    while ($y -ne 0) {
        $t = $y
        $y = $x % $y
        $x = $t
    }
    return $x
}

function Get-EvenFloor {
    param([int]$Value)
    if ($Value -lt 2) { return 2 }
    return ($Value - ($Value % 2))
}

function Invoke-FFmpegChecked {
    param(
        [Parameter(Mandatory = $true)][string]$FFmpegPath,
        [Parameter(Mandatory = $true)][string[]]$Arguments,
        [string]$Context = 'ffmpeg'
    )
    # PowerShell 5.1 turns stderr lines into ErrorRecords under ErrorActionPreference=Stop.
    $prevEap = $ErrorActionPreference
    try {
        $ErrorActionPreference = 'Continue'
        $output = & $FFmpegPath @Arguments 2>&1
        $exit = $LASTEXITCODE
    }
    finally {
        $ErrorActionPreference = $prevEap
    }
    if ($exit -ne 0) {
        $tail = ($output | Select-Object -Last 20 | ForEach-Object { [string]$_ }) -join "`n"
        throw "$Context failed (exit $exit):`n$tail"
    }
    return (($output | ForEach-Object { [string]$_ }) -join "`n")
}
