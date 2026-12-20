package com.gijun.commerce.client.contract

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe


class ContractTest :
    FunSpec({
        test("공개 경로는 F001 을 따른다") {
            ApiPaths.SIGNUP shouldBe "/api/auth/signup"
            ApiPaths.LOGIN shouldBe "/api/auth/login"
            ApiPaths.MY_USER shouldBe "/api/users/me"
            ApiPaths.product("P0001") shouldBe "/api/products/P0001"
            ApiPaths.cartLine("P0001") shouldBe "/api/carts/me/lines/P0001"
            ApiPaths.order("o-1") shouldBe "/api/orders/o-1"
            ApiPaths.cancelOrder("o-1") shouldBe "/api/orders/o-1/cancel"
        }

        test("관리자 경로는 /api/admin 으로 시작한다") {
            AdminApiPaths.category("C0001") shouldBe "/api/admin/categories/C0001"
            AdminApiPaths.deactivateCategory("C0001") shouldBe "/api/admin/categories/C0001/deactivate"
            AdminApiPaths.publishProduct("P0001") shouldBe "/api/admin/products/P0001/publish"
            AdminApiPaths.inventory("P0001") shouldBe "/api/admin/inventory/P0001"
            AdminApiPaths.receipts("P0001") shouldBe "/api/admin/inventory/P0001/receipts"
            AdminApiPaths.shipShipment("s-1") shouldBe "/api/admin/shipments/s-1/ship"
            AdminApiPaths.deliverShipment("s-1") shouldBe "/api/admin/shipments/s-1/deliver"
        }

        test("에러코드는 전송 이름 그대로일 때만 읽는다") {
            ApiErrorCode.of("CART_LINE_LIMIT") shouldBe ApiErrorCode.CART_LINE_LIMIT
            ApiErrorCode.of("LOGIN_FAILED") shouldBe ApiErrorCode.LOGIN_FAILED
            ApiErrorCode.of("USER_NOT_FOUND") shouldBe ApiErrorCode.USER_NOT_FOUND
            ApiErrorCode.of("EMAIL_DUPLICATED") shouldBe ApiErrorCode.EMAIL_DUPLICATED
            ApiErrorCode.of("cart_line_limit") shouldBe null
            ApiErrorCode.of("HTTP_418") shouldBe null
            ApiErrorCode.of(null) shouldBe null
        }

        test("전송 enum 은 전송 이름 그대로일 때만 읽는다") {
            OrderStatus.of("AWAITING_PAYMENT") shouldBe OrderStatus.AWAITING_PAYMENT
            PaymentDeclineReason.of("CARD_EXPIRED") shouldBe PaymentDeclineReason.CARD_EXPIRED
            CancelReason.of("PAYMENT_EXPIRED") shouldBe CancelReason.PAYMENT_EXPIRED
            OrderStatus.of("awaiting_payment") shouldBe null
            ShipmentStatus.of(null) shouldBe null
        }

        test("상품 목록의 쿼리는 F001 을 따른다") {
            listOf(ApiQuery.Q, ApiQuery.SORT, ApiQuery.SIZE, ApiQuery.CURSOR) shouldBe listOf("q", "sort", "size", "cursor")
            ProductSort.entries.map { it.name } shouldBe listOf("LATEST", "PRICE_ASC", "PRICE_DESC")
            ProductSort.DEFAULT shouldBe ProductSort.LATEST
            ProductSort.of("POPULAR") shouldBe null
            CommerceRules.PAGE_SIZE_DEFAULT shouldBe 20
            (CommerceRules.isPageSize(1) && CommerceRules.isPageSize(50)) shouldBe true
            (CommerceRules.isPageSize(0) || CommerceRules.isPageSize(51)) shouldBe false
            CommerceRules.isSearchQuery("가".repeat(50)) shouldBe true
            (CommerceRules.isSearchQuery("") || CommerceRules.isSearchQuery("가".repeat(51))) shouldBe false
        }

        test("이미지 주소는 공백 없는 절대 URL 이거나 / 로 시작하는 경로다") {
            CommerceRules.isImageUrl("https://example.com/a.webp") shouldBe true
            CommerceRules.isImageUrl("http://example.com/a.webp") shouldBe true
            CommerceRules.isImageUrl("/images/products/a.webp") shouldBe true
            CommerceRules.isImageUrl("") shouldBe false
            CommerceRules.isImageUrl("a.webp") shouldBe false
            CommerceRules.isImageUrl("ftp://example.com/a.webp") shouldBe false
            CommerceRules.isImageUrl("/a b.webp") shouldBe false
            CommerceRules.isImageUrl("/a\nb.webp") shouldBe false
            CommerceRules.isImageUrl("/" + "a".repeat(2_047)) shouldBe true
            CommerceRules.isImageUrl("/" + "a".repeat(2_048)) shouldBe false
        }

        test("상품 번호는 P 와 숫자 4~9자리다") {
            CommerceRules.isProductId("P0001") shouldBe true
            CommerceRules.isProductId("P123456789") shouldBe true
            CommerceRules.isProductId("P001") shouldBe false
            CommerceRules.isProductId("P1234567890") shouldBe false
            CommerceRules.isProductId("C0001") shouldBe false
            CommerceRules.isProductId("p0001") shouldBe false
            CommerceRules.isProductId("") shouldBe false
        }

        test("주문 번호는 UUID 다") {
            CommerceRules.isOrderId("00000000-0000-4000-8000-000000000001") shouldBe true
            CommerceRules.isOrderId("9B2F6C1E-3A4D-4E5F-8A9B-0C1D2E3F4A5B") shouldBe true
            CommerceRules.isOrderId("00000000-0000-4000-8000-00000000000") shouldBe false
            CommerceRules.isOrderId("00000000000040008000000000000001") shouldBe false
            CommerceRules.isOrderId("P0001") shouldBe false
            CommerceRules.isOrderId("") shouldBe false
        }

        test("배송지의 값은 F001 을 따른다") {
            CommerceRules.isRecipientName("가".repeat(50)) shouldBe true
            CommerceRules.isRecipientName("가".repeat(51)) shouldBe false
            CommerceRules.isRecipientName("") shouldBe false
            CommerceRules.isAddress("가".repeat(200)) shouldBe true
            CommerceRules.isAddress("가".repeat(201)) shouldBe false
            CommerceRules.isAddress("") shouldBe false
            CommerceRules.isRecipientPhone("010-0000-0000") shouldBe true
            CommerceRules.isRecipientPhone("021234567") shouldBe true
            CommerceRules.isRecipientPhone("02123456") shouldBe false
            CommerceRules.isRecipientPhone("010-0000-00000") shouldBe false
            CommerceRules.isRecipientPhone("010 0000 0000") shouldBe false
            CommerceRules.isRecipientPhone("+82-10-0000-00") shouldBe false
        }

        test("이름 · 설명 · 송장 번호는 F001 을 따른다") {
            CommerceRules.isCategoryName("가".repeat(30)) shouldBe true
            CommerceRules.isCategoryName("가".repeat(31)) shouldBe false
            CommerceRules.isCategoryName("") shouldBe false
            CommerceRules.isProductName("가".repeat(100)) shouldBe true
            CommerceRules.isProductName("가".repeat(101)) shouldBe false
            CommerceRules.isProductName("") shouldBe false
            CommerceRules.isProductDescription("") shouldBe true
            CommerceRules.isProductDescription("가".repeat(1_000)) shouldBe true
            CommerceRules.isProductDescription("가".repeat(1_001)) shouldBe false
            CommerceRules.isTrackingNo("AB-1234-5678") shouldBe true
            CommerceRules.isTrackingNo("1".repeat(30)) shouldBe true
            CommerceRules.isTrackingNo("1".repeat(31)) shouldBe false
            CommerceRules.isTrackingNo("") shouldBe false
            CommerceRules.isTrackingNo("ab-1234") shouldBe false
            CommerceRules.isTrackingNo("12 34") shouldBe false
            CommerceRules.isTrackingNo("12_34") shouldBe false
        }

        test("관리자 목록 경로는 /api/admin 아래에 있다") {
            AdminApiPaths.PRODUCTS shouldBe "/api/admin/products"
            AdminApiPaths.SHIPMENTS shouldBe "/api/admin/shipments"
            CommerceRules.isShipmentId("00000000-0000-4000-8000-000000000001") shouldBe true
            CommerceRules.isShipmentId("P0001") shouldBe false
        }

        test("분류 번호는 C 와 숫자 4~9자리다") {
            CommerceRules.isCategoryId("C0001") shouldBe true
            CommerceRules.isCategoryId("P0001") shouldBe false
            CommerceRules.isCategoryId("C01") shouldBe false
        }
    })
