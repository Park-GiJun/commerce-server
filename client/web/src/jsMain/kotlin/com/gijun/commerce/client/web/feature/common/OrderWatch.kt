package com.gijun.commerce.client.web.feature.common

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import com.gijun.commerce.client.core.model.Order
import com.gijun.commerce.client.core.rule.OrderRules
import com.gijun.commerce.client.core.rule.SettlingWait
import com.gijun.commerce.client.core.state.Load
import com.gijun.commerce.client.web.app.Backend
import com.gijun.commerce.client.web.platform.BrowserClock
import kotlinx.coroutines.delay

private const val TICK_MILLIS = 1_000L
private const val EXPIRY_POLL_TICKS = 5

class OrderWatch {
    var now by mutableStateOf(BrowserClock.nowMillis())
        internal set

    var settlingWaitedMillis by mutableStateOf(0L)
        internal set
}

@Composable
fun rememberOrderWatch(
    key: Any?,
    orders: List<Order>,
    onFresh: (List<Order>) -> Unit,
): OrderWatch {
    val watch = remember { OrderWatch() }
    val latest by rememberUpdatedState(orders)
    val deliver by rememberUpdatedState(onFresh)

    suspend fun reload(orderIds: List<String>) {
        val fresh = orderIds.mapNotNull { orderId -> (Load.of { Backend.api.order(orderId) } as? Load.Ready)?.value }
        if (fresh.any { it !in latest }) deliver(fresh)
    }

    val settling = orders.filter { OrderRules.isSettling(it.status) }.map { it.orderId }
    val timed = orders.any { OrderRules.canCancel(it.status) }
    LaunchedEffect(key, settling) {
        val since = BrowserClock.nowMillis()
        watch.settlingWaitedMillis = 0L
        while (settling.isNotEmpty()) {
            delay(SettlingWait.pollMillis(watch.settlingWaitedMillis))
            reload(settling)
            watch.now = BrowserClock.nowMillis()
            watch.settlingWaitedMillis = watch.now - since
        }
    }
    LaunchedEffect(key, timed) {
        var ticks = 0
        while (timed) {
            delay(TICK_MILLIS)
            watch.now = BrowserClock.nowMillis()
            ticks++
            if (ticks % EXPIRY_POLL_TICKS != 0) continue
            val due = latest.filter { OrderRules.isExpiryDue(it, watch.now) }
            if (due.isNotEmpty()) reload(due.map { it.orderId })
        }
    }
    return watch
}
