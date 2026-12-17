from gen import *

d = D("04-backend-architecture", 1100, 770,
      "TRAYECTORIA · BACKEND", "Backend architecture",
      "One class per use case. External services sit behind output ports.",
      "TrayectorIA · github.com/leandro-mc/trayectoria",
      "icons: devicon / Lucide",
      legend=[("", "request path"), ("n", "port → adapter → external")])

d.group("gb", 320, 120, 180, 370, "web/")
d.group("ga", 530, 120, 180, 370, "application/")
d.group("gg", 740, 120, 180, 530, "infrastructure/")

# row A: request path
d.node(70, 190, "Next.js client", "Axios · Bearer JWT", "nextjs")
d.node(220, 190, "Spring Security", "JWT filter · roles", "shield")
d.node(410, 190, "Controllers", "REST · /api/v1", "api")
d.node(620, 190, "Use cases", "@Service · Kotlin", "kotlin")
d.node(830, 190, "Repositories", "Spring Data JPA", "hibernate")
d.node(1010, 190, "PostgreSQL", "Flyway migrations", "postgresql")
# row B
d.node(410, 350, "DTOs + Mappers", "MapStruct", "brackets")
d.node(620, 350, "Output ports", "AI · images · voice", "plug")
d.node(830, 350, "AI providers", "SpringAi · Gemini", "cpu")
d.node(1010, 350, "OpenAI / Gemini", "LLM APIs", ["openai", "gemini"])
# row C
d.node(830, 510, "Image storage", "Cloudinary · DB", "harddrive")
d.node(1010, 510, "Cloudinary", "else PostgreSQL", "cloudinary")

d.edge("M104 220 H186"); d.label(145, 212, "JWT", accent=True)
d.edge("M254 220 H376")
d.edge("M444 220 H586")
d.edge("M654 220 H796")
d.edge("M864 220 H976")
d.edge("M410 296 V344", kind="n"); d.label(420, 326, "map", anchor="start")
d.edge("M620 296 V344", kind="n")
d.edge("M654 380 H796", kind="n")
d.edge("M654 380 H725 V540 H796", kind="n")
d.edge("M864 380 H976", kind="n")
d.edge("M864 540 H976", kind="n")

d.raw('<div class="note" style="left:36px; top:672px; width:1030px;">'
      '<b>Ports</b> isolate what can change (LLM provider, image storage, voice); persistence goes through Spring Data repositories.<br>'
      '<b>Cross-cutting</b> GlobalExceptionHandler · Springdoc OpenAPI · Actuator health · integration tests with Testcontainers</div>')
print(d.write())
