package com.gijun.commerce.client.core

import com.gijun.commerce.client.core.store.StorageKeys
import com.gijun.commerce.client.core.text.PolicyText
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.collections.shouldNotBeEmpty
import io.kotest.matchers.shouldBe

class PolicyTextTest :
    FunSpec({
        val sections = PolicyText.TERMS_SECTIONS + PolicyText.PRIVACY_SECTIONS
        val texts = sections.flatMap { section -> listOf(section.title) + section.paragraphs + section.stored.map { it.body } }

        test("개인정보 안내는 브라우저에 저장하는 키를 빠짐없이 적는다") {
            PolicyText.STORED.map { it.key } shouldContainExactlyInAnyOrder
                listOf(
                    StorageKeys.DEMO_USER,
                    StorageKeys.DEMO_ROLE,
                    StorageKeys.DEMO_STATE,
                    StorageKeys.DEMO_UPLOADS,
                    StorageKeys.DEMO_UPLOAD_PREFIX,
                    StorageKeys.BACKEND,
                    StorageKeys.THEME,
                )
            PolicyText.PRIVACY_SECTIONS.single { it.stored.isNotEmpty() }.stored shouldBe PolicyText.STORED
        }

        test("절마다 제목과 본문이 있고 제목이 겹치지 않는다") {
            sections.map { it.title }.toSet().size shouldBe sections.size
            sections.forEach { section -> withClue(section.title) { section.paragraphs.shouldNotBeEmpty() } }
            texts.all { it.isNotBlank() } shouldBe true
        }

        test("실제 연락처처럼 보이는 전화번호 · 이메일 · 주소를 적지 않는다") {
            val contact = Regex("[0-9]{2,4}-[0-9]{3,4}-[0-9]{4}|https?://|www\\.|[^ ]@[^ ]")
            texts.filter { contact.containsMatchIn(it) }.shouldBeEmpty()
        }
    })
