from gen import *

d = D("05-frontend-architecture", 1100, 700,
      "TRAYECTORIA · FRONTEND", "Frontend architecture",
      "Feature modules, one data-flow path, and an Axios adapter that swaps the network for a demo.",
      "TrayectorIA · github.com/leandro-mc/trayectoria",
      "icons: devicon / gilbarbara-logos / Lucide",
      legend=[("", "request path"), ("n dash", "demo mode only (NEXT_PUBLIC_DEMO_MODE=true)")])

d.group("gb", 350, 130, 520, 210, "features/<domain>/")
d.group("gk-n", 180, 360, 690, 210, "src/demo", sub="mock API · no backend · not in production bundle")

d.node(100, 190, "proxy.ts", "route guard · roles", "shield")
d.node(270, 190, "App Router", "route groups", "nextjs")
d.node(440, 190, "Components", "RHF · Zod · shadcn", "react")
d.node(610, 190, "Hooks", "TanStack Query", "reactquery")
d.node(780, 190, "API functions", "features/*/api", "typescript")
d.node(950, 190, "Axios client", "token · 401 refresh", "axios", tile="wide")
d.node(950, 420, "Spring Boot API", "demo mode off", "springboot")
d.node(780, 420, "Demo adapter", "axios adapter", "mock")
d.node(610, 420, "Router + handlers", "role rules as API", "route")
d.node(440, 420, "In-memory DB", "typed fixtures", "db")
d.node(270, 420, "sessionStorage", "mirrored · per tab", "box")

for a, b in [(134, 236), (304, 406), (474, 576), (644, 746), (814, 916)]:
    d.edge(f"M{a} 220 H{b}")
d.edge("M950 296 V414"); d.label(962, 360, "demo off", anchor="start")
d.edge("M900 296 V352 H780 V414", kind="n", dash=True); d.label(840, 344, "demo on")
d.edge("M746 450 H648", kind="n", dash=True)
d.edge("M576 450 H478", kind="n", dash=True)
d.edge("M406 450 H308", kind="n", dash=True, start=True)

d.raw('<div class="note" style="left:36px; top:592px; width:1030px;">'
      '<b>Server state</b> TanStack Query · <b>Client state</b> Zustand (auth, nav, ui) · <b>Forms</b> React Hook Form + Zod · <b>UI</b> Tailwind 4 + shadcn/ui (Radix)<br>'
      '<b>Demo</b> fake latency 150–400 ms · simulated AI (no external calls) · per-tab data, reset from the Demo tag</div>')
print(d.write())
