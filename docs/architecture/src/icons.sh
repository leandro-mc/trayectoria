#!/usr/bin/env bash
# Downloads the brand logos used by the diagrams into ./icons (devicon / gilbarbara-logos / Lucide).
# usage: icons.sh <path-to-stack-diagram-skill>
set -euo pipefail
SKILL="${1:?path to the stack-diagram skill}"
mkdir -p icons
python3 "$SKILL/scripts/fetch_icons.py" icons \
  nextjs vercel railway "springboot:spring" kotlin postgresql docker github \
  react typescript tailwindcss zustand "reactquery:react-query" axios zod shadcn \
  flyway swagger jwt hibernate junit gradle java \
  openai "gemini:google-gemini" cloudinary \
  "user:lucide/user" "browser:lucide/globe" "devenv:lucide/terminal" "shield:lucide/shield-check" \
  "cv:lucide/file-text" "chat:lucide/messages-square" "mock:lucide/flask-conical" "box:lucide/package" \
  "route:lucide/route" "db:lucide/database" "seed:lucide/sprout" "api:lucide/webhook" \
  "company:lucide/building" "cpu:lucide/cpu" "harddrive:lucide/hard-drive" "plug:lucide/plug" "brackets:lucide/braces"
