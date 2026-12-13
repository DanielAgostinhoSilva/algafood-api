# Exemplo — teste unitário NÃO OK

Mesma classe sob teste de `example-test-ok.md` (`CalculadoraDescontoService`,
com a dependência `DescontoAuditoria`). Este é o tipo de teste que a skill
**não** deve gerar — cada comentário `// PROBLEMA` marca uma violação de
`best-practices.md`:

```kotlin
package br.com.acme.pedido

import org.junit.jupiter.api.Test
import org.springframework.boot.test.context.SpringBootTest
import java.math.BigDecimal
import java.time.LocalDateTime
import kotlin.test.assertNotNull

@SpringBootTest // PROBLEMA: sobe o contexto Spring inteiro para testar uma
                // classe cuja única dependência é uma interface simples,
                // que poderia (e deveria) ser um @MockK.
class CalculadoraDescontoServiceTest {

    private val calculadora = CalculadoraDescontoService(
        object : DescontoAuditoria {
            override fun registrar(tipoCliente: ClienteTipo, percentualAplicado: BigDecimal) {
                // PROBLEMA: fake escrito à mão em vez de @MockK — não dá
                // pra verify { } a interação, e se a interface ganhar uma
                // função nova este fake quebra a compilação (ou, se ela
                // tiver implementação default, falha em silêncio).
            }
        }
    )

    companion object {
        var ultimoResultado: BigDecimal? = null // PROBLEMA: estado mutável
                                                // compartilhado entre testes —
                                                // a ordem de execução passa a
                                                // importar.
    }

    @Test
    fun test1() { // PROBLEMA: nome não está em inglês nem descreve
                  // comportamento/cenário, e não tem @DisplayName.
        val resultado = calculadora.calcular(BigDecimal("1000"), ClienteTipo.VIP)
        // PROBLEMA: sem estrutura given/when/then.
        ultimoResultado = resultado

        assertNotNull(resultado) // PROBLEMA: só verifica "não é null" — e o
                                 // tipo de retorno já é não anulável, então
                                 // essa asserção nunca pode falhar. Não
                                 // confirma que o desconto de 20% foi aplicado.

        // PROBLEMA: só cobre o caminho VIP. REGULAR (nos dois lados do
        // limite de 500), NOVO e negativo ficam sem teste — os branches do
        // when/if não são exercitados, check-coverage.sh reprova por
        // BRANCH < 90%.

        // PROBLEMA: nenhum assertFailsWith para valorTotal negativo, mesmo
        // sendo parte do contrato (o require).

        // PROBLEMA: nenhuma verificação de que auditoria.registrar(...) foi
        // chamada — impossível com o fake manual acima.
    }

    @Test
    fun test2() {
        // PROBLEMA: horário real decidindo o fluxo do teste — não
        // determinístico.
        if (LocalDateTime.now().hour >= 0) {
            val resultado = calculadora.calcular(BigDecimal("300"), ClienteTipo.REGULAR)
            assertNotNull(resultado)
        }

        // PROBLEMA: reaproveita `ultimoResultado`, setado pelo test1.
        assertNotNull(ultimoResultado)
    }
}
```

## Por que este teste NÃO está OK

| Problema no exemplo | Regra violada (`best-practices.md`) | Consequência real |
|---|---|---|
| `@SpringBootTest` numa classe com uma dependência simples | "Um teste unitário não sobe contexto Spring" | Teste lento; deixa de ser unitário |
| Fake `object : DescontoAuditoria { override ... }` em vez de `@MockK` | "Isolamento com MockK" — `@ExtendWith(MockKExtension::class)` + `@MockK`/`@InjectMockKs` | Sem `verify`; quebra quando a interface muda |
| `companion object` com `var` entre testes | "Sem estado mutável compartilhado" | Testes passam a depender de ordem de execução |
| Nome `test1`/`test2`, sem `@DisplayName` | "Nome em inglês (`shouldDoXWhenY`) + `@DisplayName` em português" | Relatório de falha não diz o que quebrou |
| Sem blocos `// given` / `// when` / `// then` | "Estruture o corpo em Given / When / Then" | Difícil separar montagem, ação e verificação |
| Só `assertNotNull` sobre retorno não anulável | Cobertura por comportamento + `kotlin.test` com valor esperado | Asserção que nunca falha; passa com a lógica errada |
| Nenhum `verify { auditoria.registrar(...) }` | "Verifique interações com `verify { }`" | A chamada à auditoria pode sumir sem nenhum teste quebrar |
| Só cobre o caminho VIP | "Cada branch de decisão" coberto | `BRANCH` < 90%, `check-coverage.sh` reprova |
| Nenhum teste para valor negativo | "Erros esperados... parte do contrato" (`assertFailsWith`) | O `require` nunca é validado |
| `LocalDateTime.now()` decidindo o fluxo | "Tempo e aleatoriedade são injetados" | Teste não determinístico |
| Reaproveita resultado de outro teste | Isolamento entre testes | Falha ou passa por motivo errado dependendo da ordem |

Se um teste gerado se parecer com algum destes padrões, corrija antes de
rodar `check-coverage.sh` — cada item tende a se traduzir em cobertura
insuficiente ou em um teste que passa sem garantir nada.
