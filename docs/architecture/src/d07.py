from gen import *

d = D("07-ai-flow", 1060, 840,
      "TRAYECTORIA · AI", "AI features",
      "CV tailoring and mock interviews share one port. The provider is a startup setting.",
      "TrayectorIA · github.com/leandro-mc/trayectoria",
      "icons: devicon / gilbarbara-logos / Lucide",
      legend=[("", "request path"), ("n", "use case → port / data")])

d.group("ga", 200, 110, 180, 630, "use cases · ai/")
d.group("gg", 670, 250, 180, 350, "infrastructure/ai")

d.node(90, 350, "Candidate", "browser", "user")
d.node(290, 170, "Generate CV", "profile + offer", "cv")
d.node(290, 310, "Start interview", "SYSTEM + greeting", "chat")
d.node(290, 450, "Send message", "history · 8 turns", "chat")
d.node(290, 590, "Complete", "feedback as JSON", "chat")
d.node(540, 380, "AiGenerationPort", "text · JSON mode", "plug")
d.node(540, 600, "PostgreSQL", "CV JSONB · chats", "postgresql")
d.node(760, 310, "SpringAiProvider", "OpenAI · default", "cpu")
d.node(760, 450, "GeminiProvider", "RestClient · JSON", "cpu")
d.node(960, 310, "OpenAI", "gpt-4o-mini", "openai")
d.node(960, 450, "Google Gemini", "gemini-2.5-flash", "gemini")

# candidate bus
d.edge("M124 380 H160", arrow=False)
d.edge("M160 200 V620", arrow=False)
for y in (200, 340, 480, 620):
    d.edge(f"M160 {y} H256")
    d.edge(f"M324 {y} H430", kind="n", arrow=False)
d.edge("M430 200 V630", kind="n", arrow=False)
d.edge("M430 410 H506", kind="n")
d.edge("M430 630 H506", kind="n")
# port -> providers
d.edge("M574 410 H640", kind="n", arrow=False)
d.edge("M640 340 V480", kind="n", arrow=False)
d.edge("M640 340 H726", kind="n"); d.edge("M640 480 H726", kind="n")
d.edge("M794 340 H926", kind="n"); d.edge("M794 480 H926", kind="n")

d.raw('<div class="note" style="left:36px; top:758px; width:1000px;">'
      '<b>Selection</b> AI_PROVIDER=openai|gemini · prompts in infrastructure/ai/prompts · model output parsed into typed content (CV, interview feedback)<br>'
      '<b>Interview</b> the offer\'s instructions seed a SYSTEM message; after 8 candidate answers the model is told to close</div>')
print(d.write())
