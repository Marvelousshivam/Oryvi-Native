# Tries the finished, signed beta on a connected phone, the way a new person would meet it.
# It installs release\Oryvi-*.apk, works through the main screens, then taps around at random.
# It never touches the laptop's screen or the separate test copy of Oryvi, and never unlocks the phone for you.
# Results go to .sync\beta-test.txt

param([string]$Adb, [int]$Taps = 60, [switch]$Yes)
$root = Split-Path $PSScriptRoot -Parent
$app = 'space.oryvi.app'
$out = Join-Path $root '.sync'; $shots = Join-Path $out 'beta-test'
New-Item -ItemType Directory -Force $shots | Out-Null
$report = Join-Path $out 'beta-test.txt'
Get-ChildItem $shots -File -ErrorAction SilentlyContinue | Remove-Item -Force -ErrorAction SilentlyContinue   # only this run's notes
[Console]::OutputEncoding = [Text.Encoding]::UTF8
$script:failed = 0; $script:skipped = 0

function Note($text) { $line = '{0:HH:mm:ss}  {1}' -f (Get-Date), $text; Write-Host $line; Add-Content $report $line -Encoding UTF8 }
function Pass($text) { Note "PASS        $text" }
function Skip($text) { $script:skipped++; Note "NOT TESTED  $text" }
function Fail($text) { $script:failed++; Note "FAIL        $text"; if ($script:last) { $script:last | Set-Content (Join-Path $shots "fail-$($script:failed).xml") -Encoding UTF8 } }
function Check($ok, $text) { if ($ok) { Pass $text } else { Fail $text } }
function Give-Up($text) { Write-Host "`n$text" -ForegroundColor Yellow; Add-Content $report "STOPPED     $text" -Encoding UTF8; exit 1 }
function Phone { & $Adb -s $script:phone shell @args 2>&1 | ForEach-Object { "$_" } }

# ---- What's on the screen, read as text. Pictures are blocked in the beta on purpose.
function Screen {
    foreach ($try in 1..4) {
        Phone uiautomator dump /sdcard/oryvi-ui.xml | Out-Null
        $text = (& $Adb -s $script:phone exec-out cat /sdcard/oryvi-ui.xml 2>$null) -join "`n"
        try { $x = [xml]$text } catch { $x = $null }
        if ($x -and $x.hierarchy) { $script:last = $text; return $x }
        Start-Sleep 1
    }
    $script:last = $null
}
function Label($n) { (@($n) + @($n.SelectNodes('.//node')) | ForEach-Object { $_.GetAttribute('text'); $_.GetAttribute('content-desc') } | Where-Object { $_ }) -join ' ' }
function Box-Of($n) { if ($n.GetAttribute('bounds') -match '\[(-?\d+),(-?\d+)\]\[(-?\d+),(-?\d+)\]') { [int[]]($Matches[1..4]) } }
function Find($pattern, $x = (Screen)) {
    if (-not $x) { return }
    $x.SelectNodes('//node') | Where-Object { $_.GetAttribute('text') -cmatch $pattern -or $_.GetAttribute('content-desc') -cmatch $pattern } | Select-Object -First 1
}
function Wait-For($pattern, $seconds = 12) {
    $end = (Get-Date).AddSeconds($seconds)
    do { $n = Find $pattern; if ($n) { return $n }; Start-Sleep -Milliseconds 400 } while ((Get-Date) -lt $end)
}
function Touch($n) { $b = Box-Of $n; Phone input tap ([int](($b[0] + $b[2]) / 2)) ([int](($b[1] + $b[3]) / 2)) | Out-Null; Start-Sleep -Milliseconds 700 }
function Tap($pattern, $seconds = 10) { $n = Wait-For $pattern $seconds; if ($n) { Touch $n; $true } else { $false } }
# Scrolls down until the text is clear of the floating buttons at the bottom.
function Scroll-To($pattern) {
    foreach ($i in 1..16) {
        $n = Find $pattern
        if ($n) { $b = Box-Of $n; if (($b[1] + $b[3]) / 2 -lt $script:high * .8) { return $n } }
        Phone input swipe ([int]($script:wide / 2)) ([int]($script:high * .72)) ([int]($script:wide / 2)) ([int]($script:high * .42)) 350 | Out-Null
        Start-Sleep -Milliseconds 600
    }
}
# Opens Oryvi and makes sure it's what the phone is showing. A touch, or a slow phone, can leave something else in front.
function Open-App {
    foreach ($try in 1..3) {
        $said = Phone am start -W -n "$app/.MainActivity"; Start-Sleep 2
        $x = Screen
        if ($x -and $x.SelectNodes("//node[@package='$app']").Count) { return }
        Note "note        Oryvi was not on the screen after opening it, attempt $try ($(($said | Select-Object -Last 3) -join '; '))"
    }
}
function Reopen { Phone am force-stop $app | Out-Null; Start-Sleep 1; Open-App }
function Crashes { @(& $Adb -s $script:phone logcat -b events -d -v time -t $script:since 'am_crash:I' 'am_anr:I' '*:S' 2>$null | Where-Object { $_ -match ([regex]::Escape($app) + '[,\s\]]') }) }

"Oryvi beta on a phone, $(Get-Date -Format 'yyyy-MM-dd HH:mm')" | Set-Content $report -Encoding UTF8

# ---- The phone
if (-not $Adb) {
    $sdk = "$env:LOCALAPPDATA\Android\Sdk"
    $line = Get-Content (Join-Path $root 'local.properties') -ErrorAction SilentlyContinue | Where-Object { $_ -like 'sdk.dir=*' } | Select-Object -First 1
    if ($line) { $sdk = $line.Substring(8).Replace('\:', ':').Replace('\\', '\') }
    $Adb = Join-Path $sdk 'platform-tools\adb.exe'
}
$apk = Get-ChildItem (Join-Path $root 'release') -Filter 'Oryvi-*.apk' -ErrorAction SilentlyContinue | Sort-Object LastWriteTime | Select-Object -Last 1
if (-not $apk) { Give-Up 'There is no beta in the release folder yet. Double-click "Make Beta" in the tools folder first.' }
$told = $false
foreach ($i in 1..60) {
    $script:phone = & $Adb devices 2>$null | Where-Object { $_ -match "\tdevice\s*$" } | ForEach-Object { ($_ -split "\t")[0] } | Select-Object -First 1
    if ($script:phone) { break }
    if (-not $told) { Write-Host 'Waiting for the phone. Turn on Wireless debugging, or plug in a USB cable.' -ForegroundColor Yellow; $told = $true }
    Start-Sleep 5
}
if (-not $script:phone) { Give-Up 'No phone was found after 5 minutes.' }
Note "$(Phone getprop ro.product.model), Android $(Phone getprop ro.build.version.release), $($apk.Name)"

$installed = [bool]((Phone pm list packages $app) -match "^package:$([regex]::Escape($app))\s*$")
if ($installed -and -not $Yes) {
    Write-Host "`nThe beta is already on this phone. This test ERASES everything logged in it." -ForegroundColor Yellow
    Write-Host 'The test copy you have been using until now is separate and is not touched.'
    if ("$(Read-Host 'Type yes to go on, or press Enter to stop')".Trim() -notmatch '^(y|yes)$') { Give-Up 'Stopped. Nothing was changed.' }
}
$told = $false
foreach ($i in 1..60) {
    $locked = (Phone dumpsys window) -match 'mDreamingLockscreen=true|isKeyguardShowing=true|mKeyguardShowing=true'
    $awake = (Phone dumpsys power) -match 'mWakefulness=Awake'
    if ($awake -and -not $locked) { break }
    if (-not $told) { Write-Host 'Please unlock the phone and leave it on.' -ForegroundColor Yellow; $told = $true }
    Start-Sleep 5
}
if (-not $awake -or $locked) { Give-Up 'The phone stayed locked, so nothing was tested.' }
if ((Phone wm size | Select-Object -Last 1) -match '(\d+)x(\d+)') { $script:wide = [int]$Matches[1]; $script:high = [int]$Matches[2] }
$today = [datetime]::ParseExact((Phone date +%Y-%m-%d | Select-Object -Last 1).Trim(), 'yyyy-MM-dd', $null)
$script:since = (Phone date +%m-%d_%H:%M:%S | Select-Object -Last 1).Trim().Replace('_', ' ') + '.000'
Write-Host "`nTesting. Please don't touch the phone for about 6 minutes. If it asks about installing an app, allow it.`n" -ForegroundColor Cyan

# ---- Install
$r = & $Adb -s $script:phone install -r $apk.FullName 2>&1 | ForEach-Object { "$_" }
if (-not ($r -match 'Success')) { Fail 'Installs'; Give-Up "The phone refused it: $($r | Select-Object -Last 1)" }
Pass 'Installs'
Phone pm clear $app | Out-Null
$asks = Phone dumpsys package $app
Check (-not ($asks -match 'android\.permission\.(INTERNET|ACCESS_NETWORK_STATE)')) 'Has no internet permission'

# ---- A new person
Open-App
if (-not (Wait-For '^Get started$' 20)) { Fail 'Opens at the welcome screen'; Note "Crashes: $((Crashes) -join ' | ')"; Give-Up 'The beta did not open properly, so the rest was not tried.' }
Pass 'Opens at the welcome screen'
[void](Tap '^Get started$')
foreach ($i in 1..12) {
    $x = Screen
    $n = Find '^Open Oryvi$' $x; if ($n) { Touch $n; break }
    $n = Find '^Skip$' $x; if (-not $n) { $n = Find '^Next$' $x }; if ($n) { Touch $n }
}
Check (Wait-For '^Log a day$') 'Setup works from start to finish, skipping every question'
Reopen
Check (Wait-For '^Log a day$') 'Remembers that setup is done after a full close'

# ---- Restore a backup
$file = Join-Path $root 'research\real\Oryvi test backup.oryvi'; $secret = Join-Path $root 'research\real\test backup passphrase.txt'
$restored = $false; $day = $null
if (-not ((Test-Path $file) -and (Test-Path $secret))) { Skip 'Restoring a backup (no test backup on this laptop)' }
else {
    & $Adb -s $script:phone push $file /sdcard/Download/oryvi-beta-test.oryvi 2>&1 | Out-Null
    Phone content call --method scan_volume --uri content://media --arg external_primary | Out-Null
    [void](Tap '^Settings$')
    # Settings is a pond with a pad for each topic, so the button is one page deeper.
    $n = Scroll-To '^Privacy and backup$'; if ($n) { Touch $n }
    $n = Scroll-To '^Restore a backup$'
    if (-not $n) { Fail 'The restore button is in Settings' }
    else {
        Touch $n
        $pick = Wait-For '^oryvi-beta-test' 8
        if (-not $pick) {   # The file list opened somewhere else, so go to Downloads.
            if (Tap '^(Show roots|Open navigation drawer|Navigate up)$' 3) { if (Tap '^Downloads?$' 5) { $pick = Wait-For '^oryvi-beta-test' 6 } }
        }
        if (-not $pick) { Skip 'Restoring a backup (the test could not find its way in the file list, so please try it by hand)'; foreach ($i in 1..4) { if (Find '^Restore a backup$') { break }; Phone input keyevent 4 | Out-Null; Start-Sleep 1 } }
        else {
            Touch $pick
            $words = (Get-Content $secret -Raw).Trim()
            [void](Wait-For '^Open your backup$')
            $x = Screen; $field = if ($x) { $x.SelectSingleNode("//node[@class='android.widget.EditText']") }
            if ($field) { Touch $field }
            Phone input text ("$words wrong".Replace(' ', '%s')) | Out-Null
            [void](Tap '^Restore$'); Start-Sleep 8
            Check (Find '^Open your backup$') 'Refuses a wrong passphrase'
            foreach ($i in 1..6) { Phone input keyevent 67 | Out-Null }
            [void](Tap '^Restore$')
            Start-Sleep 3
            [void](Tap '^Today$')
            $day = '^Day {0}\b' -f (($today - [datetime]'2026-12-05').Days + 1)
            $restored = [bool](Wait-For $day 20)
            Check $restored "Restores a backup, and shows $($day.Trim('^').Replace('\b', ''))"
        }
    }
    Phone rm /sdcard/Download/oryvi-beta-test.oryvi | Out-Null
}
if (-not $day) { $day = '^Log a day$' }

# ---- Logging, closing, updating
if (-not (Find '^Log a day$')) { Reopen }
# The sheet has to open first. If it doesn't, say so and try again, so a missed tap and a broken button don't look the same.
$opened = $false
foreach ($try in 1..3) {
    [void](Tap '^Log a day$')
    if (Wait-For '^Flow$' 8) { $opened = $true; break }
    if ($script:last) { $script:last | Set-Content (Join-Path $shots "sheet-$try.xml") -Encoding UTF8 }
    Note "note        The log sheet did not open, attempt $try"
}
Check $opened 'The + button opens the log'
$n = Scroll-To '^Cramps$'; if ($n) { Touch $n } else { Note 'note        Cramps was not found in the log sheet' }
if (-not (Tap '^Save$')) { Note 'note        Save was not found' }
[void](Tap '^Today$' 3)
Check ((Wait-For '^Log a day$') -and (Scroll-To '^Cramps')) 'Logs cramps for today'
Reopen
Check ((Wait-For $day) -and (Scroll-To '^Cramps')) 'Still has the record after a full close'
$r = & $Adb -s $script:phone install -r $apk.FullName 2>&1 | ForEach-Object { "$_" }
Open-App
Check (($r -match 'Success') -and (Wait-For $day) -and (Scroll-To '^Cramps')) 'Keeps the record when installed again over itself'

# ---- Every tab, a health page, and a language that has never been on a phone
[void](Tap '^Calendar$'); Check (Wait-For '^Mark period days$') 'Calendar opens'
[void](Tap '^Patterns$'); Check (Wait-For '^Patterns$') 'Patterns opens'
[void](Tap '^Settings$'); Check (Wait-For '^Your cycle$') 'Settings opens'
$n = Scroll-To '^Health pages$'; if ($n) { Touch $n }
$n = Scroll-To '^PMOS, also called PCOS$'; if ($n) { Touch $n }
$x = Screen
Check ($n -and $x -and -not (Find '^Period pain and endometriosis$' $x) -and @($x.SelectNodes('//node') | Where-Object { $_.GetAttribute('text').Length -gt 80 }).Count -gt 0) 'A health page opens'
Reopen
[void](Tap '^Settings$'); $n = Scroll-To '^Look and language$'; if ($n) { Touch $n }; [void](Tap '^Language / '); [void](Tap '^Portugu'); [void](Tap '^(Pronto|Done)$')
Check ((Wait-For '^Ajustes$') -and (Wait-For '^Hoje$')) 'Switches to Portuguese'
[void](Tap '^Idioma / '); [void](Tap '^English$'); [void](Tap '^(Pronto|Done)$')
Check (Wait-For '^Settings$') 'Switches back to English'

# ---- Random taps, only on buttons that stay inside Oryvi
$avoid = 'backup|Backup|Lock Oryvi|Remind me|check-in|written it down|Restore|spreadsheet|summary|Share|leaflet|Health Connect|[Aa]llow|Choose a file|medicine|reminders|Say what|restock|Delete everything|Language|[Ff]eedback|Check for updates|widget|Bring your history|Lotus|Ring of days|Days ahead|https?:|NHS|WHO|ACOG|CDC|Lancet|npj|Health Study|Source|Tell someone'
$tapped = 0; $left = 0
Reopen
foreach ($i in 1..$Taps) {
    $x = Screen
    if (-not $x) { continue }
    $here = $x.SelectNodes('//node') | Select-Object -First 1
    if ($here.GetAttribute('package') -ne $app) { $left++; if ($before) { $avoid += '|' + [regex]::Escape($before); $before = $null }; Phone input keyevent 4 | Out-Null; Start-Sleep 1; if (-not $x.SelectNodes("//node[@package='$app']").Count) { Open-App }; continue }
    $all = @($x.SelectNodes("//node[@clickable='true' and @enabled='true' and @package='$app']") | Where-Object { $l = Label $_; $l -and $l -notmatch $avoid })
    if ($all.Count -eq 0) { Phone input keyevent 4 | Out-Null; Start-Sleep 1; continue }
    $n = Get-Random -InputObject $all
    $before = Label $n
    Add-Content (Join-Path $shots 'taps.txt') ('{0,3}  {1}' -f $i, $before) -Encoding UTF8
    Touch $n; $tapped++
    if ((Get-Random -Maximum 5) -eq 0) { Phone input swipe ([int]($script:wide / 2)) ([int]($script:high * .7)) ([int]($script:wide / 2)) ([int]($script:high * .4)) 300 | Out-Null }
}
Reopen
Check ([bool](Wait-For '^Log a day$' 20)) "Still opens after $tapped random taps (left the app $left times)"

$c = Crashes
Check ($c.Count -eq 0) "No crash or freeze during the whole test$(if ($c.Count) { ': ' + ($c -join ' | ') })"
if ($c.Count) { & $Adb -s $script:phone logcat -b crash -d -v time -t $script:since 2>$null | Set-Content (Join-Path $shots 'crash.txt') -Encoding UTF8 }

# ---- Leave it clean, ready for its owner
Phone am force-stop $app | Out-Null
Phone pm clear $app | Out-Null
Phone rm /sdcard/oryvi-ui.xml | Out-Null
Note "Finished. $($script:failed) failed, $($script:skipped) not tested. The beta is still installed, and empty."
