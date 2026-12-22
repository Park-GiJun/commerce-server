package com.gijun.commerce.client.web.feature.order

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.gijun.commerce.client.contract.CommerceRules
import com.gijun.commerce.client.contract.PaymentStatus
import com.gijun.commerce.client.core.model.Order
import com.gijun.commerce.client.core.model.Payment
import com.gijun.commerce.client.core.rule.CardNumber
import com.gijun.commerce.client.core.text.PaymentText
import com.gijun.commerce.client.web.app.Backend
import com.gijun.commerce.client.web.platform.awaitNextFrame
import com.gijun.commerce.client.web.platform.newIdempotencyKey
import com.gijun.commerce.client.web.ui.Button
import com.gijun.commerce.client.web.ui.ButtonVariant
import com.gijun.commerce.client.web.ui.FormError
import com.gijun.commerce.client.web.ui.FormField
import com.gijun.commerce.client.web.ui.Tone
import com.gijun.commerce.client.web.ui.focusById
import com.gijun.commerce.client.web.ui.rememberSubmitState
import com.gijun.commerce.client.web.ui.toast
import org.jetbrains.compose.web.attributes.InputType
import org.jetbrains.compose.web.attributes.onSubmit
import org.jetbrains.compose.web.attributes.readOnly
import org.jetbrains.compose.web.dom.Form
import org.jetbrains.compose.web.dom.Input

private const val CARD_ID = "pay-card"
private const val CARD_GROUP = 4
private const val CARD_PLACEHOLDER = "0000 0000 0000 0000"

@Composable
fun PayBox(
    order: Order,
    state: OrderDetailState,
    open: Boolean,
) {
    var card by remember { mutableStateOf("") }
    var attempt by remember { mutableStateOf(0) }
    val form = rememberSubmitState()
    var declined by remember { mutableStateOf<Payment?>(null) }
    val idempotencyKey = remember(card, attempt) { newIdempotencyKey() }
    val invalid = open && form.submitted &&!CardNumber.isValid(card)

    Form(attrs = {
        classes("pay-box")
        if (!open) classes("is-closed")
        attr("novalidate", "")
        attr("aria-label", PaymentText.FORM_LABEL)
        onSubmit { event ->
            event.preventDefault()
            if (!open) return@onSubmit
            form.submit(CARD_ID.takeIf { !CardNumber.isValid(card) }) {
                state
                    .act {
                        val payment = Backend.api.pay(idempotencyKey, order.orderId, card)
                        card = ""
                        form.reset()
                        attempt++
                        declined = payment.takeIf { it.status != PaymentStatus.APPROVED }
                        state.refresh()
                        if (payment.status == PaymentStatus.APPROVED) toast(PaymentText.APPROVED, Tone.Success)
                        awaitNextFrame()
                        focusById(if (payment.status == PaymentStatus.APPROVED) STATUS_NOTE_TITLE_ID else CARD_ID)
                    }?.join()
            }
        }
    }) {
        FormField(
            inputId = CARD_ID,
            label = PaymentText.CARD_NUMBER,
            error = PaymentText.cardNumberRule.takeIf { invalid },
            hint = PaymentText.mockPgHint,
        ) { describedBy ->
            Input(InputType.Text) {
                id(CARD_ID)
                classes("ds-input", "pay-card-input")
                attr("inputmode", "numeric")
                attr("autocomplete", "off")
                attr("placeholder", CARD_PLACEHOLDER)
                attr("aria-required", "true")
                attr("aria-describedby", listOfNotNull(DEADLINE_NOTE_ID.takeIf { !open }, describedBy).joinToString(" "))
                if (invalid) attr("aria-invalid", "true")
                if (!open) {
                    readOnly()
                    attr("aria-disabled", "true")
                }
                value(card.chunked(CARD_GROUP).joinToString(" "))
                onInput { event -> if (open) card = event.value.filter { it in '0'..'9' }.take(CommerceRules.CARD_NUMBER_LENGTH) }
            }
        }
        FormError(declined?.takeIf { open }?.let { PaymentText.declined(it.declineReason) })
        Button(
            PaymentText.payButton(order.totalAmount),
            ButtonVariant.Primary,
            icon = "credit-card",
            block = true,
            enabled = open && !state.busy,
            busy = form.busy,
            submit = true,
            extraClass = "ds-button-lg",
        )
    }
}
