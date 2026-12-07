package com.gijun.commerce.client.demo

import com.gijun.commerce.client.contract.ApiErrorCode
import com.gijun.commerce.client.contract.CategoryStatus
import com.gijun.commerce.client.contract.CommerceRules
import com.gijun.commerce.client.contract.ProductStatus

internal fun DemoState.findCategory(categoryId: String): CategoryRecord {
    if (!CommerceRules.isCategoryId(categoryId)) fail(ApiErrorCode.INVALID_REQUEST)
    return categories.firstOrNull { it.categoryId == categoryId } ?: fail(ApiErrorCode.CATEGORY_NOT_FOUND)
}

internal fun DemoState.findProduct(productId: String): ProductRecord {
    if (!CommerceRules.isProductId(productId)) fail(ApiErrorCode.INVALID_REQUEST)
    return products.firstOrNull { it.productId == productId } ?: fail(ApiErrorCode.PRODUCT_NOT_FOUND)
}

internal fun DemoState.publishedProduct(productId: String): ProductRecord =
    findProduct(productId).takeIf { it.status == ProductStatus.PUBLISHED } ?: fail(ApiErrorCode.PRODUCT_NOT_FOUND)

internal fun DemoState.publishedProducts(categoryId: String?): List<ProductRecord> {
    val published = products.filter { it.status == ProductStatus.PUBLISHED }
    if (categoryId == null) return published
    val root = findCategory(categoryId).takeIf { it.status == CategoryStatus.ACTIVE } ?: fail(ApiErrorCode.CATEGORY_NOT_FOUND)
    val leaves = activeLeavesUnder(root)
    return published.filter { it.categoryId in leaves }
}

private fun DemoState.activeLeavesUnder(root: CategoryRecord): Set<String> {
    if (root.depth == CommerceRules.CATEGORY_MAX_DEPTH) return setOf(root.categoryId)
    return categories
        .filter { it.parentId == root.categoryId && it.status == CategoryStatus.ACTIVE }
        .flatMap { activeLeavesUnder(it) }
        .toSet()
}

internal fun DemoState.createCategory(
    name: String,
    parentId: String?,
    now: Long,
): Change<CategoryRecord> {
    val clean = categoryName(name)
    val parent = parentId?.let { findCategory(it) }
    if (parent != null) {
        if (parent.status != CategoryStatus.ACTIVE) fail(ApiErrorCode.CATEGORY_INACTIVE)
        if (parent.depth >= CommerceRules.CATEGORY_MAX_DEPTH) fail(ApiErrorCode.CATEGORY_DEPTH_EXCEEDED)
    }
    if (categories.any { it.parentId == parentId && it.name == clean }) fail(ApiErrorCode.CATEGORY_NAME_DUPLICATED)
    val seq = categorySeq + 1
    val created =
        CategoryRecord(
            categoryId = DemoIds.category(seq),
            parentId = parentId,
            depth = (parent?.depth ?: 0) + 1,
            name = clean,
            status = CategoryStatus.ACTIVE,
            createdAt = now,
        )
    return Change(copy(categorySeq = seq, categories = categories + created), created)
}

internal fun DemoState.renameCategory(
    categoryId: String,
    name: String,
): Change<CategoryRecord> {
    val clean = categoryName(name)
    val found = findCategory(categoryId)
    if (found.status != CategoryStatus.ACTIVE) fail(ApiErrorCode.CATEGORY_INACTIVE)
    val taken = categories.any { it.categoryId != categoryId && it.parentId == found.parentId && it.name == clean }
    if (taken) fail(ApiErrorCode.CATEGORY_NAME_DUPLICATED)
    val renamed = found.copy(name = clean)
    return Change(replaceCategory(renamed), renamed)
}

internal fun DemoState.deactivateCategory(
    categoryId: String,
    now: Long,
): Change<CategoryRecord> {
    val found = findCategory(categoryId)
    if (found.status == CategoryStatus.INACTIVE) return Change(this, found)
    val hasActiveChild = categories.any { it.parentId == categoryId && it.status == CategoryStatus.ACTIVE }
    if (hasActiveChild) fail(ApiErrorCode.CATEGORY_HAS_ACTIVE_CHILDREN)
    val deactivated = found.copy(status = CategoryStatus.INACTIVE, deactivatedAt = now)
    return Change(replaceCategory(deactivated), deactivated)
}

internal fun DemoState.createProduct(
    categoryId: String,
    name: String,
    description: String,
    price: Long,
    imageUrl: String?,
    now: Long,
): Change<ProductRecord> {
    val clean = name.trim().takeIf { CommerceRules.isProductName(it) } ?: fail(ApiErrorCode.INVALID_REQUEST)
    val cleanDescription = description.trim().takeIf { CommerceRules.isProductDescription(it) } ?: fail(ApiErrorCode.INVALID_REQUEST)
    if (price <= 0) fail(ApiErrorCode.INVALID_REQUEST)
    if (imageUrl != null && !CommerceRules.isImageUrl(imageUrl)) fail(ApiErrorCode.INVALID_REQUEST)
    requireActiveLeaf(findCategory(categoryId))
    val seq = productSeq + 1
    val created =
        ProductRecord(
            productId = DemoIds.product(seq),
            categoryId = categoryId,
            name = clean,
            description = cleanDescription,
            price = price,
            status = ProductStatus.DRAFT,
            createdAt = now,
            imageUrl = imageUrl,
        )
    return Change(copy(productSeq = seq, products = products + created), created)
}

internal fun DemoState.publishProduct(
    productId: String,
    now: Long,
): Change<ProductRecord> {
    val found = findProduct(productId)
    if (found.status == ProductStatus.PUBLISHED) return Change(this, found)
    requireActiveLeaf(findCategory(found.categoryId))
    val published = found.copy(status = ProductStatus.PUBLISHED, publishedAt = now)
    val next =
        copy(
            products = products.map { if (it.productId == productId) published else it },
            stocks = stocks + StockRecord(productId, 0, 0),
        )
    return Change(next, published)
}

private fun requireActiveLeaf(category: CategoryRecord) {
    if (category.status != CategoryStatus.ACTIVE) fail(ApiErrorCode.CATEGORY_INACTIVE)
    if (category.depth != CommerceRules.CATEGORY_MAX_DEPTH) fail(ApiErrorCode.CATEGORY_NOT_LEAF)
}

private fun DemoState.replaceCategory(changed: CategoryRecord): DemoState =
    copy(categories = categories.map { if (it.categoryId == changed.categoryId) changed else it })

private fun categoryName(name: String): String =
    name.trim().takeIf { CommerceRules.isCategoryName(it) } ?: fail(ApiErrorCode.INVALID_REQUEST)
