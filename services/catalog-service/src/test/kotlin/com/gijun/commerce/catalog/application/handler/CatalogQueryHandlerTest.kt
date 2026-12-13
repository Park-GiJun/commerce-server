package com.gijun.commerce.catalog.application.handler

import com.gijun.commerce.catalog.application.dto.condition.AdminProductListCondition
import com.gijun.commerce.catalog.application.dto.condition.PublishedProductScanCondition
import com.gijun.commerce.catalog.application.dto.condition.PublishedProductSearchCondition
import com.gijun.commerce.catalog.application.dto.query.GetProductQuery
import com.gijun.commerce.catalog.application.dto.query.ListAdminProductsQuery
import com.gijun.commerce.catalog.application.dto.query.ListInternalProductsQuery
import com.gijun.commerce.catalog.application.dto.query.SearchProductsQuery
import com.gijun.commerce.catalog.application.port.outbound.persistence.CategoryQueryPersistencePort
import com.gijun.commerce.catalog.application.port.outbound.persistence.ProductQueryPersistencePort
import com.gijun.commerce.catalog.domain.category.enums.CategoryStatus
import com.gijun.commerce.catalog.domain.category.exception.CategoryNotFoundException
import com.gijun.commerce.catalog.domain.category.model.CategoryModel
import com.gijun.commerce.catalog.domain.category.vo.CategoryName
import com.gijun.commerce.catalog.domain.product.enums.ProductSort
import com.gijun.commerce.catalog.domain.product.enums.ProductStatus
import com.gijun.commerce.catalog.domain.product.exception.ProductNotFoundException
import com.gijun.commerce.catalog.domain.product.model.ProductModel
import com.gijun.commerce.catalog.domain.product.vo.AdminProductCursor
import com.gijun.commerce.catalog.domain.product.vo.PageSize
import com.gijun.commerce.catalog.domain.product.vo.ProductCursor
import com.gijun.commerce.catalog.domain.product.vo.ProductDescription
import com.gijun.commerce.catalog.domain.product.vo.ProductName
import com.gijun.commerce.catalog.domain.product.vo.PublishedProductCursor
import com.gijun.commerce.catalog.domain.product.vo.SearchKeyword
import com.gijun.commerce.contracts.vo.CategoryId
import com.gijun.commerce.contracts.vo.Money
import com.gijun.commerce.contracts.vo.ProductId
import com.gijun.commerce.contracts.vo.UserId
import com.gijun.commerce.shared.application.port.outbound.TransactionPort
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.annotation.DisplayName
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import java.time.Instant

private class RecordingTransactions : TransactionPort {
    val blocks = mutableListOf<String>()

    override suspend fun <T> write(block: suspend () -> T): T = block().also { blocks += "write" }

    override suspend fun <T> read(block: suspend () -> T): T = block().also { blocks += "read" }

    override suspend fun <T> query(block: suspend () -> T): T {
        blocks += "query"
        return block()
    }
}

private val createdAt = Instant.parse("2026-12-04T00:00:00Z")
private val actor = UserId("11111111-1111-4111-8111-111111111111")

private fun category(
    id: String,
    depth: Int,
    parentId: String?,
    name: String,
) = CategoryModel(
    categoryId = CategoryId(id),
    parentId = parentId?.let(::CategoryId),
    depth = depth,
    name = CategoryName(name),
    status = CategoryStatus.ACTIVE,
    createdAt = createdAt,
    createdBy = actor,
    updatedAt = createdAt,
    updatedBy = actor,
    deactivatedAt = null,
)

private fun product(
    number: Int,
    price: Long = 10_000,
    publishedAt: Instant? = createdAt.plusSeconds(number.toLong()),
) = ProductModel(
    productId = ProductId("P%04d".format(number)),
    categoryId = CategoryId("C0003"),
    name = ProductName("상품 $number"),
    description = ProductDescription("설명 $number"),
    price = Money(price),
    imageUrl = null,
    status = if (publishedAt == null) ProductStatus.DRAFT else ProductStatus.PUBLISHED,
    createdAt = createdAt,
    createdBy = actor,
    updatedAt = publishedAt ?: createdAt,
    updatedBy = actor,
    publishedAt = publishedAt,
)

@DisplayName("카탈로그 조회 핸들러")
class CatalogQueryHandlerTest :
    FunSpec({
        val transactions = RecordingTransactions()
        val activeCategories = mutableListOf<CategoryModel>()
        val publishedRows = mutableListOf<ProductModel>()
        val asked = mutableListOf<PublishedProductSearchCondition>()
        val allCategories = mutableListOf<CategoryModel>()
        val allRows = mutableListOf<ProductModel>()
        val adminAsked = mutableListOf<AdminProductListCondition>()
        val scanned = mutableListOf<PublishedProductScanCondition>()
        val categories =
            object : CategoryQueryPersistencePort {
                override suspend fun findAll(): List<CategoryModel> = allCategories.toList()

                override suspend fun findAllActive(): List<CategoryModel> = activeCategories.toList()

                override suspend fun findActiveById(categoryId: CategoryId): CategoryModel? =
                    activeCategories.firstOrNull { it.categoryId == categoryId }
            }
        val products =
            object : ProductQueryPersistencePort {
                override suspend fun findPublishedById(productId: ProductId): ProductModel? =
                    publishedRows.firstOrNull { it.productId == productId }

                override suspend fun findPublished(condition: PublishedProductSearchCondition): List<ProductModel> {
                    asked += condition
                    return publishedRows.take(condition.limit)
                }

                override suspend fun findAll(condition: AdminProductListCondition): List<ProductModel> {
                    adminAsked += condition
                    return allRows.take(condition.limit)
                }

                override suspend fun findPublishedInOrder(condition: PublishedProductScanCondition): List<ProductModel> {
                    scanned += condition
                    return publishedRows.take(condition.limit)
                }
            }
        val categoryHandler = CategoryQueryHandler(transactions, categories)
        val productHandler = ProductQueryHandler(transactions, products, categories)

        beforeTest {
            transactions.blocks.clear()
            activeCategories.clear()
            publishedRows.clear()
            asked.clear()
            allCategories.clear()
            allRows.clear()
            adminAsked.clear()
            scanned.clear()
        }

        test("분류 나무는 상위 분류 아래에 받은 순서대로 달리고 replica 블록으로 읽는다") {
            activeCategories +=
                listOf(
                    category("C0001", 1, null, "주방"),
                    category("C0002", 2, "C0001", "식기"),
                    category("C0005", 1, null, "가전"),
                    category("C0003", 3, "C0002", "머그컵"),
                    category("C0004", 3, "C0002", "접시"),
                )

            val tree = categoryHandler.getCategoryTree()

            tree.map { it.categoryId.value } shouldContainExactly listOf("C0001", "C0005")
            val kitchen = tree.first()
            kitchen.parentId shouldBe null
            kitchen.depth shouldBe 1
            kitchen.children.map { it.name.value } shouldContainExactly listOf("식기")
            kitchen.children
                .single()
                .children
                .map { it.categoryId.value } shouldContainExactly listOf("C0003", "C0004")
            kitchen.children
                .single()
                .children
                .first()
                .parentId shouldBe CategoryId("C0002")
            tree.last().children.shouldBeEmpty()
            transactions.blocks shouldContainExactly listOf("query")
        }

        test("분류가 없으면 빈 나무다") {
            categoryHandler.getCategoryTree().shouldBeEmpty()
        }

        test("상품 목록은 size + 1 행을 읽고, 한 행이 남으면 마지막 행의 커서를 준다") {
            publishedRows += (1..5).map { product(it) }

            val page = productHandler.searchProducts(SearchProductsQuery(size = PageSize(3)))

            asked.single().limit shouldBe 4
            page.items.map { it.productId.value } shouldContainExactly listOf("P0001", "P0002", "P0003")
            page.nextCursor shouldBe ProductCursor.Latest(createdAt.plusSeconds(3), ProductId("P0003"))
            transactions.blocks shouldContainExactly listOf("query")
        }

        test("남는 행이 없으면 마지막 페이지라 커서가 없다") {
            publishedRows += (1..3).map { product(it) }

            val page = productHandler.searchProducts(SearchProductsQuery(size = PageSize(3)))

            page.items.size shouldBe 3
            page.nextCursor shouldBe null
        }

        test("가격 정렬의 커서는 마지막 행의 가격과 상품 번호다") {
            publishedRows += listOf(product(1, price = 5_000), product(2, price = 7_000), product(3, price = 9_000))

            val page = productHandler.searchProducts(SearchProductsQuery(sort = ProductSort.PRICE_ASC, size = PageSize(2)))

            page.nextCursor shouldBe ProductCursor.Price(ProductSort.PRICE_ASC, Money(7_000), ProductId("P0002"))
        }

        test("조건을 그대로 영속 포트에 넘긴다") {
            activeCategories += category("C0001", 1, null, "주방")
            val cursor = ProductCursor.Price(ProductSort.PRICE_DESC, Money(7_000), ProductId("P0002"))

            productHandler.searchProducts(
                SearchProductsQuery(CategoryId("C0001"), SearchKeyword("머그컵"), ProductSort.PRICE_DESC, PageSize(10), cursor),
            )

            asked.single() shouldBe
                PublishedProductSearchCondition(CategoryId("C0001"), SearchKeyword("머그컵"), ProductSort.PRICE_DESC, cursor, 11)
        }

        test("없거나 비활성인 분류로 거르면 CategoryNotFoundException 이고 상품을 읽지 않는다") {
            shouldThrow<CategoryNotFoundException> { productHandler.searchProducts(SearchProductsQuery(categoryId = CategoryId("C0009"))) }
            asked.shouldBeEmpty()
        }

        test("커서의 정렬이 요청의 정렬과 다르면 쿼리를 만들 수 없다") {
            val cursor = ProductCursor.Latest(createdAt, ProductId("P0001"))
            shouldThrow<IllegalArgumentException> { SearchProductsQuery(sort = ProductSort.PRICE_ASC, cursor = cursor) }
        }

        test("상품 상세는 공개된 상품을 주고 replica 블록으로 읽는다") {
            publishedRows += product(7)

            val found = productHandler.getProduct(GetProductQuery(ProductId("P0007")))

            found.productId shouldBe ProductId("P0007")
            found.description shouldBe ProductDescription("설명 7")
            found.publishedAt shouldBe createdAt.plusSeconds(7)
            transactions.blocks shouldContainExactly listOf("query")
        }

        test("없는 상품의 상세는 ProductNotFoundException 이다") {
            shouldThrow<ProductNotFoundException> { productHandler.getProduct(GetProductQuery(ProductId("P0404"))) }
        }

        test("관리자의 분류 나무는 비활성 분류와 상태를 싣고 replica 블록으로 읽는다") {
            allCategories +=
                listOf(
                    category("C0001", 1, null, "주방"),
                    category("C0002", 2, "C0001", "식기").copy(
                        status = CategoryStatus.INACTIVE,
                        deactivatedAt = createdAt,
                    ),
                )

            val tree = categoryHandler.getAdminCategoryTree()

            tree.single().status shouldBe CategoryStatus.ACTIVE
            tree
                .single()
                .children
                .single()
                .categoryId shouldBe CategoryId("C0002")
            tree
                .single()
                .children
                .single()
                .status shouldBe CategoryStatus.INACTIVE
            transactions.blocks shouldContainExactly listOf("query")
        }

        test("관리자의 상품 목록은 size + 1 행을 읽고, 한 행이 남으면 마지막 행의 등록 시각과 상품 번호가 커서다") {
            allRows += listOf(product(3, publishedAt = null), product(2), product(1, publishedAt = null))
            val cursor = AdminProductCursor(createdAt.plusSeconds(9), ProductId("P0009"))

            val page = productHandler.listAdminProducts(ListAdminProductsQuery(ProductStatus.DRAFT, PageSize(2), cursor))

            adminAsked.single() shouldBe AdminProductListCondition(ProductStatus.DRAFT, cursor, 3)
            page.items.map { it.productId.value } shouldContainExactly listOf("P0003", "P0002")
            page.items.map { it.status } shouldContainExactly listOf(ProductStatus.DRAFT, ProductStatus.PUBLISHED)
            page.items.first().publishedAt shouldBe null
            page.nextCursor shouldBe AdminProductCursor(createdAt, ProductId("P0002"))
            transactions.blocks shouldContainExactly listOf("query")
        }

        test("관리자의 상품 목록에 남는 행이 없으면 커서가 없다") {
            allRows += listOf(product(2), product(1, publishedAt = null))

            val page = productHandler.listAdminProducts(ListAdminProductsQuery(size = PageSize(2)))

            adminAsked.single() shouldBe AdminProductListCondition(null, null, 3)
            page.items.size shouldBe 2
            page.nextCursor shouldBe null
        }

        test("내부 조회는 size + 1 행을 primary 읽기 블록으로 읽고, 한 행이 남으면 마지막 행의 공개 시각과 상품 번호가 커서다") {
            publishedRows += (1..5).map { product(it) }
            val cursor = PublishedProductCursor(createdAt, ProductId("P0000"))

            val page = productHandler.listInternalProducts(ListInternalProductsQuery(PageSize(3), cursor))

            scanned.single() shouldBe PublishedProductScanCondition(cursor, 4)
            page.items.map { it.productId.value } shouldContainExactly listOf("P0001", "P0002", "P0003")
            page.items.first().categoryId shouldBe CategoryId("C0003")
            page.items.first().name shouldBe ProductName("상품 1")
            page.items.first().price shouldBe Money(10_000)
            page.items.first().imageUrl shouldBe null
            page.items.first().publishedAt shouldBe createdAt.plusSeconds(1)
            page.nextCursor shouldBe PublishedProductCursor(createdAt.plusSeconds(3), ProductId("P0003"))
            transactions.blocks shouldContainExactly listOf("read")
        }

        test("내부 조회에 남는 행이 없으면 커서가 없다") {
            publishedRows += listOf(product(1), product(2))

            val page = productHandler.listInternalProducts(ListInternalProductsQuery(size = PageSize(2)))

            scanned.single() shouldBe PublishedProductScanCondition(null, 3)
            page.items.size shouldBe 2
            page.nextCursor shouldBe null
        }
    })
