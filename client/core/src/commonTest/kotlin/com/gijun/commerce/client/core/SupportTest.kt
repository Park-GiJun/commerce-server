package com.gijun.commerce.client.core

import com.gijun.commerce.client.core.model.Faq
import com.gijun.commerce.client.core.model.FaqCategory
import com.gijun.commerce.client.core.model.Notice
import com.gijun.commerce.client.core.model.NoticeCategory
import com.gijun.commerce.client.core.nav.FaqParams
import com.gijun.commerce.client.core.nav.Route
import com.gijun.commerce.client.core.rule.SupportRules
import com.gijun.commerce.client.core.text.SupportText
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe

class SupportTest :
    FunSpec({
        fun notice(
            id: String,
            postedAt: Long,
            pinned: Boolean = false,
        ) = Notice(id, NoticeCategory.SERVICE, "공지 $id", listOf("본문"), postedAt, pinned)

        val shippingFee = Faq("F0001", FaqCategory.SHIPPING, "배송비는 얼마인가요?", listOf("50,000원 이상이면 무료입니다.", "아니면 3,000원입니다."))
        val deadline = Faq("F0002", FaqCategory.ORDER_PAYMENT, "결제는 언제까지 해야 하나요?", listOf("재고가 잡힌 때부터 30분입니다."))
        val cancel = Faq("F0003", FaqCategory.CANCEL_RETURN, "주문을 취소하려면?", listOf("결제 전에만 취소합니다. Takt 주문 상세에서 합니다."))
        val faqs = listOf(shippingFee, deadline, cancel)

        test("공지는 중요 공지가 먼저이고 그 안에서 최근 것이 먼저다") {
            val notices = listOf(notice("N0001", 100), notice("N0002", 300), notice("N0003", 50, pinned = true), notice("N0004", 300))
            SupportRules.ordered(notices).map { it.noticeId } shouldBe listOf("N0003", "N0004", "N0002", "N0001")
            SupportRules.latest(notices, 2).map { it.noticeId } shouldBe listOf("N0003", "N0004")
        }

        test("공지 번호는 N과 숫자 네 자리 이상이다") {
            SupportRules.isNoticeId("N0001") shouldBe true
            SupportRules.isNoticeId("N1") shouldBe false
            SupportRules.isNoticeId("P0001") shouldBe false
            SupportRules.isNoticeId("N0001x") shouldBe false
        }

        test("분류를 고르면 그 분류의 질문만 남는다") {
            SupportRules.find(faqs, FaqCategory.SHIPPING, null) shouldBe listOf(shippingFee)
            SupportRules.find(faqs, null, null) shouldBe faqs
        }

        test("검색어는 질문과 답에서 찾고 대소문자를 가리지 않는다") {
            SupportRules.find(faqs, null, "배송비") shouldBe listOf(shippingFee)
            SupportRules.find(faqs, null, "30분") shouldBe listOf(deadline)
            SupportRules.find(faqs, null, "takt") shouldBe listOf(cancel)
            SupportRules.find(faqs, null, "  ") shouldBe faqs
        }

        test("검색어의 낱말이 모두 들어 있는 질문만 남는다") {
            SupportRules.find(faqs, null, "결제 취소") shouldBe listOf(cancel)
            SupportRules.find(faqs, null, "결제 환불").shouldBeEmpty()
        }

        test("분류와 검색어를 함께 쓰면 둘 다 맞는 질문만 남는다") {
            SupportRules.find(faqs, FaqCategory.ORDER_PAYMENT, "결제") shouldBe listOf(deadline)
            SupportRules.find(faqs, FaqCategory.SHIPPING, "결제").shouldBeEmpty()
        }

        test("고객센터에는 앞에서부터 정한 수만큼의 질문이 나온다") {
            SupportRules.top(faqs, 2) shouldBe listOf(shippingFee, deadline)
            SupportRules.top(faqs) shouldBe faqs
        }

        test("자주 묻는 질문의 주소는 분류와 검색어를 싣는다") {
            FaqParams().toUrl() shouldBe "/faq"
            FaqParams(FaqCategory.SHIPPING).toUrl() shouldBe "/faq?category=SHIPPING"
            FaqParams.of(FaqCategory.CANCEL_RETURN, " 환불 ").toUrl() shouldBe "/faq?category=CANCEL_RETURN&q=%ED%99%98%EB%B6%88"
            FaqParams.parse("?category=CANCEL_RETURN&q=%ED%99%98%EB%B6%88") shouldBe FaqParams(FaqCategory.CANCEL_RETURN, "환불")
        }

        test("모르는 분류와 빈 검색어는 주소에서 버린다") {
            FaqParams.parse("?category=NOWHERE&q=+") shouldBe FaqParams()
            FaqParams.of(null, "가".repeat(SupportRules.FAQ_QUERY_MAX_LENGTH + 1)).q?.length shouldBe SupportRules.FAQ_QUERY_MAX_LENGTH
        }

        test("공지 · 자주 묻는 질문 · 고객센터의 경로를 읽는다") {
            Route.parse("/notices") shouldBe Route.Notices
            Route.parse("/notices/N0001") shouldBe Route.Notice("N0001")
            Route.parse(Route.noticeUrl("N0001")) shouldBe Route.Notice("N0001")
            Route.parse("/notices/abc") shouldBe Route.NotFound("/notices/abc")
            Route.parse("/faq?category=SHIPPING") shouldBe Route.Faq
            Route.parse("/support/") shouldBe Route.Support
        }

        test("공지 · 자주 묻는 질문 · 고객센터는 로그인 없이 본다") {
            listOf(Route.Notices, Route.Notice("N0001"), Route.Faq, Route.Support).forEach { route ->
                route.requiresLogin shouldBe false
                route.requiresAdmin shouldBe false
            }
        }

        test("분류마다 이름이 있고 서로 다르다") {
            FaqCategory.entries.map { SupportText.faqCategory(it) }.toSet().size shouldBe FaqCategory.entries.size
            NoticeCategory.entries.map { SupportText.noticeCategory(it) }.toSet().size shouldBe NoticeCategory.entries.size
        }
    })
