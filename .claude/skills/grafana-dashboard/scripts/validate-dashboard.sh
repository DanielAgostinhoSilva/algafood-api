#!/usr/bin/env bash
# Executa contra o LGTM local cada query de um ou mais dashboards (Prometheus,
# Loki e Tempo) e classifica o resultado:
#   OK         a query roda e retorna dados
#   SEM DADOS  a query roda, mas não há dados no período (ex.: endpoint ainda
#              sem tráfego) — aviso, não falha
#   ERRO       a query é inválida ou o datasource rejeitou — falha
#
# Variáveis do Grafana são substituídas por valores de teste: $env → .*,
# $feature_uri e $uri → constante feature_uri do próprio dashboard (ou .* se
# não houver — dashboards gerais), $__rate_interval → 1m,
# $__range → 1h, $lento → 500ms, $busca → vazio.
#
# Uso: bash validate-dashboard.sh <dashboard.json> [...]
# Exit: 0 sem ERRO · 1 com ERRO · 2 Grafana fora do ar.
# Requer o ambiente no ar (make -C dev up) e o dashboard recarregado.

set -uo pipefail

GRAFANA="${GRAFANA_URL:-http://localhost:3000}"
PROXY="$GRAFANA/api/datasources/proxy/uid"

if [ "$#" -eq 0 ]; then
  echo "Uso: bash $0 <dashboard.json> [...]" >&2
  exit 2
fi
if ! curl -sf -o /dev/null "$GRAFANA/api/health"; then
  echo "Grafana não responde em $GRAFANA — suba o ambiente com: make -C dev up" >&2
  exit 2
fi

errors=0
now="$(date +%s)"

json_unescape() { local s="$1"; s="${s//\\\"/\"}"; s="${s//\\\\/\\}"; printf '%s' "$s"; }

substitute() {
  local q="$1" feature_uri="$2"
  q="${q//\$feature_uri/$feature_uri}"
  q="${q//\$__rate_interval/1m}"
  q="${q//\$__range/1h}"
  q="${q//\$env/.*}"
  q="${q//\$uri/$feature_uri}"
  q="${q//\$lento/500ms}"
  q="${q//\$busca/}"
  printf '%s' "$q"
}

report() { printf '  %-9s %s\n' "$1" "$2"; [ "$1" = "ERRO" ] && errors=$((errors + 1)); return 0; }

for file in "$@"; do
  echo "== $file"
  if [ ! -f "$file" ]; then echo "  arquivo não encontrado"; errors=$((errors + 1)); continue; fi

  feature_uri="$(grep -oE '"name": *"feature_uri"[^}]*"query": *"[^"]*"' "$file" | sed -E 's/.*"query": *"([^"]*)"$/\1/' | head -1)"
  feature_uri="${feature_uri:-.*}"

  # Prometheus e Loki: chave "expr". Loki é reconhecido pelo seletor de stream.
  while IFS= read -r raw; do
    expr="$(substitute "$(json_unescape "$raw")" "$feature_uri")"
    if [[ "$expr" == '{service_name='* ]]; then
      body="$(curl -s -G "$PROXY/loki/loki/api/v1/query_range" --data-urlencode "query=$expr" \
        --data-urlencode "start=$((now - 3600))000000000" --data-urlencode "limit=5")"
      if [[ "$body" != *'"status":"success"'* ]]; then report ERRO "[loki] $expr → ${body:0:200}"
      elif [[ "$body" == *'"values":[['* ]]; then report OK "[loki] $expr"
      else report "SEM DADOS" "[loki] $expr"; fi
    else
      body="$(curl -s "$PROXY/prometheus/api/v1/query" --data-urlencode "query=$expr")"
      if [[ "$body" != *'"status":"success"'* ]]; then report ERRO "[prometheus] $expr → ${body:0:200}"
      elif [[ "$body" == *'"result":[]'* ]]; then report "SEM DADOS" "[prometheus] $expr"
      else report OK "[prometheus] $expr"; fi
    fi
  done < <(grep -oE '"expr": *"([^"\\]|\\.)*"' "$file" | sed -E 's/^"expr": *"//; s/"$//')

  # Tempo: chave "query" cujo valor começa com "{" (TraceQL).
  while IFS= read -r raw; do
    traceql="$(substitute "$(json_unescape "$raw")" "$feature_uri")"
    code="$(curl -s -o /tmp/validate-tempo.$$ -w '%{http_code}' -G "$PROXY/tempo/api/search" \
      --data-urlencode "q=$traceql" --data-urlencode "limit=5" \
      --data-urlencode "start=$((now - 3600))" --data-urlencode "end=$now")"
    body="$(cat /tmp/validate-tempo.$$ 2>/dev/null)"; rm -f /tmp/validate-tempo.$$
    if [ "$code" != "200" ]; then report ERRO "[tempo] $traceql → HTTP $code ${body:0:200}"
    elif [[ "$body" == *'"traceID"'* ]]; then report OK "[tempo] $traceql"
    else report "SEM DADOS" "[tempo] $traceql"; fi
  done < <(grep -oE '"query": *"\{([^"\\]|\\.)*"' "$file" | sed -E 's/^"query": *"//; s/"$//')
done

echo
if [ "$errors" -eq 0 ]; then
  echo "RESULTADO: nenhuma query inválida (SEM DADOS = falta tráfego no período, não é erro)."
  exit 0
fi
echo "RESULTADO: $errors query(ies) com ERRO — corrija o dashboard."
exit 1
