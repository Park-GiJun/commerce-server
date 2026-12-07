package com.gijun.commerce.client.core.rule

import com.gijun.commerce.client.contract.CategoryStatus
import com.gijun.commerce.client.contract.CommerceRules
import com.gijun.commerce.client.contract.ProductStatus
import com.gijun.commerce.client.contract.ShipmentStatus
import com.gijun.commerce.client.core.model.Category

object CategoryRules {
    fun canAddChild(category: Category): Boolean =
        category.status == CategoryStatus.ACTIVE && category.depth < CommerceRules.CATEGORY_MAX_DEPTH

    fun canRename(category: Category): Boolean = category.status == CategoryStatus.ACTIVE

    fun canDeactivate(category: Category): Boolean = category.status == CategoryStatus.ACTIVE

    fun name(text: String): String? = text.trim().takeIf { CommerceRules.isCategoryName(it) }
}

enum class ProductField {
    CATEGORY,
    NAME,
    DESCRIPTION,
    PRICE,
    IMAGE_URL,
}

data class ProductForm(
    val categoryId: String = "",
    val name: String = "",
    val description: String = "",
    val price: String = "",
    val imageUrl: String = "",
) {
    val priceValue: Long? get() = price.trim().toLongOrNull()?.takeIf { it > 0 }

    val imageUrlValue: String? get() = imageUrl.trim().ifEmpty { null }
}

object ProductRules {
    fun canPublish(status: ProductStatus): Boolean = status == ProductStatus.DRAFT

    fun problems(form: ProductForm): Set<ProductField> =
        setOfNotNull(
            ProductField.CATEGORY.takeIf { !CommerceRules.isCategoryId(form.categoryId) },
            ProductField.NAME.takeIf { !CommerceRules.isProductName(form.name.trim()) },
            ProductField.DESCRIPTION.takeIf { !CommerceRules.isProductDescription(form.description.trim()) },
            ProductField.PRICE.takeIf { form.priceValue == null },
            ProductField.IMAGE_URL.takeIf { form.imageUrlValue?.let { !CommerceRules.isImageUrl(it) } == true },
        )
}

object StockRules {
    fun receiptQuantity(text: String): Long? = text.trim().toLongOrNull()?.takeIf { it > 0 }
}

object ShipmentRules {
    fun canShip(status: ShipmentStatus): Boolean = status == ShipmentStatus.READY

    fun canDeliver(status: ShipmentStatus): Boolean = status == ShipmentStatus.SHIPPED

    fun trackingNo(text: String): String? = text.trim().takeIf { CommerceRules.isTrackingNo(it) }
}
