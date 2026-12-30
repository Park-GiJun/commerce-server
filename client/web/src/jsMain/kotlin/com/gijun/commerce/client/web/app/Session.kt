package com.gijun.commerce.client.web.app

import com.gijun.commerce.client.contract.UserRole
import com.gijun.commerce.client.core.store.SessionStore
import com.gijun.commerce.client.demo.DemoAccounts
import com.gijun.commerce.client.web.platform.BrowserStorage
import com.gijun.commerce.client.web.platform.asComposeState

object Session {
    private val store = SessionStore(BrowserStorage)
    private val emailState = store.email.asComposeState()
    private val roleState = store.role.asComposeState()

    val email: String? get() = emailState.value

    val role: UserRole? get() = roleState.value

    val isSignedIn: Boolean get() = email != null

    val isAdmin: Boolean get() = role == UserRole.ADMIN

    suspend fun signIn(
        email: String,
        password: String,
    ) {
        if (Backend.DEMO_MODE) Backend.api.login(email, password)
        store.signIn(email, DemoAccounts.roleOf(email))
    }

    fun signOut() = store.signOut()
}
