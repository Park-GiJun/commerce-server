package com.gijun.commerce.client.web.feature.admin.exhibition

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.gijun.commerce.client.contract.CommerceRules
import com.gijun.commerce.client.contract.DisplayStatus
import com.gijun.commerce.client.core.model.AdminDisplayQuery
import com.gijun.commerce.client.core.model.AdminExhibition
import com.gijun.commerce.client.core.model.AdminExhibitionPage
import com.gijun.commerce.client.core.model.Product
import com.gijun.commerce.client.core.model.ProductQuery
import com.gijun.commerce.client.core.nav.AdminDisplayParams
import com.gijun.commerce.client.core.nav.AdminSection
import com.gijun.commerce.client.core.state.Load
import com.gijun.commerce.client.core.text.DisplayText
import com.gijun.commerce.client.web.app.Backend
import com.gijun.commerce.client.web.app.Router
import com.gijun.commerce.client.web.feature.admin.AdminLayout
import com.gijun.commerce.client.web.feature.admin.display.DISPLAY_ACTION_PUBLISH
import com.gijun.commerce.client.web.feature.admin.display.confirmDisplayAction
import com.gijun.commerce.client.web.feature.admin.display.displayStatusChips
import com.gijun.commerce.client.web.feature.common.DisplayUnconnected
import com.gijun.commerce.client.web.ui.Button
import com.gijun.commerce.client.web.ui.ButtonVariant
import com.gijun.commerce.client.web.ui.DsGrid
import com.gijun.commerce.client.web.ui.FilterChips
import com.gijun.commerce.client.web.ui.ListLoadView
import com.gijun.commerce.client.web.ui.Tone
import com.gijun.commerce.client.web.ui.attempt
import com.gijun.commerce.client.web.ui.toast
import org.jetbrains.compose.web.dom.Div

@Composable
fun AdminExhibitionsSection() {
    if (!Backend.DISPLAY_ADMIN) {
        DisplayUnconnected(DisplayText.UNCONNECTED_ADMIN_BODY, toProducts = false, title = DisplayText.UNCONNECTED_ADMIN_TITLE)
        return
    }
    DemoAdminExhibitionsSection()
}

@Composable
private fun DemoAdminExhibitionsSection() {
    val params = AdminDisplayParams.parse(Router.search)
    val query = AdminDisplayQuery(params.status)
    var version by remember { mutableStateOf(0) }
    var page by remember(query) { mutableStateOf<Load<AdminExhibitionPage>>(Load.Loading) }
    var products by remember { mutableStateOf<List<Product>>(emptyList()) }
    var shown by remember(query) { mutableStateOf<AdminExhibition?>(null) }
    var loadingMore by remember(query) { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(query, version) {
        if (products.isEmpty()) products = (Load.of { publishedProducts() } as? Load.Ready)?.value.orEmpty()
        page = Load.of { Backend.display.adminExhibitions(query) }
    }

    FilterChips("기획전 상태로 좁히기", displayStatusChips(AdminSection.EXHIBITIONS, params.status))
    ListLoadView(query, page, DisplayText.LOADING_EXHIBITIONS) { listed, loaded ->
        val rows = remember(loaded) { exhibitionRows(loaded.items) }
        val columns = remember { exhibitionColumns() }
        AdminLayout(
            panelTitle = "기획전 만들기",
            panel = { ExhibitionCreateForm(products) { version++ } },
        ) {
            val filter = listed.status
            DsGrid(
                columns,
                rows,
                "id",
                if (filter == null) "기획전이 없습니다" else "${DisplayText.status(filter)} 상태의 기획전이 없습니다",
                label = "기획전 목록",
            ) { action, exhibitionId ->
                val row = loaded.items.firstOrNull { it.exhibitionId == exhibitionId } ?: return@DsGrid
                scope.attempt {
                    if (action == ACTION_SHOW) {
                        shown = Backend.display.adminExhibition(exhibitionId)
                        return@attempt
                    }
                    if (!confirmDisplayAction(action, row.title, row.status)) return@attempt
                    val changed =
                        if (action == DISPLAY_ACTION_PUBLISH) Backend.display.publishExhibition(exhibitionId) else Backend.display.endExhibition(exhibitionId)
                    toast(
                        if (changed.status == DisplayStatus.PUBLISHED) DisplayText.published(changed.title) else DisplayText.ended(changed.title),
                        Tone.Success,
                    )
                    if (shown?.exhibitionId == exhibitionId) shown = changed
                    version++
                }
            }
            val cursor = loaded.nextCursor
            if (cursor != null) {
                Div({ classes("more") }) {
                    Button("더 보기", ButtonVariant.Secondary, icon = "chevron-down", enabled = !loadingMore) {
                        loadingMore = true
                        scope.attempt {
                            try {
                                val next = Backend.display.adminExhibitions(query.copy(cursor = cursor))
                                page = Load.Ready(AdminExhibitionPage(loaded.items + next.items, next.nextCursor))
                            } finally {
                                loadingMore = false
                            }
                        }
                    }
                }
            }
            shown?.let { ExhibitionProducts(it) }
        }
    }
}

private suspend fun publishedProducts(): List<Product> {
    val found = mutableListOf<Product>()
    var cursor: String? = null
    do {
        val page = Backend.api.products(ProductQuery(size = CommerceRules.PAGE_SIZE_MAX, cursor = cursor))
        found += page.items
        cursor = page.nextCursor
    } while (cursor != null)
    return found.sortedBy { it.name }
}
