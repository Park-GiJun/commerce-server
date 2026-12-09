package com.gijun.commerce.client.web.feature.common

import androidx.compose.runtime.Composable
import com.gijun.commerce.client.core.model.Category
import com.gijun.commerce.client.core.nav.Route
import com.gijun.commerce.client.web.ui.AppLink
import org.jetbrains.compose.web.dom.Li
import org.jetbrains.compose.web.dom.Nav
import org.jetbrains.compose.web.dom.Ol
import org.jetbrains.compose.web.dom.Span
import org.jetbrains.compose.web.dom.Text

private const val HOME = "홈"

@Composable
fun Breadcrumb(
    path: List<Category>,
    last: String? = null,
) {
    val tail = path.size - 1
    Nav({
        classes("breadcrumb")
        attr("aria-label", "지금 위치")
    }) {
        Ol {
            Li { AppLink(Route.MAIN_URL) { Text(HOME) } }
            path.forEachIndexed { index, category ->
                Li {
                    if (index == tail && last == null) {
                        Span({ attr("aria-current", "page") }) { Text(category.name) }
                    } else {
                        AppLink(Route.categoryUrl(category.categoryId)) { Text(category.name) }
                    }
                }
            }
            if (last != null) Li { Span({ attr("aria-current", "page") }) { Text(last) } }
        }
    }
}
