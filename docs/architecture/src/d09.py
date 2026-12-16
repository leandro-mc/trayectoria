from gen import *

d = D("09-ci-cd-pipeline", 1150, 880,
      "TRAYECTORIA · AUTOMATION", "CI/CD pipeline",
      "Three GitHub Actions workflows verify every push and pull request. Deploys follow the platforms' Git integrations.",
      "TrayectorIA · github.com/leandro-mc/trayectoria",
      "icons: devicon / Lucide",
      legend=[("", "runs on push / pull request"), ("n", "job order (needs)"), ("n dash", "deploy · Git integration")])

d.group("gg", 60, 270, 180, 350, "Backend CI")
d.group("gb", 280, 270, 180, 490, "Frontend CI")
d.group("ga", 500, 270, 180, 350, "Compose smoke test")
d.group("gk", 720, 270, 180, 210, "Vercel", icon="vercel", icon_cls="plate")
d.group("gv", 930, 270, 180, 210, "Railway", icon="railway", icon_cls="gp")

d.node(400, 110, "Developer", "branch · PR", "devenv")
d.node(590, 110, "GitHub", "push · pull request", "github")
# backend
d.node(150, 330, "Build + test", "Gradle · JUnit 5", "gradle")
d.node(150, 470, "Docker image", "build, no push", "docker")
# frontend
d.node(370, 330, "Lint + types", "ESLint · tsc", "typescript")
d.node(370, 470, "Build ×2", "API · demo bundles", "nextjs")
d.node(370, 610, "Docker image", "build, no push", "docker")
# compose smoke
d.node(590, 330, "Compose up", "full stack up", "docker")
d.node(590, 470, "Smoke checks", "health · login · UI", "heartpulse")
# deploy
d.node(810, 330, "Next.js app", "frontend/ build", "nextjs")
d.node(1020, 330, "Spring Boot", "Dockerfile image", "springboot")

d.edge("M434 140 H556"); d.label(495, 132, "git push", accent=True)
d.edge("M590 216 V240", arrow=False)
for x, dash in ((150, False), (370, False), (590, False), (810, True), (1020, True)):
    d.edge(f"M{590 if x != 590 else 590} 240 H{x} V324", kind="e" if not dash else "n", dash=dash, arrow=True)
for x, ys in ((150, [(436, 464)]), (370, [(436, 464), (576, 604)]), (590, [(436, 464)])):
    for a, b in ys: d.edge(f"M{x} {a} V{b}", kind="n")

d.raw('<div class="note" style="left:720px; top:500px; width:390px;">'
      '<b>Deploys</b> come from each platform\'s Git integration on push to main; CI reports its status on the commit.</div>')
d.raw('<div class="note" style="left:60px; top:790px; width:1040px;">'
      '<b>Triggers</b> path filters per folder · a newer push cancels the running job · Docker jobs run only after tests / lint pass<br>'
      '<b>Checks</b> Testcontainers PostgreSQL · production bundle has no demo code, demo bundle has it · seed jobs exit 0 · demo login works</div>')
print(d.write())
