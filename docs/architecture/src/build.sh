#!/usr/bin/env bash
# Rebuilds every diagram: draft HTML -> self-contained HTML -> light + dark PNG into docs/architecture/.
# Needs: python3, the stack-diagram skill, and Playwright + Chromium (pip install playwright && python3 -m playwright install chromium)
set -euo pipefail
cd "$(dirname "$0")"
export STACK_DIAGRAM_SKILL="${STACK_DIAGRAM_SKILL:-$PWD/../../../.agents/skills/stack-diagram}"
[ -d "$STACK_DIAGRAM_SKILL" ] || { echo "Install the skill first: npx skills add caru-ini/stack-diagram"; exit 1; }
[ -d icons ] || bash icons.sh "$STACK_DIAGRAM_SKILL"
mkdir -p .work/drafts .work/out
for script in d0*.py; do
  slug=$(PYTHONPATH=. python3 "$script" | tail -1 | xargs basename | sed 's/\.html$//')
  python3 "$STACK_DIAGRAM_SKILL/scripts/build.py" "drafts/$slug.html" icons ".work/out/$slug.html" --fonts "$STACK_DIAGRAM_SKILL/assets/fonts"
  python3 "$STACK_DIAGRAM_SKILL/scripts/render_png.py" ".work/out/$slug.html" "../$slug.png" --selector .canvas --scale 2
done
