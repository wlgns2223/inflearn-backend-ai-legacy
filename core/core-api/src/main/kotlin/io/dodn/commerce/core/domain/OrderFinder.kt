package io.dodn.commerce.core.domain

import io.dodn.commerce.core.enums.EntityStatus
import io.dodn.commerce.core.enums.OrderState
import io.dodn.commerce.storage.db.core.OrderItemRepository
import org.springframework.stereotype.Component
import java.time.LocalDateTime

@Component
class OrderFinder(
    private val orderItemRepository: OrderItemRepository,
) {
    fun countByProductIds(productIds: List<Long>): Map<Long, Long> {
        if (productIds.isEmpty()) return emptyMap()
        val cutoff = LocalDateTime.now().minusDays(ProductStatsPolicy.ORDER_COUNT_PERIOD_DAYS)
        return orderItemRepository.countOrdersByProductIds(productIds, OrderState.PAID, EntityStatus.ACTIVE, cutoff)
            .associate { it.productId to it.count }
    }
}