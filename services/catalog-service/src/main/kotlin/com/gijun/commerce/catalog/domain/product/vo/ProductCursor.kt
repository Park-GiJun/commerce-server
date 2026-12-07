package com.gijun.commerce.catalog.domain.product.vo

import com.gijun.commerce.catalog.domain.product.enums.ProductSort
import com.gijun.commerce.contracts.vo.Money
import com.gijun.commerce.contracts.vo.ProductId
import java.time.Instant

sealed interface ProductCursor {
    val sort: ProductSort
    val productId: ProductId

    data class Latest(
        val publishedAt: Instant,
        override val productId: ProductId,
    ) : ProductCursor {
        override val sort: ProductSort get() = ProductSort.LATEST
    }

    data class Price(
        override val sort: ProductSort,
        val price: Money,
        override val productId: ProductId,
    ) : ProductCursor {
        init {
            require(sort == ProductSort.PRICE_ASC || sort == ProductSort.PRICE_DESC) { "가격 커서의 정렬이 아니다: $sort" }
        }
    }
}
