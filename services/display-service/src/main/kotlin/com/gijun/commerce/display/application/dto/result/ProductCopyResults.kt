package com.gijun.commerce.display.application.dto.result

import com.gijun.commerce.display.domain.productcopy.model.ProductCopyModel

data class CatalogProductPageResult(
    val items: List<ProductCopyModel>,
    val nextCursor: String?,
)

data class BackfillProductCopiesResult(
    val inserted: Int,
    val completed: Boolean,
) {
    companion object {
        val ALREADY_COMPLETED = BackfillProductCopiesResult(inserted = 0, completed = true)
    }
}
