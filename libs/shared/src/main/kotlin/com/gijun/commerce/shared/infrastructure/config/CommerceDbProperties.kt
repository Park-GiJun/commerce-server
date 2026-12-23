package com.gijun.commerce.shared.infrastructure.config

import java.time.Duration
import org.springframework.boot.context.properties.ConfigurationProperties

@ConfigurationProperties("commerce.db")
data class CommerceDbProperties(
    val url: String,
    val username: String,
    val password: String,
    val poolSize: Int = 10,
    val connectionTimeout: Duration = Duration.ofSeconds(3),
    val readUrl: String? = null,
    val readPoolSize: Int = poolSize,
    val readStatementTimeout: Duration = Duration.ofSeconds(10),
) {
    val replicaUrl: String? = readUrl?.trim()?.takeIf { it.isNotEmpty() && it != SCHEME && it != url }

    init {
        require(url.startsWith(SCHEME)) { "commerce.db.url 은 $SCHEME 로 시작해야 한다 (ADR-0018)" }
        require(poolSize > 0) { "commerce.db.pool-size 는 1 이상이어야 한다: $poolSize" }
        require(connectionTimeout >= MIN_CONNECTION_TIMEOUT) {
            "commerce.db.connection-timeout 은 ${MIN_CONNECTION_TIMEOUT.toMillis()}ms 이상이어야 한다: $connectionTimeout"
        }
        require(replicaUrl == null || replicaUrl.startsWith(SCHEME)) { "commerce.db.read-url 은 $SCHEME 로 시작해야 한다 (ADR-0010)" }
        require(readPoolSize > 0) { "commerce.db.read-pool-size 는 1 이상이어야 한다: $readPoolSize" }
        require(readStatementTimeout >= ONE_SECOND && readStatementTimeout.toMillis() % ONE_SECOND.toMillis() == 0L) {
            "commerce.db.read-statement-timeout 은 1초 이상, 초 단위여야 한다: $readStatementTimeout"
        }
    }

    private companion object {
        const val SCHEME = "jdbc:postgresql://"
        val ONE_SECOND: Duration = Duration.ofSeconds(1)
        val MIN_CONNECTION_TIMEOUT: Duration = Duration.ofMillis(250)
    }
}
