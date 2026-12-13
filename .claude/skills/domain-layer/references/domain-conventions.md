# Convenções da camada de domínio (DDD tático)

## Regra de dependência

`domain` não importa nada de `application`, `infrastructure` nem `web`. Sem
Spring (`@Service`, `@Repository`, `@Component`), sem JPA (`@Entity`,
`@Id`, ...), sem Jackson. Só Kotlin puro (+ stdlib e `java.*`). Não há
Lombok: o próprio Kotlin cobre construtor, propriedades e `data class`.
Estado de Entities e Aggregates muda por função de negócio, nunca por
`var` com setter público — use `var x: T private set`.

## Blocos de construção

- **Entity**: `class` (não `data class`) com identidade (um Id, geralmente
  um Value Object próprio, ex. `OrderId`) e igualdade por identidade:
  sobrescreva `equals`/`hashCode` usando só o Id. Estado muda só por
  funções que expressam uma intenção de negócio (`cancel()`,
  `applyDiscount(...)`), com `private set` nas propriedades mutáveis.
  Coleções internas expostas como `List`/`Set` somente-leitura (guarde a
  `MutableList` em uma propriedade `private`).
- **Value Object**: imutável, sem identidade, igualdade por valor de todos
  os campos — use `data class` com `val` (ou `@JvmInline value class` para
  um único valor, ex. `OrderId(val value: UUID)`). Valida suas invariantes
  no bloco `init` — um Value Object inválido não deve existir
  (`Money(BigDecimal("-1"))` lança exception, não retorna um objeto
  inconsistente). Atenção: o `copy()` de `data class` também passa pelo
  construtor primário, então o `init` protege o `copy` também. Se o VO
  precisar de construtor privado com factory (`Money.of(...)`), declare-o
  no `companion object`.
- **Aggregate**: uma Entity raiz que encapsula um cluster de Entities/Value
  Objects e garante as invariantes do conjunto. Só a raiz é referenciada de
  fora do agregado; nunca exponha uma Entity interna ou uma coleção mutável
  (`MutableList`) do agregado.
- **Domain Service**: lógica de domínio que não pertence naturalmente a uma
  única Entity/Aggregate (ex.: uma regra que compara dois agregados
  diferentes). Sem estado (`class` sem propriedades mutáveis, ou `object`
  quando não tem dependência nenhuma), sem dependência de infraestrutura.
- **Domain Event**: `data class` imutável (só `val`) descrevendo algo que
  já aconteceu no passado (`PedidoCancelado`, não `CancelarPedido`).
  Carrega só os dados necessários para quem for reagir ao evento.
- **Repository (porta)**: uma `interface`, definida aqui, com a forma que a
  aplicação precisa para persistir/consultar o agregado
  (`fun save(pedido: Pedido): Pedido`, `fun findById(id: PedidoId): Pedido?`).
  Ausência é representada por tipo anulável (`Pedido?`), não `Optional`.
  A implementação fica em `infrastructure`, essa camada nunca importa
  Spring Data.
- **Domain Exception**: exception específica e tipada
  (`class PedidoJaCanceladoException(id: PedidoId) : DomainException("...")`,
  com `abstract class DomainException(message: String) : RuntimeException(message)`
  — ou `sealed`, quando o conjunto de erros do contexto for fechado), nunca
  `RuntimeException` genérica solta no meio do código de negócio.
  `require(...)`/`check(...)` (que lançam `IllegalArgumentException`/
  `IllegalStateException`) são aceitáveis para invariantes estruturais de
  Value Object (ex.: valor negativo); violação de **regra de negócio**
  (ex.: cancelar pedido já cancelado) usa exception de domínio tipada.

## Pacote

`br.com.<empresa>.<produto>.<feature>.domain` (neste projeto:
`br.com.algawork.algafood.<feature>.domain`) — ver
`references/clean-architecture-ddd.md` da skill `implement-feature` para a
convenção completa entre as 4 camadas. Arquivos em
`src/main/kotlin/<pacote>/`; um arquivo por tipo público, com o nome do
tipo (`Pedido.kt`, `PedidoRepository.kt`).

## O que testar

Testes de domínio são unitários puros: sem Spring, sem mocks na maioria dos
casos (o próprio objeto de domínio já é o "real"). Cubra:
- toda invariante validada no `init`/factory (caminho feliz e cada
  violação, uma por `@Test`, com `assertFailsWith`);
- toda função de negócio da Entity/Aggregate, incluindo as que devem
  lançar exception em estado inválido (ex.: cancelar um pedido já
  cancelado);
- igualdade por identidade de Entities (`equals`/`hashCode` sobrescritos à
  mão — esses **têm** lógica e precisam de teste, incluindo o branch de
  comparação com outro tipo/`null`); para Value Objects `data class`,
  igualdade gerada pelo compilador não precisa de teste dedicado;
- Domain Services, mockando (com MockK) outras Entities/Aggregates só se o
  teste precisar isolar uma colaboração complexa — a maioria não precisa
  de mock nenhum.

Siga a nomenclatura e o formato Given/When/Then do time
(`references/best-practices.md` da skill `gen-tests`, aplicada no Passo 3
desta skill).
