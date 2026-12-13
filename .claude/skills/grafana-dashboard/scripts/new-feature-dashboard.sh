#!/usr/bin/env bash
# Gera o dashboard Grafana de uma feature a partir do template
# (references/feature-dashboard-template.json).
#
# Uso: bash new-feature-dashboard.sh <feature> "<Título>" "<uri-regex>" [pacote] [dir-dashboards]
#   feature       segmento do pacote da feature (ex.: cozinha) — vira o uid
#                 "algafood-<feature>" e o arquivo "algafood-<feature>.json"
#   Título        nome exibido (ex.: "Cozinhas")
#   uri-regex     regex (PromQL/TraceQL, ancorada pelo Grafana) que cobre o
#                 rótulo `uri` dos endpoints da feature, SEM o context-path
#                 (ex.: "/cozinhas(/.*)?")
#   pacote        pacote Kotlin da feature (padrão: br.com.algawork.algafood.<feature>)
#   dir           destino (padrão: dev/grafana/dashboards)
#
# Nunca sobrescreve: se o arquivo já existe, sai com código 1 (altere o JSON
# existente em vez de gerar de novo).

set -euo pipefail

if [ "$#" -lt 3 ]; then
  echo "Uso: bash $0 <feature> \"<Título>\" \"<uri-regex>\" [pacote] [dir-dashboards]" >&2
  exit 2
fi

FEATURE="$1"
TITLE="$2"
URI_REGEX="$3"
PACKAGE="${4:-br.com.algawork.algafood.$FEATURE}"
DIR="${5:-dev/grafana/dashboards}"

SKILL_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
TEMPLATE="$SKILL_DIR/references/feature-dashboard-template.json"
OUT="$DIR/algafood-$FEATURE.json"

if [[ ! "$FEATURE" =~ ^[a-z][a-z0-9-]*$ ]]; then
  echo "feature '$FEATURE' inválida: use minúsculas, números e hífen (vira o uid do dashboard)." >&2
  exit 2
fi
for value in "$TITLE" "$URI_REGEX" "$PACKAGE"; do
  if [[ "$value" == *'"'* || "$value" == *'\'* ]]; then
    echo "Valor '$value' não pode conter aspas nem barra invertida (vai dentro de string JSON)." >&2
    exit 2
  fi
done
if [ -e "$OUT" ]; then
  echo "Dashboard '$OUT' já existe — altere o JSON existente em vez de gerar de novo." >&2
  exit 1
fi

mkdir -p "$DIR"
content="$(cat "$TEMPLATE")"
content="${content//__FEATURE__/$FEATURE}"
content="${content//__TITLE__/$TITLE}"
content="${content//__URI_REGEX__/$URI_REGEX}"
content="${content//__PACKAGE__/$PACKAGE}"
printf '%s\n' "$content" > "$OUT"

echo "Dashboard criado: $OUT (uid algafood-$FEATURE, endpoints $URI_REGEX)"
