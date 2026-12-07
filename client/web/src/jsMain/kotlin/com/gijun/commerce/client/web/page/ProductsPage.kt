package com.gijun.commerce.client.web.page

import androidx.compose.runtime.Composable
import com.gijun.commerce.client.core.format.Format
import com.gijun.commerce.client.core.model.Product
import com.gijun.commerce.client.core.nav.Route
import com.gijun.commerce.client.web.Backend
import com.gijun.commerce.client.web.Router
import com.gijun.commerce.client.web.ui.Card
import com.gijun.commerce.client.web.ui.DsGrid
import com.gijun.commerce.client.web.ui.GridColumn
import com.gijun.commerce.client.web.ui.LoadView
import com.gijun.commerce.client.web.ui.PageHeader
import com.gijun.commerce.client.web.ui.dsObject
import com.gijun.commerce.client.web.ui.escapeHtml
import com.gijun.commerce.client.web.ui.rememberLoad

private const val GRID_HEIGHT = 480

private val COLUMNS =
    listOf(
        GridColumn("productId", "상품 번호", width = 120),
        GridColumn("name", "상품", render = { value, _ -> escapeHtml(value.toString()) }),
        GridColumn("categoryId", "분류", width = 120),
        GridColumn("priceText", "가격", width = 140, align = "right"),
    )

@Composable
fun ProductsPage() {
    val products = rememberLoad { Backend.api.products() }
    PageHeader("상품", "공개된 상품입니다. 로그인하지 않아도 볼 수 있습니다.")
    Card {
        LoadView(products, "상품을 불러오는 중") { list ->
            DsGrid(
                columns = COLUMNS,
                rows = list.map { it.toRow() },
                rowKey = "productId",
                emptyText = "공개된 상품이 없습니다",
                height = GRID_HEIGHT,
                onRowClick = { row -> Router.go(Route.productUrl(row.productId.toString())) },
            )
        }
    }
}

private fun Product.toRow(): Any =
    dsObject(
        "productId" to productId,
        "name" to name,
        "categoryId" to categoryId,
        "priceText" to Format.won(price),
    )
