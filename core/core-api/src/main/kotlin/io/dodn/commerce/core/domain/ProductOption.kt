package io.dodn.commerce.core.domain

import java.math.BigDecimal

data class ProductOption(
    val id: Long,
    val name: String,
    val value: String,
    val additionalPrice: BigDecimal,
)
