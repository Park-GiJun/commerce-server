package com.gijun.commerce.client.core

import com.gijun.commerce.client.contract.CategoryStatus
import com.gijun.commerce.client.contract.CommerceRules
import com.gijun.commerce.client.contract.ProductStatus
import com.gijun.commerce.client.contract.ShipmentStatus
import com.gijun.commerce.client.contract.UserRole
import com.gijun.commerce.client.core.api.ApiException
import com.gijun.commerce.client.core.model.Category
import com.gijun.commerce.client.core.model.CategoryTree
import com.gijun.commerce.client.core.nav.AdminProductParams
import com.gijun.commerce.client.core.nav.AdminSection
import com.gijun.commerce.client.core.nav.AdminShipmentParams
import com.gijun.commerce.client.core.nav.MenuItem
import com.gijun.commerce.client.core.nav.Route
import com.gijun.commerce.client.core.rule.CategoryRules
import com.gijun.commerce.client.core.rule.ProductField
import com.gijun.commerce.client.core.rule.ProductForm
import com.gijun.commerce.client.core.rule.ProductRules
import com.gijun.commerce.client.core.rule.ShipmentRules
import com.gijun.commerce.client.core.rule.StockRules
import com.gijun.commerce.client.core.text.AdminLabelText
import com.gijun.commerce.client.core.text.AdminText
import com.gijun.commerce.client.core.text.ErrorText
import com.gijun.commerce.client.core.text.NavText
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.kotest.matchers.string.shouldContain

class AdminTest :
    FunSpec({
        val leaf = Category("C0003", "사과 · 배", 3, parentId = "C0002")
        val closedLeaf = Category("C0004", "감귤", 3, parentId = "C0002", status = CategoryStatus.INACTIVE)
        val middle = Category("C0002", "과일", 2, listOf(leaf, closedLeaf), "C0001")
        val tree = listOf(Category("C0001", "식품", 1, listOf(middle)))

        test("관리자 섹션마다 주소가 따로 있다") {
            AdminSection.entries.forEach { section -> Route.parse(section.url) shouldBe Route.Admin(section) }
            Route.parse("/admin/") shouldBe Route.Admin(AdminSection.CATEGORIES)
            Route.parse("/admin/shipments?status=READY") shouldBe Route.Admin(AdminSection.SHIPMENTS)
            Route.parse("/admin/nowhere") shouldBe Route.NotFound("/admin/nowhere")
            Route.Admin(AdminSection.INVENTORY).requiresAdmin shouldBe true
            Route.Orders.requiresAdmin shouldBe false
            AdminSection.entries.map { NavText.label(it) }.toSet().size shouldBe AdminSection.entries.size
        }

        test("관리자 메뉴는 관리자에게만 보인다") {
            MenuItem.ADMIN.isVisibleTo(UserRole.ADMIN) shouldBe true
            MenuItem.ADMIN.isVisibleTo(UserRole.USER) shouldBe false
            MenuItem.ADMIN.isVisibleTo(null) shouldBe false
            MenuItem.entries.filter { it != MenuItem.ADMIN }.forEach { it.isVisibleTo(null) shouldBe true }
            ErrorText.of(ApiException.ofStatus(ApiException.FORBIDDEN)) shouldBe "관리자만 할 수 있습니다"
        }

        test("관리자 목록의 필터는 주소에 담긴다") {
            AdminProductParams().toUrl() shouldBe AdminSection.PRODUCTS.url
            AdminProductParams.parse("?status=DRAFT") shouldBe AdminProductParams(ProductStatus.DRAFT)
            AdminProductParams(ProductStatus.DRAFT).toUrl() shouldBe "/admin/products?status=DRAFT"
            AdminProductParams.parse("?status=READY").status shouldBe null
            AdminShipmentParams.parse("?status=READY") shouldBe AdminShipmentParams(ShipmentStatus.READY)
            AdminShipmentParams(ShipmentStatus.SHIPPED).toUrl() shouldBe "/admin/shipments?status=SHIPPED"
            AdminShipmentParams.parse("").status shouldBe null
        }

        test("분류에 할 수 있는 일은 상태와 깊이가 정한다") {
            CategoryRules.canAddChild(tree.first()) shouldBe true
            CategoryRules.canAddChild(middle) shouldBe true
            CategoryRules.canAddChild(leaf) shouldBe false
            CategoryRules.canAddChild(middle.copy(status = CategoryStatus.INACTIVE)) shouldBe false
            CategoryRules.canRename(leaf) shouldBe true
            CategoryRules.canRename(closedLeaf) shouldBe false
            CategoryRules.canDeactivate(leaf) shouldBe true
            CategoryRules.canDeactivate(closedLeaf) shouldBe false
        }

        test("분류 나무는 순서대로 펴지고 활성 소분류만 고를 수 있다") {
            CategoryTree.flatten(tree).map { it.categoryId } shouldBe listOf("C0001", "C0002", "C0003", "C0004")
            CategoryTree.activeLeaves(tree) shouldBe listOf(leaf)
            CategoryTree.pathName(tree, "C0003") shouldBe "식품 > 과일 > 사과 · 배"
            CategoryTree.pathName(tree, "C9999") shouldBe ""
            (1..3).map { AdminText.depth(it) } shouldBe listOf("대분류", "중분류", "소분류")
            AdminText.childDepth(null) shouldBe "대분류"
            AdminText.childDepth(2) shouldBe "소분류"
        }

        test("분류 나무는 비활성까지 넣어 아래의 수를 센다") {
            val root = tree.first()
            CategoryTree.countBelow(root, 2) shouldBe 1
            CategoryTree.countBelow(root, 3) shouldBe 2
            CategoryTree.countBelow(middle, 3) shouldBe 2
            CategoryTree.countBelow(leaf, 3) shouldBe 0
            AdminText.childCounts(1, 2) shouldBe "중분류 1 · 소분류 2"
            AdminText.noChildren(2) shouldBe "소분류가 없습니다"
            AdminText.addChildTo("과일", 2) shouldBe "\"과일\"에 소분류 만들기"
            AdminText.actionOn("과일", AdminText.CATEGORY_RENAME) shouldBe "\"과일\" 이름 변경"
        }

        test("빈 표의 문구는 좁힌 상태가 있으면 그 상태를 적는다") {
            AdminText.noProducts(null) shouldBe "상품이 없습니다"
            AdminText.noProducts("공개 전") shouldBe "공개 전 상태의 상품이 없습니다"
            AdminText.noShipments("배송 중") shouldBe "배송 중 상태의 배송이 없습니다"
            AdminText.noPromotions("초안") shouldBe "초안 상태의 이벤트가 없습니다"
            AdminText.noExhibitions(null) shouldBe "기획전이 없습니다"
        }

        test("출고와 배송 완료의 확인 문구는 받는 사람과 송장 번호를 되읽는다") {
            AdminText.shipConfirm("김탁트", "TK-1") shouldBe "김탁트 님의 배송을 송장 번호 TK-1로 출고할까요? ${AdminText.SHIP_WARNING}"
            AdminText.deliverConfirm("김탁트") shouldBe "김탁트 님의 배송을 배송 완료로 바꿀까요? ${AdminText.DELIVER_WARNING}"
            AdminText.actionOn(AdminText.shipmentOf("김탁트"), AdminText.SHIP) shouldBe "\"김탁트 님의 배송\" 출고"
        }

        test("상품 폼은 소분류 · 이름 · 0보다 큰 가격 · 올바른 이미지 주소가 있어야 한다") {
            val good = ProductForm("C0003", " 홍옥 사과 ", "", "12000", "")
            ProductRules.problems(good).isEmpty() shouldBe true
            good.priceValue shouldBe 12_000L
            good.imageUrlValue shouldBe null
            good.copy(imageUrl = " /a.webp ").imageUrlValue shouldBe "/a.webp"
            ProductRules.problems(ProductForm("", " ", "가".repeat(1_001), "0", "a.webp")) shouldBe ProductField.entries.toSet()
            ProductRules.problems(good.copy(name = "가".repeat(100), description = "가".repeat(1_000))).isEmpty() shouldBe true
            ProductRules.problems(good.copy(name = "가".repeat(101))) shouldBe setOf(ProductField.NAME)
            CategoryRules.name(" 키보드 ") shouldBe "키보드"
            CategoryRules.name("가".repeat(30)) shouldBe "가".repeat(30)
            CategoryRules.name("가".repeat(31)) shouldBe null
            CategoryRules.name("  ") shouldBe null
            listOf("", "abc", "-1", "0", "1.5", "99999999999999999999").forEach {
                withClue(it) { ProductRules.problems(good.copy(price = it)) shouldBe setOf(ProductField.PRICE) }
            }
            ProductRules.problems(good.copy(imageUrl = "/a b.webp")) shouldBe setOf(ProductField.IMAGE_URL)
            ProductField.entries.map { AdminText.problem(it) }.toSet().size shouldBe ProductField.entries.size
        }

        test("이미지 올리기 안내의 크기는 판매 규칙의 값이다") {
            CommerceRules.IMAGE_FILE_MAX_BYTES shouldBe 2 * 1_048_576
            AdminText.imageFileHint shouldContain "2MiB까지"
        }

        test("관리자 라벨은 끼우는 이름과 수를 그대로 싣는다") {
            NavText.adminTitle(AdminSection.PRODUCTS) shouldBe "관리자 · 상품"
            AdminLabelText.createDepth(AdminText.childDepth(null)) shouldBe "대분류 만들기"
            AdminLabelText.createsDepth(AdminText.childDepth(2)) shouldBe "소분류을(를) 만듭니다"
            AdminLabelText.newNameOf("C0001", AdminText.depth(1)) shouldBe "C0001 · 대분류의 새 이름"
            AdminLabelText.count(1_234L) shouldBe "1,234개"
            AdminLabelText.leaf shouldBe AdminText.depth(3)
            AdminLabelText.productsOf("봄 맞이", "상품 3개") shouldBe "\"봄 맞이\"의 상품 3개"
            listOf(AdminLabelText.moveUp("키보드"), AdminLabelText.moveDown("키보드"), AdminLabelText.remove("키보드")).toSet().size shouldBe 3
        }

        test("DRAFT 만 공개할 수 있고 상태마다 문구가 따로 있다") {
            ProductRules.canPublish(ProductStatus.DRAFT) shouldBe true
            ProductRules.canPublish(ProductStatus.PUBLISHED) shouldBe false
            AdminText.status(ProductStatus.PUBLISHED) shouldNotBe AdminText.status(ProductStatus.DRAFT)
            AdminText.status(CategoryStatus.INACTIVE) shouldNotBe AdminText.status(CategoryStatus.ACTIVE)
        }

        test("입고 수량은 0보다 큰 숫자다") {
            StockRules.receiptQuantity(" 10 ") shouldBe 10L
            listOf("", "0", "-3", "1.5", "열 개").forEach { withClue(it) { StockRules.receiptQuantity(it) shouldBe null } }
        }

        test("배송은 READY 에서 출고하고 SHIPPED 에서 배송 완료한다") {
            ShipmentStatus.entries.map { ShipmentRules.canShip(it) } shouldBe listOf(true, false, false)
            ShipmentStatus.entries.map { ShipmentRules.canDeliver(it) } shouldBe listOf(false, true, false)
            ShipmentRules.trackingNo(" 1234-5678 ") shouldBe "1234-5678"
            ShipmentRules.trackingNo("  ") shouldBe null
            ShipmentRules.trackingNo("ab-1234") shouldBe null
            ShipmentRules.trackingNo("1234 5678") shouldBe null
            ShipmentRules.trackingNo("A".repeat(30)) shouldBe "A".repeat(30)
            ShipmentRules.trackingNo("A".repeat(31)) shouldBe null
        }
    })
