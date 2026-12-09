package com.gijun.commerce.client.web.feature.common

import androidx.compose.runtime.Composable
import com.gijun.commerce.client.contract.ShipmentStatus
import com.gijun.commerce.client.core.text.ShipmentText
import org.jetbrains.compose.web.dom.Span
import org.jetbrains.compose.web.dom.Text

val ShipmentStatus.badgeClass: String
    get() =
        when (this) {
            ShipmentStatus.READY -> "ds-badge-info"
            ShipmentStatus.SHIPPED -> "ds-badge-brand"
            ShipmentStatus.DELIVERED -> "ds-badge-success"
        }

@Composable
fun ShipmentStatusBadge(status: ShipmentStatus) {
    Span({ classes("ds-badge", status.badgeClass) }) { Text(ShipmentText.status(status)) }
}
