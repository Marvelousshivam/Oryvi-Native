# Builds Oryvi whenever its code changes, and writes the results to the .sync folder.
#
#   By day:           tests the maths, builds the app. Never touches the phone or the screen.
#   Midnight to 7 am: also tests the app on the phone, installs it, then keeps running new
#                     simulations and new random-tap tests until morning.
#
# It only ever runs the fixed commands below. Close the window to stop it.
#   -Phone   use the phone now, whatever the time

param([switch]$Phone, [switch]$Once)
$root = Split-Path $PSScriptRoot -Parent
$out = Join-Path $root '.sync'
New-Item -ItemType Directory -Force $out | Out-Null
Set-Location $root
$host.UI.RawUI.WindowTitle = 'Oryvi builder - close this window to stop'
(Get-Process -Id $PID).PriorityClass = 'BelowNormal'

# Keep the laptop awake while this window is open. The screen can still turn off.
Add-Type -Namespace Oryvi -Name Power -MemberDefinition '[DllImport("kernel32.dll")] public static extern uint SetThreadExecutionState(uint f);'
[void][Oryvi.Power]::SetThreadExecutionState([uint32]"0x80000001")

function Find-Java {
    $c = @()
    $cfg = Join-Path $root '.gradle\config.properties'
    if (Test-Path $cfg) {
        $line = Get-Content $cfg | Where-Object { $_ -like 'java.home=*' } | Select-Object -First 1
        if ($line) { $c += $line.Substring(10).Replace('\:', ':').Replace('\\', '\') }
    }
    $c += Get-ChildItem "$HOME\.jdks", "$HOME\.gradle\jdks", 'C:\Program Files\Java', 'C:\Program Files\Eclipse Adoptium' -Directory -ErrorAction SilentlyContinue | ForEach-Object FullName
    if ($env:JAVA_HOME) { $c += $env:JAVA_HOME }
    foreach ($j in $c) {
        $r = Join-Path $j 'release'
        if ((Test-Path $r) -and ((Get-Content $r -Raw) -match 'JAVA_VERSION="(17|21)\.')) { return $j }
    }
}
function Say($text) { Write-Host ("{0:HH:mm}  {1}" -f (Get-Date), $text) }
function Status($state, $extra = @{}) {
    $s = @{ state = $state; at = (Get-Date -Format s); stamp = $script:stamp } + $extra
    $s | ConvertTo-Json | Set-Content (Join-Path $out 'status.json') -Encoding UTF8
}
function Stamp {
    $files = Get-ChildItem "$root\app\src", "$root\core\src" -Recurse -File -ErrorAction SilentlyContinue
    $files += Get-ChildItem $root -File | Where-Object { $_.Name -match '\.(kts|properties)$' -and $_.Name -ne 'local.properties' }
    $files += Get-ChildItem "$root\app", "$root\core" -File
    ($files | Sort-Object FullName | ForEach-Object { "$($_.FullName)|$($_.Length)|$($_.LastWriteTimeUtc.Ticks)" }) -join "`n" |
        ForEach-Object { [BitConverter]::ToString([Security.Cryptography.SHA256]::Create().ComputeHash([Text.Encoding]::UTF8.GetBytes($_))).Replace('-', '').Substring(0, 16) }
}
# Gradle and adb leave helpers running in the background. Waiting on their output would wait for the
# helpers too, for hours, so this waits only for the command itself.
# With a limit in minutes, a command that hangs is ended together with everything it started.
function Run-Quietly($command, $log, $minutes = 0) {
    $p = Start-Process cmd.exe -ArgumentList "/c $command > `"$out\$log`" 2>&1" -WorkingDirectory $root -NoNewWindow -PassThru
    $null = $p.Handle
    if ($minutes -gt 0) {
        if (-not $p.WaitForExit($minutes * 60000)) {
            Say "Stopped after $minutes minutes without finishing."
            & taskkill.exe /T /F /PID $p.Id 2>&1 | Out-Null
            return 124
        }
    }
    $p.WaitForExit()
    return $p.ExitCode
}
function Devices {
    [void](Run-Quietly "call `"$adb`" devices" 'devices.txt')
    @(Get-Content (Join-Path $out 'devices.txt') -ErrorAction SilentlyContinue | Select-String '\tdevice\s*$' | ForEach-Object { ($_ -split '\t')[0] })
}
function Gradle($log, [string[]]$tasks, $minutes = 0) {
    $all = ($tasks + @('--console=plain', '--priority', 'low', '--continue')) -join ' '
    return (Run-Quietly "gradlew.bat $all" $log $minutes)
}

function Keep-Phone-Results($name) {
    # Gradle clears its output folder on each run, so copy pictures and logs somewhere that lasts.
    $from = Join-Path $root 'app\build\outputs\connected_android_test_additional_output'
    if (Test-Path $from) {
        $to = Join-Path $out "phone\$name"; New-Item -ItemType Directory -Force $to | Out-Null
        Get-ChildItem $from -Recurse -File | Copy-Item -Destination $to -Force
    }
}

$java = Find-Java
if (-not $java) { Say 'Java 17 or 21 was not found. Open the project in Android Studio once, then try again.'; Status 'no-java'; exit 1 }
$env:JAVA_HOME = $java
$sdk = "$env:LOCALAPPDATA\Android\Sdk"
$line = Get-Content (Join-Path $root 'local.properties') -ErrorAction SilentlyContinue | Where-Object { $_ -like 'sdk.dir=*' }
if ($line) { $sdk = $line.Substring(8).Replace('\:', ':').Replace('\\', '\') }
$adb = Join-Path $sdk 'platform-tools\adb.exe'

$built = ''; $phoned = ''; $round = 0
Say "Ready. Using Java from $java"
while ($true) {
    $script:stamp = Stamp
    if ($stamp -ne $built) {
        Start-Sleep 6
        if ((Stamp) -ne $stamp) { continue }   # still being written
        Say 'Building...'; Status 'building'
        $code = Gradle 'build.log' @(':core:test', ':app:assembleDebug', ':app:assembleUitest', ':app:assembleUitestAndroidTest')
        $built = $stamp; $ok = $code -eq 0
        Status $(if ($ok) { 'built' } else { 'build-failed' }) @{ exit = $code; phones = @(Devices).Count }
        if ($ok) { Say "Built. No problems. Phones connected: $(@(Devices).Count)" } else { Say 'The build found problems. Details are in .sync\build.log' }
        # The version people download is made differently (smaller, optimised), so check that it builds too.
        if ($ok) {
            $r = Gradle 'release.log' @(':app:assembleRelease') 25
            "{0:s},{1},exit {2}" -f (Get-Date), $stamp, $r | Set-Content "$out\release.txt"
            if ($r -eq 0) { Say 'The release version builds too.' } else { Say 'The release version did not build. Details are in .sync\release.log' }
        }
        if ($Once) { break }
    }
    $hour = (Get-Date).Hour
    $late = $hour -lt 7
    $night = $Phone -or $late
    if ($ok -and $night -and $phoned -ne $stamp -and (Test-Path $adb)) {
        $devices = @(Devices)
        if ($devices.Count -eq 0) { Status 'waiting-for-phone' }
        else {
            $env:ANDROID_SERIAL = $devices[0]
            Say 'Testing on the phone...'; Status 'phone-testing'
            & $adb logcat -c
            $code = Gradle 'phone.log' @(':app:connectedUitestAndroidTest') 25   # A phone that drops off Wi-Fi mid-test never answers again.
            & $adb logcat -d -v time 'AndroidRuntime:E' 'System.err:W' '*:S' | Set-Content (Join-Path $out 'logcat.txt') -Encoding UTF8
            $install = Gradle 'install.log' @(':app:installDebug')
            Keep-Phone-Results 'tests'
            $phoned = $stamp
            Say "Phone tests finished (exit $code). App installed (exit $install)."
            Status 'phone-tested' @{ exit = $code; install = $install }
        }
    }
    # Nothing left to build: spend the night looking for rarer problems, with new seeds every round.
    if ($ok -and $late -and (Stamp) -eq $built) {
        $round++
        $seed = [int]((Get-Date).ToString('ddHHmm')) * 10
        Say "Night round ${round}: simulations from seed $seed"; Status 'night-simulating' @{ round = $round; seed = $seed }
        $env:ORYVI_LIVES = '1400'; $env:ORYVI_SEED = "$seed"; $env:ORYVI_LOG = (Join-Path $out 'lives.csv')
        $code = Gradle 'simulation.log' @(':core:test', '--rerun', '--tests', '*LifeSimulationTest*', '-i')
        $env:ORYVI_LIVES = $null; $env:ORYVI_SEED = $null; $env:ORYVI_LOG = $null
        if ($code -ne 0) { Copy-Item "$out\simulation.log" "$out\simulation-failed-$seed.log" }
        "{0:s},round {1},simulation,seed {2},exit {3}" -f (Get-Date), $round, $seed, $code | Add-Content "$out\night.log"

        if ((Stamp) -eq $built -and (Test-Path $adb)) {
            $devices = @(Devices)
            if ($devices.Count -gt 0) {
                $env:ANDROID_SERIAL = $devices[0]
                Say "Night round ${round}: tapping around the app"; Status 'night-exploring' @{ round = $round; seed = $seed }
                & $adb logcat -c
                $code = Gradle 'explore.log' @(':app:connectedUitestAndroidTest', '--rerun', '-Pandroid.testInstrumentationRunnerArguments.class=space.oryvi.app.ExploreTest', "-Pandroid.testInstrumentationRunnerArguments.seed=$seed") 15
                if ($code -ne 0) { & $adb logcat -d -v time 'AndroidRuntime:E' '*:S' | Set-Content "$out\explore-failed-$seed.txt" -Encoding UTF8; Copy-Item "$out\explore.log" "$out\explore-failed-$seed.log" }
                Keep-Phone-Results "explore-$seed"
                "{0:s},round {1},phone,seed {2},exit {3}" -f (Get-Date), $round, $seed, $code | Add-Content "$out\night.log"
            }
        }
    }
    Start-Sleep 20
}
