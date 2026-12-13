package com.gijun.commerce.user.domain.user.model

import com.gijun.commerce.contracts.vo.UserId
import com.gijun.commerce.user.domain.user.enums.UserRole
import com.gijun.commerce.user.domain.user.vo.Email
import com.gijun.commerce.user.domain.user.vo.PasswordHash
import java.time.Instant

data class UserModel(
    val userId: UserId,
    val email: Email,
    val passwordHash: PasswordHash,
    val role: UserRole,
    val createdAt: Instant,
    val createdBy: UserId,
    val updatedAt: Instant,
    val updatedBy: UserId,
) {
    init {
        require(!updatedAt.isBefore(createdAt)) { "고친 시각은 만든 시각보다 이르지 않다: $userId" }
    }

    val isAdmin: Boolean get() = role == UserRole.ADMIN

    val scopes: List<UserRole> get() = if (isAdmin) listOf(UserRole.USER, UserRole.ADMIN) else listOf(UserRole.USER)

    companion object {
        fun signUp(
            userId: UserId,
            email: Email,
            passwordHash: PasswordHash,
            adminEmails: Set<Email>,
            signedUpAt: Instant,
        ): UserModel =
            UserModel(
                userId = userId,
                email = email,
                passwordHash = passwordHash,
                role = if (email in adminEmails) UserRole.ADMIN else UserRole.USER,
                createdAt = signedUpAt,
                createdBy = userId,
                updatedAt = signedUpAt,
                updatedBy = userId,
            )
    }
}
