package io.dodn.commerce.core.api.assembler

import io.dodn.commerce.core.api.controller.v1.response.ProductDetailResponse
import io.dodn.commerce.core.domain.CouponService
import io.dodn.commerce.core.domain.FavoriteService
import io.dodn.commerce.core.domain.OrderService
import io.dodn.commerce.core.domain.ProductOptionService
import io.dodn.commerce.core.domain.ProductSectionService
import io.dodn.commerce.core.domain.ProductService
import io.dodn.commerce.core.domain.ProductWithStats
import io.dodn.commerce.core.domain.ReviewService
import io.dodn.commerce.core.domain.ReviewTarget
import io.dodn.commerce.core.enums.ReviewTargetType
import io.dodn.commerce.core.support.OffsetLimit
import io.dodn.commerce.core.support.Page
import org.springframework.stereotype.Component

@Component
class ProductAssembler(
    private val productService: ProductService,
    private val productSectionService: ProductSectionService,
    private val productOptionService: ProductOptionService,
    private val reviewService: ReviewService,
    private val couponService: CouponService,
    private val favoriteService: FavoriteService,
    private val orderService: OrderService,
) {
    fun getProducts(categoryId: Long, offsetLimit: OffsetLimit): Page<ProductWithStats> {
        val products = productService.findProducts(categoryId, offsetLimit)
        val productIds = products.content.map { it.id }
        val favoriteCounts = favoriteService.countByProductIds(productIds)
        val orderCounts = orderService.countByProductIds(productIds)

        return Page(
            content = products.content.map { product ->
                ProductWithStats(
                    product = product,
                    favoriteCount = favoriteCounts[product.id] ?: 0L,
                    orderCount = orderCounts[product.id] ?: 0L,
                )
            },
            hasNext = products.hasNext,
        )
    }

    fun getProductDetail(productId: Long): ProductDetailResponse {
        val product = productService.findProduct(productId)
        val sections = productSectionService.findSections(productId)
        val options = productOptionService.findOptions(productId)
        val rateSummary = reviewService.findRateSummary(ReviewTarget(ReviewTargetType.PRODUCT, productId))
        val coupons = couponService.getCouponsForProducts(listOf(productId))

        return ProductDetailResponse(product, sections, rateSummary, coupons, options)
    }
}
