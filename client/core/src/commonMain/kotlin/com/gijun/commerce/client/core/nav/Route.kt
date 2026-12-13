package com.gijun.commerce.client.core.nav

import com.gijun.commerce.client.contract.CommerceRules
import com.gijun.commerce.client.contract.DisplayRules
import com.gijun.commerce.client.contract.UserRole
import com.gijun.commerce.client.core.rule.SupportRules

sealed interface Route {
    data object Main : Route

    data object Products : Route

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

    data object Notices : Route

    data class Notice(
        val noticeId: String,
    ) : Route

    data object Faq : Route

    data object Support : Route

    data class Admin(
        val section: AdminSection,
    ) : Route

    data class NotFound(
        val path: String,
    ) : Route

    val requiresLogin: Boolean get() = this == Cart || this == Checkout || this == Orders || this is Order || this is Admin

    val requiresAdmin: Boolean get() = this is Admin

    val title: String
        get() =
            when (this) {
                Main -> "홈"
                Products -> "상품"
                is Exhibition -> "기획전"
                is Category -> "상품"
                is Product -> productId
                Cart -> "장바구니"
                Checkout -> "주문서"
                Orders -> "주문 내역"
                is Order -> "주문 상세"
                Login -> "로그인"
                Notices, is Notice -> "공지사항"
                Faq -> "자주 묻는 질문"
                Support -> "고객센터"
                is Admin -> "관리자 · " + section.label
                is NotFound -> "없는 화면"
            }

    companion object {
        const val MAIN_URL = "/"
        const val PRODUCTS_URL = "/products"
        const val CART_URL = "/cart"
        const val CHECKOUT_URL = "/checkout"
        const val ORDERS_URL = "/orders"
        const val LOGIN_URL = "/login"
        const val ADMIN_URL = "/admin"
        const val NOTICES_URL = "/notices"
        const val FAQ_URL = "/faq"
        const val SUPPORT_URL = "/support"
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
                clean == CART_URL -> Cart
                clean == CHECKOUT_URL -> Checkout
                clean == ORDERS_URL -> Orders
                clean == LOGIN_URL -> Login
                clean == NOTICES_URL -> Notices
                clean == FAQ_URL -> Faq
                clean == SUPPORT_URL -> Support
                clean == ADMIN_URL -> Admin(AdminSection.DEFAULT)
                AdminSection.ofUrl(clean) != null -> Admin(AdminSection.ofUrl(clean) ?: AdminSection.DEFAULT)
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
    val label: String,
    val url: String,
) {
    PRODUCTS("상품", Route.PRODUCTS_URL),
    CART("장바구니", Route.CART_URL),
    ORDERS("주문 내역", Route.ORDERS_URL),
    ADMIN("관리자", Route.ADMIN_URL),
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
    val label: String,
    val url: String,
) {
    CATEGORIES("분류", Route.ADMIN_URL + "/categories"),
    PRODUCTS("상품", Route.ADMIN_URL + "/products"),
    INVENTORY("재고", Route.ADMIN_URL + "/inventory"),
    SHIPMENTS("배송", Route.ADMIN_URL + "/shipments"),
    PROMOTIONS("이벤트", Route.ADMIN_URL + "/promotions"),
    EXHIBITIONS("기획전", Route.ADMIN_URL + "/exhibitions"),
    ;

    companion object {
        val DEFAULT = CATEGORIES

        fun ofUrl(url: String): AdminSection? = entries.firstOrNull { it.url == url }
    }
}
