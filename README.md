# Bilingual Psychometric Assessment Platform (Classes 8–12)

A production-ready, bilingual (**English + Hindi**) psychometric assessment web application for school students in Classes 8–12 (ages ~13–17).

## Architecture & Stack

- **Backend (`backend/`)**: Java 21, Spring Boot 3.4, Spring Web, Spring Security (stateless JWT + BCrypt), Spring Data JPA, Bean Validation, Flyway (`V1`–`V5`), PostgreSQL 16, Spring Mail (`@Async` + 3-retry backoff), `springdoc-openapi`, OpenHTMLtoPDF (`1.0.10`) with bundled `NotoSansDevanagari` & `NotoSans` fonts and inline Java SVG charts.
- **Frontend (`frontend/`)**: React 18, Vite 6, TypeScript, React Router, TanStack Query, React Hook Form + Zod, `react-i18next` (`en` / `hi`), Tailwind CSS, Vitest.
- **Infrastructure**: Docker Compose (`postgres`, `mailhog`, `backend`, `frontend`).
- **Tests**: JUnit 5 + Mockito + Testcontainers PostgreSQL (backend), Vitest (frontend).

## Quick Start (Docker Compose)

1. Copy `.env.example` to `.env` and review the values:
   ```bash
   cp .env.example .env
   ```
2. Start all services:
   ```bash
   docker compose up --build
   ```
3. Access the services:
   - **Student Web App**: http://localhost:5173
   - **Admin / Counsellor Portal**: http://localhost:5173/admin/login
   - **Swagger / OpenAPI**: http://localhost:8080/swagger-ui.html
   - **MailHog (Dev Email & OTP Inbox)**: http://localhost:8025

## Demo Seed Script

With the stack running:
- **Linux/macOS:** `./scripts/seed-demo.sh`
- **Windows PowerShell:** `.\scripts\seed-demo.ps1`

## Assessment Modules

1. **Personality Preferences (`PTI-DRAFT-2`)**:
   - Imported idempotently on startup from `questionnaire.seed.json` (`120` EN+HI forced-choice pairs, 30 per scale: `E/I`, `S/N`, `T/F`, `J/P`).
   - Delivered in 4 blocks of 30 items with inter-block breaks, per-item A/B statement randomization, within-block question shuffling, instant autosave, cross-day resume, and pilot `"this was confusing"` flag (`APP_PILOT_MODE=true`).
   - Scored strictly by chosen pole (`PersonalityScoringStrategy`), with configurable bands (`50–56%`, `57–69%`, `70–84%`, `85%+`) and 15-15 tie defaults (`I, N, F, P` + borderline flag).
2. **Trail Making Activity (`TMT-V1`)**:
   - Fixed non-overlapping 900×600 layouts in `tmt_layouts` (`PRACTICE_A`, `TEST_A`, `PRACTICE_B`, `TEST_B`) with EN (`1-A-2-B...`) and HI (`1-अ-2-ब...`) labels.
   - Interactive Pointer Events SVG runner (`>=44px` tap targets, `<768px` viewport block, 300s cap, up to 2 practice repeats, no mid-trial resume).
   - Server validates tap timestamps (`<100ms` rejected) and sequence progression, enforces configurable 30-day retake gap, and keeps `tmt_norms` empty until CSV norms with `n >= 30` per age year (13–17) are imported.

## Bilingual PDF Reports

- Uses OpenHTMLtoPDF with bundled `NotoSansDevanagari` and `NotoSans` TTFs + 3 inline Java SVG charts (`SvgChartGenerator`):
  - **Figure 1**: 8-pole radar chart (`E, N, F, P, I, S, T, J`)
  - **Figure 2**: Part A & B horizontal bars + wrong taps + `B/A` note
  - **Figure 3**: Seconds-per-tap line chart (taps 1–25) with red dots on wrong taps
- All report copy lives in `backend/src/main/resources/report/report-content.{en,hi}.json` (marked `DRAFT`).
- Supports `EN`, `HI`, or `BOTH` with `STREAM_CHOICE` (Classes 8–10) and `STREAM_CHOSEN` (Classes 11–12) guidance, signed expiring download links (`HMAC-SHA256`), and `@Async` email delivery to student + parent.

## Running Tests

### Frontend (Vitest)
```bash
cd frontend
npm install
npm test -- --run
npm run build
```

### Backend (JUnit 5 + Testcontainers)
```bash
cd backend
./mvnw test
```
*(Requires JDK 21 + Docker for `AssessmentFlowIntegrationTest`; unit tests run standalone without Docker).*

## DPDP Act 2023 & Security

- Verifiable parental/school consent recorded with UTC timestamp, text version, IP, and User-Agent (`consents`).
- Zero PII in application logs, minimal-PII cohort CSV exports, student data deletion (`DELETE /api/v1/students/me`), configurable retention job (`DATA_RETENTION_DAYS`), rate-limited OTP/admin login, and HTTPS-only `prod` Spring profile.

