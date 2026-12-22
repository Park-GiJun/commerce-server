package com.gijun.commerce.client.web.feature.admin.shipment

import com.gijun.commerce.client.contract.ShipmentStatus
import com.gijun.commerce.client.core.model.Shipment
import com.gijun.commerce.client.core.rule.AddressField
import com.gijun.commerce.client.core.rule.ShipmentRules
import com.gijun.commerce.client.core.text.AdminLabelText
import com.gijun.commerce.client.core.text.AdminText
import com.gijun.commerce.client.core.text.CheckoutText
import com.gijun.commerce.client.core.text.OrderText
import com.gijun.commerce.client.core.text.ShipmentText
import com.gijun.commerce.client.web.feature.common.badgeClass
import com.gijun.commerce.client.web.platform.formatDateTime
import com.gijun.commerce.client.web.ui.GridColumn
import com.gijun.commerce.client.web.ui.PINNED_RIGHT
import com.gijun.commerce.client.web.ui.actionButtonHtml
import com.gijun.commerce.client.web.ui.badgeHtml
import com.gijun.commerce.client.web.ui.dsObject

const val ACTION_SHIP = "ship"
const val ACTION_DELIVER = "deliver"
private const val WIDTH_TIME = 132
private const val WIDTH_ORDER = 290
private const val WIDTH_NAME = 100
private const val WIDTH_PHONE = 120
private const val WIDTH_STATUS = 100
private const val WIDTH_TRACKING = 130
private const val WIDTH_ACTION = 96

val SHIPMENT_NARROW_HIDDEN = setOf("createdAt", "recipientPhone")

fun shipmentRows(
    shipments: List<Shipment>,
    busyIds: Set<String> = emptySet(),
): List<Any> =
    shipments.map { shipment ->
        dsObject(
            "shipmentId" to shipment.shipmentId,
            "busy" to (shipment.shipmentId in busyIds),
            "createdAt" to formatDateTime(shipment.createdAtMillis),
            "orderId" to shipment.orderId,
            "recipientName" to shipment.shippingAddress.recipientName,
            "recipientPhone" to shipment.shippingAddress.recipientPhone,
            "address" to shipment.shippingAddress.address,
            "status" to shipment.status.name,
            "trackingNo" to (shipment.trackingNo ?: AdminText.NO_VALUE),
        )
    }

fun shipmentColumns(): List<GridColumn> =
    listOf(
        GridColumn("createdAt", AdminLabelText.COLUMN_SHIPMENT_CREATED, width = WIDTH_TIME),
        GridColumn("orderId", OrderText.ORDER_ID, width = WIDTH_ORDER),
        GridColumn("recipientName", CheckoutText.label(AddressField.RECIPIENT_NAME), width = WIDTH_NAME),
        GridColumn("recipientPhone", CheckoutText.label(AddressField.RECIPIENT_PHONE), width = WIDTH_PHONE),
        GridColumn("address", CheckoutText.label(AddressField.ADDRESS)),
        GridColumn("status", AdminLabelText.COLUMN_STATUS, width = WIDTH_STATUS, render = { value, _ ->
            val status = ShipmentStatus.of(value.toString()) ?: ShipmentStatus.READY
            badgeHtml(ShipmentText.status(status), status.badgeClass)
        }),
        GridColumn("trackingNo", ShipmentText.TRACKING_NO, width = WIDTH_TRACKING),
        GridColumn("action", AdminLabelText.COLUMN_ACTION, width = WIDTH_ACTION, sortable = false, pinned = PINNED_RIGHT, render = { _, row ->
            val status = ShipmentStatus.of(row.status.toString()) ?: ShipmentStatus.DELIVERED
            val action =
                when {
                    ShipmentRules.canShip(status) -> ACTION_SHIP to AdminText.SHIP
                    ShipmentRules.canDeliver(status) -> ACTION_DELIVER to AdminText.DELIVER
                    else -> null
                }
            if (action == null) {
                ""
            } else {
                actionButtonHtml(
                    action.first,
                    row.shipmentId.toString(),
                    action.second,
                    disabled = row.busy == true,
                    ariaLabel = AdminText.actionOn(AdminText.shipmentOf(row.recipientName.toString()), action.second),
                )
            }
        }),
    )
