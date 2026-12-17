# TrayectorIA

> Leer en español: [README.es.md](README.es.md)

**AI-powered job networking platform** that connects candidates with companies. Candidates build a profile, get an AI-generated CV tailored to a job offer and practice mock interviews; companies publish offers and manage applications.

This monorepo contains both halves of the project, with the full commit history of each one preserved:

| Folder | What it is | Stack |
|---|---|---|
| [`backend/`](backend) | REST API, security, AI integration and persistence | Kotlin, Java 21, Spring Boot 3.5, Spring AI, PostgreSQL, Gradle |
| [`frontend/`](frontend) | Web client for candidates and companies | Next.js 16, React 19, TypeScript, Tailwind CSS 4, shadcn/ui |

## Screenshots

The app running locally with its sample data (the interface is in Spanish; people and companies are fictional).

<img src="docs/screenshots/job-search.png" alt="Job search with the list of offers beside the selected one">
<p align="center"><sub><b>Job search</b>: filters, list and detail side by side.</sub></p>

<table>
  <tr>
    <td width="50%" valign="top"><img src="docs/screenshots/candidate-dashboard.png" alt="Candidate dashboard with totals and charts"><br><sub><b>Candidate dashboard</b>: application status, weekly activity and most requested skills.</sub></td>
    <td width="50%" valign="top"><img src="docs/screenshots/company-dashboard.png" alt="Company dashboard with totals and charts"><br><sub><b>Company dashboard</b>: applications received and offers with most applicants.</sub></td>
  </tr>
  <tr>
    <td width="50%" valign="top"><img src="docs/screenshots/ai-resume.png" alt="AI-generated CV tailored to a job offer"><br><sub><b>AI CV</b> tailored to a specific offer.</sub></td>
    <td width="50%" valign="top"><img src="docs/screenshots/ai-interview.png" alt="Chat of a mock interview"><br><sub><b>AI mock interview</b>, chat style.</sub></td>
  </tr>
  <tr>
    <td width="50%" valign="top"><img src="docs/screenshots/candidate-profile.png" alt="Candidate profile as seen by a company"><br><sub><b>Candidate profile</b>, as a company sees it.</sub></td>
    <td width="50%" valign="top"><img src="docs/screenshots/dark-mode.png" alt="Full-screen job offer in dark mode"><br><sub><b>Full-screen offer</b> in dark mode.</sub></td>
  </tr>
</table>

<img src="docs/screenshots/mobile.png" alt="Three phone screens: dashboard, job list and job detail">
<p align="center"><sub><b>Responsive</b>: the same app on a phone.</sub></p>

## Features

**Candidates**
- Public job catalog with search, registration and login
- Profile with experience, education, skills and languages
- Applications with status tracking and saved offers
- **AI-generated CV** tailored to a specific offer
- **AI mock interviews**, chat-style, driven by the instructions of the job offer

**Companies**
- Dashboard with company stats
- Create and edit job offers
- Review applications and update their status

**Platform**
- Two roles (candidate / company) with JWT authentication, refresh tokens and role-based route protection
- Light / dark theme
- Voice interviews: planned (the API only exposes a feature flag for now)

## Highlights

- **Use-case oriented backend:** one class per use case in `application/`, AI behind an output port, JPA and security in `infrastructure/`, controllers and MapStruct mappers in `web/`.
- **Database migrations with Flyway** and integration tests with **JUnit 5 + Testcontainers**.
- **Pluggable AI provider:** CV generation and interview simulation sit behind a port, with two interchangeable implementations: **OpenAI** (via Spring AI, the default) and **Google Gemini**. Switch with a single setting, `AI_PROVIDER=openai|gemini`.
- **Frontend organised by feature:** each domain module (auth, candidate, company, jobs, applications, ai…) owns its `api/`, `components/`, `hooks/` and `schemas/`. Data flow: component → custom hook (TanStack Query) → API function → Axios client → backend.
- Forms validated with React Hook Form + Zod; server state with TanStack Query; client state with Zustand.
- Interactive API documentation with SpringDoc / Swagger UI, plus Docker and Railway deploy configuration.

## Architecture

```
┌──────────────────────┐   HTTPS / JSON (JWT)   ┌────────────────────────────┐     ┌────────────┐
│  frontend (Next.js)  │ ─────────────────────▶ │  backend (Spring Boot)     │ ──▶ │ PostgreSQL │
│  :3000               │ ◀───────────────────── │  REST API · :8080/api      │ ◀── │   :5434    │
└──────────────────────┘                        └─────────────┬──────────────┘     └────────────┘
                                                              │
                                                              ▼
                                                        OpenAI or Gemini API (CV + interviews)
```

## Run with Docker (recommended)

The only requirement is **Docker** (with Compose). No JDK, Gradle or Node needed.

```bash
git clone https://github.com/leandro-mc/trayectoria.git
cd trayectoria
docker compose up --build
```

Then open **http://localhost:3000**. The first build downloads dependencies and takes a few minutes. On the first start two one-shot services load fictional demo data (companies, candidates with full profiles, job offers, applications in every status, saved offers, and pre-written AI content), so every screen has something to show right away.

**Demo accounts** (password for all of them: `Demo1234!`)

| Role | Email | What you'll see |
|---|---|---|
| Candidate | `sofia@demo.trayectoria.dev` | Full profile, 4 applications, saved offers, tailored CVs and 2 mock interviews |
| Candidate | `mateo@demo.trayectoria.dev` | Backend junior profile, 3 applications, a tailored CV |
| Candidate | `camila@demo.trayectoria.dev` | QA / data profile, 3 applications |
| Company | `nimbus@demo.trayectoria.dev` | 4 offers (one in draft), applicants to review |
| Company | `verde@demo.trayectoria.dev` | 3 offers, applicants in different statuses |
| Company | `cordillera@demo.trayectoria.dev` | 3 offers (one closed) |

| Service | URL |
|---|---|
| Web app | http://localhost:3000 |
| API | http://localhost:8080/api |
| Swagger UI | http://localhost:8080/api/swagger-ui/index.html |
| PostgreSQL | `localhost:5434` (`trayectoria` / `trayectoria`) |

**AI features:** everything works without an AI key, and the demo CVs and interviews are already loaded. To generate new CVs or run new mock interviews, copy [`.env.example`](.env.example) to `.env` and pick a provider:

```bash
# OpenAI (default)
OPENAI_API_KEY=sk-...

# or Google Gemini (free key at https://aistudio.google.com/apikey)
AI_PROVIDER=gemini
GEMINI_API_KEY=...
```

Then `docker compose up -d` again. The model can be changed with `OPENAI_MODEL` / `GEMINI_MODEL`.

**Photos and logos:** they work with no setup, stored in the database. To use [Cloudinary](https://cloudinary.com) instead, fill in `CLOUDINARY_CLOUD_NAME`, `CLOUDINARY_API_KEY` and `CLOUDINARY_API_SECRET` in `.env`.

Useful commands:

```bash
docker compose up --build -d      # run in the background
docker compose logs -f backend    # follow the API logs
docker compose down               # stop (data is kept in a volume)
docker compose down -v            # stop and wipe the database; demo data is reloaded on the next up
```

Ports, DB credentials, the JWT secret and `SEED_DEMO_DATA=false` (start with an empty database) are configured in `.env`. The seed is idempotent and can also be run by hand against any running instance: `node seed/seed.mjs` (API) and `psql -f seed/ai-demo.sql` (AI content).

## Run without Docker

Requirements: JDK 21, Docker (for PostgreSQL only) and Node.js 20+. An API key for OpenAI or Gemini is needed for the AI features (`AI_PROVIDER`).

```bash
git clone https://github.com/leandro-mc/trayectoria.git
cd trayectoria

# 1. Backend  (API on http://localhost:8080/api, Swagger UI at /api/swagger-ui/index.html)
cd backend
cp .env.example .env          # DB, JWT secret, AI provider + key
docker compose up -d          # PostgreSQL only
./gradlew bootRun

# 2. Frontend (new terminal, app on http://localhost:3000)
cd frontend
cp .env.example .env          # NEXT_PUBLIC_API_URL=http://localhost:8080/api
npm install
npm run dev
```

More details in each project's README: [backend](backend/README.md) · [frontend](frontend/README.md).

## Quality and testing

[![CI](https://github.com/leandro-mc/trayectoria/actions/workflows/ci.yml/badge.svg)](https://github.com/leandro-mc/trayectoria/actions/workflows/ci.yml)

The backend has unit tests (no database, no network) and integration tests with **JUnit 5 + Testcontainers** (a real PostgreSQL in a container, so **Docker must be running**). The tests never call a real AI provider.

```bash
cd backend
./gradlew test      # tests only
./gradlew build     # compile and run the tests
```

The HTML report is written to `backend/build/reports/tests/test/index.html`. On GitHub, the [`CI`](.github/workflows/ci.yml) workflow runs `./gradlew build` on every push and pull request touching `backend/`, and uploads the test reports as an artifact.

Quality documentation (in Spanish; inspired by IEC 62304 / ISO 14971 practices, applied lightly to a personal project, and not a claim of regulatory compliance): [requirements](docs/requisitos/ESPECIFICACION_REQUISITOS.md), [traceability matrix](docs/trazabilidad/MATRIZ_TRAZABILIDAD.md), [risk analysis](docs/riesgos/ANALISIS_RIESGOS.md), [test plan](docs/testing/PLAN_DE_PRUEBAS.md), [test report](docs/testing/INFORME_DE_PRUEBAS.md) and [findings](docs/testing/hallazgos.md). Consistency between requirements, tests and the matrix is checked with `python3 scripts/check_traceability.py`.

## Repository notes

This repository was built by merging the former `trayectoria-backend` and `trayectoria-web` repositories (rewritten into `backend/` and `frontend/`) so the history of both is kept: `git log -- backend` and `git log -- frontend` show each project's own commits. The former side branches (already merged) are preserved as `backend/develop` and `frontend/develop`.

## License

[MIT](backend/LICENSE)
