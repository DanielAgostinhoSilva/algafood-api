# algafood-api

API REST de um sistema de delivery de comida (restaurantes, cozinhas, cidades,
pedidos...), construída durante o curso **Especialista REST (ESR) da AlgaWorks**.

O curso original é feito em **Java**; este projeto refaz o curso em **Kotlin**,
com o objetivo de aprender a linguagem em um projeto que aborda REST a fundo.
Além do conteúdo do curso, o projeto adota **Clean Architecture + DDD**,
observabilidade com **OpenTelemetry** e um padrão rígido de testes.

---

## Sumário

- [Stack](#stack)
- [Pré-requisitos](#pré-requisitos)
- [Como rodar](#como-rodar)
- [Comandos do Makefile](#comandos-do-makefile)
- [Estrutura do projeto](#estrutura-do-projeto)
- [Arquitetura](#arquitetura)
- [Banco de dados e migrations](#banco-de-dados-e-migrations)
- [Observabilidade](#observabilidade)
- [Configuração (variáveis de ambiente)](#configuração-variáveis-de-ambiente)
- [Testes e cobertura](#testes-e-cobertura)
- [Dependências e o porquê de cada uma](#dependências-e-o-porquê-de-cada-uma)
- [Padrão de commits](#padrão-de-commits)
- [Skills do Claude Code](#skills-do-claude-code)

---

## Stack

| Item | Versão |
|---|---|
| Kotlin | 2.4.21 |
| Java (toolchain) | 21 |
| Spring Boot | 4.2.0 |
| Gradle | Kotlin DSL (`build.gradle.kts`), via wrapper |
| Banco de dados | MySQL 8.4 |
| Migrations | Flyway |
| Observabilidade | OpenTelemetry (OTLP) + Grafana LGTM |
| Testes | JUnit 5, kotlin.test, MockK, MySQL de teste (Docker), JaCoCo |

---

## Pré-requisitos

- **JDK 21** (o Gradle usa toolchain; se não houver um JDK 21 instalado, ele avisa).
- **Docker** com Docker Compose (para MySQL, Grafana/LGTM e a própria aplicação).
- **make** (opcional, mas recomendado: atalhos em `dev/Makefile`).
  No Windows, o Makefile funciona tanto pelo PowerShell quanto pelo Git Bash.

---

## Como rodar

### Opção 1 — tudo no Docker (recomendado)

```bash
cd dev
make dev        # build da imagem, sobe MySQL + LGTM + app e acompanha o log da app
```

| Serviço | Endereço |
|---|---|
| API | http://localhost:8080/algafood-api |
| Health check | http://localhost:8080/algafood-api/actuator/health |
| Grafana | http://localhost:3000 (sem login) |
| MySQL | `localhost:3306` — usuário `algafood` / senha `algafood` (root: `root`) |
| Debug remoto (JDWP) | `localhost:5005` |

**Debug pela IDE:** no IntelliJ, *Run > Edit Configurations > Remote JVM Debug*,
host `localhost`, porta `5005`. A aplicação sobe sem esperar o debugger
(`suspend=n`); para depurar a inicialização, troque para `suspend=y` em
`dev/docker-compose.yaml`.

### Opção 2 — aplicação pela IDE / Gradle, infraestrutura no Docker

```bash
cd dev
docker compose up -d mysql lgtm   # só o banco e o Grafana/LGTM
make run                          # ou rode a classe Application pela IDE
```

Os valores padrão do `application.yaml` já apontam para `localhost:3306`.
Para enviar traces/métricas/logs ao Grafana nesse modo, defina
`OTEL_EXPORT_ENABLED=true` (veja [Configuração](#configuração-variáveis-de-ambiente)).

> Se o container `algafood-api` estiver rodando, a porta 8080 estará ocupada.
> Derrube-o (`docker stop algafood-api`) ou rode localmente com `SERVER_PORT=8081`.

---

## Comandos do Makefile

Rode de dentro de `dev/` (`make <alvo>`) ou da raiz (`make -C dev <alvo>`).
`make help` lista todos.

| Alvo | O que faz |
|---|---|
| **Aplicação local** | |
| `make build` | Compila e roda os testes (`gradle build`) |
| `make test` | Roda os testes |
| `make coverage` | Testes + verificação de cobertura JaCoCo (padrão do time) |
| `make test-db` | Sobe só o MySQL de teste (porta 3307), para rodar os testes pela IDE |
| `make test-db-reset` | Recria o MySQL de teste do zero |
| `make run` | Sobe a aplicação local (`gradle bootRun`) |
| `make clean` | Limpa o build |
| **Docker** | |
| `make up` | Build da imagem (com cache) e sobe os containers |
| `make dev` | Igual ao `up` e já acompanha só o log da aplicação (Ctrl+C sai do log; os containers continuam) |
| `make down` | Derruba os containers (os dados do MySQL são mantidos) |
| `make restart` | Derruba e sobe de novo, **sem** rebuild |
| `make rebuild` | Rebuild da imagem do zero (sem cache) e sobe |
| `make logs` | Acompanha os logs de todos os containers |
| `make ps` | Status dos containers |
| `make health` | Consulta o health check do actuator |
| **Observabilidade** | |
| `make lgtm` | Sobe só o LGTM (para rodar a app pela IDE exportando para ele) |
| `make grafana` | Abre o Grafana no navegador |
| `make dashboards` | Recarrega os dashboards de `dev/grafana/dashboards` |
| **Outros** | |
| `make hooks` | Ativa os git hooks de `.githooks` |

Para **apagar o banco** e começar do zero: `docker compose down -v` (dentro de `dev/`).

---

## Estrutura do projeto

```
algafood-api/
├── build.gradle.kts              # build, dependências e regras de cobertura
├── CLAUDE.md                     # contexto do projeto para o Claude Code
├── .githooks/                    # hook de Conventional Commits
├── .claude/skills/               # skills do Claude Code (convenções de cada camada)
├── dev/
│   ├── docker-compose.yaml       # app + MySQL + Grafana LGTM
│   ├── Dockerfile                # imagem de desenvolvimento (com debug remoto)
│   ├── Makefile                  # atalhos de desenvolvimento
│   ├── *.http                    # requisições prontas (HTTP Client do IntelliJ)
│   ├── http-client.env.json      # variáveis dos arquivos .http
│   └── grafana/                  # dashboards provisionados
└── src/
    ├── main/
    │   ├── kotlin/br/com/algawork/algafood/
    │   │   ├── Application.kt
    │   │   ├── shared/config/    # configuração compartilhada (observabilidade)
    │   │   ├── <feature>/        # núcleo, uma pasta por feature (ex.: cozinha)
    │   │   │   ├── domain/          # regras de negócio + portas
    │   │   │   └── application/     # casos de uso
    │   │   └── infra/            # todos os adapters, por tipo
    │   │       ├── api/             # API REST (entrada)
    │   │       │   ├── controller/
    │   │       │   ├── model/           # DTOs de request/response
    │   │       │   ├── mapper/          # DTO <-> command/result
    │   │       │   └── exceptionhandler/ # @RestControllerAdvice + Problem
    │   │       ├── listener/        # consumidores de mensageria (entrada)
    │   │       ├── persistence/     # banco (saída)
    │   │       │   ├── model/           # entidades JPA (CozinhaJpaEntity...)
    │   │       │   ├── repository/      # Spring Data + adapters das portas
    │   │       │   └── mapper/          # domínio <-> JPA
    │   │       └── client/          # APIs de serviços externos (saída)
    │   └── resources/
    │       ├── application.yaml
    │       ├── logback-spring.xml
    │       └── db/migration/     # migrations do Flyway
    └── test/
        ├── kotlin/...            # testes no mesmo pacote da classe testada
        └── resources/application-test.yaml
```

---

## Arquitetura

O projeto segue **Clean Architecture + DDD** na visão **Ports and Adapters**
(arquitetura hexagonal):

- O **núcleo** — domínio e aplicação — fica **por feature** (`cozinha`,
  `cidade`, `restaurante`...).
- **Todo adapter**, de entrada ou de saída, fica num **pacote único,
  `infra`**, organizado pelo tipo de adapter (`api`, `persistence`,
  `client`, `listener`...) e, dentro dele, pelo tipo de classe.

| Camada | Pacote | Responsabilidade | Pode depender de |
|---|---|---|---|
| Domínio | `<feature>.domain` | Entidades, Value Objects, regras de negócio, portas (ex.: `CozinhaRepository`) | Nada (só Kotlin e `java.*`) |
| Aplicação | `<feature>.application` | Casos de uso e application services: orquestram o domínio, sem regra de negócio própria | `domain` |
| Infraestrutura | `infra.<adapter>` | Adapters de entrada (API REST, listeners) e de saída (JPA, clients externos) | `domain`, `application`, frameworks |

**Adapters de entrada × de saída.** Os dois ficam em `infra`, mas com papéis
diferentes:

- **Entrada** (`infra.api`, `infra.listener`): algo de fora aciona a
  aplicação. O adapter só converte a entrada e chama um caso de uso — nunca
  tem regra de negócio.
- **Saída** (`infra.persistence`, `infra.client`): a aplicação aciona algo
  de fora, por meio de uma **porta** (interface) que o próprio núcleo
  declarou. O adapter implementa essa porta.

**As portas ficam no núcleo, não em `infra`.** É o núcleo que define do que
precisa (`CozinhaRepository`); a `infra` só fornece a implementação. É isso
que mantém o domínio sem depender de framework.

**Por que um `infra` único, em vez de um por feature:** repetir
`cozinha/infrastructure/persistence/...` em toda feature duplica a mesma
árvore técnica. Agrupando por tecnologia, tudo que é HTTP ou JPA fica num
lugar só, e a feature de cada classe aparece no nome (`CozinhaController`,
`CozinhaJpaEntity`, `JpaCozinhaRepository`). Os subpacotes de `infra.api`
(`controller`, `model`, `exceptionhandler`) são os mesmos que o curso usa no
pacote `api`.

> Na literatura, a camada de apresentação se chama "interface", mas
> `interface` é palavra reservada em Kotlin e não pode ser nome de pacote —
> por isso ela é `infra.api`.

Pontos importantes:

- **O domínio não conhece frameworks.** Nada de Spring, JPA ou Jackson nas
  entidades de domínio.
- **Entidade de domínio ≠ entidade JPA.** A persistência usa classes próprias
  (ex.: `CozinhaJpaEntity`), convertidas de/para o domínio por um mapper.
- **Entidades JPA usam `val`.** São montadas pelo mapper a partir do domínio;
  uma atualização gera uma nova instância que o Hibernate aplica com `merge`.
  O Hibernate grava os campos por reflexão, então não precisa de setters.
- **Erros da API** seguem um modelo único `Problem` (RFC 7807).

As convenções detalhadas de cada camada estão em
`.claude/skills/<camada>-layer/references/`.

---

## Banco de dados e migrations

- **MySQL 8.4**, rodando no Docker (`dev/docker-compose.yaml`), com os dados
  persistidos no volume `mysql-data`.
- **O schema é responsabilidade exclusiva do Flyway.** O Hibernate roda com
  `ddl-auto: validate`: não cria nem altera tabelas, só confere na subida se as
  entidades batem com o banco. Se faltar uma migration, a aplicação não sobe —
  e o erro aparece logo, em vez de em tempo de execução.

### Migrations

Ficam em `src/main/resources/db/migration`, no formato
`V<versão>__<descrição>.sql` (ex.: `V001__create_cozinha.sql`), e rodam
automaticamente quando a aplicação sobe.

> **Uma migration que já foi comitada nunca é editada.** O Flyway guarda o
> checksum de cada migration aplicada e recusa subir se ela mudar
> (`validate-on-migrate`). Qualquer ajuste vira uma nova versão (`V002__...`).

O comando `flyway clean` (apaga o schema inteiro) está bloqueado por
configuração (`clean-disabled: true`).

### Identificadores (UUID)

- Os ids são **UUID v7** (ordenados pelo tempo), **gerados pela entidade de
  domínio** — não pelo banco. Por isso não existe `auto_increment`.
- São gravados como **`binary(16)`**: metade do espaço de um `char(36)` e
  índice da chave primária mais leve. Como o InnoDB ordena a tabela fisicamente
  pela PK, um UUID ordenado pelo tempo evita a fragmentação que um UUID
  aleatório (v4) causaria.
- Para ler/filtrar no MySQL:

  ```sql
  select BIN_TO_UUID(id) as id, nome from cozinha;
  select * from cozinha where id = UUID_TO_BIN('0193b5a2-7c1e-7d3f-9a4b-1c2d3e4f5a6b');
  ```

- Na entidade JPA, o id leva `@JdbcTypeCode(SqlTypes.BINARY)`, que fixa o tipo
  `binary(16)` de forma explícita, sem depender do padrão do dialeto.
- Em carga de dados escrita em SQL (sem domínio para gerar o id), use
  `uuid_to_bin(uuid())`: o MySQL não tem função nativa de UUID v7, e o v1 do
  `UUID()` é único e lido normalmente pela aplicação. Não use o `swap_flag`
  (`uuid_to_bin(uuid(), 1)`): ele reordena os bytes e o Hibernate leria outro UUID.

---

## Observabilidade

A aplicação exporta **traces, métricas e logs** via **OTLP/HTTP** para o
container **Grafana LGTM** (`grafana/otel-lgtm`), que já reúne:

| Sinal | Ferramenta no LGTM |
|---|---|
| Traces | Tempo |
| Métricas | Prometheus |
| Logs | Loki |
| Visualização | Grafana — http://localhost:3000 |

A exportação vem **desligada por padrão** (para rodar local e nos testes sem
coletor). No Docker ela já é ligada pelo `docker-compose.yaml`
(`OTEL_EXPORT_ENABLED=true`).

O que é instrumentado:

- **Requisições HTTP:** spans e a métrica `http.server.requests`, com histograma
  de latência (permite calcular p95/p99).
- **Queries no banco:** um span por query (via `datasource-micrometer`). Só o
  span da query — sem span de conexão nem de leitura do result set — e **sem os
  valores dos parâmetros**: o SQL aparece com `?`, para não vazar dado sensível.
- **Logs:** enviados ao Loki com `traceId`/`spanId`, permitindo ir do log ao trace.
- **JVM:** memória, threads, GC etc.

Detalhes que valem saber:

- Requisições aos endpoints do **actuator** (health check, métricas) são
  **ignoradas** nos traces e métricas, para não poluir com ruído
  (`shared.config.ActuatorObservationFilter`).
- O `traceId`/`spanId` aparece também no log do console.

### Dashboards

Versionados em `dev/grafana/dashboards` e carregados automaticamente na pasta
**Algafood** do Grafana:

| Dashboard | Conteúdo |
|---|---|
| `algafood-overview` | Visão geral da aplicação |
| `algafood-http` | Tráfego, latência e erros HTTP |
| `algafood-jvm` | Métricas da JVM |
| `algafood-logs` | Logs |
| `algafood-traces` | Traces |

Depois de editar um JSON, rode `make dashboards` para recarregar.

---

## Configuração (variáveis de ambiente)

Todas têm valor padrão no `application.yaml`, pensado para rodar localmente
com o MySQL do Docker.

| Variável | Padrão | Descrição |
|---|---|---|
| `DB_HOST` | `localhost` | Host do MySQL (no Docker: `mysql`) |
| `DB_PORT` | `3306` | Porta do MySQL |
| `DB_NAME` | `algafood` | Nome do banco (criado automaticamente se não existir) |
| `DB_USERNAME` | `algafood` | Usuário do banco |
| `DB_PASSWORD` | `algafood` | Senha do banco |
| `DB_POOL_MAX_SIZE` | `10` | Máximo de conexões no pool (Hikari) |
| `DB_POOL_MIN_IDLE` | `2` | Mínimo de conexões ociosas no pool |
| `JPA_DDL_AUTO` | `validate` | Modo de schema do Hibernate |
| `JPA_SHOW_SQL` | `false` | Imprime o SQL gerado no console |
| `FLYWAY_ENABLED` | `true` | Roda as migrations na subida |
| `OTEL_EXPORT_ENABLED` | `false` | Liga a exportação de traces, métricas e logs |
| `OTEL_EXPORTER_OTLP_ENDPOINT` | `http://localhost:4318` | Endereço do coletor OTLP/HTTP |
| `OTEL_TRACES_SAMPLING` | `1.0` | Fração das requisições com trace (1.0 = todas) |
| `APP_ENVIRONMENT` | `local` | Ambiente informado nos sinais (`deployment.environment.name`) |
| `SERVER_PORT` | `8080` | Porta HTTP (propriedade padrão do Spring) |

A API responde sob o context path `/algafood-api`.

---

## Testes e cobertura

```bash
make test        # roda os testes
make coverage    # testes + verificação de cobertura
```

**Régua de cobertura (JaCoCo), verificada no build:**

| Métrica | Mínimo |
|---|---|
| Linha (LINE) | 100% |
| Instrução (INSTRUCTION) | 100% |
| Branch, Método, Classe, Complexidade | 90% |

**Convenções dos testes:**

- Arquivo `ClasseTest.kt`, no **mesmo pacote** da classe testada.
- Nome da função em inglês, no formato `shouldDoXWhenY`, e `@DisplayName`
  em português descrevendo o cenário.
- Corpo estruturado em `// given`, `// when`, `// then`.
- Testes unitários **não sobem o contexto do Spring**; dependências são
  isoladas com **MockK** (`@MockK` / `@InjectMockKs`). Nada de Mockito.
- Asserções com `kotlin.test`.

**Banco nos testes:** o teste que sobe o contexto da aplicação
(`ApplicationTests`) usa o perfil `test` (`src/test/resources/application-test.yaml`),
apontando para um **MySQL dedicado aos testes**: o serviço `mysql-test` do
`dev/docker-compose.yaml` (porta 3307, banco `algafood_test`, dados em memória
via tmpfs). As migrations do Flyway rodam nele e o Hibernate valida o schema,
no mesmo MySQL da produção (o H2 não aceita o SQL específico do MySQL que as
migrations usam).

`make test`, `make coverage` e `make build` sobem esse container antes de rodar.
Para rodar os testes pela IDE, suba-o uma vez com `make test-db`;
`make test-db-reset` recria o banco do zero.

---

## Dependências e o porquê de cada uma

### Plugins do Gradle

| Plugin | Por quê |
|---|---|
| `kotlin("jvm")` | Compila Kotlin para a JVM. É a base do projeto. |
| `kotlin("plugin.spring")` | Em Kotlin as classes são `final` por padrão, mas o Spring precisa estendê-las para criar proxies (`@Configuration`, `@Transactional`, `@Service`...). Este plugin abre automaticamente as classes com anotações do Spring. |
| `kotlin("plugin.jpa")` | O JPA/Hibernate exige um construtor sem argumentos para instanciar as entidades ao ler do banco. Em Kotlin a classe normalmente só tem o construtor com as propriedades; o plugin gera o construtor sem argumentos para classes `@Entity`, `@Embeddable` e `@MappedSuperclass`. |
| `allOpen { ... }` (configuração) | Complementa o `plugin.jpa`: abre as classes JPA (`@Entity`, `@MappedSuperclass`, `@Embeddable`) para o Hibernate conseguir criar proxies de carregamento *lazy*. |
| `org.springframework.boot` | Empacota a aplicação num jar executável (`bootJar`) e adiciona a task `bootRun`. |
| `io.spring.dependency-management` | Importa o BOM do Spring Boot: as versões das dependências gerenciadas pelo Boot não precisam ser declaradas, e todas ficam compatíveis entre si. |
| `jacoco` | Mede a cobertura dos testes e reprova o build abaixo da régua do time. |

**Opções do compilador Kotlin:**

| Opção | Por quê |
|---|---|
| `-Xjsr305=strict` | Faz o Kotlin respeitar as anotações de nulidade das APIs Java do Spring. Um método Java marcado como "pode retornar nulo" passa a ser `T?` em Kotlin, e o compilador obriga a tratar o nulo. |
| `-Xemit-jvm-type-annotations` | Grava as anotações de tipo no bytecode, para que bibliotecas que leem anotações em tipos genéricos (ex.: validação em `List<@NotBlank String>`) as enxerguem. |

### Aplicação (`implementation`)

| Dependência | Por quê |
|---|---|
| `spring-boot-starter-webmvc` | Base da API REST: Spring MVC, servidor Tomcat embutido e serialização JSON das requisições e respostas. |
| `spring-boot-starter-validation` | Bean Validation (Hibernate Validator): valida a entrada da API com anotações como `@NotBlank`, `@Size` e `@Valid`. |
| `spring-boot-starter-data-jpa` | Persistência: JPA com Hibernate, Spring Data JPA (repositórios) e o pool de conexões HikariCP. |
| `spring-boot-starter-flyway` | Executa as migrations do Flyway na subida da aplicação, antes do Hibernate validar o schema. |
| `flyway-mysql` | Desde o Flyway 10, o suporte a cada banco vem em um módulo separado. Sem ele, o Flyway não sabe trabalhar com MySQL. |
| `kotlin-reflect` | O Spring e o Jackson usam reflexão do Kotlin para entender construtores, parâmetros com valor padrão e nulidade das classes Kotlin. |
| `jackson-module-kotlin` | Ensina o Jackson (JSON) a trabalhar com Kotlin: desserializa pelo construtor primário (permite `val` e `data class` sem construtor vazio) e respeita valores padrão e nulidade. O pacote `tools.jackson` é o do Jackson 3, usado pelo Spring Boot 4. |
| `spring-boot-starter-actuator` | Endpoints operacionais (`/actuator/health`, `/info`, `/metrics`) e a integração com o Micrometer, base das métricas e dos traces. |
| `spring-boot-starter-opentelemetry` | Configura o OpenTelemetry: Micrometer Tracing com a ponte para o OTel e a exportação OTLP de traces, métricas e logs. |
| `opentelemetry-logback-appender-1.0` | Appender do Logback que envia os logs da aplicação via OTLP (para o Loki), com o `traceId` de cada log. Não é gerenciado pelo BOM do Boot: a versão é mantida alinhada à do OpenTelemetry que o Boot usa. |
| `datasource-micrometer-spring-boot` | O Spring não instrumenta JDBC sozinho. Esta biblioteca envolve o `DataSource` e cria um span para cada query, para o tempo do banco aparecer no trace da requisição. |
| `datasource-micrometer-opentelemetry` | Módulo opcional da biblioteca acima: gera os atributos no padrão do OpenTelemetry (`db.query.text`, `db.system.name`...) e nomes de span legíveis (ex.: `SELECT cozinha`). Também liga o *sanitize*, que troca literais do SQL por `?`. |

### Somente em desenvolvimento / execução

| Dependência | Escopo | Por quê |
|---|---|---|
| `spring-boot-devtools` | `developmentOnly` | Reinicia a aplicação automaticamente quando o código é recompilado, agilizando o desenvolvimento. Não entra no jar de produção. |
| `mysql-connector-j` | `runtimeOnly` | Driver JDBC do MySQL. É `runtimeOnly` porque o código nunca o referencia diretamente — só é necessário em execução. |

### Testes

| Dependência | Escopo | Por quê |
|---|---|---|
| `kotlin-test-junit5` | `testImplementation` | JUnit 5 com as asserções idiomáticas do Kotlin (`assertEquals`, `assertFailsWith`, `assertIs`...). |
| `mockk` | `testImplementation` | Biblioteca de mocks feita para Kotlin: mocka classes `final` (padrão em Kotlin), `object`, funções top-level e coroutines. Substitui o Mockito, que não lida bem com essas características. |
| `spring-boot-starter-webmvc-test` | `testImplementation` | Suporte a testes da camada web (MockMvc etc.). |
| `spring-boot-starter-validation-test` | `testImplementation` | Suporte a testes de validação. |
| `spring-boot-starter-actuator-test` | `testImplementation` | Suporte a testes do actuator e das métricas. |
| `spring-boot-starter-data-jpa-test` | `testImplementation` | Suporte a testes de persistência (`@DataJpaTest`, `TestEntityManager`). |
| `spring-boot-starter-flyway-test` | `testImplementation` | Suporte ao Flyway nos testes, para as migrations rodarem no banco de teste. |
| `junit-platform-launcher` | `testRuntimeOnly` | Necessário para o Gradle executar os testes na plataforma do JUnit 5. |

---

## Padrão de commits

Os commits seguem **[Conventional Commits](https://www.conventionalcommits.org/pt-br/v1.0.0/)**,
validados por um hook versionado em `.githooks/commit-msg`:

```
<tipo>[escopo opcional][!]: <descrição>
```

Tipos aceitos: `feat`, `fix`, `build`, `chore`, `ci`, `docs`, `style`,
`refactor`, `perf`, `test`, `revert`. Exemplo:
`feat(cozinha): cria tabela cozinha e a entidade JPA de persistência`.

O Git não ativa hooks versionados sozinho; ative uma vez por clone:

```bash
make hooks        # ou: bash .githooks/install.sh
```

---

## Skills do Claude Code

O projeto usa o [Claude Code](https://claude.com/claude-code) como apoio, com
skills em `.claude/skills/` que documentam e aplicam as convenções do time:

| Skill | Para quê |
|---|---|
| `implement-feature` | Implementa uma feature completa, do domínio à API, delegando cada camada |
| `domain-layer` | Entidades, Value Objects, regras de negócio e portas do domínio |
| `application-layer` | Casos de uso, commands, queries e results |
| `infrastructure-layer` | Entidades JPA, mappers, repositórios e clients externos |
| `interface-layer` | Controllers REST, DTOs e tratamento de erros (`Problem`) |
| `gen-tests` | Gera testes e valida convenções e cobertura por script |
| `observability-check` | Verifica se um endpoint/feature está instrumentado e com dashboard |
| `grafana-dashboard` | Cria e altera os dashboards provisionados |
| `team-code-review` | Revisão de código com o checklist do time |
| `commit-push` | Commit e push garantindo o hook de Conventional Commits |
| `pendency-triage` | Levanta e classifica TODOs/FIXMEs |
| `skill-triage` | Avalia se um pedido deve virar uma skill nova |

O arquivo `CLAUDE.md` guarda o contexto do projeto para o Claude Code.
