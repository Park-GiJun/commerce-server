package com.gijun.commerce.client.demo

import com.gijun.commerce.client.contract.ApiErrorCode
import com.gijun.commerce.client.contract.CommerceRules
import com.gijun.commerce.client.contract.OrderStatus
import com.gijun.commerce.client.contract.ShipmentStatus

internal fun DemoState.shipmentsOf(
    userId: String,
    orderId: String,
): List<ShipmentRecord> = shipments.filter { it.userId == userId && it.orderId == orderId }

internal fun DemoState.shipShipment(
    shipmentId: String,
    trackingNo: String,
    now: Long,
): Change<ShipmentRecord> {
    val clean = trackingNo.trim().takeIf { CommerceRules.isTrackingNo(it) } ?: fail(ApiErrorCode.INVALID_REQUEST)
    val found = findShipment(shipmentId)
    if (found.status != ShipmentStatus.READY) fail(ApiErrorCode.INVALID_SHIPMENT_STATE)
    val shipped = found.copy(status = ShipmentStatus.SHIPPED, trackingNo = clean, shippedAt = now)
    return Change(replaceShipment(shipped, OrderStatus.SHIPPED), shipped)
}

internal fun DemoState.deliverShipment(
    shipmentId: String,
    now: Long,
): Change<ShipmentRecord> {
    val found = findShipment(shipmentId)
    if (found.status != ShipmentStatus.SHIPPED) fail(ApiErrorCode.INVALID_SHIPMENT_STATE)
    val delivered = found.copy(status = ShipmentStatus.DELIVERED, deliveredAt = now)
    return Change(replaceShipment(delivered, OrderStatus.DELIVERED), delivered)
}

private fun DemoState.findShipment(shipmentId: String): ShipmentRecord =
    shipments.firstOrNull { it.shipmentId == shipmentId } ?: fail(ApiErrorCode.SHIPMENT_NOT_FOUND)

private fun DemoState.replaceShipment(
    changed: ShipmentRecord,
    orderStatus: OrderStatus,
): DemoState =
    copy(
        shipments = shipments.map { if (it.shipmentId == changed.shipmentId) changed else it },
        orders = orders.map { if (it.orderId == changed.orderId) it.copy(status = orderStatus) else it },
    )
