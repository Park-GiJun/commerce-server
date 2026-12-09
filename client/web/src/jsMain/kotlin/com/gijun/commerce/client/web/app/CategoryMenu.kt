package com.gijun.commerce.client.web.app

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.gijun.commerce.client.core.model.Category
import kotlin.coroutines.cancellation.CancellationException

object CategoryMenu {
    var tree by mutableStateOf<List<Category>>(emptyList())
        private set

    suspend fun refresh() {
        try {
            tree = Backend.api.categories()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
        }
    }
}
