# Convenções de dashboards Grafana (LGTM local)

## Onde ficam e como carregam

- JSONs versionados em `dev/grafana/dashboards/` (um arquivo por dashboard),
  provisionados na pasta **Algafood** do Grafana por
  `dev/grafana/provisioning/dashboards/algafood.yaml`.
- Depois de criar/editar/remover um JSON, rode
  `bash ${CLAUDE_SKILL_DIR}/scripts/reload-dashboards.sh` (ou
  `make -C dev dashboards`). O reload automático por intervalo **não
  funciona** com volume do Docker Desktop no Windows — não espere ele.
- Grafana em `http://localhost:3000` (usuário `admin`/`admin`, acesso
  anônimo como Admin). Subir: `make -C dev up` (app + LGTM) ou
  `make -C dev lgtm` (só o LGTM).
- O LGTM não persiste dados entre reinícios: depois de recriar o container,
  é normal tudo aparecer "SEM DADOS" até haver tráfego novo.

## Dashboards existentes

| Arquivo | uid | Escopo |
|---|---|---|
| `algafood-overview.json` | `algafood-overview` | Saúde geral da aplicação |
| `algafood-http.json` | `algafood-http` | Todos os endpoints HTTP (RED) |
| `algafood-jvm.json` | `algafood-jvm` | Runtime (memória, CPU, threads, GC) |
| `algafood-logs.json` | `algafood-logs` | Logs (Loki) |
| `algafood-traces.json` | `algafood-traces` | Traces (Tempo) |
| `algafood-<feature>.json` | `algafood-<feature>` | Um por feature com endpoint (gerado pelo template) |

Não crie dashboard por endpoint isolado: o escopo é **por feature**
(bounded context, o segmento de pacote `br.com.algawork.algafood.<feature>`).
Endpoint novo de uma feature que já tem dashboard → ajuste a constante
`feature_uri` do dashboard existente se o novo caminho não estiver coberto.

## Identidade e navegação (obrigatório em todo dashboard)

- `uid`: `algafood-<nome>` (estável — links e bookmarks dependem dele);
  `title`: `Algafood · <Nome>`.
- `tags` inclui `algafood` (é o que monta o menu de links no topo) e
  `feature` para dashboards de feature.
- `links`: `[{ "type": "dashboards", "tags": ["algafood"], "includeVars":
  true, "keepTime": true, "title": "Algafood" }]`.
- `refresh: "10s"`, `time: now-30m`, `graphTooltip: 1`, `schemaVersion: 39`.

## Datasources (uids fixos do LGTM)

`prometheus`, `loki`, `tempo` — sempre referenciados por
`{ "type": "...", "uid": "..." }`, nunca por nome.

## Sinais disponíveis (nomes reais)

### Métricas (Prometheus) — todas com `job="algafood-api"`, `service_name`, `deployment_environment_name`

- HTTP (Micrometer `http.server.requests`, em **milissegundos**):
  `http_server_requests_milliseconds_count` / `_sum` / `_bucket` (le) /
  `http_server_requests_max_milliseconds`. Rótulos: `method`, `uri`
  (padrão da rota **sem** context-path, ex. `/cozinhas/{id}`; rota
  inexistente vira `/**`), `status`, `outcome`, `exception`, `error`.
  Os buckets existem porque `management.metrics.distribution.percentiles-histogram.http.server.requests=true`.
- JVM/processo: `jvm_memory_used_bytes` (area=heap|nonheap, id),
  `jvm_memory_max_bytes`, `jvm_memory_committed_bytes`, `jvm_threads_live`,
  `jvm_threads_daemon`, `jvm_threads_peak`, `jvm_threads_states` (state),
  `jvm_gc_overhead`, `jvm_gc_memory_allocated_bytes_total`,
  `process_cpu_usage`, `system_cpu_usage`, `process_uptime_milliseconds`.
- Logs: `logback_events_total` (level).
- Requisições ao `/actuator/**` **não** geram métrica nem trace
  (`ActuatorObservationFilter`).

### Logs (Loki)

- Seletor: `{service_name="algafood-api", deployment_environment_name=~"$env"}`.
- Metadados estruturados filtráveis com `| campo=~"..."`: `severity_text`
  (INFO/WARN/ERROR), `code_namespace` (classe que logou — use
  `code_namespace=~"br.com.algawork.algafood.<feature>.*"` para logs da
  feature — isso pega domain/application; os adapters (controller,
  persistência...) ficam em `br.com.algawork.algafood.infra.*` e se
  distinguem pelo nome da classe, então para incluí-los use uma
  alternância no mesmo regex:
  `code_namespace=~"br.com.algawork.algafood.(<feature>[.].*|infra[.].*[.]<Feature>.*)"`,
  ex.: `(cozinha[.].*|infra[.].*[.](Jpa)?Cozinha.*)`), `code_function`, `trace_id`/`span_id` (quando logado dentro de
  uma requisição).

### Traces (Tempo, TraceQL)

- Recurso: `resource.service.name="algafood-api"`.
- Atributos do span HTTP (convenção Micrometer, **não** a semântica OTel
  `http.route`): `span.uri`, `span.method`, `span.status`, `span.outcome`,
  `span.http.url`. Filtro de feature: `span.uri=~"$feature_uri"`.
- Intrínsecos: `status=error`, `duration > 500ms`.

## Queries: regras

- Taxa: `rate(...[$__rate_interval])`; totais no período:
  `increase(...[$__range])` com `"instant": true`.
- Percentis: `histogram_quantile(q, sum by (le[, ...]) (rate(..._bucket[$__rate_interval])))`.
- Razões (taxa de erro): proteja divisão por zero com `(... > 0)` e termine
  com `or vector(0)` para o stat não ficar "No data" sem tráfego.
- Unidades: latência `ms` (as métricas já são ms), taxa `reqps`, razão
  `percentunit`, memória `bytes`.
- Variáveis padrão: `env` (query `label_values(process_uptime_milliseconds{job="algafood-api"}, deployment_environment_name)`, `allValue: ".*"`).
  Dashboards de feature: constante oculta `feature_uri` + `uri` (endpoints
  da feature, `allValue` = a mesma regex de `feature_uri`).
- Strings dentro do JSON: aspas escapadas (`\"`). Evite barra invertida em
  regex (use `.` em vez de `\.`) — simplifica o escape e a validação.

## Layout

Grade de 24 colunas. Linha de stats (`h: 4`) no topo, depois séries
temporais em pares (`w: 12, h: 8`), tabelas e logs em largura total. Use
`row` para separar seções quando houver mais de ~6 painéis. Cores de
status: 2xx verde, 4xx laranja, 5xx vermelho.
