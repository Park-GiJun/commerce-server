package com.gijun.commerce.catalog.infrastructure.adapter.outbound.persistence.migration

import com.gijun.commerce.catalog.domain.category.enums.CategoryStatus
import com.gijun.commerce.catalog.domain.product.enums.ProductStatus
import com.gijun.commerce.catalog.infrastructure.adapter.outbound.persistence.category.CategoryTable
import com.gijun.commerce.catalog.infrastructure.adapter.outbound.persistence.product.ProductTable
import com.gijun.commerce.contracts.vo.UserId
import com.gijun.commerce.shared.testing.TestDatabase
import io.kotest.core.annotation.DisplayName
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import java.nio.file.Path
import java.time.Instant
import kotlin.io.path.isDirectory
import kotlin.io.path.listDirectoryEntries
import kotlin.io.path.name
import kotlin.io.path.readText
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.toList
import org.jetbrains.exposed.v1.core.SortOrder
import org.jetbrains.exposed.v1.r2dbc.selectAll

@DisplayName("감사 컬럼 마이그레이션 (V7)")
class AuditColumnsMigrationTest :
    FunSpec({
        val nil = "00000000-0000-0000-0000-000000000000"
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
        val before = migrations.filter { it.first < 7 }.map { it.second }
        val audit = migrations.single { it.first == 7 }.second
        val existingRows =
            """
            INSERT INTO category (category_id, parent_id, parent_depth, depth, name, status, created_at, deactivated_at) VALUES
                ('C0001', NULL, NULL, 1, '주방', 'ACTIVE', '2026-12-01T00:00:00Z', NULL),
                ('C0002', 'C0001', 1, 2, '식기', 'ACTIVE', '2026-12-01T00:01:00Z', NULL),
                ('C0003', 'C0002', 2, 3, '머그컵', 'ACTIVE', '2026-12-01T00:02:00Z', NULL),
                ('C0004', 'C0002', 2, 3, '접시', 'INACTIVE', '2026-12-01T00:03:00Z', '2026-12-03T00:00:00Z');
            INSERT INTO product (product_id, category_id, category_depth, name, description, price, image_url, status, created_at, published_at) VALUES
                ('P0001', 'C0003', 3, '흰 머그컵', '350ml', 12000, NULL, 'DRAFT', '2026-12-01T01:00:00Z', NULL),
                ('P0002', 'C0003', 3, '검은 머그컵', '', 13000, '/images/mug.webp', 'PUBLISHED', '2026-12-01T01:01:00Z', '2026-12-02T00:00:00Z');
            """.trimIndent()

        test("행이 있는 표에도 적용되고, 있던 행은 고친 시각이 만든 시각이며 행위자는 nil UUID 다") {
            TestDatabase.withSchema(*(before + existingRows + audit).toTypedArray()).use { db ->
                val categories =
                    db.transactions.read {
                        CategoryTable
                            .selectAll()
                            .orderBy(CategoryTable.categoryId to SortOrder.ASC)
                            .map(CategoryTable::toModel)
                            .toList()
                    }
                val products =
                    db.transactions.read {
                        ProductTable
                            .selectAll()
                            .orderBy(ProductTable.productId to SortOrder.ASC)
                            .map(ProductTable::toModel)
                            .toList()
                    }

                categories.map { it.status } shouldContainExactly
                    listOf(CategoryStatus.ACTIVE, CategoryStatus.ACTIVE, CategoryStatus.ACTIVE, CategoryStatus.INACTIVE)
                categories.forEach {
                    it.updatedAt shouldBe it.createdAt
                    it.createdBy shouldBe UserId(nil)
                    it.updatedBy shouldBe UserId(nil)
                }
                categories.last().deactivatedAt shouldBe Instant.parse("2026-12-03T00:00:00Z")
                products.map { it.status } shouldContainExactly listOf(ProductStatus.DRAFT, ProductStatus.PUBLISHED)
                products.forEach {
                    it.updatedAt shouldBe it.createdAt
                    it.createdBy shouldBe UserId(nil)
                    it.updatedBy shouldBe UserId(nil)
                }
                products.last().publishedAt shouldBe Instant.parse("2026-12-02T00:00:00Z")
            }
        }

        test("적용한 뒤에는 감사 컬럼 없이 넣을 수 없다") {
            val insert =
                "INSERT INTO category (category_id, depth, name, status, created_at) " +
                    "VALUES ('C0001', 1, '주방', 'ACTIVE', '2026-12-01T00:00:00Z')"

            val rejected = runCatching { TestDatabase.withSchema(*(before + audit + insert).toTypedArray()).close() }

            rejected.exceptionOrNull()?.message.orEmpty() shouldContain "created_by"
        }
    })
