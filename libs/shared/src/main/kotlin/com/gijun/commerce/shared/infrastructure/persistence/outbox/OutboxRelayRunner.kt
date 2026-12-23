package com.gijun.commerce.shared.infrastructure.persistence.outbox

import io.github.oshai.kotlinlogging.KotlinLogging
import java.time.Duration
import org.springframework.context.SmartLifecycle

private val log = KotlinLogging.logger {}

class OutboxRelayRunner(
    private val relayOnce: () -> OutboxRelayResult,
    private val pollInterval: Duration,
) : SmartLifecycle {
    @Volatile
    private var worker: Thread? = null

    @Synchronized
    override fun start() {
        if (isRunning) return
        val started =
            Thread
                .ofPlatform()
                .name("outbox-relay")
                .daemon()
                .unstarted(::loop)
        worker = started
        started.start()
    }

    @Synchronized
    override fun stop() {
        val stopping = worker ?: return
        worker = null
        stopping.interrupt()
        stopping.join()
    }

    override fun isRunning(): Boolean = worker?.isAlive == true

    private fun loop() {
        while (worker === Thread.currentThread()) {
            val result =
                try {
                    relayOnce()
                } catch (failure: Exception) {
                    log.warn(failure) { "outbox 전송 실패. 다음 주기에 같은 행부터 다시 보낸다" }
                    null
                }
            if (worker !== Thread.currentThread()) return
            try {
                Thread.sleep(nextDelay(result, pollInterval))
            } catch (_: InterruptedException) {
                return
            }
        }
    }
}

internal fun nextDelay(
    result: OutboxRelayResult?,
    pollInterval: Duration,
): Duration = if (result?.batchFull == true) Duration.ZERO else pollInterval
