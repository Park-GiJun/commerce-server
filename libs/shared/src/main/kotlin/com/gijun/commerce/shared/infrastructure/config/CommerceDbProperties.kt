package com.gijun.commerce.shared.infrastructure.config

import java.time.Duration
import org.springframework.boot.context.properties.ConfigurationProperties

@ConfigurationProperties("commerce.db")
data class CommerceDbProperties(
    val url: String,
    val username: String,
    val password: String,
    val poolSize: Int = 10,
    val readUrl: String? = null,
    val readPoolSize: Int = poolSize,
    val readStatementTimeout: Duration = Duration.ofSeconds(10),
) {
    val replicaUrl: String? = readUrl?.trim()?.takeIf { it.isNotEmpty() && it != SCHEME && it != url }

    init {
        require(url.startsWith(SCHEME)) { "commerce.db.url 은 $SCHEME 로 시작해야 한다 (JDBC 금지, ADR-0001)" }
        require(poolSize > 0) { "commerce.db.pool-size 는 1 이상이어야 한다: $poolSize" }
        require(replicaUrl == null || replicaUrl.startsWith(SCHEME)) { "commerce.db.read-url 은 $SCHEME 로 시작해야 한다 (ADR-0010)" }
        require(readPoolSize > 0) { "commerce.db.read-pool-size 는 1 이상이어야 한다: $readPoolSize" }
        require(readStatementTimeout >= ONE_SECOND && readStatementTimeout.toMillis() % ONE_SECOND.toMillis() == 0L) {
            "commerce.db.read-statement-timeout 은 1초 이상, 초 단위여야 한다 (Exposed queryTimeout 이 초 단위다): $readStatementTimeout"
        }
    }

    private companion object {
        const val SCHEME = "r2dbc:postgresql://"
        val ONE_SECOND: Duration = Duration.ofSeconds(1)
    }
}
