package com.gijun.commerce.client.web.feature.admin.promotion

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import com.gijun.commerce.client.core.model.AdminDisplayQuery
import com.gijun.commerce.client.core.model.AdminPromotion
import com.gijun.commerce.client.core.nav.AdminDisplayParams
import com.gijun.commerce.client.core.nav.AdminSection
import com.gijun.commerce.client.core.text.AdminLabelText
import com.gijun.commerce.client.core.text.AdminText
import com.gijun.commerce.client.core.text.DisplayText
import com.gijun.commerce.client.core.text.UiText
import com.gijun.commerce.client.web.app.Backend
import com.gijun.commerce.client.web.app.Router
import com.gijun.commerce.client.web.feature.admin.AdminLayout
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
import com.gijun.commerce.client.web.ui.rememberCursorListState
import com.gijun.commerce.client.web.ui.rememberRetry
import com.gijun.commerce.client.web.ui.toast

@Composable
fun AdminPromotionsSection() {
    if (!Backend.DISPLAY_ADMIN) {
        DisplayUnconnected(DisplayText.UNCONNECTED_ADMIN_BODY, toProducts = false, title = DisplayText.UNCONNECTED_ADMIN_TITLE)
        return
    }
    DemoAdminPromotionsSection()
}

@Composable
private fun DemoAdminPromotionsSection() {
    val params = AdminDisplayParams.parse(Router.search)
    val query = AdminDisplayQuery(params.status)
    val retry = rememberRetry()
    val list = rememberCursorListState<AdminPromotion>(query, retry.turn) { it.promotionId }
    val scope = rememberCoroutineScope()
    LaunchedEffect(query, retry.turn) { list.load { promotionPage(query) } }

    fun shows(promotion: AdminPromotion): Boolean = params.status == null || params.status == promotion.status

    FilterChips(AdminLabelText.PROMOTION_FILTER, displayStatusChips(AdminSection.PROMOTIONS, params.status))
    AdminLayout(
        panelTitle = AdminLabelText.PROMOTION_CREATE_TITLE,
        panelHint = DisplayText.NO_EDIT_HINT,
        panel = { PromotionCreateForm { list.put(it, keep = shows(it), addNew = true) } },
    ) {
        ListLoadView(query, list.load, DisplayText.LOADING_PROMOTIONS, onRetry = retry::again) { listed, loaded ->
            val rows = remember(loaded, list.busyKeys) { promotionRows(loaded.items, list.busyKeys) }
            val columns = remember { promotionColumns() }
            DsGrid(
                columns,
                rows,
                "id",
                AdminText.noPromotions(listed.status?.let { DisplayText.status(it) }),
                label = AdminLabelText.PROMOTION_LIST,
                sortable = loaded.nextCursor == null,
            ) { action, promotionId ->
                val row = loaded.items.firstOrNull { it.promotionId == promotionId } ?: return@DsGrid
                scope.attempt {
                    if (!confirmDisplayAction(action, row.title, row.status)) return@attempt
                    list.busy(promotionId) {
                        val changed =
                            if (action == DISPLAY_ACTION_PUBLISH) Backend.display.publishPromotion(promotionId) else Backend.display.endPromotion(promotionId)
                        list.put(changed, keep = shows(changed))
                        toast(displayActionDone(row.status, changed.status, changed.title), Tone.Success)
                    }
                }
            }
            if (loaded.nextCursor != null) {
                MoreButton(UiText.MORE, list.loadingMore) { list.more(scope) { promotionPage(query.copy(cursor = it)) } }
            }
        }
    }
}

private suspend fun promotionPage(query: AdminDisplayQuery): CursorPage<AdminPromotion> {
    val page = Backend.display.adminPromotions(query)
    return CursorPage(page.items, page.nextCursor)
}
