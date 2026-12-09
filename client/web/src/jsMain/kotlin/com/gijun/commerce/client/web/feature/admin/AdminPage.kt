package com.gijun.commerce.client.web.feature.admin

import androidx.compose.runtime.Composable
import com.gijun.commerce.client.core.nav.AdminSection
import com.gijun.commerce.client.core.text.DisplayText
import com.gijun.commerce.client.web.feature.admin.category.AdminCategoriesSection
import com.gijun.commerce.client.web.feature.admin.exhibition.AdminExhibitionsSection
import com.gijun.commerce.client.web.feature.admin.inventory.AdminInventorySection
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
            AdminSection.CATEGORIES -> "대 · 중 · 소분류를 만들고, 이름을 바꾸고, 비활성화합니다."
            AdminSection.PRODUCTS -> "소분류에 상품을 등록하고 공개합니다."
            AdminSection.INVENTORY -> "공개한 상품의 재고를 보고 입고합니다."
            AdminSection.SHIPMENTS -> "결제된 주문의 배송을 출고하고 배송 완료로 바꿉니다."
            AdminSection.PROMOTIONS -> DisplayText.ADMIN_PROMOTIONS_SUB
            AdminSection.EXHIBITIONS -> DisplayText.ADMIN_EXHIBITIONS_SUB
        }

@Composable
fun AdminPage(section: AdminSection) {
    PageHeader("관리자 · ${section.label}", section.sub)
    Nav({
        classes("admin-tabs")
        attr("aria-label", "관리자 메뉴")
    }) {
        AdminSection.entries.forEach { item ->
            AppLink(item.url, "admin-tab", current = item == section) {
                Icon(item.iconName)
                Span { Text(item.label) }
            }
        }
    }
    when (section) {
        AdminSection.CATEGORIES -> AdminCategoriesSection()
        AdminSection.PRODUCTS -> AdminProductsSection()
        AdminSection.INVENTORY -> AdminInventorySection()
        AdminSection.SHIPMENTS -> AdminShipmentsSection()
        AdminSection.PROMOTIONS -> AdminPromotionsSection()
        AdminSection.EXHIBITIONS -> AdminExhibitionsSection()
    }
}
