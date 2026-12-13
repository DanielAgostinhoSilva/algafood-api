#!/usr/bin/env bash
# Roda a suíte de testes com JaCoCo e reporta a cobertura contra o padrão do
# time: LINE e INSTRUCTION = 100%, BRANCH/METHOD/CLASS/COMPLEXITY >= 90%.
# As regras reais são aplicadas pelo plugin `jacoco` do Gradle (task
# `jacocoTestCoverageVerification`) configurado no build.gradle.kts — este
# script só executa o build e traduz o resultado
# (build/reports/jacoco/test/jacocoTestReport.csv) em uma tabela legível.
# Uso: bash check-coverage.sh [módulo]   (módulo padrão: diretório atual)

set -uo pipefail

ROOT="${1:-.}"
GRADLEW="${ROOT%/}/gradlew"
CSV="${ROOT%/}/build/reports/jacoco/test/jacocoTestReport.csv"

if [ ! -f "$GRADLEW" ]; then
  echo "Gradle wrapper '$GRADLEW' não encontrado." >&2
  exit 1
fi

# Remove relatório antigo para não ler números de uma execução anterior caso
# o build falhe antes de gerar o novo.
rm -f "$CSV"

echo "Rodando testes + verificação de cobertura (gradlew test jacocoTestReport jacocoTestCoverageVerification)..." >&2
bash "$GRADLEW" -p "$ROOT" -q test jacocoTestReport jacocoTestCoverageVerification
BUILD_EXIT=$?

if [ ! -f "$CSV" ]; then
  echo "Relatório '$CSV' não foi gerado (testes falharam ou não compilaram?). Verifique a saída do build acima." >&2
  exit "${BUILD_EXIT:-1}"
fi

echo
echo "## Cobertura por classe (INSTRUCTION / LINE / BRANCH) — abaixo do padrão"
echo "Padrão: INSTRUCTION=100% · LINE=100% · BRANCH>=90% · demais métricas>=90%"
echo

awk -F',' '
NR == 1 { next }
{
  cls = $2 "." $3
  instr_missed = $4; instr_covered = $5
  branch_missed = $6; branch_covered = $7
  line_missed = $8; line_covered = $9
  instr_total = instr_missed + instr_covered
  line_total = line_missed + line_covered
  branch_total = branch_missed + branch_covered
  instr_pct = (instr_total > 0) ? (instr_covered / instr_total * 100) : 100
  line_pct = (line_total > 0) ? (line_covered / line_total * 100) : 100
  branch_pct = (branch_total > 0) ? (branch_covered / branch_total * 100) : 100
  if (instr_pct < 100 || line_pct < 100 || branch_pct < 90) {
    printf "- %s — INSTRUCTION %.1f%% (%d/%d) · LINE %.1f%% (%d/%d) · BRANCH %.1f%% (%d/%d)\n", cls, instr_pct, instr_covered, instr_total, line_pct, line_covered, line_total, branch_pct, branch_covered, branch_total
    flagged++
  }
}
END {
  if (flagged == 0) {
    print "Nenhuma classe abaixo do padrão."
  }
}
' "$CSV"

echo
echo "## Totais do módulo"
awk -F',' '
NR == 1 { next }
{
  im += $4; ic += $5
  bm += $6; bc += $7
  lm += $8; lc += $9
  cm += $10; cc += $11
  mm += $12; mc += $13
}
function pct(covered, total) {
  return (total > 0) ? sprintf("%.1f%%", covered / total * 100) : "N/A (0 itens)"
}
END {
  printf "INSTRUCTION: %s\n", pct(ic, im + ic)
  printf "BRANCH:      %s\n", pct(bc, bm + bc)
  printf "LINE:        %s\n", pct(lc, lm + lc)
  printf "COMPLEXITY:  %s\n", pct(cc, cm + cc)
  printf "METHOD:      %s\n", pct(mc, mm + mc)
}
' "$CSV"

echo
echo "Obs.: top-level functions de Kotlin aparecem como a classe <Arquivo>Kt (ex.: ApplicationKt para o main)."
echo
if [ "$BUILD_EXIT" -eq 0 ]; then
  echo "RESULTADO: cobertura dentro do padrão (build passou)."
else
  echo "RESULTADO: cobertura ABAIXO do padrão (testes ou jacocoTestCoverageVerification falharam). Veja as classes listadas acima e a saída do Gradle."
fi
exit "$BUILD_EXIT"
