from gen import *

d = D("02-deployment", 1060, 730,
      "TRAYECTORIA · DELIVERY", "Deployment topology",
      "One monorepo, two independently deployed apps. Config is baked in at build time.",
      "TrayectorIA · github.com/leandro-mc/trayectoria",
      "icons: devicon / gilbarbara-logos / Lucide",
      legend=[("", "runtime request"), ("n", "service link"), ("n dash", "deploy-time")])

d.group("gk", 640, 130, 180, 210, "Vercel", icon="vercel", icon_cls="plate")
d.group("gv", 470, 410, 350, 210, "Railway", icon="railway", icon_cls="gp")

d.node(100, 330, "Developer", "local · Compose", "devenv")
d.node(300, 330, "GitHub", "monorepo · main", "github")
d.node(730, 190, "Next.js 16", "frontend/ app", "nextjs")
d.node(930, 190, "Visitor", "any browser", "user")
d.node(560, 470, "Docker build", "multi-stage · JRE 21", "docker")
d.node(730, 470, "Spring Boot 3.5", "backend/ · REST API", "springboot")
d.node(920, 470, "PostgreSQL 16", "Flyway on startup", "postgresql")

# deploy-time (dashed)
d.edge("M134 360 H262", kind="n", dash=True); d.label(198, 352, "git push")
d.edge("M334 360 H440 V220 H692", kind="n", dash=True); d.label(566, 212, "deploy · frontend/")
d.edge("M440 360 V500 H522", kind="n", dash=True); d.label(430, 470, "deploy · backend/", anchor="end")
d.edge("M594 500 H692", kind="n", dash=True); d.label(643, 492, "image")
# runtime
d.edge("M896 220 H770"); d.label(833, 212, "HTTPS", accent=True)
d.edge("M730 296 V464"); d.label(742, 390, "REST · JWT", accent=True, anchor="start")
d.edge("M764 500 H886"); d.label(825, 492, "JDBC", accent=True)

d.raw('<div class="note" style="left:838px; top:336px; width:200px;">'
      '<b>Build-time flags</b><br>NEXT_PUBLIC_API_URL<br>NEXT_PUBLIC_DEMO_MODE=true<br>→ in-browser mock, no backend</div>')
d.raw('<div class="note" style="left:470px; top:632px; width:560px;">'
      '<b>Railway</b> healthcheck /api/actuator/health · restart on failure ×3</div>')
print(d.write())
