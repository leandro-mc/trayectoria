from gen import *

d = D("09-ci-cd-pipeline", 1150, 760,
      "TRAYECTORIA · AUTOMATION", "CI/CD pipeline",
      "Lean GitHub Actions on dev and main. Deploys follow the platforms' Git integrations.",
      "TrayectorIA · github.com/leandro-mc/trayectoria",
      "icons: devicon / Lucide",
      legend=[("", "runs on push / pull request"), ("n", "job order"), ("n dash", "deploy · Git integration")])

d.group("gg", 60, 270, 180, 210, "Backend CI")
d.group("gb", 280, 270, 180, 350, "Frontend CI")
d.group("ga", 500, 270, 180, 350, "Compose smoke test")
d.group("gk", 720, 270, 180, 210, "Vercel", icon="vercel", icon_cls="plate")
d.group("gv", 930, 270, 180, 210, "Railway", icon="railway", icon_cls="gp")

d.node(400, 110, "Developer", "branch · PR", "devenv")
d.node(590, 110, "GitHub", "dev · main only", "github")
d.node(150, 330, "Build + test", "Gradle · JUnit 5", "gradle")
d.node(370, 330, "Lint + types", "ESLint · tsc", "typescript")
d.node(370, 470, "Build ×2", "API · demo bundles", "nextjs")
d.node(590, 330, "Compose up", "full stack up", "docker")
d.node(590, 470, "Smoke checks", "health · login · UI", "heartpulse")
d.node(810, 330, "Next.js app", "frontend/ build", "nextjs")
d.node(1020, 330, "Spring Boot", "Dockerfile image", "springboot")

d.edge("M434 140 H556"); d.label(495, 132, "push · PR", accent=True)
d.edge("M590 216 V240", arrow=False)
for x, dash in ((150, False), (370, False), (590, False), (810, True), (1020, True)):
    d.edge(f"M590 240 H{x} V324", kind="e" if not dash else "n", dash=dash)
for x in (370, 590):
    d.edge(f"M{x} 436 V464", kind="n")

d.pill(590, 632, "main only", accent=True, anchor="center")
d.raw('<div class="note" style="left:720px; top:500px; width:390px;">'
      '<b>Deploys</b> come from each platform\'s Git integration on push to main; CI reports its status on the commit.</div>')
d.raw('<div class="note" style="left:60px; top:662px; width:1040px;">'
      '<b>Cost</b> path filters per folder · a newer push cancels the running job · drafts skipped · the smoke test (it builds every image) runs only for main<br>'
      '<b>Checks</b> Testcontainers PostgreSQL · production bundle has no demo code, demo bundle has it · seed jobs exit 0 · demo login works</div>')
print(d.write())
