package br.com.algawork.algafood.infra.persistence.model

import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class CidadeJpaEntityTest {

    private val id = UUID.fromString("0193b5a2-7c1e-7d3f-9a4b-1c2d3e4f5a6b")
    private val outroId = UUID.fromString("0193b5a2-7c1e-7d3f-9a4b-000000000000")
    private val minasGerais = EstadoJpaEntity(UUID.fromString("0193b5a2-7c1e-7d3f-9a4b-aaaaaaaaaaaa"), "Minas Gerais")
    private val saoPaulo = EstadoJpaEntity(UUID.fromString("0193b5a2-7c1e-7d3f-9a4b-bbbbbbbbbbbb"), "São Paulo")

    @Test
    @DisplayName("Deve ser igual a si mesma quando comparada com a própria instância")
    fun shouldBeEqualWhenComparedWithSameInstance() {
        // given
        val cidade = CidadeJpaEntity(id, "Uberlândia", minasGerais)

        // when
        val igual = cidade.equals(cidade)

        // then
        assertTrue(igual)
    }

    @Test
    @DisplayName("Deve ser igual quando outra instância tem o mesmo id, mesmo com nome e estado diferentes")
    fun shouldBeEqualWhenOtherInstanceHasSameIdAndDifferentData() {
        // given
        val cidade = CidadeJpaEntity(id, "Uberlândia", minasGerais)
        val outra = CidadeJpaEntity(id, "Campinas", saoPaulo)

        // when
        val igual = cidade == outra

        // then
        assertTrue(igual)
    }

    @Test
    @DisplayName("Não deve ser igual quando outra instância tem id diferente, mesmo com os mesmos dados")
    fun shouldNotBeEqualWhenOtherInstanceHasDifferentId() {
        // given
        val cidade = CidadeJpaEntity(id, "Uberlândia", minasGerais)
        val outra = CidadeJpaEntity(outroId, "Uberlândia", minasGerais)

        // when
        val igual = cidade == outra

        // then
        assertFalse(igual)
    }

    @Test
    @DisplayName("Não deve ser igual quando comparada com objeto de outro tipo")
    fun shouldNotBeEqualWhenComparedWithOtherType() {
        // given
        val cidade = CidadeJpaEntity(id, "Uberlândia", minasGerais)

        // when
        val igual = cidade.equals(id)

        // then
        assertFalse(igual)
    }

    @Test
    @DisplayName("Deve ter o mesmo hashCode quando as instâncias têm o mesmo id")
    fun shouldHaveSameHashCodeWhenInstancesHaveSameId() {
        // given
        val cidade = CidadeJpaEntity(id, "Uberlândia", minasGerais)
        val outra = CidadeJpaEntity(id, "Campinas", saoPaulo)

        // when
        val hashCodes = cidade.hashCode() to outra.hashCode()

        // then
        assertEquals(hashCodes.first, hashCodes.second)
    }

    @Test
    @DisplayName("Deve ter hashCode diferente quando as instâncias têm ids diferentes")
    fun shouldHaveDifferentHashCodeWhenInstancesHaveDifferentIds() {
        // given
        val cidade = CidadeJpaEntity(id, "Uberlândia", minasGerais)
        val outra = CidadeJpaEntity(outroId, "Uberlândia", minasGerais)

        // when
        val hashCodes = cidade.hashCode() to outra.hashCode()

        // then
        assertNotEquals(hashCodes.first, hashCodes.second)
    }

    @Test
    @DisplayName("Deve ter o construtor sem argumentos exigido pelo Hibernate (gerado pelo plugin JPA do Kotlin)")
    fun shouldCreateInstanceWhenNoArgConstructorIsCalledByReflection() {
        // given
        val construtor = CidadeJpaEntity::class.java.getDeclaredConstructor()

        // when
        val cidade = construtor.newInstance()

        // then
        assertIs<CidadeJpaEntity>(cidade)
    }

    @Test
    @DisplayName("Deve exibir id, nome e só o id do estado quando convertida para texto")
    fun shouldShowIdNameAndEstadoIdWhenConvertedToString() {
        // given
        val cidade = CidadeJpaEntity(id, "Uberlândia", minasGerais)

        // when
        val texto = cidade.toString()

        // then
        assertEquals(
            "CidadeJpaEntity(id=0193b5a2-7c1e-7d3f-9a4b-1c2d3e4f5a6b, nome=Uberlândia, " +
                "estadoId=0193b5a2-7c1e-7d3f-9a4b-aaaaaaaaaaaa)",
            texto,
        )
    }
}
