# algafood-api

> Arquivo mantido pelo Claude: é o contexto que toda sessão nova carrega.
> Quando uma decisão nova for tomada ou o curso avançar, o Claude atualiza
> este arquivo — eu não preciso editá-lo.

## Contexto: projeto de aprendizado

Estou **aprendendo Kotlin**. Este projeto é o curso **Especialista REST (ESR) da
AlgaWorks**, que originalmente é feito em Java, refeito por mim em **Kotlin** para
aprender a linguagem num projeto que aborda bem REST. Também estou aprendendo na
prática JPA/Hibernate, Flyway e Clean Architecture + DDD.

Preciso de **apoio didático**, não só de código pronto.

## Como me ajudar

- **Responda sempre em português brasileiro.** Termos técnicos e código podem
  ficar como estão.
- **Explique o "porquê"**, de forma breve e direta, sempre que aparecer:
  - algo próprio do Kotlin (`val`/`var`, null safety, `data class`,
    `value class`, extension functions, `object`/`companion object`,
    scope functions, plugins `allOpen`/`plugin.jpa`/`plugin.spring` etc.);
  - uma decisão que diverge do que o curso faz em Java (e qual seria o
    equivalente em Java, quando ajudar a comparar);
  - um erro que eu causei: mostre a causa no log/código e o raciocínio para
    chegar nela, não só a correção.
- **Siga a ordem do curso.** Quando o curso começa simples e evolui depois
  (ex.: cidade com `nome_estado` em texto antes de virar a tabela `estado`),
  recomende o caminho do curso e avise o que vai mudar mais à frente.
- **Quando houver mais de uma opção boa**, apresente as alternativas com os
  prós e contras e uma recomendação, e deixe a decisão comigo.
- **Não esconda complexidade:** se algo funciona "por mágica" (reflexão do
  Hibernate, proxies do Spring, auto-configuração), explique em poucas linhas
  o que acontece por baixo.

## Decisões do projeto (não óbvias pelo código)

- **Banco:** MySQL (avaliei PostgreSQL e mantive MySQL para acompanhar o curso).
  Schema gerenciado só pelo **Flyway**; Hibernate com `ddl-auto: validate`.
  Migration já comitada nunca é editada — ajuste vira uma nova versão.
- **Ids:** UUID v7 (ordenado pelo tempo) **gerado pela entidade de domínio**,
  gravado em `binary(16)`, sem `auto_increment`.
- **Entidades JPA:** propriedades `val`, montadas pelo mapper a partir do
  domínio; atualização = nova instância + `merge`. Detalhes em
  `.claude/skills/infrastructure-layer/references/infrastructure-conventions.md`.
- **Arquitetura:** Clean Architecture + DDD, na visão Ports and Adapters.
  Só o **núcleo fica por feature**: `<feature>.domain` (regras de negócio +
  portas) e `<feature>.application` (casos de uso e application services).
  **Todo adapter, de entrada ou de saída, fica no pacote único `infra`**, por
  tipo de adapter e depois por tipo de classe:
  `infra.api.{controller,model,mapper,exceptionhandler}` (API REST),
  `infra.persistence.{model,repository,mapper}`, `infra.client` (APIs
  externas), `infra.listener`... Não existe `<feature>.infrastructure` nem
  `<feature>.web`. A feature de cada classe de `infra` aparece no nome
  (`CozinhaController`, `CozinhaJpaEntity`). As portas (interfaces) ficam no
  núcleo, nunca em `infra`.
  As skills em `.claude/skills/` documentam as convenções de cada camada.
- **Observabilidade de banco:** spans JDBC via `datasource-micrometer` (+ módulo
  `-opentelemetry`), **só o span da query** (sem conexão/result set) e **nunca
  com valores de parâmetros** — o SQL aparece com `?`, para não vazar dado
  sensível no Tempo.
- **Testes:** cobertura de 100% de linha/instrução (90% branch), verificada por
  `make coverage`. Testes de contexto usam o perfil `test`, apontando para um
  **MySQL dedicado aos testes** (serviço `mysql-test` do compose, porta 3307,
  dados em tmpfs) — **sem H2**: as migrations usam SQL do MySQL e rodam no teste
  igual à produção.
- **Carga de dados em migration SQL** (sem domínio para gerar o id): usar
  `uuid_to_bin(uuid())` (v1 nativo; o MySQL não tem v7), sem o swap_flag.

## Ambiente de desenvolvimento

Atalhos em `dev/Makefile` (`make help`). Os principais: `make dev` (build, sobe
os containers e acompanha o log da app), `make up`, `make down`, `make test`,
`make coverage`.
