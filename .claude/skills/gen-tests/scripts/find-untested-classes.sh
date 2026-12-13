#!/usr/bin/env bash
# Lista arquivos Kotlin em src/main/kotlin que não têm um arquivo de teste
# unitário correspondente em src/test/kotlin (mesmo pacote, sufixo Test ou
# Tests). Em Kotlin a unidade é o ARQUIVO (Foo.kt -> FooTest.kt), já que um
# arquivo pode ter só top-level functions.
# Saída: uma linha por arquivo sem teste, no formato
#   <caminho-do-arquivo-main> [<tipo>]
# onde <tipo> é o tipo da declaração com o mesmo nome do arquivo:
#   class / data class / value class / object / interface / enum /
#   annotation / file (sem declaração com o nome do arquivo — tipicamente só
#   top-level functions/constantes).
# Usado para priorizar a triagem (interface sem default, enum sem lógica e
# data class pura costumam dispensar teste; ver "O que não gerar" em
# references/best-practices.md).
# Uso: bash find-untested-classes.sh [módulo]   (módulo padrão: diretório atual)

set -euo pipefail

ROOT="${1:-.}"
MAIN_DIR="${ROOT%/}/src/main/kotlin"
TEST_DIR="${ROOT%/}/src/test/kotlin"

if [ ! -d "$MAIN_DIR" ]; then
  echo "Diretório '$MAIN_DIR' não encontrado." >&2
  exit 1
fi

# Modificadores que podem preceder a palavra-chave da declaração.
MODS='((public|internal|private|protected|open|abstract|sealed|final|inline|expect|actual|fun|data|value|enum|annotation|inner)[[:space:]]+)*'

found_untested=0

while IFS= read -r -d '' file; do
  base="$(basename "$file")"
  name="${base%.kt}"
  rel_path="${file#"$MAIN_DIR"/}"
  rel_dir="$(dirname "$rel_path")"

  test_base_dir="$TEST_DIR/$rel_dir"
  if [ -f "$test_base_dir/${name}Test.kt" ] || [ -f "$test_base_dir/${name}Tests.kt" ]; then
    continue
  fi

  decl="$(grep -E "^[[:space:]]*(@[A-Za-z.]+(\([^)]*\))?[[:space:]]+)*${MODS}(class|interface|object)[[:space:]]+${name}\b" "$file" | head -1 || true)"

  if [ -z "$decl" ]; then
    kind="file"
  elif [[ "$decl" =~ annotation[[:space:]]+class ]]; then
    kind="annotation"
  elif [[ "$decl" =~ enum[[:space:]]+class ]]; then
    kind="enum"
  elif [[ "$decl" =~ data[[:space:]]+class ]]; then
    kind="data class"
  elif [[ "$decl" =~ value[[:space:]]+class ]]; then
    kind="value class"
  elif [[ "$decl" =~ interface[[:space:]]+${name} ]]; then
    kind="interface"
  elif [[ "$decl" =~ object[[:space:]]+${name} ]]; then
    kind="object"
  else
    kind="class"
  fi

  echo "$file [$kind]"
  found_untested=1
done < <(find "$MAIN_DIR" -type f -name "*.kt" -print0)

if [ "$found_untested" -eq 0 ]; then
  echo "Todos os arquivos em '$MAIN_DIR' têm um arquivo de teste correspondente." >&2
fi
