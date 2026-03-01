package io.dodn.commerce.core.api.controller.v1.response

import java.math.BigDecimal

data class ProductOptionResponse(
    val name: String,
    val value: String,
    val thumbnailUrl: String,
    val description: String,
    val costPrice: BigDecimal,
    val salesPrice: BigDecimal,
    val discountedPrice: BigDecimal,
    val stockQuantity: Int,
    val sortOrder: Int,
)