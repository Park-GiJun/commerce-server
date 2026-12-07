package com.gijun.commerce.client.core

import com.gijun.commerce.client.core.nav.AdminSection
import com.gijun.commerce.client.core.nav.MenuItem
import com.gijun.commerce.client.core.nav.Route
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class RouteTest {
    @Test
    fun parsesKnownPaths() {
        assertEquals(Route.Products, Route.parse("/"))
        assertEquals(Route.Products, Route.parse(""))
        assertEquals(Route.Cart, Route.parse("/cart/"))
        assertEquals(Route.Orders, Route.parse("/orders?status=PAID"))
        assertEquals(Route.Login, Route.parse("/login#top"))
        assertEquals(Route.Admin(AdminSection.CATEGORIES), Route.parse("/admin"))
        assertEquals(Route.Product("P0001"), Route.parse("/products/P0001"))
        assertEquals(Route.Product("P0001"), Route.parse(Route.productUrl("P0001")))
    }

    @Test
    fun unknownPathAndMalformedProductIdAreNotFound() {
        assertEquals(Route.NotFound("/nowhere"), Route.parse("/nowhere"))
        assertEquals(Route.NotFound("/products/abc"), Route.parse("/products/abc"))
        assertEquals(Route.NotFound("/products"), Route.parse("/products/"))
    }

    @Test
    fun memberScreensRequireLogin() {
        assertTrue(Route.Cart.requiresLogin)
        assertTrue(Route.Orders.requiresLogin)
        assertTrue(Route.Admin(AdminSection.PRODUCTS).requiresLogin)
        assertFalse(Route.Products.requiresLogin)
        assertFalse(Route.Product("P0001").requiresLogin)
        assertFalse(Route.Login.requiresLogin)
    }

    @Test
    fun productDetailKeepsProductsMenuActive() {
        assertTrue(MenuItem.PRODUCTS.isActive(Route.Product("P0001")))
        assertFalse(MenuItem.CART.isActive(Route.Product("P0001")))
        assertTrue(MenuItem.ADMIN.isActive(Route.Admin(AdminSection.SHIPMENTS)))
    }
}
