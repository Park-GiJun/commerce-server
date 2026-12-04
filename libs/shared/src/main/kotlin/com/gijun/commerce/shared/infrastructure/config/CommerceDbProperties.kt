package com.gijun.commerce.shared.infrastructure.config

import org.springframework.boot.context.properties.ConfigurationProperties

@ConfigurationProperties("commerce.db")
data class CommerceDbProperties(
    val url: String,
    val username: String,
    val password: String,
    val poolSize: Int = 10,
) {
    init {
        require(url.startsWith("r2dbc:postgresql://")) { "commerce.db.url 은 r2dbc:postgresql:// 로 시작해야 한다 (JDBC 금지, ADR-0001)" }
        require(poolSize > 0) { "commerce.db.pool-size 는 1 이상이어야 한다: $poolSize" }
    }
}
