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
