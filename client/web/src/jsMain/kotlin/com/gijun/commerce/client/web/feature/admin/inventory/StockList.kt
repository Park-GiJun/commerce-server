package com.gijun.commerce.client.web.feature.admin.inventory

import com.gijun.commerce.client.contract.ProductStatus
import com.gijun.commerce.client.core.model.AdminProductQuery
import com.gijun.commerce.client.core.model.Product
import com.gijun.commerce.client.core.model.Stock
import com.gijun.commerce.client.web.app.Backend

data class StockRow(
    val product: Product,
    val stock: Stock,
)

data class StockList(
    val rows: List<StockRow>,
    val nextCursor: String?,
)

suspend fun loadStocks(cursor: String?): StockList {
    val page = Backend.api.adminProducts(AdminProductQuery(ProductStatus.PUBLISHED, cursor))
    return StockList(page.items.map { StockRow(it, Backend.api.stock(it.productId)) }, page.nextCursor)
}
