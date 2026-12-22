package com.gijun.commerce.client.web.feature.cart

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.gijun.commerce.client.core.model.Cart
import com.gijun.commerce.client.core.model.CartLine
import com.gijun.commerce.client.core.rule.CartRules
import com.gijun.commerce.client.core.state.Load
import com.gijun.commerce.client.core.text.ErrorText
import com.gijun.commerce.client.web.app.Backend
import com.gijun.commerce.client.web.app.CartBadge
import com.gijun.commerce.client.web.ui.Tone
import com.gijun.commerce.client.web.ui.toast
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

private const val SEND_DELAY_MILLIS = 300L

class CartState(
    private val scope: CoroutineScope,
) {
    private var server by mutableStateOf<Load<Cart>>(Load.Loading)
    private val wanted = mutableStateMapOf<String, Long>()
    private val removing = mutableStateListOf<String>()
    private val sending = mutableSetOf<String>()
    private val gate = Mutex()

    val cart: Load<Cart>
        get() =
            when (val current = server) {
                is Load.Ready -> Load.Ready(CartRules.withQuantities(current.value, wanted))
                else -> current
            }

    fun isBusy(productId: String): Boolean = productId in wanted || productId in removing

    fun retry() {
        server = Load.Loading
        scope.launch { load() }
    }

    suspend fun load() {
        val loaded = Load.of { Backend.api.cart() }
        server = loaded
        if (loaded is Load.Ready) CartBadge.show(loaded.value.lines.size)
    }

    fun setQuantity(
        productId: String,
        quantity: Long,
    ) {
        if (productId in removing || !CartRules.isQuantity(quantity)) return
        wanted[productId] = quantity
        if (!sending.add(productId)) return
        scope.launch {
            try {
                send(productId)
            } finally {
                sending.remove(productId)
            }
        }
    }

    fun remove(
        productId: String,
        onRemoved: (removed: CartLine?, empty: Boolean) -> Unit,
    ) {
        if (productId in removing) return
        val removed = (cart as? Load.Ready)?.value?.lines?.firstOrNull { it.productId == productId }
        removing.add(productId)
        wanted.remove(productId)
        scope.launch {
            try {
                val left =
                    gate.withLock {
                        Backend.api.removeCartLine(productId)
                        saved()?.let { CartRules.without(it, productId) }?.also { keep(it) }
                    }
                onRemoved(removed, left?.lines?.isEmpty() == true)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                toast(ErrorText.of(e), Tone.Danger)
            } finally {
                removing.remove(productId)
            }
        }
    }

    fun restore(
        line: CartLine,
        onRestored: () -> Unit,
    ) {
        scope.launch {
            try {
                val restored =
                    gate.withLock {
                        val back = saved()?.let { CartRules.quantityOf(it, line.productId) } != null
                        if (!back) keep(Backend.api.setCartLine(line.productId, line.quantity))
                        !back
                    }
                if (restored) onRestored()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                toast(ErrorText.of(e), Tone.Danger)
            }
        }
    }

    private suspend fun send(productId: String) {
        while (true) {
            delay(SEND_DELAY_MILLIS)
            val target = wanted[productId] ?: return
            try {
                gate.withLock {
                    val unsent = wanted[productId] == target && saved()?.let { CartRules.quantityOf(it, productId) } != target
                    if (unsent) keep(Backend.api.setCartLine(productId, target))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                wanted.remove(productId)
                toast(ErrorText.of(e), Tone.Danger)
                return
            }
            if (wanted[productId] == target) {
                wanted.remove(productId)
                return
            }
        }
    }

    private fun saved(): Cart? = (server as? Load.Ready)?.value

    private fun keep(next: Cart) {
        server = Load.Ready(next)
        CartBadge.show(next.lines.size)
    }
}

@Composable
fun rememberCartState(): CartState {
    val scope = rememberCoroutineScope()
    val state = remember { CartState(scope) }
    LaunchedEffect(Unit) { state.load() }
    return state
}
