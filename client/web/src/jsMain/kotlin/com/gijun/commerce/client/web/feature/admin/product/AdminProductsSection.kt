package com.gijun.commerce.client.web.feature.admin.product

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import com.gijun.commerce.client.contract.ProductStatus
import com.gijun.commerce.client.core.model.AdminProductQuery
import com.gijun.commerce.client.core.model.Product
import com.gijun.commerce.client.core.nav.AdminProductParams
import com.gijun.commerce.client.core.state.Load
import com.gijun.commerce.client.core.text.AdminLabelText
import com.gijun.commerce.client.core.text.AdminText
import com.gijun.commerce.client.core.text.ShellText
import com.gijun.commerce.client.core.text.ShopText
import com.gijun.commerce.client.core.text.UiText
import com.gijun.commerce.client.web.app.Backend
import com.gijun.commerce.client.web.app.Router
import com.gijun.commerce.client.web.feature.admin.AdminLayout
import com.gijun.commerce.client.web.feature.admin.PanelLoad
import com.gijun.commerce.client.web.ui.ChipLink
import com.gijun.commerce.client.web.ui.CursorPage
import com.gijun.commerce.client.web.ui.DsGrid
import com.gijun.commerce.client.web.ui.FilterChips
import com.gijun.commerce.client.web.ui.ListLoadView
import com.gijun.commerce.client.web.ui.MoreButton
import com.gijun.commerce.client.web.ui.Tone
import com.gijun.commerce.client.web.ui.attempt
import com.gijun.commerce.client.web.ui.confirm
import com.gijun.commerce.client.web.ui.rememberCursorListState
import com.gijun.commerce.client.web.ui.rememberLoad
import com.gijun.commerce.client.web.ui.rememberRetry
import com.gijun.commerce.client.web.ui.toast

@Composable
fun AdminProductsSection() {
    val params = AdminProductParams.parse(Router.search)
    val query = AdminProductQuery(params.status)
    val retry = rememberRetry()
    val list = rememberCursorListState<Product>(query, retry.turn) { it.productId }
    val treeRetry = rememberRetry()
    val tree = rememberLoad(treeRetry.turn) { Backend.api.adminCategories() }
    val scope = rememberCoroutineScope()
    LaunchedEffect(query, retry.turn) { list.load { productPage(query) } }
    val categories = (tree as? Load.Ready)?.value.orEmpty()

    fun shows(product: Product): Boolean = params.status == null || params.status == product.status

    FilterChips(
        AdminLabelText.PRODUCT_FILTER,
        listOf(ChipLink(UiText.ALL, AdminProductParams().toUrl(), params.status == null)) +
            ProductStatus.entries.map { ChipLink(AdminText.status(it), AdminProductParams(it).toUrl(), params.status == it) },
    )
    AdminLayout(
        panelTitle = AdminLabelText.PRODUCT_REGISTER_TITLE,
        panelHint = AdminText.PRODUCT_REGISTER_HINT,
        panel = {
            PanelLoad(tree, ShellText.CATEGORIES_LOADING, AdminText.CATEGORIES_FAILED, treeRetry::again) { loadedTree ->
                ProductCreateForm(loadedTree) { list.put(it, keep = shows(it), addNew = true) }
            }
        },
    ) {
        ListLoadView(query, list.load, ShopText.LOADING_PRODUCTS, onRetry = retry::again) { listed, loaded ->
            val rows = remember(loaded, categories, list.busyKeys) { productRows(loaded.items, categories, list.busyKeys) }
            val columns = remember { productColumns() }
            DsGrid(
                columns,
                rows,
                "productId",
                AdminText.noProducts(listed.status?.let { AdminText.status(it) }),
                label = AdminLabelText.PRODUCT_LIST,
                sortable = loaded.nextCursor == null,
            ) { action, productId ->
                val product = loaded.items.firstOrNull { it.productId == productId } ?: return@DsGrid
                if (action != ACTION_PUBLISH) return@DsGrid
                scope.attempt {
                    val agreed =
                        confirm(
                            title = AdminText.PRODUCT_PUBLISH_TITLE,
                            message = AdminText.publishConfirm(product.name, AdminText.PRODUCT_PUBLISH_WARNING),
                            confirmText = AdminText.PUBLISH,
                            cancelText = UiText.BACK,
                        )
                    if (!agreed) return@attempt
                    list.busy(productId) {
                        val published = Backend.api.publishProduct(productId)
                        list.put(published, keep = shows(published))
                        toast(AdminText.published(published.name), Tone.Success)
                    }
                }
            }
            if (loaded.nextCursor != null) {
                MoreButton(UiText.MORE, list.loadingMore) { list.more(scope) { productPage(query.copy(cursor = it)) } }
            }
        }
    }
}

private suspend fun productPage(query: AdminProductQuery): CursorPage<Product> {
    val page = Backend.api.adminProducts(query)
    return CursorPage(page.items, page.nextCursor)
}
