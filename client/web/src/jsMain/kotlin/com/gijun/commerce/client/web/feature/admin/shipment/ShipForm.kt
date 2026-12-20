package com.gijun.commerce.client.web.feature.admin.shipment

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.gijun.commerce.client.contract.CommerceRules
import com.gijun.commerce.client.core.model.Shipment
import com.gijun.commerce.client.core.rule.ShipmentRules
import com.gijun.commerce.client.core.text.AdminText
import com.gijun.commerce.client.web.app.Backend
import com.gijun.commerce.client.web.ui.Button
import com.gijun.commerce.client.web.ui.ButtonVariant
import com.gijun.commerce.client.web.ui.Field
import com.gijun.commerce.client.web.ui.FormError
import com.gijun.commerce.client.web.ui.FormField
import com.gijun.commerce.client.web.ui.Tone
import com.gijun.commerce.client.web.ui.attempt
import com.gijun.commerce.client.web.ui.confirm
import com.gijun.commerce.client.web.ui.focusById
import com.gijun.commerce.client.web.ui.toast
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
    var submitted by remember(shipment.shipmentId) { mutableStateOf(false) }
    var busy by remember(shipment.shipmentId) { mutableStateOf(false) }
    var failure by remember(shipment.shipmentId) { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val trackingNo = ShipmentRules.trackingNo(text)
    val error = AdminText.trackingNoRule.takeIf { submitted && trackingNo == null }

    Form(attrs = {
        classes("admin-form")
        attr("novalidate", "")
        onSubmit { event ->
            event.preventDefault()
            submitted = true
            if (trackingNo == null) {
                focusById(TRACKING_ID)
                return@onSubmit
            }
            if (busy) return@onSubmit
            failure = null
            scope.attempt(onFailure = {
                failure = it
                busy = false
            }) {
                val agreed =
                    confirm(
                        title = AdminText.SHIP,
                        message = AdminText.shipConfirm(shipment.shippingAddress.recipientName, trackingNo),
                        confirmText = AdminText.SHIP,
                        cancelText = AdminText.BACK,
                    )
                if (!agreed || busy) return@attempt
                busy = true
                val shipped = Backend.api.shipShipment(shipment.shipmentId, trackingNo)
                busy = false
                toast(AdminText.shipped(shipped.trackingNo ?: trackingNo), Tone.Success)
                onShipped(shipped)
            }
        }
    }) {
        Div({ classes("field-list") }) {
            Field("주문 번호", shipment.orderId, mono = true)
            Field("받는 사람", shipment.shippingAddress.recipientName)
            Field("연락처", shipment.shippingAddress.recipientPhone)
            Field("주소", shipment.shippingAddress.address)
        }
        FormField(TRACKING_ID, "송장 번호", error = error) { describedBy ->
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
        FormError(failure)
        Button(AdminText.SHIP, ButtonVariant.Primary, icon = "truck", block = true, enabled = !busy, submit = true)
        Button(AdminText.STOP, ButtonVariant.Secondary, block = true) { onCancel() }
    }
}
