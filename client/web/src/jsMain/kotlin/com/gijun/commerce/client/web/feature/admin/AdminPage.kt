package com.gijun.commerce.client.web.feature.admin

import androidx.compose.runtime.Composable
import com.gijun.commerce.client.core.nav.AdminSection
import com.gijun.commerce.client.core.text.AdminLabelText
import com.gijun.commerce.client.core.text.AdminText
import com.gijun.commerce.client.core.text.DisplayText
import com.gijun.commerce.client.core.text.NavText
import com.gijun.commerce.client.core.text.OverviewText
import com.gijun.commerce.client.web.feature.admin.category.AdminCategoriesSection
import com.gijun.commerce.client.web.feature.admin.exhibition.AdminExhibitionsSection
import com.gijun.commerce.client.web.feature.admin.inventory.AdminInventorySection
import com.gijun.commerce.client.web.feature.admin.overview.AdminOverviewSection
import com.gijun.commerce.client.web.feature.admin.product.AdminProductsSection
import com.gijun.commerce.client.web.feature.admin.promotion.AdminPromotionsSection
import com.gijun.commerce.client.web.feature.admin.shipment.AdminShipmentsSection
import com.gijun.commerce.client.web.ui.AppLink
import com.gijun.commerce.client.web.ui.Icon
import com.gijun.commerce.client.web.ui.PageHeader
import org.jetbrains.compose.web.dom.Nav
import org.jetbrains.compose.web.dom.Span
import org.jetbrains.compose.web.dom.Text

private val AdminSection.iconName: String
    get() =
        when (this) {
            AdminSection.OVERVIEW -> "layout-dashboard"
            AdminSection.CATEGORIES -> "list-tree"
            AdminSection.PRODUCTS -> "package"
            AdminSection.INVENTORY -> "package-check"
            AdminSection.SHIPMENTS -> "truck"
            AdminSection.PROMOTIONS -> "bell"
            AdminSection.EXHIBITIONS -> "gift"
        }

private val AdminSection.sub: String
    get() =
        when (this) {
            AdminSection.OVERVIEW -> OverviewText.SUB
            AdminSection.CATEGORIES -> AdminText.CATEGORIES_SUB
            AdminSection.PRODUCTS -> AdminText.PRODUCTS_SUB
            AdminSection.INVENTORY -> AdminText.INVENTORY_SUB
            AdminSection.SHIPMENTS -> AdminText.SHIPMENTS_SUB
            AdminSection.PROMOTIONS -> DisplayText.ADMIN_PROMOTIONS_SUB
            AdminSection.EXHIBITIONS -> DisplayText.ADMIN_EXHIBITIONS_SUB
        }

@Composable
fun AdminPage(section: AdminSection) {
    PageHeader(NavText.adminTitle(section), section.sub)
    Nav({
        classes("admin-tabs")
        attr("aria-label", AdminLabelText.MENU)
    }) {
        AdminSection.entries.forEach { item ->
            AppLink(item.url, "admin-tab", current = item == section) {
                Icon(item.iconName)
                Span { Text(NavText.label(item)) }
            }
        }
    }
    when (section) {
        AdminSection.OVERVIEW -> AdminOverviewSection()
        AdminSection.CATEGORIES -> AdminCategoriesSection()
        AdminSection.PRODUCTS -> AdminProductsSection()
        AdminSection.INVENTORY -> AdminInventorySection()
        AdminSection.SHIPMENTS -> AdminShipmentsSection()
        AdminSection.PROMOTIONS -> AdminPromotionsSection()
        AdminSection.EXHIBITIONS -> AdminExhibitionsSection()
    }
}
