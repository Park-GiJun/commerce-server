package com.gijun.commerce.catalog.infrastructure.adapter.outbound.persistence.migration

import com.gijun.commerce.catalog.infrastructure.adapter.outbound.persistence.category.CategoryTable
import com.gijun.commerce.catalog.infrastructure.adapter.outbound.persistence.product.ProductTable
import com.gijun.commerce.shared.testing.TestDatabase
import io.kotest.core.annotation.DisplayName
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import java.nio.file.Path
import kotlin.io.path.isDirectory
import kotlin.io.path.listDirectoryEntries
import kotlin.io.path.name
import kotlin.io.path.readText
import kotlinx.coroutines.flow.single
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.r2dbc.selectAll

@DisplayName("길이 CHECK 마이그레이션 (V9)")
class LengthChecksMigrationTest :
    FunSpec({
        val version = Regex("""^V(\d+)__.*\.sql$""")
        val directory: Path =
            generateSequence(Path.of("").toAbsolutePath()) { it.parent }
                .map { it.resolve("infra").resolve("db").resolve("catalog") }
                .first { it.isDirectory() }
        val migrations =
            directory
                .listDirectoryEntries("V*.sql")
                .map { checkNotNull(version.find(it.name)).groupValues[1].toInt() to it.readText() }
                .sortedBy { it.first }
        val before = migrations.filter { it.first < 9 }.map { it.second }
        val lengthChecks = migrations.single { it.first == 9 }.second
        val audit = "'2026-12-01T00:00:00Z', '00000000-0000-0000-0000-000000000000'"

        fun categories(leafName: String): String =
            """
            INSERT INTO category
                (category_id, parent_id, parent_depth, depth, name, status, created_at, created_by, updated_at, updated_by)
            VALUES
                ('C0001', NULL, NULL, 1, '주방', 'ACTIVE', $audit, $audit),
                ('C0002', 'C0001', 1, 2, '식기', 'ACTIVE', $audit, $audit),
                ('C0003', 'C0002', 2, 3, $leafName, 'ACTIVE', $audit, $audit);
            """.trimIndent()

        fun product(
            productId: String,
            name: String,
            description: String,
        ): String =
            """
            INSERT INTO product
                (product_id, category_id, category_depth, name, description, price, status,
                 created_at, created_by, updated_at, updated_by)
            VALUES
                ('$productId', 'C0003', 3, $name, $description, 12000, 'DRAFT', $audit, $audit);
            """.trimIndent()

        fun rejection(vararg rows: String): String =
            runCatching { TestDatabase.withSchema(*(before + rows + lengthChecks).toTypedArray()).close() }
                .exceptionOrNull()
                ?.message
                .orEmpty()

        test("행이 있는 표에도 적용되고 있던 행은 그대로다") {
            val rows =
                listOf(
                    categories("repeat('가', 30)"),
                    product("P0001", "repeat('가', 100)", "repeat('가', 1000)"),
                    product("P0002", "'머그컵'", "''"),
                )

            TestDatabase.withSchema(*(before + rows + lengthChecks).toTypedArray()).use { db ->
                val leaf =
                    db.transactions.read { CategoryTable.selectAll().where { CategoryTable.categoryId eq "C0003" }.single() }
                val longest =
                    db.transactions.read { ProductTable.selectAll().where { ProductTable.productId eq "P0001" }.single() }
                val empty =
                    db.transactions.read { ProductTable.selectAll().where { ProductTable.productId eq "P0002" }.single() }

                leaf[CategoryTable.name] shouldBe "가".repeat(30)
                longest[ProductTable.name] shouldBe "가".repeat(100)
                longest[ProductTable.description] shouldBe "가".repeat(1_000)
                empty[ProductTable.name] shouldBe "머그컵"
                empty[ProductTable.description] shouldBe ""
            }
        }

        test("30자를 넘는 분류 이름이 있으면 적용되지 않는다") {
            rejection(categories("repeat('가', 31)")) shouldContain "chk_category_name_length"
        }

        test("1,000자를 넘는 상품 설명이 있으면 적용되지 않는다") {
            rejection(categories("'머그컵'"), product("P0001", "'머그컵'", "repeat('가', 1001)")) shouldContain
                "chk_product_description_length"
        }
    })
