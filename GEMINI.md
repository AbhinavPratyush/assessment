<!-- GSD:project-start source:PROJECT.md -->

## Project

**Bilingual Psychometric Assessment Platform (Classes 8–12)**

A production-ready, bilingual (English + Hindi) psychometric assessment web application for school students in Classes 8–12 (ages ~13–17). Students register with India DPDP Act 2023 verifiable parental/school consent, verify their email via OTP, complete a 120-item forced-choice personality preferences questionnaire and a Trail Making Test (TMT Part A & B), and receive a strengths-based, non-diagnostic bilingual PDF report with server-rendered SVG charts by email. Schools and counsellors manage cohorts, monitor completion, import TMT age norms, and export pilot item-analysis datasets from an RBAC-protected dashboard.

**Core Value:** Accurate, unbiased bilingual assessment delivery and scoring—randomizing option order while scoring strictly by pole and validating TMT tap sequences server-side—culminating in a clear, non-diagnostic bilingual PDF report delivered reliably to students and parents.

### Constraints

- **Backend stack**: Java 21, Spring Boot 3.x, Spring Web, Spring Security (JWT), Spring Data JPA, Bean Validation, Flyway, PostgreSQL, Spring Mail, `@Async` + retry, `springdoc-openapi`, OpenHTMLtoPDF (with Noto Sans Devanagari)
- **Frontend stack**: React 18, Vite, TypeScript, React Router, TanStack Query, React Hook Form + Zod, `react-i18next` (`en`, `hi`), Tailwind CSS
- **Testing**: JUnit 5 + Testcontainers (backend), Vitest (frontend logic)
- **Infra**: Docker Compose (`postgres`, `backend`, `frontend`, `mailhog`), `.env.example`, `README.md`
- **Compliance**: India DPDP Act 2023 verifiable parental/school consent, minimal PII in logs and CSV exports, student data deletion endpoint, signed expiring download links, HTTPS-only in `prod` profile
- **Immutability of input assets**: Do not rewrite `questionnaire.seed.json`, `sample-report.html`, or `pilot-plan.md`

<!-- GSD:project-end -->

<!-- GSD:stack-start source:STACK.md -->

## Technology Stack

Technology stack not yet documented. Will populate after codebase mapping or first phase.
<!-- GSD:stack-end -->

<!-- GSD:conventions-start source:CONVENTIONS.md -->

## Conventions

Conventions not yet established. Will populate as patterns emerge during development.
<!-- GSD:conventions-end -->

<!-- GSD:architecture-start source:ARCHITECTURE.md -->

## Architecture

Architecture not yet mapped. Follow existing patterns found in the codebase.
<!-- GSD:architecture-end -->

<!-- GSD:skills-start source:skills/ -->

## Project Skills

No project skills found. Add skills to any of: `.agents/skills/`, `.agents/skills/`, `.cursor/skills/`, `.github/skills/`, or `.codex/skills/` with a `SKILL.md` index file.
<!-- GSD:skills-end -->

<!-- GSD:workflow-start source:GSD defaults -->

## GSD Workflow Enforcement

Before using Edit, Write, or other file-changing tools, start work through a GSD command so planning artifacts and execution context stay in sync.

Use these entry points:
- `/gsd-fast` for a trivial task inline, with no subagents and no PLAN.md
- `/gsd-quick` for small fixes, doc updates, and ad-hoc tasks
- `/gsd-debug` for investigation and bug fixing
- `/gsd-execute-phase` for planned phase work

Do not make direct repo edits outside a GSD workflow unless the user explicitly asks to bypass it.
<!-- GSD:workflow-end -->

<!-- GSD:profile-start -->

## Developer Profile

> Profile not yet configured. Run `/gsd-profile-user` to generate your developer profile.
> This section is managed by `generate-claude-profile` -- do not edit manually.
<!-- GSD:profile-end -->
