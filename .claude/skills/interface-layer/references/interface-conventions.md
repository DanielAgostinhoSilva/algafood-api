# Convenções da camada de interface (API/apresentação)

## Regra de dependência

`interface` depende só de `application` (chama um Use Case, recebe um
Command/Result). Nunca chama um Repository nem manipula uma Entity de
domínio ou uma entidade JPA diretamente — se um controller precisa de algo
que só existe no domínio/infra, isso é sinal de que falta um use case, não
que o controller deveria pular a camada de aplicação.

## Pacote

A API REST é um **adapter de entrada** e, como todo adapter neste projeto,
fica em `infra` — no subpacote `infra.api`, organizado pelo tipo de classe
(mesma ideia de `infra.persistence`):

| Artefato | Pacote |
|---|---|
| `@RestController` (`CozinhaController`) | `br.com.algawork.algafood.infra.api.controller` |
| DTOs de request/response (`CozinhaRequest`, `CozinhaResponse`) | `br.com.algawork.algafood.infra.api.model` |
| Mapper DTO ↔ Command/Result (`CozinhaApiMapper`) | `br.com.algawork.algafood.infra.api.mapper` |
| `@RestControllerAdvice` e o modelo `Problem` | `br.com.algawork.algafood.infra.api.exceptionhandler` |

Não existe `<feature>.web`: a feature de cada classe aparece no **nome**
(sempre prefixado pelo agregado: `Cozinha...`). Os nomes `controller`,
`model` e `exceptionhandler` são os mesmos que o curso ESR usa no pacote
`api`. Os mappers da API levam o sufixo `ApiMapper` para não colidir com
os de `infra.persistence.mapper`.

**Nunca** use `interface` como segmento de pacote: é palavra-chave
reservada em Kotlin (e em Java) e só compilaria escapada com crases. O nome
da camada na literatura DDD/Clean Architecture é "interface", mas o pacote
real é `infra.api`.

Esta skill cobre só o adapter de entrada **HTTP**. Um adapter de entrada de
outra tecnologia (listener de mensageria, `Job`/`Step` de Spring Batch)
segue o mesmo princípio — "algo de fora aciona a aplicação", só converte a
entrada e chama um use case — e fica no seu próprio subpacote de `infra`
(`infra.listener`, `infra.batch`); ver a seção "Driving vs driven" de
`references/clean-architecture-ddd.md` da skill `implement-feature`.

## Blocos de construção

- **Controller** (`@RestController`): `class` com o Use Case recebido no
  construtor primário. Faz parse/validação de entrada (`@Valid` no
  `@RequestBody`), chama exatamente um Use Case, mapeia o Result para o
  DTO de resposta. Nenhuma regra de negócio, nenhum acesso a dados.
- **DTO de request/response**: `data class` só com `val`, não expõe Entity
  de domínio nem entidade JPA. Mapeia para/do Command/Result da camada de
  aplicação. Em Kotlin, **anotações de Bean Validation em propriedade de
  construtor precisam do use-site target `@field:`**
  (`data class CreateOrderRequest(@field:NotBlank val name: String)`) —
  sem ele a anotação vai para o parâmetro do construtor e o `@Valid` não
  valida nada. Campos obrigatórios que o cliente pode omitir devem ser
  anuláveis no request (`val name: String?` + `@field:NotBlank`), senão o
  Jackson falha na desserialização antes da validação e o erro vira um
  400 genérico em vez da lista de campos em `objects`.
- **Mapper DTO↔Command/Result**: conversão pura, sem lógica de negócio —
  funções de extensão (`fun CreateOrderRequest.toCommand()`,
  `fun OrderResult.toResponse()`).
- **`@RestControllerAdvice`/`@ExceptionHandler`**: traduz exceptions de
  domínio/aplicação (ex.: `PedidoJaCanceladoException`) para uma resposta
  HTTP de erro — centralizado, nunca com `try/catch` espalhado pelos
  handlers.

## Formato de erro: RFC 7807 (Problem Details) com o modelo `Problem` do projeto

Toda resposta de erro da API — validação de request, exception de domínio
ou de aplicação — usa o modelo `Problem` deste projeto (inspirado em RFC
7807, com campos adicionais), nunca um `Map`/DTO de erro ad-hoc e nunca o
`org.springframework.http.ProblemDetail` puro do Spring.

`Problem` **não pertence a nenhuma feature** — é usado por todo o
tratamento de erro da API, então vive junto do `@RestControllerAdvice` em
`br.com.algawork.algafood.infra.api.exceptionhandler.Problem`. Se ele ainda
não existir quando esta skill for chamada, crie-o lá antes do exception
handler que vai usá-lo; nunca duplique o modelo por feature.

```kotlin
package br.com.algawork.algafood.infra.api.exceptionhandler

import com.fasterxml.jackson.annotation.JsonInclude
import java.time.OffsetDateTime

@JsonInclude(JsonInclude.Include.NON_NULL)
data class Problem(
    val status: Int,
    val timestamp: OffsetDateTime,
    val type: String,
    val title: String,
    val detail: String? = null,
    val userMessage: String? = null,
    val objects: List<Field>? = null,
) {
    data class Field(
        val name: String,
        val userMessage: String,
    )
}
```

(O tipo aninhado se chama `Field`, não `Object` — evita confusão com
`kotlin.Any`/`java.lang.Object`. A anotação `@JsonInclude` continua no
pacote `com.fasterxml.jackson.annotation` mesmo com Jackson 3
(`tools.jackson`), que é o que este projeto usa.)

Semântica de cada campo, ao montar um `Problem` no `@ExceptionHandler`:
- `status`: o HTTP status correto para aquela exception — não jogue tudo
  em 400. Ex.: 400 para violação de invariante/validação de entrada, 404
  para agregado não encontrado, 409 para conflito de estado
  (`PedidoJaCanceladoException` já cancelado, etc.).
- `timestamp`: `OffsetDateTime.now(clock)` com um `Clock` **injetado** no
  construtor do handler (nunca `OffsetDateTime.now()` direto) — é a mesma
  regra de `references/best-practices.md` da skill `gen-tests` sobre tempo
  injetado, e é o que permite ao teste do handler controlar o valor exato.
  Se `shared.config.ClockConfig` (`@Bean fun clock(): Clock =
  Clock.systemUTC()`) ainda não existir no projeto, crie-o junto.
- `type`: URI estável identificando a categoria do erro, ex.
  `https://api.<produto>.com.br/problemas/produto-invalido`. Uma por tipo
  de problema, não uma genérica para tudo.
- `title`: resumo curto e estável da categoria do erro (ex.: "Produto
  inválido") — não repita o `detail`.
- `detail`: mensagem específica do problema. Para exceptions de
  domínio/aplicação tipadas (erro esperado, mensagem já pensada para ser
  lida), `detail` pode vir direto de `exception.message`. Para erros
  inesperados (ex.: um handler genérico de `Exception`), nunca exponha
  stacktrace/mensagem técnica interna aqui — use uma mensagem genérica
  segura.
- `userMessage`: mensagem própria para exibir ao usuário final. Para
  exceptions de negócio já com mensagem amigável, pode repetir `detail`.
  Para erros inesperados/técnicos, `detail` e `userMessage` **divergem**:
  `detail` pode ser mais específico para quem consome a API, `userMessage`
  é sempre genérica e segura para exibir na UI (nunca vaza detalhe
  técnico).
- `objects`: preencha só em erros de validação com múltiplos campos (ex.:
  `MethodArgumentNotValidException` de um `@Valid`), um `Field` por campo
  inválido (`name` = nome do campo, `userMessage` = mensagem daquele
  campo). Deixe `null` (o default) em erros de um problema só —
  `@JsonInclude(NON_NULL)` já garante que o campo some do JSON.

## O que testar

Teste o controller **sem subir contexto Spring**, com MockMvc em modo
standalone e o Use Case mockado com MockK:

```kotlin
@ExtendWith(MockKExtension::class)
class OrderControllerTest {

    @MockK
    private lateinit var createOrderUseCase: CreateOrderUseCase

    private lateinit var mockMvc: MockMvc

    @BeforeEach
    fun setUp() {
        val clock = Clock.fixed(Instant.parse("2026-01-01T00:00:00Z"), ZoneOffset.UTC)
        mockMvc = MockMvcBuilders
            .standaloneSetup(OrderController(createOrderUseCase))
            .setControllerAdvice(ApiExceptionHandler(clock))
            .build()
    }
    // ...
}
```

Não use `@WebMvcTest` + `@MockitoBean`: Mockito não é o padrão do time
(ver `gen-tests`), e `@WebMvcTest` sobe um slice do contexto Spring. Cubra:
request válido → status e corpo esperados (e `verify { }` do Use Case com
o Command mapeado), request inválido → 400 com os campos indicados em
`objects`, exception de domínio/aplicação → `Problem` com
`status`/`type`/`title`/`detail`/`userMessage` esperados mapeados pelo
`@RestControllerAdvice`. Para o exception handler, use um `Clock` fixo
(`Clock.fixed(...)`) para poder afirmar o `timestamp` exato, em vez de
checar só "não nulo". Siga `references/best-practices.md` da skill
`gen-tests` para nomenclatura, `@DisplayName` e formato Given/When/Then.
