package com.gijun.commerce.client.web.feature.admin.inventory

import com.gijun.commerce.client.contract.ProductStatus
import com.gijun.commerce.client.core.model.AdminProductQuery
import com.gijun.commerce.client.core.model.Product
import com.gijun.commerce.client.core.model.Stock
import com.gijun.commerce.client.web.app.Backend
import com.gijun.commerce.client.web.ui.CursorPage

data class StockRow(
    val product: Product,
    val stock: Stock,
)

suspend fun loadStocks(cursor: String?): CursorPage<StockRow> {
    val page = Backend.api.adminProducts(AdminProductQuery(ProductStatus.PUBLISHED, cursor))
    return CursorPage(page.items.map { StockRow(it, Backend.api.stock(it.productId)) }, page.nextCursor)
}
