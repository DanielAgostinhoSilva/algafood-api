# Checklist de observabilidade por feature/endpoint

Como a stack funciona (para saber o que é automático e o que não é):
Spring Boot 4.2 + `spring-boot-starter-opentelemetry` (Micrometer Observation
→ OTLP). Todo request a um `@RestController` gera **automaticamente** a
métrica `http.server.requests` e um span de servidor; logs do Logback saem
via OTLP com `trace_id`/`span_id` quando logados dentro da requisição.
Requisições a `/actuator/**` são descartadas (`ActuatorObservationFilter`).
Detalhes de nomes de métricas/atributos: `grafana-dashboard/references/dashboard-conventions.md`.

## A. Instrumentação automática — verifique que não foi quebrada

1. **Endpoint é um `@RestController` comum** fora de `/actuator` → métrica e
   trace automáticos. Nada a adicionar.
2. **Status HTTP reflete o resultado**: erro de negócio não pode virar `200`
   com corpo de erro (some da taxa de erro), nem exception esperada virar
   `500` (infla a taxa de erro 5xx). Exceptions de domínio/aplicação têm
   `@ExceptionHandler` no `@RestControllerAdvice` com o status correto (ver
   `interface-layer/references/interface-conventions.md`).
3. **Sem `try/catch` no controller engolindo exception** — além de violar a
   convenção, esconde o erro do span (`status=error`) e da métrica.
4. **Cardinalidade**: o rótulo `uri` usa o padrão da rota (`/cozinhas/{id}`).
   Nunca crie métrica/tag customizada com valor livre (id, e-mail, URL
   completa, mensagem) — explode o Prometheus.

## B. Logs

5. Logger SLF4J por classe (`private val log = LoggerFactory.getLogger(javaClass)`
   ou em `companion object`), nunca `println`.
6. Erro inesperado é logado **com a exception** (`log.error("...", ex)`) em
   um único lugar (o handler genérico do advice), não em cada camada.
7. **Sem dado sensível** em log: senha, token, CPF, cartão, e-mail completo
   (OWASP A09).
8. Mensagens de negócio relevantes em `INFO` com identificadores (ex.: id do
   pedido), não o objeto inteiro.

## C. Métricas/spans de negócio — sugestão, decisão do usuário

9. Se a feature tem uma operação de negócio que alguém vai querer
   acompanhar (ex.: pedido confirmado/cancelado, pagamento recusado),
   **sugira** no relatório — não implemente sem aprovação:
   - span + timer: `Observation.createNotStarted("algafood.<feature>.<operacao>", observationRegistry).lowCardinalityKeyValue("resultado", "...").observe { ... }`
     com `ObservationRegistry` injetado no construtor (não use `@Observed`:
     exige AOP/AspectJ, que o projeto não tem);
   - contador: `Counter.builder("algafood.<feature>.<evento>").tag(...).register(meterRegistry)`.
   - Prefixo `algafood.`, tags de baixa cardinalidade, teste com
     `SimpleMeterRegistry`/`TestObservationRegistry`.
   Se o usuário aprovar, o código vai pela skill da camada certa
   (`application-layer`), e o painel pela `grafana-dashboard`.

## D. Dashboard e tráfego

10. Todo endpoint coberto pela constante `feature_uri` de um dashboard de
    feature (`scripts/check-dashboard-coverage.sh`).
11. `dev/<feature>.http` com uma requisição por endpoint (padrão de
    `dev/actuator.http`), usando `{{apiUrl}}` de
    `dev/http-client.env.json` (`"apiUrl": "http://localhost:8080/algafood-api"`
    — adicione a chave se não existir; não altere o `baseUrl` do actuator).
12. Validado em runtime: com tráfego gerado, a métrica aparece com o `uri`
    de cada endpoint e o `validate-dashboard.sh` não tem `ERRO`.
