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
    fun productListQueryFollowsF001() {
        assertEquals(listOf("q", "sort", "size", "cursor"), listOf(ApiQuery.Q, ApiQuery.SORT, ApiQuery.SIZE, ApiQuery.CURSOR))
        assertEquals(listOf("LATEST", "PRICE_ASC", "PRICE_DESC"), ProductSort.entries.map { it.name })
        assertEquals(ProductSort.LATEST, ProductSort.DEFAULT)
        assertNull(ProductSort.of("POPULAR"))
        assertEquals(20, CommerceRules.PAGE_SIZE_DEFAULT)
        assertTrue(CommerceRules.isPageSize(1) && CommerceRules.isPageSize(50))
        assertFalse(CommerceRules.isPageSize(0) || CommerceRules.isPageSize(51))
        assertTrue(CommerceRules.isSearchQuery("가".repeat(50)))
        assertFalse(CommerceRules.isSearchQuery("") || CommerceRules.isSearchQuery("가".repeat(51)))
    }

    @Test
    fun imageUrlIsAbsoluteUrlOrRootedPathWithoutSpaces() {
        assertTrue(CommerceRules.isImageUrl("https://example.com/a.webp"))
        assertTrue(CommerceRules.isImageUrl("http://example.com/a.webp"))
        assertTrue(CommerceRules.isImageUrl("/images/products/a.webp"))
        assertFalse(CommerceRules.isImageUrl(""))
        assertFalse(CommerceRules.isImageUrl("a.webp"))
        assertFalse(CommerceRules.isImageUrl("ftp://example.com/a.webp"))
        assertFalse(CommerceRules.isImageUrl("/a b.webp"))
        assertFalse(CommerceRules.isImageUrl("/a\nb.webp"))
        assertTrue(CommerceRules.isImageUrl("/" + "a".repeat(2_047)))
        assertFalse(CommerceRules.isImageUrl("/" + "a".repeat(2_048)))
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
    fun orderIdIsUuid() {
        assertTrue(CommerceRules.isOrderId("00000000-0000-4000-8000-000000000001"))
        assertTrue(CommerceRules.isOrderId("9B2F6C1E-3A4D-4E5F-8A9B-0C1D2E3F4A5B"))
        assertFalse(CommerceRules.isOrderId("00000000-0000-4000-8000-00000000000"))
        assertFalse(CommerceRules.isOrderId("00000000000040008000000000000001"))
        assertFalse(CommerceRules.isOrderId("P0001"))
        assertFalse(CommerceRules.isOrderId(""))
    }

    @Test
    fun shippingAddressValuesFollowF001() {
        assertTrue(CommerceRules.isRecipientName("가".repeat(50)))
        assertFalse(CommerceRules.isRecipientName("가".repeat(51)))
        assertFalse(CommerceRules.isRecipientName(""))
        assertTrue(CommerceRules.isAddress("가".repeat(200)))
        assertFalse(CommerceRules.isAddress("가".repeat(201)))
        assertFalse(CommerceRules.isAddress(""))
        assertTrue(CommerceRules.isRecipientPhone("010-0000-0000"))
        assertTrue(CommerceRules.isRecipientPhone("021234567"))
        assertFalse(CommerceRules.isRecipientPhone("02123456"))
        assertFalse(CommerceRules.isRecipientPhone("010-0000-00000"))
        assertFalse(CommerceRules.isRecipientPhone("010 0000 0000"))
        assertFalse(CommerceRules.isRecipientPhone("+82-10-0000-00"))
    }

    @Test
    fun namesDescriptionAndTrackingNoFollowF001() {
        assertTrue(CommerceRules.isCategoryName("가".repeat(30)))
        assertFalse(CommerceRules.isCategoryName("가".repeat(31)))
        assertFalse(CommerceRules.isCategoryName(""))
        assertTrue(CommerceRules.isProductName("가".repeat(100)))
        assertFalse(CommerceRules.isProductName("가".repeat(101)))
        assertFalse(CommerceRules.isProductName(""))
        assertTrue(CommerceRules.isProductDescription(""))
        assertTrue(CommerceRules.isProductDescription("가".repeat(1_000)))
        assertFalse(CommerceRules.isProductDescription("가".repeat(1_001)))
        assertTrue(CommerceRules.isTrackingNo("AB-1234-5678"))
        assertTrue(CommerceRules.isTrackingNo("1".repeat(30)))
        assertFalse(CommerceRules.isTrackingNo("1".repeat(31)))
        assertFalse(CommerceRules.isTrackingNo(""))
        assertFalse(CommerceRules.isTrackingNo("ab-1234"))
        assertFalse(CommerceRules.isTrackingNo("12 34"))
        assertFalse(CommerceRules.isTrackingNo("12_34"))
    }

    @Test
    fun adminListPathsAreUnderAdminPrefix() {
        assertEquals("/api/admin/products", AdminApiPaths.PRODUCTS)
        assertEquals("/api/admin/shipments", AdminApiPaths.SHIPMENTS)
        assertTrue(CommerceRules.isShipmentId("00000000-0000-4000-8000-000000000001"))
        assertFalse(CommerceRules.isShipmentId("P0001"))
    }

    @Test
    fun categoryIdIsCFollowedByFourToNineDigits() {
        assertTrue(CommerceRules.isCategoryId("C0001"))
        assertFalse(CommerceRules.isCategoryId("P0001"))
        assertFalse(CommerceRules.isCategoryId("C01"))
    }
}
