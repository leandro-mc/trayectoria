from gen import *

d = D("06-auth-flow", 1100, 930,
      "TRAYECTORIA · SECURITY", "Authentication & authorization",
      "Stateless JWT. Roles are enforced twice: at the Next.js edge and in Spring Security.",
      "TrayectorIA · github.com/leandro-mc/trayectoria",
      "icons: devicon / Lucide",
      legend=[("", "request"), ("n dash", "response")])

X = dict(b=240, p=470, s=720, g=980)
for k, (nm, role, ic) in {"b": ("Browser", "React · Zustand", "browser"), "p": ("proxy.ts", "Next.js route guard", "shield"),
                          "s": ("Spring Boot", "Security · use cases", "springboot"), "g": ("PostgreSQL", "users · roles", "postgresql")}.items():
    d.node(X[k], 120, nm, role, ic)
    d.ll(f"M{X[k]} 232 V890")

def msg(y, a, b, text, resp=False, lx=None):
    d.edge(f"M{X[a] + (6 if X[b] > X[a] else -6)} {y} H{X[b] + (-6 if X[b] > X[a] else 6)}", kind="n" if resp else "e", dash=resp)
    d.label(lx if lx else (X[a] + X[b]) // 2, y - 8, text, accent=not resp)

def phase(y, text, sep=True):
    if sep: d.ll(f"M36 {y-14} H1064")
    d.raw(f'<div class="phase" style="top:{y}px">{esc(text)}</div>')

phase(262, "1 · login", sep=False)
msg(292, "b", "s", "POST /auth/login", lx=580)
msg(332, "s", "g", "load user · BCrypt check", resp=False, lx=850)
msg(372, "s", "b", "access + refresh JWT · role", resp=True, lx=580)
d.pill(256, 392, "access → sessionStorage · refresh → localStorage · UI cookie for the guard")

phase(450, "2 · route guard")
msg(480, "b", "p", "GET /dashboard · cookie", lx=355)
msg(520, "p", "b", "allow · or redirect by role", resp=True, lx=355)

phase(580, "3 · api call")
msg(610, "b", "s", "GET /api/v1/… · Bearer JWT", lx=480)
d.pill(736, 628, "JwtAuthenticationFilter → role rules")
msg(668, "s", "b", "200 · or 403 for the wrong role", resp=True, lx=480)

phase(728, "4 · expired token")
msg(758, "s", "b", "401", resp=True, lx=480)
d.pill(256, 774, "interceptor queues concurrent requests (one refresh only)")
msg(818, "b", "s", "POST /auth/refresh", lx=480)
msg(858, "s", "b", "new access + refresh pair → retry the original request", resp=True, lx=480)
d.pill(736, 876, "refresh fails → logout → /login")
print(d.write())
