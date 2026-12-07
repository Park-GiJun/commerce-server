package com.gijun.commerce.client.contract

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ContractTest {
    @Test
    fun publicPathsFollowF001() {
        assertEquals("/api/auth/signup", ApiPaths.SIGNUP)
        assertEquals("/api/auth/login", ApiPaths.LOGIN)
        assertEquals("/api/users/me", ApiPaths.MY_USER)
        assertEquals("/api/products/P0001", ApiPaths.product("P0001"))
        assertEquals("/api/carts/me/lines/P0001", ApiPaths.cartLine("P0001"))
        assertEquals("/api/orders/o-1", ApiPaths.order("o-1"))
        assertEquals("/api/orders/o-1/cancel", ApiPaths.cancelOrder("o-1"))
    }

    @Test
    fun adminPathsStartWithAdminPrefix() {
        assertEquals("/api/admin/categories/C0001", AdminApiPaths.category("C0001"))
        assertEquals("/api/admin/categories/C0001/deactivate", AdminApiPaths.deactivateCategory("C0001"))
        assertEquals("/api/admin/products/P0001/publish", AdminApiPaths.publishProduct("P0001"))
        assertEquals("/api/admin/inventory/P0001", AdminApiPaths.inventory("P0001"))
        assertEquals("/api/admin/inventory/P0001/receipts", AdminApiPaths.receipts("P0001"))
        assertEquals("/api/admin/shipments/s-1/ship", AdminApiPaths.shipShipment("s-1"))
        assertEquals("/api/admin/shipments/s-1/deliver", AdminApiPaths.deliverShipment("s-1"))
    }

    @Test
    fun errorCodeReadsWireNameOnly() {
        assertEquals(ApiErrorCode.CART_LINE_LIMIT, ApiErrorCode.of("CART_LINE_LIMIT"))
        assertNull(ApiErrorCode.of("cart_line_limit"))
        assertNull(ApiErrorCode.of("HTTP_418"))
        assertNull(ApiErrorCode.of(null))
    }

    @Test
    fun wireEnumsReadWireNameOnly() {
        assertEquals(OrderStatus.AWAITING_PAYMENT, OrderStatus.of("AWAITING_PAYMENT"))
        assertEquals(PaymentDeclineReason.CARD_EXPIRED, PaymentDeclineReason.of("CARD_EXPIRED"))
        assertEquals(CancelReason.PAYMENT_EXPIRED, CancelReason.of("PAYMENT_EXPIRED"))
        assertNull(OrderStatus.of("awaiting_payment"))
        assertNull(ShipmentStatus.of(null))
    }

    @Test
    fun productIdIsPFollowedByFourToNineDigits() {
        assertTrue(CommerceRules.isProductId("P0001"))
        assertTrue(CommerceRules.isProductId("P123456789"))
        assertFalse(CommerceRules.isProductId("P001"))
        assertFalse(CommerceRules.isProductId("P1234567890"))
        assertFalse(CommerceRules.isProductId("C0001"))
        assertFalse(CommerceRules.isProductId("p0001"))
        assertFalse(CommerceRules.isProductId(""))
    }

    @Test
    fun categoryIdIsCFollowedByFourToNineDigits() {
        assertTrue(CommerceRules.isCategoryId("C0001"))
        assertFalse(CommerceRules.isCategoryId("P0001"))
        assertFalse(CommerceRules.isCategoryId("C01"))
    }
}
