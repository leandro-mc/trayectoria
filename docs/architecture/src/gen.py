"""Small generator on top of the stack-diagram skill template.

It reuses the skill's CSS (tokens, tiles, groups, edges) verbatim and follows
references/geometry.md for anchoring. Only extras: in-canvas title/legend (so the
PNG is self-explanatory) and a few palette classes for per-vendor groups.
"""
import os, re, pathlib, html

# Where `npx skills add caru-ini/stack-diagram` put the skill (see build.sh)
SKILL = pathlib.Path(os.environ.get("STACK_DIAGRAM_SKILL", "../../../../.agents/skills/stack-diagram")).resolve()
_TPL = (SKILL / "assets/template.html").read_text()
_CSS = re.search(r"<style>(.*?)</style>", _TPL, re.S).group(1)

EXTRA_CSS = r"""
/* ---- extra group palettes (same token approach as the template) ---- */
:root {
  --color-g2:#8a63d2; --color-g2-soft:oklch(74% 0.11 295); --color-g2-ink:oklch(45% 0.16 295); --color-g2-tint:oklch(97% 0.014 295 / .55);
  --color-g3:oklch(62% 0.12 160); --color-g3-soft:oklch(76% 0.09 160); --color-g3-ink:oklch(42% 0.11 160); --color-g3-tint:oklch(97% 0.014 160 / .55);
  --color-g4:oklch(40% 0.02 258); --color-g4-soft:oklch(62% 0.015 258); --color-g4-ink:oklch(30% 0.02 258); --color-g4-tint:oklch(96% 0.004 258 / .6);
}
[data-theme="dark"] {
  --color-g2:oklch(70% 0.13 295); --color-g2-soft:oklch(55% 0.10 295); --color-g2-ink:oklch(80% 0.11 295); --color-g2-tint:oklch(27% 0.045 295 / .38);
  --color-g3:oklch(72% 0.12 160); --color-g3-soft:oklch(56% 0.09 160); --color-g3-ink:oklch(80% 0.10 160); --color-g3-tint:oklch(27% 0.035 160 / .38);
  --color-g4:oklch(78% 0.01 258); --color-g4-soft:oklch(58% 0.012 258); --color-g4-ink:oklch(86% 0.01 258); --color-g4-tint:oklch(26% 0.01 258 / .5);
}
.group.gv  { border:1.5px solid var(--color-g2); background: var(--color-g2-tint); }
.group.gv-n{ border:1.5px dashed var(--color-g2-soft); }
.group.gg  { border:1.5px solid var(--color-g3); background: var(--color-g3-tint); }
.group.gg-n{ border:1.5px dashed var(--color-g3-soft); }
.group.gk  { border:1.5px solid var(--color-g4-soft); background: var(--color-g4-tint); }
.group.gk-n{ border:1.5px dashed var(--color-g4-soft); }
.group.gb-n{ border:1.5px dashed var(--color-accent-soft); }
.group.gv > .g-label, .group.gv-n > .g-label { color: var(--color-g2-ink); }
.group.gg > .g-label, .group.gg-n > .g-label { color: var(--color-g3-ink); }
.group.gk > .g-label, .group.gk-n > .g-label { color: var(--color-g4-ink); }
.group.gb-n > .g-label { color: var(--color-accent); }
.g-label img.gp { background: var(--color-graphite); border-radius:3px; padding:2px; width:18px; height:18px; }
.g-label .sub { font-family: var(--font-mono); font-weight:400; font-size:10px; color: var(--color-muted); letter-spacing:.04em; margin-left:2px; }
/* ---- in-canvas title + legend so the exported PNG stands alone ---- */
.hdr { position:absolute; left:36px; top:26px; right:36px; display:flex; justify-content:space-between; align-items:flex-end; gap:24px; }
.hdr .kicker { margin-bottom:6px; }
.hdr h1 { font-size:26px; }
.hdr .lede { max-width:360px; text-align:right; }
.lgd { position:absolute; left:36px; bottom:18px; display:flex; gap:24px; align-items:center; flex-wrap:wrap;
  font-family: var(--font-mono); font-size:10px; color: var(--color-muted); letter-spacing:.04em; }
.lgd .sw { display:inline-block; width:30px; vertical-align:middle; margin-right:6px; border-top:1.6px solid var(--color-accent); }
.lgd .sw.n { border-color: var(--color-neutral); border-top-width:1.4px; }
.lgd .sw.dash { border-top-style:dashed; }
.note { position:absolute; font-family: var(--font-mono); font-size:10px; color: var(--color-muted); letter-spacing:.04em; line-height:1.55; }
.note b { color: var(--color-ink-2); font-weight:600; }
.tile.duo { display:flex; align-items:center; justify-content:center; gap:3px; }
.tile.duo img { width:22px; height:22px; }
.er-svg { position:absolute; }
:root { --er-card:#fff; --er-gk:oklch(91% 0.012 258); --er-gb:oklch(91% 0.045 256); --er-ga:oklch(92% 0.055 55); --er-gv:oklch(91% 0.045 295); --er-gg:oklch(91% 0.05 160); }
[data-theme="dark"] { --er-card:oklch(22% 0.014 255); --er-gk:oklch(36% 0.02 258); --er-gb:oklch(36% 0.08 256); --er-ga:oklch(38% 0.07 55); --er-gv:oklch(36% 0.08 295); --er-gg:oklch(34% 0.06 160); }
.tbl { position:absolute; background:var(--er-card); border:1px solid var(--color-rule-2); border-radius:6px; overflow:hidden; padding-bottom:6px;
  font-family: var(--font-mono); font-size:10px; box-shadow: 0 1px 2px oklch(24% 0.02 258 / 0.05); }
.tbl .th { height:26px; line-height:26px; padding:0 10px; font-family: var(--font-display); font-weight:600; font-size:12px; color: var(--color-ink); border-bottom:1px solid var(--color-rule-2); }
.tbl .tr { height:17px; line-height:17px; padding:0 10px; display:flex; gap:8px; color: var(--color-ink-2); white-space:nowrap; }
.tbl .k { width:34px; flex:none; color: var(--color-accent); font-size:9px; letter-spacing:.02em; }
.chips { position:absolute; right:36px; bottom:18px; display:flex; gap:14px; font-family: var(--font-mono); font-size:10px; color: var(--color-muted); letter-spacing:.04em; }
.chips span { display:inline-flex; align-items:center; gap:6px; }
.chips i { width:12px; height:12px; border-radius:3px; border:1px solid var(--color-rule-2); display:inline-block; }
.ll { stroke: var(--color-rule-2); stroke-width:1.2; fill:none; stroke-dasharray:3 5; }
.phase { position:absolute; left:36px; font-family: var(--font-mono); font-size:10px; letter-spacing:.06em; color: var(--color-accent); text-transform:uppercase; }
.pill { position:absolute; font-family: var(--font-mono); font-size:10px; letter-spacing:.04em; color: var(--color-neutral);
  background: var(--color-paper); border:1px solid var(--color-rule-2); border-radius:999px; padding:3px 10px; white-space:nowrap; }
.pill.a { color: var(--color-accent); border-color: var(--color-accent-soft); }
"""

DEFS = ('<defs>'
        '<marker id="ar" viewBox="0 0 10 10" refX="8" refY="5" markerWidth="6.5" markerHeight="6.5" orient="auto-start-reverse">'
        '<path d="M0 0 L10 5 L0 10 z" fill="context-stroke"/></marker>'
        '<marker id="open" viewBox="0 0 10 10" refX="9" refY="5" markerWidth="6.5" markerHeight="6.5" orient="auto-start-reverse">'
        '<path d="M1 1 L9 5 L1 9" fill="none" stroke="context-stroke" stroke-width="1.5"/></marker>'
        '<marker id="crow" viewBox="0 0 10 10" refX="10" refY="5" markerWidth="10" markerHeight="10" markerUnits="userSpaceOnUse" orient="auto-start-reverse">'
        '<path d="M0 5 L10 1 M0 5 L10 5 M0 5 L10 9" fill="none" stroke="context-stroke" stroke-width="1.3"/></marker>'
        '<marker id="tee" viewBox="0 0 10 10" refX="9" refY="5" markerWidth="10" markerHeight="10" markerUnits="userSpaceOnUse" orient="auto-start-reverse">'
        '<path d="M7 0.5 V9.5" fill="none" stroke="context-stroke" stroke-width="1.4"/></marker></defs>')

esc = lambda s: html.escape(s, quote=False)


def css_for(W, H):
    css = re.sub(r"(\.canvas \{ position: relative; width: )1000px; height: 540px;", rf"\g<1>{W}px; height: {H}px;", _CSS)
    css = re.sub(r"(svg\.edges \{ position:absolute; inset:0; width:)1000px; height:540px;", rf"\g<1>{W}px; height:{H}px;", css)
    assert f"width: {W}px; height: {H}px;" in css and f"width:{W}px; height:{H}px;" in css
    return css + EXTRA_CSS


class D:
    def __init__(self, slug, W, H, kicker, title, lede, foot_left, foot_icons, legend=None, lang="en"):
        self.slug, self.W, self.H = slug, W, H
        self.kicker, self.title, self.lede = kicker, title, lede
        self.foot_left, self.foot_icons, self.lang = foot_left, foot_icons, lang
        self.legend = legend if legend is not None else [("", "request path"), ("n", "internal"), ("n dash", "optional / deploy-time")]
        self.groups, self.nodes, self.edges, self.extras = [], [], [], []

    # ---- elements -------------------------------------------------------
    def group(self, cls, l, t, w, h, label, icon=None, icon_cls="", dark_icon=None, sub=None):
        img = ""
        if icon and dark_icon:
            img = f'<img class="lt" src="%%ICON_{icon}%%" alt=""><img class="dk" src="%%ICON_{dark_icon}%%" alt="">'
        elif icon:
            img = f'<img class="{icon_cls}" src="%%ICON_{icon}%%" alt="">'
        subs = f'<span class="sub">{esc(sub)}</span>' if sub else ""
        self.groups.append(
            f'<div class="group {cls}" style="left:{l}px; top:{t}px; width:{w}px; height:{h}px;">'
            f'<div class="g-label">{img}{esc(label)}{subs}</div></div>')

    def node(self, cx, top, name, role, icon, tile=""):
        icons = icon if isinstance(icon, (list, tuple)) else [icon]
        if len(icons) > 1:
            tile = (tile + " duo").strip()
        cls = "tile" + (f" {tile}" if tile else "")
        imgs = "".join(f'<img src="%%ICON_{i}%%" alt="">' for i in icons)
        self.nodes.append(
            f'<div class="node" style="left:{cx-66}px;top:{top}px"><div class="{cls}">{imgs}</div>'
            f'<div class="name"><span>{esc(name)}</span></div><div class="role"><span>{esc(role)}</span></div></div>')

    def edge(self, d, kind="e", dash=False, arrow=True, start=False):
        cls = kind + (" dash" if dash else "")
        m = ' marker-end="url(#ar)"' if arrow else ""
        s = ' marker-start="url(#ar)"' if start else ""
        self.edges.append(f'<path class="{cls}" d="{d}"{m}{s}/>')

    def label(self, x, y, text, accent=False, anchor="middle"):
        self.edges.append(f'<text class="el{" a" if accent else ""}" x="{x}" y="{y}" text-anchor="{anchor}">{esc(text)}</text>')

    def link(self, d, start=None, end=None, dash=False):
        ms = f' marker-start="url(#{start})"' if start else ""
        me = f' marker-end="url(#{end})"' if end else ""
        self.edges.append(f'<path class="n{" dash" if dash else ""}" d="{d}"{ms}{me}/>')

    def ll(self, d):
        self.edges.append(f'<path class="ll" d="{d}"/>')

    def pill(self, x, y, text, accent=False, anchor="left"):
        pos = f"left:{x}px" if anchor == "left" else f"left:{x}px; transform:translateX(-50%)"
        self.extras.append(f'<div class="pill{" a" if accent else ""}" style="{pos}; top:{y}px;">{esc(text)}</div>')

    def raw(self, s):
        self.extras.append(s)

    # ---- output ---------------------------------------------------------
    def html(self):
        lg = "".join(f'<span><span class="sw {c}"></span>{esc(t)}</span>' for c, t in self.legend)
        return f"""<!DOCTYPE html>
<html lang="{self.lang}">
<head>
<meta charset="UTF-8">
<meta name="viewport" content="width=device-width, initial-scale=1.0">
<title>{esc(self.title)}</title>
<style>{css_for(self.W, self.H)}</style>
</head>
<body>
<div class="page">
  <div class="scroller">
  <div class="canvas">
    <div class="hdr"><div><div class="kicker">{esc(self.kicker)}</div><h1>{esc(self.title)}</h1></div><p class="lede">{esc(self.lede)}</p></div>
    {chr(10).join(self.groups)}
    <svg class="edges" viewBox="0 0 {self.W} {self.H}" aria-hidden="true">{DEFS}
      {chr(10).join(self.edges)}
    </svg>
    {chr(10).join(self.nodes)}
    {chr(10).join(self.extras)}
    <div class="lgd">{lg}</div>
  </div>
  </div>
  <div class="foot">
    <span>{esc(self.foot_left)}</span>
    <span>{esc(self.foot_icons)} · made with <a href="https://github.com/caru-ini/stack-diagram" target="_blank" rel="noopener">stack-diagram</a></span>
  </div>
</div>
</body>
</html>
"""

    def write(self, outdir="drafts"):
        p = pathlib.Path(outdir); p.mkdir(exist_ok=True)
        f = p / f"{self.slug}.html"
        f.write_text(self.html())
        return f


# ---- anchor helpers (geometry.md) -----------------------------------------
def R(cx, top):  return (cx + 34, top + 30)       # tile right-middle (+4 gap)
def L(cx, top):  return (cx - 34, top + 30)       # tile left-middle
def B(cx, top):  return (cx, top + 106)           # node-box bottom (+6 gap)
def T(cx, top):  return (cx, top - 6)             # tile top (-6 gap)
