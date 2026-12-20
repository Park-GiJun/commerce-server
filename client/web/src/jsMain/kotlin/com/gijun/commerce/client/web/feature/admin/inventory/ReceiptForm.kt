package com.gijun.commerce.client.web.feature.admin.inventory

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.gijun.commerce.client.core.format.Format
import com.gijun.commerce.client.core.model.Stock
import com.gijun.commerce.client.core.rule.StockRules
import com.gijun.commerce.client.core.text.AdminText
import com.gijun.commerce.client.web.app.Backend
import com.gijun.commerce.client.web.platform.newIdempotencyKey
import com.gijun.commerce.client.web.ui.Button
import com.gijun.commerce.client.web.ui.ButtonVariant
import com.gijun.commerce.client.web.ui.Field
import com.gijun.commerce.client.web.ui.FormError
import com.gijun.commerce.client.web.ui.FormField
import com.gijun.commerce.client.web.ui.Tone
import com.gijun.commerce.client.web.ui.attempt
import com.gijun.commerce.client.web.ui.focusById
import com.gijun.commerce.client.web.ui.toast
import org.jetbrains.compose.web.attributes.InputType
import org.jetbrains.compose.web.attributes.onSubmit
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.Form
import org.jetbrains.compose.web.dom.Input

const val QUANTITY_ID = "receipt-quantity"
private const val QUANTITY_DIGITS = 9

@Composable
fun ReceiptForm(
    row: StockRow,
    onCancel: () -> Unit,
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
        Button(AdminText.RECEIVE, ButtonVariant.Primary, icon = "plus", block = true, enabled = !busy, submit = true)
        Button(AdminText.STOP, ButtonVariant.Secondary, block = true) { onCancel() }
    }
}
