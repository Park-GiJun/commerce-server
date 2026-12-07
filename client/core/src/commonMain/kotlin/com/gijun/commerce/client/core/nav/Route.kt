package com.gijun.commerce.client.core.nav

import com.gijun.commerce.client.contract.CommerceRules

sealed interface Route {
    data object Products : Route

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

    data object Admin : Route

    data class NotFound(
        val path: String,
    ) : Route

    val requiresLogin: Boolean get() = this == Cart || this == Checkout || this == Orders || this is Order || this == Admin

    val title: String
        get() =
            when (this) {
                Products -> "상품"
                is Category -> "상품"
                is Product -> productId
                Cart -> "장바구니"
                Checkout -> "주문서"
                Orders -> "주문 내역"
                is Order -> "주문 상세"
                Login -> "로그인"
                Admin -> "관리자"
                is NotFound -> "없는 화면"
            }

    companion object {
        const val PRODUCTS_URL = "/"
        const val CART_URL = "/cart"
        const val CHECKOUT_URL = "/checkout"
        const val ORDERS_URL = "/orders"
        const val LOGIN_URL = "/login"
        const val ADMIN_URL = "/admin"
        private const val PRODUCT_PREFIX = "/products/"
        private const val CATEGORY_PREFIX = "/categories/"
        private const val ORDER_PREFIX = "/orders/"

        fun parse(path: String): Route {
            val clean = path.substringBefore('?').substringBefore('#').trimEnd('/').ifEmpty { "/" }
            return when {
                clean == PRODUCTS_URL -> Products
                clean == CART_URL -> Cart
                clean == CHECKOUT_URL -> Checkout
                clean == ORDERS_URL -> Orders
                clean == LOGIN_URL -> Login
                clean == ADMIN_URL -> Admin
                clean.startsWith(PRODUCT_PREFIX) && CommerceRules.isProductId(clean.removePrefix(PRODUCT_PREFIX)) ->
                    Product(clean.removePrefix(PRODUCT_PREFIX))
                clean.startsWith(CATEGORY_PREFIX) && CommerceRules.isCategoryId(clean.removePrefix(CATEGORY_PREFIX)) ->
                    Category(clean.removePrefix(CATEGORY_PREFIX))
                clean.startsWith(ORDER_PREFIX) && CommerceRules.isOrderId(clean.removePrefix(ORDER_PREFIX)) ->
                    Order(clean.removePrefix(ORDER_PREFIX))
                else -> NotFound(clean)
            }
        }

        fun productUrl(productId: String): String = PRODUCT_PREFIX + productId

        fun categoryUrl(categoryId: String): String = CATEGORY_PREFIX + categoryId

        fun orderUrl(orderId: String): String = ORDER_PREFIX + orderId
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

    fun isActive(route: Route): Boolean =
        when (this) {
            PRODUCTS -> route == Route.Products || route is Route.Category || route is Route.Product
            CART -> route == Route.Cart || route == Route.Checkout
            ORDERS -> route == Route.Orders || route is Route.Order
            ADMIN -> route == Route.Admin
        }
}
