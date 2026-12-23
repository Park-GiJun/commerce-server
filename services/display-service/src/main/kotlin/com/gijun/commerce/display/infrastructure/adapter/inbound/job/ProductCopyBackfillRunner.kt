package com.gijun.commerce.display.infrastructure.adapter.inbound.job

import com.gijun.commerce.display.application.dto.command.BackfillProductCopiesCommand
import com.gijun.commerce.display.application.port.inbound.BackfillProductCopiesUseCase
import io.github.oshai.kotlinlogging.KotlinLogging
import java.time.Duration
import java.util.concurrent.atomic.AtomicLong
import org.springframework.context.SmartLifecycle

private val log = KotlinLogging.logger {}

class ProductCopyBackfillRunner(
    private val backfillProductCopiesUseCase: BackfillProductCopiesUseCase,
    private val pageSize: Int,
    private val retryInterval: Duration,
) : SmartLifecycle {
    private val failures = AtomicLong()

    @Volatile
    private var completed = false

    @Volatile
    private var worker: Thread? = null

    val failureCount: Long get() = failures.get()

    val isCompleted: Boolean get() = completed

    @Synchronized
    override fun start() {
        if (isRunning) return
        val started =
            Thread
                .ofPlatform()
                .name("product-copy-backfill")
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

    fun join(timeout: Duration): Boolean = worker?.join(timeout) ?: true

    private fun loop() {
        val command = BackfillProductCopiesCommand(pageSize)
        while (worker === Thread.currentThread() && !completed) {
            try {
                val result = backfillProductCopiesUseCase.backfillNextPage(command)
                completed = result.completed
                if (result.completed) log.info { "상품 사본 채우기가 끝났다" }
            } catch (failure: Exception) {
                if (worker !== Thread.currentThread()) return
                failures.incrementAndGet()
                log.warn(failure) { "상품 사본 채우기 실패. ${retryInterval.toSeconds()}초 뒤 같은 커서로 다시 한다" }
                try {
                    Thread.sleep(retryInterval)
                } catch (_: InterruptedException) {
                    return
                }
            }
        }
    }
}
