# Convenções da camada de infraestrutura (adapters)

## Regra de dependência

`infrastructure` implementa as portas declaradas em `domain` e
`application` — é a única camada que pode importar Spring Data,
`EntityManager`/JDBC, clients HTTP concretos, drivers de mensageria,
configuração de framework. Nunca contém regra de negócio: só mapeamento e
detalhe técnico de persistência/integração.

## Blocos de construção

- **Entidade de persistência**: classe `@Entity` (JPA) separada da Entity
  de domínio — nomeie diferenciando, ex. `OrderJpaEntity` para não colidir
  com `Order` do domínio. Guarda só o estado necessário para persistir.
  Em Kotlin, regras específicas de JPA:
  - **Nunca `data class`** para `@Entity`: o `equals`/`hashCode`/
    `toString` gerados usam todas as propriedades (inclusive coleções
    lazy), causando `LazyInitializationException` e igualdade quebrada.
    Use `class` comum.
  - Propriedades `val`: a entidade de persistência é montada pelo mapper a
    partir do domínio (atualização = nova instância + `merge`), e o
    Hibernate usa acesso por campo (anotações na propriedade), gravando os
    campos por reflexão — não precisa de setter. `var` geraria setters que
    nenhum código chama, deixando a cobertura abaixo de 100%. O id é
    atribuído pelo domínio (UUID v7 em `binary(16)`, com
    `@JdbcTypeCode(SqlTypes.BINARY)` para o H2 dos testes validar igual ao
    MySQL), nunca gerado pelo banco. Anote a classe com
    `@Suppress("JpaEntityWithValAttributes")` e um comentário explicando o
    porquê — a IDE avisa que `val` não é imutável para o provedor JPA, o
    que aqui é o comportamento esperado.
  - O construtor sem argumentos gerado pelo `plugin.jpa` não é filtrado
    pelo JaCoCo: cubra-o com um teste que o chama por reflexão
    (`Entidade::class.java.getDeclaredConstructor().newInstance()`), o que
    também garante que o Hibernate consegue instanciar a entidade.
  - Exige o plugin `kotlin("plugin.jpa")` (gera o construtor sem
    argumentos) e o `allOpen` para `@Entity`/`@Embeddable`/
    `@MappedSuperclass` (o Hibernate precisa de classes não `final` para
    proxy lazy). Se o `build.gradle.kts` ainda não tiver
    `spring-boot-starter-data-jpa`, `kotlin("plugin.jpa")` e o bloco
    `allOpen`, **pare e sinalize** — adicionar dependência/plugin de
    persistência é decisão do usuário (qual banco, qual driver).
- **Mapper domínio↔persistência**: converte a Entity/Aggregate de domínio
  para a entidade de persistência e vice-versa. Sem lógica de negócio, só
  atribuição de campos. Em Kotlin, prefira funções de extensão no próprio
  arquivo do mapper (`fun Order.toJpaEntity(): OrderJpaEntity`,
  `fun OrderJpaEntity.toDomain(): Order`) ou um `object OrderMapper`.
- **Implementação de Repository (adapter)**: `class JpaOrderRepository(
  private val springDataRepository: OrderSpringDataRepository) :
  OrderRepository` (a interface vem de `domain`), usando Spring Data JPA
  ou `EntityManager`. O `findById` do Spring Data devolve `Optional` —
  converta para o tipo anulável que a porta declara com
  `.orElse(null)`/`.getOrNull()`, nunca `.get()`. Toda query é
  parametrizada (nunca concatenação nem string template `"... $id"` em
  `@Query`/JPQL/SQL).
- **Client de serviço externo**: implementação de uma porta declarada em
  `application` (ex.: `class HttpPaymentGateway(...) : PaymentGateway`),
  isolando SDK/HTTP client/config de retry aqui.
- **Configuração**: beans/`@Configuration` específicos desta feature
  (ex.: `RestClient` configurado para um serviço externo), com funções
  `@Bean` dentro de uma `class` anotada.

## Driving vs driven

Todo adapter do projeto fica em `infra`, mas **esta skill cobre só os
adapters de saída (driven)** — a aplicação chama pra fora via uma porta
que ela mesma declarou (repository, client externo, publisher). Os
adapters de entrada (driving) também ficam em `infra`, com outro papel:
- a API REST (`infra.api`) é da skill `interface-layer`;
- listener de mensageria (`infra.listener`) e `Job`/`Step` de Spring
  Batch (`infra.batch`) só convertem a entrada e chamam um use case. Ainda
  não têm convenção própria: trate como item de decisão e pergunte ao
  usuário.

Ver a seção "Driving vs driven" de `references/clean-architecture-ddd.md`
da skill `implement-feature`.

## Config compartilhada vs config de um adapter

Uma configuração técnica (`@Configuration`/`@Bean`) usada pela aplicação
toda — `S3Client`, `DataSource` custom, `RestClient` genérico — vai em
`shared.config` (ver `references/clean-architecture-ddd.md`). Uma config
específica de um adapter (ex.: o `RestClient` de um único serviço externo)
fica no subpacote de `infra` daquele adapter (ex.: `infra.client`), ainda que
reaproveite um bean definido em `shared.config`. Credencial (chave/senha)
nunca é hardcoded na config — vem de variável de ambiente/secrets manager
via `application.yaml`.

## Pacote

A infraestrutura **não** fica dentro da feature (não existe
`<feature>.infrastructure`). Existe um único pacote `infra` para o projeto,
organizado pelo tipo de adapter e, dentro dele, pelo tipo de classe:

| Artefato | Pacote |
|---|---|
| Entidade JPA (`CozinhaJpaEntity`) | `br.com.algawork.algafood.infra.persistence.model` |
| Interface Spring Data (`CozinhaSpringDataRepository`) e adapter que implementa a porta do domínio (`JpaCozinhaRepository`) | `br.com.algawork.algafood.infra.persistence.repository` |
| Mapper domínio ↔ JPA (`CozinhaMapper`) | `br.com.algawork.algafood.infra.persistence.mapper` |
| Client de serviço externo e sua config | `br.com.algawork.algafood.infra.client` |
| Producer de mensageria | `br.com.algawork.algafood.infra.messaging` |

(A API REST — controllers, DTOs, exception handler — fica em `infra.api` e é
responsabilidade da skill `interface-layer`.)

A feature a que cada classe pertence fica clara pelo **nome** da classe
(sempre prefixado pelo agregado: `Cozinha...`, `Cidade...`). Um tipo de
adapter novo vira um subpacote novo de `infra` (ex.: `infra.storage`).
Fontes em `src/main/kotlin`; o teste fica no mesmo pacote em
`src/test/kotlin`.

## O que testar

- Mappers: teste unitário puro (sem Spring), cobrindo os dois sentidos da
  conversão e casos de borda (propriedade anulável `null`/preenchida).
- Implementações de Repository: teste com MockK (mockando o repository do
  Spring Data com `@MockK`) quando a lógica do adapter tem branch própria
  (ex.: tratar "não encontrado"); use `@DataJpaTest` só quando o
  comportamento depender de fato do banco/query (ex.: uma `@Query`
  customizada), em arquivo `*Tests.kt` separado dos testes unitários,
  como orienta `team_conventions.md` do time para testes de integração.
- Clients externos: teste com MockK mockando o client HTTP/SDK
  subjacente — nunca chamando o serviço externo de verdade no teste
  unitário.

Siga `references/best-practices.md` da skill `gen-tests` para nomenclatura,
`@DisplayName` e formato Given/When/Then.
