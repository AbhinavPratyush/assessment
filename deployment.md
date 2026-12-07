# Deployment Guide — Bilingual Psychometric Assessment Platform

This guide covers every prerequisite, port, persistent volume, and **key-value configuration pair** required to deploy and run the platform in development (`dev` profile) or production (`prod` profile).

---

## 1. Runtime Architecture & Prerequisites

The application runs as four services defined in `docker-compose.yml`:

| Service | Container | Internal Port | Purpose |
| --- | --- | --- | --- |
| `postgres` | `assessment-postgres` | `5432` | PostgreSQL 16 database (`pgdata` volume) |
| `mailhog` *(dev only)* | `assessment-mailhog` | `1025` (SMTP), `8025` (UI) | Local SMTP sink for OTP & PDF report emails |
| `backend` | `assessment-backend` | `8080` | Spring Boot 3.4 API, Flyway migrations, async PDF generator |
| `frontend` | `assessment-frontend` | `80` | Nginx serving the React 18 SPA and proxying `/api/` -> `backend:8080` |

### Minimum Requirements to Deploy
1. **Docker & Docker Compose v2** (or standalone Java 21 + PostgreSQL 16 + Node 22 + Nginx).
2. **Free Host Ports** (verify ports are unoccupied before launching):
   - Frontend: `5173` (or `80`/`443` behind TLS reverse proxy)
   - Backend: `8080`
   - PostgreSQL: `5432` (should NOT be exposed publicly in production)
   - MailHog *(dev only)*: `1025`, `8025`
3. **HTTPS / TLS Termination (Required for `SPRING_PROFILES_ACTIVE=prod`):**
   - `prod` profile sets `app.require-https: true` and `server.servlet.session.cookie.secure: true`.
   - `server.forward-headers-strategy: framework` is enabled so a reverse proxy (Nginx, Caddy, Cloudflare, AWS ALB) terminating TLS and forwarding `X-Forwarded-Proto: https` works with `SSL_ENABLED=false` on the backend container.
4. **Persistent Storage:**
   - Database volume: `/var/lib/postgresql/data` (`pgdata`)
   - Generated PDF volume: `/app/reports` (`report_pdfs`)
   - Seed JSON mount *(optional override)*: `./questionnaire.seed.json:/app/seed/questionnaire.seed.json:ro` (falls back to bundled classpath `seed/questionnaire.seed.json` if omitted).
5. **SMTP Relay (Production):**
   - Real SMTP host/port/credentials supporting **AUTH + STARTTLS** (required by `application-prod.yml`).

---

## 2. Complete Key-Value Reference (Every Variable Required)

Create a `.env` file at the repository root (`.gitignore` excludes `.env`) or inject these into your orchestrator's secret manager.

### A. PostgreSQL & Spring Datasource

| Key | Required | Default (`dev`) | Production Value / Notes |
| --- | --- | --- | --- |
| `POSTGRES_DB` | Yes | `assessment_db` | Name of the PostgreSQL database |
| `POSTGRES_USER` | Yes | `assessment` | Database role username |
| `POSTGRES_PASSWORD` | Yes | `change_me_local_dev` | **Must replace** with a strong random password |
| `POSTGRES_PORT` | Compose only | `5432` | Host port mapped to Postgres container `5432` |
| `SPRING_DATASOURCE_URL` | Compose sets automatically | `jdbc:postgresql://localhost:5432/assessment_db` | In Docker Compose: `jdbc:postgresql://postgres:5432/${POSTGRES_DB}` |
| `SPRING_DATASOURCE_USERNAME` | Compose sets automatically | `assessment` | Matches `POSTGRES_USER` (or managed DB username) |
| `SPRING_DATASOURCE_PASSWORD` | Compose sets automatically | `change_me_local_dev` | Matches `POSTGRES_PASSWORD` (or managed DB password) |

---

### B. Security, Profile, HTTPS & Signing Secrets

| Key | Required | Default (`dev`) | Production Value / Notes |
| --- | --- | --- | --- |
| `SPRING_PROFILES_ACTIVE` | Yes | `dev` | Set to `prod` in production (enforces HTTPS, secure cookies, SMTP AUTH + STARTTLS, `WARN` root logs) |
| `JWT_SECRET` | **Yes (Secret)** | `change_me_at_least_64_hex_chars_for_hmac_sha256_signing_in_dev_only` | **Must replace.** Use at least 32 bytes / 64 hex chars (`openssl rand -hex 32`) for HS256 JWT signing |
| `REPORT_SIGNING_SECRET` | **Yes (Secret)** | `change_me_report_hmac_secret_in_dev_only` | **Must replace.** High-entropy secret (`openssl rand -hex 32`) used for HMAC-SHA256 signed PDF download links |
| `CORS_ALLOWED_ORIGINS` | Yes | `http://localhost:5173,http://localhost:3000` | Comma-separated origin list, e.g. `https://assess.yourschool.org` |
| `SSL_ENABLED` | `prod` only | `false` | Keep `false` when TLS is terminated at Nginx/ALB/Load Balancer forwarding `X-Forwarded-Proto: https`; set `true` only if Spring Boot terminates TLS directly |

---

### C. Email / SMTP Configuration

| Key | Required | Default (`dev`) | Production Value / Notes |
| --- | --- | --- | --- |
| `MAIL_HOST` | Yes | `mailhog` *(Compose)* / `localhost` | Production SMTP hostname (e.g. `email-smtp.ap-south-1.amazonaws.com`, `smtp.sendgrid.net`, `smtp.gmail.com`) |
| `MAIL_PORT` | Yes | `1025` | Usually `587` (STARTTLS — required when `SPRING_PROFILES_ACTIVE=prod`) |
| `MAIL_USERNAME` | **Yes in `prod`** | *(empty)* | SMTP username (required in `prod` because `mail.smtp.auth=true`) |
| `MAIL_PASSWORD` | **Yes in `prod`** | *(empty)* | SMTP password / API key |
| `MAIL_FROM` | Yes | `noreply@assessment.local` | Verified sender address, e.g. `noreply@assess.yourschool.org` |

---

### D. Public URLs, Compliance, Storage & Runtime Flags

| Key | Required | Default (`dev`) | Production Value / Notes |
| --- | --- | --- | --- |
| `APP_BASE_URL` | Yes | `http://localhost:5173` | Public frontend base URL, e.g. `https://assess.yourschool.org` |
| `API_BASE_URL` | Yes | `http://localhost:8080` | **Used inside emailed PDF download links** (`/api/v1/reports/{id}/download?token=...`). In prod behind Nginx `/api` proxy, set to `https://assess.yourschool.org` (no trailing slash) |
| `APP_PILOT_MODE` | Yes | `true` | `true` enables pilot disclaimers and question-flagging button; set `false` when live norms and pilot sign-off are complete |
| `DATA_RETENTION_DAYS` | Yes | `365` | Days before old completed/deleted records are eligible for DPDP retention cleanup |
| `REPORT_STORAGE_DIR` | Yes | `./reports` *(YAML)* / `/app/reports` *(Compose)* | Directory inside backend container backed by persistent `report_pdfs` volume |
| `SEED_QUESTIONNAIRE_PATH` | Optional | `/app/seed/questionnaire.seed.json` *(Compose)* | Path to external seed JSON; falls back to bundled classpath `seed/questionnaire.seed.json` if blank |
| `SERVER_PORT` | Optional | `8080` | Backend HTTP port inside container |

---

### E. Initial Admin & School Counsellor Bootstrap

`AdminBootstrapRunner` runs once on startup and creates these users **only if they do not already exist** (`counsellor` is linked to the first active school seeded by Flyway `V4`).

| Key | Required | Default (`dev`) | Production Value / Notes |
| --- | --- | --- | --- |
| `ADMIN_BOOTSTRAP_EMAIL` | Recommended on first boot | `admin@assessment.local` | Super-admin login email (`ROLE_ADMIN`). Leave blank after initial setup or use a real admin address |
| `ADMIN_BOOTSTRAP_PASSWORD` | Recommended on first boot | `change_me_admin_dev_only` | Strong initial password for `ROLE_ADMIN` |
| `COUNSELLOR_BOOTSTRAP_EMAIL` | Optional | `counsellor@assessment.local` | Initial `ROLE_SCHOOL_COUNSELLOR` email (linked to first active school) |
| `COUNSELLOR_BOOTSTRAP_PASSWORD` | Optional | `change_me_counsellor_dev_only` | Strong initial password for counsellor, or leave blank in prod and create via `/admin` |

---

### F. Docker Compose Host Port Overrides

| Key | Default | Purpose |
| --- | --- | --- |
| `FRONTEND_PORT` | `5173` | Host port mapped to `assessment-frontend:80` |
| `BACKEND_PORT` | `8080` | Host port mapped to `assessment-backend:8080` |
| `POSTGRES_PORT` | `5432` | Host port mapped to `assessment-postgres:5432` |
| `MAILHOG_UI_PORT` | `8025` | Host port mapped to `assessment-mailhog:8025` *(dev only)* |

---

### G. Optional Advanced Tunables (`application.yml`)

These have production-safe defaults in `backend/src/main/resources/application.yml` and only need overriding via Spring Boot env var binding if your policy differs:

| Property (`application.yml`) | Env Var Override | Default | Description |
| --- | --- | --- | --- |
| `app.consent-text-version` | `APP_CONSENT_TEXT_VERSION` | `DPDP-2026-v1-DRAFT` | Recorded against every DPDP parental consent row |
| `app.jwt.access-ttl-minutes` | `APP_JWT_ACCESS_TTL_MINUTES` | `15` | Access JWT lifetime (minutes) |
| `app.jwt.refresh-ttl-days` | `APP_JWT_REFRESH_TTL_DAYS` | `7` | Refresh token lifetime (days) |
| `app.otp.ttl-minutes` | `APP_OTP_TTL_MINUTES` | `10` | Email OTP validity window (minutes) |
| `app.otp.max-attempts` | `APP_OTP_MAX_ATTEMPTS` | `5` | Max wrong OTP entries before lock |
| `app.otp.rate-limit-max-requests` | `APP_OTP_RATE_LIMIT_MAX_REQUESTS` | `3` | Max OTP requests per window |
| `app.otp.rate-limit-window-minutes` | `APP_OTP_RATE_LIMIT_WINDOW_MINUTES` | `15` | OTP rate-limit window (minutes) |
| `app.report.download-ttl-hours` | `APP_REPORT_DOWNLOAD_TTL_HOURS` | `72` | Signed report download link expiry (hours) |
| `app.report.pending-sweep-ms` | `APP_REPORT_PENDING_SWEEP_MS` | `15000` | Background recovery interval (ms) for pending PDF reports |
| `app.scoring.balanced-max` | `APP_SCORING_BALANCED_MAX` | `56.9999` | Share % threshold for "Balanced" band |
| `app.scoring.slight-max` | `APP_SCORING_SLIGHT_MAX` | `69.9999` | Share % threshold for "Slight" band |
| `app.scoring.clear-max` | `APP_SCORING_CLEAR_MAX` | `84.9999` | Share % threshold for "Clear" band |
| `app.scoring.default-poles.*` | `APP_SCORING_DEFAULT_POLES_EI` (etc.) | `EI:I`, `SN:N`, `TF:F`, `JP:P` | Deterministic 15-15 tie-break poles |

---

## 3. Ready-to-Use `.env` Templates

### Option 1: Local / Development Stack (with MailHog)

```env
POSTGRES_DB=assessment_db
POSTGRES_USER=assessment
POSTGRES_PASSWORD=change_me_local_dev
POSTGRES_PORT=5432

SPRING_PROFILES_ACTIVE=dev

JWT_SECRET=change_me_at_least_64_hex_chars_for_hmac_sha256_signing_in_dev_only
REPORT_SIGNING_SECRET=change_me_report_hmac_secret_in_dev_only

MAIL_HOST=mailhog
MAIL_PORT=1025
MAIL_USERNAME=
MAIL_PASSWORD=
MAIL_FROM=noreply@assessment.local

APP_PILOT_MODE=true
APP_BASE_URL=http://localhost:5173
API_BASE_URL=http://localhost:8080
CORS_ALLOWED_ORIGINS=http://localhost:5173,http://localhost:3000
DATA_RETENTION_DAYS=365

BACKEND_PORT=8080
FRONTEND_PORT=5173
MAILHOG_UI_PORT=8025

ADMIN_BOOTSTRAP_EMAIL=admin@assessment.local
ADMIN_BOOTSTRAP_PASSWORD=change_me_admin_dev_only
COUNSELLOR_BOOTSTRAP_EMAIL=counsellor@assessment.local
COUNSELLOR_BOOTSTRAP_PASSWORD=change_me_counsellor_dev_only
```

### Option 2: Production `.env` Template (Behind HTTPS Reverse Proxy)

Generate secrets first:
```bash
openssl rand -hex 32   # use one for JWT_SECRET
openssl rand -hex 32   # use a different one for REPORT_SIGNING_SECRET
openssl rand -base64 24 # use one for POSTGRES_PASSWORD
```

```env
POSTGRES_DB=assessment_db
POSTGRES_USER=assessment
POSTGRES_PASSWORD=<GENERATED_STRONG_DB_PASSWORD>
POSTGRES_PORT=5432

SPRING_PROFILES_ACTIVE=prod
SSL_ENABLED=false

JWT_SECRET=<GENERATED_64_HEX_JWT_SECRET>
REPORT_SIGNING_SECRET=<GENERATED_64_HEX_REPORT_SIGNING_SECRET>

MAIL_HOST=smtp.your-provider.com
MAIL_PORT=587
MAIL_USERNAME=<SMTP_USERNAME>
MAIL_PASSWORD=<SMTP_PASSWORD>
MAIL_FROM=noreply@assess.yourdomain.org

APP_PILOT_MODE=true
APP_BASE_URL=https://assess.yourdomain.org
API_BASE_URL=https://assess.yourdomain.org
CORS_ALLOWED_ORIGINS=https://assess.yourdomain.org
DATA_RETENTION_DAYS=365

BACKEND_PORT=127.0.0.1:8080
FRONTEND_PORT=127.0.0.1:5173

ADMIN_BOOTSTRAP_EMAIL=admin@yourdomain.org
ADMIN_BOOTSTRAP_PASSWORD=<STRONG_INITIAL_ADMIN_PASSWORD>
COUNSELLOR_BOOTSTRAP_EMAIL=
COUNSELLOR_BOOTSTRAP_PASSWORD=
```

> **Production Note:** In production, do not run the `mailhog` service (`docker compose up -d --build postgres backend frontend`), bind `BACKEND_PORT`/`FRONTEND_PORT` to loopback (`127.0.0.1:...`) behind an HTTPS reverse proxy that forwards `/api/` -> `backend:8080` and `/` -> `frontend:80` with `X-Forwarded-Proto: https`, and avoid exposing port `5432` to the public internet.

---

## 4. Deploy Steps & Post-Deploy Checklist

1. **Check that target ports are free** before launching:
   - Linux/macOS: `ss -tulpen | grep -E ':(5173|8080|5432|8025|1025)\b'`
   - Windows PowerShell: `Get-NetTCPConnection -State Listen | Where-Object { $_.LocalPort -in @(5173,8080,5432,8025,1025) }`
2. **Create `.env`** from `.env.example` or the production template above.
3. **Start containers**:
   - Full dev stack: `docker compose --env-file .env up -d --build`
   - Production (no MailHog): `docker compose --env-file .env up -d --build postgres backend frontend`
4. **Verify startup**:
   - Flyway automatically applies `V1`–`V5` schema migrations and seeds default class groups, TMT layouts, and sample schools.
   - `QuestionnaireSeedImporter` imports/verifies all 120 items of `PTI-DRAFT-2`.
   - Health check returns `UP`: `curl http://localhost:8080/api/v1/health`
5. **Post-deploy data configuration via `/admin/login`**:
   - Log in with `ADMIN_BOOTSTRAP_EMAIL` / `ADMIN_BOOTSTRAP_PASSWORD`.
   - Add your real school records (or disable sample schools) and school counsellors.
   - Import **TMT age norms CSV** (`age_years,part_type,sample_size_n,mean_sec,sd_sec,p10_sec,p25_sec,p50_sec,p75_sec,p90_sec,source_label`) when pilot data reaches `n >= 30`.
   - Once pilot validation is complete, flip `APP_PILOT_MODE=false` and restart `backend`.
   - Configure regular backups of the `pgdata` PostgreSQL volume and `/app/reports` (`report_pdfs`) volume.
