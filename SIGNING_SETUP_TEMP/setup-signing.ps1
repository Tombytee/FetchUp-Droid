$ErrorActionPreference = "Stop"

Write-Host "Searching for keytool (Java JDK)..." -ForegroundColor Cyan

function Find-Keytool {
    $cmd = Get-Command keytool -ErrorAction SilentlyContinue
    if ($cmd) { return $cmd.Source }

    $candidates = @(
        "$env:JAVA_HOME\bin\keytool.exe",
        "C:\Program Files\Android\Android Studio\jbr\bin\keytool.exe",
        "C:\Program Files\Android\Android Studio\jre\bin\keytool.exe"
    )
    foreach ($path in $candidates) {
        if ($path -and (Test-Path $path)) { return $path }
    }

    $searchRoots = @("C:\Program Files\Java", "C:\Program Files\Eclipse Adoptium", "C:\Program Files\Microsoft")
    foreach ($root in $searchRoots) {
        if (Test-Path $root) {
            $found = Get-ChildItem -Path $root -Recurse -Filter "keytool.exe" -ErrorAction SilentlyContinue | Select-Object -First 1
            if ($found) { return $found.FullName }
        }
    }
    return $null
}

$keytool = Find-Keytool
if (-not $keytool) {
    Write-Host ""
    Write-Host "ERROR: keytool (Java JDK) nahi mila!" -ForegroundColor Red
    Write-Host "Android Studio ya Temurin JDK 17 install karo, phir dubara double-click karo." -ForegroundColor Yellow
    Write-Host "Download JDK 17: https://adoptium.net/" -ForegroundColor Yellow
    exit 1
}

Write-Host "Found keytool: $keytool" -ForegroundColor Green

$desktop = [Environment]::GetFolderPath("Desktop")
$outDir = Join-Path $desktop "FetchUp-Signing-Keys"
New-Item -ItemType Directory -Force -Path $outDir | Out-Null

$keystorePath = Join-Path $outDir "fetchup-release.jks"
$alias = "fetchup"

if (Test-Path $keystorePath) {
    Write-Host ""
    Write-Host "WARNING: $keystorePath pehle se maujood hai!" -ForegroundColor Yellow
    $overwrite = Read-Host "Naya banana chahte ho? (y/N)"
    if ($overwrite -ne "y" -and $overwrite -ne "Y") {
        Write-Host "Existing keystore use karke base64 file skip kar raha hoon. Folder khol raha hoon..." -ForegroundColor Cyan
        Start-Process explorer.exe $outDir
        exit 0
    }
    Remove-Item $keystorePath -Force
}

# Generate a strong random password automatically (letters + numbers only for zero shell escaping issues)
$chars = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnpqrstuvwxyz23456789"
$rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
$bytes = New-Object byte[] 24
$rng.GetBytes($bytes)
$password = -join ($bytes | ForEach-Object { $chars[$_ % $chars.Length] })

Write-Host ""
Write-Host "Generating permanent FetchUp release keystore on your Desktop..." -ForegroundColor Cyan

& $keytool -genkeypair -v `
    -keystore $keystorePath `
    -alias $alias `
    -keyalg RSA `
    -keysize 2048 `
    -validity 10000 `
    -storepass $password `
    -keypass $password `
    -dname "CN=FetchUp, OU=Android, O=Tombytee, L=India, C=IN"

if ($LASTEXITCODE -ne 0) {
    Write-Host "ERROR: Keystore generation failed." -ForegroundColor Red
    exit 1
}

$base64 = [Convert]::ToBase64String([IO.File]::ReadAllBytes($keystorePath))

Set-Content -Path (Join-Path $outDir "KEY_ALIAS.txt") -Value $alias -NoNewline -Encoding ASCII
Set-Content -Path (Join-Path $outDir "KEY_PASSWORD.txt") -Value $password -NoNewline -Encoding ASCII
Set-Content -Path (Join-Path $outDir "KEYSTORE_PASSWORD.txt") -Value $password -NoNewline -Encoding ASCII
Set-Content -Path (Join-Path $outDir "KEYSTORE_BASE64.txt") -Value $base64 -NoNewline -Encoding ASCII

$instructions = @"
FetchUp GitHub Secrets Setup (Copy-Paste Only)
==============================================
1. Open: https://github.com/Tombytee/FetchUp-Droid/settings/secrets/actions
2. Click 'New repository secret' and add these 4 secrets:

   Name: KEY_ALIAS          -> paste contents of KEY_ALIAS.txt
   Name: KEY_PASSWORD       -> paste contents of KEY_PASSWORD.txt
   Name: KEYSTORE_PASSWORD  -> paste contents of KEYSTORE_PASSWORD.txt
   Name: KEYSTORE_BASE64    -> paste contents of KEYSTORE_BASE64.txt

3. KEEP fetchup-release.jks and this folder backed up privately (Google Drive / USB).
4. NEVER upload these files to a public GitHub repository.
"@
Set-Content -Path (Join-Path $outDir "COPY_PASTE_INSTRUCTIONS.txt") -Value $instructions -Encoding UTF8

Write-Host ""
Write-Host "SUCCESS! All 4 copy-paste files are ready on your Desktop:" -ForegroundColor Green
Write-Host "  $outDir" -ForegroundColor White
Write-Host ""
Write-Host "Now open: https://github.com/Tombytee/FetchUp-Droid/settings/secrets/actions" -ForegroundColor Cyan
Write-Host "And add KEY_ALIAS, KEY_PASSWORD, KEYSTORE_PASSWORD, KEYSTORE_BASE64." -ForegroundColor Cyan

Start-Process explorer.exe $outDir
