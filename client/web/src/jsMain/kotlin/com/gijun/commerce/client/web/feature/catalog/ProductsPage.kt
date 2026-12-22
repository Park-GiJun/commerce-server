package com.gijun.commerce.client.web.feature.catalog

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.rememberUpdatedState
import com.gijun.commerce.client.core.model.Category
import com.gijun.commerce.client.core.model.CategoryTree
import com.gijun.commerce.client.core.model.ProductPage
import com.gijun.commerce.client.core.model.ProductQuery
import com.gijun.commerce.client.core.nav.ListParams
import com.gijun.commerce.client.core.nav.Route
import com.gijun.commerce.client.core.rule.ProductList
import com.gijun.commerce.client.core.state.Load
import com.gijun.commerce.client.core.text.ShopText
import com.gijun.commerce.client.core.text.UiText
import com.gijun.commerce.client.web.app.CategoryMenu
import com.gijun.commerce.client.web.app.Router
import com.gijun.commerce.client.web.app.ScrollRestore
import com.gijun.commerce.client.web.feature.common.Breadcrumb
import com.gijun.commerce.client.web.feature.common.Crumb
import com.gijun.commerce.client.web.feature.common.ProductCard
import com.gijun.commerce.client.web.feature.common.categoryCrumbs
import com.gijun.commerce.client.web.platform.awaitNextFrame
import com.gijun.commerce.client.web.ui.AppLink
import com.gijun.commerce.client.web.ui.Button
import com.gijun.commerce.client.web.ui.ButtonVariant
import com.gijun.commerce.client.web.ui.Card
import com.gijun.commerce.client.web.ui.Icon
import com.gijun.commerce.client.web.ui.ListLoadView
import com.gijun.commerce.client.web.ui.PageHeader
import com.gijun.commerce.client.web.ui.StateBlock
import com.gijun.commerce.client.web.ui.focusById
import org.jetbrains.compose.web.dom.Aside
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.Li
import org.jetbrains.compose.web.dom.P
import org.jetbrains.compose.web.dom.Span
import org.jetbrains.compose.web.dom.Text
import org.jetbrains.compose.web.dom.Ul

private const val PATH_SEPARATOR = " › "
private const val CARD_ID_PREFIX = "product-card-"
private const val CARD_HEADING = 2

@Composable
fun ProductsPage(categoryId: String?) {
    val tree = CategoryMenu.tree
    val path = categoryId?.let { CategoryTree.path(tree, it) }.orEmpty()
    val params = ListParams.parse(Router.search)
    val query = ProductQuery(categoryId = categoryId, q = params.q, sort = params.sort)
    val state = rememberProductListState(query)
    val latest by rememberUpdatedState(query)
    val here = listUrl(categoryId)
    val unnamed = categoryId != null && path.isEmpty()
    val drawn = state.page is Load.Ready
    LaunchedEffect(state, drawn) {
        if (!drawn) return@LaunchedEffect
        awaitNextFrame()
        ScrollRestore.settle()
    }

    Breadcrumb(if (unnamed) listOf(Crumb(ShopText.CATEGORY_PRODUCTS)) else categoryCrumbs(path))
    Div({ classes("catalog") }) {
        Aside({ classes("catalog-side") }) { SideMenu(tree, path, params, categoryId) }
        Div({ classes("catalog-main") }) {
            PageHeader(
                if (categoryId == null) ShopText.ALL_PRODUCTS else path.lastOrNull()?.name ?: ShopText.CATEGORY_PRODUCTS,
                ShopText.TAGLINE.takeIf { categoryId == null && params.q == null },
            ) {
                SortSelect(params.sort) { Router.go(here + params.copy(sort = it).toSearch()) }
            }
            params.q?.let { q ->
                AppLink(here + params.copy(q = null).toSearch(), "chip", "search-chip") {
                    Span { Text(ShopText.searchChip(q)) }
                    Icon("x")
                    Span({ classes("sr-only") }) { Text(ShopText.CLEAR_SEARCH) }
                }
            }
            CategoryChips(CategoryTree.narrowing(tree, path), categoryId, params)
            ListLoadView(query, state.page, ShopText.LOADING_PRODUCTS) { shown, loaded ->
                if (loaded.items.isEmpty()) {
                    EmptyProducts(shown)
                    return@ListLoadView
                }
                ProductGrid(loaded, tree)
                val cursor = loaded.nextCursor
                if (cursor != null) {
                    Div({ classes("more") }) {
                        Button(
                            UiText.MORE,
                            ButtonVariant.Secondary,
                            icon = "chevron-down",
                            extraClass = "ds-button-lg",
                            busy = state.loadingMore,
                        ) {
                            state.more(cursor) { firstNew ->
                                if (latest != shown) return@more
                                awaitNextFrame()
                                focusById(CARD_ID_PREFIX + firstNew)
                            }
                        }
                    }
                } else if (ProductList.sawMore(shown, loaded)) {
                    P({ classes("more-end") }) { Text(ShopText.allSeen(loaded.items.size)) }
                }
            }
        }
    }
}

private fun listUrl(categoryId: String?): String = categoryId?.let { Route.categoryUrl(it) } ?: Route.PRODUCTS_URL

@Composable
private fun ProductGrid(
    loaded: ProductPage,
    tree: List<Category>,
) {
    Ul({ classes("product-grid") }) {
        loaded.items.forEach { product ->
            key(product.productId) {
                Li {
                    ProductCard(
                        productId = product.productId,
                        name = product.name,
                        price = product.price,
                        imageUrl = product.imageUrl,
                        headingLevel = CARD_HEADING,
                        category = CategoryTree.path(tree, product.categoryId).drop(1).joinToString(PATH_SEPARATOR) { it.name },
                        id = CARD_ID_PREFIX + product.productId,
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyProducts(shown: ProductQuery) {
    val searched = shown.q != null
    Card {
        StateBlock(
            "package",
            if (searched) ShopText.EMPTY_SEARCH_TITLE else ShopText.EMPTY_CATEGORY_TITLE,
            if (searched) ShopText.EMPTY_SEARCH_BODY else ShopText.EMPTY_CATEGORY_BODY,
        ) {
            if (searched) {
                Button(ShopText.CLEAR_SEARCH, ButtonVariant.Primary, icon = "x") {
                    Router.go(listUrl(shown.categoryId) + ListParams(sort = shown.sort).toSearch())
                }
            } else if (shown.categoryId != null) {
                Button(ShopText.ALL_PRODUCTS, ButtonVariant.Primary, icon = "package") {
                    Router.go(Route.PRODUCTS_URL + ListParams(sort = shown.sort).toSearch())
                }
            }
        }
    }
}
