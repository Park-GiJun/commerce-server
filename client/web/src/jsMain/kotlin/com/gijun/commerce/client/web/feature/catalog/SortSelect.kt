package com.gijun.commerce.client.web.feature.catalog

import androidx.compose.runtime.Composable
import com.gijun.commerce.client.contract.ProductSort
import com.gijun.commerce.client.core.text.ProductSortText
import com.gijun.commerce.client.core.text.ShopText
import org.jetbrains.compose.web.attributes.selected
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.Label
import org.jetbrains.compose.web.dom.Option
import org.jetbrains.compose.web.dom.Select
import org.jetbrains.compose.web.dom.Text

private const val SORT_ID = "product-sort"

@Composable
fun SortSelect(
    current: ProductSort,
    onPick: (ProductSort) -> Unit,
) {
    Div({ classes("sort") }) {
        Label(forId = SORT_ID, attrs = { classes("sort-label") }) { Text(ShopText.SORT) }
        Div({ classes("ds-select-native") }) {
            Select({
                id(SORT_ID)
                onChange { event -> ProductSort.of(event.value)?.let(onPick) }
            }) {
                ProductSort.entries.forEach { sort ->
                    Option(sort.name, { if (sort == current) selected() }) { Text(ProductSortText.of(sort)) }
                }
            }
        }
    }
}
