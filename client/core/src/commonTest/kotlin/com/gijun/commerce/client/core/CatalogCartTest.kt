package com.gijun.commerce.client.core

import com.gijun.commerce.client.contract.ProductSort
import com.gijun.commerce.client.core.model.Category
import com.gijun.commerce.client.core.model.CategoryTree
import com.gijun.commerce.client.core.nav.ListParams
import com.gijun.commerce.client.core.nav.MenuItem
import com.gijun.commerce.client.core.nav.Route
import com.gijun.commerce.client.core.rule.CartRules
import com.gijun.commerce.client.core.rule.OrderAmounts
import com.gijun.commerce.client.core.text.ProductSortText
import com.gijun.commerce.client.core.text.SalesText
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

class CatalogCartTest :
    FunSpec({
        val apple = Category("C0003", "사과 · 배", 3)
        val citrus = Category("C0004", "감귤", 3)
        val fruit = Category("C0002", "과일", 2, listOf(apple, citrus))
        val drink = Category("C0005", "음료", 2)
        val food = Category("C0001", "식품", 1, listOf(fruit, drink))
        val living = Category("C0008", "생활", 1)
        val tree = listOf(food, living)

        test("경로는 대분류에서 찾는 분류까지 내려간다") {
            CategoryTree.path(tree, "C0001") shouldBe listOf(food)
            CategoryTree.path(tree, "C0004") shouldBe listOf(food, fruit, citrus)
            CategoryTree.path(tree, "C9999") shouldBe emptyList()
            CategoryTree.path(emptyList(), "C0001") shouldBe emptyList()
        }

        test("좁히기는 하위 분류를 보여 주고 소분류에서는 형제 분류를 보여 준다") {
            CategoryTree.narrowing(tree, emptyList()) shouldBe tree
            CategoryTree.narrowing(tree, listOf(food)) shouldBe listOf(fruit, drink)
            CategoryTree.narrowing(tree, listOf(food, fruit)) shouldBe listOf(apple, citrus)
            CategoryTree.narrowing(tree, listOf(food, fruit, citrus)) shouldBe listOf(apple, citrus)
            CategoryTree.narrowing(tree, listOf(living)) shouldBe tree
        }

        test("분류 주소를 읽고 상품 메뉴를 켠 채로 둔다") {
            Route.parse("/categories/C0004") shouldBe Route.Category("C0004")
            Route.parse(Route.categoryUrl("C0004")) shouldBe Route.Category("C0004")
            Route.parse("/categories/P0001") shouldBe Route.NotFound("/categories/P0001")
            Route.parse("/categories/") shouldBe Route.NotFound("/categories")
            Route.Category("C0004").requiresLogin shouldBe false
            MenuItem.PRODUCTS.isActive(Route.Category("C0004")) shouldBe true
        }

        test("목록의 조건은 주소로 갔다가 그대로 돌아온다") {
            ListParams().toSearch() shouldBe ""
            ListParams.of(" 키보드 ").toSearch() shouldBe "?q=%ED%82%A4%EB%B3%B4%EB%93%9C"
            ListParams(sort = ProductSort.PRICE_ASC).toSearch() shouldBe "?sort=PRICE_ASC"
            val both = ListParams.of("사과 & 배 100%", ProductSort.PRICE_DESC)
            ListParams.parse(both.toSearch()) shouldBe both
            ListParams.parse("?q=%EB%AC%B4%EC%84%A0+%EB%A7%88%EC%9A%B0%EC%8A%A4") shouldBe ListParams.of("무선 마우스")
            ListParams.parse("") shouldBe ListParams()
            ListParams.parse("?q=%20&sort=popular&x") shouldBe ListParams()
            ListParams.parse("?q=100%").q shouldBe "100%"
            ListParams.of("가".repeat(80)).q?.length shouldBe 50
            ProductSort.entries.map { ProductSortText.of(it) } shouldBe listOf("최신순", "낮은 가격순", "높은 가격순")
        }

        test("장바구니에 담으면 있던 수량에 더하고 99개에서 멈춘다") {
            CartRules.quantityAfterAdd(0, 3) shouldBe 3
            CartRules.quantityAfterAdd(2, 3) shouldBe 5
            CartRules.quantityAfterAdd(98, 1) shouldBe 99
            CartRules.quantityAfterAdd(98, 5) shouldBe 99
            CartRules.quantityAfterAdd(99, 99) shouldBe 99
            shouldThrow<IllegalArgumentException> { CartRules.quantityAfterAdd(0, 0) }
            shouldThrow<IllegalArgumentException> { CartRules.quantityAfterAdd(0, 100) }
            shouldThrow<IllegalArgumentException> { CartRules.quantityAfterAdd(-1, 1) }
        }

        test("무료 배송까지 남은 금액은 0 아래로 내려가지 않는다") {
            OrderAmounts.untilFreeShipping(0) shouldBe 50_000
            OrderAmounts.untilFreeShipping(49_999) shouldBe 1
            OrderAmounts.untilFreeShipping(50_000) shouldBe 0
            OrderAmounts.untilFreeShipping(198_000) shouldBe 0
        }

        test("판매 규칙 문구는 계약의 값으로 쓴다") {
            SalesText.shippingFee(49_999) shouldBe "배송비 3,000원"
            SalesText.shippingFee(50_000) shouldBe SalesText.FREE_SHIPPING
            SalesText.untilFreeShipping(44_900) shouldBe "5,100원을 더 담으면 배송비가 없습니다"
            SalesText.untilFreeShipping(50_000) shouldBe "배송비가 없는 주문입니다"
            SalesText.lineCount(3) shouldBe "3 / 20줄"
            SalesText.cartLimits shouldBe "상품당 한 줄, 수량 1~99개, 20줄까지 담습니다"
            SalesText.shippingRule shouldBe "주문 상품 금액이 50,000원 이상이면 배송비가 없고, 아니면 3,000원입니다"
            SalesText.added(4, capped = false) shouldBe "장바구니에 담았습니다. 이 상품은 지금 4개입니다"
            SalesText.added(99, capped = true) shouldBe "한 상품은 99개까지 담을 수 있어 99개로 맞췄습니다"
        }
    })
