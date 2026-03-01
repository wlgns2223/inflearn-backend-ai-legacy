package io.dodn.commerce.storage.db.core

import io.dodn.commerce.core.enums.EntityStatus
import org.springframework.data.domain.Pageable
import org.springframework.data.domain.Slice
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import java.time.LocalDateTime

interface FavoriteCountByProduct {
    val productId: Long
    val count: Long
}

interface FavoriteRepository : JpaRepository<FavoriteEntity, Long> {
    fun findByUserIdAndProductId(userId: Long, productId: Long): FavoriteEntity?
    fun findByUserIdAndStatusAndUpdatedAtAfter(userId: Long, status: EntityStatus, updatedAtAfter: LocalDateTime, pageable: Pageable): Slice<FavoriteEntity>

    @Query(
        """
        SELECT f.productId as productId, COUNT(f) as count
        FROM FavoriteEntity f
        WHERE f.productId IN :productIds
            AND f.status = :status
            AND f.favoritedAt >= :after
        GROUP BY f.productId
        """,
    )
    fun countByProductIds(productIds: Collection<Long>, status: EntityStatus, after: LocalDateTime): List<FavoriteCountByProduct>
}
