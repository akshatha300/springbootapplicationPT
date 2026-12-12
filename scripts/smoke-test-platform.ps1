param([string]$BaseUrl = 'http://127.0.0.1:8080')
$ErrorActionPreference = 'Stop'
$orgEmail = "gather-org-$([guid]::NewGuid().ToString('N'))@example.test"
$guestEmail = "gather-guest-$([guid]::NewGuid().ToString('N'))@example.test"
$adminEmail = "gather-admin-$([guid]::NewGuid().ToString('N'))@example.test"
$password = [guid]::NewGuid().ToString('N') + 'A1!'
$eventId = $null
$envFile = Join-Path (Split-Path $PSScriptRoot -Parent) '.env'
$repoRoot = Split-Path $PSScriptRoot -Parent
$mysql = 'C:\Program Files\MySQL\MySQL Server 26.10\bin\mysql.exe'

function Invoke-Api($Path,$Method='GET',$Token=$null,$Body=$null) {
    $params = @{ Uri = "$BaseUrl$Path"; Method = $Method; UseBasicParsing = $true; TimeoutSec = 15 }
    if ($Token) { $params.Headers = @{ Authorization = "Bearer $Token" } }
    if ($null -ne $Body) { $params.ContentType = 'application/json'; $params.Body = ($Body | ConvertTo-Json -Depth 8 -Compress) }
    try { Invoke-RestMethod @params }
    catch { $reader=$_.Exception.Response.GetResponseStream();$text=(New-Object IO.StreamReader($reader)).ReadToEnd();Write-Error "API failure: $Method $Path ($([int]$_.Exception.Response.StatusCode)): $text"; throw }
}
function Get-Status($Path,$Method,$Token,$Body=$null) {
    try {
        $params = @{ Uri = "$BaseUrl$Path"; Method = $Method; UseBasicParsing = $true; TimeoutSec = 15 }
        if ($Token) { $params.Headers = @{ Authorization = "Bearer $Token" } }
        if ($null -ne $Body) { $params.ContentType = 'application/json'; $params.Body = ($Body | ConvertTo-Json -Depth 8 -Compress) }
        $response = Invoke-WebRequest @params
        return [int]$response.StatusCode
    } catch {
        if ($_.Exception.Response) { return [int]$_.Exception.Response.StatusCode }
        throw
    }
}
function Assert-Equal($Actual,$Expected,$Name) {
    if ($Actual -ne $Expected) { throw "$Name failed: expected $Expected, got $Actual" }
    $script:checks.Add("PASS $Name")
}
function Invoke-Db($Sql) {
    $values = @{}
    Get-Content -LiteralPath $envFile | ForEach-Object { if ($_ -match '^([^=]+)=(.*)$') { $values[$matches[1]] = $matches[2] } }
    $env:MYSQL_PWD = $values['DB_PASSWORD']
    try { & $mysql --protocol=TCP --host=127.0.0.1 --port=3306 --user $values['DB_USERNAME'] --database=event_management --batch --skip-column-names --execute=$Sql; if ($LASTEXITCODE -ne 0) { throw 'MySQL smoke-test setup/cleanup failed' } }
    finally { Remove-Item Env:\MYSQL_PWD -ErrorAction SilentlyContinue }
}

$checks = [System.Collections.Generic.List[string]]::new()
try {
    $before = Invoke-Db "SELECT CONCAT((SELECT COUNT(*) FROM users), '|', (SELECT COUNT(*) FROM events));"
    $page = Invoke-Api '/api/events?size=2'
    Assert-Equal $page.totalItems 5 'existing events remain visible'
    Assert-Equal (Invoke-Api '/api/events/categories').Count 8 'event categories endpoint'
    Assert-Equal (Invoke-Api '/api/events/featured?size=2').items.Count 2 'featured events endpoint'
    Assert-Equal (Get-Status '/api/users/me' 'GET' $null) 401 'protected profile endpoint'

    $org = Invoke-Api '/api/auth/register' 'POST' $null @{ name='Smoke Organizer'; email=$orgEmail; password=$password }
    $guest = Invoke-Api '/api/auth/register' 'POST' $null @{ name='Smoke Guest'; email=$guestEmail; password=$password }
    $admin = Invoke-Api '/api/auth/register' 'POST' $null @{ name='Smoke Admin'; email=$adminEmail; password=$password }
    Assert-Equal $org.user.role 'USER' 'public signup receives USER role'
    $draft = @{ title='Smoke Test Gathering'; description='Temporary end-to-end check'; location='Gather test space'; startsAt=[DateTimeOffset]::UtcNow.AddDays(10).ToString('o'); endsAt=[DateTimeOffset]::UtcNow.AddDays(10).AddHours(2).ToString('o'); capacity=1; eventType='IN_PERSON'; status='PUBLISHED' }
    Assert-Equal (Get-Status '/api/events' 'POST' $org.token $draft) 403 'USER cannot create events'

    Invoke-Db "UPDATE users SET role='ORGANIZER' WHERE email='$orgEmail'; UPDATE users SET role='ADMIN' WHERE email='$adminEmail';"
    $org = Invoke-Api '/api/auth/login' 'POST' $null @{ email=$orgEmail; password=$password }
    $admin = Invoke-Api '/api/auth/login' 'POST' $null @{ email=$adminEmail; password=$password }
    $guestToken = $guest.token
    $categoryResponse = Invoke-RestMethod -Uri "$BaseUrl/api/events/categories" -Method Get -UseBasicParsing
    $category = [long]($categoryResponse[0].id)
    $draft.categoryId = $category
    $created = Invoke-Api '/api/events' 'POST' $org.token $draft
    $eventId = $created.id
    Assert-Equal $created.title 'Smoke Test Gathering' 'organizer create event'
    Assert-Equal (Get-Status "/api/events/$eventId" 'PUT' $guestToken $draft) 403 'non-owner cannot edit an event'
    Assert-Equal (Get-Status "/api/events/$eventId" 'DELETE' $guestToken) 403 'non-owner cannot delete an event'

    $registered = Invoke-Api "/api/events/$eventId/registrations" 'POST' $guestToken
    Assert-Equal $registered.availableSeats 0 'registration enforces capacity'
    Assert-Equal (Get-Status "/api/events/$eventId/registrations" 'POST' $guestToken) 409 'duplicate registration rejected'
    $bookmarkResult = Invoke-Api "/api/events/$eventId/bookmarks" 'POST' $guestToken
    $savedList = @(Invoke-Api '/api/events/mine/bookmarks' 'GET' $guestToken)
    Assert-Equal (@($savedList | Where-Object { $_.id -eq $eventId }).Count) 1 'bookmark persistence'
    $participants = Invoke-Api "/api/organizer/events/$eventId/registrations" 'GET' $org.token
    Assert-Equal $participants.Count 1 'organizer participant view'
    Invoke-Api "/api/organizer/events/$eventId/registrations/$($participants[0].id)" 'DELETE' $org.token | Out-Null
    $guestHistory = Invoke-Api '/api/events/mine/registrations' 'GET' $guestToken
    Assert-Equal $guestHistory[0].status 'CANCELLED' 'registration cancellation history'
    Invoke-Api "/api/events/$eventId/registrations" 'POST' $guestToken | Out-Null

    $draft.startsAt = [DateTimeOffset]::UtcNow.AddDays(-3).ToString('o')
    $draft.endsAt = [DateTimeOffset]::UtcNow.AddDays(-3).AddHours(2).ToString('o')
    Invoke-Api "/api/events/$eventId" 'PUT' $org.token $draft | Out-Null
    Invoke-Api "/api/events/$eventId/reviews" 'POST' $guestToken @{ rating=4; comment='Smoke test review' } | Out-Null
    $rating = Invoke-Api "/api/events/$eventId/rating"
    Assert-Equal $rating.count 1 'review and rating summary'
    Assert-Equal (Get-Status '/api/organizer/dashboard' 'GET' $org.token) 200 'organizer dashboard authorization'

    Assert-Equal (Get-Status '/api/admin/stats' 'GET' $admin.token) 200 'admin dashboard authorization'
    $userListing = Invoke-Api "/api/admin/users?q=$([uri]::EscapeDataString('Smoke Guest'))" 'GET' $admin.token
    Assert-Equal $userListing.items.Count 1 'admin user search'
    $promoted = Invoke-Api "/api/admin/users/$($guest.user.id)/role" 'PUT' $admin.token @{ role='ORGANIZER' }
    Assert-Equal $promoted.role 'ORGANIZER' 'admin organizer role management'
    Invoke-Api "/api/admin/users/$($guest.user.id)/enabled" 'PATCH' $admin.token @{ enabled=$false } | Out-Null
    Assert-Equal (Get-Status '/api/users/me' 'GET' $guestToken) 401 'disabled account JWT rejected'
    Invoke-Api "/api/admin/users/$($guest.user.id)/enabled" 'PATCH' $admin.token @{ enabled=$true } | Out-Null
    Assert-Equal (Get-Status '/api/admin/activity' 'GET' $admin.token) 200 'admin activity feed'
    Invoke-Api "/api/admin/registrations/$($participants[0].id)" 'DELETE' $admin.token | Out-Null
    $filtered = Invoke-Api "/api/events?q=Smoke%20Test&categoryId=$category&size=5"
    Assert-Equal $filtered.totalItems 0 'public search hides ended events'

    Invoke-Api "/api/events/$eventId" 'DELETE' $org.token | Out-Null
    $eventId = $null
    Assert-Equal (Invoke-Api '/api/events?size=20').totalItems 5 'temporary event removed cleanly'
} finally {
    if ($eventId) { try { Invoke-Api "/api/events/$eventId" 'DELETE' $org.token | Out-Null } catch {} }
    try { Invoke-Db "DELETE FROM users WHERE email IN ('$orgEmail','$guestEmail','$adminEmail');" | Out-Null } catch {}
}
$after = Invoke-Db "SELECT CONCAT((SELECT COUNT(*) FROM users), '|', (SELECT COUNT(*) FROM events));"
if ($before -ne $after) { throw 'Smoke-test cleanup failed; user/event totals changed' }
$checks | ForEach-Object { $_ }
'PASS temporary rows cleaned up'
