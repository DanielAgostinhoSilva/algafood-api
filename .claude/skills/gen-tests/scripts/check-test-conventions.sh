#!/usr/bin/env bash
# Checagem determinística das convenções de teste unitário do time (ver
# references/best-practices.md). Não depende de julgamento do modelo: cada
# regra abaixo é um grep/parse de texto, então o resultado é reproduzível.
#
# Regras verificadas por função de teste (@Test):
#   1. Tem @DisplayName(...) na mesma cadeia de anotações.
#   2. Nome da função começa com "should" (convenção shouldXWhenY em inglês,
#      camelCase — sem nome entre crases).
#   3. Corpo da função comenta os blocos given/when/then.
# Regras verificadas por arquivo *Test.kt (teste unitário, não *Tests.kt):
#   4. Não usa @SpringBootTest (isso é teste de integração/contexto).
#   5. Não cria mock inline com mockk<...>()/mockk(...) (prefira @MockK +
#      @ExtendWith(MockKExtension::class)).
#   6. Não usa Mockito (o padrão do time em Kotlin é MockK).
#   7. Não declara um fake manual (object : Interface { override ... }) no
#      lugar de um mock.
#
# Saída: uma linha por violação, "arquivo:linha: descrição".
# Exit code: 0 se nenhuma violação, 1 caso contrário.
# Uso: bash check-test-conventions.sh [módulo] [arquivo.kt ...]
#   Sem arquivos explícitos, varre todo *Test.kt em src/test/kotlin.

set -uo pipefail

ROOT="${1:-.}"
shift || true
TEST_DIR="${ROOT%/}/src/test/kotlin"

FILES=()
if [ "$#" -gt 0 ]; then
  FILES=("$@")
else
  if [ ! -d "$TEST_DIR" ]; then
    echo "Diretório '$TEST_DIR' não encontrado." >&2
    exit 1
  fi
  while IFS= read -r f; do
    FILES+=("$f")
  done < <(find "$TEST_DIR" -type f -name "*Test.kt")
fi

violations=0

ltrim() { local s="$1"; printf '%s' "${s#"${s%%[![:space:]]*}"}"; }

for file in "${FILES[@]}"; do
  [ -f "$file" ] || continue

  lines=()
  while IFS= read -r fline || [ -n "$fline" ]; do
    lines+=("${fline%$'\r'}")
  done < "$file"
  n=${#lines[@]}

  # --- Regras 4-7: por arquivo -------------------------------------------
  for ((i = 0; i < n; i++)); do
    trimmed="$(ltrim "${lines[$i]}")"
    [[ "$trimmed" == "//"* ]] && continue

    if [[ "$trimmed" == "@SpringBootTest"* ]]; then
      echo "$file:$((i + 1)): usa @SpringBootTest em um teste unitário (*Test.kt) — isso sobe contexto Spring, é teste de integração"
      violations=$((violations + 1))
    fi

    if [[ "$trimmed" =~ (^|[^A-Za-z0-9_.])mockk[\<\(] ]]; then
      echo "$file:$((i + 1)): cria mock inline com mockk(...) — prefira @MockK + @ExtendWith(MockKExtension::class)"
      violations=$((violations + 1))
    fi

    if [[ "$trimmed" == "import org.mockito"* || "$trimmed" == *"Mockito."* ]]; then
      echo "$file:$((i + 1)): usa Mockito — o padrão do time em Kotlin é MockK (@MockK, every { }, verify { })"
      violations=$((violations + 1))
    fi

    if [[ "$trimmed" =~ object[[:space:]]*:[[:space:]]*[A-Za-z] ]]; then
      if [[ "$trimmed" == *"override "* ]]; then
        is_fake=1
      else
        is_fake=0
        j=$((i + 1))
        while [ $j -lt $n ] && [ -z "$(ltrim "${lines[$j]}")" ]; do
          j=$((j + 1))
        done
        if [ $j -lt $n ] && [[ "$(ltrim "${lines[$j]}")" == "override "* ]]; then
          is_fake=1
        fi
      fi
      if [ $is_fake -eq 1 ]; then
        echo "$file:$((i + 1)): possível fake manual (object : Interface com override) — prefira @MockK do MockK"
        violations=$((violations + 1))
      fi
    fi
  done

  # --- Regras 1-3: por função de teste -----------------------------------
  for ((i = 0; i < n; i++)); do
    trimmed="$(ltrim "${lines[$i]}")"
    if [[ ! "$trimmed" =~ ^@Test([[:space:]]|\(|$) ]]; then
      continue
    fi
    test_line=$i

    has_display_name=0
    method_line=-1
    method_name=""
    for ((k = test_line; k < n && k <= test_line + 6; k++)); do
      k_trimmed="$(ltrim "${lines[$k]}")"
      if [[ "$k_trimmed" == *"@DisplayName("* ]]; then
        has_display_name=1
      fi
      if [[ "$k_trimmed" =~ (^|[[:space:]])fun[[:space:]]+(\`[^\`]*\`|[A-Za-z0-9_]+)[[:space:]]*\( ]]; then
        method_name="${BASH_REMATCH[2]}"
        method_line=$k
        break
      fi
    done

    if [ $method_line -eq -1 ]; then
      continue
    fi

    if [ $has_display_name -eq 0 ]; then
      echo "$file:$((method_line + 1)): função de teste '$method_name' sem @DisplayName"
      violations=$((violations + 1))
    fi

    if [[ "$method_name" != should* ]]; then
      echo "$file:$((method_line + 1)): função de teste '$method_name' não segue a convenção shouldXxxWhenY (nome em inglês, camelCase, começando com 'should')"
      violations=$((violations + 1))
    fi

    # Localiza o fim do corpo da função contando chaves.
    depth=0
    started=0
    body_end=-1
    for ((k = method_line; k < n; k++)); do
      kline="${lines[$k]}"
      open="${kline//[^\{]/}"
      close="${kline//[^\}]/}"
      if [ ${#open} -gt 0 ]; then started=1; fi
      depth=$((depth + ${#open} - ${#close}))
      if [ $started -eq 1 ] && [ $depth -le 0 ]; then
        body_end=$k
        break
      fi
    done
    if [ $body_end -eq -1 ]; then body_end=$((n - 1)); fi

    has_when=0
    has_then=0
    for ((k = method_line; k <= body_end; k++)); do
      kline="${lines[$k]}"
      if [[ "$kline" == *"//"* ]]; then
        comment="${kline#*//}"
        [[ "$comment" == *"when"* ]] && has_when=1
        [[ "$comment" == *"then"* ]] && has_then=1
      fi
    done

    if [ $has_when -eq 0 ] || [ $has_then -eq 0 ]; then
      echo "$file:$((method_line + 1)): função de teste '$method_name' sem os blocos comentados // when / // then no corpo"
      violations=$((violations + 1))
    fi
  done
done

if [ $violations -eq 0 ]; then
  echo "Nenhuma violação de convenção encontrada." >&2
  exit 0
else
  echo "" >&2
  echo "Total: $violations violação(ões) de convenção de teste." >&2
  exit 1
fi
