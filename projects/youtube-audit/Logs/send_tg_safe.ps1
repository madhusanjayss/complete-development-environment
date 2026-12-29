param(
    [string]$Message = "",
    [string]$FilePath = "",
    [string]$Caption = ""
)
$ErrorActionPreference = "Stop"
Add-Type -AssemblyName System.Net.Http
$cfgPath = Join-Path $env:LOCALAPPDATA "YouTube_Audit\telegram.dpapi.json"
$cfg = Get-Content -Raw $cfgPath | ConvertFrom-Json
$chatId = [string]$cfg.chatId
$sec = ConvertTo-SecureString ([string]$cfg.encryptedToken)
$bstr = [System.Runtime.InteropServices.Marshal]::SecureStringToBSTR($sec)
$client = New-Object System.Net.Http.HttpClient
$client.Timeout = [TimeSpan]::FromSeconds(240)
try {
    $token = [System.Runtime.InteropServices.Marshal]::PtrToStringAuto($bstr)
    if ($FilePath) {
        if (-not (Test-Path -LiteralPath $FilePath)) { throw "File not found: $FilePath" }
        $uri = "https://api.telegram.org/bot$token/sendDocument"
        $form = New-Object System.Net.Http.MultipartFormDataContent
        $form.Add((New-Object System.Net.Http.StringContent($chatId)), "chat_id")
        if ($Caption) { $form.Add((New-Object System.Net.Http.StringContent($Caption)), "caption") }
        $bytes = [System.IO.File]::ReadAllBytes($FilePath)
        $fc = New-Object System.Net.Http.ByteArrayContent(,$bytes)
        $fc.Headers.ContentType = [System.Net.Http.Headers.MediaTypeHeaderValue]::Parse("application/octet-stream")
        $leaf = [System.IO.Path]::GetFileName($FilePath)
        $form.Add($fc, "document", $leaf)
        $resp = $client.PostAsync($uri, $form).GetAwaiter().GetResult()
        $json = $resp.Content.ReadAsStringAsync().GetAwaiter().GetResult() | ConvertFrom-Json
        if (-not $json.ok) { throw "sendDocument failed: $($json.description)" }
        Write-Output "TG_DOC_OK msg_id=$($json.result.message_id) file=$leaf size=$($bytes.Length)"
    } else {
        $uri = "https://api.telegram.org/bot$token/sendMessage"
        $body = @{ chat_id = $chatId; text = $Message; disable_web_page_preview = $true } | ConvertTo-Json -Depth 3
        $sc = New-Object System.Net.Http.StringContent($body, [System.Text.Encoding]::UTF8, "application/json")
        $resp = $client.PostAsync($uri, $sc).GetAwaiter().GetResult()
        $json = $resp.Content.ReadAsStringAsync().GetAwaiter().GetResult() | ConvertFrom-Json
        if (-not $json.ok) { throw "sendMessage failed: $($json.description)" }
        Write-Output "TG_MSG_OK msg_id=$($json.result.message_id)"
    }
} finally {
    $client.Dispose()
    if ($bstr -ne [IntPtr]::Zero) { [System.Runtime.InteropServices.Marshal]::ZeroFreeBSTR($bstr) }
}
