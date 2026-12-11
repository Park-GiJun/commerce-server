package com.gijun.commerce.catalog.application.handler

import com.gijun.commerce.catalog.application.dto.condition.PublishedProductSearchCondition
import com.gijun.commerce.catalog.application.dto.query.GetProductQuery
import com.gijun.commerce.catalog.application.dto.query.SearchProductsQuery
import com.gijun.commerce.catalog.application.dto.result.ProductPageResult
import com.gijun.commerce.catalog.application.dto.result.ProductResult
import com.gijun.commerce.catalog.application.port.inbound.GetProductUseCase
import com.gijun.commerce.catalog.application.port.inbound.SearchProductsUseCase
import com.gijun.commerce.catalog.application.port.outbound.persistence.CategoryQueryPersistencePort
import com.gijun.commerce.catalog.application.port.outbound.persistence.ProductQueryPersistencePort
import com.gijun.commerce.catalog.domain.category.exception.CategoryNotFoundException
import com.gijun.commerce.catalog.domain.product.exception.ProductNotFoundException
import com.gijun.commerce.shared.application.port.outbound.TransactionPort
import org.springframework.stereotype.Service

@Service
class ProductQueryHandler(
    private val transactions: TransactionPort,
    private val products: ProductQueryPersistencePort,
    private val categories: CategoryQueryPersistencePort,
) : SearchProductsUseCase,
    GetProductUseCase {
    override suspend fun searchProducts(query: SearchProductsQuery): ProductPageResult {
        val rows =
            transactions.query {
                query.categoryId?.let { categories.findActiveById(it) ?: throw CategoryNotFoundException(it.value) }
                products.findPublished(
                    PublishedProductSearchCondition(
                        categoryId = query.categoryId,
                        keyword = query.keyword,
                        sort = query.sort,
                        cursor = query.cursor,
                        limit = query.size.value + 1,
                    ),
                )
            }
        return ProductPageResult.of(rows, query.size, query.sort)
    }

    override suspend fun getProduct(query: GetProductQuery): ProductResult {
        val product =
            transactions.query { products.findPublishedById(query.productId) }
                ?: throw ProductNotFoundException(query.productId.value)
        return ProductResult.from(product)
    }
}
