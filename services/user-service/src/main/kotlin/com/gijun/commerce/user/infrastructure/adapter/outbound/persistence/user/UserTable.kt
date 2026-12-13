package com.gijun.commerce.user.infrastructure.adapter.outbound.persistence.user

import com.gijun.commerce.contracts.vo.UserId
import com.gijun.commerce.shared.infrastructure.persistence.instant
import com.gijun.commerce.user.domain.user.enums.UserRole
import com.gijun.commerce.user.domain.user.model.UserModel
import com.gijun.commerce.user.domain.user.vo.Email
import com.gijun.commerce.user.domain.user.vo.PasswordHash
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.statements.UpdateBuilder

object UserTable : Table("app_user") {
    val userId = varchar("user_id", 36)
    val email = varchar("email", Email.MAX_LENGTH)
    val passwordHash = varchar("password_hash", 255)
    val role = enumerationByName<UserRole>("role", 16)
    val createdAt = instant("created_at")
    val createdBy = varchar("created_by", 36)
    val updatedAt = instant("updated_at")
    val updatedBy = varchar("updated_by", 36)

    override val primaryKey = PrimaryKey(userId)

    const val UQ_EMAIL = "uq_app_user_email"

    fun toModel(row: ResultRow): UserModel =
        UserModel(
            userId = UserId(row[userId]),
            email = Email(row[email]),
            passwordHash = PasswordHash(row[passwordHash]),
            role = row[role],
            createdAt = row[createdAt],
            createdBy = UserId(row[createdBy]),
            updatedAt = row[updatedAt],
            updatedBy = UserId(row[updatedBy]),
        )

    fun assign(
        statement: UpdateBuilder<*>,
        model: UserModel,
    ) {
        statement[userId] = model.userId.value
        statement[email] = model.email.value
        statement[passwordHash] = model.passwordHash.value
        statement[role] = model.role
        statement[createdAt] = model.createdAt
        statement[createdBy] = model.createdBy.value
        statement[updatedAt] = model.updatedAt
        statement[updatedBy] = model.updatedBy.value
    }
}
