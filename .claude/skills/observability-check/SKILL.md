---
name: observability-check
description: >
  Use sempre que um endpoint REST for criado ou alterado, ou uma feature
  for concluída neste projeto Kotlin/Spring Boot, para verificar se ela
  está observável — métrica http.server.requests e traces OpenTelemetry
  cobrindo cada rota, status HTTP e logs corretos, e um dashboard Grafana
  da feature em dev/grafana/dashboards — criando o que faltar. Também é o
  passo final de implement-feature e interface-layer. Acionado por: "essa
  feature está monitorada?", "verifica a instrumentação do endpoint de
  pedidos", "tem dashboard pra feature de restaurantes?", "adicionei um
  parâmetro no GET /restaurantes, o monitoramento continua ok?", "garante
  que o novo endpoint aparece no Grafana", "checa a observabilidade antes
  de fechar a feature". NÃO use para escrever o controller/endpoint em si
  (interface-layer) nem a feature inteira (implement-feature — que chama
  esta skill no fim), para criar ou editar um dashboard sem checar
  instrumentação (grafana-dashboard), para gráficos/dashboards em
  HTML/artifact (dataviz), para revisar diff (team-code-review) nem para
  gerar testes (gen-tests). Produz: relatório por endpoint (métrica, trace,
  logs, dashboard, tráfego validado: OK/FALTA), o dashboard e o
  dev/<feature>.http criados quando faltavam, e sugestões de métricas de
  negócio para o usuário decidir.
allowed-tools: Read, Grep, Write, Edit, Bash, Skill, AskUserQuestion
---

# Verificação de observabilidade (endpoint/feature)

Garante que nenhum endpoint chegue ao fim da implementação sem
monitoramento: confere a instrumentação, a cobertura por dashboard e o
dado chegando de verdade ao LGTM. A decisão vem dos scripts e das queries
reais — não declare "monitorado" só lendo o código.

## Passo 0 — Carregar o checklist (obrigatório)

Leia `references/instrumentation-checklist.md`. Ele separa o que a stack
instrumenta sozinha (verificar que não foi quebrado) do que é decisão do
usuário (métricas de negócio).

## Passo 1 — Delimitar o escopo

Liste os endpoints atuais:

```bash
bash ${CLAUDE_SKILL_DIR}/scripts/list-endpoints.sh .
```

Se quem chamou informou a feature/os endpoints alterados (ex.:
`implement-feature`, `interface-layer`), foque neles; senão, use os
controllers alterados (`git status`/`git diff --name-only` em `*/infra/api/controller/*.kt`)
ou, sem alteração pendente, todos. Endpoint com caminho `?` (constante):
leia o arquivo e resolva o caminho à mão.

## Passo 2 — Revisar a instrumentação (seções A e B do checklist)

Leia o controller, o `@RestControllerAdvice` e os use cases chamados.
Para cada item violado, registre `arquivo:linha` + correção sugerida.
Não altere código de produção por conta própria: se esta skill foi chamada
por `implement-feature`/`interface-layer`, devolva o problema para a skill
da camada responsável; se foi chamada direto, apresente a correção e
pergunte antes de aplicar.

## Passo 3 — Cobertura por dashboard e requisições de dev

```bash
bash ${CLAUDE_SKILL_DIR}/scripts/check-dashboard-coverage.sh .
```

- `FALTA` → invoque a skill `grafana-dashboard` informando a feature, o
  título e a regex que cobre **todas** as rotas da feature (ex.:
  `/cozinhas(/.*)?`). Feature que já tem dashboard mas a rota nova não está
  coberta → peça à `grafana-dashboard` para ampliar o `feature_uri`.
- `AVISO ... sem dev/<feature>.http` → crie o arquivo com uma requisição
  por endpoint (seção D do checklist), com corpo de exemplo válido para
  POST/PUT.
- `AVISO ... não cobre nenhum endpoint` → rota renomeada/removida: avise o
  usuário (não apague dashboard sem confirmação).
- `CONFERIR` → resolva à mão (Passo 1) e confirme a cobertura.

Rode o script de novo até não haver `FALTA`.

## Passo 4 — Validar em runtime

1. Suba/atualize o ambiente com o código novo: `make -C dev up` (reconstrói
   a imagem). Se o Docker não estiver disponível, pule para o Passo 5 e
   reporte a validação como pendente — nunca como OK.
2. Gere tráfego chamando cada endpoint do `dev/<feature>.http` com `curl`
   (base `http://localhost:8080/algafood-api`), incluindo pelo menos um
   caso de erro esperado (ex.: id inexistente → 404) para exercitar o
   status.
3. Aguarde a exportação (~15 s; métricas saem a cada 10 s) e confira que
   cada rota aparece:
   ```bash
   curl -s http://localhost:3000/api/datasources/proxy/uid/prometheus/api/v1/query \
     --data-urlencode 'query=sum by (method, uri, status) (http_server_requests_milliseconds_count{job="algafood-api", uri=~"<regex da feature>"})'
   ```
   Rota sem série depois do tráfego = instrumentação quebrada → volte ao
   Passo 2.
4. Valide o dashboard da feature (sem `ERRO`; `SEM DADOS` só é aceitável em
   painéis de erro/lentidão):
   ```bash
   bash .claude/skills/grafana-dashboard/scripts/validate-dashboard.sh dev/grafana/dashboards/algafood-<feature>.json
   ```

## Passo 5 — Relatório

Uma tabela por endpoint — `Método Rota | Métrica | Trace | Status/erros |
Dashboard | Tráfego validado` com OK/FALTA/PENDENTE — seguida de: problemas
de instrumentação encontrados (Passo 2), arquivos criados (dashboard,
`.http`), URL do dashboard (`http://localhost:3000/d/algafood-<feature>`)
e as sugestões de métricas/spans de negócio (seção C) para o usuário
decidir. Nunca encerre com endpoint em `FALTA` sem dizer explicitamente o
que falta e por quê.
