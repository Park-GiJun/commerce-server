package com.gijun.commerce.client.web.feature.admin

import androidx.compose.runtime.Composable
import org.jetbrains.compose.web.dom.Aside
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.H2
import org.jetbrains.compose.web.dom.Text

@Composable
fun AdminLayout(
    panelTitle: String,
    panel: @Composable () -> Unit,
    panelHint: String? = null,
    main: @Composable () -> Unit,
) {
    Div({ classes("admin-layout") }) {
        Div({ classes("admin-main") }) { main() }
        Aside({
            classes("card", "admin-panel")
            attr("aria-label", panelTitle)
        }) {
            H2({ classes("card-title") }) { Text(panelTitle) }
            if (panelHint != null) PanelHint(panelHint)
            panel()
        }
    }
}
