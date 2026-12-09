package com.gijun.commerce.client.web.feature.admin.inventory

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.gijun.commerce.client.contract.ProductStatus
import com.gijun.commerce.client.core.format.Format
import com.gijun.commerce.client.core.model.AdminProductQuery
import com.gijun.commerce.client.core.model.ExactMath
import com.gijun.commerce.client.core.model.Product
import com.gijun.commerce.client.core.model.Stock
import com.gijun.commerce.client.core.rule.StockRules
import com.gijun.commerce.client.core.state.Load
import com.gijun.commerce.client.core.text.AdminText
import com.gijun.commerce.client.web.app.Backend
import com.gijun.commerce.client.web.feature.order.Field
import com.gijun.commerce.client.web.platform.newIdempotencyKey
import com.gijun.commerce.client.web.ui.AdminLayout
import com.gijun.commerce.client.web.ui.Button
import com.gijun.commerce.client.web.ui.ButtonVariant
import com.gijun.commerce.client.web.ui.DsGrid
import com.gijun.commerce.client.web.ui.FormError
import com.gijun.commerce.client.web.ui.FormField
import com.gijun.commerce.client.web.ui.GridColumn
import com.gijun.commerce.client.web.ui.LoadView
import com.gijun.commerce.client.web.ui.PINNED_RIGHT
import com.gijun.commerce.client.web.ui.PanelHint
import com.gijun.commerce.client.web.ui.Tone
import com.gijun.commerce.client.web.ui.actionButtonHtml
import com.gijun.commerce.client.web.ui.attempt
import com.gijun.commerce.client.web.ui.dsObject
import com.gijun.commerce.client.web.ui.focusById
import com.gijun.commerce.client.web.ui.focusSoon
import com.gijun.commerce.client.web.ui.toast
import org.jetbrains.compose.web.attributes.InputType
import org.jetbrains.compose.web.attributes.onSubmit
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.Form
import org.jetbrains.compose.web.dom.Input

private const val ACTION_RECEIVE = "receive"
private const val QUANTITY_ID = "receipt-quantity"
private const val QUANTITY_DIGITS = 9
private const val WIDTH_ID = 84
private const val WIDTH_QUANTITY = 96
private const val WIDTH_ACTION = 84

private data class StockRow(
    val product: Product,
    val stock: Stock,
)

private data class StockList(
    val rows: List<StockRow>,
    val nextCursor: String?,
)

private suspend fun loadStocks(cursor: String?): StockList {
    val page = Backend.api.adminProducts(AdminProductQuery(ProductStatus.PUBLISHED, cursor))
    return StockList(page.items.map { StockRow(it, Backend.api.stock(it.productId)) }, page.nextCursor)
}

@Composable
fun AdminInventorySection() {
    var list by remember { mutableStateOf<Load<StockList>>(Load.Loading) }
    var selectedId by remember { mutableStateOf<String?>(null) }
    var loadingMore by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) { list = Load.of { loadStocks(null) } }

    LoadView(list, "재고를 불러오는 중") { loaded ->
        val rows =
            remember(loaded) {
                loaded.rows.map { (product, stock) ->
                    dsObject(
                        "productId" to product.productId,
                        "name" to product.name,
                        "available" to stock.availableQuantity.toDouble(),
                        "reserved" to stock.reservedQuantity.toDouble(),
                        "total" to ExactMath.add(stock.availableQuantity, stock.reservedQuantity).toDouble(),
                    )
                }
            }
        val columns =
            remember {
                listOf(
                    GridColumn("productId", "상품 ID", width = WIDTH_ID),
                    GridColumn("name", "이름"),
                    GridColumn("available", "가용", width = WIDTH_QUANTITY, numeric = true),
                    GridColumn("reserved", "예약", width = WIDTH_QUANTITY, numeric = true),
                    GridColumn("total", "합계", width = WIDTH_QUANTITY, numeric = true),
                    GridColumn("action", "할 일", width = WIDTH_ACTION, sortable = false, pinned = PINNED_RIGHT, render = { _, row ->
                        actionButtonHtml(ACTION_RECEIVE, row.productId.toString(), "입고")
                    }),
                )
            }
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

@Composable
private fun ReceiptForm(
    row: StockRow,
    onReceived: (Stock) -> Unit,
) {
    val productId = row.product.productId
    var text by remember(productId) { mutableStateOf("") }
    var attempt by remember(productId) { mutableStateOf(0) }
    var submitted by remember(productId) { mutableStateOf(false) }
    var busy by remember(productId) { mutableStateOf(false) }
    var failure by remember(productId) { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val quantity = StockRules.receiptQuantity(text)
    val idempotencyKey = remember(productId, quantity, attempt) { newIdempotencyKey() }
    val error = AdminText.RECEIPT_QUANTITY_RULE.takeIf { submitted && quantity == null }

    Form(attrs = {
        classes("admin-form")
        attr("novalidate", "")
        onSubmit { event ->
            event.preventDefault()
            submitted = true
            if (quantity == null) {
                focusById(QUANTITY_ID)
                return@onSubmit
            }
            if (busy) return@onSubmit
            busy = true
            failure = null
            scope.attempt(onFailure = {
                failure = it
                busy = false
            }) {
                val stock = Backend.api.receiveStock(idempotencyKey, productId, quantity)
                text = ""
                submitted = false
                attempt++
                busy = false
                toast(AdminText.received(row.product.name, quantity, stock.availableQuantity), Tone.Success)
                onReceived(stock)
            }
        }
    }) {
        Div({ classes("field-list") }) {
            Field("상품", "${row.product.name} (${row.product.productId})")
            Field("가용 재고", Format.number(row.stock.availableQuantity) + "개")
            Field("예약 재고", Format.number(row.stock.reservedQuantity) + "개")
        }
        FormField(QUANTITY_ID, "입고 수량", error = error, hint = "입고하면 가용 재고가 그만큼 늘어납니다") { describedBy ->
            Input(InputType.Text) {
                id(QUANTITY_ID)
                classes("ds-input")
                attr("inputmode", "numeric")
                attr("autocomplete", "off")
                attr("aria-required", "true")
                if (error != null) attr("aria-invalid", "true")
                if (describedBy != null) attr("aria-describedby", describedBy)
                value(text)
                onInput { event -> text = event.value.filter { it in '0'..'9' }.take(QUANTITY_DIGITS) }
            }
        }
        FormError(failure)
        Button("입고", ButtonVariant.Primary, icon = "plus", block = true, enabled = !busy, submit = true)
    }
}
