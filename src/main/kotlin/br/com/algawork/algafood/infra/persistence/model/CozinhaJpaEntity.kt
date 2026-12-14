package br.com.algawork.algafood.infra.persistence.model

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Table
import org.hibernate.annotations.JdbcTypeCode
import org.hibernate.type.SqlTypes
import java.util.UUID

/**
 * Entidade de persistência da tabela `cozinha` (migration V001).
 *
 * O id é um UUID atribuído pela entidade de domínio (não é gerado pelo banco),
 * gravado em `binary(16)`. O `@JdbcTypeCode(BINARY)` fixa esse tipo de forma
 * explícita, sem depender do mapeamento padrão de `UUID` do dialeto, e o
 * `ddl-auto: validate` confere com a coluna criada pelas migrations.
 *
 * Propriedades `val` de propósito: o nosso código não altera a entidade (ela é
 * montada pelo mapper a partir do domínio). O Hibernate grava os campos por
 * reflexão ao carregar do banco, o que é o comportamento esperado; por isso o
 * aviso da IDE sobre `val` em entidade JPA é suprimido.
 */
@Suppress("JpaEntityWithValAttributes")
@Entity
@Table(name = "cozinha")
class CozinhaJpaEntity(
    @Id
    @JdbcTypeCode(SqlTypes.BINARY)
    @Column(name = "id", nullable = false, updatable = false, columnDefinition = "binary(16)")
    val id: UUID,

    @Column(name = "nome", nullable = false, length = 60)
    val nome: String,
) {

    // Igualdade só pelo id (nunca data class em @Entity): estável entre
    // instâncias gerenciadas, proxies e objetos destacados.
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is CozinhaJpaEntity) return false
        return id == other.id
    }

    override fun hashCode(): Int = id.hashCode()

    override fun toString(): String = "CozinhaJpaEntity(id=$id, nome=$nome)"
}
