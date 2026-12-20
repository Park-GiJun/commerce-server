package com.gijun.commerce.client.web.feature.admin

import androidx.compose.runtime.Composable
import com.gijun.commerce.client.core.state.Load
import com.gijun.commerce.client.core.text.AdminText
import com.gijun.commerce.client.web.ui.Button
import com.gijun.commerce.client.web.ui.Spinner
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.P
import org.jetbrains.compose.web.dom.Text

@Composable
fun <T> PanelLoad(
    load: Load<T>,
    loadingLabel: String,
    failedTitle: String,
    onRetry: () -> Unit,
    content: @Composable (T) -> Unit,
) {
    when (load) {
        is Load.Loading -> Spinner(loadingLabel)
        is Load.Failed ->
            Div({
                classes("panel-failed")
                attr("role", "alert")
            }) {
                P({ classes("ds-field-error") }) { Text(failedTitle) }
                PanelHint(load.message)
                Button(AdminText.RETRY, small = true, icon = "rotate-ccw") { onRetry() }
            }
        is Load.Ready -> content(load.value)
    }
}
