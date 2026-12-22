package com.gijun.commerce.client.web.feature.admin.inventory

import com.gijun.commerce.client.core.model.ExactMath
import com.gijun.commerce.client.core.text.AdminLabelText
import com.gijun.commerce.client.core.text.AdminText
import com.gijun.commerce.client.web.ui.GridColumn
import com.gijun.commerce.client.web.ui.PINNED_RIGHT
import com.gijun.commerce.client.web.ui.actionButtonHtml
import com.gijun.commerce.client.web.ui.dsObject

const val ACTION_RECEIVE = "receive"
private const val WIDTH_ID = 84
private const val WIDTH_QUANTITY = 96
private const val WIDTH_ACTION = 84

fun stockRows(rows: List<StockRow>): List<Any> =
    rows.map { (product, stock) ->
        dsObject(
            "productId" to product.productId,
            "name" to product.name,
            "available" to stock.availableQuantity.toDouble(),
            "reserved" to stock.reservedQuantity.toDouble(),
            "total" to ExactMath.add(stock.availableQuantity, stock.reservedQuantity).toDouble(),
        )
    }

fun stockColumns(): List<GridColumn> =
    listOf(
        GridColumn("productId", AdminLabelText.COLUMN_PRODUCT_ID, width = WIDTH_ID),
        GridColumn("name", AdminLabelText.COLUMN_NAME),
        GridColumn("available", AdminLabelText.COLUMN_AVAILABLE, width = WIDTH_QUANTITY, numeric = true),
        GridColumn("reserved", AdminLabelText.COLUMN_RESERVED, width = WIDTH_QUANTITY, numeric = true),
        GridColumn("total", AdminLabelText.COLUMN_TOTAL, width = WIDTH_QUANTITY, numeric = true),
        GridColumn("action", AdminLabelText.COLUMN_ACTION, width = WIDTH_ACTION, sortable = false, pinned = PINNED_RIGHT, render = { _, row ->
            actionButtonHtml(
                ACTION_RECEIVE,
                row.productId.toString(),
                AdminText.RECEIVE,
                ariaLabel = AdminText.actionOn(row.name.toString(), AdminText.RECEIVE),
            )
        }),
    )
