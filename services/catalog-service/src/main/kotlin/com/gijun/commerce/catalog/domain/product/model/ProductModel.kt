package com.gijun.commerce.catalog.domain.product.model

import com.gijun.commerce.catalog.domain.category.exception.CategoryInactiveException
import com.gijun.commerce.catalog.domain.category.exception.CategoryNotLeafException
import com.gijun.commerce.catalog.domain.category.model.CategoryModel
import com.gijun.commerce.catalog.domain.product.enums.ProductStatus
import com.gijun.commerce.catalog.domain.product.vo.ProductDescription
import com.gijun.commerce.catalog.domain.product.vo.ProductName
import com.gijun.commerce.contracts.vo.CategoryId
import com.gijun.commerce.contracts.vo.ImageUrl
import com.gijun.commerce.contracts.vo.Money
import com.gijun.commerce.contracts.vo.ProductId
import java.time.Instant

data class ProductModel(
    val productId: ProductId,
    val categoryId: CategoryId,
    val name: ProductName,
    val description: ProductDescription,
    val price: Money,
    val imageUrl: ImageUrl?,
    val status: ProductStatus,
    val createdAt: Instant,
    val publishedAt: Instant?,
) {
    init {
        require(price > Money.ZERO) { "상품 가격은 0보다 크다: $productId" }
        require((status == ProductStatus.PUBLISHED) == (publishedAt != null)) { "공개된 상품만 공개 시각이 있다: $productId" }
    }

    val isPublished: Boolean get() = status == ProductStatus.PUBLISHED

    companion object {
        fun create(
            productId: ProductId,
            category: CategoryModel,
            name: ProductName,
            description: ProductDescription,
            price: Money,
            imageUrl: ImageUrl?,
            createdAt: Instant,
        ): ProductModel {
            if (!category.isActive) throw CategoryInactiveException(category.categoryId.value)
            if (!category.isLeaf) throw CategoryNotLeafException(category.categoryId.value)
            return ProductModel(
                productId = productId,
                categoryId = category.categoryId,
                name = name,
                description = description,
                price = price,
                imageUrl = imageUrl,
                status = ProductStatus.DRAFT,
                createdAt = createdAt,
                publishedAt = null,
            )
        }
    }
}
