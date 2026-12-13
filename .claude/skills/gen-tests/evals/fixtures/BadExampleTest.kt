package br.com.acme.pedido

import org.junit.jupiter.api.Test
import org.springframework.boot.test.context.SpringBootTest
import java.math.BigDecimal
import java.time.LocalDateTime
import kotlin.test.assertNotNull

@SpringBootTest
class CalculadoraDescontoServiceTest {

    private val calculadora = CalculadoraDescontoService(
        object : DescontoAuditoria {
            override fun registrar(tipoCliente: ClienteTipo, percentualAplicado: BigDecimal) {
            }
        }
    )

    companion object {
        var ultimoResultado: BigDecimal? = null
    }

    @Test
    fun test1() {
        val resultado = calculadora.calcular(BigDecimal("1000"), ClienteTipo.VIP)
        ultimoResultado = resultado

        assertNotNull(resultado)
    }

    @Test
    fun test2() {
        if (LocalDateTime.now().hour >= 0) {
            val resultado = calculadora.calcular(BigDecimal("300"), ClienteTipo.REGULAR)
            assertNotNull(resultado)
        }

        assertNotNull(ultimoResultado)
    }
}
