package com.gijun.commerce.catalog.application.dto.query

import com.gijun.commerce.catalog.domain.product.enums.ProductSort
import com.gijun.commerce.catalog.domain.product.enums.ProductStatus
import com.gijun.commerce.catalog.domain.product.vo.AdminProductCursor
import com.gijun.commerce.catalog.domain.product.vo.PageSize
import com.gijun.commerce.catalog.domain.product.vo.ProductCursor
import com.gijun.commerce.catalog.domain.product.vo.PublishedProductCursor
import com.gijun.commerce.catalog.domain.product.vo.SearchKeyword
import com.gijun.commerce.contracts.vo.CategoryId
import com.gijun.commerce.contracts.vo.ProductId

data class GetProductQuery(
    val productId: ProductId,
)

data class SearchProductsQuery(
    val categoryId: CategoryId? = null,
    val keyword: SearchKeyword? = null,
    val sort: ProductSort = ProductSort.DEFAULT,
    val size: PageSize = PageSize.DEFAULT,
    val cursor: ProductCursor? = null,
) {
    init {
        require(cursor == null || cursor.sort == sort) { "커서의 정렬이 요청의 정렬과 다르다" }
    }
}

data class ListAdminProductsQuery(
    val status: ProductStatus? = null,
    val size: PageSize = PageSize.DEFAULT,
    val cursor: AdminProductCursor? = null,
)

data class ListInternalProductsQuery(
    val size: PageSize = PageSize.DEFAULT,
    val cursor: PublishedProductCursor? = null,
)
