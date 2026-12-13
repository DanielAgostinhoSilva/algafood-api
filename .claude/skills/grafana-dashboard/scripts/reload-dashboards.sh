#!/usr/bin/env bash
# Recarrega os dashboards provisionados (dev/grafana/dashboards) no Grafana do
# LGTM local. Necessário porque o recarregamento automático por intervalo não
# funciona com volume do Docker Desktop no Windows.
# Uso: bash reload-dashboards.sh [grafana-url]   (padrão: http://localhost:3000)

set -uo pipefail

GRAFANA="${1:-${GRAFANA_URL:-http://localhost:3000}}"
CREDENTIALS="${GRAFANA_CREDENTIALS:-admin:admin}"

if ! curl -sf -o /dev/null "$GRAFANA/api/health"; then
  echo "Grafana não responde em $GRAFANA — suba o ambiente com: make -C dev up (ou make -C dev lgtm)" >&2
  exit 2
fi

response="$(curl -s -u "$CREDENTIALS" -X POST "$GRAFANA/api/admin/provisioning/dashboards/reload")"
if [[ "$response" == *"reloaded"* ]]; then
  echo "Dashboards recarregados."
else
  echo "Falha ao recarregar dashboards: $response" >&2
  exit 1
fi
