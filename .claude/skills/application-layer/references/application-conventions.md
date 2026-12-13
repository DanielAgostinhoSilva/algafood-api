# Convenções da camada de aplicação (use cases)

## Regra de dependência

`application` depende só de `domain` (Entities, Value Objects, interfaces
de Repository/porta). Nunca importa nada de `infra` — nem os adapters de
saída (Spring Data, `EntityManager`, clients HTTP concretos) nem os de
entrada (`@RestController`, DTOs de request/response em `infra.api`). Se um use case precisa de algo externo além de
repository (ex.: enviar e-mail, chamar um serviço de pagamento), declare a
porta (interface) aqui mesmo — quem implementa é `infrastructure`.

As únicas anotações de framework aceitas aqui são as de wiring/transação
(`@Service`, `@Transactional`) — o use case continua sendo uma `class`
Kotlin comum, com dependências recebidas pelo construtor primário
(`class CancelOrderUseCase(private val orderRepository: OrderRepository)`),
nunca `@Autowired lateinit var`. O plugin `kotlin("plugin.spring")` já abre
as classes anotadas para os proxies do Spring, então não marque nada como
`open` à mão.

## Blocos de construção

- **Use Case / Application Service**: uma classe por caso de uso
  (`CreateOrderUseCase`, `CancelSubscriptionUseCase`), com uma única função
  pública de entrada (`fun execute(command: XxxCommand): XxxResult`).
  Orquestra: carrega agregado(s) via repository, chama funções de negócio
  do domínio, persiste, publica eventos se houver. **Não contém regra de
  negócio própria** — regra de negócio é do domínio; aqui é só orquestração
  + transação. Agregado não encontrado (`repository.findById(id)` devolveu
  `null`) vira exception tipada via elvis
  (`?: throw PedidoNaoEncontradoException(id)`), nunca `!!`.
- **Command / Query**: objeto de entrada do use case (`data class` só com
  `val`). Não é o DTO de request da API — a camada `interface` mapeia o
  request dela para este Command.
- **Result**: objeto de saída do use case (`data class` só com `val`),
  também não é o DTO de response da API.
- **Porta adicional**: quando o use case depende de algo externo que não é
  o repository do agregado (ex.: `PaymentGateway`, `EmailSender`), declare
  a `interface` aqui; a implementação concreta é responsabilidade da
  `infrastructure-layer`.
- **Application Service (orquestrador entre bounded contexts)**: sufixo
  `Service`, não `UseCase` — nome diferente de propósito diferente. Um
  `XxxUseCase` orquestra só dentro da própria feature (domínio + portas
  próprias); um `XxxService` existe especificamente para chamar use cases
  de **duas ou mais features/bounded contexts diferentes** e cumprir um
  fluxo do usuário que nenhuma feature isolada resolve sozinha (ex.:
  `RequestProductService` chamando `RegisterProductUseCase` de `produto`,
  `RegisterPersonUseCase` de `pessoa` e `ProcessPaymentUseCase` de
  `financeiro`). Mesma regra de "sem lógica de negócio própria" do
  `UseCase` — a diferença é só o escopo (multi-context), sinalizado pelo
  nome para quem lê o código. Detalhe completo (onde mora, dependência
  entre contexts, quando vira saga) está em
  `references/clean-architecture-ddd.md` da skill `implement-feature`,
  seção "Orquestração entre bounded contexts".

## Pacote

`br.com.<empresa>.<produto>.<feature>.application` (neste projeto:
`br.com.algawork.algafood.<feature>.application`), em `src/main/kotlin`.

## O que testar

Testes unitários com MockK, mockando as portas (repository e portas
adicionais) com `@MockK` — nunca subindo contexto Spring. Cubra:
- o caminho feliz do use case (chama o domínio certo, persiste, retorna o
  Result esperado);
- cada branch de decisão do use case (ex.: agregado não encontrado — o
  lado `null` do `?:` —, estado que impede a operação);
- que exceptions de domínio lançadas pelas Entities/Aggregates propagam
  sem serem engolidas (`assertFailsWith`);
- que o use case chama exatamente as funções esperadas das portas
  (`verify { }` do MockK; para garantir que nada além disso foi chamado,
  `confirmVerified(mock)`), sem lógica de negócio duplicada no teste.

Siga `references/best-practices.md` da skill `gen-tests` para nomenclatura,
`@DisplayName` e formato Given/When/Then.
