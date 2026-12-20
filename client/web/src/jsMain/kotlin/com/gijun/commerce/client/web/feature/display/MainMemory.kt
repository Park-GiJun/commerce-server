package com.gijun.commerce.client.web.feature.display

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

object MainMemory {
    var bannerId by mutableStateOf<String?>(null)

    var exhibitionId by mutableStateOf<String?>(null)
}
