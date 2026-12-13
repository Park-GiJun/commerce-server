package com.gijun.commerce.client.demo

import com.gijun.commerce.client.contract.CommerceRules
import com.gijun.commerce.client.core.format.Format
import com.gijun.commerce.client.core.model.FaqCategory
import com.gijun.commerce.client.core.rule.SupportRules
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldNotBeEmpty
import io.kotest.matchers.shouldBe

class SupportSeedTest :
    FunSpec({
        val notices = DemoSupportSeed.NOTICES
        val faqs = DemoSupportSeed.FAQS
        val texts = notices.flatMap { listOf(it.title) + it.paragraphs } + faqs.flatMap { listOf(it.question) + it.paragraphs }

        test("날짜는 UTC 자정의 epoch 밀리초로 바뀐다") {
            DemoSupportSeed.utcMillis(1970, 1, 1) shouldBe 0L
            DemoSupportSeed.utcMillis(2000, 3, 1) shouldBe 951_868_800_000L
            DemoSupportSeed.utcMillis(2024, 2, 29) shouldBe 1_709_164_800_000L
            DemoSupportSeed.utcMillis(2026, 12, 13) shouldBe 1_797_120_000_000L
        }

        test("공지 번호는 형식에 맞고 겹치지 않는다") {
            notices.all { SupportRules.isNoticeId(it.noticeId) } shouldBe true
            notices.map { it.noticeId }.toSet().size shouldBe notices.size
        }

        test("공지에는 제목과 본문이 있고 중요 공지가 하나 이상이다") {
            notices.forEach { notice ->
                withClue(notice.noticeId) {
                    notice.title.isNotBlank() shouldBe true
                    notice.paragraphs.shouldNotBeEmpty()
                    notice.paragraphs.all { it.isNotBlank() } shouldBe true
                }
            }
            notices.any { it.pinned } shouldBe true
        }

        test("공지 목록은 중요 공지가 먼저이고 번호로 하나를 찾는다") {
            val listed = DemoSupportApi.notices()
            listed shouldBe SupportRules.ordered(notices)
            listed.first().pinned shouldBe true
            DemoSupportApi.notice(listed.last().noticeId) shouldBe listed.last()
            DemoSupportApi.notice("N9999") shouldBe null
        }

        test("질문 번호와 질문은 겹치지 않고 답이 있다") {
            faqs.map { it.faqId }.toSet().size shouldBe faqs.size
            faqs.map { it.question }.toSet().size shouldBe faqs.size
            faqs.forEach { faq ->
                withClue(faq.faqId) {
                    faq.question.isNotBlank() shouldBe true
                    faq.paragraphs.shouldNotBeEmpty()
                    faq.paragraphs.all { it.isNotBlank() } shouldBe true
                }
            }
            DemoSupportApi.faqs() shouldBe faqs
        }

        test("분류마다 질문이 둘 이상이다") {
            FaqCategory.entries.forEach { category ->
                withClue(category.name) { (faqs.count { it.category == category } >= 2) shouldBe true }
            }
        }

        test("고객센터에 나오는 앞 질문은 서로 다른 분류를 둘 이상 담는다") {
            (SupportRules.top(faqs).map { it.category }.toSet().size >= 2) shouldBe true
        }

        test("배송비와 결제 시한은 판매 규칙의 값으로 적는다") {
            val shippingFee = SupportRules.find(faqs, FaqCategory.SHIPPING, "배송비는 얼마").single()
            val shippingText = shippingFee.paragraphs.joinToString(" ")
            shippingText.contains(Format.won(CommerceRules.FREE_SHIPPING_THRESHOLD)) shouldBe true
            shippingText.contains(Format.won(CommerceRules.SHIPPING_FEE)) shouldBe true

            val deadline = SupportRules.find(faqs, FaqCategory.ORDER_PAYMENT, "언제까지").single()
            deadline.paragraphs.joinToString(" ").contains("${CommerceRules.PAYMENT_WINDOW_MINUTES}분") shouldBe true
        }

        test("실제 연락처처럼 보이는 전화번호와 주소를 적지 않는다") {
            val phone = Regex("[0-9]{2,4}-[0-9]{3,4}-[0-9]{4}")
            val link = Regex("https?://|www\\.")
            texts.filter { phone.containsMatchIn(it) || link.containsMatchIn(it) }.shouldBeEmpty()
        }
    })
