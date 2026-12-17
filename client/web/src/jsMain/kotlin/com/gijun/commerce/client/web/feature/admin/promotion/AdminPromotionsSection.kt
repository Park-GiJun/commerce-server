package com.gijun.commerce.client.web.feature.admin.promotion

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.gijun.commerce.client.contract.DisplayStatus
import com.gijun.commerce.client.core.model.AdminDisplayQuery
import com.gijun.commerce.client.core.model.AdminPromotion
import com.gijun.commerce.client.core.model.AdminPromotionPage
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
    var version by remember { mutableStateOf(0) }
    var page by remember(query) { mutableStateOf<Load<AdminPromotionPage>>(Load.Loading) }
    var loadingMore by remember(query) { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(query, version) { page = Load.of { Backend.display.adminPromotions(query) } }

    FilterChips("이벤트 상태로 좁히기", displayStatusChips(AdminSection.PROMOTIONS, params.status))
    ListLoadView(query, page, DisplayText.LOADING_PROMOTIONS) { listed, loaded ->
        val rows = remember(loaded) { promotionRows(loaded.items) }
        val columns = remember { promotionColumns() }
        AdminLayout(
            panelTitle = "이벤트 만들기",
            panel = { PromotionCreateForm { version++ } },
        ) {
            val filter = listed.status
            DsGrid(
                columns,
                rows,
                "id",
                if (filter == null) "이벤트가 없습니다" else "${DisplayText.status(filter)} 상태의 이벤트가 없습니다",
                label = "이벤트 목록",
            ) { action, promotionId ->
                val row = loaded.items.firstOrNull { it.promotionId == promotionId } ?: return@DsGrid
                scope.attempt {
                    if (!confirmDisplayAction(action, row.title, row.status)) return@attempt
                    val changed: AdminPromotion =
                        if (action == DISPLAY_ACTION_PUBLISH) Backend.display.publishPromotion(promotionId) else Backend.display.endPromotion(promotionId)
                    toast(
                        if (changed.status == DisplayStatus.PUBLISHED) DisplayText.published(changed.title) else DisplayText.ended(changed.title),
                        Tone.Success,
                    )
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
                                val next = Backend.display.adminPromotions(query.copy(cursor = cursor))
                                page = Load.Ready(AdminPromotionPage(loaded.items + next.items, next.nextCursor))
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
