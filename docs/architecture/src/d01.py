from gen import *

d = D("01-system-architecture", 1060, 700,
      "TRAYECTORIA · ARCHITECTURE", "System architecture",
      "Two roles, one stateless REST API and a switchable AI provider.",
      "TrayectorIA · github.com/leandro-mc/trayectoria",
      "icons: devicon / gilbarbara-logos / Lucide",
      legend=[("", "request path"), ("n", "integration"), ("n dash", "optional")])

# groups ---------------------------------------------------------------
d.group("gk", 280, 190, 180, 210, "Vercel", icon="vercel", icon_cls="plate")
d.group("gv", 550, 190, 180, 210, "Railway", icon="railway", icon_cls="gp")
d.group("ga", 470, 430, 380, 210, "AI providers")

# nodes ----------------------------------------------------------------
d.node(110, 175, "Candidate", "web · mobile browser", "user")
d.node(110, 325, "Company", "web · mobile browser", "company")
d.node(370, 250, "Next.js 16", "React 19 · Tailwind", "nextjs")
d.node(640, 250, "Spring Boot 3.5", "Kotlin · Java 21", "springboot")
d.node(910, 250, "PostgreSQL 16", "Flyway migrations", "postgresql")
d.node(600, 490, "OpenAI", "default · Spring AI", "openai")
d.node(760, 490, "Google Gemini", "AI_PROVIDER=gemini", "gemini")
d.node(910, 490, "Cloudinary", "optional · else DB", "cloudinary")

# edges ----------------------------------------------------------------
d.edge("M144 205 H240 V280 H332")
d.edge("M144 355 H240 V283", arrow=False)
d.label(192, 197, "HTTPS", accent=True)
d.edge("M404 280 H606"); d.label(505, 272, "REST · JWT", accent=True)
d.edge("M674 280 H876"); d.label(775, 272, "JDBC · JPA", accent=True)
d.edge("M640 356 V415 H600 V484", kind="n")
d.edge("M640 415 H760 V484", kind="n")
d.edge("M670 356 V378 H910 V484", kind="n", dash=True)
d.label(920, 432, "REST", anchor="start")

print(d.write())
