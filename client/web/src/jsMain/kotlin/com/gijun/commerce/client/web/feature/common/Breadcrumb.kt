package com.gijun.commerce.client.web.feature.common

import androidx.compose.runtime.Composable
import com.gijun.commerce.client.core.model.Category
import com.gijun.commerce.client.core.nav.Route
import com.gijun.commerce.client.core.text.DisplayText
import com.gijun.commerce.client.core.text.ShopText
import com.gijun.commerce.client.web.ui.AppLink
import org.jetbrains.compose.web.dom.Li
import org.jetbrains.compose.web.dom.Nav
import org.jetbrains.compose.web.dom.Ol
import org.jetbrains.compose.web.dom.Span
import org.jetbrains.compose.web.dom.Text

class Crumb(
    val label: String,
    val url: String? = null,
)

fun categoryCrumbs(
    path: List<Category>,
    last: String? = null,
): List<Crumb> =
    path.mapIndexed { index, category ->
        Crumb(category.name, Route.categoryUrl(category.categoryId).takeIf { last != null || index < path.lastIndex })
    } + listOfNotNull(last?.let { Crumb(it) })

@Composable
fun Breadcrumb(crumbs: List<Crumb>) {
    Nav({
        classes("breadcrumb")
        attr("aria-label", ShopText.BREADCRUMB)
    }) {
        Ol {
            Li { AppLink(Route.MAIN_URL) { Text(DisplayText.MAIN) } }
            crumbs.forEach { crumb ->
                Li {
                    if (crumb.url == null) {
                        Span({ attr("aria-current", "page") }) { Text(crumb.label) }
                    } else {
                        AppLink(crumb.url) { Text(crumb.label) }
                    }
                }
            }
        }
    }
}
