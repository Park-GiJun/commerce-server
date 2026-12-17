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
import com.gijun.commerce.client.core.model.ShipmentPage
import com.gijun.commerce.client.core.nav.AdminShipmentParams
import com.gijun.commerce.client.core.rule.ShipmentRules
import com.gijun.commerce.client.core.state.Load
import com.gijun.commerce.client.core.text.AdminText
import com.gijun.commerce.client.core.text.ShipmentText
import com.gijun.commerce.client.web.app.Backend
import com.gijun.commerce.client.web.app.Router
import com.gijun.commerce.client.web.feature.admin.AdminLayout
import com.gijun.commerce.client.web.feature.admin.PanelHint
import com.gijun.commerce.client.web.ui.Button
import com.gijun.commerce.client.web.ui.ButtonVariant
import com.gijun.commerce.client.web.ui.ChipLink
import com.gijun.commerce.client.web.ui.DsGrid
import com.gijun.commerce.client.web.ui.FilterChips
import com.gijun.commerce.client.web.ui.ListLoadView
import com.gijun.commerce.client.web.ui.Tone
import com.gijun.commerce.client.web.ui.attempt
import com.gijun.commerce.client.web.ui.confirm
import com.gijun.commerce.client.web.ui.focusSoon
import com.gijun.commerce.client.web.ui.toast
import org.jetbrains.compose.web.dom.Div

@Composable
fun AdminShipmentsSection() {
    val params = AdminShipmentParams.parse(Router.search)
    val query = AdminShipmentQuery(params.status)
    var page by remember(query) { mutableStateOf<Load<ShipmentPage>>(Load.Loading) }
    var selectedId by remember(query) { mutableStateOf<String?>(null) }
    var loadingMore by remember(query) { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(query) { page = Load.of { Backend.api.adminShipments(query) } }

    fun merge(changed: Shipment) {
        val shown = (page as? Load.Ready)?.value ?: return
        val keeps = params.status == null || params.status == changed.status
        page = Load.Ready(shown.copy(items = shown.items.mapNotNull { if (it.shipmentId != changed.shipmentId) it else changed.takeIf { keeps } }))
    }

    FilterChips(
        "배송 상태로 좁히기",
        listOf(ChipLink(AdminText.ALL, AdminShipmentParams().toUrl(), params.status == null)) +
            ShipmentStatus.entries.map { ChipLink(ShipmentText.status(it), AdminShipmentParams(it).toUrl(), params.status == it) },
    )
    ListLoadView(query, page, "배송을 불러오는 중") { listed, loaded ->
        val rows = remember(loaded) { shipmentRows(loaded.items) }
        val columns = remember { shipmentColumns() }
        val selected = loaded.items.firstOrNull { it.shipmentId == selectedId && ShipmentRules.canShip(it.status) }
        AdminLayout(
            panelTitle = "출고",
            panel = {
                if (selected == null) {
                    PanelHint(AdminText.PICK_SHIPMENT)
                } else {
                    ShipForm(selected) {
                        selectedId = null
                        merge(it)
                    }
                }
            },
        ) {
            val filter = listed.status
            DsGrid(
                columns,
                rows,
                "shipmentId",
                if (filter == null) "배송이 없습니다. 주문이 결제되면 배송 준비가 생깁니다" else "${ShipmentText.status(filter)} 상태의 배송이 없습니다",
                label = "배송 목록",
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
                                    title = "배송 완료",
                                    message = "${shipment.shippingAddress.recipientName} 님의 배송을 배송 완료로 바꿀까요? ${AdminText.DELIVER_WARNING}",
                                    confirmText = "배송 완료",
                                    cancelText = "돌아가기",
                                )
                            if (agreed) {
                                merge(Backend.api.deliverShipment(shipmentId))
                                toast(AdminText.DELIVERED, Tone.Success)
                            }
                        }
                }
            }
            val cursor = loaded.nextCursor
            if (cursor != null) {
                Div({ classes("more") }) {
                    Button("더 보기", ButtonVariant.Secondary, icon = "chevron-down", enabled = !loadingMore) {
                        loadingMore = true
                        scope.attempt {
                            try {
                                val next = Backend.api.adminShipments(query.copy(cursor = cursor))
                                val shown = (page as? Load.Ready)?.value ?: loaded
                                val known = shown.items.map { it.shipmentId }.toSet()
                                page = Load.Ready(ShipmentPage(shown.items + next.items.filter { it.shipmentId !in known }, next.nextCursor))
                            } finally {
                                loadingMore = false
                            }
                        }
                    }
                }
            }
        }
    }
}
