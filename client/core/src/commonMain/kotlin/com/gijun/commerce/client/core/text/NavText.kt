package com.gijun.commerce.client.core.text

import com.gijun.commerce.client.core.nav.AdminSection
import com.gijun.commerce.client.core.nav.MenuItem
import com.gijun.commerce.client.core.nav.Route

object NavText {
    const val ADMIN = "관리자"
    const val INVENTORY = "재고"
    const val SHIPMENTS = "배송"

    fun title(route: Route): String =
        when (route) {
            Route.Main -> DisplayText.MAIN
            Route.Products, is Route.Category -> ShopText.PRODUCT
            Route.Rankings -> DisplayText.RANKINGS
            Route.Recommendations -> DisplayText.RECOMMENDATIONS
            Route.Exhibitions -> DisplayText.PROMOTIONS_AND_EXHIBITIONS
            is Route.Exhibition -> DisplayText.EXHIBITION
            is Route.Product -> route.productId
            Route.Cart -> CartText.TITLE
            Route.Checkout -> CheckoutText.TITLE
            Route.Orders -> OrderText.LIST_TITLE
            is Route.Order -> OrderText.DETAIL_TITLE
            Route.Login -> AuthText.LOGIN
            Route.Signup -> AuthText.SIGNUP
            Route.Me -> MeText.TITLE
            Route.Notices, is Route.Notice -> SupportText.NOTICES
            Route.Faq -> SupportText.FAQ
            Route.Support -> SupportText.SUPPORT
            Route.Terms -> PolicyText.TERMS
            Route.Privacy -> PolicyText.PRIVACY
            is Route.Admin -> adminTitle(route.section)
            is Route.NotFound -> ShellText.NOT_FOUND_TITLE
        }

    fun adminTitle(section: AdminSection): String = "$ADMIN · ${label(section)}"

    fun label(item: MenuItem): String =
        when (item) {
            MenuItem.PRODUCTS -> ShopText.PRODUCT
            MenuItem.CART -> CartText.TITLE
            MenuItem.ORDERS -> OrderText.LIST_TITLE
            MenuItem.ADMIN -> ADMIN
        }

    fun label(section: AdminSection): String =
        when (section) {
            AdminSection.OVERVIEW -> OverviewText.TITLE
            AdminSection.CATEGORIES -> ShopText.CATEGORY
            AdminSection.PRODUCTS -> ShopText.PRODUCT
            AdminSection.INVENTORY -> INVENTORY
            AdminSection.SHIPMENTS -> SHIPMENTS
            AdminSection.PROMOTIONS -> DisplayText.PROMOTION
            AdminSection.EXHIBITIONS -> DisplayText.EXHIBITION
        }
}
