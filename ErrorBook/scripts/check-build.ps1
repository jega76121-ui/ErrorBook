# Exit code 0 = target\errorbook.jar is up to date, 10 = it must be (re)built.
$ErrorActionPreference = 'Stop'
Set-Location (Split-Path -Parent $PSScriptRoot)
if (-not (Test-Path 'target\errorbook.jar')) { exit 10 }
$jar = Get-Item 'target\errorbook.jar'
$newest = Get-ChildItem -Path 'src', 'pom.xml' -Recurse -File | Sort-Object LastWriteTime -Descending | Select-Object -First 1
if ($newest -and $newest.LastWriteTime -gt $jar.LastWriteTime) { exit 10 }
exit 0
