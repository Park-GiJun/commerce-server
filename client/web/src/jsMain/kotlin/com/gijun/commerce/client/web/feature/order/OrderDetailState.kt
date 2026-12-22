package com.gijun.commerce.client.web.feature.order

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.gijun.commerce.client.core.model.Order
import com.gijun.commerce.client.core.model.Payment
import com.gijun.commerce.client.core.model.Shipment
import com.gijun.commerce.client.core.rule.OrderRules
import com.gijun.commerce.client.core.rule.SettlingWait
import com.gijun.commerce.client.core.state.Load
import com.gijun.commerce.client.core.text.ErrorText
import com.gijun.commerce.client.web.app.Backend
import com.gijun.commerce.client.web.app.CartBadge
import com.gijun.commerce.client.web.platform.BrowserClock
import com.gijun.commerce.client.web.ui.Tone
import com.gijun.commerce.client.web.ui.toast
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val TICK_MILLIS = 1_000L
private const val OVERDUE_POLL_TICKS = 5

data class OrderView(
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

class OrderDetailState(
    private val orderId: String,
    private val scope: CoroutineScope,
) {
    private var asking = false

    var view by mutableStateOf<Load<OrderView>>(Load.Loading)
        private set

    var now by mutableStateOf(BrowserClock.nowMillis())
        private set

    var busy by mutableStateOf(false)
        private set

    var settlingWaitedMillis by mutableStateOf(0L)
        private set

    fun retry() {
        view = Load.Loading
        scope.launch { load() }
    }

    suspend fun load() {
        view = Load.of { loadView(orderId) }
        now = BrowserClock.nowMillis()
    }

    suspend fun refresh(): Load<OrderView> {
        val loaded = Load.of { loadView(orderId) }
        now = BrowserClock.nowMillis()
        if (loaded is Load.Ready) view = loaded
        return loaded
    }

    fun act(
        ask: suspend () -> Boolean = { true },
        block: suspend () -> Unit,
    ): Job? {
        if (busy || asking) return null
        asking = true
        return scope.launch {
            val agreed =
                try {
                    ask()
                } finally {
                    asking = false
                }
            if (!agreed || busy) return@launch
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

    suspend fun follow(order: Order) {
        settlingWaitedMillis = 0L
        if (OrderRules.isSettling(order.status)) {
            val since = BrowserClock.nowMillis()
            while (true) {
                delay(SettlingWait.pollMillis(settlingWaitedMillis))
                refresh()
                settlingWaitedMillis = now - since
            }
        }
        CartBadge.refresh()
        if (OrderRules.canCancel(order.status)) {
            var ticks = 0
            while (true) {
                delay(TICK_MILLIS)
                now = BrowserClock.nowMillis()
                ticks++
                if (OrderRules.isOverdue(order, now) && ticks % OVERDUE_POLL_TICKS == 0) refresh()
            }
        }
    }
}

@Composable
fun rememberOrderDetailState(orderId: String): OrderDetailState {
    val scope = rememberCoroutineScope()
    val state = remember(orderId) { OrderDetailState(orderId, scope) }
    LaunchedEffect(orderId) { state.load() }
    val order = (state.view as? Load.Ready)?.value?.order
    LaunchedEffect(orderId, order?.status) {
        if (order != null) state.follow(order)
    }
    return state
}
