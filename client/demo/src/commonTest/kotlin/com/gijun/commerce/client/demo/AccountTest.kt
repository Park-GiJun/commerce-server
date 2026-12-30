package com.gijun.commerce.client.demo

import com.gijun.commerce.client.contract.ApiErrorCode
import com.gijun.commerce.client.contract.UserRole
import com.gijun.commerce.client.core.api.ApiException
import com.gijun.commerce.client.core.platform.InMemoryKeyValueStore
import com.gijun.commerce.client.core.platform.KeyValueStore
import com.gijun.commerce.client.demo.DemoFixture.Companion.ADMIN
import com.gijun.commerce.client.demo.DemoFixture.Companion.BUYER
import io.kotest.assertions.withClue
import io.kotest.core.spec.IsolationMode
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.comparables.shouldBeGreaterThan
import io.kotest.matchers.shouldBe

private const val PASSWORD = "secret-pass-1"

private class RecordingStore(
    private val inner: KeyValueStore = InMemoryKeyValueStore(),
) : KeyValueStore by inner {
    val written = mutableListOf<String>()

    override fun put(
        key: String,
        value: String,
    ) {
        written += key + value
        inner.put(key, value)
    }
}

class AccountTest :
    FunSpec({
        isolationMode = IsolationMode.InstancePerRoot

        val demo = DemoFixture(user = null)

        test("가입하면 정규화한 이메일이 회원 번호가 된다") {
            demo.api.signup("  Buyer@Example.COM ", PASSWORD) shouldBe BUYER
        }

        test("이미 가입한 이메일이면 409 로 거절한다") {
            demo.api.signup(BUYER, PASSWORD)
            assertApiError(ApiErrorCode.EMAIL_DUPLICATED) { demo.api.signup("BUYER@example.com", "another-pass") }
        }

        test("더미 관리자의 이메일로는 가입하지 못한다") {
            assertApiError(ApiErrorCode.EMAIL_DUPLICATED) { demo.api.signup(ADMIN, PASSWORD) }
        }

        test("가입한 이메일은 다시 시작해도 남고 초기화하면 지워진다") {
            demo.api.signup(BUYER, PASSWORD)
            val restarted = DemoFixture(demo.storage, user = null)
            assertApiError(ApiErrorCode.EMAIL_DUPLICATED) { restarted.api.signup(BUYER, PASSWORD) }
            restarted.api.reset()
            restarted.api.signup(BUYER, PASSWORD) shouldBe BUYER
        }

        test("비밀번호는 저장본에 남지 않는다") {
            val storage = RecordingStore()
            val api = DemoCommerceApi(storage, { DemoFixture.START }, DemoFixture.DELAY, FixtureCatalog::state) { null }
            api.signup(BUYER, PASSWORD)
            api.login(BUYER, PASSWORD)
            storage.written.any { it.contains(BUYER) } shouldBe true
            storage.written.none { it.contains(PASSWORD) } shouldBe true
        }

        test("형식이 틀린 이메일이나 비밀번호면 400 으로 거절한다") {
            listOf("buyer" to PASSWORD, "" to PASSWORD, "a b@c" to PASSWORD, BUYER to "1234567", BUYER to "a".repeat(73)).forEach { (email, password) ->
                withClue("$email / ${password.length}자") {
                    assertApiError(ApiErrorCode.INVALID_REQUEST) { demo.api.signup(email, password) }
                    assertApiError(ApiErrorCode.INVALID_REQUEST) { demo.api.login(email, password) }
                }
            }
        }

        test("로그인은 형식만 보고 가입하지 않은 이메일도 받는다") {
            demo.api.login("nobody@example.com", PASSWORD).expiresAtMillis shouldBeGreaterThan demo.now
        }

        test("내 정보는 로그인한 회원의 이메일과 역할이다") {
            demo.user = BUYER
            demo.api.me().email shouldBe BUYER
            demo.api.me().role shouldBe UserRole.USER
            demo.user = ADMIN
            demo.api.me().role shouldBe UserRole.ADMIN
        }

        test("로그인하지 않으면 내 정보를 401 로 거절한다") {
            assertStatusError(ApiException.UNAUTHORIZED) { demo.api.me() }
        }
    })
