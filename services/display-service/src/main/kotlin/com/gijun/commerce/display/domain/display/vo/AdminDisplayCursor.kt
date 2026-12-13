package com.gijun.commerce.display.domain.display.vo

import java.time.Instant

data class AdminDisplayCursor(
    val kind: Kind,
    val createdAt: Instant,
    val id: String,
) {
    init {
        require(ID.matches(id)) { "커서의 ID 형식이 아니다: $id" }
    }

    enum class Kind {
        PROMOTION,
        EXHIBITION,
    }

    private companion object {
        val ID = Regex("^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$")
    }
}
