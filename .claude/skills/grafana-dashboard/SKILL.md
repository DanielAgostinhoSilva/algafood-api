---
name: grafana-dashboard
description: >
  Use quando o usuário pedir para criar, alterar, remover ou recarregar um
  dashboard Grafana provisionado em dev/grafana/dashboards deste projeto
  (stack LGTM local que recebe métricas, logs e traces OTLP da
  algafood-api), ou quando outra skill precisar do dashboard de uma
  feature. Acionado por: "cria um dashboard para a feature de pedidos",
  "adiciona um painel de p99 no dashboard HTTP", "coloca os logs de erro
  no dashboard de cozinhas", "o dashboard não atualizou no Grafana",
  "recarrega os dashboards", "valida as queries do dashboard de
  restaurantes". NÃO use para verificar se um endpoint/feature está
  instrumentado ou coberto por dashboard (use observability-check, que
  chama esta skill quando falta dashboard), para gráficos ou dashboards em
  HTML/artifact/matplotlib/planilha (use dataviz), para configurar
  OpenTelemetry na aplicação, nem para revisar diff (team-code-review).
  Produz: o JSON do dashboard criado/alterado em dev/grafana/dashboards,
  recarregado no Grafana, e o relatório de validação de cada query
  (OK / SEM DADOS / ERRO).
allowed-tools: Read, Grep, Write, Edit, Bash
---

# Dashboards Grafana (provisionados)

Cria e mantém os dashboards versionados em `dev/grafana/dashboards/`,
sempre com nomes de métricas/atributos que existem de fato e queries
validadas contra o LGTM local — nunca entregue um dashboard sem rodar a
validação.

## Passo 0 — Carregar as convenções (obrigatório)

Leia `references/dashboard-conventions.md`: sinais disponíveis (nomes
reais de métricas, rótulos, atributos de span e campos de log),
identidade/navegação obrigatórias, regras de query e layout. Liste
`dev/grafana/dashboards/` para saber o que já existe.

## Passo 1 — Decidir: dashboard novo ou alteração

- **Feature sem dashboard** (pedido direto ou vindo de
  `observability-check`): gere pelo template, Passo 2.
- **Painel novo / ajuste em dashboard existente**: edite o JSON existente
  com `Edit`, mantendo `uid`, `tags`, `links` e o padrão de queries das
  convenções. Não recrie o arquivo.
- **Endpoint novo numa feature que já tem dashboard**: confira se a
  constante `feature_uri` do dashboard da feature cobre o caminho novo; se
  não cobrir, amplie a regex (e o `allValue` da variável `uri`, que deve
  ser igual).
- Pedido de dashboard por endpoint isolado: explique que o escopo do
  projeto é por feature e proponha o dashboard da feature.

## Passo 2 — Gerar dashboard de feature (quando novo)

```bash
bash ${CLAUDE_SKILL_DIR}/scripts/new-feature-dashboard.sh <feature> "<Título>" "<uri-regex>" [pacote]
```

- `<feature>`: segmento do pacote (`br.com.algawork.algafood.<feature>`),
  ex. `cozinha`.
- `<uri-regex>`: cobre o rótulo `uri` de **todos** os endpoints da feature,
  sem context-path, ex. `/cozinhas(/.*)?`. Use a lista de endpoints
  (`observability-check/scripts/list-endpoints.sh`) para não deixar rota
  de fora.
- O script nunca sobrescreve (exit 1 se já existe) e gera: stats (req/s,
  5xx, 4xx, p95), séries por endpoint/status, latência p50/p95/p99 e por
  endpoint, tabela de endpoints, logs da feature (por `code_namespace`) e
  traces com erro / lentos / recentes (por `span.uri`).

Depois de gerado, acrescente painéis específicos só se a feature tiver
métricas de negócio próprias (ex.: um counter registrado no use case) —
use o nome real da métrica, confirmado no Prometheus.

## Passo 3 — Recarregar e validar (obrigatório)

```bash
bash ${CLAUDE_SKILL_DIR}/scripts/reload-dashboards.sh
bash ${CLAUDE_SKILL_DIR}/scripts/validate-dashboard.sh dev/grafana/dashboards/<arquivo>.json
```

- Exit 2 → Grafana fora do ar: peça/rode `make -C dev up` e repita. Não
  declare o dashboard pronto sem a validação.
- `ERRO` → query inválida: corrija o JSON, recarregue e valide de novo até
  zerar.
- `SEM DADOS` → a query é válida mas não há dados no período. Para um
  endpoint recém-criado, gere tráfego (requisições do `dev/<feature>.http`
  ou `curl` na app rodando com o código novo — `make -C dev up` reconstrói
  a imagem) e valide de novo; os painéis de erro/lentidão podem continuar
  vazios legitimamente.

## Passo 4 — Reportar

Devolva: arquivo e URL do dashboard (`http://localhost:3000/d/<uid>`), o
que foi criado/alterado, o resultado da validação (contagem de OK / SEM
DADOS / ERRO, explicando os SEM DADOS que restaram) e lembre que o JSON é
a fonte da verdade — mudanças feitas só pela UI se perdem.
