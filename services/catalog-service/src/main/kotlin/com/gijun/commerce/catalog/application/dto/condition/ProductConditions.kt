package com.gijun.commerce.catalog.application.dto.condition

import com.gijun.commerce.catalog.domain.product.enums.ProductSort
import com.gijun.commerce.catalog.domain.product.enums.ProductStatus
import com.gijun.commerce.catalog.domain.product.vo.AdminProductCursor
import com.gijun.commerce.catalog.domain.product.vo.ProductCursor
import com.gijun.commerce.catalog.domain.product.vo.PublishedProductCursor
import com.gijun.commerce.catalog.domain.product.vo.SearchKeyword
import com.gijun.commerce.contracts.vo.CategoryId

data class PublishedProductSearchCondition(
    val categoryId: CategoryId?,
    val keyword: SearchKeyword?,
    val sort: ProductSort,
    val cursor: ProductCursor?,
    val limit: Int,
)

data class AdminProductListCondition(
    val status: ProductStatus?,
    val cursor: AdminProductCursor?,
    val limit: Int,
)

data class PublishedProductScanCondition(
    val cursor: PublishedProductCursor?,
    val limit: Int,
)
