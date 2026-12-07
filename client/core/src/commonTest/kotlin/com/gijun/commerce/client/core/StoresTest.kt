package com.gijun.commerce.client.core

import com.gijun.commerce.client.contract.UserRole
import com.gijun.commerce.client.core.platform.InMemoryKeyValueStore
import com.gijun.commerce.client.core.store.SessionStore
import com.gijun.commerce.client.core.store.StorageKeys
import com.gijun.commerce.client.core.store.ThemeMode
import com.gijun.commerce.client.core.store.ThemeStore
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class StoresTest {
    @Test
    fun sessionReadsStoredEmailAndNormalizesSignIn() {
        val storage = InMemoryKeyValueStore(mapOf(StorageKeys.DEMO_USER to "a@b.c"))
        val session = SessionStore(storage)
        assertEquals("a@b.c", session.email.value)

        session.signIn("  Me@Example.COM ")
        assertEquals("me@example.com", session.email.value)
        assertEquals("me@example.com", storage.get(StorageKeys.DEMO_USER))

        session.signOut()
        assertNull(session.email.value)
        assertFalse(session.isSignedIn)
        assertNull(storage.get(StorageKeys.DEMO_USER))
    }

    @Test
    fun sessionTreatsBlankStoredValueAsSignedOut() {
        assertFalse(SessionStore(InMemoryKeyValueStore(mapOf(StorageKeys.DEMO_USER to " "))).isSignedIn)
        assertFailsWith<IllegalArgumentException> { SessionStore(InMemoryKeyValueStore()).signIn("  ") }
    }

    @Test
    fun sessionKeepsRoleAndOldSessionsAreMembers() {
        val storage = InMemoryKeyValueStore()
        val session = SessionStore(storage)
        assertNull(session.role.value)
        assertFalse(session.isAdmin)

        session.signIn("admin@example.com", UserRole.ADMIN)
        assertTrue(session.isAdmin)
        assertTrue(SessionStore(storage).isAdmin)

        session.signIn("me@example.com")
        assertEquals(UserRole.USER, session.role.value)
        assertFalse(SessionStore(storage).isAdmin)

        session.signOut()
        assertNull(session.role.value)
        assertNull(storage.get(StorageKeys.DEMO_ROLE))

        val old = SessionStore(InMemoryKeyValueStore(mapOf(StorageKeys.DEMO_USER to "a@b.c")))
        assertEquals(UserRole.USER, old.role.value)
        val orphan = SessionStore(InMemoryKeyValueStore(mapOf(StorageKeys.DEMO_ROLE to "ADMIN")))
        assertFalse(orphan.isAdmin)
    }

    @Test
    fun themeIsLightUntilChosen() {
        val storage = InMemoryKeyValueStore()
        val theme = ThemeStore(storage)
        assertEquals(ThemeMode.LIGHT, theme.mode.value)
        assertNull(storage.get(StorageKeys.THEME))

        assertEquals(ThemeMode.DARK, theme.toggle())
        assertEquals("dark", storage.get(StorageKeys.THEME))
        assertEquals(ThemeMode.DARK, ThemeStore(storage).mode.value)
        assertEquals(ThemeMode.LIGHT, theme.toggle())
    }

    @Test
    fun themeIgnoresUnknownStoredValue() {
        assertEquals(ThemeMode.LIGHT, ThemeStore(InMemoryKeyValueStore(mapOf(StorageKeys.THEME to "sepia"))).mode.value)
    }
}
