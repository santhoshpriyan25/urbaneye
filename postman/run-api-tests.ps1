# UrbanEye API smoke test (no Postman needed)
# Run from PowerShell:  cd E:\civicpulse\postman ; .\run-api-tests.ps1
# Backend must be running on http://localhost:8080

$base = "http://localhost:8080"
$script:pass = 0; $script:fail = 0

function Check($name, [scriptblock]$body, [int]$expect) {
  try {
    $r = & $body
    $code = 200
    if ($r -and $r.StatusCode) { $code = [int]$r.StatusCode }
  } catch {
    $code = 0
    if ($_.Exception.Response) { $code = [int]$_.Exception.Response.StatusCode }
  }
  if ($code -eq $expect) { Write-Host "PASS  $name (HTTP $code)" -ForegroundColor Green; $script:pass++ }
  else { Write-Host "FAIL  $name (expected $expect, got $code)" -ForegroundColor Red; $script:fail++ }
}

function Call($method, $path, $token, $body) {
  $h = @{}
  if ($token) { $h["Authorization"] = "Bearer $token" }
  $p = @{ Uri = "$base$path"; Method = $method; Headers = $h; UseBasicParsing = $true }
  if ($body) { $p["Body"] = ($body | ConvertTo-Json); $p["ContentType"] = "application/json" }
  Invoke-WebRequest @p
}
function Json($r) { $r.Content | ConvertFrom-Json }

$email = "tester$(Get-Random)@example.com"

Check "Health" { Call GET "/api/health" } 200
Check "Register with weak data -> 400" { Call POST "/api/auth/register" $null @{fullName="A";email="bad";password="x"} } 400
$reg = Call POST "/api/auth/register" $null @{fullName="Script Tester";email=$email;password="Zq8!plumbing77"}
Check "Register valid citizen" { $reg } 201
$ct = (Json $reg).token
Check "Duplicate email -> 409" { Call POST "/api/auth/register" $null @{fullName="Script Tester";email=$email;password="Zq8!plumbing77"} } 409
Check "Login wrong password -> 401" { Call POST "/api/auth/login" $null @{email="admin@civicpulse.local";password="wrong1234"} } 401
$adm = Call POST "/api/auth/login" $null @{email="admin@civicpulse.local";password="Admin@123"}
Check "Login admin" { $adm } 200
$at = (Json $adm).token

Check "Categories (public)" { Call GET "/api/categories" } 200
Check "No token -> 401" { Call GET "/api/complaints/mine" } 401
Check "Citizen blocked from admin API -> 403" { Call GET "/api/admin/dashboard" $ct } 403
Check "Admin dashboard" { Call GET "/api/admin/dashboard" $at } 200

$cat = (Json (Call GET "/api/categories")) | Select-Object -First 1
$depts = Json (Call GET "/api/departments")
$new = @{title="Script test pothole";description="Created by the API smoke test script";categoryId=$cat.id;impactLevel="STREET";latitude=9.9300;longitude=78.1200;address="Test road"}
Check "Create invalid complaint -> 400" { Call POST "/api/complaints" $ct @{title="x";description="y";latitude=200} } 400
$c = Call POST "/api/complaints" $ct $new
Check "Create complaint" { $c } 201
$cj = Json $c; $id = $cj.id
Write-Host "      created $($cj.complaintCode), priority $($cj.priority) ($($cj.priorityScore))"
Check "My complaints" { Call GET "/api/complaints/mine" $ct } 200
Check "Complaint detail" { Call GET "/api/complaints/$id" $ct } 200
Check "Citizen dashboard" { Call GET "/api/complaints/dashboard" $ct } 200
Check "Invalid jump SUBMITTED->IN_PROGRESS -> 400" { Call PATCH "/api/admin/complaints/$id/status" $at @{status="IN_PROGRESS"} } 400
Check "Assign department" { Call PATCH "/api/admin/complaints/$id/assign" $at @{departmentId=$depts[0].id} } 200
Check "Status -> IN_PROGRESS" { Call PATCH "/api/admin/complaints/$id/status" $at @{status="IN_PROGRESS"} } 200
Check "Duplicates endpoint" { Call GET "/api/admin/complaints/$id/duplicates" $at } 200
Check "Admin list with filters" { Call GET "/api/admin/complaints?status=IN_PROGRESS&sort=priority" $at } 200
Check "Citizen confirm before resolve -> 400" { Call POST "/api/complaints/$id/confirm" $ct @{rating=5} } 400

# resolve is multipart; curl.exe ships with Windows 10/11
$png = Join-Path $PSScriptRoot "fix.png"
$noPhoto = & curl.exe -s -o NUL -w "%{http_code}" -X POST -H "Authorization: Bearer $at" -F "remark=No proof" "$base/api/admin/complaints/$id/resolve"
Check "Resolve WITHOUT photo is rejected -> 400" { [pscustomobject]@{StatusCode=[int]$noPhoto} } 400
$res = & curl.exe -s -o NUL -w "%{http_code}" -X POST -H "Authorization: Bearer $at" -F "remark=Fixed by script" -F "images=@$png;type=image/png" "$base/api/admin/complaints/$id/resolve"
Check "Resolve (multipart)" { [pscustomobject]@{StatusCode=[int]$res} } 200
Check "Citizen reopens" { Call POST "/api/complaints/$id/reopen" $ct @{reason="Still broken (script)"} } 200
Check "Admin -> IN_PROGRESS again" { Call PATCH "/api/admin/complaints/$id/status" $at @{status="IN_PROGRESS"} } 200
$res2 = & curl.exe -s -o NUL -w "%{http_code}" -X POST -H "Authorization: Bearer $at" -F "remark=Fixed properly" -F "images=@$png;type=image/png" "$base/api/admin/complaints/$id/resolve"
Check "Resolve again" { [pscustomobject]@{StatusCode=[int]$res2} } 200
$conf = Call POST "/api/complaints/$id/confirm" $ct @{rating=5;comment="Great"}
Check "Citizen confirms" { $conf } 200
Write-Host "      citizenVerified = $((Json $conf).citizenVerified)"

# ---------------- add-on features ----------------
Write-Host ""
Write-Host "Add-on features" -ForegroundColor Cyan
Check "Public transparency page needs no login" { Call GET "/api/public/overview" } 200
$pub = Json (Call GET "/api/public/overview")
$pubText = $pub | ConvertTo-Json -Depth 6
Check "Public page hides emails" { if ($pubText -match "@example.com" -or $pubText -match "civicpulse.local") { throw "leak" } else { [pscustomobject]@{StatusCode=200} } } 200
Check "Department scorecard (admin)" { Call GET "/api/admin/departments/scorecard" $at } 200
Check "Scorecard blocked for citizen -> 403" { Call GET "/api/admin/departments/scorecard" $ct } 403
Check "Run accountability check" { Call POST "/api/admin/maintenance/run" $at } 200
Check "Overdue filter" { Call GET "/api/admin/complaints?overdue=true&sort=due" $at } 200
Check "Invalid SLA -> 400" { Call PATCH "/api/admin/categories/$($cat.id)/sla" $at @{slaHours=0} } 400

# second citizen supports ("me too") a fresh complaint by the first citizen
$c2 = Json (Call POST "/api/complaints" $ct $new)
$id2 = $c2.id
$before = $c2.priorityScore
$email2 = "tester$(Get-Random)@example.com"
$ct2 = (Json (Call POST "/api/auth/register" $null @{fullName="Second Tester";email=$email2;password="Zq8!plumbing77"})).token
$near = Json (Call GET "/api/complaints/nearby?lat=9.9300&lng=78.1200&categoryId=$($cat.id)" $ct2)
Check "Nearby suggestions found" { if (($near | Measure-Object).Count -gt 0) { [pscustomobject]@{StatusCode=200} } else { throw "none" } } 200
Check "Other citizen cannot view before supporting -> 403" { Call GET "/api/complaints/$id2" $ct2 } 403
$sup = Call POST "/api/complaints/$id2/support" $ct2
Check "Me too (support)" { $sup } 200
$supJ = Json $sup
Write-Host "      supporters = $($supJ.supportCount), priority score $before -> $($supJ.priorityScore), reporter shown as '$($supJ.reporterName)'"
Check "Support raised priority score" { if ($supJ.priorityScore -gt $before) { [pscustomobject]@{StatusCode=200} } else { throw "no change" } } 200
Check "Support twice -> 409" { Call POST "/api/complaints/$id2/support" $ct2 } 409
Check "Support own complaint -> 400" { Call POST "/api/complaints/$id2/support" $ct } 400
Check "Supporter can now view it" { Call GET "/api/complaints/$id2" $ct2 } 200
Check "Remove support" { Call DELETE "/api/complaints/$id2/support" $ct2 } 200

# SLA: shrink the target so the complaint becomes overdue, then restore it
$oldSla = $cat.slaHours
Check "Set SLA to 0.05 h" { Call PATCH "/api/admin/categories/$($cat.id)/sla" $at @{slaHours=0.05} } 200
Write-Host "      waiting 4 minutes for the deadline to pass..." -ForegroundColor DarkGray
Start-Sleep -Seconds 240
$m = Json (Call POST "/api/admin/maintenance/run" $at)
Write-Host "      accountability check: newlyOverdue=$($m.newlyOverdue) autoClosed=$($m.autoClosed)"
$d2 = Json (Call GET "/api/admin/complaints/$id2" $at)
Check "Complaint is now OVERDUE" { if ($d2.overdue) { [pscustomobject]@{StatusCode=200} } else { throw "not overdue" } } 200
Write-Host "      priority: $($d2.priority) ($($d2.priorityReason))"
Check "Restore SLA" { Call PATCH "/api/admin/categories/$($cat.id)/sla" $at @{slaHours=$oldSla} } 200

Write-Host ""
Write-Host "RESULT: $script:pass passed, $script:fail failed" -ForegroundColor Cyan
