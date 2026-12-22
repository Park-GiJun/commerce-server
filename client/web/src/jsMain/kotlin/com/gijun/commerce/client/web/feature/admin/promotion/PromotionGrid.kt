package com.gijun.commerce.client.web.feature.admin.promotion

import com.gijun.commerce.client.core.model.AdminPromotion
import com.gijun.commerce.client.core.text.AdminLabelText
import com.gijun.commerce.client.core.text.AdminText
import com.gijun.commerce.client.core.text.DisplayText
import com.gijun.commerce.client.web.feature.admin.display.displayPeriod
import com.gijun.commerce.client.web.feature.admin.display.displayStatusColumns
import com.gijun.commerce.client.web.ui.GridColumn
import com.gijun.commerce.client.web.ui.dsObject

private const val WIDTH_PLACEMENT = 84

fun promotionRows(
    promotions: List<AdminPromotion>,
    busyIds: Set<String> = emptySet(),
): List<Any> =
    promotions.map { row ->
        dsObject(
            "id" to row.promotionId,
            "busy" to (row.promotionId in busyIds),
            "placement" to DisplayText.placement(row.placement),
            "title" to row.title,
            "linkUrl" to (row.linkUrl ?: AdminText.NO_VALUE),
            "period" to displayPeriod(row.startsAtMillis, row.endsAtMillis),
            "displayOrder" to row.displayOrder,
            "status" to row.status.name,
            "visible" to row.visible.toString(),
        )
    }

fun promotionColumns(): List<GridColumn> =
    listOf(
        GridColumn("placement", AdminLabelText.PLACEMENT, width = WIDTH_PLACEMENT),
        GridColumn("title", AdminLabelText.TITLE),
        GridColumn("linkUrl", AdminLabelText.LINK_URL, sortable = false),
    ) + displayStatusColumns()
