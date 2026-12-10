package com.gijun.commerce.client.core

import com.gijun.commerce.client.contract.UserRole
import com.gijun.commerce.client.core.platform.InMemoryKeyValueStore
import com.gijun.commerce.client.core.store.SessionStore
import com.gijun.commerce.client.core.store.StorageKeys
import com.gijun.commerce.client.core.store.ThemeMode
import com.gijun.commerce.client.core.store.ThemeStore
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

class StoresTest :
    FunSpec({
        test("세션은 저장된 이메일을 읽고 로그인할 때 이메일을 다듬는다") {
            val storage = InMemoryKeyValueStore(mapOf(StorageKeys.DEMO_USER to "a@b.c"))
            val session = SessionStore(storage)
            session.email.value shouldBe "a@b.c"

            session.signIn("  Me@Example.COM ")
            session.email.value shouldBe "me@example.com"
            storage.get(StorageKeys.DEMO_USER) shouldBe "me@example.com"

            session.signOut()
            session.email.value shouldBe null
            session.isSignedIn shouldBe false
            storage.get(StorageKeys.DEMO_USER) shouldBe null
        }

        test("저장된 값이 비었으면 로그아웃 상태다") {
            SessionStore(InMemoryKeyValueStore(mapOf(StorageKeys.DEMO_USER to " "))).isSignedIn shouldBe false
            shouldThrow<IllegalArgumentException> { SessionStore(InMemoryKeyValueStore()).signIn("  ") }
        }

        test("세션은 역할을 남기고 옛 세션은 회원이다") {
            val storage = InMemoryKeyValueStore()
            val session = SessionStore(storage)
            session.role.value shouldBe null
            session.isAdmin shouldBe false

            session.signIn("admin@example.com", UserRole.ADMIN)
            session.isAdmin shouldBe true
            SessionStore(storage).isAdmin shouldBe true

            session.signIn("me@example.com")
            session.role.value shouldBe UserRole.USER
            SessionStore(storage).isAdmin shouldBe false

            session.signOut()
            session.role.value shouldBe null
            storage.get(StorageKeys.DEMO_ROLE) shouldBe null

            val old = SessionStore(InMemoryKeyValueStore(mapOf(StorageKeys.DEMO_USER to "a@b.c")))
            old.role.value shouldBe UserRole.USER
            val orphan = SessionStore(InMemoryKeyValueStore(mapOf(StorageKeys.DEMO_ROLE to "ADMIN")))
            orphan.isAdmin shouldBe false
        }

        test("테마는 고르기 전까지 밝은 테마다") {
            val storage = InMemoryKeyValueStore()
            val theme = ThemeStore(storage)
            theme.mode.value shouldBe ThemeMode.LIGHT
            storage.get(StorageKeys.THEME) shouldBe null

            theme.toggle() shouldBe ThemeMode.DARK
            storage.get(StorageKeys.THEME) shouldBe "dark"
            ThemeStore(storage).mode.value shouldBe ThemeMode.DARK
            theme.toggle() shouldBe ThemeMode.LIGHT
        }

        test("테마는 모르는 저장 값을 무시한다") {
            ThemeStore(InMemoryKeyValueStore(mapOf(StorageKeys.THEME to "sepia"))).mode.value shouldBe ThemeMode.LIGHT
        }
    })
