package com.gijun.commerce.client.web.feature.admin.exhibition

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.gijun.commerce.client.contract.CommerceRules
import com.gijun.commerce.client.core.model.AdminDisplayQuery
import com.gijun.commerce.client.core.model.AdminExhibition
import com.gijun.commerce.client.core.model.Product
import com.gijun.commerce.client.core.model.ProductQuery
import com.gijun.commerce.client.core.nav.AdminDisplayParams
import com.gijun.commerce.client.core.nav.AdminSection
import com.gijun.commerce.client.core.text.AdminLabelText
import com.gijun.commerce.client.core.text.AdminText
import com.gijun.commerce.client.core.text.DisplayText
import com.gijun.commerce.client.core.text.ShopText
import com.gijun.commerce.client.core.text.UiText
import com.gijun.commerce.client.web.app.Backend
import com.gijun.commerce.client.web.app.Router
import com.gijun.commerce.client.web.feature.admin.AdminLayout
import com.gijun.commerce.client.web.feature.admin.PanelLoad
import com.gijun.commerce.client.web.feature.admin.display.DISPLAY_ACTION_PUBLISH
import com.gijun.commerce.client.web.feature.admin.display.confirmDisplayAction
import com.gijun.commerce.client.web.feature.admin.display.displayActionDone
import com.gijun.commerce.client.web.feature.admin.display.displayStatusChips
import com.gijun.commerce.client.web.feature.common.DisplayUnconnected
import com.gijun.commerce.client.web.ui.CursorPage
import com.gijun.commerce.client.web.ui.DsGrid
import com.gijun.commerce.client.web.ui.FilterChips
import com.gijun.commerce.client.web.ui.ListLoadView
import com.gijun.commerce.client.web.ui.MoreButton
import com.gijun.commerce.client.web.ui.Tone
import com.gijun.commerce.client.web.ui.attempt
import com.gijun.commerce.client.web.ui.focusGridActionSoon
import com.gijun.commerce.client.web.ui.rememberCursorListState
import com.gijun.commerce.client.web.ui.rememberLoad
import com.gijun.commerce.client.web.ui.rememberRetry
import com.gijun.commerce.client.web.ui.toast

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
    val retry = rememberRetry()
    val list = rememberCursorListState<AdminExhibition>(query, retry.turn) { it.exhibitionId }
    val productsRetry = rememberRetry()
    val products = rememberLoad(productsRetry.turn) { publishedProducts() }
    var shown by remember(query) { mutableStateOf<AdminExhibition?>(null) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(query, retry.turn) { list.load { exhibitionPage(query) } }

    fun shows(exhibition: AdminExhibition): Boolean = params.status == null || params.status == exhibition.status

    FilterChips(AdminLabelText.EXHIBITION_FILTER, displayStatusChips(AdminSection.EXHIBITIONS, params.status))
    AdminLayout(
        panelTitle = AdminLabelText.EXHIBITION_CREATE_TITLE,
        panelHint = DisplayText.NO_EDIT_HINT,
        panel = {
            PanelLoad(products, ShopText.LOADING_PRODUCTS, AdminText.PRODUCTS_FAILED, productsRetry::again) { loadedProducts ->
                ExhibitionCreateForm(loadedProducts) { list.put(it, keep = shows(it), addNew = true) }
            }
        },
    ) {
        ListLoadView(query, list.load, DisplayText.LOADING_EXHIBITIONS, onRetry = retry::again) { listed, loaded ->
            val rows = remember(loaded, list.busyKeys) { exhibitionRows(loaded.items, list.busyKeys) }
            val columns = remember { exhibitionColumns() }
            DsGrid(
                columns,
                rows,
                "id",
                AdminText.noExhibitions(listed.status?.let { DisplayText.status(it) }),
                label = AdminLabelText.EXHIBITION_LIST,
                currentKey = shown?.exhibitionId,
                sortable = loaded.nextCursor == null,
            ) { action, exhibitionId ->
                val row = loaded.items.firstOrNull { it.exhibitionId == exhibitionId } ?: return@DsGrid
                scope.attempt {
                    if (action == ACTION_SHOW) {
                        shown = Backend.display.adminExhibition(exhibitionId)
                        return@attempt
                    }
                    if (!confirmDisplayAction(action, row.title, row.status)) return@attempt
                    list.busy(exhibitionId) {
                        val changed =
                            if (action == DISPLAY_ACTION_PUBLISH) Backend.display.publishExhibition(exhibitionId) else Backend.display.endExhibition(exhibitionId)
                        list.put(changed, keep = shows(changed))
                        if (shown?.exhibitionId == exhibitionId) shown = changed
                        toast(displayActionDone(row.status, changed.status, changed.title), Tone.Success)
                    }
                }
            }
            if (loaded.nextCursor != null) {
                MoreButton(UiText.MORE, list.loadingMore) { list.more(scope) { exhibitionPage(query.copy(cursor = it)) } }
            }
        }
        shown?.let { exhibition ->
            ExhibitionProducts(exhibition) {
                shown = null
                scope.focusGridActionSoon(ACTION_SHOW, exhibition.exhibitionId)
            }
        }
    }
}

private suspend fun exhibitionPage(query: AdminDisplayQuery): CursorPage<AdminExhibition> {
    val page = Backend.display.adminExhibitions(query)
    return CursorPage(page.items, page.nextCursor)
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
