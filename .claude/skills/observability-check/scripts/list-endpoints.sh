#!/usr/bin/env bash
# Lista os endpoints HTTP declarados nos controllers Kotlin (@RestController)
# de src/main/kotlin.
# Saída (TSV): MÉTODO<TAB>caminho<TAB>feature<TAB>arquivo:linha
#   caminho  = @RequestMapping da classe + caminho do método, SEM context-path
#              (é o mesmo formato do rótulo `uri` da métrica http.server.requests)
#   feature  = nome do controller sem o sufixo "Controller", em minúsculas
#              (infra.api.controller.CozinhaController -> cozinha). Em código
#              legado com pacote por feature, o segmento antes de ".web"
#              (br.com.algawork.algafood.<feature>.web) continua aceito.
# Caminho vindo de constante (ex.: @GetMapping(PATH)) sai como "?" — o
# caminho real precisa ser conferido à mão.
# Uso: bash list-endpoints.sh [raiz-do-projeto]   (padrão: .)

set -uo pipefail

ROOT="${1:-.}"
SRC="${ROOT%/}/src/main/kotlin"

if [ ! -d "$SRC" ]; then
  echo "Diretório '$SRC' não encontrado." >&2
  exit 1
fi

first_string() {
  # Primeiro literal entre aspas do texto; vazio se não houver; "?" se a
  # anotação tem argumento mas nenhum literal (constante).
  local text="$1"
  if [[ "$text" =~ \"([^\"]*)\" ]]; then printf '%s' "${BASH_REMATCH[1]}"
  elif [[ "$text" =~ \((.*[A-Za-z_].*)\) ]] && [[ ! "${BASH_REMATCH[1]}" =~ ^[[:space:]]*method ]]; then printf '?'
  else printf ''; fi
}

join_path() {
  local base="$1" sub="$2"
  if [ "$base" = "?" ] || [ "$sub" = "?" ]; then printf '?'; return; fi
  local p="${base%/}"
  if [ -n "$sub" ]; then p="$p/${sub#/}"; fi
  [ -z "$p" ] && p="/"
  printf '%s' "$p"
}

found=0
while IFS= read -r -d '' file; do
  grep -qE '@RestController\b' "$file" || continue

  pkg="$(grep -m1 -E '^package ' "$file" | awk '{print $2}' | tr -d ';\r')"
  cls="$(basename "$file" .kt)"
  if [[ "$pkg" == *.web* ]]; then feature="${pkg%%.web*}"; feature="${feature##*.}"
  elif [[ "$cls" == *Controller ]]; then feature="$(printf '%s' "${cls%Controller}" | tr '[:upper:]' '[:lower:]')"
  else feature="${pkg##*.}"; fi

  base=""
  in_class=0
  lineno=0
  while IFS= read -r line || [ -n "$line" ]; do
    lineno=$((lineno + 1))
    line="${line%$'\r'}"
    trimmed="${line#"${line%%[![:space:]]*}"}"

    if [ $in_class -eq 0 ]; then
      if [[ "$trimmed" == @RequestMapping* ]]; then base="$(first_string "$trimmed")"; fi
      if [[ "$trimmed" =~ (^|[[:space:]])class[[:space:]] ]]; then in_class=1; fi
      continue
    fi

    if [[ "$trimmed" =~ ^@(Get|Post|Put|Delete|Patch)Mapping ]]; then
      method="$(printf '%s' "${BASH_REMATCH[1]}" | tr '[:lower:]' '[:upper:]')"
      sub="$(first_string "$trimmed")"
    elif [[ "$trimmed" == @RequestMapping* ]]; then
      method="ANY"
      [[ "$trimmed" =~ RequestMethod\.([A-Z]+) ]] && method="${BASH_REMATCH[1]}"
      sub="$(first_string "$trimmed")"
    else
      continue
    fi

    printf '%s\t%s\t%s\t%s:%d\n' "$method" "$(join_path "$base" "$sub")" "$feature" "$file" "$lineno"
    found=1
  done < "$file"
done < <(find "$SRC" -type f -name '*.kt' -print0)

if [ $found -eq 0 ]; then
  echo "Nenhum endpoint (@RestController) encontrado em '$SRC'." >&2
fi
exit 0
