package com.gijun.commerce.client.web.feature.admin.overview

import androidx.compose.runtime.Composable
import com.gijun.commerce.client.contract.DisplayStatus
import com.gijun.commerce.client.contract.ProductStatus
import com.gijun.commerce.client.contract.ShipmentStatus
import com.gijun.commerce.client.core.nav.AdminDisplayParams
import com.gijun.commerce.client.core.nav.AdminProductParams
import com.gijun.commerce.client.core.nav.AdminSection
import com.gijun.commerce.client.core.nav.AdminShipmentParams
import com.gijun.commerce.client.core.text.AdminText
import com.gijun.commerce.client.core.text.DisplayText
import com.gijun.commerce.client.core.text.OverviewText
import com.gijun.commerce.client.core.text.UiText
import com.gijun.commerce.client.web.app.Backend
import com.gijun.commerce.client.web.feature.common.DisplayUnconnected
import org.jetbrains.compose.web.dom.Div

private val SHIPMENTS =
    OverviewItem(
        title = OverviewText.READY_SHIPMENTS,
        icon = "truck",
        url = AdminShipmentParams(ShipmentStatus.READY).toUrl(),
        unit = UiText.UNIT_CASE,
        none = OverviewText.NOTHING_TO_SHIP,
        name = { AdminText.shipmentOf(it.shippingAddress.recipientName) },
        load = ::readyShipments,
    )

private val DRAFTS =
    OverviewItem(
        title = OverviewText.DRAFT_PRODUCTS,
        icon = "package",
        url = AdminProductParams(ProductStatus.DRAFT).toUrl(),
        unit = UiText.UNIT_ITEM,
        none = OverviewText.NO_DRAFTS,
        name = { it.name },
        load = ::draftProducts,
    )

private val SOLD_OUT =
    OverviewItem(
        title = OverviewText.SOLD_OUT_PRODUCTS,
        icon = "package-check",
        url = AdminSection.INVENTORY.url,
        unit = UiText.UNIT_ITEM,
        none = OverviewText.ALL_IN_STOCK,
        name = { it.name },
        load = ::soldOutProducts,
    )

private val PROMOTIONS =
    OverviewItem(
        title = OverviewText.VISIBLE_PROMOTIONS,
        icon = "bell",
        url = AdminDisplayParams(DisplayStatus.PUBLISHED).toUrl(AdminSection.PROMOTIONS),
        unit = UiText.UNIT_CASE,
        none = OverviewText.NO_VISIBLE_PROMOTION,
        name = { it.title },
        load = ::visiblePromotions,
    )

private val EXHIBITIONS =
    OverviewItem(
        title = OverviewText.VISIBLE_EXHIBITIONS,
        icon = "gift",
        url = AdminDisplayParams(DisplayStatus.PUBLISHED).toUrl(AdminSection.EXHIBITIONS),
        unit = UiText.UNIT_CASE,
        none = OverviewText.NO_VISIBLE_EXHIBITION,
        name = { it.title },
        load = ::visibleExhibitions,
    )

@Composable
fun AdminOverviewSection() {
    Div({ classes("overview-grid") }) {
        OverviewCard(SHIPMENTS)
        OverviewCard(DRAFTS)
        OverviewCard(SOLD_OUT)
        if (Backend.DISPLAY_ADMIN) {
            OverviewCard(PROMOTIONS)
            OverviewCard(EXHIBITIONS)
        }
    }
    if (!Backend.DISPLAY_ADMIN) {
        DisplayUnconnected(DisplayText.UNCONNECTED_ADMIN_BODY, toProducts = false, title = DisplayText.UNCONNECTED_ADMIN_TITLE)
    }
}
