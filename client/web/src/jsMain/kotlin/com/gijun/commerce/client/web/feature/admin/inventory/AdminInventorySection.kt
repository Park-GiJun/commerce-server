package com.gijun.commerce.client.web.feature.admin.inventory

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.gijun.commerce.client.core.text.AdminLabelText
import com.gijun.commerce.client.core.text.AdminText
import com.gijun.commerce.client.core.text.UiText
import com.gijun.commerce.client.web.feature.admin.AdminLayout
import com.gijun.commerce.client.web.ui.DsGrid
import com.gijun.commerce.client.web.ui.LoadView
import com.gijun.commerce.client.web.ui.MoreButton
import com.gijun.commerce.client.web.ui.focusGridActionSoon
import com.gijun.commerce.client.web.ui.focusSoon
import com.gijun.commerce.client.web.ui.rememberCursorListState
import com.gijun.commerce.client.web.ui.rememberRetry

@Composable
fun AdminInventorySection() {
    val retry = rememberRetry()
    val list = rememberCursorListState<StockRow>(retry.turn) { it.product.productId }
    var selectedId by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(retry.turn) { list.load { loadStocks(null) } }
    val selected = list.items.firstOrNull { it.product.productId == selectedId }

    AdminLayout(
        panelTitle = AdminText.RECEIVE,
        panelHint = AdminText.PICK_PRODUCT.takeIf { selected == null },
        panel = {
            if (selected != null) {
                ReceiptForm(
                    selected,
                    onCancel = {
                        selectedId = null
                        scope.focusGridActionSoon(ACTION_RECEIVE, selected.product.productId)
                    },
                ) { stock -> list.put(selected.copy(stock = stock)) }
            }
        },
    ) {
        LoadView(list.load, AdminLabelText.LOADING_STOCKS, onRetry = retry::again) { loaded ->
            val rows = remember(loaded) { stockRows(loaded.items) }
            val columns = remember { stockColumns() }
            DsGrid(
                columns,
                rows,
                "productId",
                AdminText.NO_STOCKS,
                label = AdminLabelText.STOCK_LIST,
                currentKey = selected?.product?.productId,
                sortable = loaded.nextCursor == null,
            ) { action, productId ->
                if (action != ACTION_RECEIVE) return@DsGrid
                selectedId = productId
                scope.focusSoon(QUANTITY_ID)
            }
            if (loaded.nextCursor != null) {
                MoreButton(UiText.MORE, list.loadingMore) { list.more(scope) { loadStocks(it) } }
            }
        }
    }
}
