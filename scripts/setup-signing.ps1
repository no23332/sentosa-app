# Creates the Sentosa app's signing key and gives it to GitHub, so every new version
# installs over the old one on your father's phone.
#
# Run it yourself, in PowerShell, from the project folder:
#     .\scripts\setup-signing.ps1
#
# - The key file is saved OUTSIDE the project (so it never ends up on GitHub).
# - You choose the password; it is typed here and goes only to keytool and to GitHub's
#   encrypted secrets. Nothing is written to disk except the key file itself.

$ErrorActionPreference = "Stop"

$keytool = "C:\Program Files\Android\Android Studio\jbr\bin\keytool.exe"
if (-not (Test-Path $keytool)) { throw "keytool not found at $keytool (is Android Studio installed there?)" }
if (-not (Get-Command gh -ErrorAction SilentlyContinue)) { throw "GitHub CLI (gh) is not installed." }

$folder = Join-Path $HOME "sentosa-signing"
$keyFile = Join-Path $folder "sentosa.jks"
$alias = "sentosa"

if (Test-Path $keyFile) {
    Write-Host "A key already exists at $keyFile - it will be reused (never replace it: old installs would stop updating)." -ForegroundColor Yellow
} else {
    New-Item -ItemType Directory -Force $folder | Out-Null
}

# --- password -------------------------------------------------------------------------
function Read-Plain([string]$prompt) {
    $secure = Read-Host $prompt -AsSecureString
    $ptr = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($secure)
    try { [Runtime.InteropServices.Marshal]::PtrToStringBSTR($ptr) }
    finally { [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($ptr) }
}
do {
    $pw = Read-Plain "Choose a password for the key (at least 6 characters)"
    $pw2 = Read-Plain "Type it again"
    if ($pw -ne $pw2) { Write-Host "The two passwords differ, try again." -ForegroundColor Red }
    elseif ($pw.Length -lt 6) { Write-Host "Too short, use at least 6 characters." -ForegroundColor Red }
} while ($pw -ne $pw2 -or $pw.Length -lt 6)

# --- 1. create the key (valid ~27 years) ------------------------------------------------
if (-not (Test-Path $keyFile)) {
    & $keytool -genkeypair -v -keystore $keyFile -storetype PKCS12 -keyalg RSA -keysize 2048 `
        -validity 10000 -alias $alias -dname "CN=Sentosa App, C=RO" `
        -storepass $pw -keypass $pw | Out-Null
    if ($LASTEXITCODE -ne 0) { throw "keytool failed." }
    Write-Host "Key created: $keyFile" -ForegroundColor Green
} else {
    & $keytool -list -keystore $keyFile -storepass $pw -alias $alias | Out-Null
    if ($LASTEXITCODE -ne 0) { throw "That password does not open the existing key." }
}

# --- 2. hand it to GitHub (encrypted secrets of this repository) ------------------------
$b64 = [Convert]::ToBase64String([IO.File]::ReadAllBytes($keyFile))
# (--body avoids the line break PowerShell adds when piping text to another program)
gh secret set SENTOSA_KEYSTORE_BASE64 --body $b64
gh secret set SENTOSA_KEYSTORE_PASSWORD --body $pw
gh secret set SENTOSA_KEY_PASSWORD --body $pw
gh secret set SENTOSA_KEY_ALIAS --body $alias
if ($LASTEXITCODE -ne 0) { throw "Setting the GitHub secrets failed (is 'gh auth status' logged in?)." }
$pw = $null; $pw2 = $null; $b64 = $null
Write-Host "GitHub secrets set: SENTOSA_KEYSTORE_BASE64, SENTOSA_KEYSTORE_PASSWORD, SENTOSA_KEY_PASSWORD, SENTOSA_KEY_ALIAS" -ForegroundColor Green

Write-Host ""
Write-Host "IMPORTANT - back up these two things somewhere safe (USB stick, password manager):" -ForegroundColor Yellow
Write-Host "  1. the file  $keyFile"
Write-Host "  2. the password you just chose"
Write-Host "If either is lost, future versions can't update the installed app."
