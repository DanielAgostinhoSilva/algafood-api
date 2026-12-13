# Clean Architecture + DDD — convenção deste projeto

Referência compartilhada que `implement-feature` carrega antes de planejar, e
que cada sub-skill de camada também assume como contrato entre camadas.

## As 4 camadas e a Regra de Dependência

```
interface  →  application  →  domain
                   ↑
            infrastructure
```

- **domain** não depende de nenhuma outra camada. Nada de Spring, JPA,
  Jackson, HTTP. Só Kotlin puro (stdlib + `java.*`).
- **application** depende só de `domain` (entidades, value objects,
  interfaces de repository/porta definidas no domínio). Não importa nada de
  `infrastructure` nem de `interface`.
- **infrastructure** depende de `domain` e `application` (implementa as
  portas que essas camadas declaram). É a única camada que importa
  Spring Data, `EntityManager`, clientes HTTP, drivers de mensageria etc.
- **interface** depende só de `application` (chama um use case, nunca um
  repository ou uma entidade JPA diretamente).

Uma seta sempre aponta para dentro (em direção ao domínio). Se um arquivo
precisar importar algo de uma camada mais externa que a sua, é sinal de que
o arquivo está na camada errada — pare e trate como item de decisão (ver
`SKILL.md`, Passo 3).

## Pacotes: núcleo por feature, todos os adapters em `infra`

O projeto segue Ports and Adapters (hexagonal): **o núcleo (domínio +
aplicação) fica por feature, e todo adapter — de entrada ou de saída —
fica num pacote único `infra`**, organizado pelo tipo de adapter e, dentro
dele, pelo tipo de classe.

```
br.com.algawork.algafood.<feature>.domain        # regras de negócio + portas (ex.: CozinhaRepository)
br.com.algawork.algafood.<feature>.application   # casos de uso, services, commands/results + portas

br.com.algawork.algafood.infra.api.controller           # @RestController (entrada HTTP)
br.com.algawork.algafood.infra.api.model                # DTOs de request/response
br.com.algawork.algafood.infra.api.mapper               # DTO <-> Command/Result
br.com.algawork.algafood.infra.api.exceptionhandler     # @RestControllerAdvice + Problem
br.com.algawork.algafood.infra.listener                 # consumidores de mensageria (entrada)
br.com.algawork.algafood.infra.persistence.model        # entidades JPA (CozinhaJpaEntity...)
br.com.algawork.algafood.infra.persistence.repository   # Spring Data + adapters que implementam as portas
br.com.algawork.algafood.infra.persistence.mapper       # domínio <-> JPA
br.com.algawork.algafood.infra.client                   # clients de APIs/serviços externos (saída)
```

Fontes em `src/main/kotlin`, testes em `src/test/kotlin` no mesmo pacote da
classe testada.

`<feature>` é o bounded context/funcionalidade (ex.: `cozinha`, `cidade`,
`pedido`). **Só domínio e aplicação ficam por feature** — as regras de
negócio e os casos de uso de cada feature ficam juntos e não se acoplam sem
querer.

**As portas ficam no núcleo, não em `infra`.** A interface que o caso de uso
precisa (`CozinhaRepository`, `PaymentGateway`) é declarada em `domain`
ou `application`, porque é o núcleo que define do que precisa. Em `infra`
ficam só os **adapters**, que implementam (saída) ou acionam (entrada)
essas portas. É isso que mantém o domínio sem depender de framework.

Motivo da `infra` única (decisão do projeto): criar
`cozinha/infrastructure/persistence/...` em cada feature repete a mesma
árvore técnica toda vez; agrupando por tecnologia, tudo que é JPA (ou
HTTP) fica num lugar só. A feature de cada classe fica clara pelo **nome**
(`CozinhaController`, `CozinhaJpaEntity`, `JpaCozinhaRepository`). Um tipo
de adapter novo vira um subpacote novo de `infra` (ex.: `infra.storage`).
Não existe `<feature>.infrastructure` nem `<feature>.web`.

**Atenção**: a camada chamada "interface" na literatura de Clean
Architecture NUNCA deve virar um pacote literal `interface` — é
palavra-chave reservada em Kotlin (só compilaria escapada com crases, o
que não é aceitável como convenção). O pacote real é `infra.api`; o nome
da skill continua "interface-layer" porque é assim que a comunidade
DDD/Clean Architecture se refere a ela.

**Artefatos compartilhados entre features**: nem tudo pertence a uma
feature. O modelo de erro HTTP (`Problem`) fica em
`infra.api.exceptionhandler`, junto do `@RestControllerAdvice`. Configuração
técnica comum (um `Clock` injetável, beans de observabilidade) vive em
`br.com.algawork.algafood.shared.config`, fora do pacote de qualquer feature. Isso é diferente de
um "shared-kernel" de regras de domínio entre bounded contexts (que este
projeto decidiu não ter) — aqui é só infraestrutura técnica comum, sem
regra de negócio. Detalhe de convenção de cada artefato compartilhado está
documentado no `references/` da sub-skill que o usa primeiro (ex.: o
modelo `Problem` está em `interface-layer/references/interface-conventions.md`).

## Driving vs driven: como decidir o pacote de um artefato novo

Todo adapter fica em `infra`, mas existem dois papéis, e o papel define o
que o adapter pode fazer: adapter **driving** (de entrada — aciona a
aplicação) vs adapter **driven** (de saída — a aplicação aciona ele).

**O teste**: quem dá o primeiro passo?
- **Algo de fora aciona a aplicação** (dispara um use case) → adapter de
  entrada (`infra.api`, `infra.listener`, `infra.batch`). Só converte a
  entrada e chama um use case, sem regra de negócio — não importa a
  tecnologia.
- **A aplicação aciona algo de fora** (via uma porta que ela mesma
  declarou em `domain`/`application`) → adapter de saída
  (`infra.persistence`, `infra.client`, `infra.messaging`).

Atalho: **existe uma interface em `domain`/`application` que esse código
implementa, e é o use case que chama essa implementação?** Se sim → é um
adapter de saída. Se não existe porta nenhuma e o arquivo é o primeiro a
receber o gatilho externo → é um adapter de entrada, e só chama use cases.

| Artefato | Quem chama quem | Pacote |
|---|---|---|
| `@RestController` | request HTTP → controller → use case | `infra.api.controller` |
| `@KafkaListener` que consome e chama um use case | mensagem → listener → use case | `infra.listener` |
| `Job`/`@Scheduled` que dispara um step | scheduler → job → use case | `infra.batch` |
| Entidade JPA (`XxxJpaEntity`) | — | `infra.persistence.model` |
| `JpaXxxRepository implements XxxRepository` | use case → repository (via a porta) | `infra.persistence.repository` |
| Mapper domínio ↔ JPA | adapter de repository → mapper | `infra.persistence.mapper` |
| Client HTTP de serviço externo (`implements PaymentGateway`) | use case → client (via a porta) | `infra.client` |
| Producer que publica um evento que o use case decidiu publicar | use case → publisher (via a porta `EventPublisher`) | `infra.messaging` |
| `ItemReader`/`ItemWriter` do Spring Batch | o Step (interno ao Batch) → reader/writer | `infra.batch` |

**Nota sobre Spring Batch**, por ser um caso que mistura os dois papéis na
mesma feature: o `Job`/`Step` (`@Configuration`, `JobBuilder`/
`StepBuilder`) é quem é *acionado de fora* (scheduler/trigger) e decide
rodar — isso é driving: só dispara o fluxo e chama use cases. Já o
`ItemReader`/`ItemWriter` daquele mesmo Job, que leem/escrevem um dado
concreto, são driven. Os dois ficam em `infra.batch`, mas com esses papéis
distintos. O
`ItemProcessor` não deve conter regra de negócio própria: ele mapeia o
item e chama um Use Case já existente em `application` (ou cria um novo
lá), do mesmo jeito que um Controller chama — a lógica de negócio não deve
ser duplicada entre o fluxo síncrono (HTTP) e o batch.

**Hoje só existem sub-skills para HTTP (`interface-layer`) e para os
adapters driven (`infrastructure-layer`).** Se uma feature precisar de um
adapter driving que não é HTTP (`infra.listener`, `infra.batch`), trate
isso como item de decisão e pare para o usuário decidir como prosseguir —
não invente a convenção do novo tipo de adapter sozinho.

## Configuração técnica: `shared.config` vs local da feature

Mesmo teste de sempre — **usado por mais de uma feature, ou só por uma?**

- Usada por várias features (ou pela aplicação como um todo): `S3Client`,
  `DataSource` custom, `RestClient`/`ObjectMapper` genérico → vive em
  `shared.config` (mesmo pacote do `ClockConfig`), nunca duplicada por
  feature.
- Específica de um adapter (ex.: o `RestClient` configurado para um único
  serviço externo, ou o bucket/prefixo de upload de uma feature) → fica no
  subpacote de `infra` daquele adapter (ex.: `infra.client`, `infra.storage`),
  mesmo que reaproveite um bean genérico definido em `shared.config`.

Duas ressalvas:
- Boa parte de "config de banco" no Spring Boot **não vira classe
  nenhuma** — é `application.yaml` (`spring.datasource.*`),
  auto-configurado. Só vira `@Configuration` quando o auto-config não
  resolve sozinho (múltiplos datasources, pool customizado, etc.).
- Credencial (chave AWS, senha de banco) nunca vira código, nem em
  `shared.config`: fica em variável de ambiente/secrets manager,
  referenciada no `application.yaml` via placeholder (`${AWS_SECRET_KEY}`)
  — a classe `@Configuration` só lê a propriedade, nunca tem o valor
  hardcoded.

## Orquestração entre bounded contexts

Quando um fluxo do usuário precisa de use cases que existem em **features
diferentes** (ex.: comprar um produto precisa de `produto` pra registrar o
item, `pessoa` pra cadastrar o cliente e `financeiro` pra cobrar), nenhuma
das features existentes é dona desse fluxo — ele vira uma feature nova,
só pra esse processo (ex.: `compra`), com sua própria `application` (e
`domain` se fizer sentido; adapters em `infra` (endpoint, persistência) só se o processo tiver
persistência ou integração própria).

A regra de dependência entre bounded contexts é a mesma regra de camadas,
só que no nível de feature: **um context só pode chamar a `application`
de outro context — nunca o `domain` dele, nem os adapters de `infra` que
pertencem a ele.**
A `application` de cada feature é o contrato público dela; é o mesmo
princípio de `interface` chamando `application` (ver seção "Driving vs
driven" acima), só que quem está do lado de fora agora é outra feature, não
um Controller HTTP.

**Nomenclatura**: a classe que orquestra isso é um `XxxService`, não um
`XxxUseCase` — sufixo diferente sinaliza escopo diferente pra quem lê o
código:
- `XxxUseCase` orquestra só dentro da própria feature (domínio + portas
  próprias).
- `XxxService` existe especificamente pra chamar use cases de duas ou
  mais features (`RequestProductService` chamando `RegisterProductUseCase`
  de `produto`, `RegisterPersonUseCase` de `pessoa` e
  `ProcessPaymentUseCase` de `financeiro`). Mesma regra de "sem lógica de
  negócio própria" do `UseCase` — só muda o escopo.

```kotlin
@Service
class RequestProductService(
    private val registerProductUseCase: RegisterProductUseCase,   // produto.application
    private val registerPersonUseCase: RegisterPersonUseCase,     // pessoa.application
    private val processPaymentUseCase: ProcessPaymentUseCase,     // financeiro.application
) {

    fun execute(command: RequestProductCommand): RequestProductResult {
        val product = registerProductUseCase.execute(/* ... */)
        val person = registerPersonUseCase.execute(/* ... */)
        val payment = processPaymentUseCase.execute(/* ... */)
        return RequestProductResult(product.id, person.id, payment.id)
    }
}
```

**Quando vira saga**: se todos os passos são só gravação em banco no mesmo
processo, uma transação normal resolve. Mas se algum passo chama algo
externo de verdade (ex.: `financeiro` chamando um gateway de pagamento por
HTTP), um `@Transactional` em volta dos três não protege — não dá pra dar
rollback numa chamada HTTP externa. Nesse caso o `XxxService` precisa saber
**compensar** os passos já feitos se um passo posterior falhar (ex.: se o
pagamento falhar depois de já ter registrado produto e pessoa, chamar uma
ação de cancelamento em `produto`/`pessoa`), em vez de confiar em rollback
de transação. Trate a necessidade de compensação como item de decisão
(pare e pergunte ao usuário) quando não estiver claro se um passo é
reversível.

## Ordem de execução

`domain-layer` → `application-layer` → `infrastructure-layer` →
`interface-layer`, sempre nessa ordem. Cada camada só começa depois que
todos os arquivos da camada anterior estiverem criados, testados e com o
build passando — uma camada mais externa nunca deve ser implementada contra
uma porta que ainda não existe no domínio/aplicação.

## Blocos de construção por camada (DDD tático)

| Camada | Blocos |
|---|---|
| domain | Entity, Value Object, Aggregate (root), Domain Service, Domain Event, interface de Repository (porta), Domain Exception |
| application | Use Case (um por caso de uso, dentro da própria feature), Service (orquestra use cases de 2+ features — ver "Orquestração entre bounded contexts"), Command/Query (entrada), Result (saída), portas adicionais quando o use case precisa de algo externo além do repository |
| infrastructure | Implementação de Repository (adapter, ex. Spring Data JPA), entidade de persistência + mapper domínio↔persistência, clients de serviços externos, configuração |
| interface (`infra.api`) | `@RestController`, DTO de request/response (`data class`), mapper DTO↔Command/Result, `@RestControllerAdvice`/`@ExceptionHandler` |

Detalhes de convenção de cada camada estão no `references/` da respectiva
sub-skill (`domain-layer`, `application-layer`, `infrastructure-layer`,
`interface-layer`) — carregados por elas, não por `implement-feature`.