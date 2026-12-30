package com.gijun.commerce.client.core

import com.gijun.commerce.client.core.nav.AdminSection
import com.gijun.commerce.client.core.nav.MenuItem
import com.gijun.commerce.client.core.nav.Route
import com.gijun.commerce.client.core.text.NavText
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

class RouteTest :
    FunSpec({
        test("아는 경로를 읽는다") {
            Route.parse("/") shouldBe Route.Main
            Route.parse("") shouldBe Route.Main
            Route.parse("/products/") shouldBe Route.Products
            Route.parse("/rankings?kind=REALTIME") shouldBe Route.Rankings
            Route.parse("/exhibitions/") shouldBe Route.Exhibitions
            Route.parse("/recommendations") shouldBe Route.Recommendations
            Route.parse("/cart/") shouldBe Route.Cart
            Route.parse("/orders?status=PAID") shouldBe Route.Orders
            Route.parse("/login#top") shouldBe Route.Login
            Route.parse("/signup?next=%2Fcart") shouldBe Route.Signup
            Route.parse("/me/") shouldBe Route.Me
            Route.parse("/terms") shouldBe Route.Terms
            Route.parse("/privacy") shouldBe Route.Privacy
            Route.parse("/admin") shouldBe Route.Admin(AdminSection.OVERVIEW)
            Route.parse("/admin/categories") shouldBe Route.Admin(AdminSection.CATEGORIES)
            Route.parse("/products/P0001") shouldBe Route.Product("P0001")
            Route.parse(Route.productUrl("P0001")) shouldBe Route.Product("P0001")
        }

        test("모르는 경로와 잘못된 상품 번호는 NotFound 다") {
            Route.parse("/nowhere") shouldBe Route.NotFound("/nowhere")
            Route.parse("/products/abc") shouldBe Route.NotFound("/products/abc")
            Route.parse("/exhibitions/abc") shouldBe Route.NotFound("/exhibitions/abc")
        }

        test("회원 화면은 로그인이 필요하다") {
            Route.Cart.requiresLogin shouldBe true
            Route.Orders.requiresLogin shouldBe true
            Route.Me.requiresLogin shouldBe true
            Route.Recommendations.requiresLogin shouldBe true
            Route.Rankings.requiresLogin shouldBe false
            Route.Exhibitions.requiresLogin shouldBe false
            Route.Admin(AdminSection.PRODUCTS).requiresLogin shouldBe true
            Route.Products.requiresLogin shouldBe false
            Route.Product("P0001").requiresLogin shouldBe false
            Route.Login.requiresLogin shouldBe false
            Route.Signup.requiresLogin shouldBe false
            Route.Terms.requiresLogin shouldBe false
            Route.Privacy.requiresLogin shouldBe false
        }

        test("상품 상세에서는 상품 메뉴가 켜져 있다") {
            MenuItem.PRODUCTS.isActive(Route.Product("P0001")) shouldBe true
            MenuItem.CART.isActive(Route.Product("P0001")) shouldBe false
            MenuItem.ADMIN.isActive(Route.Admin(AdminSection.SHIPMENTS)) shouldBe true
        }

        test("화면 제목과 메뉴 이름은 문구 파일에서 나온다") {
            NavText.title(Route.Main) shouldBe "홈"
            NavText.title(Route.Products) shouldBe "상품"
            NavText.title(Route.Category("C0001")) shouldBe "상품"
            NavText.title(Route.Rankings) shouldBe "상품 순위"
            NavText.title(Route.Recommendations) shouldBe "맞춤상품"
            NavText.title(Route.Exhibitions) shouldBe "이벤트 · 기획전"
            NavText.title(Route.Exhibition("E0001")) shouldBe "기획전"
            NavText.title(Route.Product("P0001")) shouldBe "P0001"
            NavText.title(Route.Cart) shouldBe "장바구니"
            NavText.title(Route.Checkout) shouldBe "주문서"
            NavText.title(Route.Orders) shouldBe "주문 내역"
            NavText.title(Route.Order("O0001")) shouldBe "주문 상세"
            NavText.title(Route.Login) shouldBe "로그인"
            NavText.title(Route.Signup) shouldBe "회원 가입"
            NavText.title(Route.Me) shouldBe "내 정보"
            NavText.title(Route.Notices) shouldBe "공지사항"
            NavText.title(Route.Notice("N0001")) shouldBe "공지사항"
            NavText.title(Route.Faq) shouldBe "자주 묻는 질문"
            NavText.title(Route.Support) shouldBe "고객센터"
            NavText.title(Route.Terms) shouldBe "이용약관"
            NavText.title(Route.Privacy) shouldBe "개인정보 안내"
            NavText.title(Route.NotFound("/nowhere")) shouldBe "없는 화면"
            AdminSection.entries.map { NavText.title(Route.Admin(it)) } shouldBe
                listOf("관리자 · 현황", "관리자 · 분류", "관리자 · 상품", "관리자 · 재고", "관리자 · 배송", "관리자 · 이벤트", "관리자 · 기획전")
            MenuItem.entries.map { NavText.label(it) } shouldBe listOf("상품", "장바구니", "주문 내역", "관리자")
        }
    })
