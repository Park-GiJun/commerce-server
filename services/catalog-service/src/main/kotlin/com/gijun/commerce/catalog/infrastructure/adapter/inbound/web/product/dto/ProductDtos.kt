package com.gijun.commerce.catalog.infrastructure.adapter.inbound.web.product.dto

import com.gijun.commerce.catalog.application.dto.query.GetProductQuery
import com.gijun.commerce.catalog.application.dto.query.ListAdminProductsQuery
import com.gijun.commerce.catalog.application.dto.query.SearchProductsQuery
import com.gijun.commerce.catalog.application.dto.result.AdminProductPageResult
import com.gijun.commerce.catalog.application.dto.result.AdminProductResult
import com.gijun.commerce.catalog.application.dto.result.ProductPageResult
import com.gijun.commerce.catalog.application.dto.result.ProductResult
import com.gijun.commerce.catalog.domain.product.enums.ProductSort
import com.gijun.commerce.catalog.domain.product.enums.ProductStatus
import com.gijun.commerce.catalog.domain.product.service.AdminProductCursorCodec
import com.gijun.commerce.catalog.domain.product.service.ProductCursorCodec
import com.gijun.commerce.catalog.domain.product.vo.PageSize
import com.gijun.commerce.catalog.domain.product.vo.SearchKeyword
import com.gijun.commerce.catalog.shared.web.common.requestValue
import com.gijun.commerce.contracts.vo.CategoryId
import com.gijun.commerce.contracts.vo.ProductId
import java.time.Instant

data class ProductSearchRequest(
    val categoryId: String?,
    val q: String?,
    val sort: String?,
    val size: String?,
    val cursor: String?,
) {
    fun toQuery(): SearchProductsQuery {
        val productSort = requestValue("sort") { sort?.let(ProductSort::of) ?: ProductSort.DEFAULT }
        return SearchProductsQuery(
            categoryId = requestValue("categoryId") { categoryId?.let(::CategoryId) },
            keyword = requestValue("q") { SearchKeyword.ofOrNull(q) },
            sort = productSort,
            size = requestValue("size") { size?.let { PageSize(it.toInt()) } ?: PageSize.DEFAULT },
            cursor = requestValue("cursor") { cursor?.let { ProductCursorCodec.decode(it, productSort) } },
        )
    }
}

data class ProductRequest(
    val productId: String,
) {
    fun toQuery(): GetProductQuery = GetProductQuery(requestValue("productId") { ProductId(productId) })
}

data class ProductSummaryResponse(
    val productId: String,
    val categoryId: String,
    val name: String,
    val price: Long,
    val imageUrl: String?,
    val publishedAt: Instant,
) {
    companion object {
        fun from(result: ProductResult): ProductSummaryResponse =
            ProductSummaryResponse(
                productId = result.productId.value,
                categoryId = result.categoryId.value,
                name = result.name.value,
                price = result.price.value,
                imageUrl = result.imageUrl?.value,
                publishedAt = result.publishedAt,
            )
    }
}

data class ProductPageResponse(
    val items: List<ProductSummaryResponse>,
    val nextCursor: String?,
) {
    companion object {
        fun from(result: ProductPageResult): ProductPageResponse =
            ProductPageResponse(
                items = result.items.map(ProductSummaryResponse::from),
                nextCursor = result.nextCursor?.let(ProductCursorCodec::encode),
            )
    }
}

data class ProductDetailResponse(
    val productId: String,
    val categoryId: String,
    val name: String,
    val description: String,
    val price: Long,
    val imageUrl: String?,
    val publishedAt: Instant,
) {
    companion object {
        fun from(result: ProductResult): ProductDetailResponse =
            ProductDetailResponse(
                productId = result.productId.value,
                categoryId = result.categoryId.value,
                name = result.name.value,
                description = result.description.value,
                price = result.price.value,
                imageUrl = result.imageUrl?.value,
                publishedAt = result.publishedAt,
            )
    }
}

data class AdminProductListRequest(
    val status: String?,
    val size: String?,
    val cursor: String?,
) {
    fun toQuery(): ListAdminProductsQuery =
        ListAdminProductsQuery(
            status = requestValue("status") { status?.let(ProductStatus::valueOf) },
            size = requestValue("size") { size?.let { PageSize(it.toInt()) } ?: PageSize.DEFAULT },
            cursor = requestValue("cursor") { cursor?.let(AdminProductCursorCodec::decode) },
        )
}

data class AdminProductSummaryResponse(
    val productId: String,
    val categoryId: String,
    val name: String,
    val price: Long,
    val imageUrl: String?,
    val status: String,
    val publishedAt: Instant?,
) {
    companion object {
        fun from(result: AdminProductResult): AdminProductSummaryResponse =
            AdminProductSummaryResponse(
                productId = result.productId.value,
                categoryId = result.categoryId.value,
                name = result.name.value,
                price = result.price.value,
                imageUrl = result.imageUrl?.value,
                status = result.status.name,
                publishedAt = result.publishedAt,
            )
    }
}

data class AdminProductPageResponse(
    val items: List<AdminProductSummaryResponse>,
    val nextCursor: String?,
) {
    companion object {
        fun from(result: AdminProductPageResult): AdminProductPageResponse =
            AdminProductPageResponse(
                items = result.items.map(AdminProductSummaryResponse::from),
                nextCursor = result.nextCursor?.let(AdminProductCursorCodec::encode),
            )
    }
}
