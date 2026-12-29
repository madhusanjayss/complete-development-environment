param(
    [int]$Port = 9222,
    [string]$StartUrl = "https://aistudio.google.com/generate-speech"
)
$ErrorActionPreference = "Stop"
$chrome = "C:\Program Files\Google\Chrome\Application\chrome.exe"
if (-not (Test-Path $chrome)) { throw "Google Chrome not found at $chrome" }
$profile = Join-Path $env:LOCALAPPDATA "chrome-aistudio-mcp\profile"
New-Item -ItemType Directory -Path $profile -Force | Out-Null
$argLine = "--remote-debugging-port=$Port --user-data-dir=`"$profile`" --no-first-run --no-default-browser-check `"$StartUrl`""
Start-Process -FilePath $chrome -ArgumentList $argLine
Start-Sleep -Seconds 3
$v = Invoke-RestMethod -Uri "http://127.0.0.1:$Port/json/version" -TimeoutSec 5
Write-Output "CHROME_CDP_OK port=$Port browser=$($v.Browser) profile=$profile"
