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

object CartBadge {
    var lineCount by mutableStateOf(0)
        private set

    fun show(count: Int) {
        lineCount = count
    }

    suspend fun refresh() {
        if (!Session.isSignedIn) {
            lineCount = 0
            return
        }
        try {
            lineCount =
                Backend.api
                    .cart()
                    .lines.size
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
        }
    }
}
