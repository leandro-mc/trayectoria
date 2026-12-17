# Architecture diagrams

The PNGs in the parent folder are generated, not drawn by hand, so they can follow the code.
They use the [stack-diagram](https://github.com/caru-ini/stack-diagram) skill (engineering-paper style, real brand logos),
plus a tiny layer on top of its template: `gen.py` for placement helpers and an in-canvas title/legend.

| File | What it shows |
|---|---|
| `01-system-architecture` | Users, Vercel, Railway, PostgreSQL, AI providers, Cloudinary |
| `02-deployment` | GitHub monorepo → Vercel (`frontend/`) and Railway (`backend/` Dockerfile) |
| `03-local-environment` | `docker compose up`: db, backend, frontend and the two seed jobs |
| `04-backend-architecture` | `web/` → `application/` (use cases, output ports) → `infrastructure/` |
| `05-frontend-architecture` | Feature modules, data flow and the demo-mode Axios adapter |
| `06-auth-flow` | Login, route guard, Bearer JWT, 401 → refresh → retry |
| `07-ai-flow` | CV generation and mock interviews behind `AiGenerationPort` |
| `08-data-model` | The 20 tables created by Flyway V1–V3 |
| `09-ci-cd-pipeline` | The GitHub Actions workflows (dev and main only) and how deploys relate to them |

Each diagram exists as light and dark (`*-dark.png`); the README picks one with `prefers-color-scheme`.

## Regenerate

```bash
npx skills add caru-ini/stack-diagram          # installs the skill into ./.agents/skills
pip install playwright && python3 -m playwright install chromium
bash docs/architecture/src/build.sh            # all diagrams
```

`STACK_DIAGRAM_SKILL` can point to the skill if it lives elsewhere. To change a diagram, edit its `dNN.py`
(coordinates follow the skill's `references/geometry.md`) and rebuild.

## Keep them honest

They describe what the repository contains today: there is no payment flow, so none is drawn, and deploys come from the Vercel and Railway Git integrations, not from Actions.
When the stack changes (a workflow is added, a table is created), update the matching `dNN.py` in the same PR.

Logos are trademarks of their owners (sources: devicon, gilbarbara/logos, Lucide).
