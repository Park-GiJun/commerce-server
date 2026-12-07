package com.gijun.commerce.client.web.page

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.gijun.commerce.client.contract.CommerceRules
import com.gijun.commerce.client.contract.OrderStatus
import com.gijun.commerce.client.contract.PaymentStatus
import com.gijun.commerce.client.contract.ShipmentStatus
import com.gijun.commerce.client.core.format.Format
import com.gijun.commerce.client.core.model.Order
import com.gijun.commerce.client.core.model.Payment
import com.gijun.commerce.client.core.model.Shipment
import com.gijun.commerce.client.core.nav.Route
import com.gijun.commerce.client.core.rule.CardNumber
import com.gijun.commerce.client.core.rule.OrderProgress
import com.gijun.commerce.client.core.rule.OrderRules
import com.gijun.commerce.client.core.rule.PaymentWindow
import com.gijun.commerce.client.core.state.Load
import com.gijun.commerce.client.core.text.ErrorText
import com.gijun.commerce.client.core.text.OrderText
import com.gijun.commerce.client.core.text.PaymentText
import com.gijun.commerce.client.core.text.SalesText
import com.gijun.commerce.client.core.text.ShipmentText
import com.gijun.commerce.client.web.Backend
import com.gijun.commerce.client.web.CartBadge
import com.gijun.commerce.client.web.Router
import com.gijun.commerce.client.web.platform.BrowserClock
import com.gijun.commerce.client.web.platform.formatDateTime
import com.gijun.commerce.client.web.platform.newIdempotencyKey
import com.gijun.commerce.client.web.ui.AmountRow
import com.gijun.commerce.client.web.ui.AppLink
import com.gijun.commerce.client.web.ui.Button
import com.gijun.commerce.client.web.ui.ButtonVariant
import com.gijun.commerce.client.web.ui.Card
import com.gijun.commerce.client.web.ui.Field
import com.gijun.commerce.client.web.ui.Icon
import com.gijun.commerce.client.web.ui.LoadView
import com.gijun.commerce.client.web.ui.OrderLineRow
import com.gijun.commerce.client.web.ui.OrderStatusBadge
import com.gijun.commerce.client.web.ui.PageHeader
import com.gijun.commerce.client.web.ui.ShipmentStatusBadge
import com.gijun.commerce.client.web.ui.Steps
import com.gijun.commerce.client.web.ui.Thumb
import com.gijun.commerce.client.web.ui.Tone
import com.gijun.commerce.client.web.ui.confirm
import com.gijun.commerce.client.web.ui.toast
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.browser.document
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.web.attributes.InputType
import org.jetbrains.compose.web.attributes.onSubmit
import org.jetbrains.compose.web.dom.Aside
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.Form
import org.jetbrains.compose.web.dom.H2
import org.jetbrains.compose.web.dom.Input
import org.jetbrains.compose.web.dom.Label
import org.jetbrains.compose.web.dom.Li
import org.jetbrains.compose.web.dom.P
import org.jetbrains.compose.web.dom.Section
import org.jetbrains.compose.web.dom.Span
import org.jetbrains.compose.web.dom.Text
import org.jetbrains.compose.web.dom.Ul
import org.w3c.dom.HTMLElement

private const val PENDING_POLL_MILLIS = 700L
private const val TICK_MILLIS = 1_000L
private const val OVERDUE_POLL_TICKS = 5
private const val CARD_ID = "pay-card"
private const val CARD_HINT_ID = "pay-card-hint"
private const val CARD_ERROR_ID = "pay-card-error"
private const val CARD_GROUP = 4
private const val CARD_PLACEHOLDER = "0000 0000 0000 0000"

private data class OrderView(
    val order: Order,
    val payments: List<Payment>,
    val shipments: List<Shipment>,
)

private suspend fun loadView(orderId: String): OrderView {
    val order = Backend.api.order(orderId)
    val payments = Backend.api.payments(orderId)
    val shipments = if (OrderRules.hasShipment(order.status)) Backend.api.shipments(orderId) else emptyList()
    return OrderView(order, payments, shipments)
}

@Composable
fun OrderDetailPage(orderId: String) {
    var view by remember(orderId) { mutableStateOf<Load<OrderView>>(Load.Loading) }
    var now by remember { mutableStateOf(BrowserClock.nowMillis()) }
    var busy by remember(orderId) { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    suspend fun refresh(): Boolean {
        val loaded = Load.of { loadView(orderId) }
        now = BrowserClock.nowMillis()
        if (loaded is Load.Ready) view = loaded
        return loaded is Load.Ready
    }

    fun act(block: suspend () -> Unit) {
        if (busy) return
        scope.launch {
            busy = true
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                toast(ErrorText.of(e), Tone.Danger)
                refresh()
            } finally {
                busy = false
            }
        }
    }

    LaunchedEffect(orderId) {
        view = Load.of { loadView(orderId) }
        now = BrowserClock.nowMillis()
    }
    val order = (view as? Load.Ready)?.value?.order
    val status = order?.status
    LaunchedEffect(orderId, status) {
        if (order == null || status == null) return@LaunchedEffect
        if (OrderRules.isSettling(status)) {
            while (true) {
                delay(PENDING_POLL_MILLIS)
                refresh()
            }
        }
        CartBadge.refresh()
        if (OrderRules.canCancel(status)) {
            var ticks = 0
            while (true) {
                delay(TICK_MILLIS)
                now = BrowserClock.nowMillis()
                ticks++
                if (OrderRules.isOverdue(order, now) && ticks % OVERDUE_POLL_TICKS == 0) refresh()
            }
        }
    }

    AppLink(Route.ORDERS_URL, "back-link") {
        Icon("chevron-left")
        Span { Text("주문 내역") }
    }
    LoadView(view, "주문을 불러오는 중") { loaded ->
        val current = loaded.order
        PageHeader("주문 상세", "${formatDateTime(current.placedAtMillis)} 주문") {
            OrderStatusBadge(current.status)
            Button("새로 고침", ButtonVariant.Secondary, icon = "refresh-cw", small = true) {
                act { if (!refresh()) toast(ErrorText.UNKNOWN, Tone.Danger) }
            }
        }
        Steps("주문 진행", OrderProgress.steps(current.status)) { step ->
            Span({ classes("step-label") }) { Text(OrderText.step(step.at)) }
        }
        Div({ classes("order-layout") }) {
            Div({ classes("order-notes") }) {
                StatusNoteCard(current, now)
                if (OrderRules.isLateApproval(current.status, loaded.payments)) LateApprovalCard()
            }
            Aside({
                classes("card", "order-side")
                attr("aria-label", "결제")
            }) {
                H2({ classes("card-title") }) { Text("결제 금액") }
                AmountRow("상품 금액", Format.won(current.itemsAmount))
                AmountRow("배송비", if (current.shippingFee == 0L) SalesText.FREE_SHIPPING else Format.won(current.shippingFee))
                AmountRow("결제 금액", Format.won(current.totalAmount), total = true)
                val deadline = current.paymentDeadlineMillis
                if (current.status == OrderStatus.AWAITING_PAYMENT && deadline != null) Deadline(current, deadline, now)
                if (OrderRules.canPay(current, now)) PayBox(current) { act { refresh() } }
                if (OrderRules.canCancel(current.status)) {
                    Button("주문 취소", ButtonVariant.DangerSoft, block = true, enabled = !busy) {
                        act {
                            val agreed =
                                confirm(
                                    title = "주문 취소",
                                    message = "이 주문을 취소할까요? 잡아 둔 재고가 풀리고 되돌릴 수 없습니다.",
                                    confirmText = "주문 취소",
                                    cancelText = "돌아가기",
                                    tone = Tone.Danger,
                                )
                            if (agreed) {
                                Backend.api.cancelOrder(orderId)
                                refresh()
                                toast("주문을 취소했습니다", Tone.Info)
                            }
                        }
                    }
                }
            }
            Div({ classes("order-main") }) {
                if (OrderRules.hasShipment(current.status)) ShipmentCard(loaded.shipments)
                if (current.shortages.isNotEmpty()) ShortagesCard(current)
                Card("주문 상품", "order-lines-card") {
                    Ul({ classes("order-lines") }) {
                        current.lines.forEach { line ->
                            Li({ classes("order-line") }) {
                                OrderLineRow(line.productId, line.productName, line.imageUrl, line.unitPrice, line.quantity, line.lineAmount)
                            }
                        }
                    }
                }
                Card("주문 정보") {
                    Div({ classes("field-list") }) {
                        Field("주문 번호", current.orderId, mono = true)
                        Field("받는 사람", current.shippingAddress.recipientName)
                        Field("연락처", current.shippingAddress.recipientPhone)
                        Field("주소", current.shippingAddress.address)
                    }
                }
                if (loaded.payments.isNotEmpty()) PaymentsCard(loaded.payments)
            }
        }
    }
}

@Composable
private fun StatusNoteCard(
    order: Order,
    now: Long,
) {
    val note = OrderText.note(order, now)
    val overdue = OrderRules.isOverdue(order, now)
    val tone =
        when (order.status) {
            OrderStatus.PENDING -> "is-info"
            OrderStatus.AWAITING_PAYMENT -> if (overdue) "is-danger" else "is-warning"
            OrderStatus.REJECTED -> "is-danger"
            OrderStatus.CANCELLED -> "is-neutral"
            OrderStatus.PAID, OrderStatus.SHIPPED, OrderStatus.DELIVERED -> "is-success"
        }
    val icon =
        when (order.status) {
            OrderStatus.PENDING -> "loader-circle"
            OrderStatus.AWAITING_PAYMENT -> if (overdue) "clock" else "credit-card"
            OrderStatus.REJECTED -> "circle-x"
            OrderStatus.CANCELLED -> "ban"
            OrderStatus.PAID -> "circle-check"
            OrderStatus.SHIPPED -> "truck"
            OrderStatus.DELIVERED -> "package-check"
        }
    Section({
        classes("card", "order-note", tone)
        attr("role", "status")
        attr("aria-live", "polite")
    }) {
        if (order.status == OrderStatus.PENDING) Icon(icon, "ds-icon-xl", "order-note-icon", "spinner-icon") else Icon(icon, "ds-icon-xl", "order-note-icon")
        Div({ classes("order-note-text") }) {
            H2({ classes("order-note-title") }) { Text(note.headline) }
            P({ classes("order-note-detail") }) { Text(note.detail) }
        }
        when (order.status) {
            OrderStatus.REJECTED -> Button("장바구니 보기", ButtonVariant.Primary, icon = "shopping-cart") { Router.go(Route.CART_URL) }
            OrderStatus.CANCELLED -> Button("상품 보러 가기", ButtonVariant.Secondary, icon = "package") { Router.go(Route.PRODUCTS_URL) }
            else -> Unit
        }
    }
}

@Composable
private fun LateApprovalCard() {
    val note = PaymentText.lateApproval
    Section({
        classes("card", "order-note", "is-warning")
        attr("role", "status")
    }) {
        Icon("triangle-alert", "ds-icon-xl", "order-note-icon")
        Div({ classes("order-note-text") }) {
            H2({ classes("order-note-title") }) { Text(note.headline) }
            P({ classes("order-note-detail") }) { Text(note.detail) }
        }
    }
}

@Composable
private fun ShortagesCard(order: Order) {
    Card(OrderText.SHORTAGES, "shortages-card") {
        Ul({ classes("order-lines") }) {
            order.shortages.forEach { shortage ->
                val line = order.lines.firstOrNull { it.productId == shortage.productId }
                Li({ classes("order-line", "shortage-line") }) {
                    Thumb(line?.imageUrl, "order-line-thumb")
                    Div({ classes("order-line-info") }) {
                        AppLink(Route.productUrl(shortage.productId), "order-line-name") { Text(line?.productName ?: shortage.productId) }
                        Span({ classes("order-line-unit", "shortage-detail") }) { Text(OrderText.shortage(shortage, order.rejectReason)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun Deadline(
    order: Order,
    deadline: Long,
    now: Long,
) {
    Div({ classes("deadline") }) {
        Field("결제 시한", formatDateTime(deadline))
        if (OrderRules.isOverdue(order, now)) {
            P({
                classes("ds-field-error")
                attr("role", "alert")
            }) { Text(PaymentText.OVERDUE) }
        } else {
            Span({
                classes("deadline-remaining")
                attr("role", "timer")
            }) {
                Icon("timer")
                Span { Text(PaymentText.remaining(PaymentWindow.remainingMillis(now, deadline))) }
            }
        }
    }
}

@Composable
private fun PayBox(
    order: Order,
    onChanged: () -> Unit,
) {
    var card by remember { mutableStateOf("") }
    var attempt by remember { mutableStateOf(0) }
    var submitted by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var declined by remember { mutableStateOf<Payment?>(null) }
    val scope = rememberCoroutineScope()
    val idempotencyKey = remember(card, attempt) { newIdempotencyKey() }
    val invalid = submitted && !CardNumber.isValid(card)

    fun focusCard() {
        document.getElementById(CARD_ID).unsafeCast<HTMLElement?>()?.focus()
    }

    Form(attrs = {
        classes("pay-box")
        attr("novalidate", "")
        attr("aria-label", "카드 결제")
        onSubmit { event ->
            event.preventDefault()
            submitted = true
            if (!CardNumber.isValid(card)) {
                focusCard()
                return@onSubmit
            }
            if (busy) return@onSubmit
            scope.launch {
                busy = true
                try {
                    val payment = Backend.api.pay(idempotencyKey, order.orderId, card)
                    card = ""
                    submitted = false
                    attempt++
                    if (payment.status == PaymentStatus.APPROVED) {
                        declined = null
                        toast(PaymentText.APPROVED, Tone.Success)
                    } else {
                        declined = payment
                        focusCard()
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    toast(ErrorText.of(e), Tone.Danger)
                } finally {
                    busy = false
                    onChanged()
                }
            }
        }
    }) {
        Div({ classes("ds-field") }) {
            Label(forId = CARD_ID, attrs = { classes("ds-field-label") }) { Text("카드 번호") }
            Input(InputType.Text) {
                id(CARD_ID)
                classes("ds-input", "pay-card-input")
                attr("inputmode", "numeric")
                attr("autocomplete", "off")
                attr("placeholder", CARD_PLACEHOLDER)
                attr("aria-required", "true")
                attr("aria-describedby", if (invalid) "$CARD_ERROR_ID $CARD_HINT_ID" else CARD_HINT_ID)
                if (invalid) attr("aria-invalid", "true")
                value(card.chunked(CARD_GROUP).joinToString(" "))
                onInput { event -> card = event.value.filter { it in '0'..'9' }.take(CommerceRules.CARD_NUMBER_LENGTH) }
            }
            if (invalid) {
                Span({
                    id(CARD_ERROR_ID)
                    classes("ds-field-error")
                }) { Text(PaymentText.cardNumberRule) }
            }
            Span({
                id(CARD_HINT_ID)
                classes("ds-field-hint")
            }) { Text(PaymentText.mockPgHint) }
        }
        P({
            classes("ds-field-error", "form-error")
            attr("role", "alert")
        }) { Text(declined?.let { PaymentText.declined(it.declineReason) }.orEmpty()) }
        Button(
            PaymentText.payButton(order.totalAmount),
            ButtonVariant.Primary,
            icon = "credit-card",
            block = true,
            enabled = !busy,
            submit = true,
            extraClass = "ds-button-lg",
        )
    }
}

@Composable
private fun ShipmentCard(shipments: List<Shipment>) {
    val shipment = shipments.firstOrNull()
    Section({ classes("card", "shipment-card") }) {
        Div({ classes("card-head") }) {
            H2({ classes("card-title") }) { Text("배송 조회") }
            if (shipment != null) ShipmentStatusBadge(shipment.status)
        }
        if (shipment == null) {
            P({ classes("cart-hint") }) { Text("배송 정보를 준비하고 있습니다. 잠시 뒤 새로 고쳐 주세요.") }
            return@Section
        }
        Steps("배송 진행", OrderProgress.along(ShipmentStatus.entries, shipment.status), vertical = true) { step ->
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
            Field("송장 번호", shipment.trackingNo ?: ShipmentText.NO_TRACKING, mono = shipment.trackingNo != null)
            Field("받는 사람", shipment.shippingAddress.recipientName)
            Field("연락처", shipment.shippingAddress.recipientPhone)
            Field("주소", shipment.shippingAddress.address)
        }
    }
}

@Composable
private fun PaymentsCard(payments: List<Payment>) {
    Card("결제 내역") {
        Ul({ classes("payment-list") }) {
            payments.forEach { payment ->
                Li({ classes("payment-row") }) {
                    Span({ classes("payment-time") }) { Text(formatDateTime(payment.requestedAtMillis)) }
                    Span({ classes("payment-card") }) { Text(PaymentText.card(payment.cardLast4)) }
                    Span({ classes("payment-amount") }) { Text(Format.won(payment.amount)) }
                    Span({
                        classes("ds-badge", if (payment.status == PaymentStatus.APPROVED) "ds-badge-success" else "ds-badge-danger")
                    }) {
                        Text(
                            if (payment.status == PaymentStatus.APPROVED) {
                                PaymentText.status(payment.status)
                            } else {
                                "${PaymentText.status(payment.status)} · ${PaymentText.declineReason(payment.declineReason)}"
                            },
                        )
                    }
                }
            }
        }
    }
}
