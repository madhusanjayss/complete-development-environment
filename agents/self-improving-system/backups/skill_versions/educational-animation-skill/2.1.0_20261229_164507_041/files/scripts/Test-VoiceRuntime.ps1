<#
.SYNOPSIS
    Probes Python, edge-tts, and Node.js availability before running generate_voice_sync.py.
.DESCRIPTION
    Executes candidates via version check (never trusts Get-Command alone because
    Windows ships a Microsoft Store App Execution Alias stub for python.exe).
    Emits JSON recommending: 'mp3-edge-tts' | 'install-edge-tts' | 'webspeech-fallback'.
    Windows PowerShell 5.1 compatible.
#>
[CmdletBinding()]
param(
    [string[]]$PythonCandidates = @('python', 'python3', 'py -3')
)

Set-StrictMode -Version 2.0
$ErrorActionPreference = 'Continue'

function Resolve-CmdToken {
    param([string]$Candidate)
    $trimmed = $Candidate.Trim()
    $unquoted = $trimmed.Trim('"')
    if (Test-Path -LiteralPath $unquoted -PathType Leaf) {
        return ('"' + $unquoted + '"')
    }
    return $trimmed
}

function Test-PythonCandidate {
    param([string]$Candidate)
    $expr = Resolve-CmdToken -Candidate $Candidate
    $raw = (cmd /c "call $expr --version 2>&1" | Out-String).Trim()
    $code = $LASTEXITCODE
    $isStoreStub = ($raw -match '(?i)Python was not found|Microsoft Store|App execution aliases')
    $looksPython = ($raw -match '^Python\s+3\.\d+')
    if ($code -eq 0 -and -not $isStoreStub -and $looksPython) {
        return [ordered]@{
            candidate = $Candidate
            cmdExpr = $expr
            usable = $true
            exitCode = $code
            version = $raw
            isStoreStub = $false
        }
    }
    return [ordered]@{
        candidate = $Candidate
        usable = $false
        exitCode = $code
        output = $(if ($raw.Length -gt 160) { $raw.Substring(0, 160) + '...' } else { $raw })
        isStoreStub = $isStoreStub
    }
}

$probeResults = New-Object System.Collections.Generic.List[object]
$usablePython = $null
foreach ($cand in $PythonCandidates) {
    $res = Test-PythonCandidate -Candidate $cand
    $probeResults.Add([pscustomobject]$res)
    if (-not $usablePython -and $res.usable) {
        $usablePython = $res
    }
}

$edgeTtsAvailable = $false
$edgeTtsVersion = ''
if ($usablePython) {
    $etRaw = (cmd /c "call $($usablePython.cmdExpr) -c `"import edge_tts; print(getattr(edge_tts, '__version__', 'installed'))`" 2>&1" | Out-String).Trim()
    if ($LASTEXITCODE -eq 0 -and $etRaw) {
        $edgeTtsAvailable = $true
        $edgeTtsVersion = $etRaw
    }
}

# Check Node.js availability (for optional HeadTTS / static server alternatives)
$nodePath = $null
$cmdNode = Get-Command node.exe -ErrorAction SilentlyContinue
if ($cmdNode) { $nodePath = $cmdNode.Source }
elseif (Test-Path -LiteralPath 'C:\Program Files\nodejs\node.exe') { $nodePath = 'C:\Program Files\nodejs\node.exe' }
$nodeVer = if ($nodePath) { ((& $nodePath --version 2>&1) | Out-String).Trim() } else { '' }

$recommendedMode = if ($usablePython -and $edgeTtsAvailable) {
    'mp3-edge-tts'
} elseif ($usablePython) {
    'install-edge-tts'
} else {
    'webspeech-fallback'
}

$summaryNote = switch ($recommendedMode) {
    'mp3-edge-tts'       { "Run: $($usablePython.candidate) scripts/generate_voice_sync.py narration.json --out audio" }
    'install-edge-tts'   { "Python found ($($usablePython.version)); install edge-tts with: $($usablePython.candidate) -m pip install -U edge-tts - or use Web Speech API fallback." }
    'webspeech-fallback' { 'No usable Python 3 interpreter found (Store alias stubs ignored). Skip scripts/generate_voice_sync.py and ship Web Speech API (onboundary) fallback.' }
}

$out = [pscustomobject]@{
    timestamp = (Get-Date).ToString('o')
    pythonAvailable = [bool]$usablePython
    pythonCandidate = $(if ($usablePython) { $usablePython.candidate } else { $null })
    pythonVersion = $(if ($usablePython) { $usablePython.version } else { $null })
    edgeTtsAvailable = $edgeTtsAvailable
    edgeTtsVersion = $edgeTtsVersion
    nodeAvailable = [bool]$nodePath
    nodeOnPath = [bool]$cmdNode
    nodePath = $nodePath
    nodeVersion = $nodeVer
    recommendedMode = $recommendedMode
    nextAction = $summaryNote
    probes = $probeResults.ToArray()
}

ConvertTo-Json -InputObject $out -Depth 5
