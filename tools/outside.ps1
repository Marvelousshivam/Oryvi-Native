# Runs the planned mcPHASES test on this laptop. See research\plan-mcphases.md. Only totals are written, to research\mcphases-result.md
$root = Split-Path $PSScriptRoot -Parent
Set-Location $root
function Stop-With($text) { Write-Host "`n$text" -ForegroundColor Red; exit 1 }
Write-Host 'Type or paste the folder that holds hormones_and_selfreport.csv'
$data = "$(Read-Host 'Folder')".Trim().Trim('"')
if (-not $data -or -not (Test-Path (Join-Path $data 'hormones_and_selfreport.csv'))) { Stop-With 'hormones_and_selfreport.csv is not in that folder.' }
$data = (Resolve-Path $data).Path
$home1 = (Resolve-Path (Split-Path $root -Parent)).Path
if ($data.StartsWith($home1, [StringComparison]::OrdinalIgnoreCase)) { Stop-With "The data must not be inside $home1, because Claude can read that folder and the data agreement forbids sharing. Move it somewhere else first." }
if ($data -match 'OneDrive|Google Drive|Dropbox') { Stop-With 'That folder looks like it is copied to the cloud. Move the data to an ordinary folder first.' }

Write-Host "`nColumn names in the small tables, so that research\outside-columns.txt can be filled in. No values are shown." -ForegroundColor Cyan
Get-ChildItem $data -Filter *.csv | ForEach-Object { $h = Get-Content $_.FullName -TotalCount 1; if ($h -notmatch 'day_in_study') { Write-Host "  $($_.Name): $h" } }
$columns = Get-Content (Join-Path $root 'research\outside-columns.txt') | Where-Object { $_ -match '^\w+=.+' }
if ($columns) { Write-Host "`nIn use now:"; $columns | ForEach-Object { Write-Host "  $_" } } else { Write-Host "`noutside-columns.txt is still empty, so the age and irregular rows would be left out." -ForegroundColor Yellow }
if ("$(Read-Host "`nThe first complete run is the result. Type yes to run it now, or press Enter to stop")".Trim() -notmatch '^(y|yes)$') { Write-Host 'Stopped. Nothing was run.'; exit 0 }

$java = $null
$cfg = Join-Path $root '.gradle\config.properties'
if (Test-Path $cfg) { $l = Get-Content $cfg | Where-Object { $_ -like 'java.home=*' } | Select-Object -First 1; if ($l) { $java = $l.Substring(10).Replace('\:', ':').Replace('\\', '\') } }
if ($java) { $env:JAVA_HOME = $java }
$env:ORYVI_OUTSIDE = $data; $env:ORYVI_OUTSIDE_OUT = Join-Path $root 'research\mcphases-result.md'
& "$root\gradlew.bat" ':core:test' '--rerun' '--tests' '*OutsideTest*' '--console=plain'
$code = $LASTEXITCODE; $env:ORYVI_OUTSIDE = $null; $env:ORYVI_OUTSIDE_OUT = $null
if ($code -ne 0) { Stop-With 'The test did not finish. If it says the frozen code has changed, tell Claude. Do not paste any data.' }
Write-Host "`nDone. The totals are in research\mcphases-result.md" -ForegroundColor Green
