# Pre-Pilot & Production Launch Checklist

Complete every item below before running the live school pilot or production deployment:

## 1. Psychometric & Content Sign-Off
- [ ] **Psychologist review of 120 items (`questionnaire.seed.json`)**: Confirm wording, age appropriateness (Classes 8–12), and cultural fit.
- [ ] **Scoring cut-offs & tie defaults**: Confirm preference band boundaries (`50–56%` balanced, `57–69%` slight, `70–84%` clear, `85%+` strong) and balanced default poles (`I, N, F, P`) in `backend/src/main/resources/application.yml`.
- [ ] **Hindi-medium teacher review**: Review all Hindi items in `questionnaire.seed.json` and all Hindi report strings in `backend/src/main/resources/report/report-content.hi.json` (currently marked `DRAFT`).
- [ ] **English report wording review**: Review `backend/src/main/resources/report/report-content.en.json` (currently marked `DRAFT`) and confirm stream/career pathway guidance.

## 2. TMT Norms (Pilot B)
- [ ] **Collect pilot data**: Gather at least `n >= 30` valid trials per age year (`13`, `14`, `15`, `16`, `17`) as outlined in `pilot-plan.md`.
- [ ] **Import `tmt_norms` CSV**: Upload validated `age_years,metric,mean,sd,n,scale,source,version` CSV via `/admin` → **TMT Norms** (percentiles/z-scores stay disabled until `n >= 30`).

## 3. Legal & DPDP Compliance
- [ ] **Lawyer-reviewed consent wording**: Replace draft DPDP Act 2023 parental/school consent copy in `frontend/src/i18n/locales/{en,hi}.json` and update `app.consent-text-version`.
- [ ] **Data retention schedule**: Confirm `DATA_RETENTION_DAYS` with participating schools.

## 4. Infrastructure, Branding & Secrets
- [ ] **Production secrets**: Set strong 64+ character `JWT_SECRET` and `REPORT_SIGNING_SECRET`; rotate/remove dev `ADMIN_BOOTSTRAP_PASSWORD` after initial admin creation.
- [ ] **Production SMTP credentials**: Configure `MAIL_HOST`, `MAIL_PORT`, `MAIL_USERNAME`, `MAIL_PASSWORD`, `MAIL_FROM` (replacing dev MailHog).
- [ ] **School / Organisation branding**: Replace `[School / Organisation logo here]` and footer contact placeholders in `report-content.{en,hi}.json`.
- [ ] **HTTPS / TLS**: Deploy with `SPRING_PROFILES_ACTIVE=prod` behind TLS termination or configure `SSL_ENABLED=true`.
- [ ] **Pilot mode flag**: Keep `APP_PILOT_MODE=true` during the pilot (enables `"this was confusing"` flag and `"Pilot version"` report label); set `APP_PILOT_MODE=false` for post-pilot production.

