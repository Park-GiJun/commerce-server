package com.gijun.commerce.client.web.feature.admin.shipment

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.gijun.commerce.client.contract.ShipmentStatus
import com.gijun.commerce.client.core.model.AdminShipmentQuery
import com.gijun.commerce.client.core.model.Shipment
import com.gijun.commerce.client.core.nav.AdminShipmentParams
import com.gijun.commerce.client.core.rule.ShipmentRules
import com.gijun.commerce.client.core.text.AdminLabelText
import com.gijun.commerce.client.core.text.AdminText
import com.gijun.commerce.client.core.text.ShipmentText
import com.gijun.commerce.client.core.text.UiText
import com.gijun.commerce.client.web.app.Backend
import com.gijun.commerce.client.web.app.Router
import com.gijun.commerce.client.web.feature.admin.AdminLayout
import com.gijun.commerce.client.web.ui.ChipLink
import com.gijun.commerce.client.web.ui.CursorPage
import com.gijun.commerce.client.web.ui.DsGrid
import com.gijun.commerce.client.web.ui.FilterChips
import com.gijun.commerce.client.web.ui.ListLoadView
import com.gijun.commerce.client.web.ui.MoreButton
import com.gijun.commerce.client.web.ui.Tone
import com.gijun.commerce.client.web.ui.attempt
import com.gijun.commerce.client.web.ui.confirm
import com.gijun.commerce.client.web.ui.focusGridActionSoon
import com.gijun.commerce.client.web.ui.focusSoon
import com.gijun.commerce.client.web.ui.rememberCursorListState
import com.gijun.commerce.client.web.ui.rememberNarrow
import com.gijun.commerce.client.web.ui.rememberRetry
import com.gijun.commerce.client.web.ui.toast

@Composable
fun AdminShipmentsSection() {
    val params = AdminShipmentParams.parse(Router.search)
    val query = AdminShipmentQuery(params.status)
    val retry = rememberRetry()
    val list = rememberCursorListState<Shipment>(query, retry.turn) { it.shipmentId }
    var selectedId by remember(query) { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val narrow = rememberNarrow()
    LaunchedEffect(query, retry.turn) { list.load { shipmentPage(query) } }
    val selected = list.items.firstOrNull { it.shipmentId == selectedId && ShipmentRules.canShip(it.status) }

    fun shows(shipment: Shipment): Boolean = params.status == null || params.status == shipment.status

    FilterChips(
        AdminLabelText.SHIPMENT_FILTER,
        listOf(ChipLink(UiText.ALL, AdminShipmentParams().toUrl(), params.status == null)) +
            ShipmentStatus.entries.map { ChipLink(ShipmentText.status(it), AdminShipmentParams(it).toUrl(), params.status == it) },
    )
    AdminLayout(
        panelTitle = AdminText.SHIP,
        panelHint = AdminText.PICK_SHIPMENT.takeIf { selected == null },
        panel = {
            if (selected != null) {
                ShipForm(
                    selected,
                    onCancel = {
                        selectedId = null
                        scope.focusGridActionSoon(ACTION_SHIP, selected.shipmentId)
                    },
                ) {
                    selectedId = null
                    list.put(it, keep = shows(it))
                    scope.focusGridActionSoon(ACTION_DELIVER, it.shipmentId)
                }
            }
        },
    ) {
        ListLoadView(query, list.load, AdminLabelText.LOADING_SHIPMENTS, onRetry = retry::again) { listed, loaded ->
            val rows = remember(loaded, list.busyKeys) { shipmentRows(loaded.items, list.busyKeys) }
            val columns = remember { shipmentColumns() }
            DsGrid(
                columns,
                rows,
                "shipmentId",
                AdminText.noShipments(listed.status?.let { ShipmentText.status(it) }),
                label = AdminLabelText.SHIPMENT_LIST,
                currentKey = selected?.shipmentId,
                sortable = loaded.nextCursor == null,
                hiddenKeys = if (narrow) SHIPMENT_NARROW_HIDDEN else emptySet(),
            ) { action, shipmentId ->
                val shipment = loaded.items.firstOrNull { it.shipmentId == shipmentId } ?: return@DsGrid
                when (action) {
                    ACTION_SHIP -> {
                        selectedId = shipmentId
                        scope.focusSoon(TRACKING_ID)
                    }
                    ACTION_DELIVER ->
                        scope.attempt {
                            val agreed =
                                confirm(
                                    title = AdminText.DELIVER,
                                    message = AdminText.deliverConfirm(shipment.shippingAddress.recipientName),
                                    confirmText = AdminText.DELIVER,
                                    cancelText = UiText.BACK,
                                )
                            if (!agreed) return@attempt
                            list.busy(shipmentId) {
                                val delivered = Backend.api.deliverShipment(shipmentId)
                                list.put(delivered, keep = shows(delivered))
                                toast(AdminText.DELIVERED, Tone.Success)
                            }
                        }
                }
            }
            if (loaded.nextCursor != null) {
                MoreButton(UiText.MORE, list.loadingMore) { list.more(scope) { shipmentPage(query.copy(cursor = it)) } }
            }
        }
    }
}

private suspend fun shipmentPage(query: AdminShipmentQuery): CursorPage<Shipment> {
    val page = Backend.api.adminShipments(query)
    return CursorPage(page.items, page.nextCursor)
}
