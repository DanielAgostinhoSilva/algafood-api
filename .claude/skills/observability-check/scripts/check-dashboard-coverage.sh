#!/usr/bin/env bash
# Confere se todo endpoint dos controllers está coberto por um dashboard de
# feature: algum JSON em dev/grafana/dashboards cuja constante `feature_uri`
# (regex) casa com o caminho do endpoint. Também avisa quando a feature não
# tem dev/<feature>.http (requisições usadas para gerar tráfego e validar).
#
# Saída: uma linha por endpoint — OK / FALTA — e avisos.
# Exit: 0 todos cobertos · 1 algum endpoint sem dashboard.
# Uso: bash check-dashboard-coverage.sh [raiz-do-projeto] [dir-dashboards]

set -uo pipefail

ROOT="${1:-.}"
DASH_DIR="${2:-${ROOT%/}/dev/grafana/dashboards}"
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"

uids=()
regexes=()
if [ -d "$DASH_DIR" ]; then
  for json in "$DASH_DIR"/*.json; do
    [ -f "$json" ] || continue
    re="$(grep -oE '"name": *"feature_uri"[^}]*"query": *"[^"]*"' "$json" | sed -E 's/.*"query": *"([^"]*)"$/\1/' | head -1)"
    [ -n "$re" ] || continue
    uid="$(grep -m1 -oE '"uid": *"algafood-[^"]*"' "$json" | sed -E 's/.*"(algafood-[^"]*)"$/\1/')"
    uids+=("${uid:-$(basename "$json")}")
    regexes+=("$re")
  done
fi

endpoints="$(bash "$SCRIPT_DIR/list-endpoints.sh" "$ROOT")"
if [ -z "$endpoints" ]; then
  echo "Nenhum endpoint encontrado — nada a cobrir."
  exit 0
fi

missing=0
declare -A warned_http=()
declare -A used_dashboard=()

while IFS=$'\t' read -r method path feature location; do
  if [ "$path" = "?" ]; then
    echo "CONFERIR  $method ?  ($feature) — caminho vem de constante em $location; verifique a cobertura à mão"
    continue
  fi

  covered=""
  for i in "${!regexes[@]}"; do
    if [[ "$path" =~ ^(${regexes[$i]})$ ]]; then covered="${uids[$i]}"; used_dashboard["${uids[$i]}"]=1; break; fi
  done

  if [ -n "$covered" ]; then
    echo "OK        $method $path  ($feature) → $covered"
  else
    echo "FALTA     $method $path  ($feature) — nenhum dashboard cobre este caminho  [$location]"
    missing=$((missing + 1))
  fi

  if [ -z "${warned_http[$feature]:-}" ] && [ ! -f "${ROOT%/}/dev/$feature.http" ]; then
    echo "AVISO     feature '$feature' sem dev/$feature.http (requisições para gerar tráfego e validar o dashboard)"
    warned_http[$feature]=1
  fi
done <<< "$endpoints"

for i in "${!uids[@]}"; do
  if [ -z "${used_dashboard[${uids[$i]}]:-}" ]; then
    echo "AVISO     dashboard ${uids[$i]} (feature_uri ${regexes[$i]}) não cobre nenhum endpoint atual — rota renomeada/removida?"
  fi
done

echo
if [ "$missing" -eq 0 ]; then
  echo "RESULTADO: todos os endpoints cobertos por dashboard."
  exit 0
fi
echo "RESULTADO: $missing endpoint(s) sem dashboard — gere/ajuste com a skill grafana-dashboard."
exit 1
