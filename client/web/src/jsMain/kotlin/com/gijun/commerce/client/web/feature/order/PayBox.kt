package com.gijun.commerce.client.web.feature.order

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.gijun.commerce.client.contract.CommerceRules
import com.gijun.commerce.client.contract.PaymentStatus
import com.gijun.commerce.client.core.model.Order
import com.gijun.commerce.client.core.model.Payment
import com.gijun.commerce.client.core.rule.CardNumber
import com.gijun.commerce.client.core.text.ErrorText
import com.gijun.commerce.client.core.text.PaymentText
import com.gijun.commerce.client.web.app.Backend
import com.gijun.commerce.client.web.platform.newIdempotencyKey
import com.gijun.commerce.client.web.ui.Button
import com.gijun.commerce.client.web.ui.ButtonVariant
import com.gijun.commerce.client.web.ui.Tone
import com.gijun.commerce.client.web.ui.toast
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.browser.document
import kotlinx.coroutines.launch
import org.jetbrains.compose.web.attributes.InputType
import org.jetbrains.compose.web.attributes.onSubmit
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.Form
import org.jetbrains.compose.web.dom.Input
import org.jetbrains.compose.web.dom.Label
import org.jetbrains.compose.web.dom.P
import org.jetbrains.compose.web.dom.Span
import org.jetbrains.compose.web.dom.Text
import org.w3c.dom.HTMLElement

private const val CARD_ID = "pay-card"
private const val CARD_HINT_ID = "pay-card-hint"
private const val CARD_ERROR_ID = "pay-card-error"
private const val CARD_GROUP = 4
private const val CARD_PLACEHOLDER = "0000 0000 0000 0000"

@Composable
fun PayBox(
    order: Order,
    onChanged: () -> Unit,
) {
    var card by remember { mutableStateOf("") }
    var attempt by remember { mutableStateOf(0) }
    var submitted by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var declined by remember { mutableStateOf<Payment?>(null) }
    val scope = rememberCoroutineScope()
    val idempotencyKey = remember(card, attempt) { newIdempotencyKey() }
    val invalid = submitted && !CardNumber.isValid(card)

    fun focusCard() {
        document.getElementById(CARD_ID).unsafeCast<HTMLElement?>()?.focus()
    }

    Form(attrs = {
        classes("pay-box")
        attr("novalidate", "")
        attr("aria-label", "카드 결제")
        onSubmit { event ->
            event.preventDefault()
            submitted = true
            if (!CardNumber.isValid(card)) {
                focusCard()
                return@onSubmit
            }
            if (busy) return@onSubmit
            scope.launch {
                busy = true
                try {
                    val payment = Backend.api.pay(idempotencyKey, order.orderId, card)
                    card = ""
                    submitted = false
                    attempt++
                    if (payment.status == PaymentStatus.APPROVED) {
                        declined = null
                        toast(PaymentText.APPROVED, Tone.Success)
                    } else {
                        declined = payment
                        focusCard()
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    toast(ErrorText.of(e), Tone.Danger)
                } finally {
                    busy = false
                    onChanged()
                }
            }
        }
    }) {
        Div({ classes("ds-field") }) {
            Label(forId = CARD_ID, attrs = { classes("ds-field-label") }) { Text("카드 번호") }
            Input(InputType.Text) {
                id(CARD_ID)
                classes("ds-input", "pay-card-input")
                attr("inputmode", "numeric")
                attr("autocomplete", "off")
                attr("placeholder", CARD_PLACEHOLDER)
                attr("aria-required", "true")
                attr("aria-describedby", if (invalid) "$CARD_ERROR_ID $CARD_HINT_ID" else CARD_HINT_ID)
                if (invalid) attr("aria-invalid", "true")
                value(card.chunked(CARD_GROUP).joinToString(" "))
                onInput { event -> card = event.value.filter { it in '0'..'9' }.take(CommerceRules.CARD_NUMBER_LENGTH) }
            }
            if (invalid) {
                Span({
                    id(CARD_ERROR_ID)
                    classes("ds-field-error")
                }) { Text(PaymentText.cardNumberRule) }
            }
            Span({
                id(CARD_HINT_ID)
                classes("ds-field-hint")
            }) { Text(PaymentText.mockPgHint) }
        }
        P({
            classes("ds-field-error", "form-error")
            attr("role", "alert")
        }) { Text(declined?.let { PaymentText.declined(it.declineReason) }.orEmpty()) }
        Button(
            PaymentText.payButton(order.totalAmount),
            ButtonVariant.Primary,
            icon = "credit-card",
            block = true,
            enabled = !busy,
            submit = true,
            extraClass = "ds-button-lg",
        )
    }
}
