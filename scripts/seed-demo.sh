#!/usr/bin/env bash
set -euo pipefail

API_BASE="${API_BASE:-http://localhost:8080/api/v1}"
MAILHOG_API="${MAILHOG_API:-http://localhost:8025/api/v2/messages}"

echo "1. Checking API health..."
curl -fsS "$API_BASE/health"
echo ""

echo "2. Fetching schools..."
curl -fsS "$API_BASE/schools" | head -c 300
echo ""

echo "3. Registering sample Class 9 student..."
curl -fsS -X POST "$API_BASE/students" \
  -H "Content-Type: application/json" \
  -d '{
    "fullName": "Aarav Kumar",
    "classLevel": 9,
    "section": "B",
    "schoolId": 1,
    "rollNo": "DEMO-23",
    "dob": "2011-05-10",
    "gender": "MALE",
    "studentEmail": "aarav.demo@assessment.local",
    "parentName": "Sunita Devi",
    "parentPhone": "+919876543210",
    "parentEmail": "parent.demo@assessment.local",
    "board": "CBSE",
    "preferredLanguage": "BOTH",
    "consentAccepted": true,
    "consentLanguage": "en"
  }'
echo ""

echo "4. Check MailHog UI at http://localhost:8025 (or $MAILHOG_API) for the 6-digit OTP!"

