# Makes the signed Oryvi beta that people can download, and puts it in the "release" folder.
#
# The first time, it also makes your signing key. Android only accepts an update signed with the same key,
# so if you lose the key or its password, nobody can update the app without losing their history.
# You type the password yourself. It is never saved or shown.

$root = Split-Path $PSScriptRoot -Parent
Set-Location $root
$keyFolder = Join-Path $HOME 'Oryvi signing key'
$key = Join-Path $keyFolder 'oryvi-release.jks'

function Stop-With($text) { Write-Host "`n$text" -ForegroundColor Red; $env:ORYVI_KEY_PASSWORD = $null; exit 1 }
function Read-Password($text) {
    $s = Read-Host $text -AsSecureString
    [Runtime.InteropServices.Marshal]::PtrToStringBSTR([Runtime.InteropServices.Marshal]::SecureStringToBSTR($s))
}
function Read-Setting($file, $name) {
    $path = Join-Path $root $file
    if (Test-Path $path) {
        $line = Get-Content $path | Where-Object { $_ -like "$name=*" } | Select-Object -First 1
        if ($line) { $line.Substring($name.Length + 1).Replace('\:', ':').Replace('\\', '\') }
    }
}

# Java 17 or 21, the same way the builder finds it
$java = @(Read-Setting '.gradle\config.properties' 'java.home')
$java += Get-ChildItem "$HOME\.jdks", "$HOME\.gradle\jdks", 'C:\Program Files\Java', 'C:\Program Files\Eclipse Adoptium' -Directory -ErrorAction SilentlyContinue | ForEach-Object FullName
$java += $env:JAVA_HOME
$java = $java | Where-Object { $_ -and (Test-Path (Join-Path $_ 'release')) -and ((Get-Content (Join-Path $_ 'release') -Raw) -match 'JAVA_VERSION="(17|21)\.') } | Select-Object -First 1
if (-not $java) { Stop-With 'Java 17 or 21 was not found. Open the project in Android Studio once, then try again.' }
$env:JAVA_HOME = $java

$sdk = Read-Setting 'local.properties' 'sdk.dir'
if (-not $sdk) { $sdk = "$env:LOCALAPPDATA\Android\Sdk" }
$tools = Get-ChildItem (Join-Path $sdk 'build-tools') -Directory -ErrorAction SilentlyContinue | Where-Object { $_.Name -match '^\d+\.\d+\.\d+$' } | Sort-Object { [version]$_.Name } | Select-Object -Last 1
if (-not $tools) { Stop-With 'The Android build tools were not found.' }

# The builder window works in the same folders, so wait until it's between jobs.
function Test-BuilderBusy {
    $open = Get-CimInstance Win32_Process -Filter "Name = 'powershell.exe' OR Name = 'pwsh.exe'" -ErrorAction SilentlyContinue | Where-Object { $_.CommandLine -like '*watch.ps1*' }
    if (-not $open) { return $false }
    try { $status = Get-Content '.sync\status.json' -Raw -ErrorAction Stop | ConvertFrom-Json } catch { return $true }   # being written right now
    if ($status.state -eq 'building') { return $true }
    # "built" is written before the release version is made. That one is done when release.txt has the same stamp.
    if ($status.state -eq 'built') { return "$(Get-Content '.sync\release.txt' -ErrorAction SilentlyContinue)" -notlike "*,$($status.stamp),*" }
    return $false
}
function Test-InUse($path) {
    if (-not (Test-Path $path)) { return $false }
    try { $f = [IO.File]::Open($path, 'Open', 'ReadWrite', 'None'); $f.Close(); return $false } catch { return $true }
}
if (Test-BuilderBusy) {
    Write-Host 'The builder window is still working. Waiting for it to finish, which can take a few minutes.' -ForegroundColor Yellow
    while (Test-BuilderBusy) { Start-Sleep 5 }
}
$shared = Join-Path $root 'app\build\intermediates\compile_and_runtime_not_namespaced_r_class_jar\release\processReleaseResources\R.jar'
if (Test-InUse $shared) {
    Write-Host 'A background helper from an earlier build is still holding a file. It has to stop first.' -ForegroundColor Yellow
    Read-Host 'Press Enter to stop it. If another Android project is building right now, let that finish first' | Out-Null
    & "$root\gradlew.bat" '--stop' | Out-Null
    Start-Sleep 5
    if (Test-InUse $shared) { Stop-With 'The file is still in use. Close Android Studio and the builder window, then run this again.' }
}

# The key
if (-not (Test-Path $key)) {
    Write-Host 'There is no signing key yet, so this will make one.' -ForegroundColor Yellow
    Write-Host 'Choose a password you have never used elsewhere, and save it in your password manager first.'
    $one = Read-Password 'New password (12 letters or more)'
    if ($one.Length -lt 12) { Stop-With 'That is shorter than 12 letters. Nothing was made. Run this again.' }
    if ($one -cne (Read-Password 'Type it again')) { Stop-With 'Those did not match. Nothing was made. Run this again.' }
    New-Item -ItemType Directory -Force $keyFolder | Out-Null
    $env:ORYVI_KEY_PASSWORD = $one
    & "$java\bin\keytool.exe" -genkeypair -keystore $key -storetype PKCS12 -alias oryvi -keyalg RSA -keysize 4096 -validity 10950 -dname 'CN=Oryvi' '-storepass:env' ORYVI_KEY_PASSWORD
    if ($LASTEXITCODE -ne 0) { Stop-With 'The key could not be made.' }
    Write-Host "Made: $key" -ForegroundColor Green
    Write-Host 'Copy that file to a USB stick or a private drive today. Never put it on GitHub.' -ForegroundColor Yellow
}
else {
    $env:ORYVI_KEY_PASSWORD = Read-Password 'Signing key password'
    & "$java\bin\keytool.exe" -list -keystore $key -alias oryvi '-storepass:env' ORYVI_KEY_PASSWORD | Out-Null
    if ($LASTEXITCODE -ne 0) { Stop-With 'That password does not open the key.' }
}
$env:ORYVI_KEY_FILE = $key

# Test, then build. No background helper, so the password is gone when this ends.
Write-Host "`nTesting and building. This takes a few minutes."
& "$root\gradlew.bat" ':core:test' ':app:assembleRelease' '--console=plain' '--no-daemon'
$code = $LASTEXITCODE
$env:ORYVI_KEY_PASSWORD = $null; $env:ORYVI_KEY_FILE = $null
if ($code -ne 0) { Stop-With 'The build found problems. Nothing was put in the release folder.' }

# Check the finished file, not just the build
$apk = Join-Path $root 'app\build\outputs\apk\release\app-release.apk'
if (-not (Test-Path $apk)) { Stop-With 'The signed app was not found.' }
& (Join-Path $tools.FullName 'apksigner.bat') verify $apk
if ($LASTEXITCODE -ne 0) { Stop-With 'The signature check failed.' }
$permissions = & (Join-Path $tools.FullName 'aapt2.exe') dump permissions $apk
if ($LASTEXITCODE -ne 0) { Stop-With 'The permissions could not be read.' }
if ($permissions -match 'INTERNET|ACCESS_NETWORK_STATE') { Stop-With 'This build can reach the internet. Do not share it.' }

$name = (Select-String -Path "$root\app\build.gradle.kts" -Pattern 'versionName = "([^"]+)"').Matches[0].Groups[1].Value
$release = Join-Path $root 'release'
New-Item -ItemType Directory -Force $release | Out-Null
$file = Join-Path $release "Oryvi-$name.apk"
Copy-Item $apk $file -Force
$hash = (Get-FileHash $file -Algorithm SHA256).Hash.ToLower()
"$hash  Oryvi-$name.apk" | Set-Content "$file.sha256" -Encoding ASCII
Write-Host "`nDone: $file" -ForegroundColor Green
Write-Host 'It is signed and has no internet permission. Try it on your own phone with docs\publishing.md before sharing it.'
