package com.gijun.commerce.user.infrastructure.adapter.outbound.persistence.user

import com.gijun.commerce.contracts.vo.UserId
import com.gijun.commerce.shared.testing.TestDatabase
import com.gijun.commerce.user.domain.user.enums.UserRole
import com.gijun.commerce.user.domain.user.model.UserModel
import com.gijun.commerce.user.domain.user.vo.Email
import com.gijun.commerce.user.domain.user.vo.PasswordHash
import io.kotest.core.annotation.DisplayName
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import java.time.Instant
import kotlinx.coroutines.flow.single
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.r2dbc.insert
import org.jetbrains.exposed.v1.r2dbc.selectAll
import org.jetbrains.exposed.v1.r2dbc.update

private object RawUserTable : Table("app_user") {
    val userId = varchar("user_id", 36)
    val email = varchar("email", 254)
    val passwordHash = varchar("password_hash", 255)
    val role = varchar("role", 16)
}

@DisplayName("회원 표")
class UserTableTest :
    FunSpec({
        val signedUpAt = Instant.parse("2026-12-13T00:00:00Z")
        val userId = UserId("11111111-1111-4111-8111-111111111111")
        val otherId = UserId("22222222-2222-4222-8222-222222222222")
        val adminEmails = setOf(Email("admin@example.com"))

        fun user(
            id: UserId = userId,
            email: String = "park@example.com",
        ) = UserModel.signUp(id, Email(email), PasswordHash("hashed-value"), adminEmails, signedUpAt)

        suspend fun TestDatabase.insert(model: UserModel) {
            transactions.write { UserTable.insert { assign(it, model) } }
        }

        suspend fun TestDatabase.find(id: UserId): UserModel =
            transactions.read {
                UserTable
                    .selectAll()
                    .where { UserTable.userId eq id.value }
                    .single()
                    .let(UserTable::toModel)
            }

        test("넣은 회원을 읽으면 값이 그대로다") {
            TestDatabase.migrated("user").use { db ->
                val member = user()
                val admin = user(otherId, "admin@example.com")
                db.insert(member)
                db.insert(admin)

                db.find(userId) shouldBe member
                db.find(otherId) shouldBe admin
                db.find(otherId).role shouldBe UserRole.ADMIN
            }
        }

        test("이메일로 찾으면 그 회원이 나온다") {
            TestDatabase.migrated("user").use { db ->
                db.insert(user())

                db.transactions.read {
                    UserTable
                        .selectAll()
                        .where { UserTable.email eq "park@example.com" }
                        .single()
                        .let(UserTable::toModel)
                } shouldBe user()
            }
        }

        test("같은 회원 ID는 pk_app_user 로 한 번만 들어간다") {
            TestDatabase.migrated("user").use { db ->
                db.insert(user())

                db.violationOf { UserTable.insert { assign(it, user(email = "kim@example.com")) } } shouldBe "pk_app_user"
            }
        }

        test("같은 이메일은 uq_app_user_email 로 막는다") {
            TestDatabase.migrated("user").use { db ->
                db.insert(user())

                db.violationOf { UserTable.insert { assign(it, user(otherId)) } } shouldBe UserTable.UQ_EMAIL
            }
        }

        test("소문자가 아닌 이메일은 chk_app_user_email_lower 로 막는다") {
            TestDatabase.migrated("user").use { db ->
                db.violationOf {
                    UserTable.insert {
                        assign(it, user())
                        it[email] = "Park@example.com"
                    }
                } shouldBe "chk_app_user_email_lower"
            }
        }

        test("대소문자만 다른 이메일은 소문자 CHECK 때문에 둘이 될 수 없다") {
            TestDatabase.migrated("user").use { db ->
                db.insert(user())

                db.violationOf {
                    UserTable.insert {
                        assign(it, user(otherId))
                        it[email] = "PARK@example.com"
                    }
                } shouldBe "chk_app_user_email_lower"
            }
        }

        test("비밀번호 해시가 비어 있으면 chk_app_user_password_hash 로 막는다") {
            TestDatabase.migrated("user").use { db ->
                db.violationOf {
                    UserTable.insert {
                        assign(it, user())
                        it[passwordHash] = "  "
                    }
                } shouldBe "chk_app_user_password_hash"
            }
        }

        test("목록에 없는 역할 문자열은 chk_app_user_role 로 막는다") {
            TestDatabase.migrated("user").use { db ->
                db.insert(user())

                db.violationOf {
                    RawUserTable.update({ RawUserTable.userId eq userId.value }) { it[RawUserTable.role] = "SELLER" }
                } shouldBe "chk_app_user_role"
            }
        }

        test("고친 시각이 만든 시각보다 이르면 chk_app_user_updated_order 로 막는다") {
            TestDatabase.migrated("user").use { db ->
                db.insert(user())

                db.violationOf {
                    UserTable.update({ UserTable.userId eq userId.value }) { it[updatedAt] = signedUpAt.minusSeconds(1) }
                } shouldBe "chk_app_user_updated_order"
            }
        }
    })
