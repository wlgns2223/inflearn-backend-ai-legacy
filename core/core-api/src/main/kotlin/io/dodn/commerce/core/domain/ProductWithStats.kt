package io.dodn.commerce.core.domain

data class ProductWithStats(
    val product: Product,
    val favoriteCount: Long,
    val orderCount: Long,
)