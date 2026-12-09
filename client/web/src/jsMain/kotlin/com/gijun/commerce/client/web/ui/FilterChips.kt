package com.gijun.commerce.client.web.ui

import androidx.compose.runtime.Composable
import org.jetbrains.compose.web.dom.Nav
import org.jetbrains.compose.web.dom.Text

class ChipLink(
    val label: String,
    val url: String,
    val current: Boolean,
)

@Composable
fun FilterChips(
    label: String,
    chips: List<ChipLink>,
) {
    Nav({
        classes("filter-chips")
        attr("aria-label", label)
    }) {
        chips.forEach { chip -> AppLink(chip.url, "chip", current = chip.current) { Text(chip.label) } }
    }
}
