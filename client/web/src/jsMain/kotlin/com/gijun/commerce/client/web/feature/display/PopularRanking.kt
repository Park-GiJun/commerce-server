package com.gijun.commerce.client.web.feature.display

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.gijun.commerce.client.core.model.RankedProduct
import com.gijun.commerce.client.core.state.Load
import com.gijun.commerce.client.web.app.Backend

private const val SIZE = 10

object PopularRanking {
    var load by mutableStateOf<Load<List<RankedProduct>>>(Load.Loading)
        private set

    suspend fun refresh() {
        val loaded = Load.of { Backend.display.popularRanking(SIZE) }
        if (loaded is Load.Ready || load !is Load.Ready) load = loaded
    }
}
