$ErrorActionPreference = "Stop"
$ApiBase = if ($env:API_BASE) { $env:API_BASE } else { "http://localhost:8080/api/v1" }

Write-Host "1. Checking API health..."
Invoke-RestMethod -Uri "$ApiBase/health" | ConvertTo-Json

Write-Host "2. Registering sample Class 9 student..."
$body = @{
    fullName = "Aarav Kumar"
    classLevel = 9
    section = "B"
    schoolId = 1
    rollNo = "DEMO-23"
    dob = "2011-05-10"
    gender = "MALE"
    studentEmail = "aarav.demo@assessment.local"
    parentName = "Sunita Devi"
    parentPhone = "+919876543210"
    parentEmail = "parent.demo@assessment.local"
    board = "CBSE"
    preferredLanguage = "BOTH"
    consentAccepted = $true
    consentLanguage = "en"
} | ConvertTo-Json

Invoke-RestMethod -Method Post -Uri "$ApiBase/students" -ContentType "application/json" -Body $body | ConvertTo-Json
Write-Host "3. Open MailHog UI at http://localhost:8025 to read the 6-digit OTP."

