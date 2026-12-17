package com.gijun.commerce.client.web.feature.admin.product

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.gijun.commerce.client.contract.ProductStatus
import com.gijun.commerce.client.core.model.AdminProductQuery
import com.gijun.commerce.client.core.model.Category
import com.gijun.commerce.client.core.model.Product
import com.gijun.commerce.client.core.model.ProductPage
import com.gijun.commerce.client.core.nav.AdminProductParams
import com.gijun.commerce.client.core.state.Load
import com.gijun.commerce.client.core.text.AdminText
import com.gijun.commerce.client.web.app.Backend
import com.gijun.commerce.client.web.app.Router
import com.gijun.commerce.client.web.feature.admin.AdminLayout
import com.gijun.commerce.client.web.ui.Button
import com.gijun.commerce.client.web.ui.ButtonVariant
import com.gijun.commerce.client.web.ui.ChipLink
import com.gijun.commerce.client.web.ui.DsGrid
import com.gijun.commerce.client.web.ui.FilterChips
import com.gijun.commerce.client.web.ui.ListLoadView
import com.gijun.commerce.client.web.ui.Tone
import com.gijun.commerce.client.web.ui.attempt
import com.gijun.commerce.client.web.ui.confirm
import com.gijun.commerce.client.web.ui.toast
import org.jetbrains.compose.web.dom.Div

@Composable
fun AdminProductsSection() {
    val params = AdminProductParams.parse(Router.search)
    val query = AdminProductQuery(params.status)
    var page by remember(query) { mutableStateOf<Load<ProductPage>>(Load.Loading) }
    var tree by remember { mutableStateOf<List<Category>>(emptyList()) }
    var loadingMore by remember(query) { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(query) {
        if (tree.isEmpty()) tree = (Load.of { Backend.api.adminCategories() } as? Load.Ready)?.value.orEmpty()
        page = Load.of { Backend.api.adminProducts(query) }
    }

    fun shows(product: Product): Boolean = params.status == null || params.status == product.status

    fun merge(changed: Product) {
        val shown = (page as? Load.Ready)?.value ?: return
        val known = shown.items.any { it.productId == changed.productId }
        val items =
            when {
                known -> shown.items.mapNotNull { if (it.productId != changed.productId) it else changed.takeIf(::shows) }
                shows(changed) -> listOf(changed) + shown.items
                else -> shown.items
            }
        page = Load.Ready(shown.copy(items = items))
    }

    FilterChips(
        "상품 상태로 좁히기",
        listOf(ChipLink(AdminText.ALL, AdminProductParams().toUrl(), params.status == null)) +
            ProductStatus.entries.map { ChipLink(AdminText.status(it), AdminProductParams(it).toUrl(), params.status == it) },
    )
    ListLoadView(query, page, "상품을 불러오는 중") { listed, loaded ->
        val rows = remember(loaded, tree) { productRows(loaded.items, tree) }
        val columns = remember { productColumns() }
        AdminLayout(
            panelTitle = "상품 등록",
            panel = { ProductCreateForm(tree) { merge(it) } },
        ) {
            val filter = listed.status
            DsGrid(
                columns,
                rows,
                "productId",
                if (filter == null) "상품이 없습니다" else "${AdminText.status(filter)} 상태의 상품이 없습니다",
                label = "상품 목록",
            ) { action, productId ->
                val product = loaded.items.firstOrNull { it.productId == productId } ?: return@DsGrid
                if (action != ACTION_PUBLISH) return@DsGrid
                scope.attempt {
                    val agreed =
                        confirm(
                            title = "상품 공개",
                            message = "\"${product.name}\"을(를) 공개할까요? ${AdminText.PRODUCT_PUBLISH_WARNING}",
                            confirmText = "공개",
                            cancelText = "돌아가기",
                        )
                    if (agreed) {
                        val published = Backend.api.publishProduct(productId)
                        merge(published)
                        toast(AdminText.published(published.name), Tone.Success)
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
                                val next = Backend.api.adminProducts(query.copy(cursor = cursor))
                                val shown = (page as? Load.Ready)?.value ?: loaded
                                val known = shown.items.map { it.productId }.toSet()
                                page = Load.Ready(ProductPage(shown.items + next.items.filter { it.productId !in known }, next.nextCursor))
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
