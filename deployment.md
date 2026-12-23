# Production Deployment Guide (`prod` Branch)

This branch removes all local-only couplings (`mailhog`, `localhost`, `.local`, `dev` defaults, and sample school dropdown dependency) so the platform deploys cleanly behind a reverse proxy with an external managed PostgreSQL database and SMTP provider.

---

## 1. `.env` File Format (Copy `.env.example` -> `.env`)

Create a `.env` file in the repository root with the exact `KEY=VALUE` format below (no quotes around values, no trailing slashes on URLs):

```env
# --- Spring Profile & HTTPS ---
SPRING_PROFILES_ACTIVE=prod
APP_REQUIRE_HTTPS=true
SSL_ENABLED=false
APP_PILOT_MODE=false
SERVER_PORT=8080

# --- PostgreSQL Database ---
# Option A (Recommended): Managed PostgreSQL (Neon / RDS / Cloud SQL / Supabase / DigitalOcean)
SPRING_DATASOURCE_URL=jdbc:postgresql://db.example.com:5432/assessment_db?sslmode=require
SPRING_DATASOURCE_USERNAME=assessment_app
SPRING_DATASOURCE_PASSWORD=<STRONG_DB_PASSWORD>

# Option B: Only needed if using bundled Docker Postgres (`docker compose --profile with-db up -d`)
POSTGRES_DB=assessment_db
POSTGRES_USER=assessment_app
POSTGRES_PASSWORD=<STRONG_DB_PASSWORD>

# --- Cryptographic Secrets (generate each via `openssl rand -hex 32`) ---
JWT_SECRET=<64_HEX_CHARS>
REPORT_SIGNING_SECRET=<64_HEX_CHARS>

# --- Production SMTP (AUTH + STARTTLS) ---
MAIL_HOST=smtp.your-email-provider.com
MAIL_PORT=587
MAIL_USERNAME=<SMTP_USERNAME>
MAIL_PASSWORD=<SMTP_PASSWORD>
MAIL_FROM=noreply@yourdomain.com
MAIL_SMTP_AUTH=true
MAIL_STARTTLS_ENABLE=true
MAIL_STARTTLS_REQUIRED=true

# --- Public Domain URLs & CORS (NO trailing slashes) ---
APP_BASE_URL=https://assess.yourdomain.com
API_BASE_URL=https://assess.yourdomain.com
CORS_ALLOWED_ORIGINS=https://assess.yourdomain.com

# --- Compliance & Port Bindings ---
DATA_RETENTION_DAYS=365
FRONTEND_BIND=0.0.0.0:80
BACKEND_BIND=127.0.0.1:8080

# --- Initial Admin Bootstrap (leave blank after first login if desired) ---
ADMIN_BOOTSTRAP_EMAIL=admin@yourdomain.com
ADMIN_BOOTSTRAP_PASSWORD=<STRONG_ADMIN_PASSWORD>
COUNSELLOR_BOOTSTRAP_EMAIL=
COUNSELLOR_BOOTSTRAP_PASSWORD=
```

---

## 2. Key-Value Reference

| Key | Required | Purpose & Notes |
| --- | --- | --- |
| `SPRING_PROFILES_ACTIVE` | Yes | Set to `prod` (enables strict logging, cookie security, SMTP TLS, HTTPS enforcement) |
| `APP_REQUIRE_HTTPS` | Yes | `true` in production; exempts `/api/v1/health` & `/actuator/health` for internal proxy healthchecks while requiring `X-Forwarded-Proto: https` on all traffic |
| `SSL_ENABLED` | Yes | Keep `false` when TLS is terminated at Nginx/Caddy/Cloudflare/ALB |
| `APP_PILOT_MODE` | Yes | Default `false` (no pilot tags or pilot banners) |
| `SERVER_PORT` | Optional | Internal Spring Boot HTTP port (`8080`) |
| `SPRING_DATASOURCE_URL` | **Yes** | Full PostgreSQL JDBC URL (e.g. `jdbc:postgresql://host:5432/assessment_db?sslmode=require`) |
| `SPRING_DATASOURCE_USERNAME` | **Yes** | PostgreSQL username |
| `SPRING_DATASOURCE_PASSWORD` | **Yes** | PostgreSQL password |
| `POSTGRES_DB` / `POSTGRES_USER` / `POSTGRES_PASSWORD` | Only with `--profile with-db` | Used only when starting the bundled `postgres` container instead of an external DB |
| `JWT_SECRET` | **Yes (Secret)** | >= 32 bytes / 64 hex chars (`openssl rand -hex 32`) for HS256 JWT signing |
| `REPORT_SIGNING_SECRET` | **Yes (Secret)** | Separate 64 hex chars (`openssl rand -hex 32`) for signed PDF download URLs |
| `MAIL_HOST` | **Yes** | SMTP server hostname (e.g. AWS SES, Resend, SendGrid, Postmark, Google Workspace Relay) |
| `MAIL_PORT` | Yes | `587` (STARTTLS) |
| `MAIL_USERNAME` | **Yes** | SMTP auth username |
| `MAIL_PASSWORD` | **Yes** | SMTP auth password / API token |
| `MAIL_FROM` | **Yes** | Verified sender email address |
| `MAIL_SMTP_AUTH` / `MAIL_STARTTLS_ENABLE` / `MAIL_STARTTLS_REQUIRED` | Yes | Keep `true` for production SMTP |
| `APP_BASE_URL` | **Yes** | Public HTTPS origin of your site (e.g. `https://assess.yourdomain.com`) |
| `API_BASE_URL` | **Yes** | Base URL used inside emailed PDF download links (`/api/v1/reports/{id}/download?token=...`) |
| `CORS_ALLOWED_ORIGINS` | **Yes** | Allowed browser origin(s), comma-separated without spaces |
| `DATA_RETENTION_DAYS` | Yes | Days before expired PII records purge (`365`) |
| `FRONTEND_BIND` | Yes | Host bind for Nginx SPA (`0.0.0.0:80` or `127.0.0.1:8088` behind host Nginx/Caddy) |
| `BACKEND_BIND` | Yes | Keep `127.0.0.1:8080` so backend is not exposed outside reverse proxy |
| `ADMIN_BOOTSTRAP_EMAIL` / `ADMIN_BOOTSTRAP_PASSWORD` | First boot | Creates initial `ROLE_ADMIN` account on startup if absent |
| `COUNSELLOR_BOOTSTRAP_EMAIL` / `COUNSELLOR_BOOTSTRAP_PASSWORD` | Optional | Creates initial `ROLE_SCHOOL_COUNSELLOR` account if absent |

---

## 3. Production Startup Commands

1. **Ensure target host ports (`80`, `8080` or your `FRONTEND_BIND`/`BACKEND_BIND`) are free.**
2. **Generate `.env`** using the format above.
3. **Start with external managed PostgreSQL:**
   ```bash
   docker compose --env-file .env up -d --build
   ```
   **Or with bundled Docker Postgres container:**
   ```bash
   docker compose --profile with-db --env-file .env up -d --build
   ```
4. **Terminate TLS (`https://`) in front of `FRONTEND_BIND`** using Caddy, Nginx + Certbot, Cloudflare Tunnel, or your cloud load balancer, forwarding `Host`, `X-Real-IP`, `X-Forwarded-For`, and `X-Forwarded-Proto: https`.
5. **Back up** the external Postgres database and the Docker `report_pdfs` volume (`/app/reports`).
