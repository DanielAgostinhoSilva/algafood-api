# Convenções do Time (Kotlin / Spring Boot)

Estas são as convenções que a skill `team-code-review` aplica. Mantidas em
um arquivo de referência (nível 3) para que o corpo do SKILL.md permaneça
leve — só é carregado quando uma revisão está de fato em andamento.

## Arquitetura & camadas

- **Controllers** (`@RestController`) fazem parse/validação de entrada,
  chamam um use case e moldam a resposta (DTO `data class`). Nenhuma regra
  de negócio, nenhum acesso a dados.
- **Use cases / services** (`application`) orquestram; a regra de negócio
  vive no domínio. Dependem de portas (interfaces de repository), nunca de
  `EntityManager`/`JdbcTemplate` diretamente.
- **Repositories** (adapters em `infra.persistence`, Spring Data JPA) são a
  única camada que conversa com o banco. Toda query é parametrizada —
  nunca concatenação nem string template (`"... where id = $id"`).
- Preocupações transversais (autenticação, logging, validação) ficam em
  filtros/interceptors/`@RestControllerAdvice`, não inline nos handlers.
- Entidades JPA não são expostas diretamente pela API — use DTOs
  (`data class`) de resposta.
- Detalhe completo da arquitetura em camadas: skill `implement-feature`,
  `references/clean-architecture-ddd.md`.

## Nomenclatura

- `camelCase` para variáveis, propriedades e funções, `PascalCase` para
  classes, interfaces e objects, `SCREAMING_SNAKE_CASE` para constantes
  (`const val` em top-level ou `companion object`).
- Booleanos lidos como predicado: `isActive`, `hasAccess`, `canRetry`.
- Sem nomes de uma letra, exceto índices de loop e o `it` implícito de
  lambdas curtas. Nada de `d2`, `tmp`, `obj2`.
- Funções que retornam um valor são nomeadas pelo resultado, não pela
  ação: `getUser`/`user`, não `fetchUserFromDb`.
- Um arquivo por classe pública, com o nome da classe; funções de extensão
  agrupadas em arquivo com nome descritivo (`OrderMappers.kt`).

## Null-safety & erros

- **Sem `!!`** em código de produção: trate o nulo com `?.`, `?:`,
  `requireNotNull`/`checkNotNull` (com mensagem) ou exception tipada
  (`?: throw PedidoNaoEncontradoException(id)`).
- Ausência de valor é tipo anulável (`User?`), não `Optional<T>` (exceto
  na fronteira com API Java, convertendo logo em seguida com
  `.orElse(null)`/`getOrNull()`).
- Valores vindos de APIs Java (tipos de plataforma, `String!`) são tratados
  como potencialmente nulos na fronteira — declare o tipo explicitamente.
- `lateinit var` só para injeção em teste (`@MockK`) ou ciclo de vida de
  framework; dependências de produção vêm pelo construtor primário.
- Nunca engula exception em `catch (e: Exception) {}` vazio; não use
  `runCatching { }` para descartar o erro silenciosamente.
- Lance exceptions tipadas e específicas
  (`class NotFoundException(msg: String) : RuntimeException(msg)`), nunca
  `RuntimeException`/`Exception` genérica sem contexto.
- Recursos (streams, conexões, arquivos) sempre fechados com `.use { }`.
- Erros da API tratados de forma centralizada via `@RestControllerAdvice`/
  `@ExceptionHandler`, com o modelo `Problem` do projeto (ver
  `interface-layer/references/interface-conventions.md`).

## Testes

- Toda função pública de use case/service e todo endpoint de
  `@RestController` tem pelo menos um teste.
- Arquivos de teste ficam em `src/test/kotlin/...` espelhando o pacote da
  classe testada, nomeados `*Test.kt`.
- Testes usam JUnit 5 + MockK (`@MockK`, `every { }`, `verify { }`) +
  asserções `kotlin.test`. Mockito não é usado. Um comportamento por
  `@Test`; agrupe cenários relacionados com `@Nested inner class` ou
  nomes de função descritivos. Padrão completo: skill `gen-tests`.
- Testes de integração usam `@SpringBootTest`/`@DataJpaTest`, ficam em
  `*Tests.kt` e separados dos testes unitários.

## Estilo

- Prefira `val` a `var`, e coleções somente-leitura (`List`, `Map`) na API
  pública; `MutableList` fica `private`.
- `data class` para DTOs, Commands, Results, Value Objects e eventos —
  **nunca** para `@Entity` JPA (`equals`/`hashCode`/`toString` gerados
  quebram com coleções lazy).
- Injeção de dependência via construtor primário; nunca `@Autowired` em
  propriedade. Não marque classes como `open` à mão para o Spring — o
  plugin `kotlin("plugin.spring")` já faz isso.
- Use expressões idiomáticas quando deixam o código mais claro (`when` em
  vez de cadeias de `if`/`else if`, `?.let`, scope functions) — mas sem
  aninhar `let`/`apply`/`also` a ponto de prejudicar a leitura.
- Imports organizados e sem curinga (`import foo.*`), conforme o padrão do
  IntelliJ/ktlint.
