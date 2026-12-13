# Exemplo — teste unitário OK

Classe sob teste, com uma decisão por tipo de cliente, uma validação de
entrada e uma dependência externa (para demonstrar isolamento com MockK):

```kotlin
package br.com.acme.pedido

import java.math.BigDecimal

class CalculadoraDescontoService(
    private val auditoria: DescontoAuditoria,
) {

    fun calcular(valorTotal: BigDecimal, tipoCliente: ClienteTipo): BigDecimal {
        require(valorTotal.signum() >= 0) { "valorTotal deve ser positivo" }

        val percentual = when (tipoCliente) {
            ClienteTipo.VIP -> BigDecimal("0.20")
            ClienteTipo.REGULAR ->
                if (valorTotal >= BigDecimal("500")) BigDecimal("0.10") else BigDecimal.ZERO
            ClienteTipo.NOVO -> BigDecimal.ZERO
        }

        val valorComDesconto = valorTotal - valorTotal * percentual
        auditoria.registrar(tipoCliente, percentual)
        return valorComDesconto
    }
}

interface DescontoAuditoria {
    fun registrar(tipoCliente: ClienteTipo, percentualAplicado: BigDecimal)
}
```

Teste:

```kotlin
package br.com.acme.pedido

import io.mockk.impl.annotations.InjectMockKs
import io.mockk.impl.annotations.MockK
import io.mockk.junit5.MockKExtension
import io.mockk.verify
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import java.math.BigDecimal
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

@ExtendWith(MockKExtension::class)
class CalculadoraDescontoServiceTest {

    @MockK(relaxUnitFun = true)
    private lateinit var auditoria: DescontoAuditoria

    @InjectMockKs
    private lateinit var calculadora: CalculadoraDescontoService

    @Test
    @DisplayName("Deve aplicar 20% de desconto quando o cliente é VIP")
    fun shouldApply20PercentDiscountWhenClientIsVip() {
        // given
        val valorTotal = BigDecimal("1000")

        // when
        val resultado = calculadora.calcular(valorTotal, ClienteTipo.VIP)

        // then
        assertEquals(0, BigDecimal("800").compareTo(resultado))
    }

    @Test
    @DisplayName("Deve aplicar 10% de desconto quando o cliente regular atinge o valor mínimo")
    fun shouldApply10PercentDiscountWhenRegularClientReachesMinimumValue() {
        // given
        val valorTotal = BigDecimal("600")

        // when
        val resultado = calculadora.calcular(valorTotal, ClienteTipo.REGULAR)

        // then
        assertEquals(0, BigDecimal("540").compareTo(resultado))
    }

    @Test
    @DisplayName("Não deve aplicar desconto quando o cliente regular está abaixo do valor mínimo")
    fun shouldNotApplyDiscountWhenRegularClientIsBelowMinimumValue() {
        // given
        val valorTotal = BigDecimal("300")

        // when
        val resultado = calculadora.calcular(valorTotal, ClienteTipo.REGULAR)

        // then
        assertEquals(0, BigDecimal("300").compareTo(resultado))
    }

    @Test
    @DisplayName("Não deve aplicar desconto quando o cliente é novo")
    fun shouldNotApplyDiscountWhenClientIsNew() {
        // given
        val valorTotal = BigDecimal("1000")

        // when
        val resultado = calculadora.calcular(valorTotal, ClienteTipo.NOVO)

        // then
        assertEquals(0, BigDecimal("1000").compareTo(resultado))
    }

    @Test
    @DisplayName("Deve lançar exceção quando o valor total é negativo")
    fun shouldThrowExceptionWhenTotalValueIsNegative() {
        // given
        val valorNegativo = BigDecimal("-1")

        // when
        val exception = assertFailsWith<IllegalArgumentException> {
            calculadora.calcular(valorNegativo, ClienteTipo.VIP)
        }

        // then
        assertEquals("valorTotal deve ser positivo", exception.message)
    }

    @Test
    @DisplayName("Deve registrar na auditoria o percentual de desconto aplicado")
    fun shouldRecordAuditWithAppliedPercentageWhenDiscountIsCalculated() {
        // given
        val valorTotal = BigDecimal("1000")

        // when
        calculadora.calcular(valorTotal, ClienteTipo.VIP)

        // then
        verify(exactly = 1) { auditoria.registrar(ClienteTipo.VIP, BigDecimal("0.20")) }
    }
}
```

## Por que este teste está OK

Cada ponto aqui remete a uma regra de `best-practices.md` — use esta lista
para conferir um teste gerado, não só para admirar o exemplo:

- **Nome da função em inglês, camelCase**
  (`shouldApply20PercentDiscountWhenClientIsVip`) descrevendo
  comportamento + cenário, e **`@DisplayName` em português** para o
  relatório de execução — as duas coisas juntas, nunca só uma.
- **Given / When / Then** explícito nos comentários, com uma linha em branco
  entre os blocos.
- **Isolamento com MockK**: `@ExtendWith(MockKExtension::class)` +
  `@MockK(relaxUnitFun = true)` para a dependência (`registrar` retorna
  `Unit`) + `@InjectMockKs` para a classe sob teste — nenhum fake escrito à
  mão, nenhum `mockk<>()` inline, nenhum contexto Spring.
- **Interação verificada com `verify { }`**: o último teste confirma que a
  auditoria foi chamada com os argumentos corretos, não só que a função
  devolveu um valor.
- **Todo branch de decisão coberto**: VIP, REGULAR acima do limite, REGULAR
  abaixo do limite, NOVO e negativo (o `require`) — sustenta o mínimo de
  90% de branch coverage exigido pelo `check-coverage.sh`.
- **Sem teste de `null` para `valorTotal`**: o parâmetro é `BigDecimal`
  (não anulável), então o compilador já impede essa entrada — testar
  `null` só faz sentido em parâmetro `T?`.
- **Exceptions tratadas como parte do contrato**, com
  `assertFailsWith<IllegalArgumentException>` verificando tipo *e*
  mensagem.
- **`BigDecimal` comparado por valor** (`compareTo`), não com
  `assertEquals` direto — `1000 - 200.00` dá `800.00`, que não é `equals` a
  `800`.
- **Determinístico**: nenhuma dependência de `LocalDateTime.now()`, `Random`
  ou ordem de execução entre os testes.
