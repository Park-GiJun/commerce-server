package com.gijun.commerce.client.web.feature.catalog

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.gijun.commerce.client.core.model.ProductPage
import com.gijun.commerce.client.core.model.ProductQuery
import com.gijun.commerce.client.core.rule.ProductList
import com.gijun.commerce.client.core.state.Load
import com.gijun.commerce.client.core.text.ErrorText
import com.gijun.commerce.client.web.app.Backend
import com.gijun.commerce.client.web.ui.Tone
import com.gijun.commerce.client.web.ui.toast
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

private const val KEPT_LISTS = 6

private object ProductListCache {
    private val kept = LinkedHashMap<ProductQuery, ProductPage>()

    fun find(query: ProductQuery): ProductPage? = kept[query]

    fun keep(
        query: ProductQuery,
        page: ProductPage,
    ) {
        kept.remove(query)
        kept[query] = page
        while (kept.size > KEPT_LISTS) kept.remove(kept.keys.first())
    }
}

class ProductListState(
    val query: ProductQuery,
    private val scope: CoroutineScope,
) {
    var page by mutableStateOf<Load<ProductPage>>(ProductListCache.find(query)?.let { Load.Ready(it) } ?: Load.Loading)
        private set

    var loadingMore by mutableStateOf(false)
        private set

    suspend fun refresh() {
        when (val first = Load.of { Backend.api.products(query) }) {
            is Load.Ready -> show(ProductList.refreshed(shown(), first.value))
            else -> page = first
        }
    }

    fun more(
        cursor: String,
        onAdded: suspend (String) -> Unit,
    ) {
        if (loadingMore) return
        scope.launch {
            loadingMore = true
            try {
                val next = Backend.api.products(query.copy(cursor = cursor))
                val current = shown()
                if (current?.nextCursor != cursor) return@launch
                show(ProductList.appended(current, next))
                next.items.firstOrNull()?.let { onAdded(it.productId) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                toast(ErrorText.of(e), Tone.Danger)
            } finally {
                loadingMore = false
            }
        }
    }

    private fun shown(): ProductPage? = (page as? Load.Ready)?.value

    private fun show(next: ProductPage) {
        page = Load.Ready(next)
        ProductListCache.keep(query, next)
    }
}

@Composable
fun rememberProductListState(query: ProductQuery): ProductListState {
    val scope = rememberCoroutineScope()
    val state = remember(query) { ProductListState(query, scope) }
    LaunchedEffect(state) { state.refresh() }
    return state
}
