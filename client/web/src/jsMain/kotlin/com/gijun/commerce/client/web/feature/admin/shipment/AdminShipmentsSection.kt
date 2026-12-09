package com.gijun.commerce.client.web.feature.admin.shipment

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.gijun.commerce.client.contract.CommerceRules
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
import com.gijun.commerce.client.web.feature.order.Field
import com.gijun.commerce.client.web.feature.order.badgeClass
import com.gijun.commerce.client.web.platform.formatDateTime
import com.gijun.commerce.client.web.ui.AdminLayout
import com.gijun.commerce.client.web.ui.Button
import com.gijun.commerce.client.web.ui.ButtonVariant
import com.gijun.commerce.client.web.ui.ChipLink
import com.gijun.commerce.client.web.ui.DsGrid
import com.gijun.commerce.client.web.ui.FilterChips
import com.gijun.commerce.client.web.ui.FormError
import com.gijun.commerce.client.web.ui.FormField
import com.gijun.commerce.client.web.ui.GridColumn
import com.gijun.commerce.client.web.ui.LoadView
import com.gijun.commerce.client.web.ui.PINNED_RIGHT
import com.gijun.commerce.client.web.ui.PanelHint
import com.gijun.commerce.client.web.ui.Tone
import com.gijun.commerce.client.web.ui.actionButtonHtml
import com.gijun.commerce.client.web.ui.attempt
import com.gijun.commerce.client.web.ui.badgeHtml
import com.gijun.commerce.client.web.ui.confirm
import com.gijun.commerce.client.web.ui.dsObject
import com.gijun.commerce.client.web.ui.focusById
import com.gijun.commerce.client.web.ui.focusSoon
import com.gijun.commerce.client.web.ui.toast
import org.jetbrains.compose.web.attributes.InputType
import org.jetbrains.compose.web.attributes.onSubmit
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.Form
import org.jetbrains.compose.web.dom.Input

private const val ACTION_SHIP = "ship"
private const val ACTION_DELIVER = "deliver"
private const val TRACKING_ID = "shipment-tracking"
private const val WIDTH_TIME = 132
private const val WIDTH_ORDER = 290
private const val WIDTH_NAME = 100
private const val WIDTH_PHONE = 120
private const val WIDTH_STATUS = 100
private const val WIDTH_TRACKING = 130
private const val WIDTH_ACTION = 96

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
    LoadView(page, "배송을 불러오는 중") { loaded ->
        val rows =
            remember(loaded) {
                loaded.items.map { shipment ->
                    dsObject(
                        "shipmentId" to shipment.shipmentId,
                        "createdAt" to formatDateTime(shipment.createdAtMillis),
                        "orderId" to shipment.orderId,
                        "recipientName" to shipment.shippingAddress.recipientName,
                        "recipientPhone" to shipment.shippingAddress.recipientPhone,
                        "address" to shipment.shippingAddress.address,
                        "status" to shipment.status.name,
                        "trackingNo" to (shipment.trackingNo ?: AdminText.NO_VALUE),
                    )
                }
            }
        val columns =
            remember {
                listOf(
                    GridColumn("createdAt", "배송 생성", width = WIDTH_TIME),
                    GridColumn("orderId", "주문 번호", width = WIDTH_ORDER),
                    GridColumn("recipientName", "받는 사람", width = WIDTH_NAME),
                    GridColumn("recipientPhone", "연락처", width = WIDTH_PHONE),
                    GridColumn("address", "주소"),
                    GridColumn("status", "상태", width = WIDTH_STATUS, render = { value, _ ->
                        val status = ShipmentStatus.of(value.toString()) ?: ShipmentStatus.READY
                        badgeHtml(ShipmentText.status(status), status.badgeClass)
                    }),
                    GridColumn("trackingNo", "송장 번호", width = WIDTH_TRACKING),
                    GridColumn("action", "할 일", width = WIDTH_ACTION, sortable = false, pinned = PINNED_RIGHT, render = { _, row ->
                        val status = ShipmentStatus.of(row.status.toString()) ?: ShipmentStatus.DELIVERED
                        when {
                            ShipmentRules.canShip(status) -> actionButtonHtml(ACTION_SHIP, row.shipmentId.toString(), "출고")
                            ShipmentRules.canDeliver(status) -> actionButtonHtml(ACTION_DELIVER, row.shipmentId.toString(), "배송 완료")
                            else -> ""
                        }
                    }),
                )
            }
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
            val filter = params.status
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

@Composable
private fun ShipForm(
    shipment: Shipment,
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
            busy = true
            failure = null
            scope.attempt(onFailure = {
                failure = it
                busy = false
            }) {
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
        Button("출고", ButtonVariant.Primary, icon = "truck", block = true, enabled = !busy, submit = true)
    }
}
