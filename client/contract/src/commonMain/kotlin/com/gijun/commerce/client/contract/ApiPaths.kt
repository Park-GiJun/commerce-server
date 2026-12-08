package com.gijun.commerce.client.contract

object ApiPaths {
    const val SIGNUP = "/api/auth/signup"
    const val LOGIN = "/api/auth/login"
    const val MY_USER = "/api/users/me"
    const val PRODUCTS = "/api/products"
    const val CATEGORIES = "/api/categories"
    const val MY_CART = "/api/carts/me"
    const val ORDERS = "/api/orders"
    const val PAYMENTS = "/api/payments"
    const val SHIPMENTS = "/api/shipments"

    fun product(productId: String): String = "$PRODUCTS/$productId"

    fun cartLine(productId: String): String = "$MY_CART/lines/$productId"

    fun order(orderId: String): String = "$ORDERS/$orderId"

    fun cancelOrder(orderId: String): String = order(orderId) + "/cancel"
}

object AdminApiPaths {
    const val CATEGORIES = "/api/admin/categories"
    const val PRODUCTS = "/api/admin/products"
    const val PRODUCT_IMAGES = "$PRODUCTS/images"
    const val PRODUCT_IMAGE_PART = "file"
    private const val INVENTORY = "/api/admin/inventory"
    const val SHIPMENTS = "/api/admin/shipments"

    fun category(categoryId: String): String = "$CATEGORIES/$categoryId"

    fun deactivateCategory(categoryId: String): String = category(categoryId) + "/deactivate"

    fun publishProduct(productId: String): String = "$PRODUCTS/$productId/publish"

    fun inventory(productId: String): String = "$INVENTORY/$productId"

    fun receipts(productId: String): String = inventory(productId) + "/receipts"

    fun shipShipment(shipmentId: String): String = "$SHIPMENTS/$shipmentId/ship"

    fun deliverShipment(shipmentId: String): String = "$SHIPMENTS/$shipmentId/deliver"
}

object ApiQuery {
    const val CATEGORY_ID = "categoryId"
    const val Q = "q"
    const val SORT = "sort"
    const val SIZE = "size"
    const val STATUS = "status"
    const val CURSOR = "cursor"
    const val ORDER_ID = "orderId"
}

object ApiHeaders {
    const val API_VERSION = "X-API-Version"
    const val API_VERSION_DEFAULT = "1"
    const val IDEMPOTENCY_KEY = "Idempotency-Key"
}
