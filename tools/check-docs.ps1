# Verifies the documentation in docs/ against the real code.
# Usage: powershell -File tools\check-docs.ps1
# Checks:
#  1. Every `path:N` / `path:N-M` reference points to an existing file and a valid line range.
#  2. Every fenced code block whose first line is a source marker
#       // Source: app/src/.../File.kt:10-25      (Kotlin, C, Gradle)
#       <!-- Source: app/src/.../file.xml:3-20 --> (XML)
#       # Source: path:1-9                         (TOML, properties, shell)
#     matches those exact lines of the file (whitespace-trimmed, line by line).
#  3. Coverage: every source file under app/src is mentioned in docs/04-project-structure.md,
#     every test class in docs/16-testing.md, every fragment/activity in docs/18-screens.md.
#  4. Every document listed in docs/README.md exists and is non-trivial (>= 120 lines).
$root = Split-Path $PSScriptRoot -Parent
Set-Location $root
$errors = New-Object System.Collections.Generic.List[string]
$warnings = New-Object System.Collections.Generic.List[string]
$stats = @{ refs = 0; blocks = 0 }
$docs = Get-ChildItem docs -Recurse -Filter *.md
$cache = @{}
function Get-Lines($p) {
  if (-not $cache.ContainsKey($p)) { $cache[$p] = @(Get-Content $p -Encoding utf8) }
  return $cache[$p]
}
foreach ($d in $docs) {
  $name = $d.FullName.Substring($root.Length + 1)
  $text = Get-Content $d.FullName -Raw -Encoding utf8
  # 1. inline references
  foreach ($m in [regex]::Matches($text, '`((?:app|gradle|tools|design|prompts)/[A-Za-z0-9_./\-]+|[A-Za-z0-9_.\-]+\.(?:kts|md|toml|properties|pro))(?::(\d+)(?:-(\d+))?)?`')) {
    $p = $m.Groups[1].Value; $stats.refs++
    if (-not (Test-Path ($p -replace '/', '\'))) { $errors.Add("$name : missing file $p"); continue }
    if ($m.Groups[2].Success) {
      $n = (Get-Lines $p).Count; $a = [int]$m.Groups[2].Value; $b = if ($m.Groups[3].Success) { [int]$m.Groups[3].Value } else { $a }
      if ($a -lt 1 -or $b -gt $n -or $b -lt $a) { $errors.Add("$name : bad range $p`:$a-$b (file has $n lines)") }
    }
  }
  # 2. verbatim code excerpts
  foreach ($m in [regex]::Matches($text, '(?ms)^```[a-zA-Z]*\r?\n(.*?)^```')) {
    $body = $m.Groups[1].Value -split '\r?\n'
    $first = $body[0]
    $mk = [regex]::Match($first, '^\s*(?://|<!--|#)\s*Source:\s*([^\s:]+):(\d+)-(\d+)')
    if (-not $mk.Success) { continue }
    $stats.blocks++
    $p = $mk.Groups[1].Value; $a = [int]$mk.Groups[2].Value; $b = [int]$mk.Groups[3].Value
    if (-not (Test-Path ($p -replace '/', '\'))) { $errors.Add("$name : excerpt from missing file $p"); continue }
    $src = Get-Lines $p
    if ($b -gt $src.Count) { $errors.Add("$name : excerpt $p`:$a-$b beyond EOF ($($src.Count))"); continue }
    $want = @($src[($a - 1)..($b - 1)] | ForEach-Object { $_.Trim() } | Where-Object { $_ -ne '' })
    $got = @($body[1..($body.Count - 1)] | ForEach-Object { $_.Trim() } | Where-Object { $_ -ne '' -and $_ -notmatch '^(//|<!--|#)?\s*\.\.\.\s*(-->)?$' })
    if ($got.Count -eq 0) { $errors.Add("$name : empty excerpt $p`:$a-$b"); continue }
    $j = 0
    foreach ($g in $got) {
      while ($j -lt $want.Count -and $want[$j] -ne $g) { $j++ }
      if ($j -ge $want.Count) { $errors.Add("$name : excerpt $p`:$a-$b does not match source near: $($g.Substring(0, [Math]::Min(80, $g.Length)))"); break }
      $j++
    }
  }
}
# 1b. short references like `util/KotlinBasics.kt:35-37` or `TestTimer.kt:20`: resolve by path suffix,
#     validate the range, and check that identifiers named on the same doc line really sit in that range.
$allFiles = Get-ChildItem app, gradle, tools -Recurse -File -ErrorAction SilentlyContinue | Where-Object { $_.FullName -notmatch '\\build\\' } | ForEach-Object { $_.FullName.Substring($root.Length + 1) -replace '\\', '/' }
$allFiles += @('build.gradle.kts', 'settings.gradle.kts', 'gradle.properties')
foreach ($d in $docs) {
  $name = $d.FullName.Substring($root.Length + 1)
  $lines = @(Get-Content $d.FullName -Encoding utf8)
  $inCode = $false
  for ($ln = 0; $ln -lt $lines.Count; $ln++) {
    $line = $lines[$ln]
    if ($line -match '^\s*```') { $inCode = -not $inCode; continue }
    if ($inCode) { continue }
    foreach ($m in [regex]::Matches($line, '`([A-Za-z0-9_./\-]+\.(?:kt|xml|c|txt|json|kts|toml|ps1))(?::(\d+)(?:-(\d+))?)?(?:,\s*\d+(?:-\d+)?)*`')) {
      $p = $m.Groups[1].Value
      if ($p -match '^(app|gradle|tools)/' -and (Test-Path ($p -replace '/', '\'))) { $hits = @($p) }
      else { $hits = @($allFiles | Where-Object { $_ -eq $p -or $_.EndsWith('/' + $p) }) }
      if ($p -match '^[./]' -or $p -eq 'org.json') { continue }
      if ($hits.Count -eq 0) { $errors.Add("${name}:$($ln+1) : unknown file $p"); continue }
      if (-not $m.Groups[2].Success) { continue }
      if ($hits.Count -gt 1) { $errors.Add("${name}:$($ln+1) : ambiguous $p (use the full path)"); continue }
      $src = Get-Lines $hits[0]; $a = [int]$m.Groups[2].Value; $b = if ($m.Groups[3].Success) { [int]$m.Groups[3].Value } else { $a }
      if ($a -lt 1 -or $b -gt $src.Count -or $b -lt $a) { $errors.Add("${name}:$($ln+1) : bad range $p`:$a-$b (file has $($src.Count) lines)"); continue }
      $stats.refs++
      # identifiers mentioned on this doc line (backticked, not paths)
      $ids = [regex]::Matches($line, '`([^`]+)`') | ForEach-Object { $_.Groups[1].Value } | Where-Object { $_ -notmatch '\.(kt|xml|c|json|kts|toml|ps1|md)' } |
        ForEach-Object { [regex]::Matches($_, '[A-Za-z_][A-Za-z0-9_]{3,}') | ForEach-Object Value } | Sort-Object -Unique
      $whole = ($src -join "`n")
      $window = ($src[([Math]::Max(0, $a - 4))..([Math]::Min($src.Count - 1, $b + 2))] -join "`n")
      $present = @($ids | Where-Object { $whole -match "\b$([regex]::Escape($_))\b" })
      if ($present.Count -gt 0 -and -not ($present | Where-Object { $window -match "\b$([regex]::Escape($_))\b" })) {
        $warnings.Add("${name}:$($ln+1) : range $p`:$a-$b does not contain $($present -join ', ') (they are elsewhere in the file)")
      }
    }
    # links and backticked doc names must exist
    foreach ($m in [regex]::Matches($line, '\]\(([^)#\s]+\.md)\)|`(?:docs/)?((?:vi/)?\d\d-[a-z0-9\-]+\.md|vi/[A-Z\-]+\.md)`')) {
      $t = if ($m.Groups[1].Success) { $m.Groups[1].Value } else { $m.Groups[2].Value }
      $base = Split-Path $d.FullName -Parent
      $c1 = Join-Path $base ($t -replace '/', '\'); $c2 = Join-Path "$root\docs" ($t -replace '/', '\'); $c3 = Join-Path $root ($t -replace '/', '\')
      if (-not ((Test-Path $c1) -or (Test-Path $c2) -or (Test-Path $c3))) { $errors.Add("${name}:$($ln+1) : link to missing doc $t") }
    }
  }
}
# 2a. encoding
foreach ($d in $docs) { $raw = [IO.File]::ReadAllText($d.FullName, [Text.Encoding]::UTF8); $bad = ([regex]::Matches($raw, 'Ã.|Æ°|á»|â€|' + [char]0xFFFD)).Count; if ($bad) { $errors.Add("$($d.Name) : $bad mojibake sequences (file was re-encoded; restore UTF-8 text)") } }
# 2b. chapter docs structure
foreach ($d in Get-ChildItem docs -Filter *.md | Where-Object { $_.Name -match '^(0[5-9]|1[0-5])-' }) {
  $t = Get-Content $d.FullName -Raw -Encoding utf8
  foreach ($s in '## How to demo this', '## Questions the lecturer may ask', '## Key takeaways') { if ($t -notmatch ('(?m)^## (\d+\. )?' + [regex]::Escape($s.Substring(3)))) { $errors.Add("$($d.Name) : missing section '$s'") } }
  if ($t -match '(?s)\n## (?:\d+\. )?Questions the lecturer may ask[^\n]*(.*?)(\r?\n## |\z)') { $q = ([regex]::Matches($Matches[1], '(?m)^(\*\*|###|\d+\.\s|- \*\*)')).Count; if ($q -lt 8) { $errors.Add("$($d.Name) : only $q lecturer questions (need 8)") } }
}
if (Test-Path docs\22-qa-bank.md) { $q = ([regex]::Matches((Get-Content docs\22-qa-bank.md -Raw -Encoding utf8), '(?m)^\*\*Q\d+')).Count; if ($q -lt 80) { $errors.Add("22-qa-bank.md : $q questions (need 80)") } }
if (Test-Path docs\vi\HUONG-DAN-HOC.md) { $q = ([regex]::Matches((Get-Content docs\vi\HUONG-DAN-HOC.md -Raw -Encoding utf8), '(?m)^\*\*(Câu|C)\s?\d+')).Count; if ($q -lt 40) { $errors.Add("vi/HUONG-DAN-HOC.md : $q questions formatted as '**Câu N.' (need 40)") } }
# 3. coverage
function Need($doc, $items, $label) {
  if (-not (Test-Path $doc)) { $errors.Add("missing $doc"); return }
  $t = Get-Content $doc -Raw -Encoding utf8
  foreach ($i in $items) { if ($t -notmatch [regex]::Escape($i)) { $errors.Add("$doc does not cover $label $i") } }
}
$srcFiles = Get-ChildItem app\src\main -Recurse -File | Where-Object { $_.Extension -in '.kt', '.xml', '.c', '.txt', '.json' } | ForEach-Object { $_.Name } | Sort-Object -Unique
Need "docs\04-project-structure.md" $srcFiles "file"
$tests = Get-ChildItem app\src\test -Recurse -Filter *.kt | ForEach-Object { $_.BaseName }
Need "docs\16-testing.md" $tests "test"
$screens = Get-ChildItem app\src\main\java -Recurse -Filter *.kt | Where-Object { $_.BaseName -match '(Fragment|Activity)$' -and $_.BaseName -notmatch '^LifecycleLogging' } | ForEach-Object { $_.BaseName }
Need "docs\18-screens.md" $screens "screen"
# 4. index
if (Test-Path docs\README.md) {
  foreach ($m in [regex]::Matches((Get-Content docs\README.md -Raw), '\]\(([^)#]+\.md)\)')) {
    $p = Join-Path docs ($m.Groups[1].Value -replace '/', '\')
    if (-not (Test-Path $p)) { $errors.Add("docs/README.md links missing $($m.Groups[1].Value)") }
    elseif ((Get-Content $p).Count -lt 120 -and $p -notmatch 'README') { $errors.Add("$p is too short ($((Get-Content $p).Count) lines)") }
  }
} else { $errors.Add("missing docs/README.md") }
if ($warnings.Count) { "WARNINGS (review by hand, $($warnings.Count)):"; $warnings | ForEach-Object { " ~ $_" } }
"Docs: $($docs.Count)  references: $($stats.refs)  verified excerpts: $($stats.blocks)"
if ($errors.Count) { "PROBLEMS ($($errors.Count)):"; $errors | Sort-Object -Unique | ForEach-Object { " - $_" }; exit 1 } else { "DOCS CHECK PASSED"; exit 0 }




