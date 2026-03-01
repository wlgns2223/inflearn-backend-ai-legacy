package io.dodn.commerce.storage.db.core

import io.dodn.commerce.core.enums.EntityStatus
import io.dodn.commerce.core.enums.OrderState
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import java.time.LocalDateTime

interface OrderCountByProduct {
    val productId: Long
    val count: Long
}

interface OrderItemRepository : JpaRepository<OrderItemEntity, Long> {
    fun findByOrderId(orderId: Long): List<OrderItemEntity>
    fun findByOrderIdIn(orderId: Collection<Long>): List<OrderItemEntity>

    @Query(
        """
        SELECT item FROM OrderItemEntity item
            JOIN OrderEntity orderEntity ON item.orderId = orderEntity.id
        WHERE orderEntity.userId = :userId
            AND orderEntity.state = :state
            AND orderEntity.status = :status
            AND orderEntity.createdAt >= :fromDate
            AND item.productId = :productId
            AND item.status = :status
        """,
    )
    fun findRecentOrderItemsForProduct(
        userId: Long,
        productId: Long,
        state: OrderState,
        fromDate: LocalDateTime,
        status: EntityStatus,
    ): List<OrderItemEntity>

    @Query(
        """
        SELECT item.productId as productId, COUNT(DISTINCT item.orderId) as count
        FROM OrderItemEntity item
            JOIN OrderEntity o ON item.orderId = o.id
        WHERE item.productId IN :productIds
            AND o.state = :state
            AND o.status = :status
            AND o.createdAt >= :after
        GROUP BY item.productId
        """,
    )
    fun countOrdersByProductIds(productIds: Collection<Long>, state: OrderState, status: EntityStatus, after: LocalDateTime): List<OrderCountByProduct>
}
