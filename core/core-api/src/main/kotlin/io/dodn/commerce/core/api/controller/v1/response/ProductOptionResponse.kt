package io.dodn.commerce.core.api.controller.v1.response

import java.math.BigDecimal

data class ProductOptionResponse(
    val name: String,
    val value: String,
    val additionalPrice: BigDecimal,
)