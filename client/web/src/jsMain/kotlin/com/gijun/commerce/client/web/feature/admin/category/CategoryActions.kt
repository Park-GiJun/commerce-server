package com.gijun.commerce.client.web.feature.admin.category

import com.gijun.commerce.client.core.model.Category

class CategoryActions(
    val onChild: (Category) -> Unit,
    val onRename: (Category) -> Unit,
    val onDeactivate: (Category) -> Unit,
)
