package io.dodn.commerce.core.domain

import io.dodn.commerce.storage.db.core.ProductOptionRepository
import org.springframework.stereotype.Component

@Component
class ProductOptionFinder(
    private val productOptionRepository: ProductOptionRepository,
) {
    fun findOptions(productId: Long): List<ProductOption> {
        return productOptionRepository.findByProductId(productId)
            .filter { it.isActive() }
            .map { ProductOption(it.id, it.name, it.value, it.additionalPrice) }
    }
}