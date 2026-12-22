# SkillReady Job Finder

A **Spring Boot 4.2 + Java 25** job portal for discovering **Government & Private**, **Permanent & Contractual** openings matched to candidate skills — featuring timed **Mock Readiness Sessions**, email/password authentication, and automated **skill-matched job alert emails**.

## Cloud & Tech Stack
- **Backend**: Java 25 LTS, Spring Boot 4.2.1 (Spring Framework 7, Jakarta EE 11)
- **UI**: Spring MVC + Thymeleaf + HTMX + Tailwind CSS
- **Auth & Sessions**: Spring Security (BCrypt, CSRF, RBAC, lockout protection) + `spring-session-jdbc` (persists sessions across serverless scale-to-zero)
- **Database**: **Supabase PostgreSQL 17** (`prod`, `us-east-1`, RLS enabled via `V5__supabase_rls.sql`) / **H2** (`dev` & `test`) + **Flyway** migrations
- **Email Alerts**: Spring Mail + Thymeleaf HTML templates, deduplicated outbox table, signed one-click unsubscribe, and `preview` logger for local dev
- **Scheduling**: **Vercel Schedules** (`vercel.json`) calling `CRON_SECRET`-protected `POST /internal/schedules/**` endpoints
- **Hosting & CI**: **Vercel** (`Dockerfile.vercel` container function on Fluid Compute) + **GitHub Actions** (`.github/workflows/ci.yml`)

## Local Development (Only Java 25 Required)
```powershell
.\mvnw.cmd spring-boot:run
```
Open `http://localhost:8080`. Local `dev` mode uses an embedded H2 database (`./data/jobfinder`) and logs verification/alert email previews to `./data/mail-preview/` (and console).

### Demo Accounts (Seeded in `dev` profile only)
| Role | Email | Password |
| :--- | :--- | :--- |
| Job Seeker | `seeker@skillready.local` | `Seeker@1234` |
| Recruiter | `recruiter@skillready.local` | `Recruiter@1234` |
| Admin | `admin@skillready.local` | `Admin@1234` |

## Running Tests
```powershell
.\mvnw.cmd test
```

## Production Environment Variables (Vercel)
See [`.env.example`](.env.example) for all required variables (`SPRING_PROFILES_ACTIVE=prod`, Supabase `SPRING_DATASOURCE_*`, `APP_BASE_URL`, `APP_HMAC_SECRET`, `CRON_SECRET`, and SMTP credentials).
