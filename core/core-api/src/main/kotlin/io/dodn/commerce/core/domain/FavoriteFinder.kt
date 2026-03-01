package io.dodn.commerce.core.domain

import io.dodn.commerce.core.enums.EntityStatus
import io.dodn.commerce.storage.db.core.FavoriteRepository
import org.springframework.stereotype.Component
import java.time.LocalDateTime

@Component
class FavoriteFinder(
    private val favoriteRepository: FavoriteRepository,
) {
    fun countByProductIds(productIds: List<Long>): Map<Long, Long> {
        if (productIds.isEmpty()) return emptyMap()
        val cutoff = LocalDateTime.now().minusDays(ProductStatsPolicy.FAVORITE_COUNT_PERIOD_DAYS)
        return favoriteRepository.countByProductIds(productIds, EntityStatus.ACTIVE, cutoff)
            .associate { it.productId to it.count }
    }
}