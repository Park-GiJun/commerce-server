package com.gijun.commerce.client.web.app

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.gijun.commerce.client.core.model.Category
import com.gijun.commerce.client.core.state.Load

object CategoryMenu {
    var tree by mutableStateOf<List<Category>>(emptyList())
        private set

    var load by mutableStateOf<Load<List<Category>>>(Load.Loading)
        private set

    suspend fun refresh() {
        if (tree.isEmpty()) load = Load.Loading
        val loaded = Load.of { Backend.api.categories() }
        if (loaded is Load.Ready) tree = loaded.value
        if (loaded is Load.Ready || tree.isEmpty()) load = loaded
    }
}
