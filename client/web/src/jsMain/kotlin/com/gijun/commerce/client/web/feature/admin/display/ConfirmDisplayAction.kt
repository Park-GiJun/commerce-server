package com.gijun.commerce.client.web.feature.admin.display

import com.gijun.commerce.client.contract.DisplayStatus
import com.gijun.commerce.client.core.text.DisplayText
import com.gijun.commerce.client.web.ui.Tone
import com.gijun.commerce.client.web.ui.confirm

suspend fun confirmDisplayAction(
    action: String,
    title: String,
    status: DisplayStatus,
): Boolean =
    if (action == DISPLAY_ACTION_PUBLISH) {
        confirm("공개", "\"$title\"을(를) 공개할까요? ${DisplayText.PUBLISH_WARNING}", "공개", "돌아가기")
    } else {
        val label = DisplayText.endAction(status)
        val warning = if (status == DisplayStatus.DRAFT) DisplayText.DISCARD_WARNING else DisplayText.END_WARNING
        confirm(label, "\"$title\"을(를) ${label}할까요? $warning", label, "돌아가기", Tone.Danger)
    }
