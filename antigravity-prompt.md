# Antigravity Prompt: Bilingual Psychometric Assessment App (Classes 8-12)

Put these files in the project folder before you run the prompt:
- `questionnaire.seed.json` (120 questions, English and Hindi)
- `sample-report.html` (layout and graphs to copy for the PDF report)
- `pilot-plan.md` (reference only)

Paste everything below the line into Antigravity.

---

```
You are a senior full-stack engineer. Build a production-ready bilingual (English + Hindi) psychometric assessment web app for school students in classes 8 to 12 (ages ~13-17). Work in phases; after each phase run build/tests and summarize before continuing. Ask me only if truly blocked.

Files already in the project folder (read them first, do not rewrite their content):
- questionnaire.seed.json : the 120-question personality questionnaire (EN + HI), with scoring rules.
- sample-report.html : the target layout of the bilingual PDF report, including three graphs. Reproduce its structure, wording style and charts.
- pilot-plan.md : context only.

## TECH STACK
- Backend: Java 21, Spring Boot 3.x, Spring Web, Spring Security (JWT), Spring Data JPA, Bean Validation, Flyway, PostgreSQL, Spring Mail, @Async + retry, springdoc-openapi.
- Frontend: React 18 + Vite + TypeScript, React Router, TanStack Query, React Hook Form + Zod, react-i18next (en, hi), Tailwind CSS. Mobile-first for the questionnaire, accessible.
- PDF: OpenHTMLtoPDF (or OpenPDF) with Noto Sans Devanagari embedded so Hindi renders correctly. Charts are server-side SVG embedded in the HTML template (no browser needed).
- Infra: Docker Compose (postgres, backend, frontend, mailhog), .env.example, README.
- Tests: JUnit 5 + Testcontainers (backend), Vitest (frontend logic).

## PRODUCT OVERVIEW
Students register, take assessments, and receive a bilingual PDF report by email. Two modules behind one `TestModule` interface:
1. QUESTIONNAIRE module: Personality Preferences (E/I, S/N, T/F, J/P -> 16 types). Load questions from questionnaire.seed.json via a Flyway-friendly importer (re-runnable, versioned by the file's `code`).
2. PERFORMANCE module: Trail Making Test (TMT), details below.
Adding a new test = new module + seed data, no changes to existing modules. Questionnaire scoring is a `ScoringStrategy` class registered by test code.

## QUESTIONNAIRE RULES (from the seed file)
- 120 forced-choice pairs, 30 per scale. Each question has two statements (A and B), each tagged with a pole letter.
- Delivery: 4 blocks of 30 questions, a short break screen between blocks, one question per screen, progress bar and "Block x of 4". Autosave every answer; resume after refresh or on the next day. Median target 30-40 minutes. Students may finish across two sittings.
- RANDOMISE which statement (A or B) is shown first for each question, and shuffle question order inside each block. Store the shown order with the answer. ALWAYS score by the pole of the chosen statement, never by position.
- EN/HI toggle at any time; both texts come from the seed file.
- Scoring per scale: votes for each pole out of 30. Share = winning pole votes / 30.
  - 15-15: BALANCED. For the 4-letter code use a configurable default pole (I, N, F, P) and mark the letter as borderline.
  - Bands by winning pole share: 50-56% balanced, 57-69% slight preference, 70-84% clear preference, 85%+ strong preference. Keep the cut-offs in config (psychologist will confirm).
- Store raw votes per pole (8 numbers), the 4-letter code, band per scale, and borderline flags in `results.scores` (JSONB).
- Unit tests: known answer sets -> expected codes, bands, balanced and tie cases, and a test that shuffling A/B display order does not change the score.

## CLASS GROUPS (configurable table class_groups)
- STREAM_CHOICE: classes 8-10 -> report gives stream-choice guidance (Science / Commerce / Arts / Vocational) as suggestions, not prescriptions.
- STREAM_CHOSEN: classes 11-12 -> report gives degree and career pathways and exam-preparation habits for their chosen stream (capture stream at registration).
The group changes report content only; test content is the same.

## USER FLOW
1. Landing page with EN/HI toggle (persisted in localStorage).
2. Registration: full name, class (8-12), stream (required for 11-12), section, school (dropdown + other), roll number, date of birth, gender (optional), student email, parent/guardian name, parent phone, parent email (REQUIRED), board (CBSE/BSEB/ICSE/other), preferred report language (EN/HI/BOTH), parental-consent checkbox with timestamp (India DPDP Act 2023: verifiable parental/school consent for minors). Unique (school, class, roll_no). Email verification by 6-digit OTP.
3. Test selection page: available tests, duration, question count, completed status. Default one test per day (admin-configurable per school).
4. Questionnaire runner as described above. No scores shown during the test.
5. Submit -> server scores -> Report record -> async PDF generation -> email to student and parent -> "report on its way" page with a signed, expiring download link.
6. Email retries: 3 with backoff; status PENDING/SENT/FAILED; admin can resend.

## TRAIL MAKING TEST (PERFORMANCE MODULE)
- Flow: instructions (EN/HI) -> Practice A (8 circles) -> Test A (25 circles, 1-25) -> Practice B (8 circles: 1-A-2-B-3-C-4-D) -> Test B (25 circles: 1-A-2-B ... 13). Practice trials give feedback and can be repeated up to 2 times; test trials cannot be repeated.
- UI: SVG/canvas with Pointer Events (mouse + touch). Circles come from FIXED predefined layouts in `tmt_layouts` (same for all students, non-overlapping, scaled to canvas). Min tap target 44px. Correct tap draws a line to the previous circle. Wrong tap flashes red, counts as an error, clock keeps running.
- Timing: performance.now() on the client; record every tap (target, tapped, correct, t_ms, x, y); send the trial on completion. Server recomputes duration from tap timestamps and rejects impossible sequences (faster than 100ms per tap, order gaps). Cap 300s per trial, then mark incomplete.
- Block screens narrower than 768px with a friendly message. Capture device type, pointer type, screen size, browser per trial.
- No mid-trial resume: refresh or disconnect restarts that trial.
- Retake gap configurable (default 30 days).
- Metrics: time_A, time_B, errors_A, errors_B, B_minus_A, B_over_A, per-tap intervals for both parts, completion flags.
- Norms: table `tmt_norms` (age_years 13-17, metric, mean, sd, n, scale raw|log, source, version) seeded EMPTY with a documented CSV import. Require n >= 30 per age year before using it. If norms exist: z-score and percentile band (typical / below / above). If not: show raw times only and the placeholder note "Typical range for your age will appear once age norms are available". NEVER hard-code or invent norms.

## ADMIN / SCHOOL DASHBOARD
- Roles: ROLE_ADMIN, ROLE_SCHOOL_COUNSELLOR (counsellors see only their school).
- Filter by school/class/test/status; view completion; download report; resend email; export CSV (minimal PII).
- Question bank CRUD (EN + HI text, pole, dimension, active flag), plus re-import from the seed file.
- TMT norms CSV import with a view of the sample size per age year.
- Pilot export: per-question answers, time per question, language used, "this was confusing" flag, for item analysis (see pilot-plan.md). The student app has a small "this was confusing" button on each question in pilot mode (config flag).

## DATA MODEL (Flyway)
students, schools, class_groups, test_definitions, questions, question_options, test_attempts, answers (with shown_order), results (scores JSONB, result_code), reports (attempt_id, pdf_path, language, email_status, sent_at, retries), email_otps, admin_users, audit_log, consents (student_id, parent_name, text_version, accepted_at, ip), question_flags,
tmt_layouts, tmt_trials, tmt_taps, tmt_norms.

## REPORT (PDF, bilingual) - follow sample-report.html
- Cover: name, class, school, roll no, date, test names, report language.
- Section 1, personality: 4-letter code, style name, per-scale bar showing share and band, and FIGURE 1: a radar chart of all eight poles (E, N, F, P, I, S, T, J) as a share of 30 answers each.
- Section 2: strengths, growth areas, study habits, communication and teamwork style. Describe preferences, not fixed traits.
- Section 3: guidance by class group (STREAM_CHOICE or STREAM_CHOSEN), as in the sample.
- Section 4, TMT: table of times and wrong taps; FIGURE 2: horizontal bars for Part A and Part B times with wrong-tap counts and the B/A ratio note; FIGURE 3: line chart of seconds per tap (tap 1-25) for A and B, with red dots on wrong taps. Percentile band only if norms exist. Strengths-based, non-clinical wording, never diagnostic terms.
- Draw the three charts as inline SVG generated in Java (no external chart service), with Hindi-safe fonts. Provide the English and Hindi chart labels from the i18n content files.
- Language: EN only, HI only, or BOTH (English section then Hindi section). All text from report-content.en.json / report-content.hi.json, never machine-translated at runtime. Seed those files from the wording in sample-report.html and mark them DRAFT.
- Disclaimer: guidance and screening-style tool, not a diagnosis; consult a counsellor for concerns.
- Footer: school/organisation branding placeholder. Mark pilot-mode reports "Pilot version".

## SECURITY & COMPLIANCE
JWT access + refresh, BCrypt for admins, RBAC, rate limiting on OTP/login, CORS, validation, no PII in logs. Students cannot access others' reports; download links are signed and expiring. Minimal data collection, consent stored with timestamp, endpoint to delete a student's data on request, configurable data retention. HTTPS-only in the prod profile.

## API
REST under /api/v1 with OpenAPI: /auth/otp/request, /auth/otp/verify, /students, /tests, /attempts, /attempts/{id}/answers, /attempts/{id}/submit, /tmt/trials, /reports/{id}, /admin/**. Errors use problem+json.

## PHASES
1. Scaffolding, Docker Compose, migrations, i18n.
2. Registration, consent, OTP (backend + frontend).
3. Questionnaire engine: seed importer, 4-block runner with autosave/resume, A/B randomisation, break screens, confusing-flag.
4. Scoring strategy + unit tests (codes, bands, ties, shuffle invariance).
5. TMT module: layouts, runner UI, server-side validation, scoring, unit tests with simulated tap sequences (normal, too fast, out of order, with errors), norms import.
6. PDF generation with Hindi font (verify Devanagari renders), the three SVG charts, class-group report templates, email with retries (MailHog in dev).
7. Admin dashboard and pilot export.
8. Security hardening, README, sample .env, seed script, and a final checklist of what I must supply (psychologist sign-off on items and bands, real EN/HI report text, TMT norms from the pilot, SMTP credentials, branding, lawyer-reviewed consent wording).

Deliver clean code with package structure (controller/service/repository/domain/dto/config/scoring/report/tmt), a summary per phase, and no hardcoded secrets.
```

---

## Before you run it
- The questions, band cut-offs and report wording are drafts. A psychologist should review them.
- A Hindi-medium teacher should read the Hindi wording.
- TMT percentiles stay off until your pilot gives at least 30 students per age year (13 to 17).
