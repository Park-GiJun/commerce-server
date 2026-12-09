package com.gijun.commerce.client.web.feature.catalog

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.gijun.commerce.client.contract.ProductSort
import com.gijun.commerce.client.core.model.Category
import com.gijun.commerce.client.core.model.CategoryTree
import com.gijun.commerce.client.core.model.Product
import com.gijun.commerce.client.core.model.ProductPage
import com.gijun.commerce.client.core.model.ProductQuery
import com.gijun.commerce.client.core.nav.ListParams
import com.gijun.commerce.client.core.nav.Route
import com.gijun.commerce.client.core.state.Load
import com.gijun.commerce.client.core.text.ErrorText
import com.gijun.commerce.client.core.text.ProductSortText
import com.gijun.commerce.client.core.text.SalesText
import com.gijun.commerce.client.core.text.ShopText
import com.gijun.commerce.client.web.app.Backend
import com.gijun.commerce.client.web.app.CategoryMenu
import com.gijun.commerce.client.web.app.Router
import com.gijun.commerce.client.web.feature.admin.promotion.badge
import com.gijun.commerce.client.web.feature.common.Breadcrumb
import com.gijun.commerce.client.web.feature.common.Price
import com.gijun.commerce.client.web.feature.common.Thumb
import com.gijun.commerce.client.web.ui.AppLink
import com.gijun.commerce.client.web.ui.Button
import com.gijun.commerce.client.web.ui.ButtonVariant
import com.gijun.commerce.client.web.ui.Card
import com.gijun.commerce.client.web.ui.Icon
import com.gijun.commerce.client.web.ui.LoadView
import com.gijun.commerce.client.web.ui.PageHeader
import com.gijun.commerce.client.web.ui.StateBlock
import com.gijun.commerce.client.web.ui.Tone
import com.gijun.commerce.client.web.ui.toast
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.browser.document
import kotlinx.browser.window
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import org.jetbrains.compose.web.attributes.selected
import org.jetbrains.compose.web.dom.Aside
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.Label
import org.jetbrains.compose.web.dom.Li
import org.jetbrains.compose.web.dom.Nav
import org.jetbrains.compose.web.dom.Option
import org.jetbrains.compose.web.dom.P
import org.jetbrains.compose.web.dom.Select
import org.jetbrains.compose.web.dom.Span
import org.jetbrains.compose.web.dom.Text
import org.jetbrains.compose.web.dom.Ul
import org.w3c.dom.HTMLElement

private const val PATH_SEPARATOR = " › "
private const val SORT_ID = "product-sort"
private const val CARD_ID_PREFIX = "product-card-"

private suspend fun awaitFrame() {
    suspendCancellableCoroutine { continuation ->
        window.requestAnimationFrame { window.requestAnimationFrame { continuation.resumeWith(Result.success(Unit)) } }
    }
}

@Composable
fun ProductsPage(categoryId: String?) {
    val tree = CategoryMenu.tree
    val path = categoryId?.let { CategoryTree.path(tree, it) }.orEmpty()
    val params = ListParams.parse(Router.search)
    val query = ProductQuery(categoryId = categoryId, q = params.q, sort = params.sort)
    var page by remember(query) { mutableStateOf<Load<ProductPage>>(Load.Loading) }
    var loadingMore by remember(query) { mutableStateOf(false) }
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
            Chips(CategoryTree.narrowing(tree, path), categoryId, params)
            LoadView(page, "상품을 불러오는 중") { loaded ->
                if (loaded.items.isEmpty()) {
                    Card {
                        StateBlock(
                            "package",
                            if (params.q == null) ShopText.EMPTY_CATEGORY_TITLE else ShopText.EMPTY_SEARCH_TITLE,
                            if (params.q == null) ShopText.EMPTY_CATEGORY_BODY else ShopText.EMPTY_SEARCH_BODY,
                        )
                    }
                    return@LoadView
                }
                Ul({ classes("product-grid") }) {
                    loaded.items.forEach { product -> Li { ProductCard(product, tree) } }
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
                                    if (firstNew != null) {
                                        awaitFrame()
                                        document.getElementById(CARD_ID_PREFIX + firstNew).unsafeCast<HTMLElement?>()?.focus()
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

@Composable
private fun SortSelect(
    current: ProductSort,
    onPick: (ProductSort) -> Unit,
) {
    Div({ classes("sort") }) {
        Label(forId = SORT_ID, attrs = { classes("sort-label") }) { Text("정렬") }
        Div({ classes("ds-select-native") }) {
            Select({
                id(SORT_ID)
                onChange { event -> ProductSort.of(event.value)?.let(onPick) }
            }) {
                ProductSort.entries.forEach { sort ->
                    Option(sort.name, { if (sort == current) selected() }) { Text(ProductSortText.of(sort)) }
                }
            }
        }
    }
}

@Composable
private fun SideMenu(
    tree: List<Category>,
    path: List<Category>,
    params: ListParams,
) {
    val large = path.firstOrNull()
    val currentId = path.lastOrNull()?.categoryId
    val keep = params.toSearch()
    Nav({
        classes("side-menu")
        attr("aria-label", "분류")
    }) {
        AppLink(Route.PRODUCTS_URL + keep, "side-all", current = large == null) { Text(ShopText.ALL_PRODUCTS) }
        (if (large == null) tree else listOf(large)).forEach { top ->
            AppLink(Route.categoryUrl(top.categoryId) + keep, "side-large", current = top.categoryId == currentId) {
                Text(top.name)
            }
            Ul({ classes("side-list") }) {
                top.children.forEach { middle ->
                    Li {
                        AppLink(
                            Route.categoryUrl(middle.categoryId) + keep,
                            "side-middle",
                            current = middle.categoryId == currentId,
                        ) { Text(middle.name) }
                        if (large != null) {
                            Ul({ classes("side-list", "side-leaves") }) {
                                middle.children.forEach { leaf ->
                                    Li {
                                        AppLink(
                                            Route.categoryUrl(leaf.categoryId) + keep,
                                            "side-leaf",
                                            current = leaf.categoryId == currentId,
                                        ) { Text(leaf.name) }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Chips(
    options: List<Category>,
    currentId: String?,
    params: ListParams,
) {
    if (options.isEmpty()) return
    Nav({
        classes("chips")
        attr("aria-label", "분류 좁히기")
    }) {
        options.forEach { option ->
            AppLink(
                Route.categoryUrl(option.categoryId) + params.toSearch(),
                "chip",
                current = option.categoryId == currentId,
            ) { Text(option.name) }
        }
    }
}

@Composable
private fun ProductCard(
    product: Product,
    tree: List<Category>,
) {
    val category = CategoryTree.path(tree, product.categoryId).drop(1).joinToString(PATH_SEPARATOR) { it.name }
    val shipping = SalesText.shippingFee(product.price)
    AppLink(Route.productUrl(product.productId), "product-card", id = CARD_ID_PREFIX + product.productId) {
        Thumb(product.imageUrl, "product-card-image")
        Div({ classes("product-card-body") }) {
            if (category.isNotEmpty()) P({ classes("product-card-category") }) { Text(category) }
            P({ classes("product-card-name") }) { Text(product.name) }
            Div({ classes("product-card-foot") }) {
                Price(product.price)
                if (shipping == SalesText.FREE_SHIPPING) {
                    Span({ classes("ds-badge", "ds-badge-success") }) { Text(shipping) }
                } else {
                    Span({ classes("product-card-ship") }) { Text(shipping) }
                }
            }
        }
    }
}
