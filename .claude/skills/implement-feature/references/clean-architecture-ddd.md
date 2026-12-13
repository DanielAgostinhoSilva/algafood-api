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

## Pacote por feature, depois por camada

```
br.com.<empresa>.<produto>.<feature>.domain
br.com.<empresa>.<produto>.<feature>.application
br.com.<empresa>.<produto>.<feature>.infrastructure
br.com.<empresa>.<produto>.<feature>.web
```

Neste projeto, `br.com.<empresa>.<produto>` = `br.com.algawork.algafood`,
com os fontes em `src/main/kotlin` e testes em `src/test/kotlin`.

`<feature>` é o bounded context/funcionalidade (ex.: `pedido`, `assinatura`).
Cada feature é uma pasta própria contendo as 4 camadas — isso evita que
features diferentes se acoplem sem querer.

**Atenção**: a camada chamada "interface" na literatura de Clean
Architecture NUNCA deve virar um pacote literal `interface` — é
palavra-chave reservada em Kotlin (só compilaria escapada com crases, o
que não é aceitável como convenção). O pacote real é `web`
(ou `presentation`); o nome da camada/skill continua "interface-layer"
porque é assim que a comunidade DDD/Clean Architecture se refere a ela.

**Artefatos compartilhados entre features**: nem tudo pertence a uma
feature. Infraestrutura de apresentação comum a todas as APIs do projeto
— o modelo de erro HTTP (`Problem`), um `Clock` injetável, etc. — vive em
`br.com.<empresa>.<produto>.shared.<camada>` (ex.: `shared.web`,
`shared.config`), fora do pacote de qualquer feature. Isso é diferente de
um "shared-kernel" de regras de domínio entre bounded contexts (que este
projeto decidiu não ter) — aqui é só infraestrutura técnica comum, sem
regra de negócio. Detalhe de convenção de cada artefato compartilhado está
documentado no `references/` da sub-skill que o usa primeiro (ex.: o
modelo `Problem` está em `interface-layer/references/interface-conventions.md`).

## Driving vs driven: como decidir o pacote de um artefato novo

`web` e `infrastructure` são os dois exemplos fixos das 4 camadas, mas a
distinção real por trás deles é mais geral e aparece de novo toda vez que
uma feature ganha um novo jeito de ser acionada (mensageria, batch, CLI):
adapter **driving** (aciona a aplicação) vs adapter **driven** (a
aplicação aciona ele).

**O teste**: quem dá o primeiro passo?
- **Algo de fora aciona a aplicação** (dispara um use case) → pacote
  irmão de `web` (`web`, `batch`, `messaging`, ...) — mesmo papel do
  Controller, não importa a tecnologia.
- **A aplicação aciona algo de fora** (via uma porta que ela mesma
  declarou em `domain`/`application`) → `infrastructure`.

Atalho ainda mais direto: **existe uma interface em `domain`/`application`
que esse código implementa, e é o use case que chama essa implementação?**
Se sim → `infrastructure`, sempre. Se não existe porta nenhuma e o arquivo
é o primeiro a receber o gatilho externo → pacote irmão de `web`.

| Artefato | Quem chama quem | Pacote |
|---|---|---|
| `@RestController` | request HTTP → controller → use case | `web` |
| `@KafkaListener` que consome e chama um use case | mensagem → listener → use case | irmão de `web` (ex.: `messaging`) |
| `Job`/`@Scheduled` que dispara um step | scheduler → job → use case | irmão de `web` (ex.: `batch`) |
| `JpaXxxRepository implements XxxRepository` | use case → repository (via a porta) | `infrastructure` |
| Producer que publica um evento que o use case decidiu publicar | use case → publisher (via a porta `EventPublisher`) | `infrastructure` |
| `ItemReader`/`ItemWriter` do Spring Batch | o Step (interno ao Batch) → reader/writer | `infrastructure` |

**Nota sobre Spring Batch**, por ser um caso que mistura os dois papéis na
mesma feature: o `Job`/`Step` (`@Configuration`, `JobBuilder`/
`StepBuilder`) é quem é *acionado de fora* (scheduler/trigger) e decide
rodar — isso é driving, vai num pacote irmão (`batch`), nunca dentro de
`infrastructure`. Já o `ItemReader`/`ItemWriter` daquele mesmo Job, que
leem/escrevem um dado concreto, são driven — vão em `infrastructure`. O
`ItemProcessor` não deve conter regra de negócio própria: ele mapeia o
item e chama um Use Case já existente em `application` (ou cria um novo
lá), do mesmo jeito que um Controller chama — a lógica de negócio não deve
ser duplicada entre o fluxo síncrono (HTTP) e o batch.

**Esta convenção documenta o critério, mas hoje só a sub-skill
`interface-layer` existe para um pacote irmão (`web`, HTTP)** — se uma
feature precisar de `batch`/`messaging`, trate isso como um item de
decisão (não invente convenção nova sozinho, nem force o artefato dentro
de `infrastructure` só porque ainda não existe uma sub-skill para ele) e
pare para o usuário decidir como prosseguir.

## Configuração técnica: `shared.config` vs local da feature

Mesmo teste de sempre — **usado por mais de uma feature, ou só por uma?**

- Usada por várias features (ou pela aplicação como um todo): `S3Client`,
  `DataSource` custom, `RestClient`/`ObjectMapper` genérico → vive em
  `shared.config` (mesmo pacote do `ClockConfig`), nunca duplicada por
  feature.
- Usada só por uma feature (ex.: só uma feature sobe imagem pro S3, com um
  bucket/prefixo específico dela) → fica dentro do `infrastructure`
  daquela feature, mesmo que reaproveite um bean genérico definido em
  `shared.config`.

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
`domain`/`web` se fizer sentido; `infrastructure` só se o processo tiver
persistência própria).

A regra de dependência entre bounded contexts é a mesma regra de camadas,
só que no nível de feature: **um context só pode chamar a `application`
de outro context — nunca o `domain`/`infrastructure` dele diretamente.**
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
| interface (web) | `@RestController`, DTO de request/response (`data class`), mapper DTO↔Command/Result, `@RestControllerAdvice`/`@ExceptionHandler` |

Detalhes de convenção de cada camada estão no `references/` da respectiva
sub-skill (`domain-layer`, `application-layer`, `infrastructure-layer`,
`interface-layer`) — carregados por elas, não por `implement-feature`.