from gen import *

d = D("03-local-environment", 1060, 650,
      "TRAYECTORIA · DEVELOPER EXPERIENCE", "Local environment",
      "docker compose up --build: the whole stack plus demo data, nothing else to install.",
      "TrayectorIA · github.com/leandro-mc/trayectoria",
      "icons: devicon / Lucide",
      legend=[("", "runtime request"), ("n", "service link"), ("n dash", "one-shot job")])

d.group("gb", 100, 140, 740, 410, "Docker Compose", icon="docker", sub="project: trayectoria")

d.node(190, 200, "PostgreSQL 16", "postgres:16-alpine", "postgresql")
d.node(470, 200, "Spring Boot 3.5", ":8080 · /api", "springboot")
d.node(750, 200, "Next.js 16", ":3000", "nextjs")
d.node(960, 200, "Browser", "localhost", "browser")
d.node(440, 400, "seed", "node:22 · REST", "seed")
d.node(190, 400, "seed-ai", "psql · AI demo data", "cv")

d.edge("M926 230 H784"); d.label(886, 222, ":3000", accent=True)
d.edge("M960 306 V345 H520 V312"); d.label(740, 337, "API calls · :8080", accent=True)
d.edge("M436 230 H228", kind="n"); d.label(332, 222, "JDBC")
d.edge("M440 394 V312", kind="n", dash=True); d.label(450, 355, "REST", anchor="start")
d.edge("M190 394 V312", kind="n", dash=True); d.label(200, 355, "psql", anchor="start")
d.edge("M406 430 H224", kind="n", dash=True); d.label(315, 422, "after seed")

d.raw('<div class="note" style="left:100px; top:566px; width:760px;">'
      '<b>Startup order</b> (healthchecks) db → backend → frontend and seed → seed-ai<br>'
      '<b>Demo data</b> 3 candidates · 3 companies · offers · applications · pre-written AI content (no AI key needed)</div>')
print(d.write())
