package br.com.algawork.algafood.infra.persistence.model

import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class EstadoJpaEntityTest {

    private val id = UUID.fromString("0193b5a2-7c1e-7d3f-9a4b-1c2d3e4f5a6b")
    private val outroId = UUID.fromString("0193b5a2-7c1e-7d3f-9a4b-000000000000")

    @Test
    @DisplayName("Deve ser igual a si mesmo quando comparado com a própria instância")
    fun shouldBeEqualWhenComparedWithSameInstance() {
        // given
        val estado = EstadoJpaEntity(id, "Minas Gerais")

        // when
        val igual = estado.equals(estado)

        // then
        assertTrue(igual)
    }

    @Test
    @DisplayName("Deve ser igual quando outra instância tem o mesmo id, mesmo com nome diferente")
    fun shouldBeEqualWhenOtherInstanceHasSameIdAndDifferentName() {
        // given
        val estado = EstadoJpaEntity(id, "Minas Gerais")
        val outro = EstadoJpaEntity(id, "São Paulo")

        // when
        val igual = estado == outro

        // then
        assertTrue(igual)
    }

    @Test
    @DisplayName("Não deve ser igual quando outra instância tem id diferente, mesmo com o mesmo nome")
    fun shouldNotBeEqualWhenOtherInstanceHasDifferentId() {
        // given
        val estado = EstadoJpaEntity(id, "Minas Gerais")
        val outro = EstadoJpaEntity(outroId, "Minas Gerais")

        // when
        val igual = estado == outro

        // then
        assertFalse(igual)
    }

    @Test
    @DisplayName("Não deve ser igual quando comparado com objeto de outro tipo")
    fun shouldNotBeEqualWhenComparedWithOtherType() {
        // given
        val estado = EstadoJpaEntity(id, "Minas Gerais")

        // when
        val igual = estado.equals(id)

        // then
        assertFalse(igual)
    }

    @Test
    @DisplayName("Deve ter o mesmo hashCode quando as instâncias têm o mesmo id")
    fun shouldHaveSameHashCodeWhenInstancesHaveSameId() {
        // given
        val estado = EstadoJpaEntity(id, "Minas Gerais")
        val outro = EstadoJpaEntity(id, "São Paulo")

        // when
        val hashCodes = estado.hashCode() to outro.hashCode()

        // then
        assertEquals(hashCodes.first, hashCodes.second)
    }

    @Test
    @DisplayName("Deve ter hashCode diferente quando as instâncias têm ids diferentes")
    fun shouldHaveDifferentHashCodeWhenInstancesHaveDifferentIds() {
        // given
        val estado = EstadoJpaEntity(id, "Minas Gerais")
        val outro = EstadoJpaEntity(outroId, "Minas Gerais")

        // when
        val hashCodes = estado.hashCode() to outro.hashCode()

        // then
        assertNotEquals(hashCodes.first, hashCodes.second)
    }

    @Test
    @DisplayName("Deve ter o construtor sem argumentos exigido pelo Hibernate (gerado pelo plugin JPA do Kotlin)")
    fun shouldCreateInstanceWhenNoArgConstructorIsCalledByReflection() {
        // given
        val construtor = EstadoJpaEntity::class.java.getDeclaredConstructor()

        // when
        val estado = construtor.newInstance()

        // then
        assertIs<EstadoJpaEntity>(estado)
    }

    @Test
    @DisplayName("Deve exibir id e nome quando convertido para texto")
    fun shouldShowIdAndNameWhenConvertedToString() {
        // given
        val estado = EstadoJpaEntity(id, "Minas Gerais")

        // when
        val texto = estado.toString()

        // then
        assertEquals("EstadoJpaEntity(id=0193b5a2-7c1e-7d3f-9a4b-1c2d3e4f5a6b, nome=Minas Gerais)", texto)
    }
}
