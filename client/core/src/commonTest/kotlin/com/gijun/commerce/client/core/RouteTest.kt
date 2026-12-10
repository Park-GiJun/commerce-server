package com.gijun.commerce.client.core

import com.gijun.commerce.client.core.nav.AdminSection
import com.gijun.commerce.client.core.nav.MenuItem
import com.gijun.commerce.client.core.nav.Route
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

class RouteTest :
    FunSpec({
        test("아는 경로를 읽는다") {
            Route.parse("/") shouldBe Route.Main
            Route.parse("") shouldBe Route.Main
            Route.parse("/products/") shouldBe Route.Products
            Route.parse("/cart/") shouldBe Route.Cart
            Route.parse("/orders?status=PAID") shouldBe Route.Orders
            Route.parse("/login#top") shouldBe Route.Login
            Route.parse("/admin") shouldBe Route.Admin(AdminSection.CATEGORIES)
            Route.parse("/products/P0001") shouldBe Route.Product("P0001")
            Route.parse(Route.productUrl("P0001")) shouldBe Route.Product("P0001")
        }

        test("모르는 경로와 잘못된 상품 번호는 NotFound 다") {
            Route.parse("/nowhere") shouldBe Route.NotFound("/nowhere")
            Route.parse("/products/abc") shouldBe Route.NotFound("/products/abc")
        }

        test("회원 화면은 로그인이 필요하다") {
            Route.Cart.requiresLogin shouldBe true
            Route.Orders.requiresLogin shouldBe true
            Route.Admin(AdminSection.PRODUCTS).requiresLogin shouldBe true
            Route.Products.requiresLogin shouldBe false
            Route.Product("P0001").requiresLogin shouldBe false
            Route.Login.requiresLogin shouldBe false
        }

        test("상품 상세에서는 상품 메뉴가 켜져 있다") {
            MenuItem.PRODUCTS.isActive(Route.Product("P0001")) shouldBe true
            MenuItem.CART.isActive(Route.Product("P0001")) shouldBe false
            MenuItem.ADMIN.isActive(Route.Admin(AdminSection.SHIPMENTS)) shouldBe true
        }
    })
