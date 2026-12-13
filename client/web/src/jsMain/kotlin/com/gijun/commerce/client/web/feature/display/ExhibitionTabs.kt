package com.gijun.commerce.client.web.feature.display

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.gijun.commerce.client.core.model.Exhibition
import com.gijun.commerce.client.core.text.DisplayText
import com.gijun.commerce.client.web.ui.focusById
import org.jetbrains.compose.web.attributes.ButtonType
import org.jetbrains.compose.web.attributes.type
import org.jetbrains.compose.web.dom.Button as HtmlButton
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.Text

private const val TAB_ID = "exhibition-tab-"
private const val PANEL_ID = "exhibition-panel"

@Composable
fun ExhibitionTabs(exhibitions: List<Exhibition>) {
    var selectedId by remember { mutableStateOf<String?>(null) }
    val selected = exhibitions.firstOrNull { it.exhibitionId == selectedId } ?: exhibitions.firstOrNull() ?: return
    if (exhibitions.size == 1) {
        ExhibitionRow(selected)
        return
    }

    fun move(to: Int) {
        val target = exhibitions[(to + exhibitions.size) % exhibitions.size]
        selectedId = target.exhibitionId
        focusById(TAB_ID + target.exhibitionId)
    }
    Div({
        classes("exhibition-tabs")
        attr("role", "tablist")
        attr("aria-label", DisplayText.EXHIBITIONS)
    }) {
        exhibitions.forEachIndexed { index, exhibition ->
            val current = exhibition.exhibitionId == selected.exhibitionId
            HtmlButton({
                id(TAB_ID + exhibition.exhibitionId)
                classes("chip", "exhibition-tab")
                type(ButtonType.Button)
                attr("role", "tab")
                attr("aria-selected", current.toString())
                attr("aria-controls", PANEL_ID)
                attr("tabindex", if (current) "0" else "-1")
                onClick { selectedId = exhibition.exhibitionId }
                onKeyDown { event ->
                    val to =
                        when (event.key) {
                            "ArrowRight" -> index + 1
                            "ArrowLeft" -> index - 1
                            "Home" -> 0
                            "End" -> exhibitions.lastIndex
                            else -> return@onKeyDown
                        }
                    event.preventDefault()
                    move(to)
                }
            }) { Text(exhibition.title) }
        }
    }
    Div({
        id(PANEL_ID)
        attr("role", "tabpanel")
        attr("aria-labelledby", TAB_ID + selected.exhibitionId)
    }) { ExhibitionRow(selected) }
}
