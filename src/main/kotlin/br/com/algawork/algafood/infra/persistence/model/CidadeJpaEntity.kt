package br.com.algawork.algafood.infra.persistence.model

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.JoinColumn
import jakarta.persistence.ManyToOne
import jakarta.persistence.Table
import org.hibernate.annotations.JdbcTypeCode
import org.hibernate.type.SqlTypes
import java.util.UUID

/**
 * Entidade de persistência da tabela `cidade` (migrations V002 e V003).
 *
 * Mesmas decisões da [CozinhaJpaEntity] para id e propriedades `val`.
 *
 * Cada cidade pertence a um estado: `@ManyToOne` mapeia a FK `estado_id`. Sem
 * `fetch` explícito, o padrão do JPA para `@ManyToOne` é EAGER (o estado vem
 * junto na mesma consulta), como no curso neste ponto.
 */
@Suppress("JpaEntityWithValAttributes")
@Entity
@Table(name = "cidade")
class CidadeJpaEntity(
    @Id
    @JdbcTypeCode(SqlTypes.BINARY)
    @Column(name = "id", nullable = false, updatable = false, columnDefinition = "binary(16)")
    val id: UUID,

    @Column(name = "nome", nullable = false, length = 80)
    val nome: String,

    @ManyToOne(optional = false)
    @JoinColumn(name = "estado_id", nullable = false)
    val estado: EstadoJpaEntity,
) {

    // Igualdade só pelo id (nunca data class em @Entity).
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is CidadeJpaEntity) return false
        return id == other.id
    }

    override fun hashCode(): Int = id.hashCode()

    // Mostra só o id do estado: imprimir o objeto inteiro poderia disparar uma
    // consulta (se um dia o relacionamento virar LAZY) e poluir o log.
    override fun toString(): String = "CidadeJpaEntity(id=$id, nome=$nome, estadoId=${estado.id})"
}
