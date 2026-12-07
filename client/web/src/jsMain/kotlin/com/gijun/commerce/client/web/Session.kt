package com.gijun.commerce.client.web

import com.gijun.commerce.client.core.store.SessionStore
import com.gijun.commerce.client.web.platform.BrowserStorage
import com.gijun.commerce.client.web.platform.asComposeState

object Session {
    private val store = SessionStore(BrowserStorage)
    private val emailState = store.email.asComposeState()

    val email: String? get() = emailState.value

    val isSignedIn: Boolean get() = email != null

    fun signIn(email: String) = store.signIn(email)

    fun signOut() = store.signOut()
}
