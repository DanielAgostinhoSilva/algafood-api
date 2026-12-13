package br.com.algawork.algafood.cozinha.infrastructure

import br.com.algawork.algafood.cozinha.infrastructure.persistence.model.CozinhaJpaEntity
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class CozinhaJpaEntityTest {

    private val id = UUID.fromString("0193b5a2-7c1e-7d3f-9a4b-1c2d3e4f5a6b")

    @Test
    @DisplayName("Deve ser igual a si mesma quando comparada com a própria instância")
    fun shouldBeEqualWhenComparedWithSameInstance() {
        // given
        val cozinha = CozinhaJpaEntity(id, "Tailandesa")

        // when
        val igual = cozinha.equals(cozinha)

        // then
        assertTrue(igual)
    }

    @Test
    @DisplayName("Deve ser igual quando outra instância tem o mesmo id, mesmo com nome diferente")
    fun shouldBeEqualWhenOtherInstanceHasSameIdAndDifferentName() {
        // given
        val cozinha = CozinhaJpaEntity(id, "Tailandesa")
        val outra = CozinhaJpaEntity(id, "Indiana")

        // when
        val igual = cozinha == outra

        // then
        assertTrue(igual)
    }

    @Test
    @DisplayName("Não deve ser igual quando outra instância tem id diferente, mesmo com o mesmo nome")
    fun shouldNotBeEqualWhenOtherInstanceHasDifferentId() {
        // given
        val cozinha = CozinhaJpaEntity(id, "Tailandesa")
        val outra = CozinhaJpaEntity(UUID.fromString("0193b5a2-7c1e-7d3f-9a4b-000000000000"), "Tailandesa")

        // when
        val igual = cozinha == outra

        // then
        assertFalse(igual)
    }

    @Test
    @DisplayName("Não deve ser igual quando comparada com objeto de outro tipo")
    fun shouldNotBeEqualWhenComparedWithOtherType() {
        // given
        val cozinha = CozinhaJpaEntity(id, "Tailandesa")

        // when
        val igual = cozinha.equals(id)

        // then
        assertFalse(igual)
    }

    @Test
    @DisplayName("Deve ter o mesmo hashCode quando as instâncias têm o mesmo id")
    fun shouldHaveSameHashCodeWhenInstancesHaveSameId() {
        // given
        val cozinha = CozinhaJpaEntity(id, "Tailandesa")
        val outra = CozinhaJpaEntity(id, "Indiana")

        // when
        val hashCodes = cozinha.hashCode() to outra.hashCode()

        // then
        assertEquals(hashCodes.first, hashCodes.second)
    }

    @Test
    @DisplayName("Deve ter hashCode diferente quando as instâncias têm ids diferentes")
    fun shouldHaveDifferentHashCodeWhenInstancesHaveDifferentIds() {
        // given
        val cozinha = CozinhaJpaEntity(id, "Tailandesa")
        val outra = CozinhaJpaEntity(UUID.fromString("0193b5a2-7c1e-7d3f-9a4b-000000000000"), "Tailandesa")

        // when
        val hashCodes = cozinha.hashCode() to outra.hashCode()

        // then
        assertNotEquals(hashCodes.first, hashCodes.second)
    }

    @Test
    @DisplayName("Deve ter o construtor sem argumentos exigido pelo Hibernate (gerado pelo plugin JPA do Kotlin)")
    fun shouldCreateInstanceWhenNoArgConstructorIsCalledByReflection() {
        // given
        val construtor = CozinhaJpaEntity::class.java.getDeclaredConstructor()

        // when
        val cozinha = construtor.newInstance()

        // then
        assertIs<CozinhaJpaEntity>(cozinha)
    }

    @Test
    @DisplayName("Deve exibir id e nome quando convertida para texto")
    fun shouldShowIdAndNameWhenConvertedToString() {
        // given
        val cozinha = CozinhaJpaEntity(id, "Tailandesa")

        // when
        val texto = cozinha.toString()

        // then
        assertEquals("CozinhaJpaEntity(id=0193b5a2-7c1e-7d3f-9a4b-1c2d3e4f5a6b, nome=Tailandesa)", texto)
    }
}
