package com.gijun.commerce.client.core.store

import com.gijun.commerce.client.contract.UserRole
import com.gijun.commerce.client.core.platform.KeyValueStore
import com.gijun.commerce.client.core.rule.EmailRules
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class SessionStore(
    private val storage: KeyValueStore,
) {
    private val current = MutableStateFlow(storage.get(StorageKeys.DEMO_USER)?.takeIf { it.isNotBlank() })
    private val currentRole = MutableStateFlow(current.value?.let { UserRole.of(storage.get(StorageKeys.DEMO_ROLE)) ?: UserRole.USER })

    val email: StateFlow<String?> = current.asStateFlow()

    val role: StateFlow<UserRole?> = currentRole.asStateFlow()

    val isSignedIn: Boolean get() = current.value != null

    val isAdmin: Boolean get() = currentRole.value == UserRole.ADMIN

    fun signIn(
        email: String,
        role: UserRole = UserRole.USER,
    ) {
        val normalized = EmailRules.normalize(email)
        require(normalized.isNotEmpty()) { "이메일이 비어 있습니다" }
        storage.put(StorageKeys.DEMO_USER, normalized)
        storage.put(StorageKeys.DEMO_ROLE, role.name)
        current.value = normalized
        currentRole.value = role
    }

    fun signOut() {
        storage.remove(StorageKeys.DEMO_USER)
        storage.remove(StorageKeys.DEMO_ROLE)
        current.value = null
        currentRole.value = null
    }
}
