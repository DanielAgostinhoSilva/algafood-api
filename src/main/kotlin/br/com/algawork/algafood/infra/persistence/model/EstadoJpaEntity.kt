package br.com.algawork.algafood.infra.persistence.model

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Table
import org.hibernate.annotations.JdbcTypeCode
import org.hibernate.type.SqlTypes
import java.util.UUID

/**
 * Entidade de persistência da tabela `estado` (migration V003).
 *
 * Mesmas decisões da [CozinhaJpaEntity]: id UUID atribuído pelo domínio em
 * `binary(16)` (com `@JdbcTypeCode(BINARY)` fixando o tipo) e
 * propriedades `val`, gravadas pelo Hibernate por reflexão.
 */
@Suppress("JpaEntityWithValAttributes")
@Entity
@Table(name = "estado")
class EstadoJpaEntity(
    @Id
    @JdbcTypeCode(SqlTypes.BINARY)
    @Column(name = "id", nullable = false, updatable = false, columnDefinition = "binary(16)")
    val id: UUID,

    @Column(name = "nome", nullable = false, length = 80, unique = true)
    val nome: String,
) {

    // Igualdade só pelo id (nunca data class em @Entity).
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is EstadoJpaEntity) return false
        return id == other.id
    }

    override fun hashCode(): Int = id.hashCode()

    override fun toString(): String = "EstadoJpaEntity(id=$id, nome=$nome)"
}
