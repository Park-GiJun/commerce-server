package com.gijun.commerce.catalog.application.dto.result

import com.gijun.commerce.catalog.domain.product.enums.ProductSort
import com.gijun.commerce.catalog.domain.product.enums.ProductStatus
import com.gijun.commerce.catalog.domain.product.model.ProductModel
import com.gijun.commerce.catalog.domain.product.service.AdminProductCursorCodec
import com.gijun.commerce.catalog.domain.product.service.ProductCursorCodec
import com.gijun.commerce.catalog.domain.product.vo.AdminProductCursor
import com.gijun.commerce.catalog.domain.product.vo.PageSize
import com.gijun.commerce.catalog.domain.product.vo.ProductCursor
import com.gijun.commerce.catalog.domain.product.vo.ProductDescription
import com.gijun.commerce.catalog.domain.product.vo.ProductName
import com.gijun.commerce.contracts.vo.CategoryId
import com.gijun.commerce.contracts.vo.ImageUrl
import com.gijun.commerce.contracts.vo.Money
import com.gijun.commerce.contracts.vo.ProductId
import java.time.Instant

data class ProductResult(
    val productId: ProductId,
    val categoryId: CategoryId,
    val name: ProductName,
    val description: ProductDescription,
    val price: Money,
    val imageUrl: ImageUrl?,
    val publishedAt: Instant,
) {
    companion object {
        fun from(model: ProductModel): ProductResult =
            ProductResult(
                productId = model.productId,
                categoryId = model.categoryId,
                name = model.name,
                description = model.description,
                price = model.price,
                imageUrl = model.imageUrl,
                publishedAt = checkNotNull(model.publishedAt) { "공개되지 않은 상품은 조회 결과로 내보내지 않는다: ${model.productId}" },
            )
    }
}

data class ProductPageResult(
    val items: List<ProductResult>,
    val nextCursor: ProductCursor?,
) {
    companion object {
        fun of(
            rows: List<ProductModel>,
            size: PageSize,
            sort: ProductSort,
        ): ProductPageResult {
            val page = rows.take(size.value)
            val nextCursor = if (rows.size > size.value) ProductCursorCodec.after(sort, page.last()) else null
            return ProductPageResult(page.map(ProductResult::from), nextCursor)
        }
    }
}

data class CreateProductResult(
    val productId: ProductId,
    val status: ProductStatus,
) {
    companion object {
        fun from(model: ProductModel): CreateProductResult = CreateProductResult(model.productId, model.status)
    }
}

data class PublishProductResult(
    val productId: ProductId,
    val status: ProductStatus,
) {
    companion object {
        fun from(model: ProductModel): PublishProductResult = PublishProductResult(model.productId, model.status)
    }
}

data class AdminProductResult(
    val productId: ProductId,
    val categoryId: CategoryId,
    val name: ProductName,
    val price: Money,
    val imageUrl: ImageUrl?,
    val status: ProductStatus,
    val publishedAt: Instant?,
) {
    companion object {
        fun from(model: ProductModel): AdminProductResult =
            AdminProductResult(
                productId = model.productId,
                categoryId = model.categoryId,
                name = model.name,
                price = model.price,
                imageUrl = model.imageUrl,
                status = model.status,
                publishedAt = model.publishedAt,
            )
    }
}

data class AdminProductPageResult(
    val items: List<AdminProductResult>,
    val nextCursor: AdminProductCursor?,
) {
    companion object {
        fun of(
            rows: List<ProductModel>,
            size: PageSize,
        ): AdminProductPageResult {
            val page = rows.take(size.value)
            val nextCursor = if (rows.size > size.value) AdminProductCursorCodec.after(page.last()) else null
            return AdminProductPageResult(page.map(AdminProductResult::from), nextCursor)
        }
    }
}
