package com.gijun.commerce.client.web.feature.admin.display

import com.gijun.commerce.client.contract.DisplayStatus
import com.gijun.commerce.client.core.text.AdminText
import com.gijun.commerce.client.core.text.DisplayText
import com.gijun.commerce.client.core.text.UiText
import com.gijun.commerce.client.web.ui.Tone
import com.gijun.commerce.client.web.ui.confirm

suspend fun confirmDisplayAction(
    action: String,
    title: String,
    status: DisplayStatus,
): Boolean =
    if (action == DISPLAY_ACTION_PUBLISH) {
        confirm(AdminText.PUBLISH, AdminText.publishConfirm(title, DisplayText.PUBLISH_WARNING), AdminText.PUBLISH, UiText.BACK)
    } else {
        val label = DisplayText.endAction(status)
        val message =
            if (status == DisplayStatus.DRAFT) {
                AdminText.discardConfirm(title, DisplayText.DISCARD_WARNING)
            } else {
                AdminText.endConfirm(title, DisplayText.END_WARNING)
            }
        confirm(label, message, label, UiText.BACK, Tone.Danger)
    }

fun displayActionDone(
    before: DisplayStatus,
    after: DisplayStatus,
    title: String,
): String =
    when {
        after == DisplayStatus.PUBLISHED -> AdminText.published(title)
        before == DisplayStatus.DRAFT -> DisplayText.discarded(title)
        else -> DisplayText.ended(title)
    }
