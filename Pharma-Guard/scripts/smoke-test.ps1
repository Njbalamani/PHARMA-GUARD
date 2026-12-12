param(
    [string]$ApiBase = "http://localhost:8080",
    [string]$AiBase = "http://localhost:8000"
)

$ErrorActionPreference = "Stop"

Write-Host "PharmaGuard AI smoke test" -ForegroundColor Cyan
Write-Host "API: $ApiBase"
Write-Host "AI:  $AiBase"

$ai = Invoke-RestMethod -Uri "$AiBase/health" -TimeoutSec 10
if ($ai.status -ne "ok") { throw "AI service is not healthy" }
Write-Host "AI OK: $($ai.service) $($ai.version)" -ForegroundColor Green

$loginBody = @{ username = "admin"; password = "PharmaGuard#2026" } | ConvertTo-Json
$login = Invoke-RestMethod -Method Post -Uri "$ApiBase/api/auth/login" -ContentType "application/json" -Body $loginBody -TimeoutSec 15
$headers = @{ Authorization = "Bearer $($login.token)" }
Write-Host "Login OK: $($login.user.username) ($($login.user.role))" -ForegroundColor Green

$dashboard = Invoke-RestMethod -Uri "$ApiBase/api/analytics/dashboard" -Headers $headers
Write-Host "Dashboard OK: cases=$($dashboard.totalCases) signals=$($dashboard.totalSignals) batches=$($dashboard.totalBatches)" -ForegroundColor Green

$cases = Invoke-RestMethod -Uri "$ApiBase/api/cases?size=1" -Headers $headers
if ($cases.content.Count -gt 0) {
    $caseId = $cases.content[0].id
    $aiResult = Invoke-RestMethod -Method Post -Uri "$ApiBase/api/cases/$caseId/ai/classify" -Headers $headers -TimeoutSec 25
    Write-Host "AI classify OK: $($aiResult.predicted_category) ($($aiResult.confidence))" -ForegroundColor Green
}

Write-Host "Smoke test passed." -ForegroundColor Green
