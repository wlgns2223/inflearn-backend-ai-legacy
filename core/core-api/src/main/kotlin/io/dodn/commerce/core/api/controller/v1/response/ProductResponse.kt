package io.dodn.commerce.core.api.controller.v1.response

import io.dodn.commerce.core.domain.ProductWithStats
import java.math.BigDecimal

data class ProductResponse(
    val name: String,
    val thumbnailUrl: String,
    val description: String,
    val shortDescription: String,
    val costPrice: BigDecimal,
    val salesPrice: BigDecimal,
    val discountedPrice: BigDecimal,
    val favoriteCount: Long,
    val orderCount: Long,
) {
    companion object {
        fun of(products: List<ProductWithStats>): List<ProductResponse> {
            return products.map {
                ProductResponse(
                    name = it.product.name,
                    thumbnailUrl = it.product.thumbnailUrl,
                    description = it.product.description,
                    shortDescription = it.product.shortDescription,
                    costPrice = it.product.price.costPrice,
                    salesPrice = it.product.price.salesPrice,
                    discountedPrice = it.product.price.discountedPrice,
                    favoriteCount = it.favoriteCount,
                    orderCount = it.orderCount,
                )
            }
        }
    }
}
