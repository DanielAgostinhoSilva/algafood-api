#!/usr/bin/env bash
# Coleta as alterações a revisar. Prioriza alterações staged; se não houver
# nenhuma, usa o diff contra a branch padrão (origin/main).
set -euo pipefail

if ! git rev-parse --git-dir >/dev/null 2>&1; then
  echo "Não é um repositório git." >&2
  exit 1
fi

staged="$(git diff --cached --stat)"
if [ -n "$staged" ]; then
  echo "### Revisando alterações STAGED"
  git diff --cached
  exit 0
fi

# Sem alterações staged — compara a branch atual com o merge-base da main.
base="$(git merge-base HEAD origin/main 2>/dev/null || git merge-base HEAD main 2>/dev/null || echo "")"
if [ -n "$base" ]; then
  echo "### Revisando alterações desde $(git rev-parse --short "$base")"
  git diff "$base"...HEAD
else
  echo "### Nenhuma alteração staged e nenhuma branch main encontrada; mostrando diff da working tree"
  git diff
fi
