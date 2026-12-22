package com.gijun.commerce.client.web.feature.admin.shipment

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.gijun.commerce.client.contract.CommerceRules
import com.gijun.commerce.client.core.model.Shipment
import com.gijun.commerce.client.core.rule.AddressField
import com.gijun.commerce.client.core.rule.ShipmentRules
import com.gijun.commerce.client.core.text.AdminText
import com.gijun.commerce.client.core.text.CheckoutText
import com.gijun.commerce.client.core.text.OrderText
import com.gijun.commerce.client.core.text.ShipmentText
import com.gijun.commerce.client.core.text.UiText
import com.gijun.commerce.client.web.app.Backend
import com.gijun.commerce.client.web.ui.Button
import com.gijun.commerce.client.web.ui.ButtonVariant
import com.gijun.commerce.client.web.ui.Field
import com.gijun.commerce.client.web.ui.FormError
import com.gijun.commerce.client.web.ui.FormField
import com.gijun.commerce.client.web.ui.Tone
import com.gijun.commerce.client.web.ui.confirm
import com.gijun.commerce.client.web.ui.rememberSubmitState
import com.gijun.commerce.client.web.ui.toast
import kotlinx.coroutines.launch
import org.jetbrains.compose.web.attributes.InputType
import org.jetbrains.compose.web.attributes.onSubmit
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.Form
import org.jetbrains.compose.web.dom.Input

const val TRACKING_ID = "shipment-tracking"

@Composable
fun ShipForm(
    shipment: Shipment,
    onCancel: () -> Unit,
    onShipped: (Shipment) -> Unit,
) {
    var text by remember(shipment.shipmentId) { mutableStateOf("") }
    val submit = rememberSubmitState(shipment.shipmentId)
    val scope = rememberCoroutineScope()
    val trackingNo = ShipmentRules.trackingNo(text)
    val error = AdminText.trackingNoRule.takeIf { submit.submitted && trackingNo == null }

    Form(attrs = {
        classes("admin-form")
        attr("novalidate", "")
        onSubmit { event ->
            event.preventDefault()
            if (trackingNo == null) {
                submit.submit(TRACKING_ID) {}
                return@onSubmit
            }
            if (submit.busy) return@onSubmit
            scope.launch {
                val agreed =
                    confirm(
                        title = AdminText.SHIP,
                        message = AdminText.shipConfirm(shipment.shippingAddress.recipientName, trackingNo),
                        confirmText = AdminText.SHIP,
                        cancelText = UiText.BACK,
                    )
                if (!agreed) return@launch
                submit.submit {
                    val shipped = Backend.api.shipShipment(shipment.shipmentId, trackingNo)
                    toast(AdminText.shipped(shipped.trackingNo ?: trackingNo), Tone.Success)
                    onShipped(shipped)
                }
            }
        }
    }) {
        Div({ classes("field-list") }) {
            Field(OrderText.ORDER_ID, shipment.orderId, mono = true)
            Field(CheckoutText.label(AddressField.RECIPIENT_NAME), shipment.shippingAddress.recipientName)
            Field(CheckoutText.label(AddressField.RECIPIENT_PHONE), shipment.shippingAddress.recipientPhone)
            Field(CheckoutText.label(AddressField.ADDRESS), shipment.shippingAddress.address)
        }
        FormField(TRACKING_ID, ShipmentText.TRACKING_NO, error = error) { describedBy ->
            Input(InputType.Text) {
                id(TRACKING_ID)
                classes("ds-input")
                attr("maxlength", CommerceRules.TRACKING_NO_MAX_LENGTH.toString())
                attr("autocomplete", "off")
                attr("aria-required", "true")
                if (error != null) attr("aria-invalid", "true")
                if (describedBy != null) attr("aria-describedby", describedBy)
                value(text)
                onInput { text = it.value }
            }
        }
        FormError(submit.failure)
        Button(AdminText.SHIP, ButtonVariant.Primary, icon = "truck", block = true, busy = submit.busy, submit = true)
        Button(AdminText.STOP, ButtonVariant.Secondary, block = true) { onCancel() }
    }
}
