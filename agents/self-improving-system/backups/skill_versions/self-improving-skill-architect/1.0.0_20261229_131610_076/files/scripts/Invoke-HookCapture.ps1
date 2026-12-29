<#
.SYNOPSIS
    Antigravity lifecycle hook handler for Self-Improving Skill Architect.
.DESCRIPTION
    Reads protojson camelCase payload from stdin, writes strict protojson response
    to stdout, and always exits 0 (fail-open).
    - SessionStart: emits one compact systemMessage reminder to query skill memory.
    - PostToolUse (run_command): if 'error' is non-empty, appends a secret-redacted
      record to reports/auto_captured_failures.jsonl.
    Windows PowerShell 5.1 compatible.
#>
[CmdletBinding()]
param(
    [string]$SystemRoot = (Join-Path $env:USERPROFILE '.gemini\config\self-improving-system')
)

$ErrorActionPreference = 'SilentlyContinue'

function Protect-Secrets {
    param([string]$InputText)
    if (-not $InputText) { return '' }
    $s = $InputText
    $s = [regex]::Replace($s, '(?i)(Bearer\s+)[A-Za-z0-9._\-+/=]+', '$1[REDACTED]')
    $s = [regex]::Replace($s, '\bsk-[A-Za-z0-9]{20,}\b', '[REDACTED_KEY]')
    $s = [regex]::Replace($s, '\bAIza[0-9A-Za-z\-_]{30,}\b', '[REDACTED_KEY]')
    $s = [regex]::Replace($s, '\bgh[pousr]_[A-Za-z0-9]{30,}\b', '[REDACTED_TOKEN]')
    $s = [regex]::Replace($s, '\bxox[baprs]-[A-Za-z0-9\-]{20,}\b', '[REDACTED_TOKEN]')
    $s = [regex]::Replace($s, '(?i)((api[_-]?key|token|secret|password|csrf[_-]?token)\s*[:=]\s*["'']?)[^\s"'',;&]+', '$1[REDACTED]')
    if ($s.Length -gt 400) { $s = $s.Substring(0, 400) + '...[truncated]' }
    return $s
}

function Emit-Json {
    param([string]$Json)
    [Console]::Out.WriteLine($Json)
}

try {
    $raw = [Console]::In.ReadToEnd()
    if (-not $raw -or $raw.Trim() -eq '') {
        Emit-Json '{}'
        exit 0
    }
    $payload = $raw | ConvertFrom-Json -ErrorAction Stop
    $evt = [string]$payload.hookEventName

    if ($evt -eq 'SessionStart') {
        $msg = 'Self-Improving Skill Architect is active. Before complex multi-step tasks, consult ~/.gemini/config/self-improving-system/knowledge/ (e.g., via skills/self-improving-skill-architect/scripts/Search-SkillMemory.ps1). Known host limits: Windows PowerShell 5.1 only (no Python/uv/git/pwsh; Node.js v26.15.1 is at C:\Program Files\nodejs\node.exe outside PATH). After errors, user corrections, or meaningful executions, activate self-improving-skill-architect to record lessons and apply controlled improvements.'
        $resp = [pscustomobject]@{
            injectSteps = @(
                [pscustomobject]@{
                    systemMessage = [pscustomobject]@{
                        systemMessage = $msg
                    }
                }
            )
        }
        Emit-Json (ConvertTo-Json -InputObject $resp -Depth 6 -Compress)
        exit 0
    }

    if ($evt -eq 'PostToolUse') {
        $errProp = $payload.PSObject.Properties['error']
        $errVal = if ($errProp) { [string]$errProp.Value } else { '' }
        if ($errVal -and $errVal.Trim() -ne '') {
            $reportsDir = Join-Path $SystemRoot 'reports'
            if (-not (Test-Path -LiteralPath $reportsDir)) {
                New-Item -ItemType Directory -Force -Path $reportsDir | Out-Null
            }
            $logPath = Join-Path $reportsDir 'auto_captured_failures.jsonl'
            $toolName = ''
            $cmdPreview = ''
            if ($payload.PSObject.Properties['toolCall'] -and $payload.toolCall) {
                $toolName = [string]$payload.toolCall.name
                if ($payload.toolCall.PSObject.Properties['args'] -and $payload.toolCall.args) {
                    if ($payload.toolCall.args.PSObject.Properties['CommandLine']) {
                        $cmdPreview = [string]$payload.toolCall.args.CommandLine
                    }
                }
            }
            $entry = [pscustomobject]@{
                timestamp = (Get-Date).ToString('o')
                conversationId = [string]$payload.conversationId
                stepIdx = $payload.stepIdx
                toolName = $toolName
                error = (Protect-Secrets $errVal)
                commandPreview = (Protect-Secrets $cmdPreview)
            }
            $line = (ConvertTo-Json -InputObject $entry -Compress) + "`r`n"
            $enc = New-Object System.Text.UTF8Encoding($false)
            [System.IO.File]::AppendAllText($logPath, $line, $enc)
        }
        Emit-Json '{}'
        exit 0
    }

    Emit-Json '{}'
    exit 0
} catch {
    Emit-Json '{}'
    exit 0
}
