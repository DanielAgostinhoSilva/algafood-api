# Padrões de teste unitário do time

Aplique estas regras a todo teste unitário gerado neste projeto (Kotlin /
Java 21 / Spring Boot / Gradle Kotlin DSL / JUnit 5). As libs de teste já
estão no `build.gradle.kts`: JUnit 5 + `kotlin.test` (via
`kotlin-test-junit5`) e **MockK** (`io.mockk:mockk`) — não é preciso
adicionar dependências novas para testar uma classe comum.

## Estrutura e nomenclatura

- Arquivo `ClasseTest.kt` (sempre singular — `*Tests.kt` fica reservado
  para teste de contexto, que este projeto não gera), no mesmo pacote da
  classe em `src/test/kotlin`. Em Kotlin a unidade é o **arquivo**:
  `Foo.kt` → `FooTest.kt`, inclusive quando `Foo.kt` só tem top-level
  functions/extensions.
- **Nome da função de teste em inglês, camelCase**, no formato
  `shouldDoXWhenY`/`shouldThrowXWhenY` — descreve o comportamento e o
  cenário, não a implementação. **Não use nome entre crases**
  (`` fun `deve fazer x`() ``): a descrição legível vai no `@DisplayName`,
  e o lint exige o prefixo `should`.
- **Toda função de teste leva `@DisplayName("...")` com a descrição do
  cenário em português** — é o que aparece no relatório de execução e no
  IDE.
- Estruture o corpo em **Given / When / Then**, marcando cada bloco com o
  comentário `// given`, `// when`, `// then` (em minúsculo, sem pontuação),
  com uma linha em branco entre eles.
- Um teste unitário **não sobe contexto Spring** (`@SpringBootTest`) nem
  toca banco/rede/filesystem real. Um teste desses não seria integração de
  verdade (não bate em banco/serviço real, só sobe o container Spring em
  memória) nem unitário (não isola a classe com mock). Se a classe só pode
  ser exercitada com contexto (ex.: `@ConfigurationProperties` complexo),
  não gere um teste de contexto como substituto: documente isso ao usuário
  e explique que testar essa classe de verdade exigiria um ambiente de
  integração real, o que está fora do escopo desta skill.

## Isolamento com MockK

- Toda classe de teste com dependências usa
  `@ExtendWith(MockKExtension::class)` + `@MockK lateinit var` para cada
  dependência + `@InjectMockKs lateinit var` para a classe sob teste.
  Não crie mocks inline (`mockk<Foo>()` em propriedade/teste) nem escreva
  fakes manuais (`object : Interface { override ... }`) quando um `@MockK`
  resolve — o fake manual não tem `verify` e quebra quando a interface
  ganha um método novo.
- **Não use Mockito** (nem `mockito-kotlin`): o padrão do time em Kotlin é
  MockK, que mocka classes `final` (padrão em Kotlin), `object`, top-level
  functions e coroutines sem configuração extra.
- `@MockK` é estrito: chamada não configurada lança `MockKException`. Para
  dependências cujas funções retornam `Unit` (ex.: auditoria, publisher),
  use `@MockK(relaxUnitFun = true)` em vez de `every { ... } just Runs` em
  todo teste. Evite `@RelaxedMockK` (relaxa tudo e esconde stub esquecido).
- Configure o comportamento com `every { mock.metodo(...) } returns valor`
  (ou `throws excecao` para simular falha da dependência) só quando o
  valor de retorno importa para o cenário `given`. Para `suspend fun`, use
  `coEvery { }` / `coVerify { }` dentro de `runTest { }`.
- Quando o comportamento esperado é uma **interação** (a classe sob teste
  deve chamar a dependência com determinados argumentos), verifique com
  `verify(exactly = 1) { mock.metodo(argumentosEsperados) }` no bloco
  `then` — não basta checar o retorno da função sob teste.
- Nunca mocke a própria classe sob teste.
- Um teste não depende da ordem de execução nem de estado deixado por outro
  teste. Sem `companion object` com `var` compartilhada entre testes.
- Tempo e aleatoriedade são injetados (ex.: `Clock`, `() -> UUID`) para o
  teste poder controlá-los — nunca use `LocalDateTime.now()`/`Random`
  direto dentro do teste esperando um valor específico.

## Cobertura por comportamento, não por linha

Gerar uma classe de teste não é só "chamar a função uma vez para pintar a
linha de verde". Para cada função pública cubra, quando fizer sentido:
- **Caminho feliz** com entrada válida típica.
- **Cada branch de decisão** (`if`/`else`, `when`, elvis `?:`, safe call
  `?.`, early `return`, `require`/`check`, exceptions lançadas) — é isso
  que sustenta o mínimo de 90% de branch coverage. Atenção: `?.` e `?:`
  geram branch no bytecode, cubra o lado nulo e o não nulo.
- **Bordas**: coleção vazia, `null` **onde o tipo é anulável** (`T?`),
  valores limite (0, negativo, maior que o permitido). Não teste `null` em
  parâmetro de tipo não anulável — o compilador já impede essa entrada.
- **Erros esperados**: use `assertFailsWith<TipoDaException> { ... }` para
  exceptions que fazem parte do contrato da função, e verifique a
  mensagem pelo objeto retornado (`assertEquals("...", ex.message)`).

### Bootstrap (`main`) da aplicação

A função `main` com `runApplication<Application>(*args)` vira a classe
`ApplicationKt` no bytecode e também entra na régua de 100%. Cubra-a
mockando o estático de `SpringApplication` (o `runApplication` é `inline`
e chama `SpringApplication.run(Application::class.java, *args)`), e cubra
o construtor da classe `Application` com um teste que a instancia — sem
teste de contexto, nada mais instancia a classe:

```kotlin
@ExtendWith(MockKExtension::class)
class ApplicationTest {

    @MockK
    private lateinit var context: ConfigurableApplicationContext

    @AfterEach
    fun tearDown() {
        unmockkStatic(SpringApplication::class)
    }

    @Test
    @DisplayName("Deve iniciar o Spring com a classe da aplicação e os argumentos recebidos")
    fun shouldRunSpringApplicationWhenMainIsCalled() {
        // given
        mockkStatic(SpringApplication::class)
        every { SpringApplication.run(Application::class.java, *anyVararg<String>()) } returns context

        // when
        main(arrayOf("--server.port=0"))

        // then
        verify(exactly = 1) { SpringApplication.run(Application::class.java, "--server.port=0") }
    }

    @Test
    @DisplayName("Deve instanciar a classe da aplicação quando o construtor é chamado")
    fun shouldCreateInstanceWhenConstructorIsCalled() {
        // when
        val application = Application()

        // then
        assertNotNull(application)
    }
}
```

Sempre desfaça `mockkStatic`/`mockkObject` no `@AfterEach`
(`unmockkStatic`/`unmockkObject`) — mock estático vaza para os outros
testes da mesma JVM.

## Assertions

- Use `kotlin.test`: `assertEquals(esperado, atual)`, `assertTrue`,
  `assertNull`/`assertNotNull`, `assertIs<Tipo>(valor)`,
  `assertFailsWith<Excecao> { }`, `assertContentEquals` para
  coleções/arrays. Não misture AssertJ.
- Uma asserção por conceito testado; se o teste precisa de várias asserções
  não relacionadas para fazer sentido, é sinal de que a função testada faz
  coisa demais, ou de que o teste deveria ser dividido.
- **Nunca compare `Double`/`Float` com igualdade exata.** Aritmética de
  ponto flutuante acumula erro (ex.: `-273.15 * 9.0 / 5.0 + 32.0` dá
  `-459.66999999999996`). Use a sobrecarga com tolerância:
  `assertEquals(-459.67, resultado, absoluteTolerance = 0.0001)`.
- **`BigDecimal` não se compara com `assertEquals`**: `equals` considera a
  escala (`800` ≠ `800.00`). Compare por valor:
  `assertEquals(0, BigDecimal("800").compareTo(resultado))`. Em Kotlin
  `==` entre `BigDecimal` também chama `equals` (com escala), então não
  use `assertTrue(a == b)` como atalho.

## O que não gerar

- Testes de `data class` sem comportamento (`equals`/`hashCode`/`copy`/
  `componentN`/`toString` são gerados pelo compilador).
- Testes de propriedades simples (`val`/`var` sem getter/setter
  customizado).
- Testes de `interface` sem implementação default, `enum class` sem lógica
  e `annotation class`.
- Testes duplicados que cobrem exatamente o mesmo caminho com nomes
  diferentes só para "engordar" a contagem.

Se um arquivo do relatório de `find-untested-classes.sh` se enquadra em um
desses casos, explique ao usuário por que ele foi pulado em vez de gerar um
teste vazio. O relatório marca o tipo da declaração principal (`[class]`,
`[data class]`, `[value class]`, `[object]`, `[interface]`, `[enum]`,
`[annotation]`, `[file]`) para acelerar essa triagem. `[file]` significa
que o arquivo não tem uma classe com o nome dele — normalmente só
top-level functions/extensions, que **têm** lógica e devem ser testadas.

Mas atenção: se uma `data class`/`value class` tem lógica própria — bloco
`init { require(...) }`, propriedade calculada, função — essa lógica **é**
comportamento e precisa de teste (a invariante do `init` é exatamente o que
um Value Object deve garantir).

## Checagem determinística (obrigatória, não é opcional)

As duas regras acima (nomenclatura/estrutura e cobertura) são verificadas
por script, não por leitura do código — não declare um teste conforme sem
rodar os dois:

- `scripts/check-test-conventions.sh` — confere `@DisplayName`, nome
  `shouldXxxWhenY`, comentários `// when`/`// then`, ausência de
  `@SpringBootTest`, de mock inline `mockk(...)`, de Mockito e de fake
  manual em cada `*Test.kt`. Não depende de compilar o projeto.
- `scripts/check-coverage.sh` — roda
  `./gradlew test jacocoTestReport jacocoTestCoverageVerification` e
  confere os números contra o padrão de cobertura.

Ambos têm exit code 0/1 e são a fonte da verdade: se um deles falhar, o
teste **não está pronto**, mesmo que pareça correto a olho nu.

## Válvula de exceção para cobertura (usar com moderação)

O `build.gradle.kts` tem uma lista `coverageExcludes` vazia (com o formato
esperado comentado), aplicada em `jacocoTestReport` e
`jacocoTestCoverageVerification`, para código legitimamente impossível de
cobrir 100% — ex.: código gerado por um processador de anotação (kapt/KSP).
Ela está vazia por padrão: a régua de 100%/90% vale para o módulo inteiro.
Só adicione um padrão ali quando for tecnicamente impossível cobrir a
classe (não quando for só trabalhoso), e explique o motivo ao usuário antes
de editar o `build.gradle.kts` — não é uma decisão que a skill toma
sozinha.

O JaCoCo já filtra boa parte do bytecode sintético do Kotlin (checagens de
`lateinit`, `!!`, argumentos default, `when` exaustivo, funções `inline`).
Se mesmo assim aparecer instrução/branch descoberto que não corresponde a
nenhum código-fonte alcançável (ex.: membro gerado de `data class`),
reporte ao usuário com o nome do membro em vez de inventar teste para ele.

## Quando mais teste não resolve: branch inalcançável = código morto

Antes de tentar mais uma vez fechar a cobertura no Passo 4, pergunte: **dá
para eu escrever ALGUM input, através da API pública da classe, que force
esse branch a executar?** Se a resposta for não — se o branch só existiria
com uma combinação de estado que as próprias regras de negócio da classe
tornam impossível (ex.: um "piso de preço mínimo" que nenhuma combinação de
desconto consegue atingir, um `else` que trata um caso que uma validação
anterior já eliminou, um `?: throw` sobre um valor que o tipo já garante
não nulo) — o problema não é falta de teste, é **código morto** na
produção. Sinais de que você caiu nesse caso:

- Você já tentou valores extremos (mínimo, máximo, zero, negativo) para
  cada parâmetro relevante e nenhuma combinação chega no branch.
- Forçar o branch exigiria mockar/alterar uma dependência para devolver um
  valor que ela nunca devolve de verdade (não confundir com mockar um
  cenário de erro plausível, que é legítimo).
- O relatório do `check-coverage.sh` mostra `LINE` em 100% mas
  `INSTRUCTION`/`BRANCH`/`COMPLEXITY` abaixo — padrão típico de um branch
  nunca exercitado (a linha roda porque o outro lado do `if`/`?:`/`when`
  sempre executa).

Quando identificar isso: **pare de escrever testes para aquele branch**,
edite a classe de produção para remover o código inalcançável (ou, se a
defesa for genuinamente necessária por uma razão que não está óbvia no
código — ex.: contrato de uma API Java externa que retorna tipo de
plataforma e pode mudar — troque a defesa silenciosa por uma explícita e
explique isso ao usuário) e só então rode `check-coverage.sh` de novo.
Sempre explique ao usuário o que foi removido/alterado e por quê no
relatório do Passo 5.
