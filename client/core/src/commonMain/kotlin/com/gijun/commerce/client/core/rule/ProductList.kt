package com.gijun.commerce.client.core.rule

import com.gijun.commerce.client.core.model.ProductPage
import com.gijun.commerce.client.core.model.ProductQuery

object ProductList {
    fun appended(
        shown: ProductPage,
        next: ProductPage,
    ): ProductPage = ProductPage(shown.items + next.items, next.nextCursor)

    fun refreshed(
        kept: ProductPage?,
        first: ProductPage,
    ): ProductPage {
        if (kept == null || first.nextCursor == null || kept.items.size <= first.items.size) return first
        return if (kept.items.take(first.items.size) == first.items) kept else first
    }

    fun sawMore(
        query: ProductQuery,
        shown: ProductPage,
    ): Boolean = shown.items.size > query.size
}
