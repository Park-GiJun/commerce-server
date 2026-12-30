package com.gijun.commerce.client.core.nav

import com.gijun.commerce.client.contract.CommerceRules
import com.gijun.commerce.client.contract.DisplayRules
import com.gijun.commerce.client.contract.UserRole
import com.gijun.commerce.client.core.rule.SupportRules

sealed interface Route {
    data object Main : Route

    data object Products : Route

    data object Rankings : Route

    data object Exhibitions : Route

    data object Recommendations : Route

    data class Exhibition(
        val exhibitionId: String,
    ) : Route

    data class Category(
        val categoryId: String,
    ) : Route

    data class Product(
        val productId: String,
    ) : Route

    data object Cart : Route

    data object Checkout : Route

    data object Orders : Route

    data class Order(
        val orderId: String,
    ) : Route

    data object Login : Route

    data object Signup : Route

    data object Me : Route

    data object Notices : Route

    data class Notice(
        val noticeId: String,
    ) : Route

    data object Faq : Route

    data object Support : Route

    data object Terms : Route

    data object Privacy : Route

    data class Admin(
        val section: AdminSection,
    ) : Route

    data class NotFound(
        val path: String,
    ) : Route

    val requiresLogin: Boolean
        get() = this == Cart || this == Checkout || this == Orders || this is Order || this == Me || this == Recommendations || this is Admin

    val requiresAdmin: Boolean get() = this is Admin

    companion object {
        const val MAIN_URL = "/"
        const val PRODUCTS_URL = "/products"
        const val RANKINGS_URL = "/rankings"
        const val EXHIBITIONS_URL = "/exhibitions"
        const val RECOMMENDATIONS_URL = "/recommendations"
        const val CART_URL = "/cart"
        const val CHECKOUT_URL = "/checkout"
        const val ORDERS_URL = "/orders"
        const val LOGIN_URL = "/login"
        const val SIGNUP_URL = "/signup"
        const val ME_URL = "/me"
        const val ADMIN_URL = "/admin"
        const val NOTICES_URL = "/notices"
        const val FAQ_URL = "/faq"
        const val SUPPORT_URL = "/support"
        const val TERMS_URL = "/terms"
        const val PRIVACY_URL = "/privacy"
        private const val PRODUCT_PREFIX = "/products/"
        private const val CATEGORY_PREFIX = "/categories/"
        private const val ORDER_PREFIX = "/orders/"
        private const val EXHIBITION_PREFIX = "/exhibitions/"
        private const val NOTICE_PREFIX = "/notices/"

        fun parse(path: String): Route {
            val clean = path.substringBefore('?').substringBefore('#').trimEnd('/').ifEmpty { "/" }
            return when {
                clean == MAIN_URL -> Main
                clean == PRODUCTS_URL -> Products
                clean == RANKINGS_URL -> Rankings
                clean == EXHIBITIONS_URL -> Exhibitions
                clean == RECOMMENDATIONS_URL -> Recommendations
                clean == CART_URL -> Cart
                clean == CHECKOUT_URL -> Checkout
                clean == ORDERS_URL -> Orders
                clean == LOGIN_URL -> Login
                clean == SIGNUP_URL -> Signup
                clean == ME_URL -> Me
                clean == NOTICES_URL -> Notices
                clean == FAQ_URL -> Faq
                clean == SUPPORT_URL -> Support
                clean == TERMS_URL -> Terms
                clean == PRIVACY_URL -> Privacy
                AdminSection.ofUrl(clean) != null -> Admin(AdminSection.ofUrl(clean) ?: AdminSection.OVERVIEW)
                clean.startsWith(PRODUCT_PREFIX) && CommerceRules.isProductId(clean.removePrefix(PRODUCT_PREFIX)) ->
                    Product(clean.removePrefix(PRODUCT_PREFIX))
                clean.startsWith(CATEGORY_PREFIX) && CommerceRules.isCategoryId(clean.removePrefix(CATEGORY_PREFIX)) ->
                    Category(clean.removePrefix(CATEGORY_PREFIX))
                clean.startsWith(ORDER_PREFIX) && CommerceRules.isOrderId(clean.removePrefix(ORDER_PREFIX)) ->
                    Order(clean.removePrefix(ORDER_PREFIX))
                clean.startsWith(EXHIBITION_PREFIX) && DisplayRules.isExhibitionId(clean.removePrefix(EXHIBITION_PREFIX)) ->
                    Exhibition(clean.removePrefix(EXHIBITION_PREFIX))
                clean.startsWith(NOTICE_PREFIX) && SupportRules.isNoticeId(clean.removePrefix(NOTICE_PREFIX)) ->
                    Notice(clean.removePrefix(NOTICE_PREFIX))
                else -> NotFound(clean)
            }
        }

        fun productUrl(productId: String): String = PRODUCT_PREFIX + productId

        fun categoryUrl(categoryId: String): String = CATEGORY_PREFIX + categoryId

        fun orderUrl(orderId: String): String = ORDER_PREFIX + orderId

        fun exhibitionUrl(exhibitionId: String): String = EXHIBITION_PREFIX + exhibitionId

        fun noticeUrl(noticeId: String): String = NOTICE_PREFIX + noticeId
    }
}

enum class MenuItem(
    val url: String,
) {
    PRODUCTS(Route.PRODUCTS_URL),
    CART(Route.CART_URL),
    ORDERS(Route.ORDERS_URL),
    ADMIN(Route.ADMIN_URL),
    ;

    fun isVisibleTo(role: UserRole?): Boolean = this != ADMIN || role == UserRole.ADMIN

    fun isActive(route: Route): Boolean =
        when (this) {
            PRODUCTS -> route == Route.Products || route is Route.Category || route is Route.Product
            CART -> route == Route.Cart || route == Route.Checkout
            ORDERS -> route == Route.Orders || route is Route.Order
            ADMIN -> route is Route.Admin
        }
}

enum class AdminSection(
    val url: String,
) {
    OVERVIEW(Route.ADMIN_URL),
    CATEGORIES(Route.ADMIN_URL + "/categories"),
    PRODUCTS(Route.ADMIN_URL + "/products"),
    INVENTORY(Route.ADMIN_URL + "/inventory"),
    SHIPMENTS(Route.ADMIN_URL + "/shipments"),
    PROMOTIONS(Route.ADMIN_URL + "/promotions"),
    EXHIBITIONS(Route.ADMIN_URL + "/exhibitions"),
    ;

    companion object {
        fun ofUrl(url: String): AdminSection? = entries.firstOrNull { it.url == url }
    }
}
