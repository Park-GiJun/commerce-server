package com.gijun.commerce.client.web.feature.catalog

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import com.gijun.commerce.client.core.model.CategoryTree
import com.gijun.commerce.client.core.model.ProductPage
import com.gijun.commerce.client.core.model.ProductQuery
import com.gijun.commerce.client.core.nav.ListParams
import com.gijun.commerce.client.core.nav.Route
import com.gijun.commerce.client.core.state.Load
import com.gijun.commerce.client.core.text.ErrorText
import com.gijun.commerce.client.core.text.ShopText
import com.gijun.commerce.client.web.app.Backend
import com.gijun.commerce.client.web.app.CategoryMenu
import com.gijun.commerce.client.web.app.Router
import com.gijun.commerce.client.web.feature.common.Breadcrumb
import com.gijun.commerce.client.web.platform.awaitNextFrame
import com.gijun.commerce.client.web.ui.AppLink
import com.gijun.commerce.client.web.ui.Button
import com.gijun.commerce.client.web.ui.ButtonVariant
import com.gijun.commerce.client.web.ui.Card
import com.gijun.commerce.client.web.ui.Icon
import com.gijun.commerce.client.web.ui.ListLoadView
import com.gijun.commerce.client.web.ui.PageHeader
import com.gijun.commerce.client.web.ui.StateBlock
import com.gijun.commerce.client.web.ui.Tone
import com.gijun.commerce.client.web.ui.toast
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.browser.document
import kotlinx.coroutines.launch
import org.jetbrains.compose.web.dom.Aside
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.Li
import org.jetbrains.compose.web.dom.P
import org.jetbrains.compose.web.dom.Span
import org.jetbrains.compose.web.dom.Text
import org.jetbrains.compose.web.dom.Ul
import org.w3c.dom.HTMLElement

@Composable
fun ProductsPage(categoryId: String?) {
    val tree = CategoryMenu.tree
    val path = categoryId?.let { CategoryTree.path(tree, it) }.orEmpty()
    val params = ListParams.parse(Router.search)
    val query = ProductQuery(categoryId = categoryId, q = params.q, sort = params.sort)
    var page by remember(query) { mutableStateOf<Load<ProductPage>>(Load.Loading) }
    var loadingMore by remember(query) { mutableStateOf(false) }
    val latest by rememberUpdatedState(query)
    val scope = rememberCoroutineScope()
    LaunchedEffect(query) { page = Load.of { Backend.api.products(query) } }
    val here = categoryId?.let { Route.categoryUrl(it) } ?: Route.PRODUCTS_URL

    Breadcrumb(path)
    Div({ classes("catalog") }) {
        Aside({ classes("catalog-side") }) { SideMenu(tree, path, params) }
        Div({ classes("catalog-main") }) {
            PageHeader(
                path.lastOrNull()?.name ?: ShopText.ALL_PRODUCTS,
                params.q?.let { ShopText.searchResult(it) } ?: ShopText.TAGLINE.takeIf { path.isEmpty() },
            ) {
                SortSelect(params.sort) { Router.go(here + params.copy(sort = it).toSearch()) }
            }
            if (params.q != null) {
                AppLink(here + params.copy(q = null).toSearch(), "chip", "search-chip") {
                    Span { Text("검색어: ${params.q}") }
                    Icon("x")
                    Span({ classes("sr-only") }) { Text("검색어 지우기") }
                }
            }
            CategoryChips(CategoryTree.narrowing(tree, path), categoryId, params)
            ListLoadView(query, page, "상품을 불러오는 중") { shown, loaded ->
                if (loaded.items.isEmpty()) {
                    Card {
                        StateBlock(
                            "package",
                            if (shown.q == null) ShopText.EMPTY_CATEGORY_TITLE else ShopText.EMPTY_SEARCH_TITLE,
                            if (shown.q == null) ShopText.EMPTY_CATEGORY_BODY else ShopText.EMPTY_SEARCH_BODY,
                        )
                    }
                    return@ListLoadView
                }
                Ul({ classes("product-grid") }) {
                    loaded.items.forEach { product -> key(product.productId) { Li { ProductCard(product, tree) } } }
                }
                val cursor = loaded.nextCursor
                if (cursor != null) {
                    Div({ classes("more") }) {
                        Button("더 보기", ButtonVariant.Secondary, icon = "chevron-down", extraClass = "ds-button-lg") {
                            if (loadingMore) return@Button
                            scope.launch {
                                loadingMore = true
                                try {
                                    val next = Backend.api.products(query.copy(cursor = cursor))
                                    page = Load.Ready(ProductPage(loaded.items + next.items, next.nextCursor))
                                    val firstNew = next.items.firstOrNull()?.productId
                                    if (firstNew != null && latest == query) {
                                        awaitNextFrame()
                                        document.getElementById(productCardId(firstNew)).unsafeCast<HTMLElement?>()?.focus()
                                    }
                                } catch (e: CancellationException) {
                                    throw e
                                } catch (e: Exception) {
                                    toast(ErrorText.of(e), Tone.Danger)
                                } finally {
                                    loadingMore = false
                                }
                            }
                        }
                    }
                } else {
                    P({ classes("more-end") }) { Text("상품 ${loaded.items.size}개를 모두 봤습니다") }
                }
            }
        }
    }
}
