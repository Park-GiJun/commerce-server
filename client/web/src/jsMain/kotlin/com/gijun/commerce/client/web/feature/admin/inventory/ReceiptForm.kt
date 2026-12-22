package com.gijun.commerce.client.web.feature.admin.inventory

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.gijun.commerce.client.core.model.Stock
import com.gijun.commerce.client.core.rule.StockRules
import com.gijun.commerce.client.core.text.AdminLabelText
import com.gijun.commerce.client.core.text.AdminText
import com.gijun.commerce.client.core.text.ShopText
import com.gijun.commerce.client.web.app.Backend
import com.gijun.commerce.client.web.platform.newIdempotencyKey
import com.gijun.commerce.client.web.ui.Button
import com.gijun.commerce.client.web.ui.ButtonVariant
import com.gijun.commerce.client.web.ui.Field
import com.gijun.commerce.client.web.ui.FormError
import com.gijun.commerce.client.web.ui.FormField
import com.gijun.commerce.client.web.ui.Tone
import com.gijun.commerce.client.web.ui.rememberSubmitState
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
    val submit = rememberSubmitState(productId)
    val quantity = StockRules.receiptQuantity(text)
    val idempotencyKey = remember(productId, quantity, attempt) { newIdempotencyKey() }
    val error = AdminText.RECEIPT_QUANTITY_RULE.takeIf { submit.submitted && quantity == null }

    Form(attrs = {
        classes("admin-form")
        attr("novalidate", "")
        onSubmit { event ->
            event.preventDefault()
            submit.submit(QUANTITY_ID.takeIf { quantity == null }) {
                val received = quantity ?: return@submit
                val stock = Backend.api.receiveStock(idempotencyKey, productId, received)
                text = ""
                submit.reset()
                attempt++
                toast(AdminText.received(row.product.name, received, stock.availableQuantity), Tone.Success)
                onReceived(stock)
            }
        }
    }) {
        Div({ classes("field-list") }) {
            Field(ShopText.PRODUCT, "${row.product.name} (${row.product.productId})")
            Field(AdminLabelText.AVAILABLE_STOCK, AdminLabelText.count(row.stock.availableQuantity))
            Field(AdminLabelText.RESERVED_STOCK, AdminLabelText.count(row.stock.reservedQuantity))
        }
        FormField(QUANTITY_ID, AdminLabelText.RECEIPT_QUANTITY, error = error, hint = AdminLabelText.RECEIPT_HINT) { describedBy ->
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
        FormError(submit.failure)
        Button(AdminText.RECEIVE, ButtonVariant.Primary, icon = "plus", block = true, busy = submit.busy, submit = true)
        Button(AdminText.STOP, ButtonVariant.Secondary, block = true) { onCancel() }
    }
}
