package com.gijun.commerce.client.web.feature.order

import androidx.compose.runtime.Composable
import com.gijun.commerce.client.contract.ShipmentStatus
import com.gijun.commerce.client.core.model.Shipment
import com.gijun.commerce.client.core.rule.AddressField
import com.gijun.commerce.client.core.rule.OrderProgress
import com.gijun.commerce.client.core.text.CheckoutText
import com.gijun.commerce.client.core.text.ShipmentText
import com.gijun.commerce.client.web.feature.common.ShipmentStatusBadge
import com.gijun.commerce.client.web.platform.formatDateTime
import com.gijun.commerce.client.web.ui.Field
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.H2
import org.jetbrains.compose.web.dom.P
import org.jetbrains.compose.web.dom.Section
import org.jetbrains.compose.web.dom.Span
import org.jetbrains.compose.web.dom.Text

@Composable
fun ShipmentCard(shipments: List<Shipment>) {
    val shipment = shipments.firstOrNull()
    Section({ classes("card", "shipment-card") }) {
        Div({ classes("card-head") }) {
            H2({ classes("card-title") }) { Text(ShipmentText.TITLE) }
            if (shipment != null) ShipmentStatusBadge(shipment.status)
        }
        if (shipment == null) {
            P({ classes("cart-hint") }) { Text(ShipmentText.PREPARING) }
            return@Section
        }
        Steps(ShipmentText.PROGRESS, OrderProgress.along(ShipmentStatus.entries, shipment.status), vertical = true) { step ->
            val at =
                when (step.at) {
                    ShipmentStatus.READY -> shipment.createdAtMillis
                    ShipmentStatus.SHIPPED -> shipment.shippedAtMillis
                    ShipmentStatus.DELIVERED -> shipment.deliveredAtMillis
                }
            Span({ classes("step-label") }) { Text(ShipmentText.step(step.at)) }
            Span({ classes("step-time") }) { Text(at?.let { formatDateTime(it) } ?: ShipmentText.NOT_YET) }
        }
        Div({ classes("field-list") }) {
            Field(ShipmentText.TRACKING_NO, shipment.trackingNo ?: ShipmentText.NO_TRACKING, mono = shipment.trackingNo != null)
            Field(CheckoutText.label(AddressField.RECIPIENT_NAME), shipment.shippingAddress.recipientName)
            Field(CheckoutText.label(AddressField.RECIPIENT_PHONE), shipment.shippingAddress.recipientPhone)
            Field(CheckoutText.label(AddressField.ADDRESS), shipment.shippingAddress.address)
        }
    }
}
