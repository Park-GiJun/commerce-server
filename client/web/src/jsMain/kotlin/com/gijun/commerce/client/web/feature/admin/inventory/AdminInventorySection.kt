package com.gijun.commerce.client.web.feature.admin.inventory

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.gijun.commerce.client.core.state.Load
import com.gijun.commerce.client.core.text.AdminText
import com.gijun.commerce.client.web.feature.admin.AdminLayout
import com.gijun.commerce.client.web.feature.admin.PanelHint
import com.gijun.commerce.client.web.ui.Button
import com.gijun.commerce.client.web.ui.ButtonVariant
import com.gijun.commerce.client.web.ui.DsGrid
import com.gijun.commerce.client.web.ui.LoadView
import com.gijun.commerce.client.web.ui.attempt
import com.gijun.commerce.client.web.ui.focusSoon
import org.jetbrains.compose.web.dom.Div

@Composable
fun AdminInventorySection() {
    var list by remember { mutableStateOf<Load<StockList>>(Load.Loading) }
    var selectedId by remember { mutableStateOf<String?>(null) }
    var loadingMore by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) { list = Load.of { loadStocks(null) } }

    LoadView(list, "재고를 불러오는 중") { loaded ->
        val rows = remember(loaded) { stockRows(loaded.rows) }
        val columns = remember { stockColumns() }
        val selected = loaded.rows.firstOrNull { it.product.productId == selectedId }
        AdminLayout(
            panelTitle = "입고",
            panel = {
                if (selected == null) {
                    PanelHint(AdminText.PICK_PRODUCT)
                } else {
                    ReceiptForm(selected) { stock ->
                        val shown = (list as? Load.Ready)?.value ?: loaded
                        list = Load.Ready(shown.copy(rows = shown.rows.map { if (it.product.productId == stock.productId) it.copy(stock = stock) else it }))
                    }
                }
            },
        ) {
            DsGrid(columns, rows, "productId", "공개한 상품이 없습니다. 재고는 상품을 공개하면 0으로 생깁니다", label = "재고 목록") { action, productId ->
                if (action != ACTION_RECEIVE) return@DsGrid
                selectedId = productId
                scope.focusSoon(QUANTITY_ID)
            }
            val cursor = loaded.nextCursor
            if (cursor != null) {
                Div({ classes("more") }) {
                    Button("더 보기", ButtonVariant.Secondary, icon = "chevron-down", enabled = !loadingMore) {
                        loadingMore = true
                        scope.attempt {
                            try {
                                val next = loadStocks(cursor)
                                val shown = (list as? Load.Ready)?.value ?: loaded
                                val known = shown.rows.map { it.product.productId }.toSet()
                                list = Load.Ready(StockList(shown.rows + next.rows.filter { it.product.productId !in known }, next.nextCursor))
                            } finally {
                                loadingMore = false
                            }
                        }
                    }
                }
            }
        }
    }
}
