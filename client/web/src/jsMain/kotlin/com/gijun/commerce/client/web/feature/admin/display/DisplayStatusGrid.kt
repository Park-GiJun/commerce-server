package com.gijun.commerce.client.web.feature.admin.display

import com.gijun.commerce.client.contract.DisplayStatus
import com.gijun.commerce.client.core.nav.AdminDisplayParams
import com.gijun.commerce.client.core.nav.AdminSection
import com.gijun.commerce.client.core.rule.DisplayVisibility
import com.gijun.commerce.client.core.text.AdminLabelText
import com.gijun.commerce.client.core.text.AdminText
import com.gijun.commerce.client.core.text.DisplayText
import com.gijun.commerce.client.core.text.UiText
import com.gijun.commerce.client.web.platform.formatDateTime
import com.gijun.commerce.client.web.ui.ChipLink
import com.gijun.commerce.client.web.ui.GridColumn
import com.gijun.commerce.client.web.ui.PINNED_RIGHT
import com.gijun.commerce.client.web.ui.actionButtonHtml
import com.gijun.commerce.client.web.ui.badgeHtml

const val DISPLAY_ACTION_PUBLISH = "publish"
const val DISPLAY_ACTION_END = "end"
const val DISPLAY_WIDTH_PERIOD = 250
const val DISPLAY_WIDTH_ORDER = 64
const val DISPLAY_WIDTH_STATUS = 72
const val DISPLAY_WIDTH_VISIBLE = 84
const val DISPLAY_WIDTH_ACTION = 140
const val DISPLAY_ORDER_DIGITS = 3

private val DisplayStatus.badge: String
    get() =
        when (this) {
            DisplayStatus.DRAFT -> "ds-badge-warning"
            DisplayStatus.PUBLISHED -> "ds-badge-success"
            DisplayStatus.ENDED -> "ds-badge-info"
        }

fun displayPeriod(
    startsAtMillis: Long,
    endsAtMillis: Long,
): String = formatDateTime(startsAtMillis) + " ~ " + formatDateTime(endsAtMillis)

fun displayActionsHtml(
    id: String,
    status: DisplayStatus,
    title: String,
    busy: Boolean,
): String {
    val end = DisplayText.endAction(status)
    return listOfNotNull(
        actionButtonHtml(DISPLAY_ACTION_PUBLISH, id, AdminText.PUBLISH, disabled = busy, ariaLabel = AdminText.actionOn(title, AdminText.PUBLISH))
            .takeIf { DisplayVisibility.canPublish(status) },
        actionButtonHtml(DISPLAY_ACTION_END, id, end, danger = true, disabled = busy, ariaLabel = AdminText.actionOn(title, end))
            .takeIf { DisplayVisibility.canEnd(status) },
    ).joinToString("")
}

fun displayStatusChips(
    section: AdminSection,
    current: DisplayStatus?,
): List<ChipLink> =
    listOf(ChipLink(UiText.ALL, AdminDisplayParams().toUrl(section), current == null)) +
        DisplayStatus.entries.map { ChipLink(DisplayText.status(it), AdminDisplayParams(it).toUrl(section), current == it) }

fun displayStatusColumns(): List<GridColumn> =
    listOf(
        GridColumn("period", AdminLabelText.COLUMN_PERIOD, width = DISPLAY_WIDTH_PERIOD, sortable = false),
        GridColumn("displayOrder", AdminLabelText.COLUMN_ORDER, width = DISPLAY_WIDTH_ORDER, numeric = true),
        GridColumn("status", AdminLabelText.COLUMN_STATUS, width = DISPLAY_WIDTH_STATUS, render = { value, _ ->
            val status = DisplayStatus.of(value.toString()) ?: DisplayStatus.DRAFT
            badgeHtml(DisplayText.status(status), status.badge)
        }),
        GridColumn("visible", AdminLabelText.COLUMN_VISIBLE, width = DISPLAY_WIDTH_VISIBLE, sortable = false, render = { value, _ ->
            if (value.toString() == true.toString()) badgeHtml(DisplayText.VISIBLE, "ds-badge-brand") else DisplayText.HIDDEN
        }),
        GridColumn("action", AdminLabelText.COLUMN_ACTION, width = DISPLAY_WIDTH_ACTION, sortable = false, pinned = PINNED_RIGHT, render = { _, row ->
            displayActionsHtml(
                row.id.toString(),
                DisplayStatus.of(row.status.toString()) ?: DisplayStatus.ENDED,
                row.title.toString(),
                row.busy == true,
            )
        }),
    )
