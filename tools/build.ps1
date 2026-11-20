# Build + unit tests through the warm Gradle daemon (~1-3 min).
# Usage (bash tool, ALWAYS with timeout 1500000):  powershell -File tools\build.ps1 [-Lint]
# Gradle runs in a detached cmd (ShellExecute, no inherited handles) writing to build\last-build.log,
# so the long-lived daemon can never hold the caller's output pipe open.
param([switch] $Lint)
$tc = "C:\Users\MHC\android-toolchain"
$root = Split-Path $PSScriptRoot -Parent
Set-Location $root
$tasks = "assembleDebug testDebugUnitTest"
if ($Lint) { $tasks += " lintDebug" }
New-Item -ItemType Directory -Force build | Out-Null
$log = Join-Path $root "build\last-build.log"
$bat = Join-Path $root "build\run-gradle.cmd"; Set-Content $bat "@echo off`r`nset JAVA_HOME=$tc\jdk17`r`nset ANDROID_HOME=$tc\sdk`r`ncd /d $root`r`ncall $root\gradlew.bat $tasks --console=plain > `"$log`" 2>&1`r`n" -Encoding ascii
$p = Start-Process -FilePath "cmd.exe" -ArgumentList "/c", "`"$bat`"" -WindowStyle Hidden -PassThru
$p.WaitForExit()
$lines = Get-Content $log
for ($i = 0; $i -lt $lines.Count; $i++) {
  $l = $lines[$i]
  if ($l -match '^e: ') { ($l -replace 'file:///C:/Users/MHC/Desktop/ronansat-mobile/', '') + ' ' + $(if ($i + 1 -lt $lines.Count -and $lines[$i+1] -notmatch '^(e|w): ') { $lines[$i+1].Trim() }) }
  elseif ($l -match 'error:|AAPT|FAILED|tests completed|BUILD |> .*Exception|Lint found') { $l }
}
$xml = Get-ChildItem app\build\test-results\testDebugUnitTest -Filter *.xml -ErrorAction SilentlyContinue
if ($xml) {
  $t = 0; $f = 0
  foreach ($x in $xml) { $s = ([xml](Get-Content $x.FullName)).testsuite; $t += [int]$s.tests; $f += [int]$s.failures + [int]$s.errors }
  "UNIT TESTS (latest results on disk): $t run, $f failed"
}
$ok = ($lines -match 'BUILD SUCCESSFUL').Count -gt 0
"RESULT: $(if ($ok) { 'BUILD SUCCESSFUL' } else { 'BUILD FAILED' }) (full log: build\last-build.log)"
if ($ok) { exit 0 } else { exit 1 }



