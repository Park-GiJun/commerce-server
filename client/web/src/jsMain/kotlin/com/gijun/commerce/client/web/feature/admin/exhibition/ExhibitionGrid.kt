package com.gijun.commerce.client.web.feature.admin.exhibition

import com.gijun.commerce.client.core.model.AdminExhibition
import com.gijun.commerce.client.core.text.AdminLabelText
import com.gijun.commerce.client.core.text.AdminText
import com.gijun.commerce.client.core.text.ShopText
import com.gijun.commerce.client.web.feature.admin.display.displayPeriod
import com.gijun.commerce.client.web.feature.admin.display.displayStatusColumns
import com.gijun.commerce.client.web.ui.GridColumn
import com.gijun.commerce.client.web.ui.actionButtonHtml
import com.gijun.commerce.client.web.ui.dsObject

const val ACTION_SHOW = "show"
private const val WIDTH_COUNT = 76
private const val WIDTH_SHOW = 76

fun exhibitionRows(
    exhibitions: List<AdminExhibition>,
    busyIds: Set<String> = emptySet(),
): List<Any> =
    exhibitions.map { row ->
        dsObject(
            "id" to row.exhibitionId,
            "busy" to (row.exhibitionId in busyIds),
            "title" to row.title,
            "productCount" to row.productCount,
            "period" to displayPeriod(row.startsAtMillis, row.endsAtMillis),
            "displayOrder" to row.displayOrder,
            "status" to row.status.name,
            "visible" to row.visible.toString(),
        )
    }

fun exhibitionColumns(): List<GridColumn> =
    listOf(
        GridColumn("title", AdminLabelText.TITLE),
        GridColumn("productCount", AdminLabelText.COLUMN_PRODUCT_COUNT, width = WIDTH_COUNT, numeric = true),
        GridColumn("show", ShopText.PRODUCT, width = WIDTH_SHOW, sortable = false, render = { _, row ->
            actionButtonHtml(
                ACTION_SHOW,
                row.id.toString(),
                AdminLabelText.SHOW,
                ariaLabel = AdminText.actionOn(row.title.toString(), AdminText.SHOW_PRODUCTS),
            )
        }),
    ) + displayStatusColumns()
