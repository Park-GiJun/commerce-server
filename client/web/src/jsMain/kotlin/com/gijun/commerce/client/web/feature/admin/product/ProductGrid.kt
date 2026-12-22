package com.gijun.commerce.client.web.feature.admin.product

import com.gijun.commerce.client.contract.ProductStatus
import com.gijun.commerce.client.core.model.Category
import com.gijun.commerce.client.core.model.CategoryTree
import com.gijun.commerce.client.core.model.Product
import com.gijun.commerce.client.core.rule.ProductRules
import com.gijun.commerce.client.core.text.AdminLabelText
import com.gijun.commerce.client.core.text.AdminText
import com.gijun.commerce.client.core.text.ShopText
import com.gijun.commerce.client.web.app.Backend
import com.gijun.commerce.client.web.ui.GridColumn
import com.gijun.commerce.client.web.ui.PINNED_RIGHT
import com.gijun.commerce.client.web.ui.actionButtonHtml
import com.gijun.commerce.client.web.ui.badgeHtml
import com.gijun.commerce.client.web.ui.dsObject
import com.gijun.commerce.client.web.ui.escapeHtml
import org.w3c.files.get

const val ACTION_PUBLISH = "publish"
private const val WIDTH_ID = 84
private const val WIDTH_IMAGE = 56
private const val WIDTH_PRICE = 110
private const val WIDTH_STATUS = 84
private const val WIDTH_ACTION = 84

private val ProductStatus.badge: String
    get() =
        when (this) {
            ProductStatus.DRAFT -> "ds-badge-warning"
            ProductStatus.PUBLISHED -> "ds-badge-success"
        }

fun productRows(
    products: List<Product>,
    tree: List<Category>,
    busyIds: Set<String> = emptySet(),
): List<Any> =
    products.map { product ->
        dsObject(
            "productId" to product.productId,
            "busy" to (product.productId in busyIds),
            "imageUrl" to product.imageUrl.orEmpty(),
            "name" to product.name,
            "category" to CategoryTree.pathName(tree, product.categoryId).ifEmpty { product.categoryId },
            "price" to product.price.toDouble(),
            "status" to product.status.name,
        )
    }

fun productColumns(): List<GridColumn> =
    listOf(
        GridColumn("productId", AdminLabelText.COLUMN_PRODUCT_ID, width = WIDTH_ID),
        GridColumn("imageUrl", AdminLabelText.COLUMN_IMAGE, width = WIDTH_IMAGE, sortable = false, render = { value, _ ->
            val url = value.toString()
            if (url.isEmpty()) "" else "<img class=\"grid-thumb\" src=\"${escapeHtml(Backend.imageSrc(url))}\" alt=\"\" loading=\"lazy\" />"
        }),
        GridColumn("name", AdminLabelText.COLUMN_NAME),
        GridColumn("category", ShopText.CATEGORY),
        GridColumn("price", AdminLabelText.PRICE_WON, width = WIDTH_PRICE, numeric = true),
        GridColumn("status", AdminLabelText.COLUMN_STATUS, width = WIDTH_STATUS, render = { value, _ ->
            val status = ProductStatus.of(value.toString()) ?: ProductStatus.DRAFT
            badgeHtml(AdminText.status(status), status.badge)
        }),
        GridColumn("action", AdminLabelText.COLUMN_ACTION, width = WIDTH_ACTION, sortable = false, pinned = PINNED_RIGHT, render = { _, row ->
            val status = ProductStatus.of(row.status.toString()) ?: ProductStatus.PUBLISHED
            if (!ProductRules.canPublish(status)) {
                ""
            } else {
                actionButtonHtml(
                    ACTION_PUBLISH,
                    row.productId.toString(),
                    AdminText.PUBLISH,
                    disabled = row.busy == true,
                    ariaLabel = AdminText.actionOn(row.name.toString(), AdminText.PUBLISH),
                )
            }
        }),
    )
